import os
from PIL import Image, ImageDraw

SIZE = 32
OUT_DIR = "tile_sprites"


def new_tile(bg=(0, 0, 0, 255)) -> tuple[Image.Image, ImageDraw.ImageDraw]:
    img = Image.new("RGBA", (SIZE, SIZE), bg)
    return img, ImageDraw.Draw(img)


def draw_border(draw: ImageDraw.ImageDraw, light, dark) -> None:
    draw.line([(0, 0), (SIZE - 1, 0), (0, 0), (0, SIZE - 1)], fill=light)
    draw.line([(0, SIZE - 1), (SIZE - 1, SIZE - 1), (SIZE - 1, 0), (SIZE - 1, SIZE - 1)], fill=dark)


# 1. Walkable Floor (.)
def tile_walkable() -> Image.Image:
    img, draw = new_tile((58, 64, 72, 255))
    # Subtle stone tile pattern
    draw.rectangle([1, 1, 30, 30], outline=(68, 75, 84, 255))
    for x, y in [(6, 7), (22, 11), (10, 24), (26, 25), (15, 16)]:
        draw.point((x, y), fill=(48, 53, 60, 255))
    return img


# 2. Indestructible Block (#)
def tile_indestructible() -> Image.Image:
    img, draw = new_tile((82, 88, 98, 255))
    draw.rectangle([0, 0, 31, 31], fill=(70, 76, 86, 255), outline=(30, 34, 40, 255))
    draw.rectangle([3, 3, 28, 28], fill=(96, 104, 116, 255), outline=(45, 50, 58, 255))
    draw_border(draw, (130, 140, 154, 255), (40, 44, 52, 255))
    # Corner rivets
    for rx, ry in [(5, 5), (25, 5), (5, 25), (25, 25)]:
        draw.rectangle([rx, ry, rx + 1, ry + 1], fill=(45, 50, 58, 255))
    return img


# 3. Destructible Block (D) - Brick style
def tile_destructible() -> Image.Image:
    img, draw = new_tile((146, 84, 56, 255))
    mortar = (78, 46, 34, 255)
    brick_hi = (176, 106, 72, 255)
    brick_lo = (120, 66, 44, 255)

    for row in range(4):
        y0 = row * 8
        draw.line([(0, y0), (31, y0)], fill=mortar)
        offset = 0 if row % 2 == 0 else 8
        for col in range(-1, 3):
            x0 = col * 16 + offset
            draw.line([(x0, y0), (x0, y0 + 7)], fill=mortar)
            draw.line([(x0 + 1, y0 + 1), (x0 + 14, y0 + 1)], fill=brick_hi)
            draw.line([(x0 + 1, y0 + 7), (x0 + 14, y0 + 7)], fill=brick_lo)
    return img


# 4. Reinforced Block (R) - Green Garden ancient stone + metal bands
def tile_reinforced() -> Image.Image:
    img, draw = new_tile((86, 98, 84, 255))
    draw.rectangle([0, 0, 31, 31], outline=(32, 38, 32, 255))
    # Cracked ancient stone base
    draw.rectangle([2, 2, 29, 29], fill=(104, 116, 100, 255))
    # Steel cross reinforcement
    draw.rectangle([0, 13, 31, 18], fill=(60, 68, 76, 255), outline=(28, 32, 38, 255))
    draw.rectangle([13, 0, 18, 31], fill=(60, 68, 76, 255), outline=(28, 32, 38, 255))
    draw.rectangle([12, 12, 19, 19], fill=(175, 140, 50, 255), outline=(35, 30, 20, 255))
    # Moss accents
    for mx, my in [(4, 4), (5, 4), (4, 5), (25, 26), (26, 26), (26, 25)]:
        draw.point((mx, my), fill=(68, 138, 64, 255))
    return img


# 5. Exit Tile (X)
def tile_exit() -> Image.Image:
    img, draw = new_tile((40, 44, 52, 255))
    draw.rectangle([2, 2, 29, 29], fill=(24, 28, 36, 255), outline=(220, 185, 65, 255))
    draw.rectangle([5, 5, 26, 26], fill=(35, 140, 175, 255), outline=(110, 235, 255, 255))
    draw.rectangle([9, 9, 22, 22], fill=(90, 215, 245, 255))
    draw.rectangle([13, 13, 18, 18], fill=(225, 255, 255, 255))
    return img


# 6. Water Tile (W) - Blue Resort
def tile_water() -> Image.Image:
    img, draw = new_tile((36, 118, 196, 255))
    wave_light = (105, 190, 245, 255)
    wave_dark = (26, 90, 158, 255)
    for y in (6, 16, 26):
        for x in range(2, 28, 8):
            draw.line([(x, y), (x + 3, y)], fill=wave_light)
            draw.line([(x + 2, y + 2), (x + 5, y + 2)], fill=wave_dark)
    return img


# 7. Switch Tile (S) - Blue Resort & Black Fortress
def tile_switch() -> Image.Image:
    img = tile_walkable()
    draw = ImageDraw.Draw(img)
    draw.rectangle([6, 6, 25, 25], fill=(45, 50, 58, 255), outline=(20, 22, 28, 255))
    draw.rectangle([9, 9, 22, 22], fill=(215, 55, 55, 255), outline=(120, 24, 24, 255))
    draw.line([(10, 10), (21, 10)], fill=(255, 130, 120, 255))
    return img


# 8. Gate CLOSED (G)
def tile_gate_closed() -> Image.Image:
    img, draw = new_tile((42, 46, 54, 255))
    # Horizontal frame
    draw.rectangle([0, 0, 31, 4], fill=(95, 102, 114, 255), outline=(25, 28, 34, 255))
    draw.rectangle([0, 27, 31, 31], fill=(95, 102, 114, 255), outline=(25, 28, 34, 255))
    # Vertical iron bars
    for x in range(3, 30, 6):
        draw.rectangle([x, 5, x + 2, 26], fill=(145, 155, 170, 255), outline=(30, 34, 40, 255))
    # Red lock light
    draw.rectangle([14, 14, 17, 17], fill=(235, 45, 45, 255), outline=(40, 15, 15, 255))
    return img


# 9. Gate OPEN (g)
def tile_gate_open() -> Image.Image:
    img = tile_walkable()
    draw = ImageDraw.Draw(img)
    # Retracted top/bottom rails
    draw.rectangle([0, 0, 31, 3], fill=(90, 98, 110, 255), outline=(25, 28, 34, 255))
    draw.rectangle([0, 28, 31, 31], fill=(90, 98, 110, 255), outline=(25, 28, 34, 255))
    # Green open indicator
    draw.rectangle([14, 0, 17, 2], fill=(60, 225, 110, 255))
    draw.rectangle([14, 29, 17, 31], fill=(60, 225, 110, 255))
    return img


# 10. Lava Tile (H) - 3 states: Dormant, Warning, Erupting
def tile_lava(state: str) -> Image.Image:
    if state == "dormant":
        img, draw = new_tile((68, 34, 30, 255))
        draw.rectangle([1, 1, 30, 30], outline=(48, 22, 20, 255))
        # Faint glowing cracks
        for pts in [[(4, 10), (12, 14), (18, 11)], [(10, 24), (22, 20), (27, 25)]]:
            draw.line(pts, fill=(190, 75, 30, 255))
        return img
    if state == "warning":
        img, draw = new_tile((120, 42, 24, 255))
        for pts in [[(3, 9), (14, 15), (26, 10)], [(6, 24), (18, 19), (28, 26)]]:
            draw.line(pts, fill=(255, 175, 45, 255), width=2)
        draw.rectangle([1, 1, 30, 30], outline=(255, 210, 60, 255))
        return img
    # erupting
    img, draw = new_tile((235, 78, 24, 255))
    for bx, by, r in [(9, 10, 4), (22, 14, 5), (13, 23, 4), (24, 25, 3)]:
        draw.ellipse([bx - r, by - r, bx + r, by + r], fill=(255, 195, 45, 255))
        draw.ellipse([bx - 1, by - 1, bx + 1, by + 1], fill=(255, 250, 185, 255))
    return img


# 11. Ice Tile (I) - White Glacier
def tile_ice() -> Image.Image:
    img, draw = new_tile((150, 218, 245, 255))
    draw_border(draw, (220, 248, 255, 255), (102, 174, 212, 255))
    # Glossy diagonal streaks
    draw.line([(5, 12), (12, 5)], fill=(235, 252, 255, 255), width=2)
    draw.line([(16, 26), (26, 16)], fill=(235, 252, 255, 255), width=2)
    draw.line([(9, 22), (19, 12)], fill=(195, 238, 255, 255))
    return img


# 12. Laser Trap (L) - 3 states: Active, Warning, Inactive
def tile_laser(state: str) -> Image.Image:
    img = tile_walkable()
    draw = ImageDraw.Draw(img)
    # Emitter pads left & right
    draw.rectangle([0, 11, 4, 20], fill=(75, 82, 94, 255), outline=(24, 28, 34, 255))
    draw.rectangle([27, 11, 31, 20], fill=(75, 82, 94, 255), outline=(24, 28, 34, 255))

    if state == "active":
        draw.rectangle([5, 13, 26, 18], fill=(255, 45, 65, 255))
        draw.rectangle([5, 15, 26, 16], fill=(255, 215, 220, 255))
    elif state == "warning":
        for x in range(6, 26, 4):
            draw.rectangle([x, 15, x + 1, 16], fill=(255, 205, 55, 255))
        draw.rectangle([2, 14, 3, 17], fill=(255, 205, 55, 255))
        draw.rectangle([28, 14, 29, 17], fill=(255, 205, 55, 255))
    else:  # inactive
        draw.rectangle([2, 14, 3, 17], fill=(55, 195, 95, 255))
        draw.rectangle([28, 14, 29, 17], fill=(55, 195, 95, 255))
    return img


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)

    tiles = {
        "walkable": tile_walkable(),
        "indestructible": tile_indestructible(),
        "destructible": tile_destructible(),
        "reinforced": tile_reinforced(),
        "exit": tile_exit(),
        "water": tile_water(),
        "switch": tile_switch(),
        "gate_closed": tile_gate_closed(),
        "gate_open": tile_gate_open(),
        "lava_dormant": tile_lava("dormant"),
        "lava_warning": tile_lava("warning"),
        "lava_erupting": tile_lava("erupting"),
        "ice": tile_ice(),
        "laser_active": tile_laser("active"),
        "laser_warning": tile_laser("warning"),
        "laser_inactive": tile_laser("inactive"),
    }

    for name, img in tiles.items():
        img.save(os.path.join(OUT_DIR, f"tile_{name}.png"))

    # Create a zoomed 4x4 preview grid (scale 4x)
    cols = 4
    rows = (len(tiles) + cols - 1) // cols
    scale = 4
    pad = 8
    cell = SIZE * scale
    grid = Image.new("RGBA", (cols * (cell + pad) + pad, rows * (cell + pad) + pad), (24, 26, 32, 255))

    for idx, img in enumerate(tiles.values()):
        r, c = divmod(idx, cols)
        zoomed = img.resize((cell, cell), Image.Resampling.NEAREST)
        grid.paste(zoomed, (pad + c * (cell + pad), pad + r * (cell + pad)))

    grid.save(os.path.join(OUT_DIR, "tiles_preview_grid.png"))
    print(f"Generated {len(tiles)} tiles + tiles_preview_grid.png in ./{OUT_DIR}/")


if __name__ == "__main__":
    main()
