# Dibuat oleh Gemini NEON
import os
from PIL import Image, ImageDraw

SIZE = 32

TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (20, 20, 28, 255)
SHADOW = (0, 0, 0, 75)

# Efek swoosh/angin tendangan
SWOOSH_WHITE = (255, 255, 255, 235)
SWOOSH_CYAN = (140, 235, 255, 200)
SWOOSH_FADE = (200, 245, 255, 120)

# ==========================================
# PALETTE DEEPER (Dipper)
# ==========================================
D_CAP_BLUE = (46, 114, 198, 255)
D_CAP_BLUE_DARK = (30, 80, 150, 255)
D_CAP_WHITE = (242, 246, 252, 255)
D_PINE_BLUE = (34, 96, 178, 255)
D_HAIR = (108, 66, 42, 255)
D_HAIR_DARK = (76, 44, 28, 255)
D_SKIN = (246, 202, 168, 255)
D_SKIN_SHADE = (218, 168, 134, 255)
D_EYE = (22, 24, 34, 255)
D_BLUSH = (238, 145, 138, 255)
D_SHIRT = (224, 92, 54, 255)
D_SHIRT_DARK = (178, 64, 38, 255)
D_VEST = (42, 58, 92, 255)
D_VEST_DARK = (28, 40, 68, 255)
D_VEST_HI = (64, 86, 130, 255)
D_SHORTS = (118, 124, 136, 255)
D_SHORTS_DARK = (86, 92, 104, 255)
D_SOCK = (238, 242, 248, 255)
D_SHOE = (36, 38, 46, 255)
D_SHOE_SOLE = (225, 228, 234, 255)

# ==========================================
# PALETTE MEBEL (Mabel)
# ==========================================
M_HAIR = (112, 68, 42, 255)
M_HAIR_DARK = (78, 46, 28, 255)
M_HAIR_HI = (145, 94, 60, 255)
M_HEADBAND = (242, 72, 138, 255)
M_HEADBAND_HI = (255, 145, 190, 255)
M_SKIN = (246, 202, 168, 255)
M_SKIN_SHADE = (218, 168, 134, 255)
M_EYE = (22, 24, 34, 255)
M_BLUSH = (242, 132, 142, 255)
M_SWEATER = (226, 68, 134, 255)
M_SWEATER_DARK = (176, 42, 100, 255)
M_SWEATER_HI = (248, 118, 172, 255)
M_STAR_GOLD = (255, 224, 68, 255)
M_RAINBOW_CYAN = (90, 220, 245, 255)
M_RAINBOW_ORANGE = (255, 152, 56, 255)
M_SKIRT = (82, 56, 126, 255)
M_SKIRT_DARK = (54, 36, 88, 255)
M_SOCK = (240, 244, 250, 255)
M_SHOE = (34, 36, 44, 255)


def rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, color) -> None:
    draw.rectangle([x0, y0, x1, y1], fill=color)


def px(draw: ImageDraw.ImageDraw, x: int, y: int, color) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        draw.point((x, y), fill=color)


def add_pixel_outline(img: Image.Image) -> Image.Image:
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


def compose_with_shadow(char_img: Image.Image, swoosh_img: Image.Image | None = None, shift_x: int = 0) -> Image.Image:
    base = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(base)
    d.ellipse([9 + shift_x, 27, 22 + shift_x, 30], fill=SHADOW)
    base.alpha_composite(char_img)
    if swoosh_img is not None:
        base.alpha_composite(swoosh_img)
    return base


def draw_kick_swoosh(direction: str, frame: int) -> Image.Image:
    """Efek garis gerak (motion swoosh) pada frame 1 (strike) dan 2 (follow-through)."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    if frame not in (1, 2):
        return img
    d = ImageDraw.Draw(img)
    col_main = SWOOSH_WHITE if frame == 1 else SWOOSH_CYAN
    col_sub = SWOOSH_CYAN if frame == 1 else SWOOSH_FADE

    if direction == "right":
        x_off = 0 if frame == 1 else 2
        d.line([(23 + x_off, 21), (26 + x_off, 24), (24 + x_off, 28)], fill=col_main, width=2)
        d.line([(25 + x_off, 22), (28 + x_off, 25), (26 + x_off, 28)], fill=col_sub, width=1)
    elif direction == "left":
        return draw_kick_swoosh("right", frame).transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    elif direction == "down":
        y_off = 0 if frame == 1 else 1
        d.line([(14, 28 + y_off), (18, 30 + y_off), (23, 28 + y_off)], fill=col_main, width=2)
        d.line([(16, 26 + y_off), (21, 27 + y_off)], fill=col_sub, width=1)
    elif direction == "up":
        y_off = 0 if frame == 1 else -1
        d.line([(15, 22 + y_off), (19, 20 + y_off), (23, 22 + y_off)], fill=col_main, width=2)
        d.line([(17, 19 + y_off), (21, 19 + y_off)], fill=col_sub, width=1)
    return img


# ==========================================
# DEEPER KICK ANIMATIONS (4 FRAMES)
# Frame 0: Wind-up | Frame 1: Strike | Frame 2: Follow-through | Frame 3: Recovery
# ==========================================

def draw_deeper_kick_side(facing: str, frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    # Offset badan (mundur sedikit saat wind-up, condong saat tendang)
    lean_x = [-1, 1, 1, 0][frame]
    bob = [0, -1, 0, 0][frame]

    # Kaki tumpuan (kaki belakang)
    px0 = 12 + lean_x
    rect(d, px0, 23, px0 + 3, 25, D_SHORTS_DARK)
    rect(d, px0 + 1, 26, px0 + 2, 26, D_SKIN_SHADE)
    rect(d, px0 + 1, 27, px0 + 2, 27, D_SOCK)
    rect(d, px0, 28, px0 + 4, 29, D_SHOE)

    # Kaki tendang (kaki depan)
    if frame == 0:  # Wind-up: ditarik ke belakang & sedikit terangkat
        kx, ky = 10, 23
        rect(d, kx, ky, kx + 3, ky + 2, D_SHORTS)
        rect(d, kx, ky + 3, kx + 2, ky + 3, D_SKIN)
        rect(d, kx - 1, ky + 4, kx + 2, ky + 5, D_SHOE)
    elif frame in (1, 2):  # Strike & follow-through: menjulur tajam ke kanan
        ext = 5 if frame == 1 else 4
        ky = 23 if frame == 1 else 24
        rect(d, 15 + lean_x, ky, 18 + lean_x, ky + 2, D_SHORTS)
        rect(d, 18 + lean_x, ky, 19 + lean_x, ky + 2, D_SKIN)
        rect(d, 19 + lean_x, ky, 20 + lean_x, ky + 2, D_SOCK)
        rect(d, 18 + lean_x + ext - 3, ky - 1, 22 + lean_x + ext - 3, ky + 2, D_SHOE)
        rect(d, 22 + lean_x + ext - 3, ky - 1, 22 + lean_x + ext - 3, ky + 2, D_SHOE_SOLE)
    else:  # Recovery
        kx = 15
        rect(d, kx, 23, kx + 3, 25, D_SHORTS)
        rect(d, kx + 1, 26, kx + 2, 26, D_SKIN)
        rect(d, kx + 1, 27, kx + 2, 27, D_SOCK)
        rect(d, kx, 28, kx + 4, 29, D_SHOE)

    # Badan samping
    by = 15 + bob
    rect(d, 12 + lean_x, by, 19 + lean_x, by + 6, D_VEST)
    rect(d, 17 + lean_x, by, 19 + lean_x, by + 6, D_SHIRT)
    rect(d, 12 + lean_x, by + 5, 19 + lean_x, by + 6, D_VEST_DARK)
    rect(d, 12 + lean_x, 21 + bob, 19 + lean_x, 23 + bob, D_SHORTS)

    # Lengan mengayun ke belakang untuk keseimbangan saat menendang
    arm_shift = [2, -3, -2, 0][frame]
    ax = 14 + lean_x + arm_shift
    ay = by + (0 if frame in (1, 2) else 1)
    rect(d, ax, ay, ax + 2, ay + 3, D_SHIRT)
    rect(d, ax, ay + 4, ax + 2, ay + 4, D_SKIN)

    # Kepala & topi
    hy = 7 + bob
    rect(d, 11 + lean_x, hy + 2, 20 + lean_x, hy + 7, D_SKIN)
    rect(d, 10 + lean_x, hy + 2, 14 + lean_x, hy + 6, D_HAIR)
    rect(d, 10 + lean_x, hy + 5, 13 + lean_x, hy + 7, D_HAIR_DARK)
    # Ekspresi fokus saat menendang
    rect(d, 17 + lean_x, hy + 4, 18 + lean_x, hy + 5, D_EYE)
    if frame == 1:
        px(d, 18 + lean_x, hy + 7, D_SHIRT_DARK)  # mulut terbuka sedikit ("hiya!")

    cy = 3 + bob
    rect(d, 10 + lean_x, cy, 19 + lean_x, cy + 4, D_CAP_BLUE)
    rect(d, 16 + lean_x, cy, 19 + lean_x, cy + 3, D_CAP_WHITE)
    px(d, 18 + lean_x, cy + 1, D_PINE_BLUE)
    px(d, 18 + lean_x, cy + 2, D_PINE_BLUE)
    rect(d, 16 + lean_x, cy + 4, 23 + lean_x, cy + 5, D_CAP_BLUE)
    rect(d, 17 + lean_x, cy + 5, 23 + lean_x, cy + 5, D_CAP_BLUE_DARK)

    img = add_pixel_outline(img)
    if facing == "left":
        img = img.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    swoosh = draw_kick_swoosh(facing, frame)
    return compose_with_shadow(img, swoosh, shift_x=lean_x if facing == "right" else -lean_x)


def draw_deeper_kick_front_back(facing: str, frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    bob = [0, -1, 0, 0][frame]
    # Kaki kiri (tumpuan)
    rect(d, 11, 23, 14, 25, D_SHORTS if facing == "down" else D_SHORTS_DARK)
    rect(d, 12, 26, 14, 26, D_SKIN)
    rect(d, 12, 27, 14, 27, D_SOCK)
    rect(d, 11, 28, 14, 29, D_SHOE)

    # Kaki kanan (menendang)
    if facing == "down":
        # Tendang ke arah kamera (sepatu maju ke bawah & sedikit melebar)
        k_dy = [-2, 1, 1, 0][frame]
        ry = 23 + k_dy
        rect(d, 17, ry, 20, ry + 2, D_SHORTS)
        rect(d, 17, ry + 3, 19, ry + 3, D_SKIN)
        rect(d, 17, ry + 4, 19, ry + 4, D_SOCK)
        extra_w = 1 if frame == 1 else 0
        rect(d, 16, ry + 5, 20 + extra_w, min(30, ry + 6 + extra_w), D_SHOE)
        rect(d, 16, min(30, ry + 6 + extra_w), 20 + extra_w, min(30, ry + 6 + extra_w), D_SHOE_SOLE)
    else:
        # Tendang ke atas (menjauh dari kamera, kaki kanan terangkat tinggi)
        k_dy = [1, -4, -3, -1][frame]
        ry = 23 + k_dy
        rect(d, 17, ry, 20, ry + 2, D_SHORTS_DARK)
        rect(d, 17, ry + 3, 19, ry + 3, D_SKIN_SHADE)
        rect(d, 17, ry + 4, 20, ry + 5, D_SHOE)

    # Pinggul & badan
    rect(d, 11, 21 + bob, 20, 23 + bob, D_SHORTS)
    by = 15 + bob
    rect(d, 11, by, 20, by + 6, D_VEST)
    rect(d, 11, by + 5, 20, by + 6, D_VEST_DARK)
    if facing == "down":
        rect(d, 14, by, 17, by + 6, D_SHIRT)
        px(d, 13, by + 1, D_VEST_HI)
        px(d, 18, by + 1, D_VEST_HI)
    else:
        rect(d, 12, by + 1, 19, by + 1, D_VEST_HI)

    # Lengan terentang sedikit untuk keseimbangan saat strike
    arm_out = 1 if frame in (1, 2) else 0
    rect(d, 9 - arm_out, by + 1, 10 - arm_out, by + 3, D_SHIRT)
    rect(d, 9 - arm_out, by + 4, 10 - arm_out, by + 5, D_SKIN)
    rect(d, 21 + arm_out, by + 1, 22 + arm_out, by + 3, D_SHIRT)
    rect(d, 21 + arm_out, by + 4, 22 + arm_out, by + 5, D_SKIN)

    # Kepala & topi
    hy = 7 + bob
    cy = 3 + bob
    if facing == "down":
        rect(d, 10, hy + 2, 21, hy + 7, D_SKIN)
        rect(d, 9, hy + 2, 10, hy + 5, D_HAIR)
        rect(d, 21, hy + 2, 22, hy + 5, D_HAIR)
        rect(d, 12, hy + 4, 13, hy + 5, D_EYE)
        rect(d, 18, hy + 4, 19, hy + 5, D_EYE)
        if frame == 1:
            rect(d, 15, hy + 6, 16, hy + 6, D_SHIRT_DARK)
        else:
            px(d, 11, hy + 6, D_BLUSH)
            px(d, 20, hy + 6, D_BLUSH)

        rect(d, 10, cy, 21, cy + 4, D_CAP_BLUE)
        rect(d, 12, cy, 19, cy + 3, D_CAP_WHITE)
        px(d, 15, cy + 1, D_PINE_BLUE)
        px(d, 16, cy + 1, D_PINE_BLUE)
        rect(d, 14, cy + 2, 17, cy + 2, D_PINE_BLUE)
        px(d, 15, cy + 3, D_PINE_BLUE)
        rect(d, 9, cy + 4, 22, cy + 5, D_CAP_BLUE)
        rect(d, 10, cy + 5, 21, cy + 5, D_CAP_BLUE_DARK)
    else:
        rect(d, 10, hy + 2, 21, hy + 7, D_HAIR)
        rect(d, 10, hy + 6, 21, hy + 7, D_HAIR_DARK)
        rect(d, 10, cy, 21, cy + 4, D_CAP_BLUE)
        rect(d, 10, cy + 3, 21, cy + 4, D_CAP_BLUE_DARK)
        rect(d, 14, cy + 3, 17, cy + 4, D_CAP_WHITE)

    img = add_pixel_outline(img)
    swoosh = draw_kick_swoosh(facing, frame)
    return compose_with_shadow(img, swoosh)


# ==========================================
# MEBEL KICK ANIMATIONS (4 FRAMES)
# ==========================================

def draw_mebel_kick_side(facing: str, frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    lean_x = [-1, 1, 1, 0][frame]
    bob = [0, -1, 0, 0][frame]

    # Kaki tumpuan (belakang)
    px0 = 12 + lean_x
    rect(d, px0 + 1, 24, px0 + 2, 25, M_SKIN_SHADE)
    rect(d, px0 + 1, 26, px0 + 2, 27, M_SOCK)
    rect(d, px0, 28, px0 + 3, 29, M_SHOE)

    # Kaki tendang (depan)
    if frame == 0:
        kx, ky = 10, 24
        rect(d, kx, ky, kx + 2, ky + 1, M_SKIN)
        rect(d, kx, ky + 2, kx + 2, ky + 3, M_SOCK)
        rect(d, kx - 1, ky + 4, kx + 2, ky + 5, M_SHOE)
    elif frame in (1, 2):
        ext = 5 if frame == 1 else 4
        ky = 23 if frame == 1 else 24
        rect(d, 16 + lean_x, ky, 18 + lean_x, ky + 2, M_SKIN)
        rect(d, 18 + lean_x, ky, 20 + lean_x, ky + 2, M_SOCK)
        rect(d, 18 + lean_x + ext - 3, ky - 1, 22 + lean_x + ext - 3, ky + 2, M_SHOE)
    else:
        kx = 15
        rect(d, kx + 1, 24, kx + 2, 25, M_SKIN)
        rect(d, kx + 1, 26, kx + 2, 27, M_SOCK)
        rect(d, kx, 28, kx + 4, 29, M_SHOE)

    # Rok & sweater
    by = 14 + bob
    rect(d, 11 + lean_x, 20 + bob, 20 + lean_x, 23 + bob, M_SKIRT)
    rect(d, 11 + lean_x, 23 + bob, 20 + lean_x, 23 + bob, M_SKIRT_DARK)
    rect(d, 12 + lean_x, by, 19 + lean_x, by + 6, M_SWEATER)
    rect(d, 12 + lean_x, by + 5, 19 + lean_x, by + 6, M_SWEATER_DARK)
    px(d, 18 + lean_x, by + 2, M_STAR_GOLD)
    px(d, 18 + lean_x, by + 3, M_STAR_GOLD)

    # Lengan mengayun untuk keseimbangan
    arm_shift = [2, -3, -2, 0][frame]
    ax = 14 + lean_x + arm_shift
    ay = by + (0 if frame in (1, 2) else 1)
    rect(d, ax, ay, ax + 2, ay + 4, M_SWEATER_HI)
    rect(d, ax, ay + 5, ax + 2, ay + 5, M_SKIN)

    # Kepala & rambut panjang berkibar sedikit saat menendang
    hy = 5 + bob
    hair_sway = -1 if frame in (1, 2) else 0
    rect(d, 12 + lean_x, hy + 3, 20 + lean_x, hy + 8, M_SKIN)
    rect(d, 8 + lean_x + hair_sway, hy + 1, 15 + lean_x, hy + 14, M_HAIR)
    rect(d, 8 + lean_x + hair_sway, hy + 10, 13 + lean_x, hy + 15, M_HAIR_DARK)
    rect(d, 11 + lean_x, hy, 20 + lean_x, hy + 3, M_HAIR)
    rect(d, 13 + lean_x, hy + 1, 16 + lean_x, hy + 3, M_HEADBAND)
    px(d, 14 + lean_x, hy + 1, M_HEADBAND_HI)

    rect(d, 17 + lean_x, hy + 5, 18 + lean_x, hy + 6, M_EYE)
    if frame == 1:
        px(d, 18 + lean_x, hy + 7, M_SWEATER_DARK)
    else:
        px(d, 16 + lean_x, hy + 7, M_BLUSH)

    img = add_pixel_outline(img)
    if facing == "left":
        img = img.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    swoosh = draw_kick_swoosh(facing, frame)
    return compose_with_shadow(img, swoosh, shift_x=lean_x if facing == "right" else -lean_x)


def draw_mebel_kick_front_back(facing: str, frame: int) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    d = ImageDraw.Draw(img)

    bob = [0, -1, 0, 0][frame]

    if facing == "down":
        rect(d, 8, 9 + bob, 23, 19 + bob, M_HAIR_DARK)
        rect(d, 9, 8 + bob, 22, 18 + bob, M_HAIR)

    # Kaki kiri (tumpuan)
    rect(d, 12, 24, 14, 25, M_SKIN)
    rect(d, 12, 26, 14, 27, M_SOCK)
    rect(d, 11, 28, 14, 29, M_SHOE)

    # Kaki kanan (menendang)
    if facing == "down":
        k_dy = [-2, 1, 1, 0][frame]
        ry = 24 + k_dy
        rect(d, 17, ry, 19, ry + 1, M_SKIN)
        rect(d, 17, ry + 2, 19, ry + 3, M_SOCK)
        extra_w = 1 if frame == 1 else 0
        rect(d, 16, ry + 4, 20 + extra_w, min(30, ry + 5 + extra_w), M_SHOE)
    else:
        k_dy = [1, -4, -3, -1][frame]
        ry = 24 + k_dy
        rect(d, 17, ry, 19, ry + 1, M_SKIN_SHADE)
        rect(d, 17, ry + 2, 19, ry + 3, M_SOCK)
        rect(d, 17, ry + 4, 20, ry + 5, M_SHOE)

    # Rok & sweater
    sy = 20 + bob
    rect(d, 10, sy, 21, sy + 3, M_SKIRT)
    rect(d, 10, sy + 3, 21, sy + 3, M_SKIRT_DARK)
    by = 14 + bob
    rect(d, 10, by, 21, by + 6, M_SWEATER)
    rect(d, 10, by + 5, 21, by + 6, M_SWEATER_DARK)
    rect(d, 12, by, 19, by, M_SWEATER_HI)
    if facing == "down":
        px(d, 15, by + 2, M_STAR_GOLD)
        px(d, 16, by + 2, M_STAR_GOLD)
        rect(d, 14, by + 3, 17, by + 3, M_STAR_GOLD)
        px(d, 15, by + 4, M_STAR_GOLD)
        px(d, 16, by + 4, M_STAR_GOLD)
        px(d, 18, by + 4, M_RAINBOW_ORANGE)
        px(d, 19, by + 4, M_RAINBOW_CYAN)

    # Lengan terentang saat menendang
    arm_out = 1 if frame in (1, 2) else 0
    rect(d, 8 - arm_out, by + 1, 9 - arm_out, by + 4, M_SWEATER)
    rect(d, 8 - arm_out, by + 5, 9 - arm_out, by + 5, M_SKIN)
    rect(d, 22 + arm_out, by + 1, 23 + arm_out, by + 4, M_SWEATER)
    rect(d, 22 + arm_out, by + 5, 23 + arm_out, by + 5, M_SKIN)

    # Kepala & rambut
    hy = 5 + bob
    if facing == "down":
        rect(d, 10, hy + 3, 21, hy + 8, M_SKIN)
        rect(d, 9, hy, 22, hy + 3, M_HAIR)
        rect(d, 10, hy + 1, 21, hy + 1, M_HAIR_HI)
        rect(d, 8, hy + 3, 10, hy + 11, M_HAIR)
        rect(d, 21, hy + 3, 23, hy + 11, M_HAIR)
        rect(d, 10, hy + 1, 21, hy + 2, M_HEADBAND)
        rect(d, 12, hy + 1, 15, hy + 1, M_HEADBAND_HI)
        rect(d, 12, hy + 5, 13, hy + 6, M_EYE)
        rect(d, 18, hy + 5, 19, hy + 6, M_EYE)
        if frame == 1:
            rect(d, 15, hy + 7, 16, hy + 7, M_SWEATER_DARK)
        else:
            px(d, 11, hy + 7, M_BLUSH)
            px(d, 20, hy + 7, M_BLUSH)
    else:
        rect(d, 8, hy, 23, hy + 14, M_HAIR)
        rect(d, 9, hy + 12, 22, hy + 14, M_HAIR_DARK)
        rect(d, 9, hy + 2, 22, hy + 3, M_HEADBAND)
        rect(d, 12, hy + 2, 16, hy + 2, M_HEADBAND_HI)

    img = add_pixel_outline(img)
    swoosh = draw_kick_swoosh(facing, frame)
    return compose_with_shadow(img, swoosh)


# ==========================================
# EXPORT PIPELINE
# ==========================================

def export_character_kicks(out_dir: str, char_name: str, side_fn, fb_fn, preview_scale: int = 6) -> None:
    os.makedirs(out_dir, exist_ok=True)
    anims = {
        "kick_down": [fb_fn("down", i) for i in range(4)],
        "kick_up": [fb_fn("up", i) for i in range(4)],
        "kick_right": [side_fn("right", i) for i in range(4)],
        "kick_left": [side_fn("left", i) for i in range(4)],
    }

    master = Image.new("RGBA", (SIZE * 4, SIZE * len(anims)), TRANSPARENT)
    for row_idx, (anim_name, frames) in enumerate(anims.items()):
        anim_dir = os.path.join(out_dir, anim_name)
        os.makedirs(anim_dir, exist_ok=True)

        sheet = Image.new("RGBA", (SIZE * 4, SIZE), TRANSPARENT)
        for col_idx, frame in enumerate(frames):
            frame.save(os.path.join(anim_dir, f"{anim_name}_{col_idx}.png"))
            sheet.paste(frame, (col_idx * SIZE, 0))
            master.paste(frame, (col_idx * SIZE, row_idx * SIZE))

        sheet.save(os.path.join(anim_dir, f"{anim_name}_sheet.png"))

        zoomed = [
            f.resize((SIZE * preview_scale, SIZE * preview_scale), Image.Resampling.NEAREST)
            for f in frames
        ]
        zoomed[0].save(
            os.path.join(anim_dir, f"{anim_name}_preview.gif"),
            save_all=True,
            append_images=zoomed[1:],
            duration=95,  # Cepat dan responsif untuk animasi tendang
            loop=0,
            disposal=2,
        )

    master.save(os.path.join(out_dir, f"{char_name}_kick_sheet.png"))
    master.resize((master.width * 4, master.height * 4), Image.Resampling.NEAREST).save(
        os.path.join(out_dir, f"{char_name}_kick_preview.png")
    )


def main() -> None:
    export_character_kicks("deeper_sprites", "deeper", draw_deeper_kick_side, draw_deeper_kick_front_back)
    export_character_kicks("mebel_sprites", "mebel", draw_mebel_kick_side, draw_mebel_kick_front_back)
    print("Berhasil generate animasi kick 4 arah (4 frame/arah) untuk Deeper & Mebel!")


if __name__ == "__main__":
    main()
