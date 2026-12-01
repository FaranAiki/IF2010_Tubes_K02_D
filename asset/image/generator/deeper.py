# Dibuat oleh Gemini Neon
import os
from PIL import Image, ImageDraw

SIZE = 32
OUT_DIR = "deeper_sprites"

# Palette ala Dipper (RGBA)
TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (20, 20, 28, 255)
SHADOW = (0, 0, 0, 75)

# Topi biru-putih + pohon pinus
CAP_BLUE = (46, 114, 198, 255)
CAP_BLUE_DARK = (30, 80, 150, 255)
CAP_WHITE = (242, 246, 252, 255)
PINE_BLUE = (34, 96, 178, 255)

# Rambut & Wajah
HAIR = (108, 66, 42, 255)
HAIR_DARK = (76, 44, 28, 255)
SKIN = (246, 202, 168, 255)
SKIN_SHADE = (218, 168, 134, 255)
EYE = (22, 24, 34, 255)
BLUSH = (238, 145, 138, 255)

# Baju: kaus oranye-merah + rompi biru tua
SHIRT = (224, 92, 54, 255)
SHIRT_DARK = (178, 64, 38, 255)
VEST = (42, 58, 92, 255)
VEST_DARK = (28, 40, 68, 255)
VEST_HIGHLIGHT = (64, 86, 130, 255)

# Celana, kaus kaki, sepatu
SHORTS = (118, 124, 136, 255)
SHORTS_DARK = (86, 92, 104, 255)
SOCK = (238, 242, 248, 255)
SHOE = (36, 38, 46, 255)
SHOE_SOLE = (225, 228, 234, 255)

# Efek
FLASH_WHITE = (255, 255, 255, 220)
HURT_RED = (255, 90, 90, 255)
SPARKLE_GOLD = (255, 225, 85, 255)


def rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, color) -> None:
    draw.rectangle([x0, y0, x1, y1], fill=color)


def px(draw: ImageDraw.ImageDraw, x: int, y: int, color) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        draw.point((x, y), fill=color)


def add_pixel_outline(img: Image.Image) -> Image.Image:
    """Menambahkan outline 1px rapi di sekitar karakter (mengabaikan shadow)."""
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


def draw_shadow(img: Image.Image, dy_jump: int = 0) -> None:
    draw = ImageDraw.Draw(img)
    shrink = min(3, abs(dy_jump) // 2)
    draw.ellipse([9 + shrink, 27, 22 - shrink, 30], fill=SHADOW)


def draw_deeper_front_or_back(
    facing: str,
    bob: int = 0,
    left_leg_y: int = 0,
    right_leg_y: int = 0,
    left_arm_y: int = 0,
    right_arm_y: int = 0,
    blink: bool = False,
    hands_up: bool = False,
    crouch: int = 0,
    hurt_face: bool = False,
) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    draw = ImageDraw.Draw(img)

    y_off = bob + crouch

    # --- KAKI & SEPATU ---
    # Kaki kiri (x: 11..14)
    ly = 23 + left_leg_y
    rect(draw, 11, ly, 14, ly + 2, SHORTS if facing == "down" else SHORTS_DARK)
    rect(draw, 12, ly + 3, 14, ly + 3, SKIN)
    rect(draw, 12, ly + 4, 14, ly + 4, SOCK)
    rect(draw, 11, ly + 5, 14, ly + 6, SHOE)
    rect(draw, 11, ly + 6, 14, ly + 6, SHOE_SOLE)

    # Kaki kanan (x: 17..20)
    ry = 23 + right_leg_y
    rect(draw, 17, ry, 20, ry + 2, SHORTS if facing == "down" else SHORTS_DARK)
    rect(draw, 17, ry + 3, 19, ry + 3, SKIN)
    rect(draw, 17, ry + 4, 19, ry + 4, SOCK)
    rect(draw, 17, ry + 5, 20, ry + 6, SHOE)
    rect(draw, 17, ry + 6, 20, ry + 6, SHOE_SOLE)

    # --- CELANA PENDEK (PINGGUL) ---
    rect(draw, 11, 21 + y_off, 20, 23 + y_off, SHORTS)
    rect(draw, 11, 23 + y_off, 20, 23 + y_off, SHORTS_DARK)

    # --- BADAN (KAUS ORANYE + ROMPI BIRU TUA) ---
    by = 15 + y_off
    rect(draw, 11, by, 20, by + 6, VEST)
    rect(draw, 11, by + 5, 20, by + 6, VEST_DARK)
    if facing == "down":
        # Kaus oranye terlihat di tengah rompi yang terbuka
        rect(draw, 14, by, 17, by + 6, SHIRT)
        rect(draw, 15, by + 5, 16, by + 6, SHIRT_DARK)
        # Kerah rompi
        px(draw, 13, by + 1, VEST_HIGHLIGHT)
        px(draw, 18, by + 1, VEST_HIGHLIGHT)
    else:
        # Bagian belakang rompi
        rect(draw, 12, by + 1, 19, by + 1, VEST_HIGHLIGHT)

    # --- LENGAN ---
    if hands_up:
        # Tangan terangkat (animasi menang)
        rect(draw, 8, by - 4, 10, by + 1, SHIRT)
        rect(draw, 8, by - 6, 10, by - 5, SKIN)
        rect(draw, 21, by - 4, 23, by + 1, SHIRT)
        rect(draw, 21, by - 6, 23, by - 5, SKIN)
    else:
        # Lengan kiri
        rect(draw, 9, by + 1 + left_arm_y, 10, by + 3 + left_arm_y, SHIRT)
        rect(draw, 9, by + 4 + left_arm_y, 10, by + 5 + left_arm_y, SKIN)
        # Lengan kanan
        rect(draw, 21, by + 1 + right_arm_y, 22, by + 3 + right_arm_y, SHIRT)
        rect(draw, 21, by + 4 + right_arm_y, 22, by + 5 + right_arm_y, SKIN)

    # --- KEPALA ---
    hy = 7 + y_off
    if facing == "down":
        rect(draw, 10, hy + 2, 21, hy + 7, SKIN)
        rect(draw, 11, hy + 7, 20, hy + 7, SKIN_SHADE)
        # Rambut cokelat menyembul di kiri-kanan
        rect(draw, 9, hy + 2, 10, hy + 5, HAIR)
        rect(draw, 21, hy + 2, 22, hy + 5, HAIR)
        px(draw, 10, hy + 2, HAIR_DARK)
        px(draw, 21, hy + 2, HAIR_DARK)

        # Mata & ekspresi
        if hurt_face:
            # Mata ><
            px(draw, 12, hy + 4, EYE)
            px(draw, 13, hy + 5, EYE)
            px(draw, 19, hy + 4, EYE)
            px(draw, 18, hy + 5, EYE)
            rect(draw, 15, hy + 6, 16, hy + 6, HURT_RED)
        elif blink:
            rect(draw, 12, hy + 5, 13, hy + 5, EYE)
            rect(draw, 18, hy + 5, 19, hy + 5, EYE)
        else:
            rect(draw, 12, hy + 4, 13, hy + 5, EYE)
            rect(draw, 18, hy + 4, 19, hy + 5, EYE)
            px(draw, 11, hy + 6, BLUSH)
            px(draw, 20, hy + 6, BLUSH)
    else:
        # Tampak belakang: penuh rambut cokelat
        rect(draw, 10, hy + 2, 21, hy + 7, HAIR)
        rect(draw, 10, hy + 6, 21, hy + 7, HAIR_DARK)
        px(draw, 10, hy + 5, SKIN_SHADE)  # telinga kiri
        px(draw, 21, hy + 5, SKIN_SHADE)  # telinga kanan

    # --- TOPI BIRU-PUTIH + POHON PINUS ---
    cy = 3 + y_off
    if facing == "down":
        # Mahkota topi
        rect(draw, 10, cy, 21, cy + 4, CAP_BLUE)
        rect(draw, 12, cy, 19, cy + 3, CAP_WHITE)
        # Simbol pohon pinus mini (biru) di panel putih
        px(draw, 15, cy + 1, PINE_BLUE)
        px(draw, 16, cy + 1, PINE_BLUE)
        rect(draw, 14, cy + 2, 17, cy + 2, PINE_BLUE)
        px(draw, 15, cy + 3, PINE_BLUE)
        # Visor / lidah topi
        rect(draw, 9, cy + 4, 22, cy + 5, CAP_BLUE)
        rect(draw, 10, cy + 5, 21, cy + 5, CAP_BLUE_DARK)
    else:
        # Tampak belakang topi: biru penuh + strap putih kecil
        rect(draw, 10, cy, 21, cy + 4, CAP_BLUE)
        rect(draw, 10, cy + 3, 21, cy + 4, CAP_BLUE_DARK)
        rect(draw, 14, cy + 3, 17, cy + 4, CAP_WHITE)

    img = add_pixel_outline(img)
    return img


def draw_deeper_side(
    facing: str = "right",
    bob: int = 0,
    stride: int = 0,
    blink: bool = False,
    crouch: int = 0,
) -> Image.Image:
    """Gambar Deeper menghadap kanan, lalu flip horizontal jika facing == 'left'."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    draw = ImageDraw.Draw(img)

    y_off = bob + crouch

    # --- KAKI (STRIDE -2..+2) ---
    # Kaki belakang
    bx = 14 - stride
    rect(draw, bx, 23, bx + 3, 25, SHORTS_DARK)
    rect(draw, bx + 1, 26, bx + 2, 26, SKIN_SHADE)
    rect(draw, bx + 1, 27, bx + 2, 27, SOCK)
    rect(draw, bx, 28, bx + 4, 29, SHOE)

    # Kaki depan
    fx = 14 + stride
    rect(draw, fx, 23, fx + 3, 25, SHORTS)
    rect(draw, fx + 1, 26, fx + 2, 26, SKIN)
    rect(draw, fx + 1, 27, fx + 2, 27, SOCK)
    rect(draw, fx, 28, fx + 4, 29, SHOE)
    rect(draw, fx, 29, fx + 4, 29, SHOE_SOLE)

    # --- BADAN SAMPING ---
    by = 15 + y_off
    rect(draw, 12, by, 19, by + 6, VEST)
    rect(draw, 17, by, 19, by + 6, SHIRT)  # kaus oranye di sisi depan
    rect(draw, 12, by + 5, 19, by + 6, VEST_DARK)
    rect(draw, 12, 21 + y_off, 19, 23 + y_off, SHORTS)

    # --- LENGAN SAMPING ---
    ax = 14 - stride
    rect(draw, ax, by + 1, ax + 2, by + 3, SHIRT)
    rect(draw, ax, by + 4, ax + 2, by + 5, SKIN)

    # --- KEPALA SAMPING ---
    hy = 7 + y_off
    rect(draw, 11, hy + 2, 20, hy + 7, SKIN)
    rect(draw, 10, hy + 2, 14, hy + 6, HAIR)
    rect(draw, 10, hy + 5, 13, hy + 7, HAIR_DARK)
    # Mata menghadap kanan
    if blink:
        rect(draw, 17, hy + 5, 18, hy + 5, EYE)
    else:
        rect(draw, 17, hy + 4, 18, hy + 5, EYE)
        px(draw, 16, hy + 6, BLUSH)

    # --- TOPI SAMPING ---
    cy = 3 + y_off
    rect(draw, 10, cy, 19, cy + 4, CAP_BLUE)
    rect(draw, 16, cy, 19, cy + 3, CAP_WHITE)
    px(draw, 18, cy + 1, PINE_BLUE)
    px(draw, 18, cy + 2, PINE_BLUE)
    # Lidah topi menjorok ke kanan
    rect(draw, 16, cy + 4, 23, cy + 5, CAP_BLUE)
    rect(draw, 17, cy + 5, 23, cy + 5, CAP_BLUE_DARK)

    img = add_pixel_outline(img)
    if facing == "left":
        img = img.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return img


def apply_hurt_flash(img: Image.Image, frame: int) -> Image.Image:
    """Efek kedip putih/semi-transparan untuk status invulnerable."""
    out = img.copy()
    pixels = out.load()
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = pixels[x, y]
            if a > 0:
                if frame == 1:
                    pixels[x, y] = (min(255, r + 130), min(255, g + 130), min(255, b + 130), 220)
                elif frame == 3:
                    pixels[x, y] = (r, g, b, 110)
    return out


def compose_with_shadow(char_img: Image.Image, dy_jump: int = 0) -> Image.Image:
    base = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    draw_shadow(base, dy_jump=dy_jump)
    base.alpha_composite(char_img, dest=(0, dy_jump))
    return base


def build_all_animations() -> dict[str, list[Image.Image]]:
    anims: dict[str, list[Image.Image]] = {}

    # 1. IDLE 4 ARAH (breathing + kedip di frame 2)
    anims["idle_down"] = [
        compose_with_shadow(draw_deeper_front_or_back("down", bob=0)),
        compose_with_shadow(draw_deeper_front_or_back("down", bob=1)),
        compose_with_shadow(draw_deeper_front_or_back("down", bob=1, blink=True)),
        compose_with_shadow(draw_deeper_front_or_back("down", bob=0)),
    ]
    anims["idle_up"] = [
        compose_with_shadow(draw_deeper_front_or_back("up", bob=0)),
        compose_with_shadow(draw_deeper_front_or_back("up", bob=1)),
        compose_with_shadow(draw_deeper_front_or_back("up", bob=1)),
        compose_with_shadow(draw_deeper_front_or_back("up", bob=0)),
    ]
    for side in ("right", "left"):
        anims[f"idle_{side}"] = [
            compose_with_shadow(draw_deeper_side(side, bob=0)),
            compose_with_shadow(draw_deeper_side(side, bob=1)),
            compose_with_shadow(draw_deeper_side(side, bob=1, blink=True)),
            compose_with_shadow(draw_deeper_side(side, bob=0)),
        ]

    # 2. WALK 4 ARAH (4-frame walk cycle)
    anims["walk_down"] = [
        compose_with_shadow(draw_deeper_front_or_back("down", bob=0, left_leg_y=-2, right_arm_y=-1)),
        compose_with_shadow(draw_deeper_front_or_back("down", bob=1)),
        compose_with_shadow(draw_deeper_front_or_back("down", bob=0, right_leg_y=-2, left_arm_y=-1)),
        compose_with_shadow(draw_deeper_front_or_back("down", bob=1)),
    ]
    anims["walk_up"] = [
        compose_with_shadow(draw_deeper_front_or_back("up", bob=0, left_leg_y=-2, right_arm_y=-1)),
        compose_with_shadow(draw_deeper_front_or_back("up", bob=1)),
        compose_with_shadow(draw_deeper_front_or_back("up", bob=0, right_leg_y=-2, left_arm_y=-1)),
        compose_with_shadow(draw_deeper_front_or_back("up", bob=1)),
    ]
    for side in ("right", "left"):
        anims[f"walk_{side}"] = [
            compose_with_shadow(draw_deeper_side(side, bob=0, stride=2)),
            compose_with_shadow(draw_deeper_side(side, bob=1, stride=0)),
            compose_with_shadow(draw_deeper_side(side, bob=0, stride=-2)),
            compose_with_shadow(draw_deeper_side(side, bob=1, stride=0)),
        ]

    # 3. PLACE BOMB (membungkuk cepat lalu kembali tegak)
    anims["place_bomb"] = [
        compose_with_shadow(draw_deeper_front_or_back("down", crouch=0)),
        compose_with_shadow(draw_deeper_front_or_back("down", crouch=2, left_arm_y=1, right_arm_y=1)),
        compose_with_shadow(draw_deeper_front_or_back("down", crouch=3, left_arm_y=2, right_arm_y=2)),
        compose_with_shadow(draw_deeper_front_or_back("down", crouch=1)),
    ]

    # 4. HURT / INVULNERABLE (recoil + kedip)
    anims["hurt"] = [
        compose_with_shadow(apply_hurt_flash(draw_deeper_front_or_back("down", bob=-1, hurt_face=True), i))
        for i in range(4)
    ]

    # 5. WIN / VICTORY (lompat angkat tangan + kilau bintang)
    win_frames = []
    for i, jump in enumerate([0, -3, -5, -2]):
        f = compose_with_shadow(draw_deeper_front_or_back("down", hands_up=(i >= 1)), dy_jump=jump)
        if i in (1, 2):
            d = ImageDraw.Draw(f)
            for sx, sy in [(5, 6), (26, 6), (15, 1)]:
                px(d, sx, sy, SPARKLE_GOLD)
        win_frames.append(f)
    anims["win"] = win_frames

    return anims


def save_assets(anims: dict[str, list[Image.Image]], preview_scale: int = 6) -> None:
    os.makedirs(OUT_DIR, exist_ok=True)

    # Master spritesheet: 4 kolom (frame) x N baris (animasi)
    master = Image.new("RGBA", (SIZE * 4, SIZE * len(anims)), TRANSPARENT)

    for row_idx, (name, frames) in enumerate(anims.items()):
        anim_dir = os.path.join(OUT_DIR, name)
        os.makedirs(anim_dir, exist_ok=True)

        sheet = Image.new("RGBA", (SIZE * 4, SIZE), TRANSPARENT)
        for col_idx, frame in enumerate(frames):
            frame.save(os.path.join(anim_dir, f"{name}_{col_idx}.png"))
            sheet.paste(frame, (col_idx * SIZE, 0))
            master.paste(frame, (col_idx * SIZE, row_idx * SIZE))

        sheet.save(os.path.join(anim_dir, f"{name}_sheet.png"))

        # Animated GIF preview (zoom 6x)
        zoomed = [
            f.resize((SIZE * preview_scale, SIZE * preview_scale), Image.Resampling.NEAREST)
            for f in frames
        ]
        zoomed[0].save(
            os.path.join(anim_dir, f"{name}_preview.gif"),
            save_all=True,
            append_images=zoomed[1:],
            duration=150 if "walk" in name else 220,
            loop=0,
            disposal=2,
        )

    master.save(os.path.join(OUT_DIR, "deeper_master_sheet.png"))
    master_preview = master.resize((master.width * 4, master.height * 4), Image.Resampling.NEAREST)
    master_preview.save(os.path.join(OUT_DIR, "deeper_master_preview.png"))


if __name__ == "__main__":
    animations = build_all_animations()
    save_assets(animations)
    print(f"Berhasil generate {len(animations)} animasi Deeper (4 frame/animasi) di ./{OUT_DIR}/")
    print("Urutan baris di deeper_master_sheet.png:")
    for idx, key in enumerate(animations.keys()):
        print(f"  Row {idx}: {key}")
