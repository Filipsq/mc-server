"""The mcoin shop 3.0: one turquoise look for the whole shop and wardrobe.

Every window is a picture of 176x222 GUI pixels drawn over a 6 row chest, at four texture pixels per GUI
pixel so it stays sharp at every GUI scale. The pictures are characters of the font ``mchosting:sklep3``
(sixteen pieces per window, 44x56 GUI pixels each); the player's mcoins are written over the header with
the digits of the same font. Must match ``ShopGlyphs`` in the kosmetyki module.

    python3 resourcepack/shop3.py preview.png      # a board with the windows as the game shows them
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

import cores
from voxels import Scene

W, H = 176, 222
OUT = 4          # texture pixels per GUI pixel in the pack
SS = 2           # drawn this many times bigger, then scaled down for smooth edges
U = OUT * SS

BG = "#071321"
PANEL = "#10243A"
BORDER = "#17627B"
ACTIVE = "#00E5D4"
LIGHT = "#58FFFF"
PRICE = "#FFCB45"
OWNED = "#57E389"
TEXT = "#FFFFFF"
SUBTLE = "#9CB5CE"
CLOSE = "#FF4545"

INTER = "/usr/share/fonts/opentype/inter/Inter-ExtraBold.otf"
INTER_SEMI = "/usr/share/fonts/opentype/inter/Inter-SemiBold.otf"
FALLBACK = "arialbd.ttf" if os.name == "nt" else "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

# Categories of the main window in the order of their tiles: key, label, accent colour.
CATEGORIES = [
    ("plecy", "Strój", "#00E5D4"),
    ("glowa", "Na głowę", "#FF6B6B"),
    ("rekawice", "Rękawice", "#FF9A3A"),
    ("buty", "Buty", "#4AC8FF"),
    ("aury", "Aury", "#C77DFF"),
    ("ozdoby", "Ozdoby", "#FFCB45"),
    ("pety", "Pety", "#57E389"),
    ("latajace", "Latające", "#8FA2FF"),
]

# Windows in the order of their characters in the font (window i starts at U+E400 + 16 * i).
WINDOWS = ["glowne", "karty", "produkt", "potwierdz", "garderoba"]

FIRST_WINDOW = 0xE400
DIGITS = 0xE3F0
DIGIT_ADVANCE = 6   # GUI pixels from one digit to the next
DIGIT_TOP = 16      # y of the digits in the window
BALANCE_RIGHT = 162  # the mcoins end at this x
BALANCE_LEFT = 119   # and never start before this one


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    a, b = (rgb(v) if isinstance(v, str) else v for v in (a, b))
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


def font(size, bold=True):
    """A font `size` GUI pixels tall on the big drawing."""
    for path in ((INTER if bold else INTER_SEMI), FALLBACK):
        if os.path.exists(path) or os.name == "nt":
            return ImageFont.truetype(path, round(size * U))
    raise FileNotFoundError("no font")


def s(*values):
    """GUI pixels to pixels of the big drawing."""
    out = tuple(round(v * U) for v in values)
    return out if len(out) > 1 else out[0]


def canvas():
    return Image.new("RGBA", (W * U, H * U), (0, 0, 0, 0))


def gradient(size, top, bottom):
    w, h = size
    column = Image.new("RGBA", (1, h))
    for y in range(h):
        column.putpixel((0, y), mix(top, bottom, y / max(1, h - 1)))
    return column.resize((w, h))


def panel(image, box, radius, top, bottom, border=None, width=1.0, edge=None):
    """A rounded panel with a top-to-bottom gradient, a border and a thin light on its upper edge."""
    x0, y0, x1, y1 = s(*box)
    size = (x1 - x0, y1 - y0)
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=s(radius), fill=255)
    image.paste(gradient(size, top, bottom), (x0, y0), mask)
    d = ImageDraw.Draw(image)
    if border:
        d.rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=s(radius), outline=rgb(border) if isinstance(border, str) else border,
                            width=max(1, s(width)))
    if edge:
        layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        r = s(radius)
        ld.line((x0 + r, y0 + s(width) + 1, x1 - r, y0 + s(width) + 1), fill=edge, width=max(1, s(0.5)))
        image.alpha_composite(layer)


def glow(image, centre, radius, color, strength=150):
    """A soft round light."""
    cx, cy = s(*centre)
    r = s(radius)
    q = 4  # blurred at quarter size
    layer = Image.new("RGBA", (image.width // q, image.height // q), (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse(((cx - r * 0.6) / q, (cy - r * 0.6) / q, (cx + r * 0.6) / q, (cy + r * 0.6) / q),
                                  fill=rgb(color, strength))
    layer = layer.filter(ImageFilter.GaussianBlur(r * 0.45 / q)).resize(image.size, Image.BILINEAR)
    image.alpha_composite(layer)


def text(image, xy, value, size, fill=TEXT, anchor="la", bold=True, shadow=True):
    d = ImageDraw.Draw(image)
    f = font(size, bold)
    x, y = s(*xy)
    if shadow:
        d.text((x, y + s(0.5)), value, font=f, fill=(2, 8, 16, 200), anchor=anchor)
    d.text((x, y), value, font=f, fill=rgb(fill) if isinstance(fill, str) else fill, anchor=anchor)


def place(image, picture, box, glowing=None, shadow=True):
    """Fits a picture into a box (GUI pixels), standing on its bottom edge, with a shadow under it."""
    x0, y0, x1, y1 = s(*box)
    f = min((x1 - x0) / picture.width, (y1 - y0) / picture.height)
    size = (max(1, round(picture.width * f)), max(1, round(picture.height * f)))
    pic = picture.resize(size, Image.LANCZOS)
    x, y = (x0 + x1 - size[0]) // 2, y1 - size[1]
    if shadow:
        sh = Image.new("RGBA", image.size, (0, 0, 0, 0))
        ImageDraw.Draw(sh).ellipse((x + size[0] * 0.12, y1 - size[1] * 0.10, x + size[0] * 0.88, y1 + size[1] * 0.06),
                                   fill=(0, 4, 10, 150))
        image.alpha_composite(sh.filter(ImageFilter.GaussianBlur(s(0.8))))
    if glowing is not None:
        g = glowing.resize(size, Image.LANCZOS)
        layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
        layer.alpha_composite(g, (x, y))
        layer = layer.filter(ImageFilter.GaussianBlur(s(1.1)))
        image.alpha_composite(layer)
        image.alpha_composite(layer)
    image.alpha_composite(pic, (x, y))


def render(scene, unit=24):
    return scene.render(unit)


# ---- the pictures of the categories: small block models with light from the upper left ----------

def ramp(colors, t):
    t = max(0.0, min(1.0, t)) * (len(colors) - 1)
    i = min(int(t), len(colors) - 2)
    return mix(colors[i], colors[i + 1], t - i)[:3]


def icon_wings():
    """Two spread wings, one along each axis, so the picture is the same on both sides."""
    sc = Scene()
    colors = ["#C45CFF", "#7B5CFF", "#2F9BFF", "#00E5D4", "#7CFFE9"]
    tops = [7, 9, 10, 11, 11, 11, 10, 9, 8, 6]
    bottoms = [3, 2, 1, 0, 1, 2, 3, 5, 6, 5]
    for i, (lo, hi) in enumerate(zip(bottoms, tops)):
        lift = round(i * 0.8)
        for z in range(lo, hi + 1):
            t = (z - lo) / max(1, hi - lo) * 0.7 + 0.3 * (1 - i / 9)
            lit = z == hi or z == lo
            color = "#E8FFFF" if z == hi else ramp(colors, t)
            sc.box(i + 1, 0, z + lift, 1, 1, 1, color, glow=lit)
            sc.box(0, i + 1, z + lift, 1, 1, 1, color, glow=lit)
    sc.box(0, 0, 3, 1, 1, 6, "#12506A")
    return render(sc)


def icon_cap():
    sc = Scene()
    red, dark = "#F0463E", "#B8262A"
    sc.box(0, 0, 0, 7, 7, 3, red, jitter=0.05)
    sc.box(1, 1, 3, 5, 5, 1, red, jitter=0.05)
    sc.box(3, 3, 4, 1, 1, 1, "#FFFFFF")
    sc.box(0, 0, 0, 7, 7, 1, dark)
    sc.box(0, 7, 0, 7, 3, 1, dark)             # the visor
    sc.box(1, 10, 0, 5, 1, 1, dark)
    sc.box(2, 6, 1, 3, 1, 2, "#FFFFFF")        # the badge on the front
    sc.box(3, 6, 2, 1, 1, 1, ACTIVE, glow=True)
    return render(sc)


def glove(sc, x, y, main, dark, light):
    sc.box(x, y, 0, 4, 4, 1, dark)                 # the cuff
    sc.box(x, y, 1, 4, 4, 1, PRICE)
    sc.box(x, y, 2, 4, 4, 4, main)                 # the hand
    sc.box(x, y, 6, 4, 4, 1, light)
    for cx, cy in ((0, 0), (3, 0), (0, 3), (3, 3)):
        sc.remove(x + cx, y + cy, 6)               # rounded finger tips
    sc.box(x + 1, y + 4, 2, 2, 1, 3, light)        # the thumb, towards the viewer
    sc.box(x + 3, y + 1, 4, 1, 2, 1, "#FFF3A0", glow=True)   # a glowing stripe on the back of the hand
    sc.box(x + 1, y + 1, 7, 2, 2, 1, "#FFC23A", glow=True)   # a small flame


def icon_gloves():
    sc = Scene()
    glove(sc, 0, 2, "#E8501E", "#7A1E10", "#FF8A3A")
    glove(sc, 6, 0, "#E8501E", "#7A1E10", "#FF8A3A")
    return render(sc)


def boot(sc, x, y, main, dark, light):
    sc.box(x, y, 0, 3, 7, 1, dark)                 # the sole
    sc.box(x, y, 1, 3, 7, 2, main, jitter=0.05)    # the foot
    sc.box(x, y, 3, 3, 4, 4, main, jitter=0.05)    # the leg
    sc.box(x, y, 7, 3, 4, 1, "#F4FCFF")            # the fur
    sc.box(x, y + 6, 1, 3, 1, 1, light)            # the toe cap
    sc.box(x, y + 4, 3, 3, 1, 1, light)
    sc.box(x + 1, y + 3, 4, 1, 1, 2, LIGHT, glow=True)


def icon_boots():
    sc = Scene()
    boot(sc, 0, 0, "#2FA8E8", "#0E4A78", "#8AE0FF")
    boot(sc, 5, 1, "#2FA8E8", "#0E4A78", "#8AE0FF")
    return render(sc)


def ring(sc, cx, cy, z, r, colors, step=10, part=(0, 360), glow=True):
    seen = set()
    for deg in range(part[0], part[1], step):
        a = math.radians(deg)
        p = (round(cx + r * math.cos(a)), round(cy + r * math.sin(a)))
        if p not in seen:
            seen.add(p)
            sc.box(p[0], p[1], z, 1, 1, 1, ramp(colors, (deg % 360) / 360), glow=glow)


def figure(sc, x, y, z, shirt="#2A5878", legs="#1C3A56", skin="#E8B98F", hair="#4A2E1C"):
    sc.box(x, y, z, 2, 1, 3, legs)
    sc.box(x, y, z + 3, 2, 1, 3, shirt)
    sc.box(x - 1, y, z + 3, 1, 1, 3, skin)
    sc.box(x + 2, y, z + 3, 1, 1, 3, skin)
    sc.box(x, y, z + 6, 2, 2, 2, skin)
    sc.box(x, y, z + 7, 2, 2, 1, hair)


def icon_aura():
    sc = Scene()
    purple = ["#F0A0FF", "#C45CFF", "#7B5CFF", "#C45CFF", "#F0A0FF"]
    figure(sc, 4, 4, 0, shirt="#00B8B0", legs="#1C4A6E")
    ring(sc, 4.5, 4.5, 0, 4.4, purple, step=6)
    for x, y, z, c in ((0, 8, 4, "#FFFFFF"), (9, 1, 5, "#F0A0FF"), (8, 8, 7, "#58FFFF"), (1, 1, 8, "#FFFFFF"),
                       (9, 5, 2, "#C45CFF"), (5, 9, 9, "#F0A0FF"), (0, 4, 10, "#58FFFF")):
        sc.box(x, y, z, 1, 1, 1, c, glow=True)
    return render(sc)


def icon_ornaments():
    sc = Scene()
    gold = ["#FFF3A0", "#FFCB45", "#F09A1E", "#FFCB45", "#FFF3A0"]
    ring(sc, 4, 4, 9, 3.4, gold, step=8)
    crystal = ["#E8FFFF", "#58FFFF", "#00C8D8", "#1E7ACD"]
    for z, (lo, n) in enumerate(((3, 2), (2, 4), (2, 4), (2, 4), (3, 2), (3, 2))):
        for i in range(n):
            for j in range(n):
                t = (z / 5) * 0.6 + (i + j) / (2 * n) * 0.5
                sc.box(lo + i, lo + j, 1 + z, 1, 1, 1, ramp(crystal, 1 - t), glow=z in (1, 4) or (i + j) == 0)
    sc.box(0, 6, 0, 1, 1, 1, "#FFFFFF", glow=True)
    sc.box(7, 1, 4, 1, 1, 1, "#FFF3A0", glow=True)
    return render(sc)


def icon_fox():
    sc = Scene()
    fox, dark, white = "#F08A2A", "#3A2A24", "#FFF6E8"
    for x, y in ((0, 1), (3, 1), (0, 5), (3, 5)):
        sc.box(x, y, 0, 1, 1, 1, dark)                 # paws
    sc.box(0, 0, 1, 4, 7, 3, fox, jitter=0.05)         # the body
    sc.box(1, 0, 1, 2, 7, 1, white)                    # the belly
    sc.box(1, -3, 3, 2, 3, 2, fox)                     # the tail, up behind
    sc.box(1, -4, 4, 2, 1, 2, white)
    sc.box(-1, 5, 3, 6, 4, 4, fox, jitter=0.05)        # the head
    sc.box(0, 8, 3, 1, 1, 2, white)                    # cheeks
    sc.box(3, 8, 3, 1, 1, 2, white)
    sc.box(1, 9, 3, 2, 2, 2, white)                    # the snout
    sc.box(1, 10, 4, 2, 1, 1, dark)                    # the nose
    sc.box(0, 8, 5, 1, 1, 1, "#1A1414")                # eyes
    sc.box(3, 8, 5, 1, 1, 1, "#1A1414")
    for x in (-1, 3):
        sc.box(x, 6, 7, 2, 2, 1, fox)                  # ears
        sc.box(x, 6, 8, 2 if x < 0 else 2, 1, 1, dark)
    return render(sc)


def icon_dragon():
    sc = Scene()
    body, belly, wing = "#7A5CFF", "#C8B8FF", "#58FFFF"
    for i in range(4):                                 # wings, raised behind on both sides
        for side in (-1, 1):
            x = 3 + i if side > 0 else -1 - i
            for z in range(3 + i, 5 + 2 * i):
                sc.box(x, 0, z, 1, 1, 1, ramp([wing, "#B48CFF"], (z - 3) / 8), glow=z == 3 + i)
            sc.box(x, 0, 5 + 2 * i, 1, 1, 1, "#E8FFFF", glow=True)
    sc.box(0, 0, 0, 3, 4, 3, body)                     # the body
    sc.box(1, 3, 0, 1, 1, 2, belly)
    sc.box(3, 0, 0, 2, 1, 1, body)                     # the tail, curled to the side
    sc.box(5, 0, 0, 1, 1, 2, body)
    sc.box(5, 0, 2, 1, 1, 1, PRICE, glow=True)
    sc.box(-1, 1, 3, 5, 5, 4, body)                    # the head
    sc.box(0, 6, 3, 3, 1, 2, "#9478FF")                # the snout
    sc.box(-1, 5, 5, 1, 1, 1, "#FFF3A0", glow=True)    # eyes
    sc.box(3, 5, 5, 1, 1, 1, "#FFF3A0", glow=True)
    sc.box(-1, 2, 7, 1, 1, 2, "#FFFFFF")               # horns
    sc.box(3, 2, 7, 1, 1, 2, "#FFFFFF")
    sc.box(0, 0, 3, 3, 1, 1, body)
    return render(sc)


def icon_chest():
    sc = Scene()
    wood, dark, gold = "#1A9AA8", "#0B5568", "#FFCB45"
    sc.box(0, 0, 0, 8, 6, 3, wood, jitter=0.05)
    sc.box(0, 0, 3, 8, 6, 1, dark)
    sc.box(0, 0, 4, 8, 6, 2, wood, jitter=0.05)
    sc.box(1, 1, 6, 6, 4, 1, "#22B4C0")
    for x in (1, 6):
        sc.box(x, 0, 0, 1, 6, 6, gold)
        sc.box(x, 1, 6, 1, 4, 1, gold)
    sc.box(3, 5, 2, 2, 1, 2, "#FFF3A0", glow=True)
    sc.box(3, 2, 7, 2, 2, 1, "#FFF3A0", glow=True)
    return render(sc)


ICONS = {"plecy": icon_wings, "glowa": icon_cap, "rekawice": icon_gloves, "buty": icon_boots, "aury": icon_aura,
         "ozdoby": icon_ornaments, "pety": icon_fox, "latajace": icon_dragon}


# ---- small flat signs --------------------------------------------------------------------------

def coin(size):
    """An mcoin: a gold coin with a turquoise M."""
    n = round(size * U)
    big = Image.new("RGBA", (n * 2, n * 2), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    m = n * 2
    d.ellipse((0, m * 0.06, m - 1, m - 1), fill=rgb("#A8641A"))
    d.ellipse((0, 0, m - 1, m * 0.94), fill=rgb("#FFCB45"))
    d.ellipse((m * 0.12, m * 0.10, m * 0.88, m * 0.84), fill=rgb("#FFE38A"), outline=rgb("#E89A1E"), width=max(2, m // 22))
    f = ImageFont.truetype(INTER if os.path.exists(INTER) else FALLBACK, round(m * 0.5))
    d.text((m / 2, m * 0.47), "M", font=f, fill=rgb("#B86A12"), anchor="mm")
    d.arc((m * 0.07, m * 0.05, m * 0.93, m * 0.89), 200, 290, fill=(255, 255, 255, 230), width=max(2, m // 18))
    return big.resize((n, n), Image.LANCZOS)


def sign(image, kind, box, color):
    """The signs of the right column and the bottom bar, drawn with lines."""
    x0, y0, x1, y1 = s(*box)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r = (x1 - x0) / 2
    d = ImageDraw.Draw(image)
    c = rgb(color)
    w = max(2, s(1.1))
    if kind == "close":
        for a, b in (((-1, -1), (1, 1)), ((-1, 1), (1, -1))):
            d.line((cx + a[0] * r * 0.5, cy + a[1] * r * 0.5, cx + b[0] * r * 0.5, cy + b[1] * r * 0.5), fill=c, width=s(1.6))
        for px, py in ((-1, -1), (1, 1), (-1, 1), (1, -1)):
            d.ellipse((cx + px * r * 0.5 - s(0.8), cy + py * r * 0.5 - s(0.8), cx + px * r * 0.5 + s(0.8), cy + py * r * 0.5 + s(0.8)), fill=c)
    elif kind == "star":
        pts = []
        for i in range(10):
            a = -math.pi / 2 + i * math.pi / 5
            rr = r * (0.72 if i % 2 == 0 else 0.32)
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a) + r * 0.04))
        d.polygon(pts, fill=c)
        d.line(pts + [pts[0]], fill=mix(color, "#FFFFFF", 0.5), width=max(1, s(0.3)))
    elif kind == "hanger":
        d.arc((cx - r * 0.2, cy - r * 0.78, cx + r * 0.2, cy - r * 0.38), 150, 420, fill=c, width=w)
        d.line((cx, cy - r * 0.38, cx, cy - r * 0.22), fill=c, width=w)
        d.line((cx, cy - r * 0.22, cx - r * 0.68, cy + r * 0.3, cx + r * 0.68, cy + r * 0.3, cx, cy - r * 0.22), fill=c, width=w, joint="curve")
    elif kind == "sets":
        for i, a in enumerate((90, 160, 255)):
            o = (i - 1) * r * 0.26
            d.rounded_rectangle((cx - r * 0.5 + o, cy - r * 0.5 - o * 0.6, cx + r * 0.3 + o, cy + r * 0.42 - o * 0.6), radius=s(1.2),
                                fill=rgb(PANEL), outline=rgb(color, a), width=w)
    elif kind in ("left", "right"):
        k = -1 if kind == "left" else 1
        d.line((cx - k * r * 0.25, cy - r * 0.45, cx + k * r * 0.3, cy, cx - k * r * 0.25, cy + r * 0.45), fill=c, width=s(1.5), joint="curve")
    elif kind == "back":
        # The open door of every "back" button on the server (legendy_gui.nav_icon), in the shop's smooth lines.
        def at(px, py):
            return cx + px * r, cy + py * r

        gold, wood = rgb("#FFCB45"), rgb("#C98A3A")
        d.rounded_rectangle((*at(-0.52, -0.86), *at(0.52, 0.72)), radius=s(0.7), fill=gold)
        d.rectangle((*at(-0.36, -0.7), *at(0.36, 0.72)), fill=rgb("#0A1020"))
        d.polygon([at(-0.36, -0.7), at(0.1, -0.52), at(0.1, 0.92), at(-0.36, 0.72)], fill=wood)
        d.line((*at(-0.36, -0.7), *at(0.1, -0.52)), fill=rgb("#F3C27A"), width=max(1, s(0.35)))
        d.line((*at(0.1, -0.52), *at(0.1, 0.92)), fill=rgb("#8A5A22"), width=max(1, s(0.35)))
        d.ellipse((*at(-0.09, 0.08), *at(0.03, 0.24)), fill=rgb("#FFFFFF"))
        for x0, x1 in ((-0.84, -0.44), (0.18, 0.84)):
            d.line((*at(x0, 0.74), *at(x1, 0.74)), fill=gold, width=max(2, s(0.8)))
    elif kind == "owned":
        d.line((cx - r * 0.5, cy + r * 0.02, cx - r * 0.12, cy + r * 0.4, cx + r * 0.55, cy - r * 0.4), fill=c, width=s(1.7), joint="curve")
    elif kind == "plus":
        d.line((cx - r * 0.45, cy, cx + r * 0.45, cy), fill=c, width=s(1.4))
        d.line((cx, cy - r * 0.45, cx, cy + r * 0.45), fill=c, width=s(1.4))


# ---- the frame every window shares ------------------------------------------------------------

def slot_xy(slot):
    """Top left corner of a chest slot's 18x18 cell."""
    return 7 + 18 * (slot % 9), 17 + 18 * (slot // 9)


def inventory(image):
    # The player's inventory.
    line = ImageDraw.Draw(image)
    line.line((s(8), s(129), s(W - 8), s(129)), fill=rgb(BORDER, 150), width=max(1, s(0.4)))
    text(image, (9, 131), "EKWIPUNEK", 4.4, SUBTLE, shadow=False)
    for row in range(4):
        y = 139 + 18 * row + (4 if row == 3 else 0)
        for col in range(9):
            x = 7 + 18 * col
            panel(image, (x + 0.75, y + 0.75, x + 17.25, y + 17.25), 2.5, "#0B1A2C", "#0E2135", "#153048", 0.5)


def shell():
    """The empty window: the rounded dark panel with its faint lights."""
    image = canvas()
    panel(image, (0, 0, W, H), 7, "#0A1B2E", BG, BORDER, 1.25, rgb(LIGHT, 120))
    glow(image, (30, 20), 60, ACTIVE, 46)
    glow(image, (160, 120), 50, "#2F6BFF", 30)
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s(W) - 1, s(H) - 1), radius=s(7), fill=255)
    image.putalpha(mask)   # the lights stay inside the rounded window
    return image


def frame(title, subtitle, emblem):
    """The window with its header and the player's inventory; rows 2-5 are left for the caller."""
    image = shell()
    # The header: rows 0-1 and the title line.
    panel(image, (5, 5, W - 5, 51), 5, "#143350", "#0C2136", BORDER, 0.75, rgb(LIGHT, 150))
    glow(image, (24, 28), 22, ACTIVE, 90)
    pic, lit = emblem
    place(image, pic, (8, 10, 39, 45), lit)
    text(image, (42, 14), title, 9)
    text(image, (42.3, 28), subtitle, 4.6, SUBTLE, bold=False)
    # The player's mcoins: a pill with a coin; the number is written by the game.
    panel(image, (101, 11, 167, 29), 9, "#0A1626", "#081220", PRICE, 0.75)
    image.alpha_composite(coin(13), s(103.5, 13.5))
    # "Buy mcoins" under it.
    panel(image, (101, 32, 167, 46), 7, "#0FB6B0", "#078A8E", LIGHT, 0.6, rgb("#FFFFFF", 140))
    sign(image, "plus", (111, 34, 121, 44), "#FFFFFF")
    text(image, (124, 35.2), "Doładuj", 6, "#FFFFFF")
    inventory(image)
    return image


def button(image, slot, kind, color, fill=("#143350", "#0C2136"), border=BORDER):
    x, y = slot_xy(slot)
    panel(image, (x + 0.5, y + 0.5, x + 17.5, y + 17.5), 4, fill[0], fill[1], border, 0.75, rgb("#FFFFFF", 70))
    sign(image, kind, (x + 2, y + 2, x + 16, y + 16), color)


def finish(image):
    return image.resize((W * OUT, H * OUT), Image.LANCZOS)


def main_window():
    image = frame("Sklep mcoin", "Wygląd dla Twojej postaci", icon_chest())
    for i, (key, label, accent) in enumerate(CATEGORIES):
        x = 7 + 36 * (i % 4)
        y = 53 + 36 * (i // 4)
        panel(image, (x + 1, y + 1, x + 35, y + 35), 4.5, "#17395A", "#0C1E33", BORDER, 0.75, rgb(LIGHT, 170))
        glow(image, (x + 18, y + 15), 17, accent, 105)
        pic, lit = ICONS[key]()
        place(image, pic, (x + 3, y + 2.5, x + 33, y + 26.5), lit)
        text(image, (x + 18, y + 30.6), label, 4.8, anchor="mm")
    button(image, 26, "hanger", LIGHT)
    button(image, 35, "star", PRICE)
    button(image, 44, "sets", LIGHT)
    button(image, 53, "close", "#FFFFFF", ("#FF5A5A", "#C8262E"), "#FF9A9A")
    return finish(image)


# Shelves (tabs) of every category, in the order of the Shelf enum of the plugin.
TABS = {
    "plecy": ["Peleryny", "Skrzydła", "Plecaki", "Zbroje"],
    "glowa": ["Czapki", "Hełmy", "Zwierzaki", "Dodatki"],
    "rekawice": ["Klasyczne", "Animowane", "Specjalne"],
    "buty": ["Klasyczne", "Animowane", "Ze śladami"],
    "aury": ["Aury", "Ślady", "Teleporty"],
    "ozdoby": ["Aureole", "Kryształy", "Orbity", "Latające"],
    "pety": ["Zwierzęta", "Fantasy"],
    "latajace": ["Ptaki", "Smoki", "Magiczne"],
}
TITLES = {"plecy": "Strój", "glowa": "Na głowę", "rekawice": "Rękawice", "buty": "Buty", "aury": "Aury",
          "ozdoby": "Ozdoby", "pety": "Chodzące pety", "latajace": "Latające pety"}

# Characters of the smaller pictures (see ShopFont in the plugin).
SUB_DIGITS = 0xE3E0     # the mcoins in the header of the other windows
PRICE_DIGITS = 0xE3D0   # prices on the cards
PAGE_DIGITS = 0xE3C0    # the page number; the eleventh character is the slash
CARD = 0xE3B0           # the card: for sale, owned, worn
FILTER_ON = 0xE3B3      # the lit "only mine" and "favourites" buttons
EMBLEM = 0xE390         # + category: its small picture
TITLE = 0xE380          # + category: its name
TAB = 0xE300            # + 8 * category + 2 * tab (+ 1 when chosen)
PRODUCT = 0xE800        # + number of the cosmetic in the Cosmetic enum
BIG = 0xEA00            # + the same number: the big picture of the product's own window
NAME = 0xEE00           # + 2 * the same number: the product's name, in two pieces
BUTTON = 0xE360         # try on, buy, put on, take off, add to favourites, in favourites
COLLECTION_BUTTON = 0xE366   # "the whole collection" in the product window
CHIP = 0xE368           # "owned" and "worn" in place of the price
EFFECTS_SWITCH = 0xE36A  # the wardrobe's switch of other players' effects: shown, hidden
BIG_PRICE_DIGITS = 0xE3A0   # the price in the product's window
AFTER_DIGITS = 0xE370       # the mcoins left after buying
FAVOURITES = 8          # the "category" of the favourites list, for its name and emblem
TILE_ON = 0xE36C        # a lit tile of the wardrobe: upper row, lower row
SMALL = 0xEC00          # + number of the cosmetic: its small picture on an upper tile; + 0x100 on a lower one

# Tiles of the wardrobe, in the order of the categories of the main window: column and row of each.
WARDROBE_TILES = [(1, 2), (0, 2), (0, 3), (1, 3), (7, 2), (8, 2), (7, 3), (8, 3)]

BIG_PRICE_TOP = 41
AFTER_TOP = 59
BUTTON_TOPS = (55, 73, 73, 73, 91, 91)

SUB_DIGIT_TOP = 10
SUB_BALANCE_LEFT = 124
CARD_TOP = 53
PRICE_TOP = 96
PAGE_TOP = 113
SMALL_ADVANCE = 5       # of a price or page digit
PICTURE_TOP = 56
PICTURE = (30, 34)      # size of a product's picture on its card
TAB_TOP = 37


def piece(size):
    """A clear picture of this many GUI pixels, on the big drawing."""
    return Image.new("RGBA", (round(size[0] * U), round(size[1] * U)), (0, 0, 0, 0))


def done(image):
    """Scales a piece down for the pack and makes the game measure its full width: a character is as wide
    as its last column with a pixel that is not clear, so the bottom right pixel is never fully clear."""
    out = image.resize((image.width // SS, image.height // SS), Image.LANCZOS)
    r, g, b, a = out.getpixel((out.width - 1, out.height - 1))
    out.putpixel((out.width - 1, out.height - 1), (r, g, b, max(a, 2)))
    return out


def strip(characters, size, advance, color, height=8, shadow=True):
    """Characters in cells of the same width, for numbers the game writes itself. The game moves on by the
    width of a character's ink and one pixel, so no character may be wider than advance - 1 pixels: the
    size is lowered until the widest one fits, and every cell is marked to be exactly that wide."""
    cell_w, cell_h = advance * U, height * U
    room = (advance - 1) * U
    while max(font(size).getbbox(ch)[2] - font(size).getbbox(ch)[0] for ch in characters) > room - SS:
        size -= 0.1
    image = Image.new("RGBA", (cell_w * len(characters), cell_h), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    f = font(size)
    for i, ch in enumerate(characters):
        cx = i * cell_w + room / 2
        if shadow:
            d.text((cx, cell_h * 0.5 + s(0.4)), ch, font=f, fill=(40, 20, 0, 190), anchor="mm")
        d.text((cx, cell_h * 0.5), ch, font=f, fill=rgb(color), anchor="mm")
    image = image.resize((advance * OUT * len(characters), height * OUT), Image.LANCZOS)
    clear = Image.new("RGBA", (OUT, height * OUT), (0, 0, 0, 0))
    for i in range(len(characters)):
        image.paste(clear, ((i + 1) * advance * OUT - OUT, 0))   # nothing past the cell's last column
        x = (i + 1) * advance * OUT - OUT - 1
        r, g, b, a = image.getpixel((x, height * OUT - 1))
        image.putpixel((x, height * OUT - 1), (r, g, b, max(a, 2)))
    return image


def digits(size=8.6):
    """The digits of the mcoin balance: ten cells of 6x8 GUI pixels, gold with a dark edge."""
    return strip("0123456789", size, DIGIT_ADVANCE, "#FFD86A")


def sub_header(image):
    """The header of every window but the main one: a low bar with the name on the left, level with the
    mcoins on the right, and "buy mcoins" under them."""
    panel(image, (5, 5, W - 5, 34), 5, "#143350", "#0C2136", BORDER, 0.75, rgb(LIGHT, 150))
    panel(image, (112, 8, 167, 20), 6, "#0A1626", "#081220", PRICE, 0.7)
    image.alpha_composite(coin(9), s(113.7, 9.5))
    panel(image, (112, 21.5, 167, 32), 5, "#0FB6B0", "#078A8E", LIGHT, 0.55, rgb("#FFFFFF", 140))
    sign(image, "plus", (120, 22.75, 128, 30.75), "#FFFFFF")
    text(image, (130, 26.9), "Doładuj", 5.4, "#FFFFFF", anchor="lm")


def showcase(image):
    """The lit stand of the product windows: where the big picture goes."""
    panel(image, (8, 36, 96, 107), 5, "#17395A", "#0A1A2C", BORDER, 0.75, rgb(LIGHT, 170))
    glow(image, (52, 68), 44, ACTIVE, 70)
    glow(image, (52, 96), 30, "#2F9BFF", 60)
    d = ImageDraw.Draw(image)
    d.ellipse((s(24), s(93), s(80), s(104)), outline=rgb(ACTIVE, 110), width=max(1, s(0.5)))
    d.ellipse((s(32), s(95.5), s(72), s(102.5)), outline=rgb(LIGHT, 70), width=max(1, s(0.4)))


def price_pill(image, top):
    panel(image, (101, top, 165, top + 13), 6.5, "#0A1626", "#081220", PRICE, 0.7)   # the chips cover it exactly
    image.alpha_composite(coin(9), s(103, top + 2))


def product_window():
    """A product's own window: the big picture, the price and the buttons (their labels are written by
    the game, so one frame serves "buy", "put on" and "take off")."""
    image = shell()
    sub_header(image)
    showcase(image)
    price_pill(image, 38)
    for top in (54, 72, 90):
        panel(image, (98, top, 168, top + 16), 5, "#143350", "#0C2136", BORDER, 0.75, rgb(LIGHT, 110))
    button(image, 45, "back", LIGHT)
    button(image, 53, "close", "#FFFFFF", ("#FF5A5A", "#C8262E"), "#FF9A9A")
    inventory(image)
    return finish(image)


def confirm_window():
    """"Do you really buy it?": the price, what is left afterwards and two big buttons."""
    image = shell()
    sub_header(image)
    showcase(image)
    price_pill(image, 38)
    text(image, (100, 52.2), "Po zakupie zostanie Ci", 3.9, SUBTLE, bold=False, shadow=False)
    panel(image, (101, 57, 165, 70), 6.5, "#0A1626", "#081220", BORDER, 0.7)
    image.alpha_composite(coin(9), s(103, 59))
    panel(image, (98, 72, 168, 88), 5, "#3FD27C", "#1E9A52", "#9CF4BE", 0.8, rgb("#FFFFFF", 150))
    text(image, (133, 80.2), "Kupuję", 6.4, "#FFFFFF", anchor="mm")
    panel(image, (98, 90, 168, 106), 5, "#3A1A26", "#2A121C", CLOSE, 0.8, rgb("#FFFFFF", 60))
    text(image, (133, 98.2), "Anuluj", 6, "#FFB4B4", anchor="mm")
    button(image, 45, "back", LIGHT)
    button(image, 53, "close", "#FFFFFF", ("#FF5A5A", "#C8262E"), "#FF9A9A")
    inventory(image)
    return finish(image)


def mannequin():
    """A glowing figure for the middle of the wardrobe."""
    sc = Scene()
    body, light = "#16A8B8", "#58FFFF"
    sc.box(0, 0, 0, 2, 2, 6, "#0E7C92")
    sc.box(2, 0, 0, 2, 2, 6, "#0E7C92")
    sc.box(0, 0, 6, 4, 2, 6, body)
    sc.box(-2, 0, 6, 2, 2, 6, "#1290A4")
    sc.box(4, 0, 6, 2, 2, 6, "#1290A4")
    sc.box(0, -1, 12, 4, 4, 4, "#22C4D0")
    sc.box(1, 2, 13, 1, 1, 1, light, glow=True)
    sc.box(3, 2, 13, 1, 1, 1, light, glow=True)
    sc.box(1, 1, 9, 2, 1, 1, light, glow=True)
    return sc.render(40)


def wardrobe_window():
    """The wardrobe: what the player wears now, a tile for every place, around a glowing figure."""
    image = shell()
    sub_header(image)
    glow(image, (16, 15), 12, ACTIVE, 110)
    sign(image, "hanger", (8, 7, 24, 23), LIGHT)
    text(image, (26, 15), "Garderoba", 8.2, anchor="lm")
    for i, label in enumerate(("Moje", "Sklep", "Zestawy")):
        x = 7 + 54 * i
        if i == 0:
            panel(image, (x + 0.5, 37.5, x + 53.5, 50.5), 4, mix(ACTIVE, "#143350", 0.5), mix(ACTIVE, "#0C2136", 0.72),
                  ACTIVE, 0.8, rgb("#FFFFFF", 130))
        else:
            panel(image, (x + 0.5, 37.5, x + 53.5, 50.5), 4, "#122C46", "#0C1E33", "#17465E", 0.6)
        text(image, (x + 27, 44.1), label, 4.6, "#FFFFFF" if i == 0 else SUBTLE, anchor="mm", shadow=i == 0)
    panel(image, (44, 54, 132, 106), 5, "#17395A", "#0A1A2C", BORDER, 0.75, rgb(LIGHT, 170))
    glow(image, (88, 76), 40, ACTIVE, 80)
    d = ImageDraw.Draw(image)
    d.ellipse((s(62), s(93), s(114), s(104)), outline=rgb(ACTIVE, 130), width=max(1, s(0.5)))
    d.ellipse((s(70), s(95.5), s(106), s(102.5)), outline=rgb(LIGHT, 80), width=max(1, s(0.4)))
    pic, lit = mannequin()
    place(image, pic, (64, 56, 112, 101), lit)
    for (key, _label, accent), (col, row) in zip(CATEGORIES, WARDROBE_TILES):
        x, y = 7 + 18 * col, 17 + 18 * row
        panel(image, (x + 0.5, y + 0.5, x + 17.5, y + 17.5), 4, "#122C46", "#0C1E33", "#17465E", 0.6)
        pic, _lit = ICONS[key]()
        ghost = pic.convert("LA").convert("RGBA")
        ghost.putalpha(pic.getchannel("A").point(lambda v: v * 70 // 255))
        place(image, ghost, (x + 3, y + 3, x + 15, y + 15), None, shadow=False)
    panel(image, (7.5, 89.5, 42.5, 106.5), 4, "#2A1A26", "#20121C", "#8A3A4A", 0.6)
    text(image, (25, 98.2), "Zdejmij", 4.4, "#FFB4B4", anchor="mm")
    panel(image, (133.5, 89.5, 168.5, 106.5), 4, "#143350", "#0C2136", BORDER, 0.6)
    sign(image, "star", (136, 92, 148, 104), PRICE)
    text(image, (157.5, 98.2), "Ulubione", 3.7, "#FFFFFF", anchor="mm")
    button(image, 45, "back", LIGHT)
    button(image, 53, "close", "#FFFFFF", ("#FF5A5A", "#C8262E"), "#FF9A9A")
    inventory(image)
    return finish(image)


def effects_switch(hidden):
    """The wardrobe's switch under the figure: other players' effects shown (lit) or hidden (grey)."""
    image = piece((54, 18))
    color = SUBTLE if hidden else ACTIVE
    panel(image, (0.5, 1.5, 53.5, 16.5), 5, mix(color, "#143350", 0.6), mix(color, "#0C2136", 0.78), color, 0.8,
          rgb("#FFFFFF", 90 if hidden else 130))
    d = ImageDraw.Draw(image)
    # A little switch on the left: the knob right when shown, left when hidden.
    panel(image, (3.5, 5, 15.5, 13), 4, "#0A1626", "#081220", color, 0.5)
    knob = 4.6 if hidden else 10.6
    d.ellipse((s(knob), s(5.9), s(knob + 4), s(9.9 + 2.2)), fill=rgb("#FFFFFF" if not hidden else SUBTLE))
    text(image, (18.5, 6.4), "Efekty innych", 4.1, "#FFFFFF", anchor="lm", shadow=not hidden)
    text(image, (18.5, 12.0), "ukryte" if hidden else "widoczne", 3.7, SUBTLE if hidden else LIGHT, anchor="lm",
         bold=False, shadow=False)
    return done(image)


def tile_on():
    image = piece((18, 18))
    panel(image, (0.5, 0.5, 17.5, 17.5), 4, "#1B4468", "#0C1E33", ACTIVE, 0.9, rgb(LIGHT, 200))
    return done(image)


def small_piece(name):
    import products
    image = piece((16, 16))
    pic = products.picture(name, 128, margin=0.02)
    place(image, pic.crop(pic.getbbox()), (1, 1, 15, 15), None, shadow=False)
    return done(image)


BUTTONS = [  # label, colours of the fill, colour of the label, sign
    ("Przymierz", ("#16607A", "#0E3F58"), "#FFFFFF", "hanger"),
    ("Kup", ("#FFCB45", "#E89A1E"), "#3A2200", "coin"),
    ("Załóż", ("#3FD27C", "#1E9A52"), "#FFFFFF", "owned"),
    ("Zdejmij", ("#2A4A68", "#1A3048"), "#FFFFFF", "close"),
    ("Do ulubionych", ("#16395A", "#0E2740"), "#FFFFFF", "star_off"),
    ("W ulubionych", ("#7A5A14", "#4A360C"), "#FFE38A", "star"),
]


def button_label(index):
    """What a button of the product window says and looks like, 64x14, laid over its frame."""
    label, fill, color, kind = BUTTONS[index]
    image = piece((64, 14))
    panel(image, (0, 0, 64, 14), 4, fill[0], fill[1], None, 0.5, rgb("#FFFFFF", 110))
    size = 5.6
    while font(size).getlength(label) > 44 * U:
        size -= 0.2
    width = font(size).getlength(label) / U
    left = (64 - width - 11) / 2
    if kind == "coin":
        image.alpha_composite(coin(8.5), s(left, 2.75))
    elif kind == "star_off":
        sign(image, "star", (left - 1, 1.5, left + 10, 12.5), "#9CB5CE")
    else:
        sign(image, kind, (left - 1, 1.5, left + 10, 12.5), color)
    text(image, (left + 11, 7.1), label, size, color, anchor="lm", shadow=color == "#FFFFFF")
    return done(image)


def collection_button():
    """"The whole collection", between the arrows under a product's big picture."""
    image = piece((64, 16))
    panel(image, (0, 0.5, 64, 15.5), 5, "#FFCB45", "#E89A1E", "#FFE9A8", 0.6, rgb("#FFFFFF", 150))
    image.alpha_composite(coin(8.5), s(4, 3.75))
    text(image, (14.5, 8.1), "Cała kolekcja", 5.4, "#3A2200", anchor="lm", shadow=False)
    return done(image)


def chip(worn):
    """"Owned" or "worn", laid over the price pill."""
    color = ACTIVE if worn else OWNED
    image = piece((64, 13))
    panel(image, (0, 0, 64, 13), 6.5, mix(color, "#0A1626", 0.68), mix(color, "#081220", 0.8), color, 0.7)
    d = ImageDraw.Draw(image)
    d.line((s(13), s(6.7), s(15.4), s(9.1), s(19.4), s(4.3)), fill=rgb(color), width=s(1.3), joint="curve")
    text(image, (36, 6.6), "Założone" if worn else "Kupione", 5.2, "#FFFFFF", anchor="mm")
    return done(image)


def name_pieces(label):
    """A product's name, 80 pixels wide at most, cut in two because a character may be 64 wide."""
    image = piece((80, 12))
    size = 7.4
    while font(size).getlength(label) > 79 * U:
        size -= 0.2
    text(image, (0, 6), label, size, anchor="lm")
    return done(image.crop((0, 0, 64 * U, 12 * U))), done(image.crop((64 * U, 0, 80 * U, 12 * U)))


def big_piece(name):
    import products
    image = piece((64, 64))
    pic = products.picture(name, 512, margin=0.02)
    place(image, pic.crop(pic.getbbox()), (2, 2, 62, 59))
    return done(image)


def star_emblem():
    image = piece((16, 16))
    glow(image, (8, 8), 10, PRICE, 120)
    sign(image, "star", (0, 0, 16, 16), PRICE)
    return done(image)


def cards_window():
    """The window of a category: the header (name and tabs are written by the game), room for four cards
    and the bar with the pages and filters."""
    image = shell()
    sub_header(image)
    button(image, 45, "back", LIGHT)
    button(image, 46, "left", LIGHT)
    button(image, 48, "owned", OWNED)
    x, y = slot_xy(49)
    panel(image, (x + 0.5, y + 2.5, x + 17.5, y + 15.5), 5, "#0A1626", "#081220", BORDER, 0.6)
    button(image, 50, "star", PRICE)
    button(image, 52, "right", LIGHT)
    button(image, 53, "close", "#FFFFFF", ("#FF5A5A", "#C8262E"), "#FF9A9A")
    inventory(image)
    return finish(image)


def card(state):
    """A product's card, 36x54: for sale (a price pill), owned (a green pill) or worn (lit, turquoise)."""
    image = piece((36, 54))
    worn = state == "worn"
    panel(image, (1, 1, 35, 53), 4.5, "#1B4468" if worn else "#17395A", "#0C1E33", ACTIVE if worn else BORDER,
          1.1 if worn else 0.75, rgb(LIGHT, 220 if worn else 170))
    glow(image, (18, 20), 20, ACTIVE if worn else "#2F9BFF", 110 if worn else 60)
    if state == "sale":
        panel(image, (3, 40, 33, 51), 5.5, "#0A1626", "#081220", PRICE, 0.6)
        image.alpha_composite(coin(7), s(4.5, 42))
    else:
        color = ACTIVE if worn else OWNED
        panel(image, (3, 40, 33, 51), 5.5, mix(color, "#0A1626", 0.72), mix(color, "#081220", 0.82), color, 0.6)
        d = ImageDraw.Draw(image)
        d.line((s(6.5), s(45.6), s(8.5), s(47.6), s(11.8), s(43.6)), fill=rgb(color), width=s(1.2), joint="curve")
        text(image, (22.5, 45.4), "Założone" if worn else "Kupione", 4.1, "#FFFFFF", anchor="mm")
    return done(image)


def filter_on(kind, color):
    image = piece((18, 18))
    panel(image, (0.5, 0.5, 17.5, 17.5), 4, mix(color, "#143350", 0.55), mix(color, "#0C2136", 0.7), color, 1.0,
          rgb("#FFFFFF", 120))
    sign(image, kind, (2, 2, 16, 16), "#FFFFFF")
    return done(image)


def tab(label, width, chosen, accent):
    image = piece((width, 14))
    if chosen:
        panel(image, (0.5, 0.5, width - 0.5, 13.5), 4, mix(accent, "#143350", 0.5), mix(accent, "#0C2136", 0.72),
              accent, 0.8, rgb("#FFFFFF", 130))
    else:
        panel(image, (0.5, 0.5, width - 0.5, 13.5), 4, "#122C46", "#0C1E33", "#17465E", 0.6)
    size = 4.6
    while font(size).getlength(label) > (width - 5) * U:
        size -= 0.2
    text(image, (width / 2, 7.1), label, size, "#FFFFFF" if chosen else SUBTLE, anchor="mm", shadow=chosen)
    return done(image)


def title_piece(label):
    image = piece((64, 12))
    size = 8.2
    while font(size).getlength(label) > 63 * U:
        size -= 0.2
    text(image, (0, 6), label, size, anchor="lm")
    return done(image)


def emblem(key, accent):
    image = piece((16, 16))
    glow(image, (8, 8), 10, accent, 120)
    pic, lit = ICONS[key]()
    place(image, pic, (0.5, 0.5, 15.5, 15), lit, shadow=False)
    return done(image)


def product_piece(name):
    import products
    image = piece(PICTURE)
    pic = products.picture(name, 256, margin=0.02)
    box = pic.getbbox()
    place(image, pic.crop(box), (1, 1, PICTURE[0] - 1, PICTURE[1] - 2.5))
    return done(image)


def product_pictures(product):
    """Everything the shop shows of one product: its picture in three sizes and its name."""
    name, _, label, _ = product
    return product_piece(name), big_piece(name), small_piece(name), name_pieces(label)


WINDOW_PICTURES = {"glowne": main_window, "karty": cards_window, "produkt": product_window,
                   "potwierdz": confirm_window, "garderoba": wardrobe_window}


def build(kit, with_products=True):
    """Writes the font mchosting:sklep3 and its pictures."""
    providers = []

    def add(image, file, top, first, count=1):
        kit.save(image, "textures", "font", "sklep3", file)
        providers.append({"type": "bitmap", "file": "mchosting:font/sklep3/" + file, "height": image.height // OUT,
                          "ascent": 13 - top, "chars": ["".join(chr(first + c) for c in range(count))]})

    for i, key in enumerate(WINDOWS):
        picture = WINDOW_PICTURES[key]()
        sheet = Image.new("RGBA", (W * OUT, 224 * OUT), (0, 0, 0, 0))
        sheet.paste(picture, (0, 0))
        for row in range(4):
            add(sheet.crop((0, row * 224, W * OUT, (row + 1) * 224)), f"{key}_{row}.png", 56 * row,
                FIRST_WINDOW + 16 * i + 4 * row, 4)
    add(digits(), "cyfry.png", DIGIT_TOP, DIGITS, 10)
    add(digits(7.6), "cyfry_male_okna.png", SUB_DIGIT_TOP, SUB_DIGITS, 10)
    add(strip("0123456789", 5.6, SMALL_ADVANCE, "#FFD86A", 6), "cyfry_cen.png", PRICE_TOP, PRICE_DIGITS, 10)
    add(strip("0123456789/", 5.6, SMALL_ADVANCE, "#FFFFFF", 6), "cyfry_stron.png", PAGE_TOP, PAGE_DIGITS, 11)
    for i, state in enumerate(("sale", "owned", "worn")):
        add(card(state), f"karta_{state}.png", CARD_TOP, CARD + i)
    add(filter_on("owned", OWNED), "filtr_kupione.png", 107, FILTER_ON)
    add(filter_on("star", PRICE), "filtr_ulubione.png", 107, FILTER_ON + 1)
    add(digits(7.6), "cyfry_ceny_produktu.png", BIG_PRICE_TOP, BIG_PRICE_DIGITS, 10)
    add(digits(7.6), "cyfry_po_zakupie.png", AFTER_TOP, AFTER_DIGITS, 10)
    for i in range(len(BUTTONS)):
        add(button_label(i), f"przycisk_{i}.png", BUTTON_TOPS[i], BUTTON + i)
    add(collection_button(), "przycisk_kolekcja.png", 108, COLLECTION_BUTTON)
    add(effects_switch(False), "efekty_innych_widoczne.png", 107, EFFECTS_SWITCH)
    add(effects_switch(True), "efekty_innych_ukryte.png", 107, EFFECTS_SWITCH + 1)
    add(chip(False), "plakietka_kupione.png", 38, CHIP)
    add(chip(True), "plakietka_zalozone.png", 38, CHIP + 1)
    for row in (0, 1):
        add(tile_on(), f"kafel_garderoby_{row}.png", 53 + 18 * row, TILE_ON + row)
    add(star_emblem(), "znak_ulubione.png", 7, EMBLEM + FAVOURITES)
    add(title_piece("Ulubione"), "tytul_ulubione.png", 8, TITLE + FAVOURITES)
    layout = []
    for c, (key, _label, accent) in enumerate(CATEGORIES):
        add(emblem(key, accent), f"znak_{key}.png", 7, EMBLEM + c)
        add(title_piece(TITLES[key]), f"tytul_{key}.png", 8, TITLE + c)
        width = 36 if len(TABS[key]) == 4 else 54
        for t, label in enumerate(TABS[key]):
            layout.append(f"tab {c} {t} {label}")
            for chosen in (0, 1):
                add(tab(label, width, chosen, accent), f"zakladka_{key}_{t}_{chosen}.png", TAB_TOP,
                    TAB + 8 * c + 2 * t + chosen)
    if with_products:
        import export_cosmetics
        import products
        everything = products.cosmetics()
        drawn = cores.each(product_pictures, everything)
        for i, ((name, _slot, label, _price), (middle, big, small, words)) in enumerate(zip(everything, drawn)):
            add(middle, f"produkt_{name.lower()}.png", PICTURE_TOP, PRODUCT + i)
            add(big, f"duzy_{name.lower()}.png", 40, BIG + i)
            for row in (0, 1):
                add(small, f"maly_{name.lower()}_{row}.png", 54 + 18 * row, SMALL + 0x100 * row + i)
            for half, part in enumerate(words):
                add(part, f"nazwa_{name.lower()}_{half}.png", 8, NAME + 2 * i + half)
            layout.append(f"product {i} {name} {export_cosmetics.shelf(name, _slot)}")
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    kit.write_json({"providers": providers}, "font", "sklep3.json")
    # The game writes "Inventory" over the lower half of every window, across our own "EKWIPUNEK": an empty
    # translation takes it away (in the languages our players use; other texts stay the game's own).
    for language in ("en_us", "en_gb", "pl_pl"):
        kit.write_json({"container.inventory": ""}, "lang", language + ".json",
                       base=os.path.join(os.path.dirname(kit.NS), "minecraft"))
    # What the plugin's tests compare with its enums, so the pictures never drift from the code.
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "shop3-layout.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(layout) + "\n")


# ---- preview: the windows as the game draws them ---------------------------------------------

def put(image, part, x, top):
    image.alpha_composite(part, (x * OUT, top * OUT))


def number(image, cells, value, right, top, advance, characters="0123456789", centre=None):
    """Writes a number from a strip of cells, ending at `right` (or centred on `centre`)."""
    width = sum(2 if ch == " " else advance for ch in value)
    x = right - width if centre is None else centre - width // 2
    for ch in value:
        if ch == " ":
            x += 2
            continue
        n = characters.index(ch)
        put(image, cells.crop((n * advance * OUT, 0, (n + 1) * advance * OUT, cells.height)), x, top)
        x += advance


def category_shot(key, chosen, items, page, pages, amount, only_mine=False):
    """A category window put together the way ShopMenu does: items are (NAME, price, state)."""
    c = [k for k, *_ in CATEGORIES].index(key)
    accent = CATEGORIES[c][2]
    shot = cards_window().copy()
    number(shot, digits(7.6), str(amount), BALANCE_RIGHT, SUB_DIGIT_TOP, DIGIT_ADVANCE)
    put(shot, emblem(key, accent), 8, 7)
    put(shot, title_piece(TITLES[key]), 26, 8)
    width = 36 if len(TABS[key]) == 4 else 54
    for t, label in enumerate(TABS[key]):
        put(shot, tab(label, width, t == chosen, accent), 7 + width * t, TAB_TOP)
    prices = strip("0123456789", 5.6, SMALL_ADVANCE, "#FFD86A", 6)
    for i, (name, price, state) in enumerate(items):
        x = 7 + 36 * i
        put(shot, card(state), x, CARD_TOP)
        put(shot, product_piece(name), x + 3, PICTURE_TOP)
        if state == "sale":
            number(shot, prices, str(price), x + 32, PRICE_TOP, SMALL_ADVANCE)
    number(shot, strip("0123456789/", 5.6, SMALL_ADVANCE, "#FFFFFF", 6), f"{page}/{pages}", 0, PAGE_TOP, SMALL_ADVANCE,
           "0123456789/", centre=88)
    if only_mine:
        put(shot, filter_on("owned", OWNED), 7 + 18 * 3, 107)
    return shot


def product_shot(key, name, label, price, state, favourite, amount):
    c = [k for k, *_ in CATEGORIES].index(key)
    shot = product_window().copy()
    number(shot, digits(7.6), str(amount), BALANCE_RIGHT, SUB_DIGIT_TOP, DIGIT_ADVANCE)
    put(shot, emblem(key, CATEGORIES[c][2]), 8, 7)
    first, second = name_pieces(label)
    put(shot, first, 26, 8)
    put(shot, second, 90, 8)
    put(shot, big_piece(name), 20, 40)
    if state == "sale":
        number(shot, digits(), str(price), 161, BIG_PRICE_TOP, DIGIT_ADVANCE)
    else:
        put(shot, chip(state == "worn"), 101, 38)
    put(shot, button_label(0), 101, 55)
    put(shot, button_label({"sale": 1, "owned": 2, "worn": 3}[state]), 101, 73)
    put(shot, button_label(5 if favourite else 4), 101, 91)
    return shot


def confirm_shot(key, name, label, price, amount):
    c = [k for k, *_ in CATEGORIES].index(key)
    shot = confirm_window().copy()
    number(shot, digits(7.6), str(amount), BALANCE_RIGHT, SUB_DIGIT_TOP, DIGIT_ADVANCE)
    put(shot, emblem(key, CATEGORIES[c][2]), 8, 7)
    first, second = name_pieces(label)
    put(shot, first, 26, 8)
    put(shot, second, 90, 8)
    put(shot, big_piece(name), 20, 40)
    number(shot, digits(), str(price), 161, BIG_PRICE_TOP, DIGIT_ADVANCE)
    number(shot, digits(), str(amount - price), 161, AFTER_TOP, DIGIT_ADVANCE)
    return shot


def preview(path, amount=75602, which="shop"):
    main = main_window().copy()
    number(main, digits(), f"{amount:,}".replace(",", " "), BALANCE_RIGHT, DIGIT_TOP, DIGIT_ADVANCE)
    shots = [main,
             category_shot("plecy", 0, [("PELERYNA_ZORZY_POLARNEJ", 900, "worn"), ("PELERYNA_OGNISTA", 450, "owned"),
                                        ("PELERYNA_GWIEZDNA", 500, "sale"), ("PELERYNA_KROLEWSKA", 400, "sale")],
                           1, 3, amount),
             category_shot("glowa", 1, [("GLOWA_KOTEK", 500, "sale"), ("GLOWA_PIESEK", 500, "sale"),
                                        ("GLOWA_PTASZEK", 400, "owned")], 1, 2, amount, only_mine=False)]
    if which == "wardrobe":
        shot = wardrobe_window().copy()
        number(shot, digits(7.6), str(amount), BALANCE_RIGHT, SUB_DIGIT_TOP, DIGIT_ADVANCE)
        for name, tile in (("PELERYNA_ZORZY_POLARNEJ", 0), ("GLOWA_KOTEK", 1), ("BUTY_LODOWE", 3), ("AURA_TECZOWA", 4),
                           ("LATAJACY_PAPUGA", 7)):
            col, row = WARDROBE_TILES[tile]
            put(shot, tile_on(), 7 + 18 * col, 17 + 18 * row)
            put(shot, small_piece(name), 8 + 18 * col, 18 + 18 * row)
        shots = [shot]
    if which == "product":
        shots = [product_shot("plecy", "PELERYNA_ZORZY_POLARNEJ", "Peleryna Zorzy Polarnej", 900, "sale", False, amount),
                 confirm_shot("plecy", "PELERYNA_ZORZY_POLARNEJ", "Peleryna Zorzy Polarnej", 900, amount),
                 product_shot("glowa", "GLOWA_KOTEK", "Kotek na głowie", 500, "worn", True, amount)]
    pad = 40
    board = Image.new("RGBA", (sum(p.width for p in shots) + pad * (len(shots) + 1), shots[0].height + 2 * pad),
                      rgb("#1B2430"))
    rnd = random.Random(4)
    d = ImageDraw.Draw(board)
    for _ in range(140):   # a blurred world behind the windows, like in the game
        x, y, r = rnd.randrange(board.width), rnd.randrange(board.height), rnd.randrange(30, 120)
        d.ellipse((x - r, y - r, x + r, y + r), fill=rnd.choice([(34, 60, 52), (26, 44, 66), (44, 70, 60), (20, 30, 44)]) + (255,))
    board = board.filter(ImageFilter.GaussianBlur(24))
    board.alpha_composite(Image.new("RGBA", board.size, (0, 0, 0, 110)))
    x = pad
    for shot in shots:
        board.alpha_composite(shot, (x, pad))
        x += shot.width + pad
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    board.save(path)


if __name__ == "__main__":
    preview(sys.argv[1] if len(sys.argv) > 1 else "shop3-preview.png")
