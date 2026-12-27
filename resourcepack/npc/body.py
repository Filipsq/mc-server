"""Materials and parts of people for the figures in this folder, on top of the tools of the armour (legendy_armor_kit.py)."""

import math

import numpy as np

import legendy_armor_kit as kit
import legendy_armorer                      # noqa: F401  (plate, beard, apron)
from legendy_armor_kit import Piece, _axis, _blend, _forged, _hex, _weave, along, turned, unit


def _plaid(base, stripe, light, cell=8):
    """A checked shirt."""
    def paint(x, y, rng):
        a, b = x % cell < cell // 2, y % cell < cell // 2
        c = _hex(stripe) if a and b else _blend(_hex(base), _hex(stripe), .5) if a or b else _hex(base)
        if x % cell == 1 or y % cell == 1:
            c = _blend(c, _hex(light), .35)
        return _blend(c, _hex(stripe), rng.random() * .12)
    return paint


def _striped(a, b, wide=4, down=True):
    def paint(x, y, rng):
        c = _hex(a) if (x if down else y) // wide % 2 else _hex(b)
        return _blend(c, (0, 0, 0), rng.random() * .08)
    return paint


def _straw(base, dark, light):
    """Woven straw."""
    def paint(x, y, rng):
        c = _hex(base) if (x // 2 + y // 2) % 2 else _hex(dark)
        if (x + y) % 5 == 0:
            c = _blend(c, _hex(light), .55)
        return _blend(c, _hex(dark), rng.random() * .25)
    return paint


def _written(paper, ink):
    """A page with lines of writing."""
    def paint(x, y, rng):
        c = _hex(paper)
        if y % 3 == 1 and (x * 7 + y * 5) % 11 > 2:
            c = _blend(c, _hex(ink), .7)
        return _blend(c, _hex(ink), rng.random() * .06)
    return paint


def _barky(base, dark, light):
    def paint(x, y, rng):
        c = _blend(_hex(base), _hex(dark), .75 if (x + (y // 5)) % 4 == 0 else rng.random() * .25)
        return _blend(c, _hex(light), .4) if (x * 5 + y * 3) % 17 == 0 else c
    return paint


kit.STILL.update({
    # skin
    "peach": (_forged("e9b189", "cd8c66", "ffd6b4"), .18), "peach_d": (_forged("d9906c", "b87050", "f0b490"), .18),
    "tanned": (_forged("c0835a", "9c6240", "dca67c"), .18), "tanned_d": (_forged("a56744", "824c30", "c0835a"), .18),
    "umber": (_forged("7f4e34", "5e3622", "a26a4a"), .18), "umber_d": (_forged("673c27", "4a2818", "7f4e34"), .18),
    "gobl": (_forged("82b544", "5c8a2e", "aedb6a"), .20), "gobl_d": (_forged("638f34", "456a22", "82b544"), .20),
    "lips": (_forged("b9504e", "8f3a3c", "d8726c"), .10),
    # hair
    "h_black": (_weave("35303f", "1d1a26", "5a5468", 4), .24), "h_brown": (_weave("704828", "472a16", "9c6c40", 4), .24),
    "h_blond": (_weave("e4b656", "b07e2c", "ffe08c", 4), .24), "h_blond_d": (_weave("c08e36", "8c621e", "e4b656", 4), .24),
    "h_white": (_weave("e8e6ee", "b4b0c4", "ffffff", 4), .22), "h_white_d": (_weave("c0bccc", "8e8aa2", "e8e6ee", 4), .22),
    "h_red": (_weave("d8602c", "9a3a16", "ff9654", 4), .24), "h_red_d": (_weave("ac4620", "742a10", "d8602c", 4), .24),
    "h_teal": (_weave("2cb4a4", "177466", "7cf0dc", 4), .24), "h_plum": (_weave("7c4aa8", "4e2a72", "b07ce0", 4), .24),
    "h_grey": (_weave("8d8f9c", "62646f", "b9bbc8", 4), .24), "h_grey_d": (_weave("6b6d7a", "484a55", "8d8f9c", 4), .24),
    # cloth
    "red": (_weave("c23a38", "8a2228", "e8685c", 6), .24), "red_d": (_weave("8e2630", "5e141e", "b83c40", 6), .24),
    "blue": (_weave("3a68c4", "24428c", "72a0f0", 6), .24), "blue_d": (_weave("28468e", "182c60", "4a72c0", 6), .24),
    "green": (_weave("3f8a4c", "265c34", "78c07e", 6), .24), "green_d": (_weave("2b6238", "194024", "4c9458", 6), .24),
    "mossy": (_weave("5c7c38", "3c5624", "8cb05c", 6), .26), "mossy_d": (_weave("42602a", "2a401a", "64883e", 6), .26),
    "ochre": (_weave("d69a3a", "a06c1e", "f8cc74", 6), .24), "ochre_d": (_weave("a87024", "784c12", "d69a3a", 6), .24),
    "teal": (_weave("22958c", "14625e", "5cd0c0", 6), .24), "teal_d": (_weave("176a66", "0e4442", "2c9a90", 6), .24),
    "violet": (_weave("6844a8", "442872", "9a74dc", 6), .24), "violet_d": (_weave("482c7c", "2e1a54", "6844a8", 6), .24),
    "white": (_weave("eef0f6", "bcc2d4", "ffffff", 6), .18), "white_d": (_weave("c8cddc", "969eb6", "eef0f6", 6), .20),
    "sand": (_weave("dcc49a", "ae9264", "f6e6c4", 6), .24), "sand_d": (_weave("b2966a", "846a44", "dcc49a", 6), .24),
    "grey": (_weave("6d7284", "4a4e5e", "959bb0", 6), .24), "grey_d": (_weave("4b4f60", "31343f", "6d7284", 6), .24),
    "dark": (_weave("3a3646", "221f2c", "5c566e", 6), .22), "dark_d": (_weave("282532", "16141d", "3e3a4c", 6), .22),
    "denim": (_weave("4a6a9a", "30486e", "7c9ccc", 3), .24), "denim_d": (_weave("344e76", "20334f", "4a6a9a", 3), .24),
    "plaid": (_plaid("c43a30", "3c1c22", "f07c5c"), .24), "plaid_g": (_plaid("4f8c4a", "1f3a2c", "8cc878"), .24),
    "stripes": (_striped("f2ecdc", "3f7ac0", 3), .20), "stripes_r": (_striped("f2ecdc", "cc4440", 3), .20),
    "stripes_h": (_striped("f2ecdc", "3f7ac0", 3, False), .20),
    # things
    "strawy": (_straw("e2bc62", "b48a38", "fbe49a"), .24), "strawy_d": (_straw("bc9444", "8a6826", "e2bc62"), .24),
    "paper": (_forged("f0e2c0", "d0bc90", "fffaea"), .14), "page": (_written("f4e8cc", "6a4a34"), .10),
    "barky": (_barky("7a5638", "4c3220", "a47a50"), .28), "barky_d": (_barky("5a3e28", "362416", "7a5638"), .28),
    "plank": (_barky("c08c50", "94653a", "e0b478"), .24), "plank_d": (_barky("946638", "6c4724", "c08c50"), .24),
    "hide": (_forged("8a5632", "5f3820", "b47c50"), .26), "hide_d": (_forged("5f3a22", "402414", "845230"), .26),
    "hide_k": (_forged("40343a", "281f25", "645560"), .26), "stone": (_forged("8b8c94", "63646e", "b6b8c0"), .28),
    "stone_d": (_forged("62636d", "43444e", "8b8c94"), .28), "ash": (_forged("4c464e", "302b33", "746c76"), .30),
    "ash_d": (_forged("383239", "221d24", "5a525c"), .28), "goldy": (_forged("f0b83a", "b47c18", "fff0a0"), .28),
    "goldy_d": (_forged("c48c22", "8c5c0e", "f0b83a"), .28), "ironly": (_forged("9aa4b4", "6c7686", "dce4f0"), .28),
    "ironly_d": (_forged("667080", "464e5c", "9aa4b4"), .28), "coppery": (_forged("c8744a", "904a2c", "f0a880"), .28),
    "ball_w": (_forged("f4f2ec", "d0cdc8", "ffffff"), .16), "ball_b": (_forged("2f7ce0", "1d56a8", "78b4ff"), .16),
    "ball_y": (_forged("ffc83a", "d89a18", "ffec94"), .16), "pinky": (_forged("ff8fa8", "d8607c", "ffc4d0"), .16),
    "leafy": (_weave("5ea83c", "3c7626", "9ada68", 4), .26), "leafy_d": (_weave("41802a", "285518", "5ea83c", 4), .26),
    "autumn": (_weave("dc7a2a", "a04c14", "ffb050", 4), .26), "berry": (_forged("e03c48", "a41e30", "ff8c88"), .14),
    "amber": (_forged("ffaa2c", "d87a0c", "ffe08c"), .10), "chick": (_weave("ffd84a", "e8ac20", "fff4a0", 4), .16),
    "owl": (_weave("9a7450", "6a4c32", "cca67c", 4), .24), "owl_l": (_weave("e4d0ac", "b89e78", "fff4d8", 4), .20),
    "raven": (_weave("2c2a3a", "16151f", "545070", 4), .22), "wool": (_forged("f0ebe0", "cfc8b8", "ffffff"), .18),
    "feather_c": (_weave("f4f0e4", "c8c0b0", "ffffff", 3), .2), "glass_c": (_forged("bfeef4", "8fd0de", "ffffff"), .08), "ruby_c": (_weave("b8283c", "7c1428", "e85a64", 6), .24),
    # eyes
    "i_blue": (_forged("3a7ee0", "2458b0", "80b4ff"), .10), "i_green": (_forged("3da05a", "24703c", "80e098"), .10),
    "i_brown": (_forged("7a4a26", "52300f", "a87040"), .10), "i_gold": (_forged("e8a020", "b07010", "ffd868"), .10),
    "i_violet": (_forged("8a4ae0", "5c28a8", "c498ff"), .10), "i_teal": (_forged("1fa8a0", "107068", "70f0e4"), .10),
})
kit.SOFT.update(name for name in kit.STILL if name[:2] in ("h_", "i_"))
kit.SOFT.update(("peach", "peach_d", "tanned", "tanned_d", "umber", "umber_d", "gobl", "gobl_d", "lips", "red", "red_d", "blue", "blue_d",
                 "green", "green_d", "mossy", "mossy_d", "ochre", "ochre_d", "teal", "teal_d", "violet", "violet_d", "white", "white_d",
                 "sand", "sand_d", "grey", "grey_d", "dark", "dark_d", "denim", "denim_d", "plaid", "plaid_g", "stripes", "stripes_r",
                 "stripes_h", "ruby_c", "leafy", "leafy_d", "autumn", "berry", "chick", "owl", "owl_l", "raven", "wool", "ball_w", "ball_b", "ball_y"))


def v(*a):
    return np.array(a, float)


def rod(p, mat, a, b, wide, deep=None, more=0., side=(0, 0, 1), roll=0, pair=False, soft=False):
    """A box from a to b."""
    a, b = np.array(a, float), np.array(b, float)
    return p.box(mat, (a + b) / 2, (wide, float(np.linalg.norm(b - a)) + more, deep or wide), along(b - a, side, roll), pair, soft=soft)


def tube(p, mat, a, b, r, more=0., side=(0, 0, 1)):
    """A round rod from a to b."""
    a, b = np.array(a, float), np.array(b, float)
    return p.round(mat, (a + b) / 2, r, float(np.linalg.norm(b - a)) + more, along(b - a, side))


def bell(p, mat, a, b, r0, r1, hem=None, inner="dark_d"):
    """A wide sleeve from a to b, round, dark inside."""
    a, b = np.array(a, float), np.array(b, float)
    m, way = along(b - a), b - a
    for i, t in enumerate((.16, .5, .82)):
        p.round(mat, a + way * t, r0 + (r1 - r0) * (t + .1) ** 1.3, float(np.linalg.norm(way)) * .37, m)
    p.round(hem or mat, b - unit(way) * .3, r1 + .25, .9, m).round(inner, b + unit(way) * .12, r1 - .55, .3, m)
    return p


def ball(p, mat, at, r, m=None):
    """Something round: three slabs through each other."""
    m, at = np.eye(3) if m is None else m, np.array(at, float)
    p.round(mat, at, r, r * 1.05, m)
    for s in (-1, 1):
        p.round(mat, at + m @ v(0, s * r * .68, 0), r * .74, r * .46, m)
    return p


def mirrored(piece):
    out = Piece()
    out.boxes = [b.mirrored() for b in piece.boxes]
    return out


# ---- arms and hands --------------------------------------------------------------------------------


def _grip(fore, grip):
    """The turn of a closed hand: the arm comes from +y, what it holds runs along -z."""
    z = -unit(grip)
    y = -np.array(fore, float)
    y = y - (y @ z) * z
    y = unit(y if np.linalg.norm(y) > 1e-3 else np.cross(z, (1, 0, 0)))
    return np.stack([np.cross(y, z), y, z], 1)


def fist(at, fore, grip, mat, knuckles=None, k=1.):
    """A right hand closed around something: at: the middle of it, fore: where the arm points, grip: where the thumb is."""
    p = Piece()
    p.box(mat, (.5, .15, 0), (3.5 * k, 3.1 * k, 4.1 * k))
    for i, z in enumerate((-1.5, -.5, .5, 1.5)):
        p.box(mat, (-.7 * k, -1.15 * k, z * k), (2.9 * k, 1.9 * k, .94 * k), (0, 0, 4 + i))
        if knuckles:
            p.box(knuckles, (2.05 * k, -.8 * k, z * k), (1.1 * k, 1.9 * k, .84 * k), (0, 0, 8))
    p.box(mat, (-.9 * k, .9 * k, -1.9 * k), (1.7 * k, 1.5 * k, 2 * k), (0, 18, 0))
    return p.moved(at, _grip(fore, grip))


def palm(at, fore, up, mat, curl=14, k=1., thumb=38):
    """An open right hand: fore: where the fingers point, up: where the palm looks, thumb: how far it stands out."""
    p = Piece()
    p.box(mat, (0, 0, .6), (3.7 * k, 1.5 * k, 3.4 * k))
    for i, x in enumerate((-1.4, -.47, .47, 1.4)):
        long = (2.4, 2.9, 2.8, 2.1)[i] * k
        p.box(mat, (x * k, .1, -1.1 * k - long / 2), (.88 * k, 1.05 * k, long), (curl, 0, 0))
    p.box(mat, (-2.3 * k, .3, .2), (1 * k, 1.1 * k, 2.4 * k), (curl, thumb, 0))
    z = -unit(fore)
    y = np.array(up, float)
    y = unit(y - (y @ z) * z)
    return p.moved(at, np.stack([np.cross(y, z), y, z], 1))


def arm(s, e, h, up="linen", low=None, skin="peach", grip=(0, 0, -1), w=4.4, cuff=None, hand=None, knuckles=None, flat=None,
        left=False, rolled=False, cap=True, k=1., wide=0., band=None):
    """An arm from the shoulder joint s over the elbow e to the middle of the hand h.

    up, low: what covers the upper and the lower arm (low None: the same; the name of the skin: bare); cuff: the hem at the
    wrist; hand: a glove; grip: where a held thing points, thumb first; flat: an open hand instead, its palm looks there;
    rolled: the sleeve ends in a roll over the elbow; wide: how much a wide sleeve opens towards the hand; band: a bracelet."""
    if left:
        flip = v(-1, 1, 1)
        return mirrored(arm(s * flip, e * flip, h * flip, up, low, skin, grip * flip, w, cuff, hand, knuckles,
                            None if flat is None else flat * flip, False, rolled, cap, k, wide, band))
    s, e, h, grip = (np.array(x, float) for x in (s, e, h, grip))
    p, low, glove = Piece(), low or up, hand or skin
    fore, over = unit(h - e), unit(e - s)
    wrist = h - fore * (1.5 if flat is None else 1.4) * k
    if cap:
        p.box(up, s + over * .2, (w + .9, w * .95, w + 1), along(over))
        p.box(up, s - over * 1.7, (w * .82, w * .5, w * .86), along(over))
    rod(p, up, s, e, w, w + .1, 1)
    p.box(low if not rolled else up, e, (w * .98, w * .92, w * 1.02), along(fore + over))
    if rolled:
        rod(p, up, e + fore * .6, e + fore * 2, w + .9, w + 1)
        rod(p, up, e + fore * 1.6, e + fore * 2.6, w + .4, w + .5)
    if wide:
        bell(p, low, e + (wrist - e) * .1, e + (wrist - e) * .8, w * .55, (w + wide) * .55, cuff)
        rod(p, glove, e + (wrist - e) * .5, wrist, w - 1.6)
    else:
        rod(p, low, e, wrist - fore * (.5 if cuff else 0), w - .3, w - .2, .3)
        rod(p, low, e + fore * .8, e + (wrist - e) * .55, w + .15, w + .2)
        if cuff:
            rod(p, cuff, wrist - fore * 1.4, wrist, w + .5, w + .6)
    if band:
        rod(p, band, wrist - fore * 3.4, wrist - fore * 2.4, w + .4, w + .5)
    if flat is None:
        return p.extend(fist(h, fore, grip, glove, knuckles, k))
    return p.extend(palm(h, fore, flat, glove, k=k))


# ---- legs and trunk --------------------------------------------------------------------------------


def boot(p, x, z=0., toe=-7, mat="hide", sole="hide_k", high=5.2, w=4.6, cuff=None, buckle=None, cap=None):
    """A pair of boots."""
    t = (0, toe, 0)
    p.box(sole, (x, .45, z - 1.1), (w + .3, .9, 7.8), t, True)
    p.box(mat, (x, 1.75, z - 1.5), (w - .1, 2, 6.6), t, True).box(mat, (x, 2.5, z - 2.2), (w - .5, 1.4, 4.6), (14, toe, 0), True)
    p.box(mat, (x, high / 2 + .8, z + .7), (w, high - .6, w + .2), t, True)
    if cap:
        p.box(cap, (x + .1, 1.7, z - 4.1), (w + .2, 2, 2), t, True)
    if cuff:
        p.box(cuff, (x, high + .1, z + .7), (w + 1.2, 1.5, w + 1.4), t, True)
    if buckle:
        p.box("hide_k", (x, 3.5, z + .3), (w + .3, .9, w + 1), t, True).box(buckle, (x, 3.5, z - 2.35), (1.5, 1.3, .6), t, True)
    return p


def legs(p, x, hip, mat, foot=4., w=4.6, d=5, knee=None, z=0.):
    """A pair of trouser legs from the boots to the hip."""
    rod(p, mat, (x, foot, z + .5), (x * .93, hip, z), w, d, pair=True)
    p.box(mat, (x, foot + .8, z + .5), (w + .6, 1.6, d + .6), (0, -6, 0), True)
    p.box(mat, (0, hip - .5, z), (x * 2 + w * .7, 3, d + .5))
    if knee:
        p.box(knee, (x * .97, (foot + hip) / 2 + .2, z - d / 2 + .1), (w * .72, 2.8, 1), (0, -4, 0), True)
    return p


def trunk(p, mat, y0, y1, w, d, belly=0., chest=0., back=None):
    """A body from the waist to the shoulders in three slabs, a little round in front."""
    h = y1 - y0
    p.box(mat, (0, y0 + h * .17, -belly * .3), (w * .95, h * .36, d + belly))
    p.box(mat, (0, y0 + h * .5, -belly * .25), (w, h * .42, d + .4 + belly * .8))
    p.box(back or mat, (0, y0 + h * .8, 0), (w * 1.04, h * .4, d + .2))
    if chest:
        p.box(mat, (w * .24, y0 + h * .7, -d / 2 - chest * .3), (w * .5, h * .44, chest + 1), (-6, 10, 0), True)
    return p


def buttons(p, mat, x, ys, z, r=.9):
    for y in ys:
        p.box(mat, (x, y, z), (r, r, .7))
    return p


# ---- heads: 0,0,0 is the neck ----------------------------------------------------------------------


def head(skin="peach", iris="i_brown", brow="h_brown", size=(8.8, 8.4, 8.4), eye=(2.2, 5.1), big=1., smile=.6, nose=(1.9, 2, 1.7),
         lashes=None, angry=0., blush=True, ears=True, lid=None, mouth="lips"):
    """A face. eye: where the right one is; big: their size; smile: how far the corners of the mouth go up; angry: how far the
    brows lean towards the nose."""
    p, d = Piece(), skin + "_d"
    w, h, t = size
    f, (ex, ey) = -t / 2, eye
    p.box(skin, (0, h / 2 + .4, 0), size)
    p.box(skin, (0, 1.5, f + .4), (w * .62, 2.4, 1.4), (-5, 0, 0))                      # chin
    p.box(skin, (0, -.2, .3), (4.6, 2.4, 4.4))                                          # neck
    a, b = 2.3 * big, 2.1 * big
    p.box("bright", (ex, ey, f - .05), (a, b, .4), whole=True, pair=True)
    p.box(iris, (ex - .22, ey - .1, f - .22), (1.35 * big, 1.75 * big, .3), pair=True)
    p.box("black", (ex - .26, ey - .1, f - .3), (.75 * big, 1.05 * big, .3), pair=True)
    p.box("bright", (ex + .16, ey + .42, f - .42), (.55, .55, .2), whole=True, pair=True)
    p.box(lid or d, (ex, ey + b / 2 + .18, f - .12), (a + .35, .55, .7), (0, 0, -angry * .5), True)
    if lashes:
        p.box(lashes, (ex + .15, ey + b / 2 + .05, f - .4), (a + .5, .5, .5), (0, 0, 5), True)
        p.box(lashes, (ex + a / 2 + .4, ey + b / 2 - .05, f - .3), (.7, .5, .5), (0, 0, 30), True)
    if brow:
        p.box(brow, (ex + .1, ey + b / 2 + 1.25, f - .35), (a + .7, .85, .9), (0, 0, angry), True)
    if nose:
        nw, nh, nd = nose
        p.box(skin, (0, ey - 1.1, f - nd / 2 + .2), (nw * .8, nh + .4, nd * .7), (12, 0, 0))
        p.box(d, (0, ey - 1.8, f - nd / 2 - .05), (nw, nh * .62, nd), (8, 0, 0))
    if mouth:
        y = ey - 3.25
        p.box("black", (0, y, f - .12), (2.2, .5, .4))
        p.box("black", (1.4, y + smile * .42, f - .1), (1.2, .5, .4), (0, 0, smile * 38), True)
        p.box(mouth, (0, y - .5, f - .16), (1.8, .5, .5))
    if blush:
        p.box(d, (ex + 1.1, ey - 1.75, f - .05), (1.5, .9, .3), pair=True)
    if ears:
        p.box(skin, (w / 2 + .35, ey - .4, .4), (1.1, 2.5, 1.9), (0, -12, 0), True).box(d, (w / 2 + .75, ey - .4, .2), (.5, 1.4, .9), (0, -12, 0), True)
    return p


def spectacles(p, frame, glass, at=(2.3, 5.1, -4.7), r=1.75, tilt=(88, 0, 0)):
    """A pair of round glasses."""
    x, y, z = at
    for s in (-1, 1):
        p.round(frame, (x * s, y, z), r + .45, .7, tilt)
        p.round(glass, (x * s, y, z - .2), r, .6, tilt)
    p.box(frame, (0, y + .3, z), (1.6, .6, .6)).box(frame, (x + r + .3, y + .2, z / 2 + .2), (.6, .6, abs(z) + .4), pair=True)
    return p


def braid(p, mat, points, wide, thin, n=6, tie="goldy", pair=False):
    """A plait: knots that get smaller, a ring at its end, a tuft."""
    spots = p.path(points, n)
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        w = wide + (thin - wide) * i / max(1, n - 1)
        m = along(b - a)
        for s in (-1, 1):
            p.box(mat, (a + b) / 2 + m @ v(s * w * .22, 0, 0), (w * .72, float(np.linalg.norm(b - a)) * 1.25, w * .86), m @ _axis("z", 24 * s), pair)
    m = along(spots[-1] - spots[-2])
    p.box(tie, spots[-1], (thin * 1.1, .9, thin * 1.1), m, pair)
    return p.box(mat, spots[-1] + m @ v(0, 1.4, 0), (thin * .9, 2.2, thin * .8), m, pair)


def feather(p, mats, points, wide=2.2, n=6, side=(1, 0, 0)):
    """A long feather along a curve."""
    spots = p.path(points, n)
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        t = i / max(1, n - 1)
        w = wide * (.55 + .9 * math.sin(math.pi * (.2 + t * .75)))
        p.box(mats[min(len(mats) - 1, int(t * len(mats)))], (a + b) / 2, (w, float(np.linalg.norm(b - a)) + .4, .55), along(b - a, side), soft=True)
    return p


def brim(p, mat, at, r, thick=.9, tilt=(0, 0, 0), droop=0., n=10):
    """The brim of a hat: a round slab, and with droop an edge that hangs."""
    p.round(mat, at, r, thick, tilt)
    if droop:
        for i in range(n):
            a = 2 * math.pi * i / n
            p.box(mat, v(*at) + turned(*tilt) @ v(math.sin(a) * r * .97, -droop * .3, math.cos(a) * r * .97), (r * .68, thick * .95, 2.6),
                  turned(*tilt) @ _axis("y", math.degrees(a)) @ _axis("x", 24 + 6 * (i % 2)))
    return p


def leaf(p, mat, at, way, long=3., wide=1.8, up=(0, 1, 0), pair=False):
    """One leaf that grows from `at`."""
    way = unit(way)
    at = np.array(at, float)
    m = along(way, up)
    p.box(mat, at + way * long * .38, (wide, long * .62, .45), m, pair, soft=True)
    return p.box(mat, at + way * long * .68, (wide * .7071, wide * .7071, .42), m @ _axis("z", 45), pair, soft=True)
