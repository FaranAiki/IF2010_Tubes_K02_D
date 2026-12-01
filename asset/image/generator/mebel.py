# Dibuat oleh Gemini NEON
import os
from PIL import Image, ImageDraw

SIZE = 32
OUT_DIR = "mebel_sprites"

# Palette ala Mabel Pines (RGBA)
TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (20, 20, 28, 255)
SHADOW = (0, 0, 0, 75)

# Rambut cokelat panjang & bando pink
HAIR = (112, 68, 42, 255)
HAIR_DARK = (78, 46, 28, 255)
HAIR_HI = (145, 94, 60, 255)
HEADBAND = (242, 72, 138, 255)
HEADBAND_HI = (255, 145, 190, 255)

# Wajah & kulit
SKIN = (246, 202, 168, 255)
SKIN_SHADE = (218, 168, 134, 255)
EYE = (22, 24, 34, 255)
BLUSH = (242, 132, 142, 255)

# Sweater pink + motif bintang jatuh
SWEATER = (226, 68, 134, 255)
SWEATER_DARK = (176, 42, 100, 255)
SWEATER_HI = (248, 118, 172, 255)
STAR_GOLD = (255, 224, 68, 255)
RAINBOW_CYAN = (90, 220, 245, 255)
RAINBOW_ORANGE = (255, 152, 56, 255)

# Rok ungu tua, kaus kaki putih, sepatu hitam
SKIRT = (82, 56, 126, 255)
SKIRT_DARK = (54, 36, 88, 255)
SOCK = (240, 244, 250, 255)
SHOE = (34, 36, 44, 255)

# Efek
HURT_RED = (255, 90, 90, 255)
SPARKLE_GOLD = (255, 228, 85, 255)
SPARKLE_PINK = (255, 145, 205, 255)


def rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, color) -> None:
    draw.rectangle([x0, y0, x1, y1], fill=color)


def px(draw: ImageDraw.ImageDraw, x: int, y: int, color) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        draw.point((x, y), fill=color)


def add_pixel_outline(img: Image.Image) -> Image.Image:
    """Menambahkan outline 1px rapi di sekitar karakter."""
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


def draw_mebel_front_or_back(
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

    # --- RAMBUT BELAKANG (terurai hingga pundak/punggung) ---
    if facing == "down":
        rect(draw, 8, 9 + y_off, 23, 19 + y_off, HAIR_DARK)
        rect(draw, 9, 8 + y_off, 22, 18 + y_off, HAIR)

    # --- KAKI & SEPATU ---
    ly = 24 + left_leg_y
    rect(draw, 12, ly, 14, ly + 1, SKIN)
    rect(draw, 12, ly + 2, 14, ly + 3, SOCK)
    rect(draw, 11, ly + 4, 14, ly + 5, SHOE)

    ry = 24 + right_leg_y
    rect(draw, 17, ry, 19, ry + 1, SKIN)
    rect(draw, 17, ry + 2, 19, ry + 3, SOCK)
    rect(draw, 17, ry + 4, 20, ry + 5, SHOE)

    # --- ROK UNGU ---
    sy = 20 + y_off
    rect(draw, 10, sy, 21, sy + 3, SKIRT)
    rect(draw, 10, sy + 3, 21, sy + 3, SKIRT_DARK)
    # Lipatan rok
    px(draw, 13, sy + 1, SKIRT_DARK)
    px(draw, 13, sy + 2, SKIRT_DARK)
    px(draw, 18, sy + 1, SKIRT_DARK)
    px(draw, 18, sy + 2, SKIRT_DARK)

    # --- SWEATER PINK + BINTANG JATUH ---
    by = 14 + y_off
    rect(draw, 10, by, 21, by + 6, SWEATER)
    rect(draw, 10, by + 5, 21, by + 6, SWEATER_DARK)
    rect(draw, 12, by, 19, by, SWEATER_HI)  # kerah sweater

    if facing == "down":
        # Motif bintang jatuh kuning + ekor pelangi mini
        px(draw, 15, by + 2, STAR_GOLD)
        px(draw, 16, by + 2, STAR_GOLD)
        rect(draw, 14, by + 3, 17, by + 3, STAR_GOLD)
        px(draw, 15, by + 4, STAR_GOLD)
        px(draw, 16, by + 4, STAR_GOLD)
        # Ekor bintang jatuh ke kanan bawah
        px(draw, 18, by + 4, RAINBOW_ORANGE)
        px(draw, 19, by + 4, RAINBOW_CYAN)

    # --- LENGAN SWEATER ---
    if hands_up:
        rect(draw, 7, by - 4, 9, by + 1, SWEATER)
        rect(draw, 7, by - 6, 9, by - 5, SKIN)
        rect(draw, 22, by - 4, 24, by + 1, SWEATER)
        rect(draw, 22, by - 6, 24, by - 5, SKIN)
    else:
        rect(draw, 8, by + 1 + left_arm_y, 9, by + 4 + left_arm_y, SWEATER)
        rect(draw, 8, by + 5 + left_arm_y, 9, by + 5 + left_arm_y, SKIN)
        rect(draw, 22, by + 1 + right_arm_y, 23, by + 4 + right_arm_y, SWEATER)
        rect(draw, 22, by + 5 + right_arm_y, 23, by + 5 + right_arm_y, SKIN)

    # --- KEPALA & RAMBUT ---
    hy = 5 + y_off
    if facing == "down":
        # Wajah
        rect(draw, 10, hy + 3, 21, hy + 8, SKIN)
        rect(draw, 11, hy + 8, 20, hy + 8, SKIN_SHADE)

        # Poni & rambut atas
        rect(draw, 9, hy, 22, hy + 3, HAIR)
        rect(draw, 10, hy + 1, 21, hy + 1, HAIR_HI)
        # Sisi rambut panjang membingkai wajah
        rect(draw, 8, hy + 3, 10, hy + 11, HAIR)
        rect(draw, 21, hy + 3, 23, hy + 11, HAIR)
        px(draw, 9, hy + 11, HAIR_DARK)
        px(draw, 22, hy + 11, HAIR_DARK)

        # Bando pink melintang di atas kepala
        rect(draw, 10, hy + 1, 21, hy + 2, HEADBAND)
        rect(draw, 12, hy + 1, 15, hy + 1, HEADBAND_HI)

        # Mata & ekspresi
        if hurt_face:
            px(draw, 12, hy + 5, EYE)
            px(draw, 13, hy + 6, EYE)
            px(draw, 19, hy + 5, EYE)
            px(draw, 18, hy + 6, EYE)
            rect(draw, 15, hy + 7, 16, hy + 7, HURT_RED)
        elif blink:
            rect(draw, 12, hy + 6, 13, hy + 6, EYE)
            rect(draw, 18, hy + 6, 19, hy + 6, EYE)
        else:
            rect(draw, 12, hy + 5, 13, hy + 6, EYE)
            rect(draw, 18, hy + 5, 19, hy + 6, EYE)
            px(draw, 11, hy + 7, BLUSH)
            px(draw, 20, hy + 7, BLUSH)
    else:
        # Tampak belakang: rambut panjang penuh menutupi punggung atas
        rect(draw, 8, hy, 23, hy + 14, HAIR)
        rect(draw, 9, hy + 12, 22, hy + 14, HAIR_DARK)
        rect(draw, 11, hy + 1, 20, hy + 1, HAIR_HI)
        # Bando pink terlihat di belakang
        rect(draw, 9, hy + 2, 22, hy + 3, HEADBAND)
        rect(draw, 12, hy + 2, 16, hy + 2, HEADBAND_HI)

    img = add_pixel_outline(img)
    return img


def draw_mebel_side(
    facing: str = "right",
    bob: int = 0,
    stride: int = 0,
    blink: bool = False,
    crouch: int = 0,
) -> Image.Image:
    """Gambar Mebel menghadap kanan, lalu flip horizontal jika facing == 'left'."""
    img = Image.new("RGBA", (SIZE, SIZE), TRANSPARENT)
    draw = ImageDraw.Draw(img)

    y_off = bob + crouch

    # --- KAKI SAMPING ---
    bx = 14 - stride
    rect(draw, bx + 1, 24, bx + 2, 25, SKIN_SHADE)
    rect(draw, bx + 1, 26, bx + 2, 27, SOCK)
    rect(draw, bx, 28, bx + 3, 29, SHOE)

    fx = 14 + stride
    rect(draw, fx + 1, 24, fx + 2, 25, SKIN)
    rect(draw, fx + 1, 26, fx + 2, 27, SOCK)
    rect(draw, fx, 28, fx + 4, 29, SHOE)

    # --- ROK & SWEATER SAMPING ---
    by = 14 + y_off
    rect(draw, 11, 20 + y_off, 20, 23 + y_off, SKIRT)
    rect(draw, 11, 23 + y_off, 20, 23 + y_off, SKIRT_DARK)
    rect(draw, 12, by, 19, by + 6, SWEATER)
    rect(draw, 12, by + 5, 19, by + 6, SWEATER_DARK)
    # Sedikit motif bintang di sisi depan dada
    px(draw, 18, by + 2, STAR_GOLD)
    px(draw, 18, by + 3, STAR_GOLD)

    # --- LENGAN SAMPING ---
    ax = 14 - stride
    rect(draw, ax, by + 1, ax + 2, by + 4, SWEATER_HI)
    rect(draw, ax, by + 5, ax + 2, by + 5, SKIN)

    # --- KEPALA & RAMBUT PANJANG SAMPING ---
    hy = 5 + y_off
    rect(draw, 12, hy + 3, 20, hy + 8, SKIN)
    # Rambut panjang jatuh di belakang
    rect(draw, 8, hy + 1, 15, hy + 14, HAIR)
    rect(draw, 8, hy + 10, 13, hy + 15, HAIR_DARK)
    rect(draw, 11, hy, 20, hy + 3, HAIR)
    # Bando pink
    rect(draw, 13, hy + 1, 16, hy + 3, HEADBAND)
    px(draw, 14, hy + 1, HEADBAND_HI)

    # Mata menghadap kanan
    if blink:
        rect(draw, 17, hy + 6, 18, hy + 6, EYE)
    else:
        rect(draw, 17, hy + 5, 18, hy + 6, EYE)
        px(draw, 16, hy + 7, BLUSH)

    img = add_pixel_outline(img)
    if facing == "left":
        img = img.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return img


def apply_hurt_flash(img: Image.Image, frame: int) -> Image.Image:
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

    # 1. IDLE 4 ARAH
    anims["idle_down"] = [
        compose_with_shadow(draw_mebel_front_or_back("down", bob=0)),
        compose_with_shadow(draw_mebel_front_or_back("down", bob=1)),
        compose_with_shadow(draw_mebel_front_or_back("down", bob=1, blink=True)),
        compose_with_shadow(draw_mebel_front_or_back("down", bob=0)),
    ]
    anims["idle_up"] = [
        compose_with_shadow(draw_mebel_front_or_back("up", bob=0)),
        compose_with_shadow(draw_mebel_front_or_back("up", bob=1)),
        compose_with_shadow(draw_mebel_front_or_back("up", bob=1)),
        compose_with_shadow(draw_mebel_front_or_back("up", bob=0)),
    ]
    for side in ("right", "left"):
        anims[f"idle_{side}"] = [
            compose_with_shadow(draw_mebel_side(side, bob=0)),
            compose_with_shadow(draw_mebel_side(side, bob=1)),
            compose_with_shadow(draw_mebel_side(side, bob=1, blink=True)),
            compose_with_shadow(draw_mebel_side(side, bob=0)),
        ]

    # 2. WALK 4 ARAH
    anims["walk_down"] = [
        compose_with_shadow(draw_mebel_front_or_back("down", bob=0, left_leg_y=-2, right_arm_y=-1)),
        compose_with_shadow(draw_mebel_front_or_back("down", bob=1)),
        compose_with_shadow(draw_mebel_front_or_back("down", bob=0, right_leg_y=-2, left_arm_y=-1)),
        compose_with_shadow(draw_mebel_front_or_back("down", bob=1)),
    ]
    anims["walk_up"] = [
        compose_with_shadow(draw_mebel_front_or_back("up", bob=0, left_leg_y=-2, right_arm_y=-1)),
        compose_with_shadow(draw_mebel_front_or_back("up", bob=1)),
        compose_with_shadow(draw_mebel_front_or_back("up", bob=0, right_leg_y=-2, left_arm_y=-1)),
        compose_with_shadow(draw_mebel_front_or_back("up", bob=1)),
    ]
    for side in ("right", "left"):
        anims[f"walk_{side}"] = [
            compose_with_shadow(draw_mebel_side(side, bob=0, stride=2)),
            compose_with_shadow(draw_mebel_side(side, bob=1, stride=0)),
            compose_with_shadow(draw_mebel_side(side, bob=0, stride=-2)),
            compose_with_shadow(draw_mebel_side(side, bob=1, stride=0)),
        ]

    # 3. PLACE BOMB
    anims["place_bomb"] = [
        compose_with_shadow(draw_mebel_front_or_back("down", crouch=0)),
        compose_with_shadow(draw_mebel_front_or_back("down", crouch=2, left_arm_y=1, right_arm_y=1)),
        compose_with_shadow(draw_mebel_front_or_back("down", crouch=3, left_arm_y=2, right_arm_y=2)),
        compose_with_shadow(draw_mebel_front_or_back("down", crouch=1)),
    ]

    # 4. HURT / INVULNERABLE
    anims["hurt"] = [
        compose_with_shadow(apply_hurt_flash(draw_mebel_front_or_back("down", bob=-1, hurt_face=True), i))
        for i in range(4)
    ]

    # 5. WIN / VICTORY (lompat ceria + kilau bintang emas & pink)
    win_frames = []
    for i, jump in enumerate([0, -3, -5, -2]):
        f = compose_with_shadow(draw_mebel_front_or_back("down", hands_up=(i >= 1)), dy_jump=jump)
        if i in (1, 2):
            d = ImageDraw.Draw(f)
            px(d, 5, 6, SPARKLE_GOLD)
            px(d, 26, 6, SPARKLE_GOLD)
            px(d, 15, 1, SPARKLE_PINK)
            px(d, 16, 1, SPARKLE_PINK)
        win_frames.append(f)
    anims["win"] = win_frames

    return anims


def save_assets(anims: dict[str, list[Image.Image]], preview_scale: int = 6) -> None:
    os.makedirs(OUT_DIR, exist_ok=True)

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

    master.save(os.path.join(OUT_DIR, "mebel_master_sheet.png"))
    master_preview = master.resize((master.width * 4, master.height * 4), Image.Resampling.NEAREST)
    master_preview.save(os.path.join(OUT_DIR, "mebel_master_preview.png"))


if __name__ == "__main__":
    animations = build_all_animations()
    save_assets(animations)
    print(f"Berhasil generate {len(animations)} animasi Mebel (4 frame/animasi) di ./{OUT_DIR}/")
    print("Urutan baris di mebel_master_sheet.png:")
    for idx, key in enumerate(animations.keys()):
        print(f"  Row {idx}: {key}")
