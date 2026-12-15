"""Pictures for the Tab list (plugin MchostingTab, tab/.../TabGlyphs.java): the MC Hosting logo in
12 frames (a light band sweeps over it), rank badges, game icons, a cup and a crown.

Everything is one font, mchosting:tab. Pictures are drawn bigger than they show (Minecraft scales
font pictures to the given height, so they stay sharp with a bigger GUI scale).
Characters must match TabGlyphs.java. Run alone to redraw only these:
    python3 resourcepack/tab_art.py
"""
import math
import sys

from PIL import Image, ImageDraw, ImageFont

FONT_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

LOGO_FIRST = 0xE700
LOGO_FRAMES = 12
BADGE_FIRST = 0xE720
ICON_FIRST = 0xE730

# Same order and ids as the Rank enum in rangi (Gracz has no badge).
BADGES = [
    ("wlasciciel", "WŁAŚCICIEL", "#b3141b"),
    ("admin", "ADMIN", "#e5484d"),
    ("moderator", "MOD", "#4f5bff"),
    ("pomocnik", "POMOCNIK", "#2f9e44"),
    ("budowniczy", "BUDOWNICZY", "#e8890c"),
    ("tworca", "TWÓRCA", "#d6409f"),
    ("zasluzony", "ZASŁUŻONY", "#1c9aa6"),
]
# Same order as TabGlyphs.ICONS.
ICONS = ["hub", "lowy", "smecz", "legendy", "las", "minigry", "puchar", "korona"]

LOGO_COLORS = ["#3fd2ff", "#7a7bff", "#ff7ad9", "#ffd36b"]


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


def font(size):
    return ImageFont.truetype(FONT_BOLD, size)


def gradient_at(t):
    """The logo's colours along the word, t from 0 to 1."""
    t = t % 1.0
    stops = [rgb(c) for c in LOGO_COLORS] + [rgb(LOGO_COLORS[0])]
    scaled = t * (len(stops) - 1)
    i = int(scaled)
    return mix(stops[i], stops[i + 1], scaled - i)


# ---- logo: 2x size, shows 24 pixels high (about three lines of text) ----

LOGO_W, LOGO_H = 256, 48


def logo_frame(frame):
    image = Image.new("RGBA", (LOGO_W, LOGO_H), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    # Four coloured squares: the network's games.
    size, gap, top = 19, 2, 5
    for i, color in enumerate(LOGO_COLORS):
        x = 2 + (i % 2) * (size + gap)
        y = top + (i // 2) * (size + gap)
        d.rounded_rectangle((x + 2, y + 2, x + size + 1, y + size + 1), 4, fill=(0, 0, 0, 90))
        d.rounded_rectangle((x, y, x + size - 1, y + size - 1), 4, fill=rgb(color))
        d.rounded_rectangle((x + 3, y + 3, x + size - 8, y + 6), 2, fill=(255, 255, 255, 110))

    text = "MC HOSTING"
    f = font(27)
    left = 52
    width = f.getlength(text)
    shift = frame / LOGO_FRAMES
    # The word in a slowly moving gradient, with a soft dark shadow.
    mask = Image.new("L", (LOGO_W, LOGO_H), 0)
    ImageDraw.Draw(mask).text((left, 0), text, font=f, fill=255)
    shadow = Image.new("RGBA", (LOGO_W, LOGO_H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).text((left + 2, 2), text, font=f, fill=(0, 0, 0, 120))
    image.alpha_composite(shadow)
    colors = Image.new("RGBA", (LOGO_W, LOGO_H), (0, 0, 0, 0))
    cd = ImageDraw.Draw(colors)
    band = (shift * 1.6 - 0.3) * (width + 40) + left - 20
    for x in range(LOGO_W):
        base = gradient_at((x - left) / width * 0.75 - shift * 0.25)
        light = max(0.0, 1 - abs(x - band) / 14) ** 2 * 0.75
        cd.line((x, 0, x, LOGO_H), fill=mix(base, (255, 255, 255, 255), light))
    image.paste(colors, (0, 0), mask)

    small = font(11)
    label = "SIEĆ GIER"
    spaced = 3
    total = sum(small.getlength(ch) for ch in label) + spaced * (len(label) - 1)
    x = left + width - total
    for ch in label:
        d.text((x + 1, 33), ch, font=small, fill=(0, 0, 0, 110))
        d.text((x, 32), ch, font=small, fill=(214, 222, 255, 255))
        x += small.getlength(ch) + spaced
    return image


def logo():
    sheet = Image.new("RGBA", (LOGO_W, LOGO_H * LOGO_FRAMES), (0, 0, 0, 0))
    for frame in range(LOGO_FRAMES):
        sheet.alpha_composite(logo_frame(frame), (0, frame * LOGO_H))
    return sheet


# ---- badges: 4x size, show 8 pixels high like text ----

BADGE_W, BADGE_H = 192, 32


def badge(label, color):
    image = Image.new("RGBA", (BADGE_W, BADGE_H), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    f = font(19)
    width = int(f.getlength(label)) + 14
    top = rgb(color)
    bottom = mix(top, (0, 0, 0, 255), 0.28)
    body = Image.new("RGBA", (width, 30), (0, 0, 0, 0))
    bd = ImageDraw.Draw(body)
    for y in range(30):
        bd.line((0, y, width, y), fill=mix(top, bottom, y / 29))
    shape = Image.new("L", (width, 30), 0)
    ImageDraw.Draw(shape).rounded_rectangle((0, 0, width - 1, 29), 8, fill=255)
    image.paste(body, (0, 1), shape)
    shine = Image.new("RGBA", (BADGE_W, BADGE_H), (0, 0, 0, 0))
    ImageDraw.Draw(shine).rounded_rectangle((4, 3, width - 5, 9), 3, fill=(255, 255, 255, 45))
    image.alpha_composite(shine)
    d.text((8, 5), label, font=f, fill=(0, 0, 0, 90))
    d.text((7, 4), label, font=f, fill=(255, 255, 255, 255))
    return image


def badges():
    sheet = Image.new("RGBA", (BADGE_W, BADGE_H * len(BADGES)), (0, 0, 0, 0))
    for i, (_, label, color) in enumerate(BADGES):
        sheet.alpha_composite(badge(label, color), (0, i * BADGE_H))
    return sheet


# ---- icons: 4x size, show 8x8 ----

S = 32


def icon_hub(d):
    d.polygon([(4, 15), (16, 4), (28, 15)], fill=rgb("#ff6b6b"))
    d.rectangle((7, 15, 25, 28), fill=rgb("#ffe8c2"))
    d.rectangle((14, 20, 18, 28), fill=rgb("#8a5a3b"))
    d.rectangle((8, 17, 12, 21), fill=rgb("#7fd3ff"))
    d.rectangle((20, 17, 24, 21), fill=rgb("#7fd3ff"))


def icon_lowy(d):
    # A bow with an arrow.
    d.arc((2, 3, 22, 29), -80, 80, fill=rgb("#c47a3a"), width=4)
    d.line((14, 4, 14, 28), fill=rgb("#eeeeee"), width=1)
    d.line((4, 16, 28, 16), fill=rgb("#d8d8d8"), width=2)
    d.polygon([(30, 16), (24, 12), (24, 20)], fill=rgb("#9fe8ff"))
    d.polygon([(4, 16), (1, 12), (7, 16), (1, 20)], fill=rgb("#ff7ad9"))


def icon_smecz(d):
    # A volleyball: three coloured panels.
    d.ellipse((3, 3, 29, 29), fill=rgb("#ffffff"))
    d.pieslice((3, 3, 29, 29), 200, 320, fill=rgb("#4f7bff"))
    d.pieslice((3, 3, 29, 29), 80, 140, fill=rgb("#ffcc33"))
    d.ellipse((3, 3, 29, 29), outline=rgb("#1f2a6b"), width=2)
    d.line((16, 16, 16, 4), fill=rgb("#1f2a6b"), width=2)
    d.line((16, 16, 27, 21), fill=rgb("#1f2a6b"), width=2)
    d.line((16, 16, 6, 22), fill=rgb("#1f2a6b"), width=2)


def icon_legendy(d):
    d.line((7, 25, 25, 7), fill=rgb("#dfe8ff"), width=5)
    d.line((22, 4, 28, 10), fill=rgb("#ffffff"), width=2)
    d.line((5, 20, 12, 27), fill=rgb("#ffd36b"), width=4)
    d.line((4, 28, 8, 24), fill=rgb("#8a5a3b"), width=4)


def icon_las(d):
    d.polygon([(16, 2), (5, 16), (27, 16)], fill=rgb("#2fa45a"))
    d.polygon([(16, 8), (3, 24), (29, 24)], fill=rgb("#23874a"))
    d.rectangle((14, 24, 18, 30), fill=rgb("#7a4a2a"))
    d.ellipse((10, 10, 13, 13), fill=rgb("#c6ff7a"))
    d.ellipse((19, 16, 22, 19), fill=rgb("#c6ff7a"))


def icon_minigry(d):
    d.rounded_rectangle((2, 9, 30, 25), 7, fill=rgb("#7a7bff"))
    d.rectangle((7, 15, 13, 17), fill=rgb("#ffffff"))
    d.rectangle((9, 13, 11, 19), fill=rgb("#ffffff"))
    d.ellipse((20, 13, 23, 16), fill=rgb("#ffd36b"))
    d.ellipse((24, 17, 27, 20), fill=rgb("#ff7ad9"))


def icon_puchar(d):
    gold, dark = rgb("#ffd23f"), rgb("#c98a00")
    d.arc((1, 5, 12, 18), 90, 270, fill=dark, width=3)
    d.arc((20, 5, 31, 18), -90, 90, fill=dark, width=3)
    d.chord((6, -6, 26, 22), 0, 180, fill=gold)
    d.rectangle((6, 3, 26, 8), fill=gold)
    d.rectangle((14, 21, 18, 25), fill=dark)
    d.rectangle((9, 25, 23, 29), fill=gold)
    d.line((10, 6, 12, 15), fill=(255, 255, 255, 150), width=2)


def icon_korona(d):
    gold = rgb("#ffd23f")
    d.polygon([(3, 26), (3, 9), (10, 17), (16, 5), (22, 17), (29, 9), (29, 26)], fill=gold)
    d.rectangle((3, 23, 29, 27), fill=rgb("#e0a800"))
    for x, c in ((9, "#ff4d6d"), (16, "#4dd2ff"), (23, "#5cff8a")):
        d.ellipse((x - 2, 19, x + 2, 23), fill=rgb(c))


PAINTERS = {
    "hub": icon_hub, "lowy": icon_lowy, "smecz": icon_smecz, "legendy": icon_legendy,
    "las": icon_las, "minigry": icon_minigry, "puchar": icon_puchar, "korona": icon_korona,
}


def icons():
    sheet = Image.new("RGBA", (S * len(ICONS), S), (0, 0, 0, 0))
    for i, name in enumerate(ICONS):
        image = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        PAINTERS[name](ImageDraw.Draw(image))
        sheet.alpha_composite(image, (i * S, 0))
    return sheet


def build(g):
    g.save(logo(), "textures", "font", "tab", "logo.png")
    g.save(badges(), "textures", "font", "tab", "rangi.png")
    g.save(icons(), "textures", "font", "tab", "ikony.png")
    providers = [
        {
            "type": "bitmap", "file": "mchosting:font/tab/logo.png", "height": 24, "ascent": 7,
            "chars": [chr(LOGO_FIRST + i) for i in range(LOGO_FRAMES)],
        },
        {
            "type": "bitmap", "file": "mchosting:font/tab/rangi.png", "height": 8, "ascent": 7,
            "chars": [chr(BADGE_FIRST + i) for i in range(len(BADGES))],
        },
        {
            "type": "bitmap", "file": "mchosting:font/tab/ikony.png", "height": 8, "ascent": 7,
            "chars": ["".join(chr(ICON_FIRST + i) for i in range(len(ICONS)))],
        },
        {"type": "reference", "id": "minecraft:default"},
    ]
    g.write_json({"providers": providers}, "font", "tab.json")


if __name__ == "__main__":
    import generator

    build(generator)
    sys.exit(0)
