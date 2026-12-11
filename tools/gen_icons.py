"""Generate the ice-box journal launcher icon with Pillow only.

The mark is a cream sample plate with a 3 x 2 well grid on a deep pine
gradient. It deliberately echoes the 3 x 2 dot mark in the web page header.
"""
import math
import os
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "android", "res")
SS = 4

# Deep pine -> deep teal gradient
C_TL = (54, 113, 84)
C_TR = (33, 78, 58)
C_BL = (26, 63, 47)
C_BR = (61, 124, 91)
CREAM = (255, 249, 236)
CREAM_EDGE = (232, 223, 202)
WELL = (186, 225, 194)
WELL_EDGE = (105, 167, 121)
DARK_GREEN = (31, 70, 51)


def gradient(size):
    g = Image.new("RGB", (2, 2))
    g.putpixel((0, 0), C_TL)
    g.putpixel((1, 0), C_TR)
    g.putpixel((0, 1), C_BL)
    g.putpixel((1, 1), C_BR)
    return g.resize((size, size), Image.BICUBIC)


def rounded_mask(size, shape, radius_ratio=0.22):
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    if shape == "circle":
        draw.ellipse([0, 0, size - 1, size - 1], fill=255)
    else:
        draw.rounded_rectangle(
            [0, 0, size - 1, size - 1], radius=max(1, int(size * radius_ratio)), fill=255)
    return mask


def draw_mark(base, n, scale=1.0, with_bg=True):
    """Draw the cream plate and six wells centered in an n x n RGBA image."""
    draw = ImageDraw.Draw(base)
    cx = cy = n / 2.0

    # Plate geometry in normalized icon coordinates.
    plate_w = n * 0.62 * scale
    plate_h = n * 0.47 * scale
    plate_left = cx - plate_w / 2
    plate_right = cx + plate_w / 2
    plate_top = cy - plate_h / 2
    plate_bottom = cy + plate_h / 2
    radius = n * 0.075 * scale

    # Soft plate shadow for the foreground/legacy versions.
    if with_bg:
        shadow = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        sd = ImageDraw.Draw(shadow)
        sd.rounded_rectangle(
            [plate_left - n * 0.006, plate_top + n * 0.022,
             plate_right + n * 0.006, plate_bottom + n * 0.026],
            radius=radius, fill=(15, 39, 27, 80))
        shadow = shadow.filter(ImageFilter.GaussianBlur(max(1, int(n * 0.012))))
        base.alpha_composite(shadow)

    # Plate body and a slightly darker rim.
    draw.rounded_rectangle(
        [plate_left, plate_top, plate_right, plate_bottom],
        radius=radius, fill=CREAM + (255,), outline=CREAM_EDGE + (255,),
        width=max(1, int(n * 0.006)))

    # Lid seam / label line across the top of the plate.
    seam_y = plate_top + plate_h * 0.27
    inset = n * 0.035 * scale
    draw.line(
        [(plate_left + inset, seam_y), (plate_right - inset, seam_y)],
        fill=(214, 206, 186, 255), width=max(1, int(n * 0.006)))

    # 3 x 2 well grid in the lower part of the plate.
    grid_left = plate_left + plate_w * 0.095
    grid_right = plate_right - plate_w * 0.095
    grid_top = seam_y + plate_h * 0.12
    grid_bottom = plate_bottom - plate_h * 0.11
    cell_w = (grid_right - grid_left) / 3.0
    cell_h = (grid_bottom - grid_top) / 2.0
    well_radius = min(cell_w, cell_h) * 0.30
    gaps_x = cell_w * 0.14
    gaps_y = cell_h * 0.18

    filled = {(0, 0), (2, 0), (1, 1)}
    for row in range(2):
        for col in range(3):
            x = grid_left + cell_w * (col + 0.5)
            y = grid_top + cell_h * (row + 0.5)
            r = well_radius
            # Well outer ring
            draw.ellipse(
                [x - r - n * 0.006, y - r - n * 0.006,
                 x + r + n * 0.006, y + r + n * 0.006],
                fill=(250, 247, 235, 255), outline=(203, 197, 177, 255),
                width=max(1, int(n * 0.004)))
            if (col, row) in filled:
                draw.ellipse(
                    [x - r, y - r, x + r, y + r],
                    fill=WELL + (255,), outline=WELL_EDGE + (255,),
                    width=max(1, int(n * 0.0045)))
                # Tiny highlight makes the dot read as a sample.
                hr = r * 0.28
                draw.ellipse(
                    [x - r * 0.35 - hr, y - r * 0.35 - hr,
                     x - r * 0.35 + hr, y - r * 0.35 + hr],
                    fill=(240, 252, 242, 180))
            else:
                draw.ellipse(
                    [x - r * 0.72, y - r * 0.72, x + r * 0.72, y + r * 0.72],
                    fill=(238, 243, 231, 255), outline=(208, 219, 204, 255),
                    width=max(1, int(n * 0.0035)))

    # A small snowflake spark at the upper right of the plate.
    sx = plate_right - plate_w * 0.085
    sy = plate_top + plate_h * 0.12
    sr = n * 0.034 * scale
    draw.line([(sx - sr, sy), (sx + sr, sy)], fill=(125, 174, 140, 255), width=max(1, int(n * 0.005)))
    draw.line([(sx, sy - sr), (sx, sy + sr)], fill=(125, 174, 140, 255), width=max(1, int(n * 0.005)))
    for angle in (math.pi / 4, -math.pi / 4):
        dx = math.cos(angle) * sr * 0.82
        dy = math.sin(angle) * sr * 0.82
        draw.line([(sx - dx, sy - dy), (sx + dx, sy + dy)],
                  fill=(125, 174, 140, 255), width=max(1, int(n * 0.0045)))


def make_icon(size, shape="rounded", with_bg=True, scale=1.0):
    n = size * SS
    if with_bg:
        base = gradient(n).convert("RGBA")
        base.putalpha(rounded_mask(n, shape))
    else:
        base = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    draw_mark(base, n, scale=scale, with_bg=with_bg)
    return base.resize((size, size), Image.LANCZOS)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

for name, mult in DENSITIES.items():
    folder = os.path.join(RES, "mipmap-" + name)
    os.makedirs(folder, exist_ok=True)
    px = int(48 * mult)
    fg = int(108 * mult)
    make_icon(px, "rounded").save(os.path.join(folder, "ic_launcher.png"))
    make_icon(px, "circle").save(os.path.join(folder, "ic_launcher_round.png"))
    make_icon(fg, "rounded", with_bg=False, scale=0.82).save(os.path.join(folder, "ic_fg.png"))
    print("generated", name, px, fg)

preview = make_icon(512, "rounded")
preview.save(os.path.join(ROOT, "tools", "icon_preview.png"))
small = preview.resize((48, 48), Image.LANCZOS)
sheet = Image.new("RGB", (256 + 40 + 192, 256), (255, 255, 255))
sheet.paste(preview.resize((256, 256), Image.LANCZOS), (0, 0))
sheet.paste(small.resize((192, 192), Image.NEAREST), (296, 32))
sheet.save(os.path.join(ROOT, "tools", "icon_check.png"))
print("done")
