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
    ("plecy", "Na plecy", "#00E5D4"),
    ("glowa", "Na głowę", "#FF6B6B"),
    ("rekawice", "Rękawice", "#FF9A3A"),
    ("buty", "Buty", "#4AC8FF"),
    ("aury", "Aury", "#C77DFF"),
    ("ozdoby", "Ozdoby", "#FFCB45"),
    ("pety", "Pety", "#57E389"),
    ("latajace", "Latające", "#8FA2FF"),
]

# Windows in the order of their characters in the font (window i starts at U+E400 + 16 * i).
WINDOWS = ["glowne"]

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
    elif kind == "plus":
        d.line((cx - r * 0.45, cy, cx + r * 0.45, cy), fill=c, width=s(1.4))
        d.line((cx, cy - r * 0.45, cx, cy + r * 0.45), fill=c, width=s(1.4))


# ---- the frame every window shares ------------------------------------------------------------

def slot_xy(slot):
    """Top left corner of a chest slot's 18x18 cell."""
    return 7 + 18 * (slot % 9), 17 + 18 * (slot // 9)


def frame(title, subtitle, emblem):
    """The window with its header and the player's inventory; rows 2-5 are left for the caller."""
    image = canvas()
    panel(image, (0, 0, W, H), 7, "#0A1B2E", BG, BORDER, 1.25, rgb(LIGHT, 120))
    # Faint light in the corners of the window.
    glow(image, (30, 20), 60, ACTIVE, 46)
    glow(image, (160, 120), 50, "#2F6BFF", 30)
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s(W) - 1, s(H) - 1), radius=s(7), fill=255)
    image.putalpha(mask)   # the lights stay inside the rounded window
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
    # The player's inventory.
    line = ImageDraw.Draw(image)
    line.line((s(8), s(129), s(W - 8), s(129)), fill=rgb(BORDER, 150), width=max(1, s(0.4)))
    text(image, (9, 131), "EKWIPUNEK", 4.4, SUBTLE, shadow=False)
    for row in range(4):
        y = 139 + 18 * row + (4 if row == 3 else 0)
        for col in range(9):
            x = 7 + 18 * col
            panel(image, (x + 0.75, y + 0.75, x + 17.25, y + 17.25), 2.5, "#0B1A2C", "#0E2135", "#153048", 0.5)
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


def digits():
    """The digits of the mcoin balance: ten cells of 6x8 GUI pixels, gold with a dark edge."""
    cell_w, cell_h = DIGIT_ADVANCE * U, 8 * U
    strip = Image.new("RGBA", (cell_w * 10, cell_h), (0, 0, 0, 0))
    d = ImageDraw.Draw(strip)
    f = font(8.6)
    for i in range(10):
        cx = i * cell_w + (cell_w - U) / 2
        d.text((cx, cell_h * 0.5 + s(0.4)), str(i), font=f, fill=(40, 20, 0, 190), anchor="mm")
        d.text((cx, cell_h * 0.5), str(i), font=f, fill=rgb("#FFD86A"), anchor="mm")
    strip = strip.resize((DIGIT_ADVANCE * OUT * 10, 8 * OUT), Image.LANCZOS)
    # Every digit takes the same room: the game measures a character up to its last pixel that is not
    # clear, so each cell gets one almost clear pixel in the column before its last.
    for i in range(10):
        x = (i + 1) * DIGIT_ADVANCE * OUT - OUT - 1
        r, g, b, a = strip.getpixel((x, 8 * OUT - 1))
        strip.putpixel((x, 8 * OUT - 1), (r, g, b, max(a, 2)))
    return strip


WINDOW_PICTURES = {"glowne": main_window}


def build(kit):
    """Writes the font mchosting:sklep3 and its pictures."""
    providers = []
    for i, key in enumerate(WINDOWS):
        picture = WINDOW_PICTURES[key]()
        sheet = Image.new("RGBA", (W * OUT, 224 * OUT), (0, 0, 0, 0))
        sheet.paste(picture, (0, 0))
        for row in range(4):
            file = f"{key}_{row}.png"
            kit.save(sheet.crop((0, row * 224, W * OUT, (row + 1) * 224)), "textures", "font", "sklep3", file)
            first = FIRST_WINDOW + 16 * i + 4 * row
            providers.append({"type": "bitmap", "file": "mchosting:font/sklep3/" + file, "height": 56,
                              "ascent": 13 - 56 * row, "chars": ["".join(chr(first + c) for c in range(4))]})
    kit.save(digits(), "textures", "font", "sklep3", "cyfry.png")
    providers.append({"type": "bitmap", "file": "mchosting:font/sklep3/cyfry.png", "height": 8,
                      "ascent": 13 - DIGIT_TOP, "chars": ["".join(chr(DIGITS + c) for c in range(10))]})
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    kit.write_json({"providers": providers}, "font", "sklep3.json")


# ---- preview: the windows as the game draws them ---------------------------------------------

def balance(image, amount, scale):
    """Writes the mcoins on a window picture the way ShopGlyphs does."""
    strip = digits()
    value = f"{amount:,}".replace(",", " ")
    if sum(2 if ch == " " else DIGIT_ADVANCE for ch in value) > BALANCE_RIGHT - BALANCE_LEFT:
        value = str(amount)
    width = sum(2 if ch == " " else DIGIT_ADVANCE for ch in value)
    x = BALANCE_RIGHT - width
    for ch in value:
        if ch == " ":
            x += 2
            continue
        n = int(ch)
        cell = strip.crop((n * DIGIT_ADVANCE * OUT, 0, (n + 1) * DIGIT_ADVANCE * OUT, 8 * OUT))
        image.alpha_composite(cell.resize((cell.width * scale // OUT, cell.height * scale // OUT), Image.LANCZOS),
                              (x * scale, DIGIT_TOP * scale))
        x += DIGIT_ADVANCE


def preview(path, amount=75602):
    scale = OUT
    shots = []
    for key in WINDOWS:
        shot = WINDOW_PICTURES[key]().copy()
        balance(shot, amount, scale)
        shots.append(shot)
    pad = 40
    board = Image.new("RGBA", (sum(p.width for p in shots) + pad * (len(shots) + 1), shots[0].height + 2 * pad),
                      rgb("#1B2430"))
    rnd = random.Random(4)
    d = ImageDraw.Draw(board)
    for _ in range(140):   # a blurred world behind the window, like in the game
        x, y, r = rnd.randrange(board.width), rnd.randrange(board.height), rnd.randrange(30, 120)
        d.ellipse((x - r, y - r, x + r, y + r), fill=rnd.choice([(34, 60, 52), (26, 44, 66), (44, 70, 60), (20, 30, 44)]) + (255,))
    board = board.filter(ImageFilter.GaussianBlur(24))
    dark = Image.new("RGBA", board.size, (0, 0, 0, 110))
    board.alpha_composite(dark)
    x = pad
    for shot in shots:
        board.alpha_composite(shot, (x, pad))
        x += shot.width + pad
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    board.save(path)


if __name__ == "__main__":
    preview(sys.argv[1] if len(sys.argv) > 1 else "shop3-preview.png")
