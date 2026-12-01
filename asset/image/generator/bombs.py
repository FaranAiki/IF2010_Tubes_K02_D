# Dibuat oleh Gemini Neon
# Ini untuk aset

import os
from PIL import Image, ImageDraw

WIDTH, HEIGHT = 32, 32
OUT_DIR = "bomb_sprites"

# Common Palette (RGBA)
TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (15, 15, 20, 255)
BOMB_DARK = (26, 28, 36, 255)
BOMB_BLACK = (42, 45, 56, 255)
BOMB_SHADE = (64, 68, 84, 255)
HIGHLIGHT = (135, 145, 175, 255)

# Fuse & Spark
FUSE_TAN = (196, 154, 108, 255)
FUSE_DARK = (138, 102, 66, 255)
SPARK_RED = (245, 70, 40, 255)
SPARK_ORANGE = (255, 145, 40, 255)
SPARK_YELLOW = (255, 235, 90, 255)
SPARK_WHITE = (255, 255, 230, 255)

# Pumped Bomb Accents
PUMP_RED_DARK = (145, 25, 30, 255)
PUMP_RED = (215, 45, 45, 255)
PUMP_GLOW = (255, 110, 60, 255)

# Remote Bomb Accents
METAL_DARK = (48, 56, 68, 255)
METAL_LIGHT = (110, 125, 145, 255)
LED_OFF = (90, 25, 30, 255)
LED_ON = (255, 45, 55, 255)
LED_GLOW = (255, 140, 140, 255)
SIGNAL_CYAN = (80, 220, 255, 255)


def put(draw: ImageDraw.ImageDraw, x: int, y: int, color: tuple[int, int, int, int]) -> None:
    if 0 <= x < WIDTH and 0 <= y < HEIGHT:
        draw.point((x, y), fill=color)


def draw_sphere(
    draw: ImageDraw.ImageDraw,
    cx: int,
    cy: int,
    rx: float,
    ry: float,
    body_dark=BOMB_DARK,
    body_mid=BOMB_BLACK,
    body_light=BOMB_SHADE,
    highlight=HIGHLIGHT,
) -> None:
    for y in range(HEIGHT):
        for x in range(WIDTH):
            nx = (x - cx) / rx
            ny = (y - cy) / ry
            d = nx * nx + ny * ny
            if d <= 1.0:
                if nx <= -0.35 and ny <= -0.35 and d >= 0.42:
                    color = highlight
                elif nx <= -0.15 and ny <= -0.15:
                    color = body_light
                elif nx >= 0.45 or ny >= 0.55:
                    color = body_dark
                else:
                    color = body_mid
                put(draw, x, y, color)
            elif d <= 1.28:
                put(draw, x, y, OUTLINE)

    # Specular dot
    put(draw, cx - int(rx * 0.45), cy - int(ry * 0.45), highlight)
    put(draw, cx - int(rx * 0.35), cy - int(ry * 0.55), highlight)


def draw_cap(draw: ImageDraw.ImageDraw, cx: int, top_y: int, width: int = 5) -> None:
    half = width // 2
    for x in range(cx - half, cx + half + 1):
        put(draw, x, top_y, BOMB_SHADE if x < cx else BOMB_DARK)
        put(draw, x, top_y + 1, BOMB_SHADE if x < cx else BOMB_DARK)
    for x in range(cx - half - 1, cx + half + 2):
        put(draw, x, top_y - 1, OUTLINE)
        put(draw, x, top_y + 2, OUTLINE)
    for y in range(top_y, top_y + 2):
        put(draw, cx - half - 1, y, OUTLINE)
        put(draw, cx + half + 1, y, OUTLINE)


def draw_fuse(img: Image.Image, draw: ImageDraw.ImageDraw, coords: list[tuple[int, int]]) -> None:
    for idx, (x, y) in enumerate(coords):
        put(draw, x, y, FUSE_TAN if idx % 2 == 0 else FUSE_DARK)
    for x, y in coords:
        for ox, oy in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
            if 0 <= ox < WIDTH and 0 <= oy < HEIGHT and (ox, oy) not in coords:
                if img.getpixel((ox, oy)) == TRANSPARENT:
                    put(draw, ox, oy, OUTLINE)


def draw_spark(draw: ImageDraw.ImageDraw, sx: int, sy: int, frame: int, big: bool = False) -> None:
    # 4-frame flickering spark pattern
    if frame % 2 == 0:
        outer = [(sx - 2, sy), (sx + 2, sy), (sx, sy - 2), (sx, sy + 2)]
        mid = [(sx - 1, sy), (sx + 1, sy), (sx, sy - 1), (sx, sy + 1)]
    else:
        outer = [(sx - 2, sy - 2), (sx + 2, sy - 2), (sx - 2, sy + 2), (sx + 2, sy + 2)]
        mid = [(sx - 1, sy - 1), (sx + 1, sy - 1), (sx - 1, sy + 1), (sx + 1, sy + 1)]

    if big:
        outer += [(sx - 3, sy), (sx + 3, sy), (sx, sy - 3), (sx, sy + 3)] if frame % 2 == 1 else []

    for x, y in outer:
        put(draw, x, y, SPARK_RED if frame in (0, 2) else SPARK_ORANGE)
    for x, y in mid:
        put(draw, x, y, SPARK_YELLOW)
    put(draw, sx, sy, SPARK_WHITE)


def generate_normal_bomb_frame(frame: int) -> Image.Image:
    img = Image.new("RGBA", (WIDTH, HEIGHT), TRANSPARENT)
    draw = ImageDraw.Draw(img)

    # Subtle squash/stretch pulse across 4 frames
    pulse = [(7.5, 7.5), (8.0, 7.5), (8.0, 8.0), (7.5, 8.0)][frame]
    cx, cy = 15, 19
    draw_sphere(draw, cx, cy, pulse[0], pulse[1])

    cap_y = int(cy - pulse[1] - 1)
    draw_cap(draw, cx, cap_y, width=5)

    fuse_coords = [
        (cx, cap_y - 2),
        (cx, cap_y - 3),
        (cx + 1, cap_y - 4),
        (cx + 2, cap_y - 5),
        (cx + 3, cap_y - 5),
        (cx + 4, cap_y - 4),
    ]
    draw_fuse(img, draw, fuse_coords)
    draw_spark(draw, fuse_coords[-1][0] + 1, fuse_coords[-1][1], frame, big=False)
    return img


def generate_pumped_bomb_frame(frame: int) -> Image.Image:
    img = Image.new("RGBA", (WIDTH, HEIGHT), TRANSPARENT)
    draw = ImageDraw.Draw(img)

    # Stronger breathing pulse for high-power bomb
    pulse = [(8.5, 8.5), (9.2, 8.5), (9.5, 9.2), (8.8, 9.0)][frame]
    cx, cy = 15, 19
    draw_sphere(draw, cx, cy, pulse[0], pulse[1])

    # Crimson/glowing vertical + horizontal reinforcement bands
    band_color = PUMP_GLOW if frame == 2 else PUMP_RED
    for x in range(cx - 8, cx + 9):
        if img.getpixel((x, cy)) not in (TRANSPARENT, OUTLINE):
            put(draw, x, cy, band_color)
            if cy + 1 < HEIGHT and img.getpixel((x, cy + 1)) not in (TRANSPARENT, OUTLINE):
                put(draw, x, cy + 1, PUMP_RED_DARK)

    # Center core emblem that pulses brighter on frames 1 & 2
    core_color = SPARK_YELLOW if frame == 2 else (PUMP_GLOW if frame in (1, 3) else PUMP_RED)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            put(draw, cx + dx, cy + dy, core_color if abs(dx) + abs(dy) <= 1 else OUTLINE)

    cap_y = int(cy - pulse[1] - 1)
    draw_cap(draw, cx, cap_y, width=7)

    fuse_coords = [
        (cx, cap_y - 2),
        (cx + 1, cap_y - 3),
        (cx + 2, cap_y - 4),
        (cx + 3, cap_y - 4),
        (cx + 4, cap_y - 3),
    ]
    draw_fuse(img, draw, fuse_coords)
    draw_spark(draw, fuse_coords[-1][0] + 1, fuse_coords[-1][1], frame, big=True)
    return img


def generate_remote_bomb_frame(frame: int) -> Image.Image:
    img = Image.new("RGBA", (WIDTH, HEIGHT), TRANSPARENT)
    draw = ImageDraw.Draw(img)

    # Slight mechanical hover/bob on frames 1 & 2
    bob = 1 if frame in (1, 2) else 0
    cx, cy = 15, 19 - bob
    draw_sphere(
        draw,
        cx,
        cy,
        8.0,
        7.5,
        body_dark=BOMB_DARK,
        body_mid=BOMB_BLACK,
        body_light=METAL_DARK,
        highlight=METAL_LIGHT,
    )

    # Metallic collar
    cap_y = cy - 9
    draw_cap(draw, cx, cap_y, width=7)

    # Antenna mast
    for y in range(cap_y - 5, cap_y - 1):
        put(draw, cx, y, METAL_LIGHT)
        put(draw, cx - 1, y, OUTLINE)
        put(draw, cx + 1, y, OUTLINE)

    # Blinking antenna tip LED + radio wave rings
    led_on = frame in (1, 2)
    tip_y = cap_y - 6
    put(draw, cx, tip_y, LED_GLOW if frame == 2 else (LED_ON if led_on else LED_OFF))
    for ox, oy in ((cx - 1, tip_y), (cx + 1, tip_y), (cx, tip_y - 1)):
        put(draw, ox, oy, OUTLINE)

    if frame == 1:
        # Small signal arc
        for sx, sy in [(cx - 3, tip_y), (cx + 3, tip_y), (cx - 2, tip_y - 2), (cx + 2, tip_y - 2)]:
            put(draw, sx, sy, SIGNAL_CYAN)
    elif frame == 2:
        # Wider signal arc
        for sx, sy in [(cx - 5, tip_y), (cx + 5, tip_y), (cx - 4, tip_y - 2), (cx + 4, tip_y - 2), (cx, tip_y - 4)]:
            put(draw, sx, sy, SIGNAL_CYAN)

    # Front chest blinking LED panel
    panel_color = LED_ON if led_on else LED_OFF
    for dx in (-2, -1, 0, 1, 2):
        put(draw, cx + dx, cy, OUTLINE)
    for dx in (-1, 0, 1):
        put(draw, cx + dx, cy - 1, OUTLINE)
        put(draw, cx + dx, cy + 1, OUTLINE)
    put(draw, cx - 1, cy, panel_color)
    put(draw, cx, cy, LED_GLOW if frame == 2 else panel_color)
    put(draw, cx + 1, cy, panel_color)

    return img


def save_bomb_animation(name: str, frame_generator, scale_preview: int = 8) -> None:
    bomb_dir = os.path.join(OUT_DIR, name)
    os.makedirs(bomb_dir, exist_ok=True)

    frames = [frame_generator(i) for i in range(4)]

    # 1. Save individual 32x32 frames
    for idx, frame in enumerate(frames):
        frame.save(os.path.join(bomb_dir, f"{name}_frame_{idx}.png"))

    # 2. Save 128x32 horizontal spritesheet
    sheet = Image.new("RGBA", (WIDTH * 4, HEIGHT), TRANSPARENT)
    for idx, frame in enumerate(frames):
        sheet.paste(frame, (idx * WIDTH, 0))
    sheet.save(os.path.join(bomb_dir, f"{name}_spritesheet.png"))

    # 3. Save zoomed animated GIF for quick preview
    scaled_frames = [
        f.resize((WIDTH * scale_preview, HEIGHT * scale_preview), Image.Resampling.NEAREST)
        for f in frames
    ]
    scaled_frames[0].save(
        os.path.join(bomb_dir, f"{name}_preview.gif"),
        save_all=True,
        append_images=scaled_frames[1:],
        duration=180,
        loop=0,
        disposal=2,
    )


if __name__ == "__main__":
    os.makedirs(OUT_DIR, exist_ok=True)

    bomb_generators = {
        "normal_bomb": generate_normal_bomb_frame,
        "pumped_bomb": generate_pumped_bomb_frame,
        "remote_bomb": generate_remote_bomb_frame,
    }

    for bomb_name, generator in bomb_generators.items():
        save_bomb_animation(bomb_name, generator)
        print(f"Generated 4 frames, spritesheet, and GIF for: {bomb_name}")

    print(f"\nAll assets saved inside ./{OUT_DIR}/")
