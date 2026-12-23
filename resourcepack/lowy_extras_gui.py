"""The window of the extras for shots in the mcoin shop of Łowcy (Java: ExtrasWindow, ExtrasScreen).

Three cards (sparks, ribbon, finale), each with a picture in the chosen pattern and a button with its price or its
switch; a row of four patterns; the test shot at the bottom. The painted window and everything that changes over it are
characters of the font mchosting:lowy_dodatki. The style is that of legendy_gui_look.py.

    python3 resourcepack/lowy_extras_gui.py                  writes the font
    python3 resourcepack/lowy_extras_gui.py preview FILE     draws the window as players see it, in a few states
"""
import functools
import json
import math
import os
import shutil
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import legendy_gui as G
import legendy_gui_look as L
import legendy_gui_menu as M
import lowy_extras_art as art

M.G = G  # for its digits

FONT = "lowy_dodatki"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting")

# Characters: ExtrasWindow has the same numbers.
TILES, PICTURES, SWATCHES, CHOSEN, BUTTONS, TRAIL, TRIALS, PRICE, BALANCE = (
    0xE000, 0xE020, 0xE050, 0xE060, 0xE061, 0xE068, 0xE069, 0xE080, 0xE08A)

# In the order of ExtraLook. The weapon is the one in the picture of the sparks.
LOOKS = {"sakura": "luk_smoka", "galaktyka": "luk_gwiazd", "feniks": "luk_feniksa", "ogien": "luk_plomieni",
         "lod": "luk_mrozu", "dusze": "luk_dusz", "burza": "kusza_burzy", "liscie": "luk_elfi", "gwiazdy": "luk_gwiazd",
         "kres": "kusza_endu", "woda": "trojzab_glebin", "blask": "kusza_straznika", "otchlan": "kusza_otchlani",
         "smok": "luk_smoka", "iskry": "pistolet"}

CARDS = (("Iskierki", "krążą wokół broni", (9, 29)), ("Wstęga", "leci za strzałem", (12, 32)),
         ("Finał", "pokaz po trafieniu", (15, 35)))
CARD_TONES = (("#7A3A62", "#FF9EC5"), ("#23508F", "#86C2FF"), ("#7A5620", "#FFD36B"))
PATTERNS = (("Żywioł", None, (37, 38)), ("Sakura", "sakura", (39, 40)), ("Galaktyka", "galaktyka", (41, 42)),
            ("Feniks", "feniks", (43, 44)))

PICTURE = (52, 26)  # GUI pixels, as all sizes here
PICTURE_TOP = 36
BUTTON = (50, 12)
BUTTON_TOP = 75
SWATCH = (34, 17)
SWATCH_TOP = 90
TRIAL = (88, 17)
TRIAL_X, TRIAL_TOP = 44, 108
GREEN, GREY, AMBER, BLUE = ("#1F7A4C", "#64E99B"), ("#28324C", "#4E5C7C"), ("#8A5A12", "#FFC95C"), ("#14607F", "#64D8FF")

CLEAR = (0, 0, 0, 0)
FINE = 2  # the pictures are drawn this much bigger and shrunk


def s(v):
    return L.s(v)


# ---- the pictures of the cards ---------------------------------------------------------------------


def _sprite(picture, size, turn=0):
    """A small picture of the pack, enlarged without a blur."""
    k = max(1, round(size / picture.width))
    big = picture.resize((picture.width * k, picture.height * k), Image.NEAREST)
    big = big.resize((round(size), round(size * picture.height / picture.width)), Image.BILINEAR)
    return big.rotate(turn, Image.BICUBIC, expand=True) if turn else big


def _glow(size, at, radius, colour, strength):
    """A soft round light."""
    q = 4
    small = Image.new("L", (size[0] // q, size[1] // q), 0)
    x, y, r = at[0] / q, at[1] / q, radius / q
    ImageDraw.Draw(small).ellipse((x - r * .6, y - r * .6, x + r * .6, y + r * .6), fill=strength)
    light = small.filter(ImageFilter.GaussianBlur(r * .32)).resize(size, Image.BILINEAR)
    out = Image.new("RGBA", size, (*colour, 0))
    out.putalpha(light)
    return out


def _paste(image, picture, at):
    L._over(image, picture, (round(at[0] - picture.width / 2), round(at[1] - picture.height / 2)))


@functools.cache
def _weapon(name):
    import render3d
    model = "mchosting:item/lowy/" + name
    # Without the light around it, which this renderer would draw as a solid plate.
    solid = render3d.texture(model).copy()
    solid[solid[..., 3] < 200] = 0
    render3d._textures[model] = solid
    shown = render3d.render(render3d.faces_of(render3d.load_model(model)), 360, 14, 8)[0]
    bright = [band.point(lambda v: min(255, round(v * 1.2 + 14))) for band in shown.split()[:3]]
    return Image.merge("RGBA", [*bright, shown.getchannel("A")]).crop(shown.getbbox())


def picture_sparks(name):
    """The weapon, and two circles of light with its pieces around it."""
    look = art.LOOKS[name]
    size = w, h = PICTURE[0] * G.SCALE * FINE, PICTURE[1] * G.SCALE * FINE
    image = Image.new("RGBA", size, CLEAR)
    image.alpha_composite(_glow(size, (w / 2, h / 2), h * .78, look.main, 150))
    weapon = _weapon(LOOKS[name])
    f = h * .9 / max(weapon.size)
    weapon = weapon.resize((round(weapon.width * f), round(weapon.height * f)), Image.LANCZOS)
    back, front = Image.new("RGBA", size, CLEAR), Image.new("RGBA", size, CLEAR)
    pieces = []
    for k, (tilt, wide, high, shift) in enumerate(((-.3, .36, .3, .3), (.34, .3, .24, 3.5))):
        def place(angle, tilt=tilt, wide=wide, high=high):
            x, y = math.cos(angle) * w * wide, math.sin(angle) * h * high
            return w / 2 + x * math.cos(tilt) - y * math.sin(tilt), h / 2 + x * math.sin(tilt) + y * math.cos(tilt)
        for i in range(3):
            end = shift + i * 2 * math.pi / 3
            pieces.append((*place(end), math.sin(end) > 0, i * 47 + k * 25))
            for j in range(46):
                fade = j / 46
                a, b = place(end - (1 - fade) * 1.7), place(end - (1 - (j + 1) / 46) * 1.7)
                layer = front if math.sin(end - (1 - fade) * 1.7) > 0 else back
                ImageDraw.Draw(layer).line((*a, *b), fill=(*art.mix(look.main, look.pale, fade), round(255 * fade ** 1.5)),
                                           width=round(2 + 5 * fade))
    for x, y, near, turn in pieces:
        bit = _sprite(look.bit, h * (.27 if near else .2), turn if look.tumbles else 0)
        _paste(front if near else back, bit, (x, y))
    image.alpha_composite(back)
    _paste(image, weapon, (w / 2, h / 2))
    image.alpha_composite(front)
    return image


def picture_ribbon(name):
    """The silk behind an arrow: two bands that wave across each other."""
    look = art.LOOKS[name]
    size = w, h = PICTURE[0] * G.SCALE * FINE, PICTURE[1] * G.SCALE * FINE
    image = Image.new("RGBA", size, CLEAR)
    image.alpha_composite(_glow(size, (w * .55, h * .5), h * .8, look.main, 130))
    silk = np.asarray(look.silk.convert("RGBA")).astype(np.float32)
    high, wide = silk.shape[:2]
    for band, (phase, lift, dim) in enumerate(((math.pi, .02, .72), (0, 0, 1))):
        out = np.zeros((h, w, 4), np.float32)
        steps = np.linspace(0, 1, 1500)
        across = np.linspace(-1, 1, 150)
        t, u = np.meshgrid(steps, across, indexing="ij")
        x = w * (.03 + .78 * t)
        y = h * (.52 + lift + .25 * np.sin(2 * math.pi * (t * 1.12 + .08) + phase) * (1 - .25 * t))
        # The band leans to and fro, so it is narrow where it turns over.
        lean = np.cos(2 * math.pi * (t * 1.12 - .1) + phase)
        half = h * .2 * (.42 + .58 * np.abs(lean)) * np.clip((1 - t) * 14, .25, 1)
        px, py = np.round(x + u * half * .22).astype(int), np.round(y + u * half).astype(int)
        seen = (px >= 0) & (px < w) & (py >= 0) & (py < h)
        cell = silk[np.clip((t * high * 1.25 + band * 90).astype(int) % high, 0, high - 1),
                    np.clip(((u + 1) / 2 * (wide - 1)).astype(int), 0, wide - 1)].copy()
        cell[..., :3] *= (dim * (.78 + .22 * lean))[..., None]
        cell[..., 3] *= np.clip(t * 5, 0, 1)
        out[py[seen], px[seen]] = cell[seen]
        image.alpha_composite(Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA"))
    head = (w * .84, h * .5)
    arrow = Image.new("RGBA", size, CLEAR)
    d = ImageDraw.Draw(arrow)
    d.line((head[0] - w * .12, head[1], head[0] + w * .05, head[1]), fill=(*art.rgb("#6b4a2a"), 255), width=round(h * .075))
    d.line((head[0] - w * .12, head[1] - 3, head[0] + w * .05, head[1] - 3), fill=(*art.rgb("#c89a62"), 255), width=round(h * .03))
    d.polygon(((head[0] + w * .03, head[1] - h * .15), (head[0] + w * .13, head[1]), (head[0] + w * .03, head[1] + h * .15),
               (head[0] + w * .055, head[1])), fill=(*art.rgb("#8fa3c4"), 255))
    d.polygon(((head[0] + w * .03, head[1] - h * .15), (head[0] + w * .13, head[1]), (head[0] + w * .055, head[1])),
              fill=(255, 255, 255, 255))
    image.alpha_composite(_glow(size, (head[0] + w * .04, head[1]), h * .42, look.pale, 190))
    image.alpha_composite(arrow)
    for x, y, r, turn in ((.2, .2, .2, 20), (.47, .83, .18, 100), (.68, .17, .19, 200)):
        _paste(image, _sprite(look.bit, h * r, turn if look.tumbles else 0), (w * x, h * y))
    return image


def _burst(image, look, at, radius, count, turn=0.0, seed=1):
    """A firework that has burst, seen from the front."""
    size = image.size
    image.alpha_composite(_glow(size, at, radius * 1.15, look.main, 170))
    rays = Image.new("RGBA", size, CLEAR)
    d = ImageDraw.Draw(rays)
    ends = []
    for ring, (far, number) in enumerate(((1, count), (.58, round(count * .6)))):
        for i in range(number):
            a = turn + (i + ring * .5) * 2 * math.pi / number
            end = at[0] + math.cos(a) * radius * far, at[1] + math.sin(a) * radius * far
            for j in range(12):
                p, q = .22 + .78 * j / 12, .22 + .78 * (j + 1) / 12
                d.line((at[0] + (end[0] - at[0]) * p, at[1] + (end[1] - at[1]) * p,
                        at[0] + (end[0] - at[0]) * q, at[1] + (end[1] - at[1]) * q),
                       fill=(*art.mix(look.main, look.pale, p), round(255 * p ** 1.2)), width=round(2 + 3 * p))
            ends.append((*end, far, math.degrees(-a) - 90 + 180))
    image.alpha_composite(rays)
    for x, y, far, angle in ends:
        _paste(image, _sprite(look.bit, radius * .36 * (1 if far == 1 else .8), angle if look.tumbles else 0), (x, y))
    image.alpha_composite(_glow(size, at, radius * .3, art.WHITE, 255))


def picture_finale(name):
    look = art.LOOKS[name]
    size = w, h = PICTURE[0] * G.SCALE * FINE, PICTURE[1] * G.SCALE * FINE
    image = Image.new("RGBA", size, CLEAR)
    if name == "sakura":
        image.alpha_composite(_glow(size, (w / 2, h / 2), h * .85, look.main, 190))
        flower = _sprite(art.blossom(), h * .92, 8)
        _paste(image, flower, (w / 2, h * .5))
        for x, y, r, turn in ((.13, .3, .23, 20), (.24, .74, .2, 130), (.86, .27, .22, 220), (.78, .76, .24, 300), (.05, .62, .16, 70),
                              (.95, .6, .17, 160)):
            _paste(image, _sprite(look.bit, h * r, turn), (w * x, h * y))
    elif name == "galaktyka":
        image.alpha_composite(_glow(size, (w / 2, h / 2), h * .95, look.main, 150))
        disc = art.galaxy()
        disc.alpha_composite(art.galaxy_stars())
        disc = disc.rotate(-24, Image.BICUBIC).resize((round(w * .94), round(h * .92)), Image.BICUBIC).rotate(9, Image.BICUBIC, expand=True)
        _paste(image, disc, (w / 2, h / 2))
        _paste(image, _sprite(art.planet(), h * .32), (w * .17, h * .27))
        for x, y, r in ((.84, .22, .22), (.9, .72, .17), (.12, .78, .17)):
            _paste(image, _sprite(look.bit, h * r), (w * x, h * y))
    elif name == "feniks":
        image.alpha_composite(_glow(size, (w / 2, h * .62), h * .95, look.main, 170))
        plume = art.feather(*art.FEATHER, wide=20, high=32, spot=art.FEATHER_EYE)
        for i in sorted(range(9), key=lambda i: -abs(i - 4)):
            lean = (i - 4) * 19
            tall = h * (.88 - .035 * abs(i - 4))
            big = plume.resize((round(tall * .5), round(tall)), Image.NEAREST)
            sheet = Image.new("RGBA", (round(tall * 2),) * 2, CLEAR)
            sheet.alpha_composite(big, (sheet.width // 2 - big.width // 2, sheet.height // 2 - big.height))
            _paste(image, sheet.rotate(-lean, Image.BICUBIC), (w / 2, h * .98))
        image.alpha_composite(_glow(size, (w / 2, h * .95), h * .3, look.pale, 230))
    else:
        _burst(image, look, (w * .2, h * .6), h * .27, 8, .3)
        _burst(image, look, (w * .83, h * .56), h * .3, 9, .1)
        _burst(image, look, (w * .5, h * .47), h * .42, 12)
    return image


def pictures(name):
    """The three pictures of a look, for the three cards."""
    size = tuple(v * G.SCALE for v in PICTURE)
    return [painter(name).resize(size, Image.LANCZOS) for painter in (picture_sparks, picture_ribbon, picture_finale)]


# ---- the patterns ----------------------------------------------------------------------------------


def swatch(name, words):
    """A piece of the silk of a look with the name of the pattern."""
    look = art.LOOKS[name]
    w, h = (v * G.SCALE for v in SWATCH)
    # Only the middle of the band: its edges are cut.
    cloth = look.silk.crop((4, 0, 28, 256)).rotate(90, expand=True)
    k = h / cloth.height
    cloth = cloth.resize((round(cloth.width * k), h), Image.NEAREST).crop((30, 0, 30 + w, h))
    under = Image.new("RGBA", (w, h), (*art.mix(look.main, (10, 14, 30), .55), 255))
    under.alpha_composite(cloth)
    shade = L._fade((w, h), "#0A1022", "#0A1022")
    shade.putalpha(Image.linear_gradient("L").resize((w, h)).point(lambda v: 20 + v * 90 // 255))
    under.alpha_composite(shade)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=s(2.4), fill=255)
    out = Image.new("RGBA", (w, h), CLEAR)
    out.paste(under, (0, 0), mask)
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=s(2.4), outline=(*art.mix(look.main, (20, 26, 48), .25), 255), width=3)
    face = G.font(L.fitting(words, SWATCH[0] - 4, 6.2))
    d.text((w / 2, h / 2 + 2), words, font=face, anchor="mm", fill="#F8FBFF", stroke_width=4, stroke_fill="#0A1022")
    return out


def chosen():
    """The frame and the tick on the pattern in use."""
    w, h = (v * G.SCALE for v in SWATCH)
    out = Image.new("RGBA", (w, h), CLEAR)
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=s(2.4), outline="#FFFFFF", width=6)
    d.rounded_rectangle((3, 3, w - 4, h - 4), radius=s(1.8), outline="#64E99B", width=4)
    r = s(3.1)
    d.ellipse((w - 2 * r - 2, 1, w - 2, 2 * r + 1), fill="#1F9A5C", outline="#FFFFFF", width=3)
    cx, cy = w - r - 2, r + 1
    d.line((cx - r * .42, cy, cx - r * .1, cy + r * .36, cx + r * .46, cy - r * .36), fill="#FFFFFF", width=4, joint="curve")
    return out


# ---- the buttons -----------------------------------------------------------------------------------


def _plate(size, tone):
    out = Image.new("RGBA", tuple(round(v * G.SCALE) for v in size), CLEAR)
    L.panel(out, (0, 0, *size), tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.6)
    return out


def _tick(d, x, y, r, colour):
    d.line([(s(x + dx * r), s(y + dy * r)) for dx, dy in ((-1, .05), (-.3, .75), (1, -.7))], fill=colour, width=s(1.3), joint="curve")


def button_price(tone, words=None):
    """The price is written by the game, right before the coin."""
    out = _plate(BUTTON, tone)
    if words:
        L.text(out, (3.2, 6.3), words, 4.6, L.WHITE, "lm")
    L.put(out, L.coin(), (BUTTON[0] - (5.8 if words else 14.5), 6), 8.4, 8, shadow=False)
    return out


def button_switch(on):
    out = _plate(BUTTON, BLUE if on else ("#1E2740", "#46547A"))
    d = ImageDraw.Draw(out)
    words = "Włączone" if on else "Wyłączone"
    left = (BUTTON[0] - L.width_of(words, 5.4) - 8.5) / 2
    if on:
        _tick(d, left + 3, 6, 2.6, "#8CFFC0")
    else:
        d.ellipse((s(left + .4), s(3.5), s(left + 5.4), s(8.5)), outline="#8A97BC", width=s(.9))
    L.text(out, (left + 8.5, 6.3), words, 5.4, L.WHITE if on else "#A9B9DD", "lm")
    return out


def button_trial(tone, words, under, colour, picture):
    out = _plate(TRIAL, tone)
    L.put(out, picture(), (10.4, 8.5), 13, 13)
    L.text(out, (20, 6), words, 6.2, L.WHITE if tone != GREY else "#C3CFEC", "lm")
    L.text(out, (20, 12.7), under, L.fitting(under, TRIAL[0] - 22, 4.4), colour, "lm")
    return out


def _aim():
    """A target with an arrow in it."""
    def paint(d, u):
        for r, colour in ((46, "#F4F8FF"), (37, "#E8455A"), (26, "#F4F8FF"), (15, "#E8455A")):
            d.ellipse(((48 - r) * u, (52 - r) * u, (48 + r) * u, (52 + r) * u), fill=colour)
        d.line((48 * u, 52 * u, 88 * u, 12 * u), fill="#7C4B22", width=round(7 * u))
        L.poly(d, u, ((78, 8), (92, -4), (94, 6), (104, 8), (92, 22), (82, 20)), "#FFD36B")
    return L._drawing(104, 100, paint)


def _flower():
    return _sprite(art.blossom(), 200)


def trail_plate():
    """Under the old trail of those who bought one."""
    return _plate((16.5, 16.5), L.SLATE)


BUTTON_PICTURES = (lambda: button_price(GREEN), lambda: button_price(GREY), lambda: button_price(AMBER, "Kupić?"),
                   lambda: button_switch(True), lambda: button_switch(False))  # the order of ExtrasWindow.Button
TRIAL_PICTURES = (  # the order of ShotWardrobe.Trial
    lambda: button_trial(GREEN, "Strzał na próbę", "za darmo, wszystkie trzy", "#BFF5D4", _aim),
    lambda: button_trial(BLUE, "Próba trwa", "traf zwierzę i patrz", "#C4EEFF", _aim),
    lambda: button_trial(GREY, "Już po próbie", "ten wzór znowu za kilka minut", "#9FB0D6", L.clock),
    lambda: button_trial(AMBER, "Masz komplet", "wzór zmieniasz za darmo", "#FFE6B0", _flower))


# ---- the window ------------------------------------------------------------------------------------


def _emblem():
    """A bow with petals around it."""
    n = 240
    out = Image.new("RGBA", (n, n), CLEAR)
    bow = _weapon("luk_smoka")
    f = n * .92 / max(bow.size)
    _paste(out, bow.resize((round(bow.width * f), round(bow.height * f)), Image.LANCZOS), (n * .52, n * .5))
    for x, y, r, turn in ((.16, .3, .36, 30), (.8, .78, .34, 200), (.3, .84, .26, 120)):
        _paste(out, _sprite(art.LOOKS["sakura"].bit, n * r, turn), (n * x, n * y))
    return out


def window():
    image = L.window()
    L.panel(image, (4, 4, G.W - 4, 33), L.mix(L.HEAD, "#7A3A62", .5), L.mix(L.HEAD_LOW, "#7A3A62", .22), "#C77AA6", 3.4)
    for x, y, r in ((8.6, 11, 1.4), (25.6, 9, 1.3), (10.4, 27.6, 1), (162.5, 10, 1.4), (156, 14.6, .9)):
        L.spark(image, x, y, r, "#FFC4DE", 220)
    L.put(image, _emblem(), (18.8, 18.4), 21, 21)
    L.text(image, (32, 13), "Dodatki do strzału", 9.2, L.WHITE, "lm")
    L.spaced(image, (32.4, 26.6), "DO KAŻDEJ BRONI", 4.2, "#FFC4DE", .9)
    L.panel(image, (106, 20.2, 169, 31), L.PILL, L.PILL, "#8A5A7C", 2)
    L.put(image, L.coin(), (163, 25.6), 8.6, 8.2, shadow=False)

    for (name, under, slots), tone in zip(CARDS, CARD_TONES):
        x0, y0, x1, y1 = L.box_of(*slots)
        L.panel(image, (x0, y0, x1, y1), tone[0], L.TILE_LOW, tone[1], 2.8)
        middle = (x0 + x1) / 2
        d = ImageDraw.Draw(image)
        d.line((s(x0 + 4), s(PICTURE_TOP + PICTURE[1] + .3), s(x1 - 4), s(PICTURE_TOP + PICTURE[1] + .3)),
               fill=G.rgb(L.mix(tone[0], tone[1], .4)), width=2)
        L.text(image, (middle, 66.4), name, 6.4)
        L.text(image, (middle, 71.8), under, L.fitting(under, x1 - x0 - 3, 4.2), L.mix(tone[1], "#FFFFFF", .35))

    x0, y0, x1, y1 = L.box_of(36, 36)
    L.panel(image, (x0, y0, x1, y1), "#1E2F57", L.TILE_LOW, L.HEAD_EDGE, 2.4)
    L.text(image, ((x0 + x1) / 2, y0 + 8.9), "Wzór", 5.2, "#CFE0FF")
    for words, look, slots in PATTERNS:
        if look:
            image.alpha_composite(swatch(look, words), (s(swatch_x(slots)), s(SWATCH_TOP)))

    return image


def card_x(index):
    """The left edge of the picture on a card."""
    return round(L.box_of(*CARDS[index][2])[0] + .75)


def button_x(index):
    return card_x(index) + (PICTURE[0] - BUTTON[0]) // 2


def swatch_x(slots):
    return round(L.box_of(*slots)[0] + .25)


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
    providers = []

    def glyph(char, name, image, top, chars=None):
        """A picture whose top is ``top`` GUI pixels under that of the window."""
        assert max(image.size) <= G.MAX_GLYPH or chars, (name, image.size)
        _finished(image).save(os.path.join(folder, name + ".png"))
        height = image.height // G.SCALE
        assert height * G.SCALE == image.height, (name, image.size)
        providers.append({"type": "bitmap", "file": f"mchosting:font/{FONT}/{name}.png", "height": height,
                          "ascent": 13 - top, "chars": [chars or chr(char)]})

    painted = window()
    y = 0
    for row, height in enumerate((56, 55, 56, 55)):
        for column in range(4):
            tile = painted.crop((s(44 * column), s(y), s(44 * column + 44), s(y + height)))
            glyph(TILES + 4 * row + column, f"okno_{row}{column}", tile, y)
        y += height
    for i, name in enumerate(LOOKS):
        for card, picture in enumerate(pictures(name)):
            glyph(PICTURES + 3 * i + card, f"{name}_{('iskierki', 'wstega', 'final')[card]}", picture, PICTURE_TOP)
        if name not in ("sakura", "galaktyka", "feniks"):
            glyph(SWATCHES + i, f"{name}_wzor", swatch(name, PATTERNS[0][0]), SWATCH_TOP)
    glyph(CHOSEN, "wybrany", chosen(), SWATCH_TOP)
    for i, paint in enumerate(BUTTON_PICTURES):
        glyph(BUTTONS + i, f"przycisk_{i}", paint(), BUTTON_TOP)
    for i, paint in enumerate(TRIAL_PICTURES):
        whole = paint()  # wider than a character can be
        for half in range(2):
            glyph(TRIALS + 2 * i + half, f"proba_{i}{half}", whole.crop((s(44 * half), 0, s(44 * half + 44), whole.height)), TRIAL_TOP)
    plate = Image.new("RGBA", (s(17), s(17)), CLEAR)
    plate.alpha_composite(trail_plate())
    glyph(TRAIL, "slad", plate, 108)
    digits = M.number_strip(6, 8, M.DIGIT_CAP, M.DIGIT_ADVANCE).crop((0, 0, s(60), s(8)))
    assert M.CHARSET.startswith("0123456789")
    for first, top in ((PRICE, BUTTON_TOP + 2), (BALANCE, 22)):
        glyph(first, f"cyfry_{top}", digits.copy(), top, "".join(chr(first + i) for i in range(10)))
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    with open(os.path.join(ROOT, "font", FONT + ".json"), "w", encoding="utf-8") as f:
        json.dump({"providers": providers}, f, indent=2, ensure_ascii=False)
        f.write("\n")


# ---- the preview -----------------------------------------------------------------------------------


def shown(style, element, states, trial, mcoins, trail=False):
    """The window as the game draws it: the pattern's number, the element of the weapon, states of the buttons."""
    image = window()
    look = PATTERNS[style][1] or element
    for i, picture in enumerate(pictures(look)):
        image.alpha_composite(picture, (s(card_x(i)), s(PICTURE_TOP)))
        state, price = states[i]
        image.alpha_composite(BUTTON_PICTURES[state](), (s(button_x(i)), s(BUTTON_TOP)))
        if state < 3:
            right = button_x(i) + BUTTON[0] - (10 if state == 2 else 20)
            M._write(image, str(price), right, BUTTON_TOP + 2, ("#FFFFFF", "#FF7C86", "#FFFFFF")[state], "right", M.DIGIT_ADVANCE,
                     M.DIGIT_CAP)
    image.alpha_composite(swatch(element, PATTERNS[0][0]), (s(swatch_x(PATTERNS[0][2])), s(SWATCH_TOP)))
    image.alpha_composite(chosen(), (s(swatch_x(PATTERNS[style][2])), s(SWATCH_TOP)))
    M._write(image, f"{mcoins:,}".replace(",", " "), 156, 22, "#F6C453", "right", M.DIGIT_ADVANCE, M.DIGIT_CAP)
    door = Image.open(os.path.join(ROOT, "textures", "item", "gui", "back.png")).convert("RGBA")
    image.alpha_composite(door.resize((s(16), s(16)), Image.LANCZOS), (s(8), s(108)))
    image.alpha_composite(TRIAL_PICTURES[trial](), (s(TRIAL_X), s(TRIAL_TOP)))
    if trail:
        image.alpha_composite(trail_plate(), (s(26), s(108)))
    return image


def preview(path):
    windows = [shown(1, "smok", ((0, 200), (3, 100), (1, 150)), 0, 140),
               shown(0, "lod", ((3, 0), (3, 0), (2, 150)), 2, 1250, True),
               shown(2, "smok", ((3, 0), (4, 0), (3, 0)), 3, 25),
               shown(3, "ogien", ((0, 200), (0, 100), (0, 150)), 1, 1234567)]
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
