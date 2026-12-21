"""Pictures for the board on the right (the sidebar) in the hub and in every game: one fairy-tale look
with a gold frame, a banner on top, icons, an XP bar and small pictures of the Legends team.

Everything is one font, mchosting:panel. The characters must match core-api SidebarPanel.java.
A framed row is built by the plugins as: move right, right edge, move back, left edge, text. So the
frame stands still whatever the text is (see SidebarPanel.row).

Sizes are in GUI pixels; pictures are drawn S times bigger (Minecraft scales a font picture to its
height, so they stay sharp with a bigger GUI scale). Run alone to redraw only these:
    python3 resourcepack/sidebar_art.py
"""
from concurrent.futures import ProcessPoolExecutor
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = 4
WIDTH = 140  # GUI pixels of a framed row; the same number is SidebarPanel.WIDTH
EDGE = 4  # width of the left and right edge pictures

SPACE_PLUS = 0xE000  # +1, +2, +4 ... +128
SPACE_MINUS = 0xE010  # -1, -2, -4 ... -128
LEFT, RIGHT = 0xE100, 0xE101
# Minecraft does not load a font picture wider than its 256 pixel glyph page (it shows a box instead),
# so wide pictures are cut into slices of at most SLICE GUI pixels, drawn one after another with a
# -1 move between them (the game adds 1 pixel after every picture). See SidebarPanel.slices.
SLICE = 35
DIVIDER_FIRST = 0xE170  # 4 slices
BOTTOM_FIRST = 0xE174  # 4 slices
BANNER_FIRST = 0xE180  # 4 slices per banner
ICON_FIRST = 0xE120
BAR_FIRST = 0xE1A0  # 2 slices per step
BAR_STEPS = 20
SLOT, SLOT_EMPTY = 0xE160, 0xE161
PORTRAIT_FIRST = 0xF000
PORTRAIT_COLUMNS = 15
HEROES = 165

TITLE_FONT = "/usr/share/fonts/truetype/crosextra/Caladea-Bold.ttf"
FALLBACK = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

# Same order as SidebarPanel.Banner: text, colours of the plaque (top, bottom), glow of the text.
BANNERS = [
    ("mchosting.pl", "#1d6f6a", "#0d2f3d", "#7cf0d8"),
    ("Łowcy Okazów", "#7a4a12", "#2f1c08", "#ffd36b"),
    ("Legendy", "#4b2483", "#1b0d3a", "#d9b8ff"),
    ("Smecz!", "#1f5fa8", "#0c2448", "#9fd4ff"),
    ("Przeklęty Las", "#2d5a2a", "#0f2412", "#b5f08a"),
]
# Same order as SidebarPanel.Icon.
ICONS = ["mcoin", "star", "online", "gift", "gift_ready", "streak", "crystal", "guild", "coins", "range",
         "zone", "paw", "clover", "sword", "team", "trophy"]

GOLD_DARK = (92, 52, 12, 255)
GOLD = (232, 170, 52, 255)
GOLD_LIGHT = (255, 230, 140, 255)
OUTLINE = (34, 18, 6, 255)


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


def mark_width(image):
    """Minecraft measures a font picture up to its last non-clear column. A nearly clear pixel in the
    top right corner keeps the width exact (the game does not draw pixels that clear)."""
    if image.getpixel((image.width - 1, 0))[3] == 0:
        image.putpixel((image.width - 1, 0), (0, 0, 0, 1))
    return image


# ---- the frame ----------------------------------------------------------------------------------

def gold_bar_vertical(d, x0, y0, y1):
    """A gold rod 2 GUI pixels wide with a dark edge, lit from the left."""
    d.rectangle((x0, y0, x0 + 4 * S - 1, y1), fill=OUTLINE)
    d.rectangle((x0 + S, y0, x0 + 3 * S - 1, y1), fill=GOLD)
    d.rectangle((x0 + S, y0, x0 + S + S // 2, y1), fill=GOLD_LIGHT)
    d.rectangle((x0 + 3 * S - S // 2, y0, x0 + 3 * S - 1, y1), fill=GOLD_DARK)


def edge():
    """One row of a side of the frame: a gold rod with a small bead in the middle, 4x9."""
    image = Image.new("RGBA", (EDGE * S, 9 * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    gold_bar_vertical(d, 0, 0, 9 * S - 1)
    cy = 4.5 * S
    d.ellipse((S * 0.5, cy - 1.5 * S, S * 3.5, cy + 1.5 * S), fill=OUTLINE)
    d.ellipse((S * 1.0, cy - 1.0 * S, S * 3.0, cy + 1.0 * S), fill=GOLD)
    d.ellipse((S * 1.2, cy - 0.9 * S, S * 2.0, cy - 0.1 * S), fill=GOLD_LIGHT)
    return image


def full_row(height=9):
    return Image.new("RGBA", ((WIDTH - 1) * S, height * S), (0, 0, 0, 0))


def with_sides(image, bottom=None):
    side = edge()
    if bottom is None:
        image.alpha_composite(side, (0, 0))
        image.alpha_composite(side, ((WIDTH - 1 - EDGE) * S, 0))
    return image


def gem(d, cx, cy, r, color):
    """A small cut gem: a diamond with a light top facet."""
    d.polygon([(cx, cy - r - S), (cx + r + S, cy), (cx, cy + r + S), (cx - r - S, cy)], fill=OUTLINE)
    d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=color)
    light = mix(color, (255, 255, 255, 255), 0.6)
    d.polygon([(cx, cy - r), (cx + r * 0.5, cy - r * 0.5), (cx, cy), (cx - r * 0.5, cy - r * 0.5)], fill=light)


def divider():
    """A row with the sides and a thin gold line with a gem in the middle, fading to the sides."""
    image = with_sides(full_row())
    d = ImageDraw.Draw(image)
    w = image.width
    cy = 4.5 * S
    margin = (EDGE + 4) * S
    for x in range(margin, w - margin):
        t = abs(x - w / 2) / (w / 2 - margin)
        alpha = round(255 * (1 - t ** 2.2))
        d.line((x, cy - S * 0.5, x, cy + S * 0.5 - 1), fill=GOLD[:3] + (alpha,))
        d.point((x, cy - S * 0.5 - 1), fill=GOLD_LIGHT[:3] + (alpha // 2,))
    gem(d, w / 2, cy, 2 * S, rgb("#7cf0d8"))
    for side in (-1, 1):
        gem(d, w / 2 + side * 9 * S, cy, S, GOLD_LIGHT)
    return image


def bottom():
    """The last row: both sides bend into a gold rod along the bottom, with a gem in the middle."""
    image = full_row()
    d = ImageDraw.Draw(image)
    w = image.width
    radius = 4 * S
    # Sides going down into the corners.
    for x0 in (0, w - EDGE * S):
        gold_bar_vertical(d, x0, 0, 9 * S - radius - 1)
    # Bottom rod.
    y0 = 9 * S - 4 * S
    d.rectangle((radius, y0, w - radius - 1, 9 * S - 1), fill=OUTLINE)
    d.rectangle((radius, y0 + S, w - radius - 1, y0 + 3 * S - 1), fill=GOLD)
    d.rectangle((radius, y0 + S, w - radius - 1, y0 + S + S // 2), fill=GOLD_LIGHT)
    # Rounded corners (quarter rings).
    for cx, start in ((radius, 90), (w - radius - 1, 0)):
        cy = 9 * S - radius - 1
        d.pieslice((cx - radius, cy - radius, cx + radius, cy + radius), start, start + 90, fill=OUTLINE)
        d.pieslice((cx - radius + S, cy - radius + S, cx + radius - S, cy + radius - S), start, start + 90,
                   fill=GOLD)
        d.pieslice((cx - radius + 3 * S, cy - radius + 3 * S, cx + radius - 3 * S, cy + radius - 3 * S), start,
                   start + 90, fill=(0, 0, 0, 0))
    # A crown of gems in the middle.
    cx = w / 2
    d.ellipse((cx - 7 * S, y0 - 2 * S, cx + 7 * S, y0 + 5 * S), fill=OUTLINE)
    d.ellipse((cx - 6 * S, y0 - S, cx + 6 * S, y0 + 4 * S), fill=GOLD)
    gem(d, cx, y0 + 1.5 * S, 2 * S, rgb("#e06bd0"))
    for side in (-1, 1):
        gem(d, cx + side * 10 * S, y0 + 2 * S, S, rgb("#7cf0d8"))
    return image


# ---- banners ------------------------------------------------------------------------------------

def sparkle(d, x, y, r, color):
    d.polygon([(x, y - r), (x + r * 0.28, y - r * 0.28), (x + r, y), (x + r * 0.28, y + r * 0.28), (x, y + r),
               (x - r * 0.28, y + r * 0.28), (x - r, y), (x - r * 0.28, y - r * 0.28)], fill=color)


def banner(text, top, low, glow):
    """The title: a gold-framed plaque with scroll ends, little stars and the name in a storybook font.
    Its bottom edge meets the sides of the frame in the first row."""
    w, h = (WIDTH - 1) * S, 24 * S
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    top_c, low_c, glow_c = rgb(top), rgb(low), rgb(glow)
    # Plaque body with a vertical gradient, rounded, inside a gold border.
    body = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    bd = ImageDraw.Draw(body)
    for y in range(h):
        bd.line((0, y, w, y), fill=mix(top_c, low_c, y / h))
    mask = Image.new("L", (w, h), 0)
    md = ImageDraw.Draw(mask)
    inset = 3 * S
    md.rounded_rectangle((inset + S, 3 * S + S, w - inset - S - 1, h - S - 1), radius=5 * S, fill=255)
    d.rounded_rectangle((inset - S, 3 * S - S, w - inset + S - 1, h - 1), radius=7 * S, fill=OUTLINE)
    d.rounded_rectangle((inset, 3 * S, w - inset - 1, h - S - 1), radius=6 * S, fill=GOLD)
    d.rounded_rectangle((inset, 3 * S, w - inset - 1, 3 * S + S // 2 + 1), radius=6 * S, fill=GOLD_LIGHT)
    image.paste(body, (0, 0), mask)
    d = ImageDraw.Draw(image)
    # Inner thin light line.
    d.rounded_rectangle((inset + 2 * S, 3 * S + 2 * S, w - inset - 2 * S - 1, h - 3 * S - 1), radius=4 * S,
                        outline=glow_c[:3] + (70,), width=max(1, S // 2))
    # Scroll ends on both sides.
    for side in (-1, 1):
        cx = w / 2 + side * (w / 2 - 3 * S)
        cy = h / 2 + 1.5 * S
        d.ellipse((cx - 3 * S, cy - 4 * S, cx + 3 * S, cy + 4 * S), fill=OUTLINE)
        d.ellipse((cx - 2 * S, cy - 3 * S, cx + 2 * S, cy + 3 * S), fill=GOLD)
        d.ellipse((cx - S, cy - 1.5 * S, cx + S, cy + 1.5 * S), fill=GOLD_DARK)
    # The sides of the frame start under the corners.
    for x0 in (0, w - EDGE * S):
        gold_bar_vertical(d, x0, h - 3 * S, h - 1)
    # Little stars in the corners of the plaque.
    for x, y, r in ((0.11, 0.35, 1.6), (0.17, 0.72, 1.0), (0.89, 0.35, 1.6), (0.83, 0.72, 1.0), (0.24, 0.30, 0.8),
                    (0.76, 0.30, 0.8)):
        sparkle(d, w * x, h * y, r * S, glow_c[:3] + (200,))
    # Gem crown on top.
    cx = w / 2
    d.ellipse((cx - 5 * S, 0, cx + 5 * S, 6 * S), fill=OUTLINE)
    d.ellipse((cx - 4 * S, S, cx + 4 * S, 5 * S), fill=GOLD)
    gem(d, cx, 3 * S, 1.6 * S, glow_c)
    # The name.
    path = TITLE_FONT if os.path.exists(TITLE_FONT) else FALLBACK
    size = 13 * S
    font = ImageFont.truetype(path, size)
    while d.textlength(text, font=font) > w - 30 * S:
        size -= S // 2
        font = ImageFont.truetype(path, size)
    tx, ty = w / 2, h / 2 + 2.2 * S
    glow_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(glow_layer).text((tx, ty), text, font=font, anchor="mm", fill=glow_c[:3] + (150,))
    image.alpha_composite(glow_layer.filter(ImageFilter.GaussianBlur(2.2 * S)))
    d = ImageDraw.Draw(image)
    d.text((tx, ty + S * 0.75), text, font=font, anchor="mm", fill=OUTLINE, stroke_width=S, stroke_fill=OUTLINE)
    letters = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(letters).text((tx, ty), text, font=font, anchor="mm", fill=(255, 255, 255, 255),
                                 stroke_width=max(1, S // 2), stroke_fill=OUTLINE)
    shade = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shade)
    for y in range(h):
        t = max(0.0, min(1.0, (y - (ty - size * 0.45)) / (size * 0.9)))
        sd.line((0, y, w, y), fill=mix((255, 250, 225, 255), mix(GOLD_LIGHT, glow_c, 0.35), t))
    shade.putalpha(letters.getchannel("A"))
    outline = letters.copy()
    outline_px = Image.new("RGBA", (w, h), OUTLINE)
    image.alpha_composite(Image.composite(outline_px, Image.new("RGBA", (w, h)), outline.getchannel("A")))
    inner = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(inner).text((tx, ty), text, font=font, anchor="mm", fill=(255, 255, 255, 255))
    shade.putalpha(inner.getchannel("A"))
    image.alpha_composite(shade)
    return mark_width(image)


# ---- icons (8x8 GUI pixels, drawn at 4x) --------------------------------------------------------

def mcoin_icon(n):
    """The mcoin of the shops (shop3.coin): a gold coin with an M."""
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import shop3
    old = shop3.U
    try:
        shop3.U = 1
        return shop3.coin(n)
    finally:
        shop3.U = old


def icon(name):
    n = 8 * S
    image = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    c = n / 2
    if name == "mcoin":
        image.alpha_composite(mcoin_icon(n))
    elif name == "star":
        pts = []
        for i in range(10):
            a = -math.pi / 2 + i * math.pi / 5
            r = (n * 0.5 - 1) if i % 2 == 0 else n * 0.22
            pts.append((c + r * math.cos(a), c + 0.4 + r * math.sin(a)))
        d.polygon(pts, fill=OUTLINE)
        inner = [(c + (x - c) * 0.78, c + (y - c) * 0.78) for x, y in pts]
        d.polygon(inner, fill=rgb("#ffcc33"))
        d.polygon([(c, c), *inner[8:10], inner[0]], fill=rgb("#fff2a0"))
    elif name == "online":
        for dx, color in ((-0.18, "#3e9b5a"), (0.12, "#5ee08a")):
            x = c + dx * n
            d.ellipse((x - 0.17 * n, 0.08 * n, x + 0.17 * n, 0.44 * n), fill=OUTLINE)
            d.ellipse((x - 0.12 * n, 0.12 * n, x + 0.12 * n, 0.40 * n), fill=rgb(color))
            d.rounded_rectangle((x - 0.28 * n, 0.48 * n, x + 0.28 * n, n - 1), radius=0.2 * n, fill=OUTLINE)
            d.rounded_rectangle((x - 0.23 * n, 0.52 * n, x + 0.23 * n, n - 0.06 * n), radius=0.16 * n,
                                fill=rgb(color))
    elif name in ("gift", "gift_ready"):
        box = rgb("#e0475b") if name == "gift" else rgb("#ff6b9a")
        if name == "gift_ready":
            glow = Image.new("RGBA", (n, n), (0, 0, 0, 0))
            ImageDraw.Draw(glow).ellipse((0, 0, n - 1, n - 1), fill=(255, 230, 120, 170))
            image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(S)))
            d = ImageDraw.Draw(image)
        d.rectangle((0.12 * n, 0.38 * n, 0.88 * n, n - 1), fill=OUTLINE)
        d.rectangle((0.17 * n, 0.43 * n, 0.83 * n, n - 0.08 * n), fill=box)
        d.rectangle((0.06 * n, 0.26 * n, 0.94 * n, 0.46 * n), fill=OUTLINE)
        d.rectangle((0.10 * n, 0.30 * n, 0.90 * n, 0.42 * n), fill=mix(box, (255, 255, 255, 255), 0.2))
        d.rectangle((0.43 * n, 0.26 * n, 0.57 * n, n - 0.08 * n), fill=rgb("#ffd24a"))
        d.ellipse((0.22 * n, 0.04 * n, 0.50 * n, 0.30 * n), outline=rgb("#ffd24a"), width=S)
        d.ellipse((0.50 * n, 0.04 * n, 0.78 * n, 0.30 * n), outline=rgb("#ffd24a"), width=S)
    elif name == "streak":
        d.polygon([(c, 0), (0.85 * n, 0.5 * n), (0.75 * n, 0.9 * n), (c, n - 1), (0.25 * n, 0.9 * n),
                   (0.15 * n, 0.5 * n)], fill=OUTLINE)
        d.polygon([(c, 0.1 * n), (0.76 * n, 0.52 * n), (0.68 * n, 0.85 * n), (c, 0.93 * n), (0.32 * n, 0.85 * n),
                   (0.24 * n, 0.52 * n)], fill=rgb("#ff7a1a"))
        d.polygon([(c, 0.4 * n), (0.64 * n, 0.66 * n), (c, 0.88 * n), (0.36 * n, 0.66 * n)], fill=rgb("#ffe066"))
    elif name == "crystal":
        d.polygon([(c, 0), (n - 1, 0.38 * n), (c, n - 1), (0, 0.38 * n)], fill=OUTLINE)
        d.polygon([(c, 0.1 * n), (0.88 * n, 0.4 * n), (c, 0.9 * n), (0.12 * n, 0.4 * n)], fill=rgb("#46d7f0"))
        d.polygon([(c, 0.1 * n), (0.88 * n, 0.4 * n), (c, 0.4 * n), (0.12 * n, 0.4 * n)], fill=rgb("#b5f6ff"))
    elif name == "guild":
        d.rectangle((0.14 * n, 0, 0.26 * n, n - 1), fill=OUTLINE)
        d.polygon([(0.26 * n, 0.06 * n), (0.92 * n, 0.06 * n), (0.74 * n, 0.32 * n), (0.92 * n, 0.58 * n),
                   (0.26 * n, 0.58 * n)], fill=OUTLINE)
        d.polygon([(0.30 * n, 0.12 * n), (0.82 * n, 0.12 * n), (0.66 * n, 0.32 * n), (0.82 * n, 0.52 * n),
                   (0.30 * n, 0.52 * n)], fill=rgb("#4cd07d"))
    elif name == "coins":
        for i, y in enumerate((0.62, 0.44, 0.26)):
            d.ellipse((0.1 * n, y * n - 0.05 * n, 0.9 * n, y * n + 0.36 * n), fill=OUTLINE)
            d.ellipse((0.16 * n, y * n, 0.84 * n, y * n + 0.28 * n), fill=rgb("#ffc93c") if i < 2 else rgb("#ffe27a"))
    elif name == "range":
        d.ellipse((0, 0, n - 1, n - 1), fill=OUTLINE)
        d.ellipse((0.1 * n, 0.1 * n, 0.9 * n, 0.9 * n), fill=rgb("#e8f6ff"))
        d.ellipse((0.24 * n, 0.24 * n, 0.76 * n, 0.76 * n), fill=rgb("#e0475b"))
        d.ellipse((0.38 * n, 0.38 * n, 0.62 * n, 0.62 * n), fill=rgb("#e8f6ff"))
    elif name == "zone":
        d.polygon([(0, n - 1), (0.36 * n, 0.15 * n), (0.6 * n, 0.6 * n), (0.72 * n, 0.4 * n), (n - 1, n - 1)],
                  fill=OUTLINE)
        d.polygon([(0.12 * n, n - 0.1 * n), (0.36 * n, 0.3 * n), (0.6 * n, n - 0.1 * n)], fill=rgb("#6fbf5a"))
        d.polygon([(0.5 * n, n - 0.1 * n), (0.72 * n, 0.55 * n), (0.9 * n, n - 0.1 * n)], fill=rgb("#4a9a44"))
        d.polygon([(0.28 * n, 0.45 * n), (0.36 * n, 0.3 * n), (0.44 * n, 0.45 * n)], fill=(255, 255, 255, 255))
    elif name == "paw":
        d.ellipse((0.22 * n, 0.45 * n, 0.78 * n, n - 1), fill=OUTLINE)
        d.ellipse((0.28 * n, 0.5 * n, 0.72 * n, n - 0.08 * n), fill=rgb("#d9a066"))
        for x, y in ((0.12, 0.32), (0.36, 0.12), (0.64, 0.12), (0.88, 0.32)):
            d.ellipse(((x - 0.13) * n, (y - 0.12) * n, (x + 0.13) * n, (y + 0.14) * n), fill=OUTLINE)
            d.ellipse(((x - 0.08) * n, (y - 0.07) * n, (x + 0.08) * n, (y + 0.09) * n), fill=rgb("#d9a066"))
    elif name == "clover":
        for dx, dy in ((0, -0.2), (0.2, 0), (0, 0.2), (-0.2, 0)):
            x, y = c + dx * n, c + dy * n - 0.06 * n
            d.ellipse((x - 0.22 * n, y - 0.22 * n, x + 0.22 * n, y + 0.22 * n), fill=OUTLINE)
        for dx, dy in ((0, -0.2), (0.2, 0), (0, 0.2), (-0.2, 0)):
            x, y = c + dx * n, c + dy * n - 0.06 * n
            d.ellipse((x - 0.16 * n, y - 0.16 * n, x + 0.16 * n, y + 0.16 * n), fill=rgb("#4cd07d"))
        d.line((c, c + 0.2 * n, c + 0.2 * n, n - 1), fill=rgb("#2f8a4a"), width=S)
    elif name == "sword":
        d.line((0.15 * n, 0.85 * n, 0.88 * n, 0.12 * n), fill=OUTLINE, width=3 * S)
        d.line((0.2 * n, 0.8 * n, 0.85 * n, 0.15 * n), fill=rgb("#dfe8f5"), width=S + S // 2)
        d.line((0.12 * n, 0.55 * n, 0.45 * n, 0.88 * n), fill=OUTLINE, width=2 * S)
        d.line((0.15 * n, 0.58 * n, 0.42 * n, 0.85 * n), fill=rgb("#e8aa34"), width=S)
    elif name == "team":
        image.alpha_composite(icon("online"))
    elif name == "trophy":
        d.rectangle((0.3 * n, 0.78 * n, 0.7 * n, n - 1), fill=OUTLINE)
        d.pieslice((0.15 * n, -0.25 * n, 0.85 * n, 0.65 * n), 0, 180, fill=OUTLINE)
        d.pieslice((0.21 * n, -0.2 * n, 0.79 * n, 0.58 * n), 0, 180, fill=rgb("#ffcc33"))
        d.rectangle((0.44 * n, 0.55 * n, 0.56 * n, 0.8 * n), fill=rgb("#e8aa34"))
    return image


def icons():
    sheet = Image.new("RGBA", (8 * S * len(ICONS), 8 * S), (0, 0, 0, 0))
    for i, name in enumerate(ICONS):
        sheet.alpha_composite(icon(name), (i * 8 * S, 0))
    return sheet


# ---- XP bar -------------------------------------------------------------------------------------

BAR_WIDTH = 100


def bar(step):
    """The level bar, 100x8: a gold-edged tube filled with turquoise up to step/20, with a shine."""
    w, h = BAR_WIDTH * S, 8 * S
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    top, bottom_y = S, h - S
    d.rounded_rectangle((0, top - S, w - 1, bottom_y + S - 1), radius=3 * S, fill=OUTLINE)
    d.rounded_rectangle((S, top, w - S - 1, bottom_y - 1), radius=2 * S, fill=GOLD)
    d.rounded_rectangle((2 * S, top + S, w - 2 * S - 1, bottom_y - S - 1), radius=S, fill=(24, 20, 40, 255))
    fill_to = 2 * S + round((w - 4 * S) * step / BAR_STEPS)
    if step > 0:
        for x in range(2 * S, fill_to):
            t = (x - 2 * S) / max(1, w - 4 * S)
            color = mix(rgb("#2fd3b0"), rgb("#7cf0ff"), t)
            d.line((x, top + S, x, bottom_y - S - 1), fill=color)
        d.line((2 * S, top + S + S // 2, fill_to - 1, top + S + S // 2), fill=(255, 255, 255, 120), width=S // 2)
    for i in range(1, 5):
        x = 2 * S + (w - 4 * S) * i / 5
        d.line((x, top + S, x, bottom_y - S - 1), fill=(0, 0, 0, 90), width=max(1, S // 2))
    return mark_width(image)


def bars():
    sheet = Image.new("RGBA", (BAR_WIDTH * S, 8 * S * (BAR_STEPS + 1)), (0, 0, 0, 0))
    for step in range(BAR_STEPS + 1):
        sheet.alpha_composite(bar(step), (0, step * 8 * S))
    return sheet


# ---- Legends team -------------------------------------------------------------------------------

PORTRAIT = 18  # GUI pixels; a portrait covers its row and the next one


def slot(empty):
    n = PORTRAIT * S
    image = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, n - 1, n - 1), radius=4 * S, fill=OUTLINE)
    d.rounded_rectangle((S, S, n - S - 1, n - S - 1), radius=3 * S, fill=GOLD)
    d.rounded_rectangle((2 * S, 2 * S, n - 2 * S - 1, n - 2 * S - 1), radius=2 * S, fill=(46, 30, 82, 255))
    glow = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((4 * S, 4 * S, n - 4 * S, n - 4 * S), fill=(150, 110, 230, 150))
    image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(2 * S)))
    if empty:
        d = ImageDraw.Draw(image)
        d.line((n / 2, 6 * S, n / 2, n - 6 * S), fill=(200, 180, 255, 160), width=S)
        d.line((6 * S, n / 2, n - 6 * S, n / 2), fill=(200, 180, 255, 160), width=S)
    return mark_width(image)


def portrait_key(hero, form):
    return f"h{hero}" + ("" if form == 0 else f"_s{2 * form}")


def portrait(args):
    hero, form = args
    import render3d
    n = (PORTRAIT - 4) * S
    model = render3d.load_model("mchosting:item/legendy/" + portrait_key(hero, form))
    image, _ = render3d.render(render3d.faces_of(model), n, -31, 17, margin=0.03)
    out = Image.new("RGBA", (PORTRAIT * S, PORTRAIT * S), (0, 0, 0, 0))
    out.alpha_composite(image, (2 * S, 2 * S))
    return out


def portraits():
    jobs = [(hero, form) for hero in range(HEROES) for form in range(3)]
    with ProcessPoolExecutor(4) as pool:
        pictures = list(pool.map(portrait, jobs, chunksize=8))
    rows = math.ceil(len(jobs) / PORTRAIT_COLUMNS)
    n = PORTRAIT * S
    sheet = Image.new("RGBA", (n * PORTRAIT_COLUMNS, n * rows), (0, 0, 0, 0))
    for i, picture in enumerate(pictures):
        sheet.alpha_composite(picture, ((i % PORTRAIT_COLUMNS) * n, (i // PORTRAIT_COLUMNS) * n))
    # Every cell must keep its full width: a nearly clear pixel in each cell's top right corner.
    for i in range(rows * PORTRAIT_COLUMNS):
        x, y = (i % PORTRAIT_COLUMNS) * n + n - 1, (i // PORTRAIT_COLUMNS) * n
        if sheet.getpixel((x, y))[3] == 0:
            sheet.putpixel((x, y), (0, 0, 0, 1))
    chars = []
    for row in range(rows):
        chars.append("".join(chr(PORTRAIT_FIRST + row * PORTRAIT_COLUMNS + col) for col in range(PORTRAIT_COLUMNS)))
    return sheet, chars


# ---- font ---------------------------------------------------------------------------------------

def slices(image):
    """Cuts a wide picture into pieces of at most SLICE GUI pixels (the last one takes the rest)."""
    pieces = []
    x = 0
    while x < image.width:
        width = min(SLICE * S, image.width - x)
        pieces.append(mark_width(image.crop((x, 0, x + width, image.height))))
        x += width
    return pieces


def build(g, with_portraits=True):
    providers_wide = []

    def bitmap(name, height, ascent, chars):
        return {"type": "bitmap", "file": f"mchosting:font/panel/{name}.png", "height": height,
                "ascent": ascent, "chars": chars}

    def wide(image, name, height, ascent, first):
        for i, piece in enumerate(slices(image)):
            g.save(piece, "textures", "font", "panel", f"{name}_{i}.png")
            providers_wide.append(bitmap(f"{name}_{i}", height, ascent, [chr(first + i)]))

    g.save(mark_width(edge()), "textures", "font", "panel", "lewa.png")
    g.save(mark_width(edge()), "textures", "font", "panel", "prawa.png")
    wide(divider(), "kreska", 9, 8, DIVIDER_FIRST)
    wide(bottom(), "dol", 9, 8, BOTTOM_FIRST)
    # The banner is the board's title: its bottom meets the first row.
    for i, (text, top, low, glow) in enumerate(BANNERS):
        wide(banner(text, top, low, glow), f"baner_{i}", 24, 23, BANNER_FIRST + 4 * i)
    g.save(icons(), "textures", "font", "panel", "ikony.png")
    # The bar: one sheet, every step cut in two halves of 50 pixels (a grid of 2 columns).
    sheet = bars()
    half = BAR_WIDTH * S // 2
    for step in range(BAR_STEPS + 1):
        for col in range(2):
            x, y = col * half + half - 1, step * 8 * S
            if sheet.getpixel((x, y))[3] == 0:
                sheet.putpixel((x, y), (0, 0, 0, 1))
    g.save(sheet, "textures", "font", "panel", "pasek.png")
    g.save(slot(False), "textures", "font", "panel", "miejsce.png")
    g.save(slot(True), "textures", "font", "panel", "miejsce_puste.png")

    advances = {}
    for k in range(9):
        advances[chr(SPACE_PLUS + k)] = 1 << k
        advances[chr(SPACE_MINUS + k)] = -(1 << k)
    providers = [
        {"type": "space", "advances": advances},
        bitmap("lewa", 9, 8, [chr(LEFT)]),
        bitmap("prawa", 9, 8, [chr(RIGHT)]),
    ]
    providers += providers_wide
    providers.append(bitmap("ikony", 8, 7, ["".join(chr(ICON_FIRST + i) for i in range(len(ICONS)))]))
    providers.append(bitmap("pasek", 8, 7, [chr(BAR_FIRST + 2 * i) + chr(BAR_FIRST + 2 * i + 1)
                                            for i in range(BAR_STEPS + 1)]))
    providers.append(bitmap("miejsce", PORTRAIT, 8, [chr(SLOT)]))
    providers.append(bitmap("miejsce_puste", PORTRAIT, 8, [chr(SLOT_EMPTY)]))
    if with_portraits:
        sheet, chars = portraits()
        g.save(sheet, "textures", "font", "panel", "druzyna.png")
        providers.append(bitmap("druzyna", PORTRAIT, 8, chars))
    providers.append({"type": "reference", "id": "minecraft:default"})
    g.write_json({"providers": providers}, "font", "panel.json")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
