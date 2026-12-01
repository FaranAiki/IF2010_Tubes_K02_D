# Dibuat oleh Gemini NEON
import os
from PIL import Image, ImageDraw

SIZE = 32
OUT_DIR = "powerup_sprites"

TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (18, 18, 26, 255)
SHADOW = (0, 0, 0, 70)
WHITE = (255, 255, 255, 255)
SPARKLE = (255, 245, 160, 255)


def px(draw: ImageDraw.ImageDraw, x: int, y: int, color) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        draw.point((x, y), fill=color)


def rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, color) -> None:
    draw.rectangle([x0, y0, x1, y1], fill=color)


def draw_badge_base(
    bg_main: tuple[int, int, int, int],
    bg_dark: tuple[int, int, int, int],
    bg_light: tuple[int, int, int, int],
    frame: int,
) -> tuple[Image.Image, ImageDraw.ImageDraw, int]:
    """Membuat bingkai lencana power-up 32x32 yang melayang dan berkilau."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    bob = [0, -1, -2, -1][frame]
    # Bayangan di bawah (mengecil saat naik)
    shrink = abs(bob)
    d.ellipse([9 + shrink, 27, 22 - shrink, 30], fill=SHADOW)

    x0, y0, x1, y1 = 6, 6 + bob, 25, 25 + bob
    # Outline luar
    rect(d, x0 - 1, y0, x1 + 1, y1, OUTLINE)
    rect(d, x0, y0 - 1, x1, y1 + 1, OUTLINE)

    # Isi lencana
    rect(d, x0, y0, x1, y1, bg_main)
    # Bevel atas-kiri (terang) & bawah-kanan (gelap)
    d.line([(x0, y0), (x1, y0)], fill=bg_light)
    d.line([(x0, y0), (x0, y1)], fill=bg_light)
    d.line([(x0, y1), (x1, y1)], fill=bg_dark)
    d.line([(x1, y0), (x1, y1)], fill=bg_dark)

    # Efek kilau diagonal bergerak sesuai frame
    shine_offset = frame * 4
    for i in range(4):
        sx = x0 + 2 + shine_offset + i
        sy = y0 + 2 + i
        if x0 < sx < x1 and y0 < sy < y1:
            px(d, sx, sy, bg_light)

    return img, d, bob


def add_floating_sparkles(d: ImageDraw.ImageDraw, frame: int) -> None:
    coords_by_frame = [
        [(4, 6), (27, 22)],
        [(26, 5), (5, 21)],
        [(5, 11), (26, 15)],
        [(25, 24), (6, 4)],
    ]
    for sx, sy in coords_by_frame[frame]:
        px(d, sx, sy, SPARKLE if frame % 2 == 0 else WHITE)


# 1. Bomb Up (+) - Meningkatkan bombCapacity
def draw_powerup_bomb_up(frame: int) -> Image.Image:
    img, d, bob = draw_badge_base(
        bg_main=(52, 92, 178, 255),
        bg_dark=(30, 56, 120, 255),
        bg_light=(108, 154, 238, 255),
        frame=frame,
    )
    cy = 17 + bob
    # Bom mini hitam
    d.ellipse([10, cy - 5, 20, cy + 5], fill=(32, 34, 44, 255), outline=OUTLINE)
    px(d, 13, cy - 3, (145, 155, 185, 255))
    rect(d, 14, cy - 7, 16, cy - 5, (75, 80, 96, 255))
    # Sumbu + percikan
    d.line([(15, cy - 7), (18, cy - 9)], fill=(210, 170, 115, 255))
    spark_col = (255, 235, 85, 255) if frame % 2 == 0 else (255, 110, 45, 255)
    rect(d, 18, cy - 10, 19, cy - 9, spark_col)
    # Tanda '+' hijau/putih di pojok kanan bawah
    rect(d, 20, cy + 1, 22, cy + 5, WHITE)
    rect(d, 19, cy + 2, 23, cy + 4, WHITE)
    px(d, 21, cy + 3, (75, 225, 115, 255))

    add_floating_sparkles(d, frame)
    return img


# 2. Fire Up (f) - Meningkatkan blastRange
def draw_powerup_fire_up(frame: int) -> Image.Image:
    img, d, bob = draw_badge_base(
        bg_main=(196, 62, 42, 255),
        bg_dark=(130, 34, 24, 255),
        bg_light=(245, 128, 86, 255),
        frame=frame,
    )
    flicker = 1 if frame in (1, 3) else 0
    cy = 16 + bob
    # Lidah api luar (oranye)
    d.polygon(
        [(16, cy - 8 - flicker), (22, cy), (20, cy + 6), (12, cy + 6), (10, cy)],
        fill=(255, 145, 35, 255),
        outline=OUTLINE,
    )
    # Api tengah (kuning)
    d.polygon(
        [(16, cy - 4 - flicker), (19, cy + 1), (18, cy + 5), (14, cy + 5), (13, cy + 1)],
        fill=(255, 228, 70, 255),
    )
    # Inti putih
    rect(d, 15, cy + 2, 17, cy + 4, WHITE)

    add_floating_sparkles(d, frame)
    return img


# 3. Speed Up (s) - Meningkatkan kecepatan gerak
def draw_powerup_speed_up(frame: int) -> Image.Image:
    img, d, bob = draw_badge_base(
        bg_main=(42, 158, 138, 255),
        bg_dark=(24, 102, 92, 255),
        bg_light=(108, 225, 205, 255),
        frame=frame,
    )
    cy = 16 + bob
    # Petir kuning-emas (ikon kecepatan)
    bolt = [
        (18, cy - 7),
        (11, cy + 1),
        (15, cy + 1),
        (13, cy + 7),
        (21, cy - 1),
        (17, cy - 1),
    ]
    d.polygon(bolt, fill=(255, 222, 55, 255), outline=OUTLINE)
    # Kilau di dalam petir
    if frame % 2 == 0:
        d.line([(16, cy - 4), (14, cy)], fill=WHITE)
    else:
        d.line([(18, cy), (15, cy + 4)], fill=WHITE)

    add_floating_sparkles(d, frame)
    return img


# 4. Remote Detonator (r) - Membuka kemampuan Remote Bomb
def draw_powerup_remote_detonator(frame: int) -> Image.Image:
    img, d, bob = draw_badge_base(
        bg_main=(108, 66, 168, 255),
        bg_dark=(68, 38, 114, 255),
        bg_light=(166, 122, 225, 255),
        frame=frame,
    )
    cy = 16 + bob
    # Antena
    d.line([(18, cy - 8), (18, cy - 3)], fill=(195, 205, 220, 255), width=2)
    # Sinyal berkedip di ujung antena
    if frame in (1, 2):
        px(d, 15, cy - 8, (90, 235, 255, 255))
        px(d, 21, cy - 8, (90, 235, 255, 255))
        px(d, 18, cy - 10, (90, 235, 255, 255))
    # Badan remote kontrol
    rect(d, 11, cy - 3, 20, cy + 6, (54, 60, 74, 255))
    d.rectangle([11, cy - 3, 20, cy + 6], outline=OUTLINE)
    # Layar kecil cyan
    rect(d, 13, cy - 1, 18, cy, (95, 220, 245, 255))
    # Tombol merah besar detonator
    btn_col = (255, 95, 95, 255) if frame % 2 == 0 else (220, 35, 45, 255)
    rect(d, 14, cy + 2, 17, cy + 4, btn_col)

    add_floating_sparkles(d, frame)
    return img


# 5. Heart (h) - Menambah nyawa player
def draw_powerup_heart(frame: int) -> Image.Image:
    img, d, bob = draw_badge_base(
        bg_main=(206, 68, 118, 255),
        bg_dark=(138, 36, 76, 255),
        bg_light=(248, 136, 178, 255),
        frame=frame,
    )
    cy = 16 + bob
    pulse = 1 if frame == 2 else 0
    heart_col = (255, 65, 85, 255) if pulse else (238, 42, 68, 255)

    # Bentuk hati pixel-art
    d.ellipse([9 - pulse, cy - 5 - pulse, 16, cy + 1], fill=heart_col)
    d.ellipse([15, cy - 5 - pulse, 22 + pulse, cy + 1], fill=heart_col)
    d.polygon(
        [(9 - pulse, cy - 1), (22 + pulse, cy - 1), (16, cy + 6 + pulse)],
        fill=heart_col,
    )
    # Kilau hati
    rect(d, 11, cy - 3, 12, cy - 2, WHITE)

    add_floating_sparkles(d, frame)
    return img


def save_anim(folder: str, name: str, frames: list[Image.Image], scale: int = 6) -> None:
    os.makedirs(folder, exist_ok=True)
    sheet = Image.new("RGBA", (SIZE * 4, SIZE), TRANSPARENT)
    for i, f in enumerate(frames):
        f.save(os.path.join(folder, f"{name}_{i}.png"))
        sheet.paste(f, (i * SIZE, 0))
    sheet.save(os.path.join(folder, f"{name}_sheet.png"))

    zoomed = [f.resize((SIZE * scale, SIZE * scale), Image.Resampling.NEAREST) for f in frames]
    zoomed[0].save(
        os.path.join(folder, f"{name}_preview.gif"),
        save_all=True,
        append_images=zoomed[1:],
        duration=180,
        loop=0,
        disposal=2,
    )


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)

    specs = {
        "powerup_bomb_up": draw_powerup_bomb_up,
        "powerup_fire_up": draw_powerup_fire_up,
        "powerup_speed_up": draw_powerup_speed_up,
        "powerup_remote_detonator": draw_powerup_remote_detonator,
        "powerup_heart": draw_powerup_heart,
    }

    master = Image.new("RGBA", (SIZE * 4, SIZE * len(specs)), TRANSPARENT)
    for row_idx, (name, fn) in enumerate(specs.items()):
        frames = [fn(i) for i in range(4)]
        save_anim(os.path.join(OUT_DIR, name), name, frames)
        for col_idx, f in enumerate(frames):
            master.paste(f, (col_idx * SIZE, row_idx * SIZE))

    master.save(os.path.join(OUT_DIR, "powerups_master_sheet.png"))
    master.resize((master.width * 4, master.height * 4), Image.Resampling.NEAREST).save(
        os.path.join(OUT_DIR, "powerups_master_preview.png")
    )
    print(f"Berhasil generate {len(specs)} power-up (4 frame/animasi) di ./{OUT_DIR}/")


if __name__ == "__main__":
    main()
