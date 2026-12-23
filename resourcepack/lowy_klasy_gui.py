"""The window of the hunters' classes (Java: ClassesWindow, ClassesScreen).

Four cards, one for each HunterClass: its portrait on the left (a click there puts the class on), its name, the bonus of
the three levels and the button that sells the next one on the right. What changes is drawn over the painted window as
characters of the font mchosting:lowy_klasy. The style is that of legendy_gui_look.py, the people are in lowy_klasy_art.py.

    python3 resourcepack/lowy_klasy_gui.py                  writes the font
    python3 resourcepack/lowy_klasy_gui.py preview FILE     draws the window as players see it, in a few states
"""
import functools
import json
import os
import shutil
import sys

from PIL import Image, ImageDraw, ImageFilter

import legendy_gui as G
import legendy_gui_look as L
import legendy_gui_menu as M
import lowy_klasy_art as art

M.G = G  # for its digits

FONT = "lowy_klasy"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting")

# Characters: ClassesWindow has the same numbers. Those that both rows of cards need come twice, STRIDE apart.
TILES, LEVELS, NOTES, BALANCE = 0xE000, 0xE010, 0xE020, 0xE030
BUTTONS, STATES, WORN, PRICE, STRIDE = 0xE040, 0xE048, 0xE04C, 0xE050, 0x20

# In the order of HunterClass: name, what the bonus is for, the bonus of each level, the tone of the card.
CLASSES = (("bogacz", "Bogacz", "więcej monet", ("+15%", "+30%", "+50%"), ("#7A5620", "#FFD36B")),
           ("strzelec", "Strzelec", "więcej zasięgu", ("+30%", "+60%", "+100%"), ("#1F5488", "#86D0FF")),
           ("szczesciarz", "Szczęściarz", "więcej szczęścia", ("+30%", "+60%", "+100%"), ("#1F6B3A", "#8CF0A0")),
           ("kupiec", "Kupiec", "tańsze zakupy", ("−15%", "−30%", "−50%"), ("#5D3C8F", "#CE9DFF")))
NOTE_WORDS = (("Wybierz klasę", "nosisz jedną, a każda ma trzy poziomy"),
              ("Zmiana klasy: za darmo", "dziś możesz jeszcze raz, kliknij portret"),
              ("Klasa na dziś wybrana", "następna zmiana jutro, ulepszać możesz zawsze"))

CARD = (72, 36)     # GUI pixels, as all sizes here
PORTRAIT = 34
HALF = 36           # where the right side of a card begins
LEVELS_X, LEVELS_SIZE, LEVELS_TOP = 32, (39, 8), 15
BUTTON, BUTTON_TOP = (34, 11), 24
STATE, STATE_TOP = (30, 8), 26
NOTE_X, NOTE_TOP, NOTE, NOTE_PARTS = 26, 108, (144, 17), 3
VIOLET, VIOLET_EDGE = "#4B2C7D", "#A97BEE"
GREEN, GREY, AMBER, GOLD, BLUE = (("#1F7A4C", "#64E99B"), ("#28324C", "#4E5C7C"), ("#8A5A12", "#FFC95C"), ("#6B4A14", "#FFD36B"),
                                  ("#14607F", "#64D8FF"))
CLEAR = (0, 0, 0, 0)


def s(v):
    return L.s(v)


def card_xy(i):
    """The upper left corner of a card, that of its first slot."""
    return 7 + 90 * (i % 2), 35 + 36 * (i // 2)


def _plate(size, tone, radius=2.4):
    out = Image.new("RGBA", tuple(s(v) for v in size), CLEAR)
    L.panel(out, (0, 0, *size), tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], radius)
    return out


# ---- the cards -------------------------------------------------------------------------------------


@functools.cache
def portrait(i):
    """A hunter before the light of their class, as wide as the left side of the card."""
    name, _, _, _, (top, edge) = CLASSES[i]
    w, h = s(PORTRAIT), s(CARD[1] - 1.5)
    out = Image.new("RGBA", (w, h), CLEAR)
    small = Image.new("L", (w // 4, h // 4), 0)
    ImageDraw.Draw(small).ellipse((w * .03, h * .03, w * .22, h * .22), fill=210)
    light = Image.new("RGBA", (w, h), G.rgb(edge, 0))
    light.putalpha(small.filter(ImageFilter.GaussianBlur(w / 34)).resize((w, h), Image.BILINEAR))
    out.alpha_composite(light)
    d = ImageDraw.Draw(out)
    for x, y, r in ((.1, .13, 1.1), (.9, .3, .9), (.14, .5, .7)):
        L.spark(out, w * x / G.SCALE, h * y / G.SCALE, r, "#FFFFFF", 190)
    person = art.hunter(name)
    # The people are cut below the belt, so that their faces are as big as possible.
    k = h * 1.16 / person.height
    person = person.resize((round(person.width * k), round(person.height * k)), Image.LANCZOS)
    shift = {"strzelec": -.02}.get(name, 0)
    dark = Image.new("RGBA", person.size, G.rgb("#050A18"))
    dark.putalpha(person.getchannel("A").filter(ImageFilter.GaussianBlur(3)).point(lambda v: v * 150 // 255))
    at = (round((w - person.width) / 2 + shift * w), round(h * .025))
    L._over(out, dark, (at[0], at[1] + 4))
    L._over(out, person, at)
    fade = Image.new("RGBA", (w, h), G.rgb(L.mix(top, L.TILE_LOW, .75)))
    fade.putalpha(Image.linear_gradient("L").resize((w, h)).point(lambda v: max(0, v - 178) * 3))
    out.alpha_composite(fade)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=s(2.2), fill=255)
    cut = Image.new("RGBA", (w, h), CLEAR)
    cut.paste(out, (0, 0), mask)
    return cut


def card(image, i):
    _, name, words, _, tone = CLASSES[i]
    x, y = card_xy(i)
    L.panel(image, (x + .75, y + .75, x + CARD[0] + .25, y + CARD[1] + .25), tone[0], L.TILE_LOW, tone[1], 2.8)
    image.alpha_composite(portrait(i), (s(x + 1.25), s(y + 1.25)))
    middle = x + HALF + 17.6
    L.text(image, (middle, y + 6.4), name, L.fitting(name, 34, 6.6))
    L.text(image, (middle, y + 12.3), words, L.fitting(words, 34, 4.6), L.mix(tone[1], "#FFFFFF", .4))


def levels(i, level):
    """The bonus of the three levels; those the hunter has are lit, the one that works now is the brightest."""
    texts, (top, edge) = CLASSES[i][3], CLASSES[i][4]
    out = Image.new("RGBA", tuple(s(v) for v in LEVELS_SIZE), CLEAR)
    size = 4.3
    wide = [L.width_of(t.lstrip("+−"), size) for t in texts]
    room = (LEVELS_SIZE[0] - 2 * .8 - sum(wide)) / 3
    x = 0
    for k, words in enumerate(texts):
        w = wide[k] + room
        box = (x, .25, x + w, LEVELS_SIZE[1] - .25)
        if k + 1 == level:
            L.panel(out, box, L.mix(top, edge, .62), L.mix(top, edge, .3), "#FFFFFF", 1.8)
            colour = "#FFFFFF"
        elif k + 1 < level:
            L.panel(out, box, L.mix(top, edge, .3), top, L.mix(top, edge, .7), 1.8)
            colour = L.mix(edge, "#FFFFFF", .5)
        else:
            L.panel(out, box, "#141D36", "#101830", "#3C4869", 1.8)
            colour = "#8E9CC2"
        L.text(out, (x + w / 2, LEVELS_SIZE[1] / 2 + .2), words.lstrip("+−"), size, colour)
        x += w + .8
    return out


# ---- what changes ----------------------------------------------------------------------------------


def button_price(tone):
    """The price is written by the game, right before the coin."""
    out = _plate(BUTTON, tone)
    L.put(out, L.coin(), (26.6, 5.5), 8, 7.6, shadow=False)
    return out


def button_words(tone, words, colour=L.WHITE):
    out = _plate(BUTTON, tone)
    L.text(out, (BUTTON[0] / 2, BUTTON[1] / 2 + .3), words, L.fitting(words, BUTTON[0] - 4, 5.6), colour)
    return out


def state(tone, words, colour=L.WHITE, tick=False):
    """A label at the foot of a portrait."""
    out = _plate(STATE, tone, 2)
    left = STATE[0] / 2 + (2.6 if tick else 0)
    L.text(out, (left, STATE[1] / 2 + .25), words, 4.8, colour)
    if tick:
        x, y, r = left - L.width_of(words, 4.8) / 2 - 3.6, STATE[1] / 2, 1.9
        ImageDraw.Draw(out).line([(s(x + a * r), s(y + b * r)) for a, b in ((-1, .05), (-.3, .75), (1, -.7))], fill="#B9FFD6",
                                 width=s(1.1), joint="curve")
    return out


def worn_frame():
    """Around the card of the class that is worn."""
    w, h = s(CARD[0]), s(CARD[1])
    glow = Image.new("L", (w // 2, h // 2), 0)
    ImageDraw.Draw(glow).rounded_rectangle((3, 3, w // 2 - 4, h // 2 - 4), radius=s(1.4), outline=255, width=5)
    out = Image.new("RGBA", (w, h), G.rgb("#64E99B", 0))
    out.putalpha(glow.filter(ImageFilter.GaussianBlur(3)).resize((w, h), Image.BILINEAR).point(lambda v: v * 100 // 255))
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((s(.75), s(.75), w - 1, h - 1), radius=s(2.8), outline="#8CFFC0", width=4)
    return out


def note(i):
    """The bar at the bottom: whether the class can be changed today."""
    tone = (("#28324C", "#6D83B8"), BLUE, ("#35265A", VIOLET_EDGE))[i]
    words, under = NOTE_WORDS[i]
    out = Image.new("RGBA", tuple(s(v) for v in NOTE), CLEAR)
    L.panel(out, (0, 0, NOTE[0] - 1, NOTE[1]), tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.6)
    if i == 0:
        L.spark(out, 9.5, 8.5, 5.4, "#FFD36B", 255)
    else:
        L.put(out, L.clock(), (9.5, 8.5), 11.6, 11.6)
    L.text(out, (18.6, 5.9), words, 6, L.WHITE, "lm")
    L.text(out, (18.6, 12.6), under, L.fitting(under, NOTE[0] - 22, 4.6), L.mix(tone[1], "#FFFFFF", .5), "lm")
    return out


BUTTON_PICTURES = (lambda: button_price(GREEN), lambda: button_price(GREY), lambda: button_words(AMBER, "Na pewno?"),
                   lambda: button_words(GOLD, "Pełna moc", "#FFE9A8"))      # the order of ClassesWindow.Button
STATE_PICTURES = (lambda: state(GREEN, "Nosisz", tick=True), lambda: state(BLUE, "Załóż"),
                  lambda: state(GREY, "Jutro", "#B7C4E6"))                    # the order of ClassesWindow.State


# ---- the window ------------------------------------------------------------------------------------


@functools.cache
def _emblem():
    """The seller himself with a finger on his lips."""
    from npc.lowcy import paser
    piece = paser().whole(82)
    piece.boxes = [b for b in piece.boxes if b.at[1] > 17]
    picture = art.crop(art.drawn(piece, 520, -14, 3))
    return art.crop(picture.crop((round(picture.width * .1), 0, round(picture.width * .9), round(picture.height * .84))))


def _lantern(image, x, top, low):
    """Between the cards hangs a light."""
    d = ImageDraw.Draw(image)
    y = top
    while y < low - 1:
        d.rounded_rectangle((s(x - 1.1), s(y), s(x + 1.1), s(y + 3.6)), radius=s(1), outline="#5A5F86", width=3)
        d.line((s(x), s(y + 2.6), s(x), s(y + 5.4)), fill="#7C82AE", width=4)
        y += 4.6
    r = s(15)
    glow = Image.new("RGBA", (r // 2, r // 2), G.rgb("#B68CFF", 0))
    ImageDraw.Draw(glow).ellipse((r * .13, r * .13, r * .37, r * .37), fill=G.rgb("#B68CFF", 190))
    glow = glow.filter(ImageFilter.GaussianBlur(r / 16)).resize((2 * r, 2 * r), Image.BILINEAR)
    part = Image.new("RGBA", image.size, CLEAR)
    L._over(part, glow, (s(x) - r, s(low + 7) - r))
    # The light stays between the cards.
    keep = part.crop((s(80.2), 0, s(96.2), image.height))
    image.alpha_composite(keep, (s(80.2), 0))
    for box, colour in (((x - 3, low, x + 3, low + 2), "#3E4264"), ((x - 4.4, low + 2, x + 4.4, low + 3.6), "#5A5F86"),
                        ((x - 3.6, low + 3.6, x + 3.6, low + 11), "#8D5BE8"), ((x - 2.2, low + 4.6, x + 2.2, low + 10), "#D9BEFF"),
                        ((x - 1, low + 5.8, x + 1, low + 9), "#FFFFFF"), ((x - 4.4, low + 11, x + 4.4, low + 12.8), "#5A5F86"),
                        ((x - 2.4, low + 12.8, x + 2.4, low + 14), "#3E4264")):
        d.rectangle(tuple(s(v) for v in box), fill=colour)
    for px in (x - 3.7, x + 3.1):
        d.rectangle((s(px), s(low + 3.6), s(px + .6), s(low + 11)), fill="#3E4264")


def window():
    image = L.window()
    L.panel(image, (4, 4, G.W - 4, 33), L.mix(L.HEAD, VIOLET, .75), L.mix(L.HEAD_LOW, VIOLET, .35), VIOLET_EDGE, 3.4)
    for x, y, r in ((30, 9, 1.2), (103, 12, 1.3), (163, 11, 1.4), (150, 15, .8)):
        L.spark(image, x, y, r, "#D9BEFF", 220)
    L.put(image, _emblem(), (17.4, 18.2), 24, 27, glow="#A97BEE", inside=(4.6, 4.6, 40, 32.4))
    L.text(image, (32, 13), "Klasy łowców", 9.2, L.WHITE, "lm")
    L.spaced(image, (32.4, 26.6), "NOSISZ JEDNĄ NARAZ", 4, "#D9BEFF", .6)
    L.panel(image, (106, 20.2, 169, 31), L.PILL, L.PILL, "#7C5CB4", 2)
    L.put(image, L.coin(), (163, 25.6), 8.6, 8.2, shadow=False)
    _lantern(image, 88.2, 35.5, 68)
    for i in range(len(CLASSES)):
        card(image, i)
    return image


# ---- the font --------------------------------------------------------------------------------------


def _finished(image):
    """The game measures a character to its last column with something in it."""
    r, g, b, a = image.getpixel((image.width - 1, image.height - 1))
    image.putpixel((image.width - 1, image.height - 1), (r, g, b, max(a, 2)))
    return image


def build():
    folder = os.path.join(ROOT, "textures", "font", FONT)
    shutil.rmtree(folder, ignore_errors=True)
    os.makedirs(folder)
    providers, written = [], set()

    def glyph(char, name, image, top, chars=None):
        """A picture whose top is ``top`` GUI pixels under that of the window."""
        assert max(image.size) <= G.MAX_GLYPH or chars, (name, image.size)
        height = image.height // G.SCALE
        assert height * G.SCALE == image.height, (name, image.size)
        if name not in written:
            # Digits keep their own width, or the nine would push all that follows.
            (image if chars else _finished(image)).save(os.path.join(folder, name + ".png"))
            written.add(name)
        providers.append({"type": "bitmap", "file": f"mchosting:font/{FONT}/{name}.png", "height": height,
                          "ascent": 13 - top, "chars": [chars or chr(char)]})

    painted = window()
    y = 0
    for row, height in enumerate((56, 55, 56, 55)):
        for column in range(4):
            tile = painted.crop((s(44 * column), s(y), s(44 * column + 44), s(y + height)))
            glyph(TILES + 4 * row + column, f"okno_{row}{column}", tile, y)
        y += height
    for i, (name, *_) in enumerate(CLASSES):
        for level in range(4):
            glyph(LEVELS + 4 * i + level, f"{name}_{level}", levels(i, level), card_xy(i)[1] + LEVELS_TOP)
    for i in range(len(NOTE_WORDS)):
        whole, part = note(i), s(NOTE[0] // NOTE_PARTS)     # wider than a character can be
        for k in range(NOTE_PARTS):
            glyph(NOTES + NOTE_PARTS * i + k, f"pasek_{i}{k}", whole.crop((part * k, 0, part * (k + 1), whole.height)), NOTE_TOP)
    digits = M.number_strip(6, 8, M.DIGIT_CAP, M.DIGIT_ADVANCE).crop((0, 0, s(60), s(8)))
    assert M.CHARSET.startswith("0123456789")

    def numbers(first, top):
        glyph(first, "cyfry", digits, top, "".join(chr(first + i) for i in range(10)))

    numbers(BALANCE, 22)
    frame = worn_frame()
    for row in range(2):
        top, first = card_xy(2 * row)[1], STRIDE * row
        for i, paint in enumerate(BUTTON_PICTURES):
            glyph(BUTTONS + first + i, f"przycisk_{i}", paint(), top + BUTTON_TOP)
        for i, paint in enumerate(STATE_PICTURES):
            glyph(STATES + first + i, f"stan_{i}", paint(), top + STATE_TOP)
        for half in range(2):
            glyph(WORN + first + half, f"noszona_{half}", frame.crop((s(36 * half), 0, s(36 * half + 36), frame.height)), top)
        numbers(PRICE + first, top + BUTTON_TOP + 2)
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    with open(os.path.join(ROOT, "font", FONT + ".json"), "w", encoding="utf-8") as f:
        json.dump({"providers": providers}, f, indent=2, ensure_ascii=False)
        f.write("\n")


# ---- the preview -----------------------------------------------------------------------------------


def shown(cards, note_of, mcoins, back=True):
    """The window as the game draws it. cards: (level, button, price, state or None) for every class."""
    image = window()
    for i, (level, button, price, state_of) in enumerate(cards):
        x, y = card_xy(i)
        image.alpha_composite(levels(i, level), (s(x + LEVELS_X), s(y + LEVELS_TOP)))
        image.alpha_composite(BUTTON_PICTURES[button](), (s(x + HALF), s(y + BUTTON_TOP)))
        if button < 2:
            M._write(image, str(price), x + HALF + 21, y + BUTTON_TOP + 2, ("#FFFFFF", "#FF7C86")[button], "right", M.DIGIT_ADVANCE,
                     M.DIGIT_CAP)
        if state_of == 0:
            image.alpha_composite(worn_frame(), (s(x), s(y)))
        if state_of is not None:
            image.alpha_composite(STATE_PICTURES[state_of](), (s(x + 3), s(y + STATE_TOP)))
    M._write(image, f"{mcoins:,}".replace(",", " "), 156, 22, "#F6C453", "right", M.DIGIT_ADVANCE, M.DIGIT_CAP)
    image.alpha_composite(note(note_of), (s(NOTE_X), s(NOTE_TOP)))
    if back:
        door = Image.open(os.path.join(ROOT, "textures", "item", "gui", "back.png")).convert("RGBA")
        image.alpha_composite(door.resize((s(16), s(16)), Image.LANCZOS), (s(8), s(108)))
    return image


def preview(path):
    windows = [shown(((0, 0, 100, None), (0, 0, 100, None), (0, 2, 100, None), (0, 0, 100, None)), 0, 250),
               shown(((2, 1, 900, 0), (0, 0, 100, None), (1, 0, 300, 2), (3, 3, 0, 2)), 2, 640),
               shown(((1, 0, 300, 1), (3, 3, 0, 0), (0, 1, 100, None), (0, 1, 100, None)), 1, 1234567),
               shown(((3, 3, 0, 1), (3, 3, 0, 1), (3, 3, 0, 0), (2, 1, 900, 1)), 1, 25)]
    gap = 24
    sheet = Image.new("RGB", (2 * windows[0].width + 3 * gap, 2 * s(130) + 3 * gap), "#2b3a2f")
    for i, image in enumerate(windows):
        part = image.crop((0, 0, image.width, s(130)))
        sheet.paste(part, (gap + i % 2 * (image.width + gap), gap + i // 2 * (s(130) + gap)), part)
    sheet.save(path)


if __name__ == "__main__":
    if sys.argv[1:2] == ["preview"]:
        preview(sys.argv[2])
    else:
        build()
