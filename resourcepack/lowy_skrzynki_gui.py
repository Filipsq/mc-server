"""The window "Skrzynie" of Łowcy (Java: CratesWindow, CratesScreen).

Three tabs with the crates, a tile for every reward of the open one with its chance, and buttons that open one, five or
ten at once and buy the missing keys. The rewards and prices come from the crate file, so the game writes them: every line
of the window has a font of its own, mchosting:lowy_skrzynie/<line>, with all letters at the height of that line. The
painted things are characters of mchosting:lowy_skrzynie/okno.

A letter's cell is wider than the letter, and the game steps over whole cells. How wide the letters really are, in quarters
of a GUI pixel, is in lowy/src/main/resources/skrzynie/litery.txt, and the characters of the font odstepy move the pen by
so many quarters.

    python3 resourcepack/lowy_skrzynki_gui.py                  writes the fonts and the list of widths
    python3 resourcepack/lowy_skrzynki_gui.py preview FILE     draws the window as players see it, in a few states
"""
import functools
import json
import os
import shutil
import sys

from PIL import Image, ImageDraw

import legendy_gui as G
import legendy_gui_look as L
import legendy_gui_menu as M
import legendy_scena
import lowy_skrzynki_art as art
import render3d

M.G = G  # for its digits

FONT = "lowy_skrzynie"
ROOT = art.ROOT
RESOURCES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lowy", "src", "main", "resources", "skrzynie")

# Characters of the font okno: CratesWindow has the same numbers.
TILES, PLATES, BUTTONS, KEYS, COINS, BALANCE = 0xE000, 0xE040, 0xE090, 0xE0A0, 0xE0A8, 0xE0B0
# The font odstepy: this character moves the pen by nothing, the next one by a quarter of a pixel, up to MOVES.
MOVE, MOVES = 0xF000, 640

CRATES = tuple(art.CRATES)
NAMES = {"drewniana": "Drewniana", "zlota": "Złota", "diamentowa": "Diamentowa"}
COUNTS = (1, 5, 10)

# GUI pixels, as all sizes here.
TILE, TILE_X, TILE_Y = (54, 18), 7, 35
BUTTON_X, BUTTON_WIDE, BUTTON_Y = (25, 61, 115), (36, 54, 54), 107
GREEN, GREY, AMBER = ("#1F7A4C", "#64E99B"), ("#28324C", "#4E5C7C"), ("#8A5A12", "#FFC95C")

# Lines of the window: the size of the letters and where their middle is.
SIZES = {"nazwa": 4.15, "czas": 3.9, "szansa": 4.9, "zakladka": 4.4, "przycisk": 6.0}
LINES = {**{f"nazwa{row}": ("nazwa", TILE_Y + 18 * row + 5.8) for row in range(4)},
         **{f"czas{row}": ("czas", TILE_Y + 18 * row + 12.5) for row in range(4)},
         **{f"szansa{row}": ("szansa", TILE_Y + 18 * row + 12.3) for row in range(4)},
         "zakladka": ("zakladka", 29.4), "przycisk": ("przycisk", BUTTON_Y + 12.5)}
CELL = (10, 10)     # the cell of a letter


def s(v):
    return L.s(v)


# ---- the painted things ----------------------------------------------------------------------------


def _shown(models, yaw, pitch):
    faces = []
    for model in models:
        faces += render3d.faces_of(render3d.load_model("mchosting:item/lowy/" + model))
    picture = art._lighter(render3d.render(faces, 420, yaw, pitch)[0], 1.2, 14)
    return picture.crop(picture.getbbox())


@functools.cache
def chest(crate):
    return _shown([f"skrzynia/{crate}_{part}" for part in ("korpus", "wieko")], 205, 22)


@functools.cache
def key(crate):
    picture = _shown([f"karty/klucz_{crate}"], 62, 14).rotate(38, Image.BICUBIC, expand=True)
    return picture.crop(picture.getbbox())


def window(crate):
    image = L.window()
    top, edge = art.CRATES[crate]
    L.panel(image, (4, 3.4, G.W - 4, 33.6), L.mix(L.HEAD, top, .55), L.mix(L.HEAD_LOW, top, .25), L.mix(L.HEAD_EDGE, edge, .45), 3)
    L.text(image, (9, 10.8), "Skrzynie", 8.4, L.WHITE, "lm")
    for x, y, r in ((58, 8, 1.1), (66, 13, .8), (96, 7.6, .9)):
        L.spark(image, x, y, r, edge, 220)
    L.panel(image, (106, 5.6, 169, 16), L.PILL, L.PILL, L.PILL_EDGE, 2)
    L.put(image, L.coin(), (163.4, 10.8), 8.2, 7.8, shadow=False)
    for i, name in enumerate(CRATES):
        x, on = 7 + 54 * i, name == crate
        top, edge = art.CRATES[name]
        if on:
            L.panel(image, (x + .75, 17.6, x + 53.25, 34.6), L.mix(top, edge, .34), top, L.mix(edge, "#FFFFFF", .35), 2.4, .8)
        else:
            L.panel(image, (x + .75, 17.6, x + 53.25, 33.4), L.mix(top, L.TILE_LOW, .5), L.mix(top, L.TILE_LOW, .75),
                    L.mix(edge, L.TILE_LOW, .55), 2.4)
        L.put(image, chest(name), (x + 10, 25.8), 15, 13.6)
        L.text(image, (x + 19.6, 22.6), NAMES[name], L.fitting(NAMES[name], 32, 5.4), L.WHITE if on else "#B7C4E6", "lm")
    for i in range(12):
        x, y = TILE_X + TILE[0] * (i % 3), TILE_Y + TILE[1] * (i // 3)
        L.panel(image, (x + .75, y + .75, x + 53.25, y + 17.25), "#0E1730", "#0C142A", "#1C2947", 2.2)
    return image


def plate(kind, rank):
    """A tile of a reward; the game writes on it."""
    out = Image.new("RGBA", (s(TILE[0]), s(TILE[1])), (0, 0, 0, 0))
    top, edge, light, _ = art.RANKS[rank]
    L.panel(out, (.75, .75, 53.25, 17.25), L.mix(top, edge, .04), L.mix(top, L.TILE_LOW, .62), edge, 2.2)
    L.put(out, art.icon(kind, 420), (8.8, 9), 13.2, 13.8, glow=light, inside=(1.3, 1.3, 19, 16.7))
    return out


def button(count, state):
    """state, as CratesWindow.Button: it can be paid, there are not enough mcoins, buy it for sure?"""
    wide = BUTTON_WIDE[COUNTS.index(count)]
    out = Image.new("RGBA", (s(wide), s(18)), (0, 0, 0, 0))
    top, edge = (GREEN, GREY, AMBER)[state]
    L.panel(out, (.75, .75, wide - .75, 17.25), L.mix(top, edge, .08), L.mix(top, L.TILE_LOW, .35), edge, 2.6)
    title = "Na pewno?" if state == 2 else f"Otwórz ×{count}"
    L.text(out, (wide / 2, 5.7), title, L.fitting(title, wide - 4, 5.4), "#A9B6D6" if state == 1 else L.WHITE)
    if state == 2:
        L.text(out, (wide / 2, 12.6), "Kliknij jeszcze raz", L.fitting("Kliknij jeszcze raz", wide - 4, 4.4), "#FFE9A8")
    return out


def small(picture, size):
    out = Image.new("RGBA", (s(size[0]), s(size[1])), (0, 0, 0, 0))
    L.put(out, picture, (size[0] / 2, size[1] / 2), size[0], size[1], shadow=False)
    return out


# ---- the letters -----------------------------------------------------------------------------------


def widths(size):
    return {c: round(L.width_of(c, size) * G.SCALE) for c in legendy_scena.LETTERS}


def letters(size):
    """All letters in cells of the same size; each stands 1 pixel from the left of its cell."""
    chars, across = legendy_scena.LETTERS, 16
    w, h = s(CELL[0]), s(CELL[1])
    out = Image.new("RGBA", (across * w, -(-len(chars) // across) * h), (0, 0, 0, 0))
    for i, c in enumerate(chars):
        cell = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        if c != " ":
            L.text(cell, (1, CELL[1] / 2), c, size, "#FFFFFF", "lm")
        assert not cell.getchannel("A").crop((w - 1, 0, w, h)).getbbox(), c
        cell.putpixel((w - 1, 0), (255, 255, 255, 1))       # the game measures a letter up to its last column
        out.paste(cell, (i % across * w, i // across * h))
    return out, [chars[i:i + across].ljust(across, "\0") for i in range(0, len(chars), across)]


# ---- the files -------------------------------------------------------------------------------------


def build():
    folder = os.path.join(ROOT, "textures", "font", FONT)
    for old in (folder, os.path.join(ROOT, "font", FONT)):
        shutil.rmtree(old, ignore_errors=True)
        os.makedirs(old)
    written = set()

    def save(name, image):
        if name not in written:
            image.save(os.path.join(folder, name + ".png"), optimize=True)
            written.add(name)

    def font(name, providers):
        with open(os.path.join(ROOT, "font", FONT, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"providers": providers}, f, ensure_ascii=False, separators=(",", ":"))
            f.write("\n")

    moves = {"type": "reference", "id": f"mchosting:{FONT}/odstepy"}
    font("odstepy", [{"type": "space", "advances": {chr(MOVE + i): i / 4 for i in range(-MOVES, MOVES + 1)}}])

    providers = [moves]

    def glyph(char, name, image, top, chars=None):
        """A picture whose top is ``top`` GUI pixels under that of the window."""
        assert max(image.size) <= G.MAX_GLYPH or chars, (name, image.size)
        height = image.height // G.SCALE
        assert height * G.SCALE == image.height and image.width % G.SCALE == 0, (name, image.size)
        if not chars and image.getchannel("A").getpixel((image.width - 1, image.height - 1)) == 0:
            image.putpixel((image.width - 1, image.height - 1), (0, 0, 0, 1))
        save(name, image)
        providers.append({"type": "bitmap", "file": f"mchosting:font/{FONT}/{name}.png", "height": height,
                          "ascent": 13 - top, "chars": [chars or chr(char)]})

    for i, crate in enumerate(CRATES):
        painted, y = window(crate), 0
        for row, height in enumerate((56, 55, 56, 55)):
            for column in range(4):
                tile = painted.crop((s(44 * column), s(y), s(44 * column + 44), s(y + height)))
                # What the tabs do not change is the same in all three windows.
                name = f"okno_{row}{column}" if row > 1 else f"okno_{crate}_{row}{column}"
                glyph(TILES + 16 * i + 4 * row + column, name, tile, y)
            y += height
    for row in range(4):
        for i, kind in enumerate(art.KINDS):
            for j, rank in enumerate(art.RANKS):
                glyph(PLATES + 20 * row + 4 * i + j, f"{kind}_{rank}", plate(kind, rank), TILE_Y + 18 * row)
    for i, count in enumerate(COUNTS):
        for state in range(3):
            glyph(BUTTONS + 3 * i + state, f"przycisk_{count}_{state}", button(count, state), BUTTON_Y)
    for i, crate in enumerate(CRATES):      # on a tab and on a button
        glyph(KEYS + i, "klucz_" + crate, small(key(crate), (8, 7)), 26)
        glyph(KEYS + 3 + i, "klucz_" + crate, small(key(crate), (8, 7)), BUTTON_Y + 9)
    glyph(COINS, "moneta_mala", small(L.coin(), (6, 6)), 26)
    glyph(COINS + 1, "moneta", small(L.coin(), (7, 7)), BUTTON_Y + 9)
    digits = M.number_strip(6, 8, M.DIGIT_CAP, M.DIGIT_ADVANCE).crop((0, 0, s(60), s(8)))
    glyph(BALANCE, "cyfry", digits, 7, "".join(chr(BALANCE + i) for i in range(10)))
    font("okno", providers)

    os.makedirs(RESOURCES, exist_ok=True)
    with open(os.path.join(RESOURCES, "litery.txt"), "w", encoding="utf-8") as f:
        f.write("# Written by resourcepack/lowy_skrzynki_gui.py: the widths of letters in quarters of a pixel, for every size.\n")
        for name, size in SIZES.items():
            f.write(name + " " + " ".join(f"{ord(c):x} {w}" for c, w in widths(size).items()) + "\n")
    rows = {}
    for name, size in SIZES.items():
        image, rows[name] = letters(size)
        save(name, image)
    for line, (size, middle) in LINES.items():
        font(line, [moves, {"type": "bitmap", "file": f"mchosting:font/{FONT}/{size}.png", "height": CELL[1],
                            "ascent": round(13 - middle + CELL[1] / 2), "chars": rows[size]}])


# ---- the preview: from the files, as the game does it ----------------------------------------------


def drawn(title):
    """Draws a window from what CratesWindow writes: a list of (font, colour, text)."""
    fonts = {}

    def load(name):
        if name not in fonts:
            glyphs, spaces = {}, {}
            with open(os.path.join(ROOT, "font", FONT, name + ".json"), encoding="utf-8") as f:
                for p in json.load(f)["providers"]:
                    if p["type"] == "reference":
                        spaces.update(load(p["id"].split("/")[-1])[1])
                    elif p["type"] == "space":
                        spaces.update(p["advances"])
                    else:
                        sheet = Image.open(os.path.join(ROOT, "textures", p["file"].split(":")[1])).convert("RGBA")
                        w, h = sheet.width // len(p["chars"][0]), sheet.height // len(p["chars"])
                        for y, line in enumerate(p["chars"]):
                            for x, c in enumerate(line):
                                if c != "\0":
                                    glyphs[c] = (sheet, (x * w, y * h, x * w + w, y * h + h), p["height"], p["ascent"])
            fonts[name] = glyphs, spaces
        return fonts[name]

    image = Image.new("RGBA", (s(G.W), s(G.H)), (0, 0, 0, 0))
    pen = 8.0
    for name, colour, text in title:
        glyphs, spaces = load(name)
        for c in text:
            if c in spaces:
                pen += spaces[c]
                continue
            sheet, box, height, ascent = glyphs[c]
            cell = sheet.crop(box)
            wide = cell.getchannel("A").getbbox()[2]
            k = height / cell.height
            if colour != 0xFFFFFF:
                bands = cell.split()
                cell = Image.merge("RGBA", [b.point(lambda v, m=(colour >> n) & 255: v * m // 255) for b, n in
                                            zip(bands, (16, 8, 0))] + [bands[3]])
            L._over(image, cell, (round(pen * G.SCALE), s(13 - ascent)))
            pen += int(.5 + wide * k) + 1
    return image


def preview(path, titles):
    """titles: a file with a window in every line: the pieces of CratesWindow as font|colour|text, parted by \\x01."""
    with open(titles, encoding="utf-8") as f:
        windows = [drawn([(p[0], int(p[1], 16), p[2]) for p in (piece.split("|") for piece in line.rstrip("\n").split("\x01"))])
                   for line in f if line.strip()]
    door = Image.open(os.path.join(ROOT, "textures", "item", "gui", "back.png")).convert("RGBA").resize((s(16), s(16)), Image.LANCZOS)
    gap, h = 24, s(130)
    sheet = Image.new("RGB", (2 * windows[0].width + 3 * gap, -(-len(windows) // 2) * (h + gap) + gap), "#2b3a2f")
    for i, image in enumerate(windows):
        image.alpha_composite(door, (s(8), s(108)))
        part = image.crop((0, 0, image.width, h))
        sheet.paste(part, (gap + i % 2 * (image.width + gap), gap + i // 2 * (h + gap)), part)
    sheet.save(path)


if __name__ == "__main__":
    if sys.argv[1:2] == ["preview"]:
        preview(*sys.argv[2:4])
    else:
        build()
