# Dibuat oleh Gemini Neon
import os
from PIL import Image, ImageDraw

SIZE = 32
OUT_DIR = "enemy_sprites"

TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (18, 18, 26, 255)
SHADOW = (0, 0, 0, 80)


def px(draw: ImageDraw.ImageDraw, x: int, y: int, color) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        draw.point((x, y), fill=color)


def rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, color) -> None:
    draw.rectangle([x0, y0, x1, y1], fill=color)


def add_outline(img: Image.Image) -> Image.Image:
    src = img.load()
    out = img.copy()
    dst = out.load()
    for y in range(SIZE):
        for x in range(SIZE):
            if src[x, y][3] == 0:
                for ox, oy in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= ox < SIZE and 0 <= oy < SIZE and src[ox, oy][3] >= 200:
                        dst[x, y] = OUTLINE
                        break
    return out


def with_shadow(img: Image.Image, width: int = 16, y_off: int = 0) -> Image.Image:
    base = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(base)
    half = width // 2
    d.ellipse([16 - half, 27, 16 + half, 30], fill=SHADOW)
    base.alpha_composite(img, dest=(0, y_off))
    return base


def apply_boss_state(img: Image.Image, state: str, frame: int) -> Image.Image:
    """Memberi efek visual untuk state 'attack' (aura merah/oranye) dan 'vulnerable' (kedip biru/putih)."""
    if state == "idle":
        return img
    out = img.copy()
    p = out.load()
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = p[x, y]
            if a == 0:
                continue
            if state == "attack" and frame in (1, 2):
                p[x, y] = (min(255, r + 55), max(0, g - 10), max(0, b - 10), a)
            elif state == "vulnerable":
                if frame % 2 == 1:
                    p[x, y] = (min(255, r + 95), min(255, g + 115), min(255, b + 140), a)
                else:
                    p[x, y] = (max(0, r - 35), max(0, g - 25), min(255, b + 40), a)
    return out


# ==========================================
# NORMAL ENEMIES
# ==========================================

def draw_patrol_enemy(frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    bob = [0, 1, 0, -1][frame]
    squash = 1 if frame == 1 else 0

    body = (118, 72, 168, 255)
    body_dark = (82, 46, 124, 255)
    body_hi = (162, 118, 212, 255)
    eye_w = (245, 245, 255, 255)
    pupil = (25, 20, 35, 255)

    y0 = 11 + bob + squash
    d.ellipse([8 - squash, y0, 23 + squash, 26], fill=body)
    rect(d, 9, 22, 22, 26, body_dark)
    rect(d, 11, y0 + 2, 15, y0 + 4, body_hi)

    # Kaki kecil bergantian
    l_leg = -1 if frame == 0 else (1 if frame == 2 else 0)
    r_leg = -l_leg
    rect(d, 10, 25 + l_leg, 13, 27 + l_leg, body_dark)
    rect(d, 18, 25 + r_leg, 21, 27 + r_leg, body_dark)

    # Mata
    rect(d, 11, y0 + 5, 13, y0 + 7, eye_w)
    rect(d, 18, y0 + 5, 20, y0 + 7, eye_w)
    px(d, 12, y0 + 6, pupil)
    px(d, 19, y0 + 6, pupil)

    return with_shadow(add_outline(img), width=14)


def draw_chase_enemy(frame: int, aggro: bool = False) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    bob = [0, -1, 0, -2][frame] if aggro else [0, 1, 0, 0][frame]

    body = (186, 54, 58, 255) if aggro else (70, 102, 158, 255)
    dark = (128, 30, 38, 255) if aggro else (46, 68, 112, 255)
    spike = (245, 150, 65, 255) if aggro else (130, 170, 220, 255)
    eye = (255, 230, 70, 255) if aggro else (235, 245, 255, 255)

    cy = 18 + bob
    # Duri di sekitar tubuh
    for sx, sy in [(15, cy - 9), (7, cy - 4), (24, cy - 4), (7, cy + 4), (24, cy + 4)]:
        rect(d, sx - 1, sy - 1, sx + 1, sy + 1, spike)

    # Tubuh utama
    d.ellipse([8, cy - 7, 23, cy + 7], fill=body)
    d.ellipse([10, cy + 1, 21, cy + 7], fill=dark)

    # Satu mata besar di tengah
    d.ellipse([12, cy - 4, 19, cy + 2], fill=eye)
    px_off = [-1, 0, 1, 0][frame]
    rect(d, 15 + px_off, cy - 2, 16 + px_off, cy, (20, 15, 25, 255))

    return with_shadow(add_outline(img), width=14)


def draw_hatchling(frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    bob = frame % 2
    body = (145, 215, 235, 255)
    dark = (80, 145, 175, 255)
    eye = (255, 65, 75, 255)

    cy = 20 + bob
    d.ellipse([11, cy - 4, 20, cy + 3], fill=body)
    rect(d, 12, cy + 1, 19, cy + 3, dark)
    # 4 kaki laba-laba kecil
    shift = 1 if frame in (1, 3) else 0
    for dx in (-5, -3, 3, 5):
        rect(d, 15 + dx, cy + 1 + shift, 16 + dx, cy + 4, dark)
    px(d, 13, cy - 1, eye)
    px(d, 18, cy - 1, eye)

    return with_shadow(add_outline(img), width=10)


# ==========================================
# BOSS ENEMIES
# ==========================================

def draw_boss_draco(frame: int, state: str) -> Image.Image:
    """Boss Green Garden - Naga bersayap."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    wing_up = frame in (1, 2)
    bob = -1 if wing_up else 0

    green = (46, 152, 76, 255)
    dark = (28, 102, 52, 255)
    belly = (232, 198, 92, 255)
    horn = (225, 220, 195, 255)
    fire = (255, 110, 35, 255)

    # Sayap kiri & kanan
    wy = 7 if wing_up else 13
    d.polygon([(11, 14 + bob), (2, wy), (4, wy + 8), (11, 20 + bob)], fill=dark)
    d.polygon([(20, 14 + bob), (29, wy), (27, wy + 8), (20, 20 + bob)], fill=dark)

    # Badan & perut
    d.ellipse([9, 12 + bob, 22, 26 + bob], fill=green)
    d.ellipse([12, 15 + bob, 19, 25 + bob], fill=belly)

    # Kepala & tanduk
    rect(d, 10, 5 + bob, 21, 13 + bob, green)
    rect(d, 9, 2 + bob, 11, 5 + bob, horn)
    rect(d, 20, 2 + bob, 22, 5 + bob, horn)

    # Mata & mulut api saat attack
    rect(d, 12, 8 + bob, 13, 9 + bob, (255, 225, 60, 255))
    rect(d, 18, 8 + bob, 19, 9 + bob, (255, 225, 60, 255))
    if state == "attack":
        rect(d, 14, 11 + bob, 17, 13 + bob, fire)

    img = apply_boss_state(add_outline(img), state, frame)
    return with_shadow(img, width=20)


def draw_boss_leviathan(frame: int, state: str) -> Image.Image:
    """Boss Blue Resort - Makhluk air berukuran besar."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    wave = [0, -1, 0, 1][frame]

    blue = (34, 118, 196, 255)
    deep = (20, 72, 138, 255)
    fin = (95, 215, 245, 255)
    lure = (255, 240, 110, 255)

    # Sirip samping
    d.polygon([(8, 15 + wave), (2, 11), (3, 21), (9, 21 + wave)], fill=fin)
    d.polygon([(23, 15 + wave), (29, 11), (28, 21), (22, 21 + wave)], fill=fin)

    # Tubuh ular laut melengkung
    d.ellipse([7, 9 + wave, 24, 25 + wave], fill=blue)
    d.ellipse([10, 18 + wave, 21, 26 + wave], fill=deep)
    # Sisik perut
    for y in (16, 19, 22):
        rect(d, 13, y + wave, 18, y + 1 + wave, fin)

    # Antena angler bercahaya di atas kepala
    d.line([(16, 9 + wave), (16, 4 + wave), (20, 4 + wave)], fill=fin)
    rect(d, 19, 3 + wave, 21, 5 + wave, lure if frame % 2 == 0 else (255, 255, 220, 255))

    # Mata tajam
    rect(d, 11, 12 + wave, 13, 13 + wave, (255, 70, 80, 255))
    rect(d, 18, 12 + wave, 20, 13 + wave, (255, 70, 80, 255))

    img = apply_boss_state(add_outline(img), state, frame)
    return with_shadow(img, width=20)


def draw_boss_hades(frame: int, state: str) -> Image.Image:
    """Boss Red Mountain - Mesin pertambangan / mesin tempur."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    stomp = 1 if frame in (1, 3) else 0

    steel = (74, 78, 90, 255)
    dark = (44, 46, 56, 255)
    red = (196, 48, 42, 255)
    core = (255, 165, 40, 255) if frame % 2 == 0 else (255, 225, 90, 255)

    # Lengan mekanis besar (kiri & kanan)
    arm_y = 12 - (2 if state == "attack" and frame in (1, 2) else 0)
    rect(d, 3, arm_y, 8, arm_y + 11, steel)
    rect(d, 23, arm_y, 28, arm_y + 11, steel)
    rect(d, 4, arm_y + 9, 7, arm_y + 12, red)
    rect(d, 24, arm_y + 9, 27, arm_y + 12, red)

    # Torso berat
    rect(d, 8, 6 + stomp, 23, 22 + stomp, red)
    rect(d, 10, 8 + stomp, 21, 20 + stomp, steel)
    # Visor & inti reaktor
    rect(d, 11, 10 + stomp, 20, 12 + stomp, (255, 75, 45, 255))
    rect(d, 14, 15 + stomp, 17, 18 + stomp, core)

    # Kaki baja
    rect(d, 9, 22, 14, 27, dark)
    rect(d, 17, 22, 22, 27, dark)

    img = apply_boss_state(add_outline(img), state, frame)
    return with_shadow(img, width=22)


def draw_boss_mantis(frame: int, state: str) -> Image.Image:
    """Boss White Glacier - Belalang sembah raksasa."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    bob = [0, -1, 0, 1][frame]
    slash = 2 if (state == "attack" and frame in (1, 2)) else 0

    ice = (170, 232, 248, 255)
    teal = (72, 168, 198, 255)
    blade = (235, 252, 255, 255)
    eye = (245, 65, 95, 255)

    # Sepasang sabit es (kiri & kanan)
    d.polygon([(9, 14 + bob), (2, 8 + slash), (4, 18 + slash), (9, 19 + bob)], fill=blade)
    d.polygon([(22, 14 + bob), (29, 8 + slash), (27, 18 + slash), (22, 19 + bob)], fill=blade)

    # Tubuh ramping + abdomen
    rect(d, 12, 13 + bob, 19, 24 + bob, teal)
    rect(d, 14, 14 + bob, 17, 23 + bob, ice)

    # Kepala segitiga belalang sembah + antena
    d.polygon([(10, 6 + bob), (21, 6 + bob), (16, 13 + bob)], fill=ice)
    d.line([(13, 6 + bob), (10, 2 + bob)], fill=teal)
    d.line([(18, 6 + bob), (21, 2 + bob)], fill=teal)
    rect(d, 11, 7 + bob, 12, 9 + bob, eye)
    rect(d, 19, 7 + bob, 20, 9 + bob, eye)

    # Kaki ramping
    d.line([(12, 23), (8, 27)], fill=teal, width=2)
    d.line([(19, 23), (23, 27)], fill=teal, width=2)

    img = apply_boss_state(add_outline(img), state, frame)
    return with_shadow(img, width=18)


def draw_boss_cerberus(frame: int, state: str) -> Image.Image:
    """Boss Black Fortress 1 - Mesin tempur Cerberus."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    bob = frame % 2

    armor = (46, 50, 62, 255)
    dark = (26, 28, 36, 255)
    trim = (120, 130, 148, 255)
    laser = (255, 45, 60, 255)

    # 3 pod misil / kepala sensor (khas Cerberus)
    rect(d, 4, 8 + bob, 10, 15 + bob, armor)
    rect(d, 21, 8 + bob, 27, 15 + bob, armor)
    rect(d, 11, 5 + bob, 20, 14 + bob, armor)

    # Visor merah di ketiga kepala
    rect(d, 6, 10 + bob, 8, 12 + bob, laser)
    rect(d, 23, 10 + bob, 25, 12 + bob, laser)
    rect(d, 13, 8 + bob, 18, 10 + bob, laser)

    # Badan tank/mech
    rect(d, 7, 14 + bob, 24, 24 + bob, dark)
    rect(d, 9, 15 + bob, 22, 22 + bob, armor)
    rect(d, 11, 17 + bob, 20, 19 + bob, trim)

    # Roda/kaki berat
    rect(d, 6, 23, 12, 27, dark)
    rect(d, 19, 23, 25, 27, dark)

    img = apply_boss_state(add_outline(img), state, frame)
    return with_shadow(img, width=22)


def draw_boss_altair(frame: int, state: str) -> Image.Image:
    """Boss Black Fortress 2 - Altair dengan mesin tempur Vega."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)
    hover = [0, -1, -2, -1][frame]

    vega = (62, 42, 98, 255)
    dark = (36, 24, 62, 255)
    gold = (232, 188, 72, 255)
    energy = (115, 235, 255, 255) if frame % 2 == 0 else (210, 135, 255, 255)

    # Sayap energi Vega (berbentuk X)
    d.polygon([(10, 13 + hover), (2, 5 + hover), (4, 12 + hover), (10, 18 + hover)], fill=energy)
    d.polygon([(21, 13 + hover), (29, 5 + hover), (27, 12 + hover), (21, 18 + hover)], fill=energy)
    d.polygon([(10, 19 + hover), (3, 25 + hover), (6, 26 + hover), (11, 22 + hover)], fill=vega)
    d.polygon([(21, 19 + hover), (28, 25 + hover), (25, 26 + hover), (20, 22 + hover)], fill=vega)

    # Badan utama Vega
    rect(d, 10, 8 + hover, 21, 23 + hover, vega)
    rect(d, 12, 6 + hover, 19, 10 + hover, gold)  # mahkota/helm
    rect(d, 12, 10 + hover, 19, 12 + hover, energy)  # visor
    rect(d, 14, 15 + hover, 17, 19 + hover, gold)
    rect(d, 15, 16 + hover, 16, 18 + hover, energy)  # inti Vega Beam
    rect(d, 11, 22 + hover, 20, 25 + hover, dark)

    img = apply_boss_state(add_outline(img), state, frame)
    return with_shadow(img, width=18)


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
        duration=170,
        loop=0,
        disposal=2,
    )


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    all_rows: list[tuple[str, list[Image.Image]]] = []

    # 1. Normal Enemies
    normal_specs = {
        "enemy_patrol": lambda i: draw_patrol_enemy(i),
        "enemy_chase_patrol": lambda i: draw_chase_enemy(i, aggro=False),
        "enemy_chase_aggro": lambda i: draw_chase_enemy(i, aggro=True),
        "enemy_hatchling": lambda i: draw_hatchling(i),
    }
    for name, fn in normal_specs.items():
        frames = [fn(i) for i in range(4)]
        save_anim(os.path.join(OUT_DIR, "normal", name), name, frames)
        all_rows.append((name, frames))

    # 2. Boss Enemies (masing-masing 3 state: idle, attack, vulnerable)
    boss_specs = {
        "boss_draco": draw_boss_draco,
        "boss_leviathan": draw_boss_leviathan,
        "boss_hades": draw_boss_hades,
        "boss_mantis": draw_boss_mantis,
        "boss_cerberus": draw_boss_cerberus,
        "boss_altair": draw_boss_altair,
    }
    for boss_name, fn in boss_specs.items():
        for state in ("idle", "attack", "vulnerable"):
            anim_name = f"{boss_name}_{state}"
            frames = [fn(i, state) for i in range(4)]
            save_anim(os.path.join(OUT_DIR, "boss", boss_name, state), anim_name, frames)
            all_rows.append((anim_name, frames))

    # 3. Master preview semua enemy (4 frame ke samping x N baris ke bawah)
    master = Image.new("RGBA", (SIZE * 4, SIZE * len(all_rows)), TRANSPARENT)
    for row_idx, (_, frames) in enumerate(all_rows):
        for col_idx, f in enumerate(frames):
            master.paste(f, (col_idx * SIZE, row_idx * SIZE))

    master.save(os.path.join(OUT_DIR, "enemies_master_sheet.png"))
    master.resize((master.width * 3, master.height * 3), Image.Resampling.NEAREST).save(
        os.path.join(OUT_DIR, "enemies_master_preview.png")
    )

    print(f"Selesai! {len(all_rows)} animasi enemy (4 frame/animasi) disimpan di ./{OUT_DIR}/")


if __name__ == "__main__":
    main()
