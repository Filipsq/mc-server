"""Jak złowić Lewiatana: the pictures on the screen in a fight with a better fish (Java: TussleBar.java, the numbers must match).

They are signs of the font mchosting:lowisko_hol. The big round sign is a title: the game draws a title four times as big as other
words, so one of its pixels is four of the screen's. All pictures of the sign lie on top of each other in a box of BOX pixels.
Right below the sign, and not in the middle of the picture, stand the words of the fonts mchosting:lowisko_slowa: the letters of the
windows (lowisko_windows.py) on empty paper that lifts them. At the bottom, where the things in the hands are otherwise, are the
strength of the fish, the hooks that are left and what the fish is worth.

Run it alone: python3 resourcepack/lowisko_hol.py
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

FOLDER = "lowisko_hol"

# Pixels of the font: the round sign, the box with the ring that closes around it, and how far above the line the box begins.
SIGN, BOX, TOP = 16, 28, 32
# Pieces of the ring around the sign, and pictures of the ring that closes.
SEGMENTS, RINGS = 40, 16
# How much higher or lower than the sign the mouse of the lesson stands, picture after picture.
MOUSE = (-4, -2, 0, 2, 4)
# Pixels of the picture for one of the font, in the sign and in its rings.
FINE, COARSE = 8, 4

# The bar: the whole of it, the trough for the strength and where it begins, the hooks and the badge.
BAR, BAR_HIGH, TROUGH, TROUGH_LEFT, TROUGH_HIGH = 190, 26, 120, 24, 6
HOOK, BADGE = 9, 38
# The bar is put together from pieces this wide. The game writes it higher than the things in the hands; so it is moved down there.
PIECE = 64
SINK = -29
# How high the capitals of the words stand above the line of a subtitle, with the air above them; it is drawn twice as big.
RISE = 40
LADDER = ("×1", "×1,1", "×1,2", "×1,35", "×1,5", "×1,75", "×2")
STEPS = ("#c9d3e0", "#7beb80", "#5fd4ff", "#6f8dff", "#c77dff", "#ffb51f", "#ff5c8a")

NAVY, RIM, INK = "#0d1530", "#3a4f86", "#070b1a"


def rgb(colour, solid=255):
    return (*(int(colour[i:i + 2], 16) for i in (1, 3, 5)), solid)


def mixed(a, b, k):
    a, b = rgb(a), rgb(b)
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(4))


def sheet(w, h):
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    return image, ImageDraw.Draw(image)


def shaded(mask, light, deep):
    """A shape in a colour that goes from the top to the bottom."""
    w, h = mask.size
    band = Image.new("RGBA", (1, h))
    box = mask.getbbox() or (0, 0, w, h)
    for y in range(h):
        band.putpixel((0, y), mixed(light, deep, min(1, max(0, (y - box[1]) / max(1, box[3] - box[1])))))
    out = band.resize((w, h))
    out.putalpha(mask)
    return out


def outlined(shape, wide, colour=INK, solid=255):
    """The shape on a dark edge, so that it can be read over the sky and over the water."""
    edge = shape.getchannel("A").filter(ImageFilter.MaxFilter(wide * 2 + 1)).filter(ImageFilter.GaussianBlur(.8))
    under = Image.new("RGBA", shape.size, rgb(colour))
    under.putalpha(edge.point(lambda a: a * solid // 255))
    return Image.alpha_composite(under, shape)


def disc(golden=False):
    """The round plate under every sign."""
    n = SIGN * FINE * 4
    image, d = sheet(n, n)
    edge = n * .045
    d.ellipse((edge, edge, n - edge, n - edge), fill=rgb("#3b2608" if golden else NAVY, 214))
    inner = n * .2
    for i in range(18):
        k = i / 18
        r = inner + (n / 2 - inner) * (1 - k) * .9
        d.ellipse((n / 2 - r, n / 2 - r, n / 2 + r, n / 2 + r), fill=mixed("#3b2608" if golden else NAVY, "#8a5a12" if golden else "#24386e", k)[:3] + (214,))
    return image.resize((n // 4, n // 4), Image.LANCZOS)


def mouse(d, x, y, size, left=None, right=None):
    """A mouse seen from above, with one of its buttons lit."""
    w, h = size * .68, size
    box = (x - w / 2, y - h / 2, x + w / 2, y + h / 2)
    d.rounded_rectangle(box, w * .48, fill=rgb("#eef3fb"), outline=rgb(INK), width=max(2, int(size * .05)))
    middle = y - h * .08
    if left or right:
        half = Image.new("L", d.im.size, 0)
        m = ImageDraw.Draw(half)
        m.rounded_rectangle(box, w * .48, fill=255)
        m.rectangle((0, middle, *d.im.size), fill=0)
        m.rectangle((x, 0, d.im.size[0], d.im.size[1]) if left else (0, 0, x, d.im.size[1]), fill=0)
        d.bitmap((0, 0), half, fill=rgb(left or right))
    line = max(2, int(size * .05))
    d.line((box[0] + line, middle, box[2] - line, middle), fill=rgb(INK), width=line)
    d.line((x, box[1] + line, x, middle), fill=rgb(INK), width=line)
    d.rounded_rectangle((x - w * .07, box[1] + h * .1, x + w * .07, box[1] + h * .28), w * .07, fill=rgb("#46557a"))


def arrow(turn):
    """A thick arrow with the mouse at its tail: move it there."""
    n = SIGN * FINE * 4
    mask = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(mask)
    u = n / 100
    # To the left; the others are this one turned.
    d.polygon([(15 * u, 50 * u), (47 * u, 21 * u), (47 * u, 37 * u), (62 * u, 37 * u), (62 * u, 63 * u), (47 * u, 63 * u), (47 * u, 79 * u)], fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(u * 1.6)).point(lambda a: 255 if a > 127 else 0)
    mask = mask.rotate(turn, Image.BICUBIC)
    image = outlined(shaded(mask, "#dcfaff", "#38b6ff"), int(u * 2))
    d = ImageDraw.Draw(image)
    a = math.radians(turn)
    away = 26 * u
    mouse(d, n / 2 + math.cos(a) * away, n / 2 - math.sin(a) * away, 27 * u)
    return image.resize((n // 4, n // 4), Image.LANCZOS)


def hand():
    """The mouse alone, for somebody who has never swung the rod with it: it slides beside the sign."""
    n = SIGN * FINE * 4
    image, d = sheet(n, n)
    u = n / 100
    d.line([(50 * u, 16 * u), (53 * u, 9 * u), (48 * u, 2 * u)], fill=rgb(INK), width=int(9 * u), joint="curve")
    d.line([(50 * u, 16 * u), (53 * u, 9 * u), (48 * u, 2 * u)], fill=rgb("#aab8d6"), width=int(4.5 * u), joint="curve")
    mouse(d, n / 2, 56 * u, 80 * u)
    return outlined(image, int(2.4 * u), "#ffc93c").resize((n // 4, n // 4), Image.LANCZOS)


def key(font, light="#ffffff", deep="#b9c6e0"):
    """The space bar of the keyboard."""
    n = SIGN * FINE * 4
    image, d = sheet(n, n)
    u = n / 100
    d.rounded_rectangle((14 * u, 39 * u, 86 * u, 67 * u), 6 * u, fill=rgb(INK))
    d.rounded_rectangle((16 * u, 41 * u, 84 * u, 65 * u), 5 * u, fill=rgb("#7a89ad"))
    mask = Image.new("L", (n, n), 0)
    ImageDraw.Draw(mask).rounded_rectangle((17.5 * u, 41 * u, 82.5 * u, 60 * u), 4 * u, fill=255)
    image.alpha_composite(shaded(mask, light, deep))
    f = font(int(13.4 * u))
    d.text((n / 2 - f.getlength("SPACJA") / 2, 42.4 * u), "SPACJA", font=f, fill=rgb("#1a2440"))
    for x in (38, 50, 62):
        d.polygon([((x - 4) * u, 27 * u), ((x + 4) * u, 27 * u), (x * u, 34 * u)], fill=rgb("#ffd45c"), outline=rgb(INK))
    return image.resize((n // 4, n // 4), Image.LANCZOS)


def button(left):
    n = SIGN * FINE * 4
    image, d = sheet(n, n)
    u = n / 100
    if left:
        mouse(d, n / 2, 53 * u, 50 * u, left="#ff5a4e")
        for a in (100, 128, 156):
            c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
            x, y = 45 * u, 40 * u
            d.line((x + c * 19 * u, y - s * 19 * u, x + c * 28 * u, y - s * 28 * u), fill=rgb(INK), width=int(6 * u))
            d.line((x + c * 19.8 * u, y - s * 19.8 * u, x + c * 27 * u, y - s * 27 * u), fill=rgb("#ffb0a6"), width=int(3.4 * u))
    else:
        for wide, colour in ((8.5, INK), (4.6, "#8cf59a")):
            d.arc((15 * u, 15 * u, 85 * u, 85 * u), 300, 60, fill=rgb(colour), width=int(wide * u))
            d.arc((15 * u, 15 * u, 85 * u, 85 * u), 120, 240, fill=rgb(colour), width=int(wide * u))
        for a, x, y in ((1, 69, 82), (-1, 31, 18)):
            d.polygon([(x * u, (y - 8 * a) * u), ((x - 11 * a) * u, (y + 1 * a) * u), ((x + 2 * a) * u, (y + 6 * a) * u)], fill=rgb("#8cf59a"), outline=rgb(INK))
        mouse(d, n / 2, 50 * u, 48 * u, right="#35d352")
    return image.resize((n // 4, n // 4), Image.LANCZOS)


def chest():
    """A chest that comes up on the other side."""
    n = SIGN * FINE * 4
    image, d = sheet(n, n)
    u = n / 100
    d.rounded_rectangle((26 * u, 32 * u, 74 * u, 70 * u), 6 * u, fill=rgb(INK))
    d.rounded_rectangle((29 * u, 35 * u, 71 * u, 50 * u), 5 * u, fill=rgb("#c8842e"))
    d.rectangle((29 * u, 50 * u, 71 * u, 67 * u), fill=rgb("#9a5a1c"))
    for x in (34, 62):
        d.rectangle((x * u, 35 * u, (x + 4) * u, 67 * u), fill=rgb("#ffd45c"))
    d.rectangle((29 * u, 48 * u, 71 * u, 51.5 * u), fill=rgb("#ffd45c"))
    d.rounded_rectangle((45 * u, 45 * u, 55 * u, 57 * u), 2 * u, fill=rgb("#fff3b0"), outline=rgb(INK), width=int(1.5 * u))
    return image.resize((n // 4, n // 4), Image.LANCZOS)


def segment(i):
    """One piece of the ring around the sign, clockwise from the top. White: its colour comes from the plugin."""
    n = SIGN * COARSE * 8
    image, d = sheet(n, n)
    step = 360 / SEGMENTS
    begin = -90 + i * step
    d.arc((n * .015, n * .015, n * .985, n * .985), begin + step * .1, begin + step * .9, fill=(255, 255, 255, 255), width=int(n * .085))
    return image.resize((n // 8, n // 8), Image.LANCZOS)


def closing(i):
    """The ring on its way: the last one lies on the edge of the sign."""
    n = BOX * COARSE * 4
    image, d = sheet(n, n)
    r = n / 2 * (SIGN / BOX) * (1 + .72 * (1 - i / (RINGS - 1)))
    wide = n * (.026 + .012 * i / RINGS)
    d.ellipse((n / 2 - r, n / 2 - r, n / 2 + r, n / 2 + r), outline=(255, 255, 255, 255), width=int(wide))
    return image.resize((n // 4, n // 4), Image.LANCZOS)


def frame():
    """The bar for the strength of the fish, with a fish at its left end."""
    k = 8
    image, d = sheet(BAR * k, BAR_HIGH * k)
    y = 14 * k
    d.rounded_rectangle((0, 0, BAR * k - 1, BAR_HIGH * k - 1), 7 * k, fill=rgb(INK, 235))
    d.rounded_rectangle((k, k, (BAR - 1) * k - 1, (BAR_HIGH - 1) * k - 1), 6 * k, fill=rgb("#8a6a2c"))
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((2 * k, 2 * k, (BAR - 2) * k - 1, (BAR_HIGH - 2) * k - 1), 5 * k, fill=255)
    image.alpha_composite(shaded(mask, "#1f2f62", NAVY))
    left, right = (TROUGH_LEFT - 2) * k, (TROUGH_LEFT + TROUGH + 2) * k
    d.rounded_rectangle((left - k, y - 3 * k, right + k, y + (TROUGH_HIGH + 3) * k), 4 * k, fill=rgb(INK, 235))
    d.rounded_rectangle((left, y - 2 * k, right, y + (TROUGH_HIGH + 2) * k), 3 * k, fill=rgb(RIM))
    d.rounded_rectangle((left + k, y - k, right - k, y + (TROUGH_HIGH + 1) * k), 2 * k, fill=rgb("#141c38"))
    cx, cy = 12.5 * k, BAR_HIGH * k / 2
    d.ellipse((cx - 6.5 * k, cy - 4 * k, cx + 4 * k, cy + 4 * k), fill=rgb("#ffb35c"), outline=rgb(INK), width=k // 2)
    d.polygon([(cx + 2.6 * k, cy), (cx + 8 * k, cy - 4.6 * k), (cx + 8 * k, cy + 4.6 * k)], fill=rgb("#ff8f3c"), outline=rgb(INK))
    d.ellipse((cx - 4.4 * k, cy - 2.2 * k, cx - 2.4 * k, cy - .2 * k), fill=rgb(INK))
    return image.resize((BAR * 4, BAR_HIGH * 4), Image.LANCZOS)


def hook(there):
    k = 32
    image, d = sheet(HOOK * k, BAR_HIGH * k)
    light, dark = ("#f4f8ff", INK) if there else ("#53607f", INK)
    for wide, colour in ((3, dark), (1.5, light)):
        w = int(wide * k)
        d.line((5.6 * k, 4.2 * k, 5.6 * k, 7.2 * k), fill=rgb(colour), width=w)
        d.arc((1.6 * k - (w - 1.5 * k) / 2, 4.6 * k - (w - 1.5 * k) / 2, 6.4 * k + (w - 1.5 * k) / 2, 9.8 * k + (w - 1.5 * k) / 2), 0, 190, fill=rgb(colour), width=w)
    d.ellipse((4.5 * k, 2.8 * k, 6.7 * k, 5 * k), outline=rgb(light), width=int(.8 * k))
    return image.resize((HOOK * 4, BAR_HIGH * 4), Image.LANCZOS)


def badge(font, words, colour):
    k = 16
    image, d = sheet(BADGE * k, BAR_HIGH * k)
    y = 4 * k
    d.rounded_rectangle((0, y, BADGE * k - 1, 22 * k - 1), 5 * k, fill=rgb(INK, 240))
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((k, y + k, (BADGE - 1) * k, 21 * k), 4 * k, fill=255)
    image.alpha_composite(shaded(mask, "#" + "".join(f"{v:02x}" for v in mixed(colour, "#ffffff", .35)[:3]), colour))
    f = font(int(10.6 * k))
    x = (BADGE * k - f.getlength(words)) / 2
    d.text((x, y + 2.5 * k), words, font=f, fill=rgb("#ffffff"), stroke_width=int(1.1 * k), stroke_fill=rgb("#131a33"))
    return image.resize((BADGE * 4, BAR_HIGH * 4), Image.LANCZOS)


def letters(g, folder):
    """The letters of the windows, as wide as there (lowisko_okna.txt) but on high paper."""
    import lowisko_windows as windows
    from PIL import ImageFont

    k = windows.K
    steps = {chr(0xE000 + bit): 1 << bit for bit in range(9)} | {chr(0xE010 + bit): -(1 << bit) for bit in range(9)}
    steps |= {chr(0xE020 + quarter): quarter / 4 for quarter in range(1, 4)}
    for size in ("m", "l"):
        points, air, _ = windows.SIZES[size]
        face = ImageFont.truetype(windows.FACE, points)
        cap = -face.getbbox("H", anchor="ls")[1]
        boxes = [face.getbbox(letter, anchor="ls") for letter in windows.LETTERS]
        wide = max(box[2] - box[0] for box in boxes) + 6
        columns, high = 16, RISE * k
        image, d = sheet(wide * columns, high * math.ceil(len(boxes) / columns))
        rows = []
        for i, (letter, box) in enumerate(zip(windows.LETTERS, boxes)):
            place = (i % columns * wide + 3 - box[0], i // columns * high + air * k + cap)
            d.text(place, letter, font=face, fill=(255, 255, 255, 255), anchor="ls", stroke_width=3, stroke_fill=(7, 20, 34, 255))
            d.text(place, letter, font=face, fill=(255, 255, 255, 255), anchor="ls")
            if i % columns == 0:
                rows.append("")
            rows[-1] += letter
        rows[-1] += "\0" * (columns - len(rows[-1]))
        g.save(image, *folder, f"slowa_{size}.png")
        g.write_json({"providers": [{"type": "space", "advances": steps},
                                    {"type": "bitmap", "file": f"mchosting:font/{FOLDER}/slowa_{size}.png", "height": RISE,
                                     "ascent": RISE, "chars": rows}]}, "font", "lowisko_slowa", f"{size}.json")


def build(g):
    folder = ("textures", "font", FOLDER)
    providers = [{"type": "space", "advances": {chr(first + bit): sign * (1 << bit) for first, sign in ((0xE030, 1), (0xE040, -1)) for bit in range(9)}}]

    def add(name, image, char, high, ascent, below=0):
        """Every picture is as wide as its paper: a corner that nobody sees keeps the game from cutting it."""
        w, h = image.size
        whole = Image.new("RGBA", (w, h + below), (0, 0, 0, 0))
        whole.paste(image, (0, 0))
        for y in (0, h + below - 1):
            if whole.getpixel((w - 1, y))[3] == 0:
                whole.putpixel((w - 1, y), (255, 255, 255, 1))
        g.save(whole, *folder, name + ".png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/{FOLDER}/{name}.png", "height": high, "ascent": ascent, "chars": [chr(char)]})

    # The sign stands in the middle of its box; empty paper below lets it stand so high above the line.
    lower = TOP - (BOX - SIGN) // 2
    signs = {"tlo": disc(), "tlo_zlote": disc(True), "lewo": arrow(0), "prawo": arrow(180), "gora": arrow(-90), "dol": arrow(90),
             "spacja": key(g.font), "lewy": button(True), "prawy": button(False), "skrzynia": chest(),
             "spacja_zlota": key(g.font, "#fff6cf", "#ffc44d")}
    for i, (name, image) in enumerate(signs.items()):
        add(name, image, 0xE100 + i, lower, lower, below=(lower - SIGN) * FINE)
    for i, up in enumerate(MOUSE):
        high = lower + max(0, up)
        add(f"myszka_{i}", hand(), 0xE10B + i, high, lower + up, below=(high - SIGN) * FINE)
    for i in range(SEGMENTS):
        add(f"luk_{i}", segment(i), 0xE120 + i, lower, lower, below=(lower - SIGN) * COARSE)
    for i in range(RINGS):
        add(f"kolo_{i}", closing(i), 0xE150 + i, TOP, TOP, below=(TOP - BOX) * COARSE)
    # The game takes no picture of a font that is wider than 256 pixels.
    whole = frame()
    for i, left in enumerate(range(0, BAR, PIECE)):
        add(f"pasek_{i}", whole.crop((left * 4, 0, min(BAR, left + PIECE) * 4, whole.height)), 0xE004 + i, BAR_HIGH, SINK)
    for i, name in enumerate(("haczyk", "bez_haczyka")):
        add(name, hook(i == 0), 0xE002 + i, BAR_HIGH, SINK)
    for i, words in enumerate(LADDER):
        add(f"mnoznik_{i}", badge(g.font, words, STEPS[i]), 0xE008 + i, BAR_HIGH, SINK)
    for bit in range(7):
        strip, d = sheet((1 << bit) * 2, BAR_HIGH * 2)
        for y in range(TROUGH_HIGH * 2):
            shade = 255 - round(70 * abs(y / (TROUGH_HIGH * 2 - 1) - .28))
            d.line((0, 28 + y, strip.width, 28 + y), fill=(shade, shade, shade, 255))
        add(f"sila_{1 << bit}", strip, 0xE010 + bit, BAR_HIGH, SINK)
    g.write_json({"providers": providers}, "font", FOLDER + ".json")
    letters(g, folder)
    print(len(providers) - 1, "pictures of the fight")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
