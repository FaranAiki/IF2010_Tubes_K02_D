# Dibuat oleh Gemini Neon AI
import os
from PIL import Image, ImageDraw

SIZE = 32
OUT_DIR = "effect_sprites"

TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (24, 16, 20, 255)

# Palet Explosion
EXP_OUTER = (218, 52, 28, 255)
EXP_MID = (255, 138, 32, 255)
EXP_INNER = (255, 228, 72, 255)
EXP_CORE = (255, 252, 225, 255)
SMOKE = (115, 108, 118, 200)


def px(draw: ImageDraw.ImageDraw, x: int, y: int, color) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        draw.point((x, y), fill=color)


def rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, color) -> None:
    draw.rectangle([x0, y0, x1, y1], fill=color)


# ==========================================
# 1. EXPLOSION (F03) - 4 frame (mekar -> puncak -> menyusut -> asap)
# ==========================================

def draw_explosion_center(frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    cx, cy = 16, 16

    if frame == 3:
        # Frame terakhir: sisa asap & percikan kecil
        for bx, by, r in [(10, 11, 4), (21, 12, 4), (13, 21, 5), (21, 20, 3)]:
            d.ellipse([bx - r, by - r, bx + r, by + r], fill=SMOKE)
        d.ellipse([13, 13, 19, 19], fill=EXP_MID)
        return img

    r_out = [10, 14, 12][frame]
    r_mid = [7, 11, 8][frame]
    r_in = [4, 7, 5][frame]

    # Lidah api 4 arah agar menyambung mulus dengan segmen lurus
    band = [6, 10, 7][frame]
    rect(d, 0, cy - band, 31, cy + band, EXP_OUTER)
    rect(d, cx - band, 0, cx + band, 31, EXP_OUTER)
    d.ellipse([cx - r_out, cy - r_out, cx + r_out, cy + r_out], fill=EXP_OUTER)

    band_m = max(2, band - 3)
    rect(d, 0, cy - band_m, 31, cy + band_m, EXP_MID)
    rect(d, cx - band_m, 0, cx + band_m, 31, EXP_MID)
    d.ellipse([cx - r_mid, cy - r_mid, cx + r_mid, cy + r_mid], fill=EXP_MID)

    d.ellipse([cx - r_in, cy - r_in, cx + r_in, cy + r_in], fill=EXP_INNER)
    if frame == 1:
        d.ellipse([cx - 3, cy - 3, cx + 3, cy + 3], fill=EXP_CORE)
    return img


def draw_explosion_horizontal(frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    cy = 16

    if frame == 3:
        for x in (6, 16, 26):
            d.ellipse([x - 4, cy - 4, x + 4, cy + 4], fill=SMOKE)
        rect(d, 0, cy - 2, 31, cy + 2, EXP_MID)
        return img

    w_out = [6, 10, 7][frame]
    w_mid = [4, 7, 4][frame]
    w_in = [2, 4, 2][frame]

    rect(d, 0, cy - w_out, 31, cy + w_out, EXP_OUTER)
    rect(d, 0, cy - w_mid, 31, cy + w_mid, EXP_MID)
    rect(d, 0, cy - w_in, 31, cy + w_in, EXP_INNER)
    if frame == 1:
        rect(d, 0, cy - 1, 31, cy + 1, EXP_CORE)
    return img


def draw_explosion_vertical(frame: int) -> Image.Image:
    return draw_explosion_horizontal(frame).rotate(90)


def draw_explosion_end_right(frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    cy = 16

    if frame == 3:
        d.ellipse([4, cy - 4, 14, cy + 4], fill=SMOKE)
        d.ellipse([14, cy - 3, 22, cy + 3], fill=SMOKE)
        return img

    w_out = [6, 10, 7][frame]
    w_mid = [4, 7, 4][frame]
    w_in = [2, 4, 2][frame]
    tip_x = [24, 29, 25][frame]

    rect(d, 0, cy - w_out, tip_x - w_out, cy + w_out, EXP_OUTER)
    d.ellipse([tip_x - 2 * w_out, cy - w_out, tip_x, cy + w_out], fill=EXP_OUTER)

    rect(d, 0, cy - w_mid, tip_x - w_mid - 2, cy + w_mid, EXP_MID)
    d.ellipse([tip_x - 2 * w_mid - 2, cy - w_mid, tip_x - 2, cy + w_mid], fill=EXP_MID)

    rect(d, 0, cy - w_in, tip_x - w_in - 5, cy + w_in, EXP_INNER)
    if frame == 1:
        rect(d, 0, cy - 1, tip_x - 8, cy + 1, EXP_CORE)
    return img


def draw_explosion_end(direction: str, frame: int) -> Image.Image:
    base = draw_explosion_end_right(frame)
    angles = {"right": 0, "up": 90, "left": 180, "down": 270}
    return base.rotate(angles[direction])


# ==========================================
# 2. WARNING INDICATOR (!) - F05.3.1 & F07.2
# ==========================================

def draw_warning_tile(frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    alpha = [110, 175, 130, 80][frame]
    border_col = (255, 60, 50, 255) if frame % 2 == 0 else (255, 210, 55, 255)
    fill_col = (255, 55, 45, alpha)

    # Kotak peringatan semi-transparan di atas tile
    rect(d, 2, 2, 29, 29, fill_col)
    d.rectangle([1, 1, 30, 30], outline=border_col, width=2)

    # Simbol tanda seru '!' di tengah
    excl_col = (255, 245, 110, 255) if frame in (1, 2) else (255, 255, 255, 255)
    y_shift = -1 if frame == 1 else 0
    rect(d, 14, 7 + y_shift, 17, 18 + y_shift, excl_col)
    d.rectangle([14, 7 + y_shift, 17, 18 + y_shift], outline=OUTLINE)
    rect(d, 14, 21 + y_shift, 17, 24 + y_shift, excl_col)
    d.rectangle([14, 21 + y_shift, 17, 24 + y_shift], outline=OUTLINE)

    return img


# ==========================================
# 3. EFEK SERANGAN BOSS & HANCURNYA BLOCK
# ==========================================

def draw_boss_fire(frame: int) -> Image.Image:
    """Efek api untuk Draco Fire Breath."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    shift = [0, -2, 1, -1][frame]
    d.ellipse([4, 6 + shift, 27, 28], fill=(235, 68, 28, 235))
    d.ellipse([8, 10 + shift, 24, 26], fill=(255, 158, 38, 245))
    d.ellipse([11, 14 + shift, 21, 24], fill=(255, 235, 95, 255))
    return img


def draw_boss_bubble(frame: int) -> Image.Image:
    """Efek gelembung air untuk Leviathan Bubble Attack."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    r = [8, 9, 10, 9][frame]
    cx, cy = 16, 16 + ([0, -1, 0, 1][frame])
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(70, 185, 245, 185), outline=(185, 242, 255, 255), width=2)
    rect(d, cx - 4, cy - 5, cx - 2, cy - 3, (255, 255, 255, 240))
    px(d, cx - 5, cy - 2, (255, 255, 255, 200))
    return img


def draw_boss_beam(horizontal: bool, frame: int) -> Image.Image:
    """Efek sinar energi untuk Hades Beam, Cerberus Laser Sweep, dan Altair Vega/X-Beam."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    w = [5, 8, 7, 4][frame]
    cy = 16
    rect(d, 0, cy - w, 31, cy + w, (185, 55, 245, 220))
    rect(d, 0, cy - max(2, w - 3), 31, cy + max(2, w - 3), (110, 230, 255, 245))
    rect(d, 0, cy - 1, 31, cy + 1, (255, 255, 255, 255))
    return img if horizontal else img.rotate(90)


def draw_boss_shockwave(frame: int) -> Image.Image:
    """Efek gelombang kejut untuk Wing Gust, Tail Splash, Ground Slam, dan Jump Slam."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    r = [5, 9, 13, 15][frame]
    alpha = [240, 220, 170, 100][frame]
    d.ellipse([16 - r, 16 - r, 16 + r, 16 + r], outline=(245, 225, 120, alpha), width=3)
    if r > 6:
        r2 = r - 4
        d.ellipse([16 - r2, 16 - r2, 16 + r2, 16 + r2], outline=(255, 255, 255, alpha // 2), width=1)
    return img


def draw_block_destroy(frame: int) -> Image.Image:
    """Efek pecahan bata/batu saat Destructible atau Reinforced Block hancur."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    spread = frame * 3
    size = max(2, 5 - frame)
    brick = (158, 92, 62, max(60, 255 - frame * 55))
    dust = (170, 160, 155, max(40, 180 - frame * 40))

    # 4 pecahan menyebar ke sudut
    chunks = [
        (11 - spread, 11 - spread),
        (20 + spread - size, 11 - spread),
        (11 - spread, 20 + spread - size),
        (20 + spread - size, 20 + spread - size),
    ]
    for cx, cy in chunks:
        rect(d, cx, cy, cx + size, cy + size, brick)
    # Debu di tengah
    d.ellipse([12 - frame, 12 - frame, 20 + frame, 20 + frame], fill=dust)
    return img


# ==========================================
# EXPORT PIPELINE
# ==========================================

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
        duration=125,  # 4 frame x 125ms = 0.5 detik (sesuai durasi Explosion F03)
        loop=0,
        disposal=2,
    )


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)

    specs = {
        "explosion_center": draw_explosion_center,
        "explosion_horizontal": draw_explosion_horizontal,
        "explosion_vertical": draw_explosion_vertical,
        "explosion_end_up": lambda i: draw_explosion_end("up", i),
        "explosion_end_down": lambda i: draw_explosion_end("down", i),
        "explosion_end_left": lambda i: draw_explosion_end("left", i),
        "explosion_end_right": lambda i: draw_explosion_end("right", i),
        "warning_tile": draw_warning_tile,
        "boss_fire": draw_boss_fire,
        "boss_bubble": draw_boss_bubble,
        "boss_beam_h": lambda i: draw_boss_beam(True, i),
        "boss_beam_v": lambda i: draw_boss_beam(False, i),
        "boss_shockwave": draw_boss_shockwave,
        "block_destroy": draw_block_destroy,
    }

    master = Image.new("RGBA", (SIZE * 4, SIZE * len(specs)), TRANSPARENT)
    for row_idx, (name, fn) in enumerate(specs.items()):
        frames = [fn(i) for i in range(4)]
        save_anim(os.path.join(OUT_DIR, name), name, frames)
        for col_idx, f in enumerate(frames):
            master.paste(f, (col_idx * SIZE, row_idx * SIZE))

    master.save(os.path.join(OUT_DIR, "effects_master_sheet.png"))
    master.resize((master.width * 3, master.height * 3), Image.Resampling.NEAREST).save(
        os.path.join(OUT_DIR, "effects_master_preview.png")
    )
    print(f"Berhasil generate {len(specs)} efek (4 frame/animasi) di ./{OUT_DIR}/")


if __name__ == "__main__":
    main()
