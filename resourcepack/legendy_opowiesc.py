"""The pictures of the tales that open a region of Legends (Java: TaleFace): the font ``mchosting:legendy_opowiesc``. Dark
strips like in a film, the name of the land at the top, the sentences of ``legendy/src/main/resources/opowiesci.txt`` at the
bottom and the name of the boss.

    cd resourcepack && python3 -c "import generator, legendy_opowiesc; legendy_opowiesc.build(generator)"
    python3 legendy_opowiesc.py picture.png      # everything on one sheet
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

import legendy_gui as G

S = 4                   # drawn this many times larger than the game's pixels
SS = 3                  # and this many times larger again before it is shrunk
SERIF = "/usr/share/fonts/truetype/crosextra/Caladea-Bold.ttf"
SANS = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
WORDS_FILE = Path(__file__).parent.parent / "legendy" / "src" / "main" / "resources" / "opowiesci.txt"

LANDS = ["Zielona Dolina"]                              # as Atlas.REGIONS; a region without a tale needs none
BOSSES = ["Król Goblinów"]

# The numbers of TaleFace. Heights and ascents are counted from the line of the action bar, 65 pixels above the bottom of
# the screen, or of the first boss bar, 10 pixels below its top.
LOW, TOP, LOW_LINE, TOP_LINE, ORNAMENT, SPEAKER, HINT = range(0xE000, 0xE007)
PIECE, EDGE, LAND, WORDS, BOSS = 0xE010, 0xE01F, 0xE020, 0xE100, 0xE800
PART, WORDS_PARTS, LAND_PARTS, BOSS_PARTS, LETTER = 64, 5, 2, 4, 6
LOW_TOP, TOP_LOW = 48, 26                               # where the strips end, from the edges of the screen
WORDS_TOP, WORDS_H, EDGE_W = 33, 17, 24
BOSS_W, BOSS_H = 240, 44                                # of the game's pixels; a title is drawn four times larger

NIGHT, DEEP = (24, 25, 48), (8, 9, 20)                  # the strip, from its golden line to the edge of the screen
LIGHT, GOLD, DARK, BROWN = (255, 246, 206), (255, 211, 104), (205, 132, 40), (70, 40, 20)
PAPER, VIOLET, MUTED = (247, 238, 219), (198, 160, 255), (150, 152, 186)


def shrink(image, k=SS):
    # Colours are weighed by their opacity, or the edges would turn dark.
    return image.convert("RGBa").resize((image.width // k, image.height // k), Image.LANCZOS).convert("RGBA")


def gradient(size, *colors):
    """From the first colour at the top to the last one at the bottom."""
    column = Image.new("RGB", (1, size[1]))
    for y in range(size[1]):
        t = y / max(1, size[1] - 1) * (len(colors) - 1)
        i = min(int(t), len(colors) - 2)
        column.putpixel((0, y), tuple(round(a + (b - a) * (t - i)) for a, b in zip(colors[i], colors[i + 1])))
    return column.resize(size)


# ---- the strips ------------------------------------------------------------------------------------------------------------


def strip(height, upside_down=False):
    """A strip, one picture pixel for two of the game: light at its golden line, almost black at the edge of the screen."""
    image = gradient((256, height // 2), NIGHT, DEEP).convert("RGBA")
    return image.transpose(Image.FLIP_TOP_BOTTOM) if upside_down else image


def piece(width, soft=False):
    """What the strip looks like behind a sentence, ``width`` pixels of it; ``soft``: it begins gently."""
    whole = strip(52)
    column = Image.new("RGBA", (1, WORDS_H * S))
    for y in range(column.height):
        column.putpixel((0, y), whole.getpixel((0, (LOW_TOP - WORDS_TOP) // 2 + y // (2 * S))))
    image = column.resize((width * S, column.height))
    if soft:
        mask = Image.new("L", (image.width, 1))
        for x in range(image.width):
            t = x / (image.width - 1)
            mask.putpixel((x, 0), max(1, round(255 * t * t * (3 - 2 * t))))
        image.putalpha(mask.resize(image.size))
    return image


def line(upside_down=False):
    image = Image.new("RGBA", (256, 2))
    for y, color in enumerate((GOLD, (122, 78, 38))):
        image.paste(color + (255,), (0, 1 - y if upside_down else y, 256, (1 - y if upside_down else y) + 1))
    return image


def ornament():
    """A gem of the night between two golden leaves, on the line of the lower strip."""
    k = S * SS
    w, h = 48 * k, 12 * k
    shape = Image.new("L", (w, h))
    d = ImageDraw.Draw(shape)
    cx, cy = w / 2, h / 2

    def leaf(side, x, length, tall, bend):
        up, down = [], []
        for i in range(41):
            t = i / 40
            wide = tall * math.sin(math.pi * t ** .72) * (1 - .35 * t)
            y = bend * math.sin(math.pi * t)
            px = cx + side * (x + length * t) * k
            up.append((px, cy + (y - wide) * k))
            down.append((px, cy + (y + wide * .55) * k))
        d.polygon(up + down[::-1], fill=255)

    for side in (-1, 1):
        leaf(side, 4.6, 14.5, 1.9, -.9)
        leaf(side, 3.8, 7.6, 1.7, 2.3)
        x = cx + side * 21.2 * k
        d.ellipse((x - .85 * k, cy - .85 * k, x + .85 * k, cy + .85 * k), fill=255)

    def gem(r):
        return [(cx, cy - r * k), (cx + r * k * .82, cy), (cx, cy + r * k), (cx - r * k * .82, cy)]
    d.polygon(gem(5.6), fill=255)
    image = Image.new("RGBA", (w, h))
    around = shape.filter(ImageFilter.GaussianBlur(k * .55)).point(lambda v: 255 if v > 14 else 0)
    image.paste(DEEP, (0, 0), around)
    image.paste(gradient((w, h), LIGHT, GOLD, DARK), (0, 0), shape)
    d = ImageDraw.Draw(image)
    d.polygon(gem(4.1), fill=(40, 28, 84))
    top, right, low, left = gem(3.5)
    d.polygon((top, right, low, left), fill=(122, 92, 226))
    d.polygon((top, (cx, cy), left), fill=(176, 150, 255))
    d.polygon((right, (cx, cy), low), fill=(82, 56, 176))
    d.ellipse((cx - 1.5 * k, cy - 1.9 * k, cx - .5 * k, cy - .9 * k), fill=(240, 232, 255))
    return shrink(image)


# ---- words -----------------------------------------------------------------------------------------------------------------


def marked(words):
    """The parts of a sentence and their colours; *golden* and ~violet~ ones are marked."""
    parts, color = [], PAPER
    for piece_ in words.replace("*", "\0*").replace("~", "\0~").split("\0"):
        if piece_[:1] in ("*", "~"):
            mark, piece_ = {"*": GOLD, "~": VIOLET}[piece_[0]], piece_[1:]
            color = PAPER if color == mark else mark
        if piece_:
            parts.append((piece_, color))
    return parts


def sentence(words, size=11.2):
    """A sentence in the middle of a picture of five parts."""
    k = S * SS
    font = ImageFont.truetype(SERIF, size * k)
    parts = marked(words)
    whole = "".join(text for text, _ in parts)
    width = font.getlength(whole)
    assert width <= min(WORDS_PARTS * PART, LETTER * len(whole)) * k - 2 * k, ("too wide", whole, width / k)
    image = Image.new("RGBA", (WORDS_PARTS * PART * k, WORDS_H * k))
    base = 12.4 * k
    x = (image.width - width) / 2
    for text, color in parts:
        mask = Image.new("L", image.size)
        ImageDraw.Draw(mask).text((x, base), text, font=font, anchor="ls", fill=255)
        if color != PAPER:
            glow = mask.resize((mask.width // 4, mask.height // 4)).filter(ImageFilter.GaussianBlur(k * .4))
            image.paste(color, (0, 0), glow.resize(mask.size, Image.BILINEAR).point(lambda v: v // 3))
        image.paste((4, 4, 12), (0, 0), ImageChops.offset(mask, 0, round(.8 * k)).point(lambda v: v * 4 // 5))
        light = tuple(round(c + (255 - c) * .45) for c in color)
        image.paste(gradient((image.width, image.height), light, light, color, color), (0, 0), mask)
        x += font.getlength(text)
    return shrink(image)


def spaced(draw, middle, y, text, font, gap, **how):
    """Letters with ``gap`` between them; returns how wide they are."""
    width = sum(font.getlength(c) for c in text) + gap * (len(text) - 1)
    x = middle - width / 2
    for c in text:
        draw.text((x, y), c, font=font, anchor="ls", **how)
        x += font.getlength(c) + gap
    return width


def speaker():
    k = S * SS
    image = Image.new("RGBA", (PART * k, 9 * k))
    mask = Image.new("L", image.size)
    spaced(ImageDraw.Draw(mask), image.width / 2, 7.2 * k, "WĘDROWIEC", ImageFont.truetype(SERIF, 7.6 * k), .7 * k, fill=255)
    image.paste(gradient(image.size, LIGHT, GOLD, DARK), (0, 0), mask)
    return shrink(image)


def hint():
    """A key and what it does."""
    k = S * SS
    image = Image.new("RGBA", (PART * k, 11 * k))
    d = ImageDraw.Draw(image)
    key, word = ImageFont.truetype(SANS, 5.4 * k), ImageFont.truetype(SERIF, 8 * k)
    wide = key.getlength("SHIFT") + 6 * k
    whole = wide + 3.4 * k + word.getlength("pomiń")
    x, y = (image.width - whole) / 2, 1.2 * k
    d.rounded_rectangle((x, y, x + wide, y + 8.6 * k), radius=1.8 * k, fill=(92, 94, 132))
    d.rounded_rectangle((x + .6 * k, y + .6 * k, x + wide - .6 * k, y + 7.1 * k), radius=1.4 * k, fill=(38, 40, 72))
    d.text((x + wide / 2, y + 5.8 * k), "SHIFT", font=key, anchor="ms", fill=(226, 228, 246))
    d.text((x + wide + 3.4 * k, y + 6.3 * k), "pomiń", font=word, anchor="ls", fill=MUTED)
    return shrink(image)


def star(d, x, y, r, fill):
    d.polygon([(x + math.sin(i * math.pi / 4) * (r if i % 2 == 0 else r * .3),
                y - math.cos(i * math.pi / 4) * (r if i % 2 == 0 else r * .3)) for i in range(8)], fill=fill)


def land(name):
    """The name of a land between two stars."""
    k = S * SS
    image = Image.new("RGBA", (LAND_PARTS * PART * k, 14 * k))
    mask = Image.new("L", image.size)
    d = ImageDraw.Draw(mask)
    width = spaced(d, image.width / 2, 10 * k, name.upper(), ImageFont.truetype(SERIF, 9 * k), 1.1 * k, fill=255)
    assert width / 2 + 9 * k < image.width / 2, ("too wide", name)
    for side in (-1, 1):
        star(d, image.width / 2 + side * (width / 2 + 5.6 * k), 7.1 * k, 2.6 * k, 255)
    image.paste(gradient(image.size, LIGHT, GOLD, DARK), (0, 0), mask)
    return shrink(image)


def card(name):
    """The name of a boss: large golden letters on a soft shadow."""
    k = S * 2
    w, h = BOSS_W * k, BOSS_H * k
    image = Image.new("RGBA", (w, h))
    small = (w // 8, h // 8)
    shade = Image.new("L", small)
    ImageDraw.Draw(shade).rounded_rectangle((small[0] * .12, small[1] * .34, small[0] * .88, small[1] * .76), radius=small[1] * .2, fill=190)
    shade = shade.filter(ImageFilter.GaussianBlur(small[1] * .13))
    image.paste(DEEP, (0, 0), shade.resize((w, h), Image.BICUBIC))

    middle, base = w / 2, 35 * k
    size = 27
    while ImageFont.truetype(SERIF, size * k).getlength(name.upper()) + .6 * k * (len(name) - 1) > 214 * k:
        size -= .5
    letters = Image.new("L", (w, h))
    d = ImageDraw.Draw(letters)
    width = spaced(d, middle, base, name.upper(), ImageFont.truetype(SERIF, size * k), .6 * k, fill=255)
    soft = letters.resize((w // 4, h // 4)).filter(ImageFilter.GaussianBlur(k * .8))
    image.paste((255, 150, 40), (0, 0), soft.resize((w, h), Image.BILINEAR).point(lambda v: v * 2 // 5))
    rim = letters.filter(ImageFilter.GaussianBlur(k * .8)).point(lambda v: 255 if v > 22 else 0)
    image.paste(BROWN, (0, 0), ImageChops.lighter(rim, ImageChops.offset(rim, 0, round(.9 * k))))
    top = round(base - size * .66 * k)
    fill = Image.new("RGB", (w, h), DARK)
    fill.paste(gradient((w, round(base - top)), LIGHT, GOLD, (232, 150, 44)), (0, top))
    image.paste(fill, (0, 0), letters)
    edge = ImageChops.subtract(letters, ImageChops.offset(letters, 0, round(.7 * k)))
    image.paste((255, 253, 235), (0, 0), edge)

    # Who he is, between two lines that fade away.
    title = Image.new("L", (w, h))
    d = ImageDraw.Draw(title)
    y = 9.5 * k
    wide = spaced(d, middle, y, "BOSS KRAINY", ImageFont.truetype(SERIF, 8.6 * k), 1.5 * k, fill=255)
    for side in (-1, 1):
        near, far = wide / 2 + 5 * k, width / 2
        for i in range(60):
            a, b = near + (far - near) * i / 60, near + (far - near) * (i + 1) / 60
            x0, x1 = sorted((middle + side * a, middle + side * b))
            d.rectangle((x0, y - 3.4 * k, x1, y - 2.4 * k), fill=round(255 * (1 - i / 60) ** 1.2))
    dark = title.filter(ImageFilter.GaussianBlur(k * .6)).point(lambda v: min(255, v * 5))
    image.paste(DEEP, (0, 0), dark)
    image.paste((255, 228, 160), (0, 0), title)
    return shrink(image, 2)


def lines():
    """(region, number, words) of every sentence."""
    count = {}
    for row in WORDS_FILE.read_text(encoding="utf-8").splitlines():
        if row and row[0].isdigit():
            region, _, _, words = row.split(" ", 3)
            count[region] = count.get(region, -1) + 1
            yield int(region), count[region], words


# ---- the font ----------------------------------------------------------------------------------------------------------------


def build(g):
    providers = []

    def sprite(name, image, char, height, ascent):
        assert max(image.size) <= G.MAX_GLYPH, (name, image.size)
        g.save(G._mark_end(image), "textures", "font", "legendy_opowiesc", name + ".png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/legendy_opowiesc/{name}.png",
                          "height": height, "ascent": ascent, "chars": [chr(char)]})

    def tiles(name, image, char, parts, height, ascent):
        step = image.width // parts
        for i in range(parts):
            sprite(f"{name}_{i}", image.crop((i * step, 0, (i + 1) * step, image.height)), char + i, height, ascent)

    def low(top):
        """The ascent of a picture whose upper edge is so far from the bottom of the screen."""
        return top - 65

    sprite("low", strip(52), LOW, 52, low(LOW_TOP))
    sprite("top", strip(28, True), TOP, 28, 12)
    sprite("low_line", line(), LOW_LINE, 2, low(LOW_TOP))
    sprite("top_line", line(True), TOP_LINE, 2, 10 - TOP_LOW + 2)
    sprite("ornament", ornament(), ORNAMENT, 12, low(LOW_TOP + 5))
    sprite("speaker", speaker(), SPEAKER, 9, low(41))
    sprite("hint", hint(), HINT, 11, low(15))
    for bit in range(7):
        sprite(f"piece_{1 << bit}", piece(1 << bit), PIECE + bit, WORDS_H, low(WORDS_TOP))
    sprite("edge", piece(EDGE_W, True), EDGE, WORDS_H, low(WORDS_TOP))
    for region, name in enumerate(LANDS):
        tiles(f"land_{region}", land(name), LAND + region * LAND_PARTS, LAND_PARTS, 14, 10 - 7)
    for region, number, words in lines():
        tiles(f"words_{region}_{number}", sentence(words), WORDS + region * 0x40 + number * 8, WORDS_PARTS, WORDS_H,
              low(WORDS_TOP))
    for region, name in enumerate(BOSSES):
        # In the middle of the lower half of the screen: a title's line is 3 units above the middle, 4 pixels each.
        tiles(f"boss_{region}", card(name), BOSS + region * 8, BOSS_PARTS, BOSS_H // 4, -10)
    advances = {chr(base + bit): sign * (1 << bit) for base, sign in ((0xF801, -1), (0xF811, 1)) for bit in range(12)}
    providers.append({"type": "space", "advances": advances})
    g.write_json({"providers": providers}, "font", "legendy_opowiesc.json")


def sheet():
    """Everything next to each other."""
    out = Image.new("RGBA", (1400, 1160), (96, 140, 84, 255))
    y = 10
    for _, _, words in lines():
        out.alpha_composite(piece(330), (10, y))
        out.alpha_composite(sentence(words), (30, y))
        y += WORDS_H * S + 12
    back = strip(52).resize((1380, 52 * S))
    out.alpha_composite(back, (10, y + 20))
    out.alpha_composite(line().resize((1380, 2 * S), Image.NEAREST), (10, y + 20))
    out.alpha_composite(ornament(), (700 - 24 * S, y + 20 - 5 * S))
    out.alpha_composite(speaker(), (700 - 32 * S, y + 20 + 6 * S))
    out.alpha_composite(sentence(next(lines())[2]), (700 - 160 * S, y + 20 + 14 * S))
    out.alpha_composite(hint(), (700 - 32 * S, y + 20 + 32 * S))
    y += 52 * S + 40
    out.alpha_composite(strip(28, True).resize((1380, 28 * S)), (10, y))
    out.alpha_composite(land(LANDS[0]), (700 - 64 * S, y + 8 * S))
    y += 28 * S + 20
    out.alpha_composite(card(BOSSES[0]), (220, y))
    return out


if __name__ == "__main__":
    sheet().convert("RGB").save(sys.argv[1])
