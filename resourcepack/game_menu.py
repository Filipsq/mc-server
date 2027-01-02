"""The game menu of the hub (compass, /graj): posters of the games, drawn into the font mchosting:menu.

The characters and places must match pl.mchosting.server.hub.MenuGlyphs. All sizes are pixels of the window
(176x222, its slots start at x=7); textures are four times larger. A game's scene is menu/sceny/<key>.jpg and its
title is drawn here, so a new game needs a square scene and a line in GAMES.

    python3 resourcepack/game_menu.py                 writes the pictures and the font into pack/
    python3 resourcepack/game_menu.py preview a.png   the posters of every game next to each other
"""
import pathlib
import sys

from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFont

import game_names

HERE = pathlib.Path(__file__).parent
HI = 4  # texture pixels for one pixel of the window
SS = 3  # drawn this many times larger again, then scaled down
S = HI * SS

LEFT, TOP, FRAME_W, FRAME_H = -6, -7, 188, 236  # the frame reaches a little over the edges of the window
TOP_ROW, BOTTOM_ROW = 35, 139  # posters: four rows of the chest; the player's own inventory with the hotbar
TOP_H, BOTTOM_H = 72, 76
TAB_ROW = 107
HEADER = 5  # the game refuses a font in which a character reaches higher above the line than it is tall

FISHING = game_names.FISHING.upper().rsplit(" ", 1)
# key: (title lines with the colours at their top and bottom, outline). The order is MenuGlyphs.TILE_KEYS.
GAMES = {
    "LOWISKO": ([(FISHING[0], "#ffffff", "#bfe9ff"), (FISHING[1], "#fff36b", "#ff9d1c")], "#04263a"),
    "LOWY": ([("ŁOWCY", "#fffbd0", "#ffd21f"), ("OKAZÓW", "#d9ff6b", "#4fd12b")], "#123506"),
    "LEGENDY": ([("LEGENDY", "#ffe9ff", "#d95bff")], "#22053d"),
    "SMECZ": ([("SMECZ!", "#ffe45c", "#ff5a1f")], "#3b0d02"),
    "PARKOUR": ([("PARKOUR", "#eaffb0", "#47e04f")], "#0d3a2a"),
}
KEYS = [*GAMES, "UNKNOWN"]
# Where the square scene lies in each poster: its size, and how far its corner is from the poster's corner.
SHAPES = {"top": (54, TOP_H), "bottom": (54, BOTTOM_H), "wide": (90, BOTTOM_H), "narrow": (72, BOTTOM_H)}
CROPS = {
    "LOWISKO": {"small": (78, -4, 0), "wide": (90, 0, -7), "narrow": (80, 0, 0)},
    "LOWY": {"small": (80, -11, -3), "wide": (90, 0, -12), "narrow": (82, -5, -5)},
    "LEGENDY": {"small": (78, -14, 0), "wide": (90, 0, -7), "narrow": (80, -6, -2)},
    "SMECZ": {"small": (78, -9, -2), "wide": (90, 0, -11), "narrow": (80, -2, -4)},
    "PARKOUR": {"small": (78, -14, -2), "wide": (90, 0, -7), "narrow": (82, -6, -4)},
}
GREEN, GREY, PALE = "#3ee06b", "#7c8496", "#aeb8cf"


def heavy(size):
    return ImageFont.truetype(str(HERE / "menu/czcionki/TitanOne-Regular.ttf"), round(size * S))


def plain(size):
    return ImageFont.truetype(str(HERE / "menu/czcionki/Montserrat-ExtraBold.ttf"), round(size * S))


def canvas(w, h):
    return Image.new("RGBA", (round(w * S), round(h * S)), (0, 0, 0, 0))


def box(image, x, y, w, h, radius, fill=None, outline=None, width=0.0):
    ImageDraw.Draw(image).rounded_rectangle(
        (round(x * S), round(y * S), round((x + w) * S) - 1, round((y + h) * S) - 1),
        radius=round(radius * S), fill=fill, outline=outline, width=round(width * S))


def text(image, x, y, words, font, fill, anchor="mm"):
    ImageDraw.Draw(image).text((x * S, y * S), words, font=font, fill=fill, anchor=anchor)


def shade(size, top, bottom):
    """A vertical gradient between two colours."""
    ramp = Image.linear_gradient("L").resize(size)
    return Image.composite(Image.new("RGBA", size, bottom), Image.new("RGBA", size, top), ramp)


def glyph(image):
    """The texture of a character. Its last column is never empty, or the game would count it as narrower."""
    image = image.resize((image.width // SS, image.height // SS), Image.Resampling.LANCZOS)
    for y in range(image.height):
        r, g, b, a = image.getpixel((image.width - 1, y))
        if a == 0:
            image.putpixel((image.width - 1, y), (0, 0, 0, 1))
    return image


def title(image, key):
    """The name of the game across the bottom of its poster."""
    lines, outline = GAMES[key]
    w, h = image.width / S, image.height / S
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    room = w - 8
    limit = 21 if len(lines) == 1 else 14
    sizes = []
    for words, _, _ in lines:
        size = limit
        while heavy(size).getlength(words) / S > room:
            size -= 0.2
        sizes.append(size)
    y = h - 5.5
    placed = []
    for (words, light, dark), size in reversed(list(zip(lines, sizes))):
        placed.append((words, light, dark, size, y))
        y -= size * 0.86
    placed.reverse()
    draw = ImageDraw.Draw(layer)
    for words, _, _, size, base in placed:
        for drop in (size * 0.13, 0):
            draw.text((w / 2 * S, (base + drop) * S), words, font=heavy(size), anchor="ms", fill=outline,
                      stroke_width=round(size * 0.15 * S), stroke_fill=outline)
    for words, light, dark, size, base in placed:
        mask = Image.new("L", image.size, 0)
        ImageDraw.Draw(mask).text((w / 2 * S, base * S), words, font=heavy(size), anchor="ms", fill=255)
        colours = Image.new("RGBA", image.size, dark)
        colours.paste(shade((image.width, round(size * 0.74 * S)), light, dark), (0, round((base - size * 0.74) * S)))
        layer = Image.composite(colours, layer, mask)
    layer = layer.rotate(3, Image.Resampling.BICUBIC, center=(image.width / 2, (h - 10) * S))
    return Image.alpha_composite(image, layer)


def poster(key, shape):
    w, h = SHAPES[shape]
    image = canvas(w, h)
    if key == "UNKNOWN":
        box(image, 0, 0, w, h, 5, "#1a2031")
        text(image, w / 2, h / 2 - 7, "?", heavy(26), "#9d7bff")
        text(image, w / 2, h / 2 + 13, "Nowa gra", plain(6), "#8d98b3")
        text(image, w / 2, h / 2 + 21, "już wkrótce", plain(6), "#8d98b3")
    else:
        size, x, y = CROPS[key][shape if shape in ("wide", "narrow") else "small"]
        scene = Image.open(HERE / f"menu/sceny/{key.lower()}.jpg").convert("RGB")
        scene = scene.resize((size * S, size * S), Image.Resampling.LANCZOS)
        scene = ImageEnhance.Contrast(ImageEnhance.Color(scene).enhance(1.18)).enhance(1.05)
        image.paste(scene, (x * S, y * S))
        dark = canvas(w, h)
        dark.paste(shade((image.width, image.height // 2), (3, 5, 12, 0), (3, 5, 12, 170)), (0, image.height // 2))
        image = title(Image.alpha_composite(image, dark), key)
    line = canvas(w, h)
    box(line, 0.75, 0.75, w - 1.5, h - 1.5, 5, outline=(255, 255, 255, 80), width=0.75)
    image = Image.alpha_composite(image, line)
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0.75 * S, 0.75 * S, (w - 0.75) * S - 1, (h - 0.75) * S - 1), radius=5 * S, fill=255)
    image.putalpha(ImageChops.multiply(image.getchannel("A"), mask))
    return glyph(image)


def frame():
    image = canvas(FRAME_W, FRAME_H)
    x0, y0 = -LEFT, -TOP  # corner of the window in the picture
    box(image, 0, 0, FRAME_W, FRAME_H, 9, "#0a0c12")
    box(image, 1.25, 1.25, FRAME_W - 2.5, FRAME_H - 2.5, 8, "#3a435a")
    inside = shade(image.size, "#1d2230", "#11141d")
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (2.25 * S, 2.25 * S, (FRAME_W - 2.25) * S - 1, (FRAME_H - 2.25) * S - 1), radius=7 * S, fill=255)
    image.paste(inside, (0, 0), mask)
    text(image, x0 + 8, y0 + 11.5, "WYBIERZ GRĘ", heavy(12.5), "#ffffff", "ls")
    text(image, x0 + 168, y0 + 9, "online", plain(6), PALE, "rs")
    box(image, x0 + 9, y0 + 19, 14, 14, 4, "#2c3448")
    box(image, x0 + 12, y0 + 25, 8, 2, 0.5, "#ffffff")
    box(image, x0 + 15, y0 + 22, 2, 8, 0.5, "#ffffff")
    box(image, x0 + 153, y0 + 19, 14, 14, 4, "#e5384f")
    draw = ImageDraw.Draw(image)
    for a, b in (((157, 23), (163, 29)), ((163, 23), (157, 29))):
        draw.line([((x0 + x) * S, (y0 + y) * S) for x, y in (a, b)], fill="#ffffff", width=round(1.9 * S))
    return glyph(image)


def tab(words, width, size, on):
    image = canvas(width, 18)
    box(image, 1, 1.5, width - 2, 15, 5, "#ffffff" if on else "#2a3144")
    text(image, width / 2, 9.2, words, plain(size), "#11141d" if on else "#c6cee0")
    return glyph(image)


def arrow(up, on):
    image = canvas(18, 18)
    box(image, 1, 1.5, 16, 15, 5, "#1fbf50" if on else "#1c2231")
    tip, foot = (6, 12) if up else (12, 6)
    ImageDraw.Draw(image).polygon(
        [(9 * S, tip * S), (4.5 * S, foot * S), (13.5 * S, foot * S)], fill="#ffffff" if on else "#4a536a")
    return glyph(image)


def person(image, x, y, size, colour):
    draw = ImageDraw.Draw(image)
    u = size / 10 * S
    x, y = x * S, y * S
    draw.ellipse((x + 2.6 * u, y + 0.4 * u, x + 7.4 * u, y + 5.2 * u), fill=colour)
    draw.pieslice((x + 0.8 * u, y + 5.8 * u, x + 9.2 * u, y + 14.2 * u), 180, 360, fill=colour)


def pill(digits):
    w = 12 + 4 * digits
    image = canvas(w, 8)
    box(image, 0, 0, w, 8, 4, (5, 8, 14, 205))
    person(image, 2.7, 1.4, 5, "#5dff8f")
    return glyph(image)


def ring(on):
    image = canvas(18, 18)
    box(image, 0.5, 0.5, 17, 17, 4, GREEN if on else "#4a536a")
    box(image, 1.5, 1.5, 15, 15, 3.2, "#1a1f2c")
    return glyph(image)


def building():
    image = canvas(54, 10)
    box(image, 6, 0, 42, 10, 3, "#ffc933")
    text(image, 27, 5.2, "W BUDOWIE", plain(5.6), "#2b1d00")
    return glyph(image)


def words(width, lines):
    """Small text next to the friends, one or two lines in a slot's height."""
    image = canvas(width, 18)
    for (line, colour), y in zip(lines, (9,) if len(lines) == 1 else (5.6, 12.6)):
        text(image, 0, y, line, plain(5.6), colour, "lm")
    return glyph(image)


def more():
    image = canvas(18, 18)
    box(image, 2, 2, 14, 14, 4, "#2c3448")
    for x in (5.5, 9, 12.5):
        box(image, x - 1, 8, 2, 2, 1, "#ffffff")
    return glyph(image)


def dot():
    image = canvas(5, 8)
    ImageDraw.Draw(image).ellipse((0.8 * S, 0.2 * S, 4.2 * S, 3.6 * S), fill=GREEN)
    return glyph(image)


def digit(n, size, colour, base=None):
    image = canvas(4, 8)
    text(image, 2, base or 4 + size * 0.35, n, plain(size), colour, "ms")
    return glyph(image)


def split(image, columns, rows):
    w, h = image.width // columns, image.height // rows
    return [(row, image.crop((c * w, row * h, (c + 1) * w, (row + 1) * h))) for row in range(rows) for c in range(columns)]


def glyphs():
    """(character, file, top in the window, texture) of everything in the font."""
    out = []
    put = lambda code, name, top, image: out.append((chr(code), name, top, image))
    for i, (row, part) in enumerate(split(frame(), 4, 4)):
        put(0xE000 + i, f"ramka_{i}", TOP + row * FRAME_H // 4, part)
    for i, name in enumerate(("Popularne", "Polecane", "Wszystkie")):
        for on in (0, 1):
            put(0xE010 + 2 * i + on, f"zakladka_{i}_{on}", TAB_ROW, tab(name, 54, 7.2, on))
            put(0xE016 + 2 * i + on, f"zakladka_mala_{i}_{on}", TAB_ROW, tab(name, 36, 5.5, on))
    for i, (up, on) in enumerate(((1, 1), (1, 0), (0, 1), (0, 0))):
        put(0xE01C + i, f"strzalka_{'gora' if up else 'dol'}_{on}", TAB_ROW, arrow(up, on))
    put(0xE020, "znajomy_online", 17, ring(True))
    put(0xE021, "znajomy_offline", 17, ring(False))
    put(0xE022, "znajomi_wiecej", 17, more())
    put(0xE023, "znajomi_brak", 17, words(60, [("Dodaj znajomych", "#ffffff"), ("i grajcie razem", PALE)]))
    put(0xE024, "znajomi_graja", 17, words(36, [("znajomych", "#ffffff"), ("gra teraz", PALE)]))
    put(0xE025, "znajomy_gra", 17, words(36, [("znajomy", "#ffffff"), ("gra teraz", PALE)]))
    for bottom, row in enumerate((TOP_ROW, BOTTOM_ROW)):
        for n in (1, 2, 3):
            put(0xE026 + 3 * bottom + n - 1, f"licznik_{n}", row + 3, pill(n))
        put(0xE02C + bottom, "w_budowie", row + 15, building())
    put(0xE02E, "strona_kreska", TAB_ROW + 5, digit("/", 6, PALE))
    put(0xE02F, "online", HEADER, dot())
    for n in range(10):
        put(0xE030 + n, f"cyfra_{n}", TOP_ROW + 3, digit(str(n), 5.6, "#ffffff"))
        put(0xE040 + n, f"cyfra_{n}", BOTTOM_ROW + 3, digit(str(n), 5.6, "#ffffff"))
        put(0xE050 + n, f"cyfra_online_{n}", HEADER, digit(str(n), 6, PALE, 9 - HEADER))
        put(0xE060 + n, f"cyfra_strona_{n}", TAB_ROW + 5, digit(str(n), 6, PALE))
        put(0xE070 + n, f"cyfra_{n}", 17 + 2, digit(str(n), 5.6, "#ffffff"))
    for k, key in enumerate(KEYS):
        code = 0xE100 + 16 * k
        for shape, columns, row in (("top", 1, TOP_ROW), ("bottom", 1, BOTTOM_ROW), ("wide", 2, BOTTOM_ROW),
                                    ("narrow", 2, BOTTOM_ROW)):
            half = SHAPES[shape][1] // 2
            for i, (line, part) in enumerate(split(poster(key, shape), columns, 2)):
                put(code, f"{key.lower()}_{shape}_{i}", row + line * half, part)
                code += 1
    return out


def build(g):
    """Writes the textures and the font; {g} is the module generator.py."""
    folder = HERE / "pack/assets/mchosting/textures/font/menu"
    for old in folder.glob("*.png"):
        old.unlink()
    providers, saved = [], set()
    for char, name, top, image in glyphs():
        assert max(image.size) <= 256, (name, image.size)
        if name not in saved:
            saved.add(name)
            g.save(image, "textures", "font", "menu", name + ".png")
        assert g.ascent_for(top) <= image.height // HI, name
        providers.append({"type": "bitmap", "file": f"mchosting:font/menu/{name}.png", "height": image.height // HI,
                          "ascent": g.ascent_for(top), "chars": [char]})
    # Moving the pen: U+F801.. go left 1, 2, 4 ... 256 pixels, U+F811.. go right.
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    g.write_json({"providers": providers}, "font", "menu.json")


def preview(path):
    sheet = Image.new("RGBA", ((54 + 54 + 90 + 72 + 20) * HI, len(KEYS) * 80 * HI), "#11141d")
    for row, key in enumerate(KEYS):
        x = 0
        for shape in SHAPES:
            image = poster(key, shape)
            sheet.alpha_composite(image, (x, row * 80 * HI))
            x += image.width + 5 * HI
    sheet.convert("RGB").save(path)


if __name__ == "__main__":
    sys.path.insert(0, str(HERE))
    if sys.argv[1:2] == ["preview"]:
        preview(sys.argv[2])
    else:
        import generator

        build(generator)
