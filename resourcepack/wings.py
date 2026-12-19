"""Wings for the back (kosmetyki): pixel art drawn by code, one right wing per kind, 40x40.

The wing joins the back at the middle of its left edge (HINGE). The plugin shows it twice (the
left one mirrored) and flaps both around that edge. Our own drawings, shaded with colour ramps.

Run on its own to draw a preview of all wings on a plain mannequin seen from behind:
    python3 wings.py out.png
"""

import math
import os
import random
import sys

from PIL import Image, ImageDraw

SIZE = 40
HINGE = (0, 17)


def ramp(*colors):
    return [tuple(int(c.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for c in colors]


def pick(r, v):
    return r[max(0, min(len(r) - 1, int(v * len(r))))]


def arm(x):
    """Top edge of a wing: rises from the shoulder, peaks, then falls to the tip."""
    t = x / (SIZE - 1)
    return 17 - 15 * math.sin(min(1, t * 1.25) * math.pi / 2) + 9 * max(0, t - 0.7) ** 1.3 * 3


def feathered(colors, glow=None, seed=1):
    """Three rows of feathers under a curved arm: short coverts, then longer and longer ones."""
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = image.load()
    rnd = random.Random(seed)
    rows = [(1.0, 5, 0.0), (0.72, 4, 0.34), (0.42, 3, 0.68)]  # reach down, feather width, light
    for reach, width, light in rows:
        for x in range(SIZE):
            t = x / (SIZE - 1)
            top = arm(x)
            # Long feathers in the outer half, shorter at the shoulder and at the very tip.
            span = (9 + 25 * math.sin(min(1, t * 1.1) * math.pi) ** 0.7 + 6 * t) * reach
            inside = (x % width) / max(1, width - 1)
            span -= 2.2 * abs(inside - 0.5) * 2 + rnd.random() * 0.6  # rounded feather ends
            for y in range(int(top), min(SIZE, int(top + span))):
                d = (y - top) / max(1, span)
                v = light + 0.3 * (1 - d) - 0.12 * (x % width == 0) + 0.06 * (inside > 0.5)
                if y >= top + span - 1.2:
                    v -= 0.22  # the dark end of each feather
                px[x, y] = pick(colors, v)
    for x in range(SIZE):  # the arm itself: a lighter band along the top
        top = int(arm(x))
        for y in range(top, min(SIZE, top + 2)):
            if px[x, y][3]:
                px[x, y] = pick(colors, 0.95 - 0.1 * (y - top))
    if glow:
        for _ in range(26):
            x, y = rnd.randrange(SIZE), rnd.randrange(SIZE)
            if px[x, y][3]:
                px[x, y] = glow
    return image


def webbed(skin, bone, edge=None, claws=None, fingers=4, seed=2, spots=None):
    """A bat or dragon wing: bones fan out from the wrist, skin between them with a scalloped hem."""
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    wrist = (13, 4)
    tips = []
    for i in range(fingers):
        a = math.radians(-8 + i * (88 / (fingers - 1)))
        length = 27 - 3.5 * abs(i - 1)
        tips.append((wrist[0] + length * math.cos(a), wrist[1] + length * math.sin(a) + 1))
    outline = [HINGE, wrist] + tips + [(4, 30), (0, 24)]
    d.polygon(outline, fill=skin[1])
    px = image.load()
    rnd = random.Random(seed)
    for y in range(SIZE):  # shade the skin: lighter near the wrist, darker to the hem
        for x in range(SIZE):
            if px[x, y][3]:
                far = math.hypot(x - wrist[0], y - wrist[1]) / 30
                px[x, y] = pick(skin, 0.78 - far * 0.7 + rnd.random() * 0.08)
    # Scallops: cut arcs between neighbouring tips and along the lower edge.
    cut = Image.new("L", (SIZE, SIZE), 0)
    cd = ImageDraw.Draw(cut)
    hem = tips + [(4, 30)]
    for a, b in zip(hem, hem[1:]):
        mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
        nx, ny = mx - wrist[0], my - wrist[1]
        n = math.hypot(nx, ny)
        r = math.hypot(a[0] - b[0], a[1] - b[1]) * 0.42
        cx, cy = mx + nx / n * r * 0.55, my + ny / n * r * 0.55
        cd.ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    for y in range(SIZE):
        for x in range(SIZE):
            if cut.getpixel((x, y)):
                px[x, y] = (0, 0, 0, 0)
    if edge:  # a glowing hem
        alpha = image.split()[3].load()
        for y in range(1, SIZE - 1):
            for x in range(1, SIZE - 1):
                if alpha[x, y] and not (alpha[x + 1, y + 1] and alpha[x, y + 1] and alpha[x + 1, y]) \
                        and math.hypot(x - wrist[0], y - wrist[1]) > 14:
                    px[x, y] = edge
    if spots:
        for _ in range(14):
            x, y = rnd.randrange(4, SIZE - 2), rnd.randrange(6, SIZE - 4)
            if px[x, y][3] and px[x + 1, y][3]:
                px[x, y] = spots
    d = ImageDraw.Draw(image)
    d.line([HINGE, wrist], fill=bone[1], width=3)
    d.line([(HINGE[0], HINGE[1] - 1), (wrist[0], wrist[1] - 1)], fill=bone[2])
    for tip in tips:
        d.line([wrist, tip], fill=bone[1], width=2)
        d.line([wrist, ((wrist[0] + tip[0]) / 2, (wrist[1] + tip[1]) / 2)], fill=bone[2])
        if claws:
            d.point(tip, fill=claws)
    d.line([wrist, (wrist[0] + 1, wrist[1] - 4)], fill=claws or bone[2], width=2)  # the thumb claw
    return image


def butterfly(colors, border, dots, seed=3):
    """Two rounded lobes with a dark border, veins and bright dots."""
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.ellipse((-12, -2, 38, 24), fill=border)       # the big upper lobe
    d.ellipse((-10, 14, 26, 39), fill=border)       # the lower lobe
    px = image.load()
    shape = image.copy().split()[3]
    inner = Image.new("L", (SIZE, SIZE), 0)
    idr = ImageDraw.Draw(inner)
    idr.ellipse((-12, 1, 35, 21), fill=255)
    idr.ellipse((-10, 17, 23, 36), fill=255)
    for y in range(SIZE):
        for x in range(SIZE):
            if inner.getpixel((x, y)) and shape.getpixel((x, y)):
                far = math.hypot(x - HINGE[0], y - HINGE[1]) / 34
                px[x, y] = pick(colors, 1 - far)
    for i in range(7):  # veins from the body
        a = math.radians(-58 + i * 21)
        d.line([HINGE, (HINGE[0] + 30 * math.cos(a), HINGE[1] + 30 * math.sin(a))], fill=border)
    for y in range(SIZE):
        for x in range(SIZE):
            if not shape.getpixel((x, y)):
                px[x, y] = (0, 0, 0, 0)
    rnd = random.Random(seed)
    for cx, cy, r in ((27, 8, 3), (20, 5, 2), (30, 15, 2), (17, 30, 3), (10, 34, 2), (22, 26, 2)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=border)
        d.ellipse((cx - r + 1, cy - r + 1, cx + r - 1, cy + r - 1), fill=dots[rnd.randrange(len(dots))])
    return image


WHITE = ramp("#7a86a8", "#a4b0cc", "#c8d2e6", "#e4eaf6", "#f6f8ff", "#ffffff")
GOLDEN = ramp("#7a4a08", "#b07a14", "#dca62a", "#f6cc4a", "#ffe98a", "#fffbd8")
RAVEN = ramp("#08080e", "#14141e", "#22222f", "#343446", "#4c4c66", "#70709a")
NIGHT_SKIN = ramp("#0c0612", "#1c0e2a", "#301848", "#4a2670", "#683a98")
BONE = ramp("#18101e", "#3a2c48", "#6a5a80")
EMBER_SKIN = ramp("#1e0402", "#480a04", "#801408", "#b82a0c", "#e85a14")
EMBER_BONE = ramp("#200804", "#5a1a0a", "#a04018")
ICE_SKIN = ramp("#0a2a4a", "#12507e", "#2a86b8", "#62bce0", "#b4e8fa")
ICE_BONE = ramp("#0a2038", "#2a6a98", "#a0dcf4")
MONARCH = ramp("#b83a08", "#e06a10", "#f89a20", "#ffc040", "#ffe27a")
FAIRY = ramp("#5a1a9a", "#8a3ad0", "#b866f0", "#e09aff", "#ffd8ff")

# name -> (picture, light the model gives off 0-15, Polish name)
WINGS = {
    "skrzydla_aniola": (lambda: feathered(WHITE, glow=(255, 255, 255, 255), seed=11), 6, "Skrzydła anioła"),
    "skrzydla_zlote": (lambda: feathered(GOLDEN, glow=(255, 255, 220, 255), seed=12), 10, "Złote skrzydła"),
    "skrzydla_kruka": (lambda: feathered(RAVEN, glow=(150, 120, 255, 255), seed=13), 0, "Skrzydła kruka"),
    "skrzydla_demona": (lambda: webbed(NIGHT_SKIN, BONE, edge=(200, 110, 255, 255), claws=(236, 228, 210, 255),
                                       seed=14), 4, "Skrzydła demona"),
    "skrzydla_smoka": (lambda: webbed(EMBER_SKIN, EMBER_BONE, edge=(255, 196, 60, 255), claws=(255, 236, 170, 255),
                                      seed=15, spots=(255, 150, 40, 255)), 9, "Ogniste skrzydła smoka"),
    "skrzydla_lodowe": (lambda: webbed(ICE_SKIN, ICE_BONE, edge=(236, 252, 255, 255), claws=(255, 255, 255, 255),
                                       fingers=5, seed=16, spots=(255, 255, 255, 255)), 9, "Lodowe skrzydła"),
    "skrzydla_motyla": (lambda: butterfly(MONARCH, (26, 14, 10, 255), [(255, 255, 255, 255)], seed=17), 0,
                        "Skrzydła motyla"),
    "skrzydla_wrozki": (lambda: butterfly(FAIRY, (48, 16, 90, 255), [(255, 255, 255, 255), (140, 255, 240, 255)],
                                          seed=18), 12, "Skrzydła wróżki"),
}


def preview(path, scale=6):
    """Every pair of wings spread behind a plain mannequin seen from behind."""
    try:
        font = __import__("PIL.ImageFont", fromlist=["x"]).truetype(
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    except OSError:
        font = None
    cols, cell_w, cell_h = 4, 560, 420
    rows = (len(WINGS) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell_w, rows * cell_h), (24, 26, 34, 255))
    d = ImageDraw.Draw(sheet)
    for i, (name, (draw, light, label)) in enumerate(WINGS.items()):
        x0, y0 = (i % cols) * cell_w, (i // cols) * cell_h
        d.rounded_rectangle((x0 + 8, y0 + 8, x0 + cell_w - 8, y0 + cell_h - 8), radius=14, fill=(36, 39, 50, 255))
        wing = draw()
        big = wing.resize((SIZE * scale, SIZE * scale), Image.NEAREST)
        cx, top = x0 + cell_w // 2, y0 + 60
        hinge_y = top + 70
        if light:  # a soft glow behind glowing wings
            from PIL import ImageFilter
            halo = Image.new("RGBA", sheet.size, (0, 0, 0, 0))
            for side in (1, -1):
                w = big if side == 1 else big.transpose(Image.FLIP_LEFT_RIGHT)
                halo.alpha_composite(w, (cx + 10 if side == 1 else cx - 10 - w.width, hinge_y - HINGE[1] * scale))
            alpha = halo.split()[3].point(lambda v: v * light // 30)
            halo.putalpha(alpha)
            sheet.alpha_composite(halo.filter(ImageFilter.GaussianBlur(10)))
        u = 7  # mannequin pixel: head 8, body 8x12, arms 4x12, legs 4x12 (cut at the knees)
        grey, dark = (150, 152, 160, 255), (112, 116, 128, 255)
        d = ImageDraw.Draw(sheet)
        d.rectangle((cx - 4 * u, top, cx + 4 * u, top + 8 * u), fill=grey)
        d.rectangle((cx - 4 * u, top + 8 * u, cx + 4 * u, top + 20 * u), fill=dark)
        d.rectangle((cx - 8 * u, top + 8 * u, cx - 4 * u - 1, top + 20 * u), fill=grey)
        d.rectangle((cx + 4 * u + 1, top + 8 * u, cx + 8 * u, top + 20 * u), fill=grey)
        d.rectangle((cx - 4 * u, top + 20 * u, cx - 1, top + 30 * u), fill=(92, 96, 108, 255))
        d.rectangle((cx + 1, top + 20 * u, cx + 4 * u, top + 30 * u), fill=(92, 96, 108, 255))
        for side in (1, -1):
            w = big if side == 1 else big.transpose(Image.FLIP_LEFT_RIGHT)
            sheet.alpha_composite(w, (cx + 4 if side == 1 else cx - 4 - w.width, hinge_y - HINGE[1] * scale))
        d = ImageDraw.Draw(sheet)
        if font:
            d.text((cx - font.getlength(label) / 2, y0 + cell_h - 46), label, font=font, fill=(255, 255, 255, 255))
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    sheet.save(path)


if __name__ == "__main__":
    preview(sys.argv[1] if len(sys.argv) > 1 else "wings-preview.png")
