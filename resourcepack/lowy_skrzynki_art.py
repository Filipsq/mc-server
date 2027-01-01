"""Cards of the crates in Łowcy (Java: CrateScene, CrateBoard, CrateScript): what a player sees over a crate they look at
and in the show of opening one.

A card has a picture for every kind of reward and every CrateRank; what is written on it comes from the crate file, so the
game writes it over the card in the fonts mchosting:lowy_karty/*. There are also the back of the cards and a key for every
crate, the plate of the board, a pointer, and flat lights.

Everything flat leans back by LEAN degrees in its model and the game turns it upright again: a surface is lit by where its
model looks, and leaning like that it is as bright from every side of the world.

    python3 resourcepack/lowy_skrzynki_art.py                   writes the pack files
    python3 resourcepack/lowy_skrzynki_art.py preview FILE      draws the cards side by side
"""
import functools
import json
import math
import os
import random
import shutil
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

import legendy_armor_kit as kit
import legendy_gui as G
import legendy_gui_look as L
import legendy_scena
import lowy_klasy_art as people
import render3d
from legendy_armor_kit import Piece, _forged, turned
from npc.body import rod, v

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting")
FOLDER = ("item", "lowy", "karty")
LEAN = 50           # CratePose has the same number

# In the order of CrateRank: top of a card, its edge, its light, rays behind the sign.
RANKS = {"zwykla": ("#3E5480", "#A9C2F2", "#C9DCFF", 0), "rzadka": ("#0E6FA8", "#5FE0FF", "#A6F2FF", 10),
         "epicka": ("#6A2FB4", "#D08CFF", "#F0CCFF", 12), "legendarna": ("#B4610C", "#FFD04A", "#FFF1B0", 16)}
# The three crates: top and edge of the backs of their cards.
CRATES = {"drewniana": ("#7A4A22", "#E0A060"), "zlota": ("#8A2A24", "#FFC83C"), "diamentowa": ("#15507E", "#64F0FF")}
KEYS = {"drewniana": ("#C9D2E4", "#7C879E", "#E0A060"), "zlota": ("#FFD23C", "#B07C12", "#FF4040"),
        "diamentowa": ("#7CF4FF", "#2AA0C8", "#C070FF")}
CARD = (240, 336)   # a card is as wide as 10 and as high as 14 of 16 parts of its model
OVER = 2            # drawn that many times larger first
DARK = "#0A0F22"

kit.STILL["chick_g"] = (_forged("b6ee7c", "8cce54", "e2ffb0"), .12)
kit.STILL["leafy"] = (_forged("52b83e", "358a2c", "8ee86a"), .16)
kit.STILL["sun"] = (_forged("ffe27a", "ffc23c", "fff8d0"), .10)


# ---- the signs of the rewards ----------------------------------------------------------------------


def _coin(p, at, r, m=None, thick=.42):
    m, at = np.eye(3) if m is None else m, np.array(at, float)
    flat = m @ turned(90, 0, 0)
    p.round("goldy", at, r, r * thick, flat).round("goldy_d", at, r * .76, r * thick + .5, flat)
    p.box("goldy", at, (r * .36, r * .92, r * thick + 1.2), m)


def _clover(p, at, r):
    """Four leaves, each a heart that points to the middle."""
    a = turned(0, 0, 8)
    rod(p, "leafy_d", at, at + a @ v(.42 * r, -1.55 * r, 0), .24 * r)
    for turn in (0, 90, 180, 270):
        t = a @ turned(0, 0, turn)
        c = at + t @ v(.52 * r, .52 * r, 0)
        p.box("leafy", c, (.92 * r, .74 * r, .30 * r), t).box("leafy", c, (.74 * r, .92 * r, .32 * r), t)
        p.box("chick_g", at + t @ v(.5 * r, .5 * r, -.17 * r), (.13 * r, .8 * r, .1 * r), t @ turned(0, 0, -45))
    p.box("chick_g", at + (0, 0, -.18 * r), (.3 * r, .3 * r, .12 * r), a)


def monety():
    p = Piece()
    for i, (x, z, a) in enumerate(((0, 0, 0), (.5, .3, 20), (-.4, 0, 50))):
        p.round("goldy", (x - 4.6, 1.2 + 2.5 * i, z + 1.6), 4.2, 2, (0, a, 0))
        p.round("goldy_d", (x - 4.6, 2.35 + 2.5 * i, z + 1.6), 3.9, .5, (0, a, 0))
    _coin(p, (2.4, 7.2, -2.4), 6.4, turned(0, 10, -8))
    return p


def zasieg():
    """A target with an arrow in its middle."""
    p = Piece()
    flat = turned(90, 0, 0)
    for r, m, d in ((8.4, "red", 2.4), (6.6, "white", 2.9), (4.7, "red", 3.4), (2.9, "white", 3.9), (1.4, "red", 4.4)):
        p.round(m, (0, 8, 0), r, d, flat)
    tip, end = v(.2, 8.2, -2.4), v(9.4, 14.8, -10.4)
    way = end - tip
    rod(p, "plank", tip, end, 1.15)
    rod(p, "ironly", tip - way * .02, tip + way * .12, 1.7)
    for t in (.80, .92):
        c = tip + way * t
        rod(p, "white", c - way * .06, c + way * .06, 4.2, .6, side=(1, 0, 0))
        rod(p, "ochre", c - way * .06, c + way * .06, 4.2, .6, side=(0, 1, 0))
    return p


def szczescie():
    p = Piece()
    _clover(p, v(0, 9.6, 0), 8.4)
    return p


def wszystko():
    """Coins, range and luck at once: the three signs before a burst of light."""
    p = Piece()
    for k in range(8):
        a = turned(0, 0, 45 * k)
        p.box("sun", v(0, 8.6, 3) + a @ v(0, 7.4, 0), (3.0, 5.4, 1), a)
        p.box("goldy", v(0, 8.6, 3) + a @ v(0, 10.8, 0), (1.7, 2.6, .9), a)
    p.round("sun", (0, 8.6, 3), 6.6, 1.4, turned(90, 0, 0))
    _coin(p, (-5.4, 4.6, -2.6), 4.7, turned(0, 0, 10))
    for r, m, d in ((4.7, "red", 1.6), (3.6, "white", 2), (2.4, "red", 2.4), (1.2, "white", 2.8)):
        p.round(m, (5.4, 4.6, -2.6), r, d, turned(90, 0, 0))
    _clover(p, v(0, 12.6, -2.8), 4.3)
    return p


def worek():
    p = Piece()
    for y, r, h in ((1.4, 5.8, 2.8), (4.4, 7, 3.6), (7.8, 6.4, 3.4), (10.6, 4.9, 2.6)):
        p.round("hide_d" if y < 2 else "hide", (0, y, 0), r, h)
    p.round("goldy", (0, 12.4, 0), 3.7, 1.5)
    p.round("hide", (0, 14.2, 0), 4.3, 2.2).round("goldy", (0, 14.9, 0), 3.3, 1.6)
    _coin(p, (0, 5.8, -6.7), 3.5, turned(-4, 0, 0), .3)
    for x, z, a in ((6.6, -4.4, 0), (-7, -3.6, 30), (7.8, -1.6, 12)):
        p.round("goldy", (x, .8, z), 2.6, 1.3, (0, a, 0)).round("goldy_d", (x, 1.5, z), 2, .4, (0, a, 0))
    p.round("goldy", (6.9, 2.1, -4.1), 2.6, 1.3, (0, 25, 0)).round("goldy_d", (6.9, 2.8, -4.1), 2, .4)
    return p


# In the order of CrateCard.Kind: the sign, how far its right side is turned to the viewer and how far one looks down on it.
KINDS = {"monety": (monety, 14, 14), "zasieg": (zasieg, 22, 8), "szczescie": (szczescie, 14, 8), "wszystko": (wszystko, 8, 6),
         "worek": (worek, 14, 14)}


def _lighter(picture, k, more):
    r, g, b, a = picture.split()
    return Image.merge("RGBA", [*(c.point(lambda x: min(255, round(x * k + more))) for c in (r, g, b)), a])


@functools.cache
def icon(kind, size=640):
    make, yaw, pitch = KINDS[kind]
    return _lighter(people.crop(people.drawn(make(), size, yaw, pitch, 2)), 1.12, 8)


# ---- the cards -------------------------------------------------------------------------------------


def _glow(size, colour, box, blur, alpha):
    k = 8
    small = Image.new("L", (size[0] // k, size[1] // k), 0)
    ImageDraw.Draw(small).ellipse([x / k for x in box], fill=alpha)
    out = Image.new("RGBA", size, G.rgb(colour, 0))
    out.putalpha(small.filter(ImageFilter.GaussianBlur(blur / k)).resize(size, Image.BICUBIC))
    return out


def _plate(top, low, light, rays):
    w, h = CARD[0] * OVER, CARD[1] * OVER
    out = L._fade((w, h), top, low)
    if rays:
        fan = Image.new("L", (w, h), 0)
        d = ImageDraw.Draw(fan)
        x, y = w / 2, h * .37
        for i in range(rays):
            ends = [2 * math.pi * i / rays + side * math.pi / rays * .5 for side in (-1, 1)]
            d.polygon([(x, y)] + [(x + 1100 * math.cos(a), y + 1100 * math.sin(a)) for a in ends], fill=46)
        layer = Image.new("RGBA", (w, h), G.rgb(light, 0))
        layer.putalpha(fan)
        out.alpha_composite(layer)
    out.alpha_composite(_glow((w, h), light, (w * .14, h * .08, w * .86, h * .62), 53, 190))
    return out


def _rim(image, edge, light):
    """A frame with a stone in every corner."""
    w, h = image.size
    d = ImageDraw.Draw(image)
    u = OVER * 1.2
    t = round(9 * u)
    d.rectangle((0, 0, w - 1, h - 1), outline=G.rgb(DARK), width=round(12 * u))
    d.rectangle((0, 0, w - 1, h - 1), outline=G.rgb(edge), width=t)
    d.rectangle((0, 0, w - 1, h - 1), outline=G.rgb(L.mix(edge, "#000000", .35)), width=round(2 * u))
    d.rectangle((3 * u, 3 * u, w - 1 - 3 * u, h - 1 - 3 * u), outline=G.rgb(light), width=round(2 * u))
    for x in (t * .75, w - t * .75):
        for y in (t * .75, h - t * .75):
            for r, colour, line in ((11 * u, light, DARK), (6 * u, edge, None)):
                d.polygon([(x - r, y), (x, y - r), (x + r, y), (x, y + r)], fill=G.rgb(colour), outline=line and G.rgb(line))


def front(kind, rank):
    top, edge, light, rays = RANKS[rank]
    out = _plate(L.mix(top, edge, .28), L.mix(top, "#0B1024", .62), light, rays)
    w, h = out.size
    sign = icon(kind)
    k = min(w * .72 / sign.width, h * .46 / sign.height)
    sign = sign.resize((round(sign.width * k), round(sign.height * k)), Image.LANCZOS)
    x, y = round((w - sign.width) / 2), round(h * .335 - sign.height / 2)
    shade = Image.new("L", (w, h), 0)
    shade.paste(sign.getchannel("A").point(lambda a: a * 150 // 255), (x, y + 17))
    dark = Image.new("RGBA", (w, h), G.rgb("#050A18", 0))
    dark.putalpha(shade.filter(ImageFilter.GaussianBlur(12)))
    out.alpha_composite(dark)
    out.alpha_composite(sign, (x, y))
    foot = round(h * .61)       # the words stand there
    out.alpha_composite(Image.new("RGBA", (w, h - foot), G.rgb("#080D20", 205)), (0, foot))
    ImageDraw.Draw(out).rectangle((0, foot - 5, w, foot + 2), fill=G.rgb(edge))
    _rim(out, edge, light)
    return out.resize(CARD, Image.LANCZOS)


def back(crate):
    top, edge = CRATES[crate]
    out = _plate(top, L.mix(top, "#070A18", .7), edge, 0)
    w, h = out.size
    d = ImageDraw.Draw(out)
    for i in range(-3, 8):      # a lattice
        for low, high in ((0, h), (h, 0)):
            d.line((w * i / 4, low, w * i / 4 + h * .7, high), fill=G.rgb(L.mix(top, edge, .35), 120), width=7)
    out.alpha_composite(_glow((w, h), edge, (w * .2, h * .28, w * .8, h * .72), 60, 170))
    x, y, u = w / 2, h / 2, OVER * 1.2
    for r, colour in ((74, L.mix(edge, "#000000", .45)), (66, edge), (54, L.mix(top, "#05081A", .45))):
        d.polygon([(x - r * u * .82, y), (x, y - r * u), (x + r * u * .82, y), (x, y + r * u)], fill=G.rgb(colour))
    font = ImageFont.truetype(legendy_scena.INTER % "Black", round(74 * u))
    d.text((x, y + 2 * u), "?", font=font, anchor="mm", fill="#FFFFFF", stroke_width=round(5 * u),
           stroke_fill=G.rgb(L.mix(edge, "#000000", .5)))
    _rim(out, edge, L.mix(edge, "#FFFFFF", .55))
    return out.resize(CARD, Image.LANCZOS)


# ---- the files -------------------------------------------------------------------------------------


def _save(image, name):
    path = os.path.join(ROOT, "textures", *FOLDER, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=True)


def _json(data, *path):
    path = os.path.join(ROOT, *path[:-1], path[-1] + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def _model(name, textures, elements, tint=False):
    _json({"textures": {k: f"mchosting:{'/'.join(FOLDER)}/{t}" if "/" not in t else f"mchosting:{t}" for k, t in textures.items()},
           "elements": elements}, "models", *FOLDER, name)
    model = {"type": "minecraft:model", "model": f"mchosting:{'/'.join(FOLDER)}/{name}"}
    if tint:
        model["tints"] = [{"type": "minecraft:dye", "default": -1}]
    _json({"model": model}, "items", *FOLDER[1:], name)


LEANING = {"origin": [8, 8, 8], "x": LEAN, "y": 0, "z": 0}


def _sheet(name, texture, wide, high, tint=False):
    """A flat picture, that many sixteenths of a block to each side of its middle."""
    face = {"texture": "#t", "uv": [0, 0, 16, 16]}
    if tint:
        face["tintindex"] = 0
    _model(name, {"t": texture}, [{"from": [8 - wide, 8 - high, 8], "to": [8 + wide, 8 + high, 8], "light_emission": 15,
                                   "rotation": LEANING, "faces": {"north": face}}], tint)


def _card(name, picture, side):
    _save(picture.convert("RGB").quantize(256, Image.Quantize.MEDIANCUT, dither=Image.Dither.FLOYDSTEINBERG), name)
    faces = {"north": {"texture": "#f", "uv": [0, 0, 16, 16]},
             **{q: {"texture": "#s", "uv": [0, 0, 16, 16]} for q in ("south", "east", "west", "up", "down")}}
    _model(name, {"f": name, "s": side}, [{"from": [3, 1, 7.75], "to": [13, 15, 8.25], "light_emission": 15,
                                           "rotation": LEANING, "faces": faces}])


def cards():
    for group in (RANKS, CRATES):
        for name, look in group.items():
            _save(Image.new("RGB", (16, 16), G.rgb(L.mix(look[1], "#000000", .25))[:3]), "bok_" + name)
    for crate in CRATES:
        _card("tyl_" + crate, back(crate), "bok_" + crate)
    for kind in KINDS:
        for rank in RANKS:
            _card(f"{kind}_{rank}", front(kind, rank), "bok_" + rank)


def keys():
    """A key with its bit to the front (north): it turns round the axis z."""
    for crate, (light, dark, gem) in KEYS.items():
        rnd = random.Random(3)

        def metal(colour, other):
            image = Image.new("RGB", (16, 16), G.rgb(colour)[:3])
            for _ in range(60):
                image.putpixel((rnd.randrange(16), rnd.randrange(16)),
                               G.rgb(L.mix(colour, rnd.choice([other, "#FFFFFF"]), .35))[:3])
            d = ImageDraw.Draw(image)
            d.line((0, 0, 15, 0), fill=G.rgb(L.mix(colour, "#FFFFFF", .6))[:3])
            d.line((0, 15, 15, 15), fill=G.rgb(other)[:3])
            return image

        name = "klucz_" + crate
        for part, (colour, other) in {"": (light, dark), "_d": (dark, L.mix(dark, "#000000", .4)),
                                      "_k": (gem, L.mix(gem, "#000000", .4))}.items():
            _save(metal(colour, other), name + part)
        parts = []

        def box(low, high, texture, turn=None):
            element = {"from": low, "to": high, "light_emission": 8, "faces": {
                side: {"texture": texture, "uv": [0, 0, 16, 16]} for side in ("north", "south", "east", "west", "up", "down")}}
            if turn is not None:
                element["rotation"] = {"origin": [8, 8, 17], "x": turn, "y": 0, "z": 0}
            parts.append(element)

        box([7.2, 7.2, -3], [8.8, 8.8, 12], "#a")                       # the shaft
        for low, high, texture in (([7.4, 3.6, -2.4], [8.6, 7.4, -.6], "#a"), ([7.4, 4.6, .4], [8.6, 7.4, 2], "#a"),
                                   ([7.45, 5.4, -2.3], [8.55, 6.4, 1.9], "#d"), ([6.6, 6.6, 9.6], [9.4, 9.4, 10.8], "#d"),
                                   ([6.7, 6.7, 4.6], [9.3, 9.3, 5.4], "#d")):
            box(low, high, texture)
        for k in range(8):                                              # the bow is a ring round a stone
            box([7, 11.6, 15], [9, 13.2, 19], "#a", 45 * k)
        box([7.3, 6.4, 15.4], [8.7, 9.6, 18.6], "#k", 45)
        _model(name, {"a": name, "d": name + "_d", "k": name + "_k"}, parts)


# Lights of the hatching stage of Legends (legendy_scena.py) that the shows here use too.
LIGHTS = ("blask", "blask_b", "blask_c", "promienie", "promienie_b", "fala", "fala_b", "fala_c", "iskra", "slup", "slup_b")


def lights():
    for name in LIGHTS:
        with open(os.path.join(ROOT, "models", "item", "legendy", "scena", name + ".json"), encoding="utf-8") as f:
            model = json.load(f)
        low, high = model["elements"][0]["from"], model["elements"][0]["to"]
        _sheet("s_" + name, model["textures"]["t"].split(":")[1], (high[0] - low[0]) / 2, (high[1] - low[1]) / 2, True)
    night()


# How dark the world is around the show and behind its middle, step by step.
NIGHT = ((.30, .12), (.56, .26), (.80, .42), (.88, .58))


def night():
    """Two dark sheets that make one even darkness, wherever the edges of the screen are (Fiq 2027-01-02: "takie czarne
    nie zajmuje pełnego ekranu"). The frame is close to the eyes: clear in the middle, where the show is, and from a
    place inside every screen on equally dark, far beyond the widest one. The sheet behind the crate darkens only what
    the frame leaves clear and has ended before its own edge, so neither has an edge that one could see."""
    n = 256
    y, x = np.mgrid[0:n, 0:n]
    r = np.hypot((x - n / 2 + .5) / (n / 2) * .92, (y - n / 2 + .5) / (n / 2) * .92)
    frame = np.clip((r - .40) / .36, 0, 1) ** 1.4
    for i, (edge, middle) in enumerate(NIGHT):
        before = frame * edge
        whole = middle + (edge - middle) * np.clip(r / .76, 0, 1) ** 2
        behind = 1 - (1 - np.maximum(whole, before)) / (1 - before)
        for name, alpha in (("winieta", before), ("noc", behind)):
            dark = np.zeros((n, n, 4), np.uint8)
            dark[..., :3] = (6, 7, 20)
            dark[..., 3] = np.round(alpha * 255)
            small = dark if name == "winieta" else dark[::2, ::2]       # soft enough for half the size
            _save(Image.fromarray(small), f"{name}{i}")
        _sheet(f"noc{i}", f"noc{i}", 16, 9)
        _model(f"winieta{i}", {"t": f"winieta{i}"}, _frame(6.4, 3.6))


def _frame(wide, high):
    """A picture with its border drawn out on all sides as far as a model may reach. The pieces share their corners, so
    there is no gap between them."""
    across, up = (-16, 8 - wide, 8 + wide, 32), (-16, 8 - high, 8 + high, 32)
    along = ((0, .05), (0, 16), (15.95, 16))
    return [{"from": [across[i], up[j], 8], "to": [across[i + 1], up[j + 1], 8], "light_emission": 15, "rotation": LEANING,
             # Seen from the north, so the picture runs from the right to the left.
             "faces": {"north": {"texture": "#t", "uv": [along[2 - i][0], along[2 - j][0], along[2 - i][1], along[2 - j][1]]}}}
            for i in range(3) for j in range(3)]


BOARD = (720, 432)


def boards():
    """The plate behind the cards over a crate, and the pointer over the cards that run by."""
    k = 2
    w, h = BOARD[0] * k, BOARD[1] * k
    for crate, (top, edge) in CRATES.items():
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        d = ImageDraw.Draw(image)
        d.rounded_rectangle((0, 0, w - 1, h - 1), 27 * k, fill=(9, 12, 28, 228), outline=G.rgb(edge), width=5 * k)
        d.rounded_rectangle((7 * k, 7 * k, w - 1 - 7 * k, h - 1 - 7 * k), 21 * k, outline=G.rgb(L.mix(edge, DARK, .6)), width=2 * k)
        d.rounded_rectangle((12 * k, 12 * k, w - 1 - 12 * k, 64 * k), 14 * k, fill=G.rgb(L.mix(top, DARK, .25)))
        _save(image.resize(BOARD, Image.LANCZOS), "tablica_" + crate)
        _sheet("tablica_" + crate, "tablica_" + crate, 16, 16 * BOARD[1] / BOARD[0])
    k = 4
    image = Image.new("RGBA", (64 * k, 48 * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for points, colour in ((((4, 3), (60, 3), (32, 45)), "#5A3208"), (((10, 6), (54, 6), (32, 39)), "#FFC83C"),
                           (((18, 10), (46, 10), (32, 31)), "#FFF3B8")):
        d.polygon([(x * k, y * k) for x, y in points], fill=G.rgb(colour))
    _save(image.resize((64, 48), Image.LANCZOS), "wskaznik")
    _sheet("wskaznik", "wskaznik", 8, 6)


# ---- the words on a card ---------------------------------------------------------------------------

# The three lines of a card are one text of the game, so that a card is only two things for the client. Its lines are 10
# pixels apart, so every line has a font that moves its letters to their place: how large they are and how high their feet
# stand over the middle of the card, for a card one block large. The first line has three sizes, for longer words.
TEXT = .15              # size of the text on a card of size 1 (CrateScene.TEXT)
CARD_FONTS = {"duzy_a": ("duzy", 0, .150, -.162), "duzy_b": ("duzy", 0, .125, -.147), "duzy_c": ("duzy", 0, .115, -.141),
              "opis": ("sredni", 1, .118, -.2513), "szansa": ("sredni", 2, .158, -.3854)}


def card_fonts():
    pixel = TEXT / 40
    for name, (size, line, large, feet) in CARD_FONTS.items():
        with open(os.path.join(ROOT, "font", "legendy_scena", size + ".json"), encoding="utf-8") as f:
            space, letters = json.load(f)["providers"]
        k = large / TEXT
        height = round(letters["height"] * k)
        k = height / letters["height"]
        advances = {c: round(a * k) for c, a in space["advances"].items()}
        # The feet of the letters of a line stand 22 pixels over the middle of the text, and 10 less in every further line.
        ascent = round(feet / pixel - (22 - 10 * line) + letters["ascent"] * k)
        _json({"providers": [{"type": "space", "advances": advances}, {**letters, "height": height, "ascent": ascent}]},
              "font", "lowy_karty", name)


def build():
    for kind in ("textures", "models"):
        shutil.rmtree(os.path.join(ROOT, kind, *FOLDER), ignore_errors=True)
    shutil.rmtree(os.path.join(ROOT, "items", *FOLDER[1:]), ignore_errors=True)
    cards()
    keys()
    lights()
    boards()
    card_fonts()


def preview(path):
    pictures = [front(kind, rank) for rank in RANKS for kind in KINDS] + [back(crate) for crate in CRATES]
    w, h = CARD[0] // 2, CARD[1] // 2
    sheet = Image.new("RGB", (5 * (w + 8) + 8, 5 * (h + 8) + 8), "#1a2238")
    for i, picture in enumerate(pictures):
        sheet.paste(picture.convert("RGB").resize((w, h), Image.LANCZOS), (8 + i % 5 * (w + 8), 8 + i // 5 * (h + 8)))
    sheet.save(path)


if __name__ == "__main__":
    if sys.argv[1:2] == ["preview"]:
        preview(sys.argv[2])
    else:
        build()
