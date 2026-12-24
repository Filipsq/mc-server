"""The pictures of the Legends tutorial (Java: TutorialArt): the font ``mchosting:legendy_samouczek`` and the arrow over
the button to click, item ``mchosting:legendy/samouczek/strzalka``. The golden arrow means "here" everywhere: on the
ground, in the windows and over the hotbar. The large one in the world is ``legendy_plaza.arrow``.

    cd resourcepack && python3 -c "import generator, legendy_tutorial; legendy_tutorial.build(generator)"
    python3 legendy_tutorial.py picture.png     # everything on one sheet
"""
import math
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

import legendy_gui as G
import legendy_gui_look as look

S = 4                   # drawn this many times larger than the game's pixels
SS = 3                  # and this many times larger again before it is shrunk
STEPS = 7
OUTLINE, LIGHT, GOLD, DARK = (58, 30, 12), (255, 243, 176), (255, 201, 60), (214, 132, 22)
NAVY, NAVY_LOW = (24, 38, 78), (10, 17, 38)

# The plate at the top of the screen: 21 pixels high, the sentence on its first line.
PLATE_H, PLATE_ASCENT, END = 21, 10, 9
LINE_W, LINE_H, LINE_ASCENT = 64, 7, -2
CHEVRON, LEFT, RIGHT, PIECE, LABEL, LIGHTS, SLOT = 0xE000, 0xE001, 0xE002, 0xE003, 0xE010, 0xE020, 0xE030
CHEVRON_SIZE, CHEVRON_ASCENT = 32, 13
SLOT_W, SLOT_H = 24, 48

# name: (code, columns, first row, rows); a lit frame is MARGIN pixels larger than its slots on every side. The button on
# the card of a weapon ("forge") begins two pixels under the edge of its slots and is one pixel higher than they are.
SHUT = {"wide_top": (0xE040, 3, 1, 2), "wide_low": (0xE042, 3, 3, 2), "top": (0xE044, 2, 1, 2), "low": (0xE046, 2, 3, 2),
        "small": (0xE048, 2, 5, 1)}
LIT = {"map": (0xE050, 3, 1, 2), "tile": (0xE054, 2, 3, 2), "enter": (0xE058, 3, 5, 1), "egg": (0xE05C, 3, 4, 1),
       "result": (0xE060, 2, 4, 1), "card": (0xE064, 7, 5, 1), "forge": (0xE068, 3, 2 + 2 / 18, 19 / 18)}
MARGIN = 4
PART = 64
BOUNCE = 8              # pictures of the moving arrow


def gradient(size, top, low):
    column = Image.new("RGB", (1, size[1]))
    for y in range(size[1]):
        t = y / max(1, size[1] - 1)
        column.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(top, low)))
    return column.resize(size)


def shrink(image, k=SS):
    # Colours are weighed by their opacity, or the edges would turn dark.
    return image.convert("RGBa").resize((image.width // k, image.height // k), Image.LANCZOS).convert("RGBA")


def grown(mask, r):
    """The shape made larger by ``r`` pixels, with round corners."""
    return mask.filter(ImageFilter.GaussianBlur(r * .72)).point(lambda v: 255 if v > 18 else 0)


def golden(points, size, k, rim=1.3, glow=0):
    """A golden shape with a dark rim and a bright upper edge; ``points`` in units of ``k`` pixels."""
    w, h = size
    mask = Image.new("L", (w * k, h * k))
    ImageDraw.Draw(mask).polygon([(x * k, y * k) for x, y in points], fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(k * .55)).point(lambda v: 255 if v > 127 else 0)  # round corners
    image = Image.new("RGBA", mask.size)
    if glow:
        image.paste(GOLD, (0, 0), grown(mask, rim * k).filter(ImageFilter.GaussianBlur(glow * k)).point(lambda v: v * 3 // 5))
    image.paste(OUTLINE, (0, 0), grown(mask, rim * k))
    top, low = min(y for _, y in points) * k, max(y for _, y in points) * k
    fill = Image.new("RGB", mask.size, GOLD)
    fill.paste(gradient((w * k, round(low - top)), (255, 219, 98), DARK), (0, round(top)))
    image.paste(fill, (0, 0), mask)
    shine = ImageChops.subtract(mask, ImageChops.offset(mask, 0, round(.9 * k)))
    image.paste(LIGHT, (0, 0), shine)
    return image


def arrow_points(cx, top, w, h):
    """An arrow that points down."""
    neck, half, stem = top + h * .46, w / 2, w * .235
    return [(cx - stem, top), (cx + stem, top), (cx + stem, neck), (cx + half, neck), (cx, top + h), (cx - half, neck),
            (cx - stem, neck)]


def chevron():
    """The arrow on the ground, pointing away from the reader."""
    k = S * SS
    return shrink(golden([(16, 5), (28, 17), (28, 26), (16, 14.6), (4, 26), (4, 17)], (CHEVRON_SIZE, CHEVRON_SIZE), k, 1.5))


def plate(width):
    """The whole plate: night blue in a golden frame, with a small gem at each end."""
    k = S * SS
    w, h = width * k, PLATE_H * k
    image = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=5 * k, fill=(6, 10, 24))
    d.rounded_rectangle((.6 * k, .6 * k, w - .6 * k, h - .6 * k), radius=4.5 * k, fill=(150, 98, 30))
    mask = Image.new("L", (w, h))
    ImageDraw.Draw(mask).rounded_rectangle((.6 * k, .6 * k, w - .6 * k, h - 1.2 * k), radius=4.3 * k, fill=255)
    image.paste(gradient((w, h), (255, 226, 130), (222, 156, 50)), (0, 0), mask)
    mask = Image.new("L", (w, h))
    ImageDraw.Draw(mask).rounded_rectangle((1.6 * k, 1.6 * k, w - 1.6 * k, h - 1.8 * k), radius=3.5 * k, fill=255)
    image.paste(gradient((w, h), NAVY, NAVY_LOW), (0, 0), mask)
    d.line((5 * k, 2.2 * k, w - 5 * k, 2.2 * k), fill=(62, 88, 150), width=round(.5 * k))
    return shrink(image)


def label(step):
    """"SAMOUCZEK 3/7" at the right edge, next to the lights; the eighth is for the end."""
    k = S * SS
    image = Image.new("RGBA", (LINE_W * k, LINE_H * k))
    d = ImageDraw.Draw(image)
    font = G.font(6.1 * SS)
    right, y = LINE_W * k, LINE_H * k / 2
    if step > STEPS:
        d.text((right, y), "GOTOWE!", font=font, anchor="rm", fill=(140, 236, 150))
    else:
        d.text((right, y), f"{step}/{STEPS}", font=font, anchor="rm", fill=(255, 222, 118))
        d.text((right - font.getlength(f"{step}/{STEPS}") - 2.2 * k, y), "SAMOUCZEK", font=font, anchor="rm",
               fill=(159, 179, 218))
    assert image.getchannel("A").crop((0, 0, k, LINE_H * k)).getextrema()[1] == 0, "too wide"
    return shrink(image)


def lights(step):
    """Seven lights: green ones are done, the golden one is now."""
    k = S * SS
    image = Image.new("RGBA", (LINE_W * k, LINE_H * k))
    d = ImageDraw.Draw(image)
    y = LINE_H * k / 2
    for i in range(STEPS):
        x = (4 + 8.2 * i) * k
        if i:
            d.line((x - 5.4 * k, y, x - 2.8 * k, y), fill=(88, 196, 106) if i < step else (56, 74, 122), width=round(.8 * k))
        now = i + 1 == step
        r = (3 if now else 2.4) * k
        done = i + 1 < step
        rim, fill, shine = (((255, 246, 200), GOLD, LIGHT) if now else ((22, 84, 44), (98, 214, 116), (190, 255, 196)) if done
                            else ((56, 74, 122), (15, 24, 50), None))
        d.ellipse((x - r, y - r, x + r, y + r), fill=rim)
        r -= .7 * k
        d.ellipse((x - r, y - r, x + r, y + r), fill=fill)
        if shine:
            d.ellipse((x - .55 * r, y - .7 * r, x + .25 * r, y), fill=shine)
    return shrink(image)


def slot_arrow(turn):
    """An arrow that points at a slot of the hotbar and a frame around the slot."""
    k = S * SS
    top = 5 + 2.5 * turn
    image = golden(arrow_points(12, top, 15, 15.5), (SLOT_W, SLOT_H), k)
    d = ImageDraw.Draw(image)
    y0 = SLOT_H - 23
    for inset, color, width in ((0, OUTLINE, 3), (.7, LIGHT if turn else GOLD, 1.6)):
        d.rounded_rectangle(((.2 + inset) * k, (y0 + inset) * k, (SLOT_W - .2 - inset) * k, (SLOT_H - inset) * k - 1),
                            radius=2.5 * k, outline=color, width=round(width * k))
    return shrink(image)


def padlock(image, cx, cy, size):
    """A closed padlock ``size`` pixels high, in the middle of a dark spot."""
    k = 4
    n = round(size * S * k)
    u = n / 20
    lock = Image.new("RGBA", (n, n))
    d = ImageDraw.Draw(lock)
    c = n / 2
    for width, color in ((5, OUTLINE), (2.6, (226, 230, 244))):
        r = (4.4 + width / 2 - 1.3) * u
        y = 6.2 * u
        d.arc((c - r, y - r, c + r, y + r), 180, 360, fill=color, width=round(width * u))
        for side in (-1, 1):
            x = c + side * (r - width * u / 2)
            d.rectangle((x - width * u / 2, y - 1, x + width * u / 2, y + 4 * u), fill=color)
    d.rounded_rectangle((c - 7.6 * u, 8.4 * u, c + 7.6 * u, 19.4 * u), radius=2.6 * u, fill=OUTLINE)
    mask = Image.new("L", lock.size)
    ImageDraw.Draw(mask).rounded_rectangle((c - 6.4 * u, 9.6 * u, c + 6.4 * u, 18.2 * u), radius=1.7 * u, fill=255)
    lock.paste(gradient(lock.size, LIGHT, DARK), (0, 0), mask)
    d.ellipse((c - 1.7 * u, 11.2 * u, c + 1.7 * u, 14.6 * u), fill=OUTLINE)
    d.rectangle((c - .8 * u, 13.6 * u, c + .8 * u, 16.8 * u), fill=OUTLINE)
    lock = shrink(lock, k)
    image.alpha_composite(lock, (round(cx * S - lock.width / 2), round(cy * S - lock.height / 2)))


def shut(columns, rows):
    """A dark sheet over a tile of the main menu; the picture and the name still show through."""
    w, h = columns * 18, rows * 18
    image = Image.new("RGBA", (w * S, h * S))
    mask = Image.new("L", (w * S * 2, h * S * 2))
    u = S * 2
    # The same box as legendy_gui_look.box_of.
    ImageDraw.Draw(mask).rounded_rectangle((.75 * u, .75 * u, (w - .75) * u - 1, (h - .75) * u - 1), radius=2.6 * u, fill=178)
    image.paste((9, 14, 32), (0, 0), mask.resize(image.size, Image.LANCZOS))
    padlock(image, w / 2, h / 2 - (3 if rows > 1 else 0), 17 if rows > 1 else 12)
    return image


def lit(columns, rows):
    """A golden frame around a button, brighter in its corners."""
    k = S * 2
    w, h = columns * 18 + 2 * MARGIN, round(rows * 18) + 2 * MARGIN
    size = (w * k, h * k)

    def ring(outset, width):
        mask = Image.new("L", size)
        m = MARGIN - outset
        ImageDraw.Draw(mask).rounded_rectangle((m * k, m * k, (w - m) * k - 1, (h - m) * k - 1), radius=(3 + outset) * k,
                                               outline=255, width=round(width * k))
        return mask
    image = Image.new("RGBA", size)
    image.paste(GOLD, (0, 0), ring(1.6, 2.6).filter(ImageFilter.GaussianBlur(1.1 * k)).point(lambda v: min(255, v * 6 // 5)))
    image.paste(OUTLINE, (0, 0), ring(1.7, 2.6))
    frame = Image.new("RGB", size)
    frame.paste(gradient(size, LIGHT, (255, 184, 46)))
    image.paste(frame, (0, 0), ring(1.1, 1.4))
    image = shrink(image, 2)
    for x, y in ((MARGIN - .6, MARGIN - .6), (w - MARGIN + .6, h - MARGIN + .6)):
        look.spark(image, x, y, 3.2, "#FFFBE0", 255)
    return image


def pointer(frame):
    """One picture of the arrow over a button: it moves down and up; ``None`` of it depends on the pack's scale."""
    n = 64
    k = 3
    down = (1 - math.cos(2 * math.pi * frame / BOUNCE)) / 2
    unit = n / 16
    points = [(x * unit, y * unit) for x, y in arrow_points(8, 1.2 + 2.4 * down, 9.5, 10.6)]
    return shrink(golden(points, (n, n), k, 3.1), k)


def build(g):
    providers = []

    def sprite(name, image, char, ascent):
        assert max(image.size) <= G.MAX_GLYPH, (name, image.size)
        assert ascent <= image.height // S
        g.save(G._mark_end(image), "textures", "font", "legendy_samouczek", name + ".png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/legendy_samouczek/{name}.png",
                          "height": image.height // S, "ascent": ascent, "chars": [chr(char)]})

    sprite("chevron", chevron(), CHEVRON, CHEVRON_ASCENT)
    whole = plate(2 * END + 64)
    sprite("plate_left", whole.crop((0, 0, END * S, whole.height)), LEFT, PLATE_ASCENT)
    sprite("plate_right", whole.crop((whole.width - END * S, 0, whole.width, whole.height)), RIGHT, PLATE_ASCENT)
    for bit in range(7):
        sprite(f"plate_{1 << bit}", whole.crop((END * S, 0, (END + (1 << bit)) * S, whole.height)), PIECE + bit, PLATE_ASCENT)
    for step in range(1, STEPS + 2):
        sprite(f"label_{step}", label(step), LABEL + step - 1, LINE_ASCENT)
        sprite(f"lights_{step}", lights(step), LIGHTS + step - 1, LINE_ASCENT)
    for turn in range(2):
        sprite(f"slot_{turn}", slot_arrow(turn), SLOT + turn, SLOT_H - 63)
    for name, (char, columns, row, rows) in SHUT.items():
        sprite("shut_" + name, shut(columns, rows), char, 13 - (17 + 18 * row))
    for name, (char, columns, row, rows) in LIT.items():
        image = lit(columns, rows)
        for part in range(0, math.ceil(image.width / (PART * S))):
            piece = image.crop((part * PART * S, 0, min(image.width, (part + 1) * PART * S), image.height))
            sprite(f"lit_{name}_{part}", piece, char + part, 13 - (17 + round(18 * row) - MARGIN))
    advances = {chr(base + bit): sign * (1 << bit) for base, sign in ((0xF801, -1), (0xF811, 1)) for bit in range(9)}
    providers.append({"type": "space", "advances": advances})
    g.write_json({"providers": providers}, "font", "legendy_samouczek.json")

    path = "item", "legendy", "samouczek"
    strip = Image.new("RGBA", (64, 64 * BOUNCE))
    for frame in range(BOUNCE):
        strip.paste(pointer(frame), (0, 64 * frame))
    g.save(strip, "textures", *path, "strzalka.png")
    g.write_json({"animation": {"frametime": 2}}, "textures", *path, "strzalka.png.mcmeta")
    # A plain sheet: a generated item would get sides from every picture of the strip. It stands over the slot it is in.
    g.write_json({
        "gui_light": "front",
        "textures": {"layer0": "mchosting:item/legendy/samouczek/strzalka", "particle": "#layer0"},
        "elements": [{"from": [0, 0, 8], "to": [16, 16, 8],
                      "faces": {"south": {"texture": "#layer0", "uv": [0, 0, 16, 16]}}}],
        "display": {"gui": {"translation": [0, 15, 0], "scale": [1.5, 1.5, 1]}},
    }, "models", *path, "strzalka.json")
    g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/samouczek/strzalka"},
                  "oversized_in_gui": True}, "items", "legendy", "samouczek", "strzalka.json")


def sheet():
    """Everything next to each other on grass and on a window."""
    out = Image.new("RGBA", (1100, 860), (92, 128, 72, 255))
    ImageDraw.Draw(out).rectangle((0, 330, 1100, 860), fill=(40, 62, 110, 255))
    y = 10
    for step in (1, 3, 8):
        out.alpha_composite(plate(196), (10, y))
        out.alpha_composite(label(step), (10 + 32 * S, y + 12 * S))
        out.alpha_composite(lights(step), (10 + 100 * S, y + 12 * S))
        y += 100
    out.alpha_composite(chevron(), (830, 10))
    out.alpha_composite(chevron().resize((256, 64), Image.LANCZOS), (830, 150))
    for turn in range(2):
        out.alpha_composite(slot_arrow(turn), (830 + 110 * turn, 230 - 100 + 60))
    x = 10
    for columns, rows in ((3, 2), (2, 2), (2, 1)):
        out.alpha_composite(shut(columns, rows), (x, 350))
        x += columns * 18 * S + 20
    x, y = 10, 520
    for columns, rows in ((3, 2), (2, 2), (3, 1), (4, 1)):
        out.alpha_composite(lit(columns, rows), (x, y))
        x += (columns * 18 + 8) * S + 10
    out.alpha_composite(lit(9, 1), (10, 720))
    for frame in range(0, BOUNCE, 2):
        out.alpha_composite(pointer(frame), (720 + 70 * frame // 2, 740))
    return out


if __name__ == "__main__":
    sheet().convert("RGB").save(sys.argv[1])
