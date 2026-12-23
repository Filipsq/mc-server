"""Shapes of the companions of the shining geode: amethyst, teal, quartz and gold. See `legendy_companion_attacks.py`.

Hard things are built of boxes: crystals that taper towards their tip, rock, gold. Their skin comes from two pictures all
of them share, `geoda_barwy` (patches of colour) and `geoda_krysztal` (four long faces of a crystal, side by side).
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, bands, blur, box, cracks, drawn, fbm, flat, grid, halo, mirrored, noise, over, paint, pen, plane, puff,
                                sheet_of, shining, spline, standing, star, swatches, tone)

# From the faint outer edge to the hot core.
AMETHYST = ((0, 46, 14, 104, 0), (.12, 62, 24, 132, .55), (.32, 112, 58, 196, .92), (.54, 170, 108, 246, 1), (.76, 222, 180, 255, 1), (1, 255, 246, 255, 1))
TEAL = ((0, 6, 60, 84, 0), (.12, 12, 82, 108, .55), (.32, 28, 150, 164, .92), (.54, 74, 214, 212, 1), (.76, 168, 250, 240, 1), (1, 250, 255, 255, 1))
ROSE = ((0, 110, 20, 104, 0), (.12, 140, 34, 128, .55), (.32, 212, 84, 196, .92), (.54, 248, 138, 234, 1), (.76, 255, 200, 248, 1), (1, 255, 250, 255, 1))
GOLD = ((0, 110, 60, 8, 0), (.14, 146, 84, 14, .6), (.38, 216, 146, 34, .95), (.64, 250, 200, 78, 1), (.86, 255, 236, 156, 1), (1, 255, 253, 232, 1))
QUARTZ = ((0, 120, 104, 170, 0), (.12, 142, 126, 194, .5), (.34, 188, 174, 228, .92), (.58, 224, 214, 250, 1), (.8, 246, 240, 255, 1), (1, 255, 255, 255, 1))

# Patches of `geoda_barwy`.
DEEP, DARK, MID, BRIGHT, LIGHT, PALE, TEALDARK, TEALED, SHINE, PINK, BLUSH, GILT, GILTED, ROCK, STONE, WHITE = range(16)
COLOURS = ((52, 28, 96), (84, 46, 150), (124, 72, 204), (166, 108, 244), (206, 164, 255), (238, 222, 255), (26, 112, 130), (58, 196, 200),
           (150, 252, 242), (240, 128, 232), (255, 200, 250), (222, 156, 44), (255, 222, 126), (66, 58, 84), (108, 98, 130), (238, 234, 252))


# ---------------------------------------------------------------- what they share

SKINS = (((82, 42, 146), (152, 96, 240), (212, 168, 255), (250, 238, 255)), ((20, 108, 132), (62, 204, 212), (156, 250, 242), (240, 255, 253)),
         ((168, 154, 210), (222, 214, 246), (248, 244, 255), (255, 255, 255)), ((158, 54, 152), (244, 124, 232), (255, 194, 248), (255, 242, 253)))
VIOLET, SEA, CLEAR, ROSY = range(4)


def geoda_krysztal():
    """Four long faces of a crystal, side by side: dark at the root, bright at the tip, light along the edges."""
    w, h = 16, 64
    out = np.zeros((h, 4 * w, 4))
    y, x = np.mgrid[0:h, 0:w]
    up = 1 - (y + .5) / h
    for k, (root, body, lit, edge) in enumerate(SKINS):
        rgb = np.zeros((h, w, 3))
        t = np.round(np.clip(up * 1.1, 0, 1) * 7) / 7
        for i in range(3):
            rgb[..., i] = np.interp(t, (0, .45, 1), (root[i], body[i], lit[i]))
        slope = (x + y * .5 + 5 * k) % 24
        rgb = np.where(((slope < 3) & (x > 1) & (x < 14))[..., None], rgb * .8 + np.array(lit) * .2, rgb)
        rgb = np.where(((x > 9) & (x < 15))[..., None], rgb * .84, rgb)  # the face turned away from the light
        rgb = np.where(((x == 3) | (x == 4) & (y % 9 < 5))[..., None] & (up > .22)[..., None], rgb * .5 + np.array(edge) * .5, rgb)
        rgb = np.where(((x == 0) | (x == w - 1))[..., None], rgb * .35 + np.array(edge) * .65 * (.55 + .45 * up[..., None]), rgb)
        out[:, k * w:(k + 1) * w, :3] = np.clip(rgb, 0, 255) / 255
        out[:, k * w:(k + 1) * w, 3] = 1
    return out


def faced(frm, to, skin, top=0.0, bottom=1.0, turn=None, origin=None, glow=False):
    """A box with the skin of a crystal; `top` and `bottom` are the heights of the picture on it, 0 the tip and 1 the root."""
    u = skin * 4
    side = [u, round(top * 16, 3), u + 4, round(bottom * 16, 3)]
    faces = {way: {"uv": list(side), "texture": "#k", "tintindex": 0} for way in ("north", "south", "east", "west")}
    faces["up"] = {"uv": [u + 1, round(top * 16, 3), u + 3, round(min(16, top * 16 + 1.5), 3)], "texture": "#k", "tintindex": 0}
    faces["down"] = {"uv": [u + 1, round(max(0, bottom * 16 - 1.5), 3), u + 3, round(bottom * 16, 3)], "texture": "#k", "tintindex": 0}
    element = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "faces": faces, "shade": False, "light_emission": 15}
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [round(c, 3) for c in (origin or (8, 8, 8))]}
    return element


def crystal(x, z, wide, tall, turn=None, skin=VIOLET, foot=8.0, deep=.06, origin=None):
    """A crystal that grows upwards from its foot and tapers in three steps; `turn` is (axis, angle) around its foot."""
    made = []
    for low, high, k in ((-deep, .7, 1), (.66, .87, .66), (.84, 1, .32)):
        half = wide * k / 2
        made.append(faced((x - half, foot + low * tall, z - half), (x + half, foot + high * tall, z + half), skin, 1 - high, 1 - max(0, low), turn, origin or (x, foot, z)))
    return made


def hanging(x, z, wide, tall, turn=None, skin=VIOLET, foot=8.0):
    """The same with its tip down."""
    made = []
    for low, high, k in ((-.06, .7, 1), (.66, .87, .66), (.84, 1, .32)):
        half = wide * k / 2
        e = faced((x - half, foot - high * tall, z - half), (x + half, foot - low * tall, z + half), skin, 1 - high, 1 - max(0, low), turn, (x, foot, z))
        for way in ("north", "south", "east", "west"):
            u0, v0, u1, v1 = e["faces"][way]["uv"]
            e["faces"][way]["uv"] = [u0, v1, u1, v0]
        made.append(e)
    return made


def both(parts):
    """These boxes and their mirror image: a pair of eyes, arms, horns."""
    return parts + mirrored(parts)


def splinter(skin):
    """A piece that flies off: thin at both ends."""
    return [faced((6.6, 5.4, 6.8), (9.4, 10.8, 9.2), skin, .3, .8, ("z", 15)), faced((7.1, 10.4, 7.2), (8.9, 14, 8.8), skin, 0, .3, ("z", 15)),
            faced((7.2, 2.4, 7.3), (8.8, 5.8, 8.7), skin, .7, 1, ("z", 15))]


def geoda_rysy():
    """Broken ground with violet light in it, and small crystals where the cracks meet."""
    n = 96
    dark = tone(np.round(np.clip(cracks(n, 31, 2.7, cells=(4, 7, 9, 11)), 0, 1) * 4) / 4, (26, 14, 46), .92)
    line = cracks(n, 31, 1.35, cells=(4, 7, 9, 11))
    out = over(paint(np.maximum(line * .74, blur(cracks(n, 31, 1.9, cells=(4, 7, 9, 11)), 2) * .5), AMETHYST, 10), dark)
    u, v = grid(n)
    rng = np.random.default_rng(3)
    for k in range(11):
        a, away = TURN * (k + rng.uniform(-.3, .3)) / 11, rng.uniform(.24, .8)
        x, y, size, lean = away * math.cos(a), away * math.sin(a), rng.uniform(.05, .085), a + .3
        s, t = (u - x) * math.cos(lean) + (v - y) * math.sin(lean), -(u - x) * math.sin(lean) + (v - y) * math.cos(lean)
        off = np.abs(s) / (size * 1.7) + np.abs(t) / size
        out = over(paint(np.where(off < 1, np.where(t < 0, .92, .56), 0), TEAL if k % 3 == 0 else AMETHYST, 8), out)
    return out


def geoda_pyl():
    """Glittering dust."""
    n = 48
    out = puff(n, 17, ((0, 96, 78, 140, 0), (.2, 116, 96, 164, .5), (.6, 172, 152, 214, .8), (1, 240, 230, 255, .95)), 10)
    rng = np.random.default_rng(5)
    for _ in range(9):
        x, y = rng.integers(10, 38, 2)
        out[y, x] = (1, 1, 1, 1)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            out[y + dy, x + dx] = (.78, .98, 1, .9)
    return out


def geoda_blysk():
    """The flash of a blow on crystal: violet rays, teal ones between them."""
    return over(star(AMETHYST, 21, 7, 64), star(TEAL, 8, 9, 64))


# ---------------------------------------------------------------- 120 the crystal panther and her reflections

def panther():
    """A panther of crystal in the middle of a leap, her claws ahead."""
    parts = [box((5, 9, 4), (11, 13.6, 16), MID), box((4.6, 8.6, 1), (11.4, 14.2, 8), BRIGHT), box((4.8, 8.8, 11.4), (11.2, 14, 17.4), MID),
             box((5.4, 7.9, 3), (10.6, 9, 14), LIGHT), box((6, 11.4, -2), (10, 15.4, 2.4), MID, ("x", -14), origin=(8, 13, 2)),
             box((5, 12.4, -7), (11, 17.4, -1.4), BRIGHT), box((6.2, 13, -9.6), (9.8, 15, -7), LIGHT), box((7.2, 14.4, -10), (8.8, 15.3, -9.5), DEEP),
             box((6.4, 10.9, -8.8), (9.6, 12, -4), LIGHT, ("x", 16), origin=(8, 12, -4)), box((6.4, 12.3, -9.2), (9.6, 13.1, -7), WHITE),
             box((4.95, 15, -7.1), (6.6, 16.1, -6.4), SHINE, glow=True), box((9.4, 15, -7.1), (11.05, 16.1, -6.4), SHINE, glow=True),
             box((7.2, 16.4, -7.2), (8.8, 18, -6.2), SHINE, ("z", 45), glow=True, origin=(8, 17.2, -6.6))]
    for x in (5, 9.4):
        parts += [box((x, 17.2, -4), (x + 1.6, 20.4, -2.6), MID), box((x + .3, 17.4, -4.2), (x + 1.3, 19.4, -3.9), PINK)]
    for x in (4.2, 9.2):  # the legs, stretched out before and behind her
        parts += [box((x, 8.2, -6), (x + 2.6, 11, 4.4), BRIGHT, ("x", -8), origin=(8, 10, 4)), box((x - .2, 7.6, -9.6), (x + 2.8, 10.4, -5.6), LIGHT, ("x", -8), origin=(8, 10, 4)),
                  box((x + .1, 8.4, 14), (x + 2.7, 11.6, 22), MID, ("x", 20), origin=(8, 10, 16)), box((x + .3, 8.6, 21.4), (x + 2.5, 10.8, 27), DARK, ("x", 30), origin=(8, 10, 18))]
        for claw in (0, 1, 2):
            parts.append(box((x + .95 * claw, 7.2, -12), (x + .6 + .95 * claw, 8.4, -9.4), SHINE, ("x", -8), glow=True, origin=(8, 10, 4)))
    parts += [box((7.1, 12.4, 17), (8.9, 14.2, 23), DARK, ("x", 12), origin=(8, 13, 17)), box((7.2, 10.6, 22), (8.8, 12.2, 27), TEALED, ("x", 26), origin=(8, 11.4, 22)),
              box((7.3, 6.8, 26.4), (8.7, 8.2, 30), SHINE, ("x", 34), glow=True, origin=(8, 9, 26))]
    for z, tall, skin in ((2.6, 5.4, SEA), (6, 6.6, CLEAR), (9.4, 5.6, SEA), (12.8, 4.6, CLEAR)):
        parts += crystal(8, z, 2, tall, ("x", -28), skin, 13.4)
    return parts


def wounds():
    """What grows out of the scratches: crystals that point to all sides."""
    parts = []
    for k, (angle, tall) in enumerate(((-68, 12), (-34, 15), (-6, 13), (30, 15.5), (64, 12), (104, 10), (142, 12), (-108, 10), (-146, 11))):
        parts += crystal(8, 7.4 + .5 * (k % 3), 3 - .3 * (k % 3), tall, ("z", angle), (VIOLET, SEA, VIOLET, ROSY)[k % 4], 8.6, 0)
    for k, (angle, tall) in enumerate(((-52, 13), (48, 13.5), (92, 10), (-94, 10), (138, 10), (-136, 10))):
        parts += crystal(7.6 + .4 * (k % 3), 8, 2.7, tall, ("x", angle), (ROSY, VIOLET, SEA)[k % 3], 8.6, 0)
    return parts


def blade(out, along, across, wide, ramp):
    """One scratch: a blade of glass, its near half in the light, a white spine and a halo."""
    inside = (along > 0) & (along < 1) & (np.abs(across) < wide)
    s = across / np.maximum(wide, 1e-6)
    heat = np.where(inside, np.where(s < 0, .86, .5) - .14 * (((along * 5 + np.abs(s) * .5) % 1) > .82), 0)
    heat = np.where(inside & (np.abs(across) < .016) | inside & (s < -.8), 1, heat)
    return over(paint(np.maximum(heat, blur(inside.astype(float), 2.4) * .42), ramp, 10), out)


def geoda_szpony():
    """Three scratches of glass, from the upper right to the lower left."""
    n = 64
    u, v = grid(n)
    a = math.radians(52)
    x, y = -(u * math.cos(a) - v * math.sin(a)), u * math.sin(a) + v * math.cos(a)
    out = np.zeros((n, n, 4))
    for k, ramp in ((-1, AMETHYST), (1, AMETHYST), (0, TEAL)):
        t = (x + .94 - .16 * abs(k)) / (1.88 - .3 * abs(k))
        c = np.clip(t, 0, 1)
        out = blade(out, t, y - k * .4 - .2 * np.sin(math.pi * c) + .1, (.15 if k == 0 else .12) * np.sin(math.pi * c ** .8) ** .8 + .004, ramp)
    return out


def geoda_cztery_szpony():
    """The claws of four panthers that met in one spot: a wheel of blades."""
    n = 128
    u, v = grid(n)
    out = np.zeros((n, n, 4))
    for k in (-1, 1, 0):
        for turn in range(4):
            a = TURN * (turn / 4 + .125)
            x, y = u * math.cos(a) + v * math.sin(a), -u * math.sin(a) + v * math.cos(a)
            t = (x - .05 - .1 * abs(k)) / (.92 - .3 * abs(k))
            c = np.clip(t, 0, 1)
            out = blade(out, t, y - k * (.05 + .3 * c) - .26 * np.sin(c * 2.2), (.13 if k == 0 else .085) * np.sin(math.pi * c ** .62) ** .9 + .003, TEAL if k == 0 else AMETHYST)
    return over(paint(np.clip(1.25 - np.hypot(u, v) / .17, 0, 1), QUARTZ, 7), out)


# ---------------------------------------------------------------- 121 the prism butterfly and its kaleidoscope

def butterfly(outer, inner, spots):
    """A butterfly of light seen from above, in the frames of one beat of its wings."""
    def picture(phase):
        k = (1, .72, .34, .72)[round(phase * 4) % 4]  # how far the wings are open
        wing = lambda points: [(x * k, y) for x, y in points]
        return halo(drawn(48, [
            (outer, wing([(.06, .02), (.5, .06), (.74, .34), (.62, .78), (.36, .86), (.14, .4)]), "soft"),
            (outer, wing([(.05, -.04), (.2, -.6), (.62, -.9), (.93, -.74), (.86, -.2), (.44, .1)]), "soft"),
            (inner, wing([(.16, -.1), (.3, -.54), (.62, -.74), (.76, -.6), (.68, -.24), (.4, -.02)]), "soft"),
            (inner, wing([(.16, .14), (.44, .16), (.56, .36), (.46, .64), (.32, .62), (.2, .34)]), "soft"),
            (spots, (.62 * k, -.5, .1 * k, .11)), (spots, (.42 * k, .42, .08 * k, .09)), (spots, (.36 * k, -.3, .06 * k, .08)),
            ((74, 44, 120), [(.03, -.3), (.12, -.6), (.26, -.74)], .05), ((74, 44, 120), (0, .02, .075, .42)), ((74, 44, 120), (0, -.36, .1, .1)),
        ], mirror=True, glow=(spots,)), outer, 3, .5)
    return picture


def geoda_promien(phase):
    """The ray it throws: every part of it has another colour, and they run along it."""
    w, h = 32, 64
    u, v = plane(w, h)
    ramps = (ROSE, AMETHYST, TEAL, GOLD)
    band = np.floor((((v + 1) / 2 + phase + np.abs(u) * .1) % 1) * 8).astype(int) % 4
    out = np.zeros((h, w, 4))
    heat = np.where(np.abs(u) < .14, 1, np.where(np.abs(u) < .4, .66, 0)) + np.where((np.abs(u) >= .4) & (np.abs(u) < .85), .42 - .4 * (np.abs(u) - .4), 0)
    for k, ramp in enumerate(ramps):
        out = np.where((band == k)[..., None], paint(heat, ramp, 9), out)
    return out


def geoda_pryzmat():
    """A small prism of the geode: glass with a violet rim, and the colours that wait inside."""
    n = 64
    return halo(drawn(n, [((108, 62, 190), [(0, -.88), (.94, .74), (-.94, .74)]), ((226, 206, 255), [(0, -.62), (.74, .62), (-.74, .62)]),
                          ((255, 150, 226), [(0, -.56), (.18, .58), (.66, .58)]), ((250, 214, 110), [(0, -.5), (.02, .58), (.3, .58)]),
                          ((110, 236, 226), [(0, -.5), (-.3, .58), (.02, .58)]), ((150, 104, 250), [(0, -.56), (-.66, .58), (-.3, .58)]),
                          ((255, 255, 255), [(-.1, -.44), (-.56, .5)], (.09, .03)), ((255, 255, 255), (.12, .1, .07, .12, 20))],
                      glow=((255, 150, 226), (250, 214, 110), (110, 236, 226), (150, 104, 250))), (190, 140, 255), 3, .5)


TILES = ((124, 72, 204), (166, 108, 244), (240, 128, 232), (255, 200, 250), (58, 196, 200), (150, 252, 242), (250, 206, 96), (246, 240, 255), (84, 46, 150), (92, 130, 250))


def geoda_kalejdoskop(phase):
    """What one sees in a kaleidoscope: splinters of colour between mirrors, ten times; between the frames they move on."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN % 1
    fold = np.abs((a * 5) % 1 - .5) / 5 * TURN  # the angle within one mirror, 0 at its middle
    x, y = r * np.cos(fold), r * np.sin(fold)
    far = r * np.cos(np.abs((a * 10 + .5) % 1 - .5) / 10 * TURN)  # to the edge of a shape with ten sides
    whole = far < .95
    p, q = x + .34 * math.cos(TURN * phase), y + .34 * math.sin(TURN * phase)
    rng = np.random.default_rng(41)
    rgb = np.zeros((n, n, 3))
    rgb[:] = np.array(TILES[0]) / 255
    edge = np.zeros((n, n), bool)
    for k in range(120):  # triangles of glass thrown over each other
        cx, cy, size, turn = rng.uniform(-.45, 1.4), rng.uniform(-.45, 1.0), rng.uniform(.18, .46) * (1 - .35 * k / 120), rng.random() * TURN
        side = [((p - cx) * math.cos(turn + i * TURN / 3) + (q - cy) * math.sin(turn + i * TURN / 3)) / size for i in range(3)]
        out_ = np.maximum.reduce(side)
        inside = out_ < .5
        tile = np.array(TILES[rng.integers(0, len(TILES))]) / 255
        shade = 1.12 - .3 * (side[0] > side[1])
        rgb = np.where(inside[..., None], np.clip(tile * shade[..., None], 0, 1), rgb)
        edge = np.where(inside, out_ > .5 - .03 / size, edge)
    rgb = np.where(edge[..., None], rgb * .5 + .5, rgb)
    out = np.concatenate([rgb, np.where(whole, .97, 0)[..., None]], axis=-1)
    rim = whole & (far > .915)
    out[rim, :3] = np.array((.96, .9, 1))
    return over(paint(np.clip(1.25 - r / .12, 0, 1), QUARTZ, 7), out)


def geoda_szkielko(first, second):
    """A piece of the broken kaleidoscope."""
    return lambda: drawn(32, [(first, [(-.8, -.7), (.86, -.3), (-.1, .86)]), (second, [(-.8, -.7), (.86, -.3), (.02, .06)]), ((255, 255, 255), [(-.66, -.62), (-.12, .66)], .08)], glow=(second,))


# ---------------------------------------------------------------- 122 the opal manta and her wave

FIRE = ((206, 190, 250), (246, 190, 240), (255, 226, 214), (190, 246, 226), (128, 226, 236), (150, 186, 252), (222, 206, 255))


def opal(hue, light):
    """Milky stone with coloured fire in it: `hue` runs around the colours, `light` from 0 to 1 makes them whiter."""
    at = np.floor((hue % 1) * len(FIRE) * 2) / 2
    low, part = np.floor(at).astype(int) % len(FIRE), (at % 1)[..., None]
    rgb = np.array(FIRE)[low] * (1 - part) + np.array(FIRE)[(low + 1) % len(FIRE)] * part
    light = bands(light, 5)[..., None]
    return np.clip(rgb * (.72 + .28 * light) + 255 * .3 * np.clip(light - .5, 0, 1), 0, 255) / 255


def geoda_opal():
    """The skin of everything made of opal."""
    n = 64
    out = np.ones((n, n, 4))
    out[..., :3] = opal(fbm((n, n), (3, 3), 41) * 2.6 + .1, fbm((n, n), (6, 6), 43))
    return out


def milky(frm, to, turn=None, origin=(8, 8, 8)):
    """A box of opal. The picture lies over the whole model, so its colours run on from one box to the next."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    a = lambda value: round((value + 16) / 3, 3)
    uv = {"up": (a(x0), a(z0), a(x1), a(z1)), "down": (a(x0), a(z0), a(x1), a(z1)), "north": (a(x0), a(-y1), a(x1), a(-y0)), "south": (a(x0), a(-y1), a(x1), a(-y0)),
          "east": (a(z0), a(-y1), a(z1), a(-y0)), "west": (a(z0), a(-y1), a(z1), a(-y0))}
    element = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "shade": False, "light_emission": 15,
               "faces": {way: {"uv": list(place), "texture": "#o", "tintindex": 0} for way, place in uv.items()}}
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(origin)}
    return element


def geoda_perla():
    """A pearl: what flies off where others leave splinters."""
    n = 32
    u, v = grid(n)
    r = np.hypot(u, v) / .82
    lit = np.clip(1 - np.hypot(u + .28, v + .32) * .9, 0, 1)
    out = np.zeros((n, n, 4))
    out[..., :3] = opal(.12 + lit * .75, lit)
    out[..., :3] = np.where((r > .84)[..., None], np.array((96, 74, 160)) / 255, out[..., :3])
    out[..., :3] = np.where((np.hypot(u + .3, v + .36) < .17)[..., None], 1, out[..., :3])
    out[..., 3] = r < 1
    return out


def geoda_zagiel():
    """Her fin, set like a sail: ribs from the foot to the tip, the edge that cuts on the right."""
    n = 96
    u, v = grid(n)
    s = np.clip((.94 - v) / 1.88, 0, 1)
    front, back = .86 - 1.12 * s ** 2.5, -.92 + .6 * s + .26 * np.sin(np.pi * s ** .8)
    w = (u - back) / np.maximum(front - back, 1e-3)
    inside = (w > 0) & (w < 1) & (np.abs(v) < .94) & (front > back)
    out = np.zeros((n, n, 4))
    light = np.clip(.3 + .7 * w - .25 * ((w * 5) % 1 > .84), 0, 1)
    out[..., :3] = opal(w * .8 + s * .5 + .1 * np.sin(s * 9), light)
    rib = (np.abs((w * 5) % 1 - .5) > .44) & (w > .12) & (w < .9)
    out[..., :3] = np.where(rib[..., None], np.array((146, 112, 216)) / 255, out[..., :3])
    out[..., :3] = np.where((w > .9)[..., None], np.array((244, 255, 255)) / 255, out[..., :3])
    out[..., :3] = np.where(((w > .82) & (w <= .9))[..., None], np.array((92, 220, 224)) / 255, out[..., :3])
    torn = noise((n, n), (16, 16), 47) > np.clip(w * 5, 0, 1) * 1.1 - .1  # the far edge melts into the air
    out[..., 3] = np.where(inside, np.where(torn & (w < .22), .0, np.clip(.5 + w * 1.4, 0, 1)), 0)
    edge = inside & ~(np.roll(inside, 1, 1) & np.roll(inside, -1, 1) & np.roll(inside, 1, 0) & np.roll(inside, -1, 0)) & (w > .5)
    out[..., :3] = np.where(edge[..., None], np.array((70, 48, 138)) / 255, out[..., :3])
    return halo(out, (150, 236, 246), 4, .5)


def geoda_kregi():
    """Circles on water, in all the colours of opal."""
    n = 96
    u, v = grid(n)
    a = np.arctan2(v, u)
    r = np.hypot(u, v) + .022 * np.sin(5 * a) + .014 * np.sin(9 * a + 1)
    out = np.zeros((n, n, 4))
    wave = np.cos((r * 3.4 - .12) * TURN)
    seen = (r < .96) & (wave > -.1)
    out[..., :3] = opal(a / TURN * 2 + r * 1.3, np.clip(wave, 0, 1))
    out[..., :3] = np.where((wave > .88)[..., None], 1, out[..., :3])
    out[..., 3] = np.where(seen, np.clip(.35 + wave * .6, 0, 1), np.where(r < .96, .16, 0))
    out[..., :3] = np.where((seen | (r >= .96))[..., None], out[..., :3], np.array((150, 214, 240)) / 255)
    return out


def ray(u, v):
    """The outline of the manta seen from above, her nose at the top: how far inside it a place is, below 0 outside."""
    x = np.abs(u)
    front = -.36 + .5 * x ** 1.35 + .28 * np.clip(x - .72, 0, 1)
    back = .3 - .42 * x + .5 * x ** 2.2
    wing = np.minimum(v - front, back - v)
    horn = .07 - np.maximum(np.abs(x - .13 - .1 * (v + .5)), np.abs(v + .42) - .14)
    tail = np.minimum(.035 - x * 1.0 + .02 * (1 - v), np.minimum(v - .1, .93 - v))
    return np.maximum(np.maximum(np.where(x < .97, wing, -1), horn), tail)


def geoda_manta_cien():
    """Her light under the ground, the way a big fish shines through ice."""
    n = 96
    u, v = grid(n)
    deep = ray(u, v)
    out = np.zeros((n, n, 4))
    out[..., :3] = opal(np.abs(u) * .9 + v * .4 + .3, np.clip(.35 + deep * 2.4, 0, 1))
    out[..., :3] = np.where((deep < .035)[..., None], np.array((242, 255, 255)) / 255, out[..., :3])
    out[..., 3] = np.where(deep > 0, np.where(deep < .035, 1, .82), 0)
    eye = np.hypot(np.abs(u) - .2, v + .2) < .045
    out[..., :3] = np.where(eye[..., None], np.array((60, 40, 120)) / 255, out[..., :3])
    return halo(out, (110, 230, 240), 5, .8)


def breaker():
    """A wave of opal that rolls over to the front, highest in its middle."""
    parts = []
    line = ((24, -.4), (15, 3.6), (8, 10), (2.6, 19), (-4.4, 24.6), (-10.2, 23.4), (-12.7, 18.6))
    for x0, x1, k in ((-16, -10, .56), (-10, -4, .78), (-4, 2, .93), (2, 14, 1), (14, 20, .93), (20, 26, .78), (26, 32, .56)):
        way = [(z * (.7 + .3 * k) + 2 * (1 - k), y * k) for z, y in line]
        for i, ((za, ya), (zb, yb)) in enumerate(zip(way, way[1:])):
            long, thick = math.hypot(zb - za, yb - ya), 4.6 - .5 * i
            mid, up = (za + zb) / 2, (ya + yb) / 2 + 2
            angle = math.degrees(math.atan2(yb - ya, za - zb))
            parts.append(milky((x0, up - thick / 2, mid - long / 2 - .5), (x1, up + thick / 2, mid + long / 2 + .5), ("x", round(angle, 2)), (8, round(up, 3), round(mid, 3))))
        z, y = way[-1]
        for j in range(int((x1 - x0) / 2)):  # pearls instead of foam
            x = x0 + 2 * j + 1
            size = min(.8 + .35 * ((j * 5 + int(x0)) % 3), x + 16, 32 - x)
            high, ahead = y + 1.8 + 1.5 * (j % 2), z + .3 - .8 * (j % 2)
            parts.append(box((x - size, high - size, ahead - size), (x + size, high + size, ahead + size), (WHITE, PALE, BLUSH, WHITE)[(j + int(x0)) % 4]))
    return parts


def sting():
    """The barb of her tail, gold, with a tip of crystal; it flies ahead with its point."""
    parts = [box((7, 7, 6), (9, 9, 16), GILT), box((6.4, 6.4, 10), (9.6, 9.6, 12), GILTED), box((6.6, 6.6, 2), (9.4, 9.4, 6.4), GILTED, ("z", 45))]
    for k, wide in enumerate((3.2, 2.2, 1.2)):
        half = wide / 2
        parts.append(faced((8 - half, 8 - half, -3 - 4.4 * k), (8 + half, 8 + half, 2 - 4.4 * k), SEA, .3 * (2 - k), .4 + .3 * (2 - k), ("z", 45)))
    for side in (-1, 1):  # two hooks
        parts.append(box((8 - .8, 8 - .8, 1), (8 + .8, 8 + .8, 7), SHINE, ("y", 34 * side), glow=True, origin=(8, 8, 1)))
        parts.append(box((8 - .8, 8 - .8, 1), (8 + .8, 8 + .8, 7), SHINE, ("x", 34 * side), glow=True, origin=(8, 8, 1)))
    return parts


def tail():
    """One piece of her tail, along the way."""
    return [milky((7, 7, 0), (9, 9, 16)), box((6.5, 6.5, 3), (9.5, 9.5, 5), GILTED), box((6.7, 6.7, 11), (9.3, 9.3, 12.4), TEALED)]


def ray_body():
    """The giant manta without her wings."""
    parts = [milky((2, 5.6, -5), (14, 11, 12)), milky((3.4, 6.4, 12), (12.6, 10.6, 16)), milky((3, 6, -9), (13, 10.8, -5)), box((4.4, 5, -7), (11.6, 5.8, 11), PALE),
             milky((5, 10.6, -6), (11, 12.4, 11)), box((3.4, 7.2, -9.5), (12.6, 8.4, -8.8), DEEP),
             milky((6.4, 7.2, 15.6), (9.6, 9.6, 21)), milky((7, 7.6, 21), (9, 9.2, 27)), box((6.6, 7.2, 22.6), (9.4, 9.6, 24), GILTED), box((7.3, 7.8, 27), (8.7, 9, 32), SHINE, glow=True)]
    parts += both([box((2.6, 9.2, -9.7), (4.2, 10.4, -8.7), WHITE), box((2.4, 9.4, -9.9), (3.2, 10.2, -9.2), DEEP),
                       milky((1.6, 6.4, -14), (4, 9.4, -8), ("y", -14), (3, 8, -8)), box((1.8, 6.8, -16), (3.8, 9, -13.6), TEALED, ("y", -14), origin=(3, 8, -8))])
    for z in (-2, 1.4, 4.8):  # gills
        parts += both([box((4.6, 10.9, z), (5.4, 11.7, z + 2.2), TEALED, glow=True)])
    for z, tall, skin in ((-1, 5, SEA), (3.4, 6.4, CLEAR), (8, 5, ROSY)):
        parts += crystal(8, z, 2.2, tall, ("x", 32), skin, 11.8)
    return parts


def ray_wing():
    """Her right wing; it beats around the middle of the model."""
    parts = [milky((8, 6.2, -5), (15, 10.4, 13)), milky((14.6, 6.7, -3), (20.4, 10, 12)), milky((20, 7.1, .4), (25, 9.7, 11.4)), milky((24.6, 7.5, 4.4), (28.8, 9.4, 11.8)),
             box((28.4, 7.8, 8), (32, 9.1, 13), TEALED)]
    edge = math.degrees(math.atan2(14.5, 24))
    for x, z, long, tint in ((8, -5.6, 14.4, PALE), (20.2, 1.7, 11.8, SHINE)):  # the front edge, one straight line over the steps
        parts.append(box((x, 7.5, z - 1.6), (x + long, 9.7, z + 1.6), tint, ("y", -edge), glow=True, origin=(x, 8, z)))
    for x, z0, z1 in ((13, 1, 11), (18.6, 3, 10.6), (23.4, 5, 10.4)):  # ribs
        parts.append(box((x, 10, z0), (x + 1.1, 10.7, z1), LIGHT, ("y", 14), origin=(x, 10, z0)))
    return parts


# ---------------------------------------------------------------- 123 the stubborn lump of amethyst

def geoda_bum():
    """The bang of a hard head: a jagged star out of a comic, with chips of crystal."""
    rng = np.random.default_rng(12)

    def jagged(points, out, hollow, seed):
        turn, r = random.Random(seed), []
        for k in range(2 * points):
            a = TURN * (k + turn.uniform(-.16, .16)) / (2 * points) - TURN / 4
            away = out * turn.uniform(.78, 1) if k % 2 == 0 else hollow
            r.append((away * math.cos(a), away * math.sin(a)))
        return r

    parts = [((70, 30, 132), jagged(11, .98, .56, 4)), ((178, 84, 240), jagged(11, .88, .5, 4)), ((255, 158, 240), jagged(10, .7, .4, 9)), ((255, 240, 252), jagged(9, .5, .27, 2))]
    for k in range(7):
        a, away = TURN * (k + rng.uniform(-.3, .3)) / 7 + .4, rng.uniform(.78, .92)
        x, y, s = away * math.cos(a), away * math.sin(a), rng.uniform(.05, .08)
        parts.append((((96, 226, 224), (214, 170, 255))[k % 2], [(x - s, y), (x, y - 1.5 * s), (x + s, y), (x, y + 1.5 * s)]))
    return halo(drawn(96, parts, glow=((255, 240, 252),), light=.12), (196, 120, 255), 3, .5)


def geoda_pekniecie():
    """The light behind a shell that is about to burst: one jagged crack from top to bottom."""
    h, w = 64, 32
    v, u = np.mgrid[0:h, 0:w]
    y, x = (v + .5) / h, (u + .5) / w * 2 - 1
    rng = np.random.default_rng(8)
    way = np.interp(y, np.linspace(0, 1, 11), np.concatenate([[0], rng.uniform(-.34, .34, 9), [0]]))
    wide = .05 + .15 * np.sin(np.pi * y) ** .7
    off = np.abs(x - way) / wide
    heat = np.where(off < 1, 1 - .3 * off, 0)
    for at, side in ((.24, 1), (.42, -1), (.6, 1), (.76, -1)):  # small ones to the sides
        go = (x - np.interp(at, np.linspace(0, 1, 11), np.linspace(0, 0, 11))) * side
        off = np.abs(y - at + go * .16)
        heat = np.maximum(heat, np.where((go > 0) & (go < .78) & (off < .022 * (1 - go) + .006), .8, 0))
    return paint(np.maximum(heat, blur(heat, 2.2) * .8), ROSE, 9)


def lump():
    """A third of him, just as angry as the whole; it flies head first."""
    parts = [box((3.8, 4.4, 4.4), (12.2, 11, 11.6), BRIGHT), box((4.6, 3.6, 4.8), (11.4, 11.8, 11), MID), box((4.8, 4.6, 3.6), (11.2, 10.8, 12.2), LIGHT),
             box((6.6, 5.4, 3.2), (9.4, 6.2, 3.8), DEEP)]
    parts += both([box((5, 7.2, 3.1), (7.2, 9.4, 3.7), WHITE), box((6, 7.4, 2.9), (7.1, 8.8, 3.4), DEEP), box((4.6, 9.2, 2.8), (7.6, 10.2, 3.8), DEEP, ("z", -20), origin=(6, 9.6, 3)),
                   box((3.4, 5.4, 3.9), (4.6, 6.6, 4.6), PINK)])
    parts += crystal(8, 8, 3, 7, None, ROSY, 11) + crystal(5.4, 7.4, 2.4, 5.4, ("z", 24), ROSY, 10.8) + crystal(10.6, 7.4, 2.4, 5.4, ("z", -24), SEA, 10.8)
    for x, y, tall in ((6, 9, 5), (10, 8.4, 6), (8, 6, 5.4)):  # where he broke
        parts += crystal(x, 12, 2.2, tall, ("x", 90), CLEAR, y)
    return parts


def druse():
    """What grows where he rammed his head into the ground: long crystals on a cushion of rock."""
    parts = [box((-3, 6.8, -1), (19, 9.6, 17), ROCK), box((-1, 6.8, -3), (17, 9.4, 19), STONE), box((1, 7, 1), (15, 11, 15), DARK)]
    parts += crystal(8, 8, 6.4, 23.5, None, VIOLET, 8) + crystal(3.4, 9, 5, 18, ("z", 12), VIOLET, 8) + crystal(12.8, 7.4, 5, 19, ("z", -14), VIOLET, 8)
    parts += crystal(8.8, 3, 4.8, 17, ("x", -14), ROSY, 8) + crystal(7, 13, 5, 16.4, ("x", 15), VIOLET, 8)
    for k, (x, z, wide, tall, turn, skin) in enumerate(((-.6, 4, 3.8, 13, ("z", 32), SEA), (-1, 12, 4, 12, ("z", 38), VIOLET), (17, 4.4, 4, 13, ("z", -36), VIOLET), (16.6, 12, 3.8, 12, ("z", -34), SEA),
                                                        (4, -1.4, 3.8, 12, ("x", -36), VIOLET), (12.4, -1, 3.4, 11, ("x", -32), SEA), (4.4, 17, 3.6, 12, ("x", 36), ROSY), (12, 17.4, 4, 12, ("x", 38), VIOLET))):
        parts += crystal(x, z, wide, tall, turn, skin, 8)
    return parts


def shell():
    """The left half of a geode, open to the right: rock outside, a white and a teal band where it broke, crystals inside."""
    parts = []

    def wall(frm, to, turn, k, inside="east", seam=False):
        e = box(frm, to, (ROCK, STONE, ROCK, STONE, STONE)[k % 5], turn, origin=(8, 8, 8))
        e["faces"][inside] = box(frm, to, (BRIGHT, MID)[k % 2], glow=True)["faces"][inside]
        if seam:
            e["faces"]["east"] = box(frm, to, WHITE)["faces"]["east"]
        parts.append(e)

    for k, (y0, y1, r) in enumerate(((-14, -9, 9.5), (-9, -3, 14), (-3, 5, 16.8), (5, 12, 16.4), (12, 19, 14), (19, 25, 10.4), (25, 29, 6))):
        half = r * .415
        for i, turn in enumerate((None, ("y", 45), ("y", -45))):
            wall((8 - r, y0, 8 - half), (11 - r, y1, 8 + half), turn, 3 * k + i)
        for i, (z0, z1) in enumerate(((8 - r, 11 - r), (5 + r, 8 + r))):
            wall((8 - half, y0, z0), (8, y1, z1), None, 3 * k + 3 + i, ("south", "north")[i], True)
            inner = ((z1, z1 + 1.2), (z0 - 1.2, z0))[i]
            parts.append(box((8 - half, y0, inner[0]), (7.9, y1, inner[1]), TEALED, glow=True))
        if k in (0, 5, 6):  # floor and roof
            parts.append(box((8 - r * .8, y0 if k == 0 else y1 - 2.4, 8 - r * .8), (8, y0 + 2.4 if k == 0 else y1, 8 + r * .8), DARK if k == 0 else ROCK))
    for x, y, z, size in ((-9.4, -1, 5, 3), (-8.6, 7, 11, 2.6), (-5.4, 14, 7, 3), (-3, -8, 10, 3), (0, 22, 5, 2.6)):  # knobs on the rock
        parts.append(box((x, y, z), (x + size, y + size, z + size + 1), STONE))
    for y, z, wide, tall, angle, skin in ((-6, 8, 4, 12, -58, ROSY), (0, 2, 3.8, 11, -76, VIOLET), (1, 13.6, 4, 12, -72, SEA), (6, 8, 4.8, 14, -90, VIOLET), (8, -1, 3.2, 9, -92, SEA), (10, 16, 3.4, 9, -96, ROSY),
                                          (13, 4, 4, 11, -106, ROSY), (14, 12, 4, 11, -110, VIOLET), (19, 8, 3.8, 10, -128, SEA)):
        r = 16 if -3 <= y <= 12 else 12.6
        parts += crystal(11 - math.sqrt(max(r * r - (z - 8) ** 2, 16)), z, wide, tall, ("z", angle), skin, y)
    return parts


# ---------------------------------------------------------------- 124 the learned owl: spectacles, a lens and an eye of stone

GLASS = ((120, 240, 236), (176, 118, 252), (252, 140, 236), (226, 244, 255))
AQUA, PLUM, ROSE_GLASS, ICE = range(4)


def geoda_szklo():
    """Glass one can look through, in four colours: bright along its edges, with two slanting reflections."""
    n = 32
    out = np.zeros((2 * n, 2 * n, 4))
    v, u = np.mgrid[0:n, 0:n]
    edge = np.minimum(np.minimum(u, n - 1 - u), np.minimum(v, n - 1 - v))
    slope = (u + v) % 40
    for k, colour in enumerate(GLASS):
        rgb = np.ones((n, n, 3)) * np.array(colour) / 255
        alpha = np.full((n, n), .34)
        shine = (slope > 8) & (slope < 14) | (slope > 17) & (slope < 19)
        rgb[shine], alpha[shine] = rgb[shine] * .4 + .6, .56
        rim = edge < 1
        rgb[rim], alpha[rim] = rgb[rim] * .3 + .7, .95
        inner = edge == 1
        alpha[inner] = .7
        y, x = k // 2 * n, k % 2 * n
        out[y:y + n, x:x + n, :3], out[y:y + n, x:x + n, 3] = rgb, alpha
    return out


def glass(frm, to, colour, turn=None, origin=(8, 8, 8)):
    """A box of that glass."""
    u, v = colour % 2 * 8, colour // 2 * 8
    element = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "shade": False, "light_emission": 15,
               "faces": {way: {"uv": [u, v, u + 8, v + 8], "texture": "#g", "tintindex": 0} for way in ("north", "south", "east", "west", "up", "down")}}
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [round(c, 3) for c in origin]}
    return element


def disc(axis, r, low, high, patch, glow=False, sides=8, maker=None):
    """A round plate around the middle of the model: a few boxes through its middle, each turned a little further."""
    half, parts = r * math.tan(math.pi / sides), []
    for k in range(sides // 2):
        a, b = low - .012 * k, high + .012 * k  # never two faces in one plane
        frm, to = ((8 - r, a, 8 - half), (8 + r, b, 8 + half)) if axis == "y" else ((8 - r, 8 - half, a), (8 + r, 8 + half, b))
        turn = (axis, 360 / sides * k) if k else None
        parts.append(maker(frm, to, patch, turn) if maker else box(frm, to, patch, turn, glow))
    return parts


def hoop(axis, r, thick, low, high, patch, sides=12, glow=False):
    """The rim around such a plate."""
    half, parts = r * math.tan(math.pi / sides) + .05, []
    for k in range(sides):
        frm, to = ((8 - half, low, 8 - r), (8 + half, high, 8 - r + thick)) if axis == "y" else ((8 - half, 8 + r - thick, low), (8 + half, 8 + r, high))
        parts.append(box(frm, to, patch[k % len(patch)], (axis, 360 / sides * k) if k else None, glow))
    return parts


def spectacles():
    """Two round glasses in gold with a bridge; they look ahead."""
    parts = [box((7, 8.4, 7.4), (9, 9.6, 8.6), GILTED)]
    for x in (3.4, 12.6):
        for k in range(8):
            a = 45 * k
            parts.append(box((x - 1.75, 8 + 3.1, 7.4), (x + 1.75, 8 + 4.2, 8.6), GILT if k in (3, 4, 5) else GILTED, ("z", a), origin=(x, 8, 8)))
        parts += [glass((x - 3.1, 6.6, 7.8), (x + 3.1, 9.4, 8.1), AQUA), glass((x - 1.4, 4.9, 7.8), (x + 1.4, 11.1, 8.1), AQUA),
                  box((x - 1.8, 9.2, 7.6), (x - .4, 10.6, 7.9), WHITE, glow=True)]
    parts += both([box((-1.4, 8.6, 7.6), (-.6, 9.4, 13), GILT)])
    return parts


def feather():
    """A feather of crystal, the quill ahead."""
    parts = [box((7.6, 7.6, -7), (8.4, 8.4, 20), WHITE, glow=True), box((7.7, 7.7, -12), (8.3, 8.3, -7), GILTED, glow=True)]
    for k, (z, wide, long) in enumerate(((-4, 1.6, 4), (-.6, 2.7, 4.6), (3.4, 3.4, 5), (7.6, 3.4, 5), (11.8, 2.9, 5), (16, 1.9, 5))):
        skin = SEA if k < 4 else VIOLET
        for side in (-1, 1):
            x0, x1 = (8, 8 + wide) if side > 0 else (8 - wide, 8)
            e = faced((x0, 7.55, z), (x1, 8.45, z + long), skin, .1 + .1 * k, .3 + .1 * k, ("y", 20 * side), (8, 8, z))
            parts.append(e)
    parts.append(box((7, 7.4, 19), (9, 8.6, 23), LIGHT, glow=True))
    return parts


def lens():
    """A burning glass, lying flat: thick in its middle, with a rim of gold and four crystals that hold it."""
    parts = disc("y", 15, 7.2, 8.8, AQUA, maker=glass) + disc("y", 10.6, 6, 10, ICE, maker=glass) + disc("y", 5.4, 5, 11, ICE, maker=glass)
    parts += hoop("y", 17.4, 2.4, 6.6, 9.4, (GILTED, GILT, GILTED))
    for angle in (0, 90, 180, 270):
        for e in crystal(8, -9.6, 3, 6.4, None, (VIOLET, ROSY)[angle // 90 % 2], 8):  # they turn with the rim, so all share its axis
            e["rotation"] = {"axis": "y", "angle": angle, "origin": [8, 8, 8]}
            parts.append(e)
    return parts


def geoda_stozek():
    """Light that a lens gathers: wide above, one white spot below."""
    n = 96
    v, u = np.mgrid[0:n, 0:n]
    y, x = (v + .5) / n, np.abs((u + .5) / n * 2 - 1)
    wide = .05 + .87 * (1 - y) ** 1.05
    off = x / wide
    strand = .5 + .5 * np.cos((u + .5 - n / 2) / (wide * n / 2) * 9.4)
    heat = np.where(off < 1, (.46 + .32 * y) * (1 - .3 * off) + .2 * strand * (1 - off), 0)
    heat = np.maximum(heat, np.where(off < .16 + .5 * y ** 5, .5 + .5 * y, 0))
    spot = np.clip(1 - np.hypot((u + .5) / n * 2 - 1, (y - .95) * 5) / .34, 0, 1)
    return paint(np.maximum(heat, spot * 1.2), GOLD, 10)


def geoda_wzrok(phase=0.0):
    """The look that burns: white, gold, violet at its edge, with waves that run along."""
    w, h = 32, 64
    v, u = np.mgrid[0:h, 0:w]
    x, y = np.abs((u + .5) / w * 2 - 1), (v + .5) / h
    wave = .5 + .5 * np.sin((y * 3 + phase) * TURN)
    heat = np.clip(1.15 - x * (1.2 + .3 * wave), 0, 1)
    out = paint(heat, GOLD, 9)
    return over(out, paint(np.where((x > .62) & (x < .9), .62 - .2 * wave, 0), AMETHYST, 8))


def geoda_wypalone():
    """What is left of it on the ground: scorched rings that still glow."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rough = r + .05 * noise((n, n), (12, 12), 5) + .02 * np.sin(a * 13)
    dark = tone(np.where(rough < .9, np.clip(1.2 - rough * .8, 0, 1), 0), (40, 18, 60), .72)
    heat = np.maximum.reduce([np.where(np.abs(rough - .34) < .05, .9, 0), np.where(np.abs(rough - .62) < .035, .66, 0), np.where(np.abs(rough - .86) < .03, .5, 0),
                              np.where((np.abs(np.sin(a * 7)) < .11) & (rough > .38) & (rough < .82), .5, 0), np.where(rough < .16, 1, 0)])
    return over(paint(np.maximum(heat, blur(heat, 1.6) * .8), GOLD, 9), dark)


def lid():
    """The upper half of a geode that is an eye. Its lower side is the cut through the stone: white, teal and violet rings, with crystals for lashes."""
    parts = []
    for k, (r, low, high) in enumerate(((15.4, 8.9, 13), (13.8, 13, 17), (11, 17, 20.4), (7, 20.4, 23))):
        parts += disc("y", r, low, high, (ROCK, STONE)[k % 2])
    for r, y, patch in ((16, 8.6, STONE), (14.6, 8.35, WHITE), (13.6, 8.2, TEALED), (12.8, 8.05, BRIGHT)):
        parts += disc("y", r, y, 9.6, patch, patch != STONE)
    for angle, tall in ((-48, 5.4), (-24, 6), (0, 6.3), (24, 6), (48, 5.4)):  # lashes: they stand on the front edge
        parts.append(faced((6.9, 9.4, 8 - 15 - tall), (9.1, 11.6, -6), (ROSY, VIOLET, SEA)[abs(angle) // 24], 0, .6, ("y", angle), (8, 8, 8)))
        parts.append(faced((7.5, 10, 8 - 15 - tall - 2.6), (8.5, 11, 8 - 15 - tall), (ROSY, VIOLET, SEA)[abs(angle) // 24], 0, .2, ("y", angle), (8, 8, 8)))
    return parts


def upside_down(parts):
    """The same boxes seen in a puddle: the lower lid from the upper one."""
    out = []
    for e in parts:
        one = dict(e, **{"from": [e["from"][0], round(16 - e["to"][1], 3), e["from"][2]], "to": [e["to"][0], round(16 - e["from"][1], 3), e["to"][2]]})
        one["faces"] = {{"up": "down", "down": "up"}.get(way, way): f for way, f in e["faces"].items()}
        if "rotation" in e:
            r = e["rotation"]
            one["rotation"] = dict(r, angle=r["angle"] if r["axis"] == "y" else -r["angle"], origin=[r["origin"][0], round(16 - r["origin"][1], 3), r["origin"][2]])
        out.append(one)
    return out


def thread():
    """A ray or a thread of crystal, along the way ahead."""
    return [box((7.6, 7.6, 0), (8.4, 8.4, 16), WHITE, glow=True), faced((7.1, 7.1, 0), (8.9, 7.7, 16), SEA, .2, .5), faced((7.1, 8.3, 0), (8.9, 8.9, 16), SEA, .1, .4)]


def eyeball():
    """What looks out of it: quartz with a golden iris and the wide pupil of an owl."""
    parts = disc("z", 12, 4, 13, PALE, sides=12) + disc("z", 11.4, 1.4, 15, WHITE, sides=12) + disc("z", 9.8, -1, 17, PALE, sides=12)
    for r, z, patch, glow in ((8.6, -1.8, DARK, False), (7.8, -2.3, GILT, False), (6.4, -2.8, GILTED, True), (4.4, -3.2, DEEP, False)):
        parts += disc("z", r, z, 0, patch, glow, 12)
    parts += [box((9, 9.4, -3.7), (11, 11.4, -3), WHITE, glow=True), box((5.6, 5.6, -3.6), (6.6, 6.6, -3), SHINE, glow=True)]
    return parts


# ---------------------------------------------------------------- 125 the ibex of the amethyst mountains

def geoda_rogi():
    """A blow of the horns, seen from the front: both of them, ridged, in violet light with gold on the ridges."""
    way = [(.1, .8), (.3, .42), (.56, .02), (.68, -.4), (.52, -.84)]
    parts = [((58, 26, 118), way, (.42, .1)), ((150, 88, 240), way, (.33, .06)), ((206, 160, 255), [(x - .05, y - .03) for x, y in way[:4]], (.12, .04))]
    line = np.array(way)
    for k in range(9):  # ridges across the horn, closer together towards its tip
        t = .06 + k * .1
        x, y = np.interp(t, np.linspace(0, 1, 5), line[:, 0]), np.interp(t, np.linspace(0, 1, 5), line[:, 1])
        x2, y2 = np.interp(t + .04, np.linspace(0, 1, 5), line[:, 0]), np.interp(t + .04, np.linspace(0, 1, 5), line[:, 1])
        a, half = math.atan2(y2 - y, x2 - x) + math.pi / 2, .2 - .017 * k
        parts.append(((255, 214, 110), [(x - half * math.cos(a), y - half * math.sin(a)), (x + half * math.cos(a), y + half * math.sin(a))], .05))
    parts.append(((255, 246, 214), [(.54, -.76), (.51, -.86)], (.1, .05)))
    return halo(drawn(96, parts, mirror=True, glow=((255, 214, 110), (255, 246, 214))), (190, 120, 255), 4, .6)


def geoda_kopyto():
    """The print of a cloven hoof that glows for a while."""
    parts = [((84, 222, 220), [(.08, -.82), (.5, -.62), (.66, -.1), (.52, .42), (.12, .5)], "soft"), ((196, 255, 246), [(.18, -.6), (.42, -.48), (.5, -.1), (.4, .24), (.2, .28)], "soft"),
             ((84, 222, 220), (.34, .74, .16, .12))]
    return halo(drawn(32, parts, mirror=True, glow=((84, 222, 220), (196, 255, 246)), line=.45), (60, 200, 210), 2, .5)


def ledge():
    """A shelf of crystal that hangs in the air, just wide enough for four hooves."""
    parts = disc("y", 12, 6.4, 8, PALE) + disc("y", 10.4, 4.4, 6.5, LIGHT) + disc("y", 7, 2.6, 4.5, BRIGHT)
    parts += hoop("y", 12.6, 1.4, 6.9, 7.7, (SHINE,), 8, True)
    for x, z, wide, tall, turn, skin in ((8, 8, 5, 13, None, VIOLET), (2.4, 7, 3.6, 9, ("z", -16), SEA), (13.4, 9, 3.6, 10, ("z", 18), VIOLET), (8.4, 2.4, 3.4, 8, ("x", 20), VIOLET), (7, 13.6, 3.6, 9, ("x", -18), ROSY)):
        parts += hanging(x, z, wide, tall, turn, skin, 5)
    return parts


def crest():
    """A sixth of a ring of crystals that runs outwards, leaning the way it runs."""
    parts = []
    for k, (angle, tall, wide) in enumerate(((-27, 9, 3.6), (-18, 13, 4.2), (-9, 11, 3.8), (0, 16, 4.8), (9, 11.6, 3.8), (18, 13.4, 4.2), (27, 9, 3.6))):
        a = math.radians(angle)
        parts += crystal(8 + 25.6 * math.sin(a), 8 + 25.6 * (1 - math.cos(a)), wide, tall, ("x", -26), (VIOLET, SEA, VIOLET, VIOLET, ROSY)[k % 5], 8)
    return parts


def mountain():
    """The spirit of the mountains as far as he comes out of the ground: his brow, his eyes and his horns. He looks ahead and stands 22 below the middle."""
    parts = [box((-1, -14, -3), (17, -2, 10), MID), box((1, -3, -2), (15, .4, 8), BRIGHT), box((3.6, -14, -5.6), (12.4, -3, -2), LIGHT), box((5.4, -14, -7), (10.6, -5, -5), PALE),
             faced((6.9, -5, -7.6), (9.1, 4.4, -4.8), SEA, 0, .6, ("x", 12), (8, 0, -5))]
    parts += crystal(8, 2.6, 4.4, 11, None, ROSY, 0) + crystal(5, 4, 3, 7, ("z", 14), VIOLET, 0) + crystal(11, 4, 3, 7, ("z", -14), VIOLET, 0)  # his mane
    half = [box((12, -10.6, -4.8), (18, -5.8, -2.6), DEEP, ("z", 14), origin=(14, -8, -4)), box((12.7, -9.8, -5.5), (17.4, -6.8, -4.6), SHINE, ("z", 14), glow=True, origin=(14, -8, -4)),
            box((13.8, -9.8, -5.9), (15, -6.8, -5.4), DEEP, ("z", 14), origin=(14, -8, -4)), box((11.4, -6.2, -5.8), (18.6, -4, -2.4), DARK, ("z", 14), origin=(14, -8, -4)),
            box((16.4, -7.6, 2), (24.6, -3.6, 6), MID, ("z", -18), origin=(17, -5, 3)), box((17.4, -6.8, 1.4), (23.6, -4.6, 2.2), PINK, ("z", -18), origin=(17, -5, 3))]
    x, y, long = 11.4, -2.0, 4.5
    for k, out in enumerate((30, 46, 54, 52, 40, 22, 2, -18, -36)):
        a, wide = math.radians(out), 9.2 - .82 * k
        mx, my, r = x + long / 2 * math.sin(a), y + long / 2 * math.cos(a), wide / 2
        half.append(faced((mx - r, my - long / 2 - .7, 3 - r), (mx + r, my + long / 2 + .7, 3 + r), SEA if k > 6 else VIOLET, max(0, .74 - .1 * k), min(1, 1 - .1 * k), ("z", -out), (mx, my, 3)))
        if k < 8:  # one ridge of gold on every piece
            half.append(box((mx - r - .9, my - .8, 2.1 - r), (mx + r + .9, my + .8, 3.9 + r), GILTED if k % 2 else GILT, ("z", -out), origin=(mx, my, 3)))
        x, y = x + long * math.sin(a), y + long * math.cos(a)
    return parts + both(half)


# ---------------------------------------------------------------- 126 the offended rhino of the geode

def tier(r, low, high, skin, top=.2, bottom=.7, at=(8, 8)):
    """One round step of a tower of crystal around `at` (x, z)."""
    x, z = at
    half = r * math.tan(math.pi / 8)
    return [faced((x - r, low - .012 * k, z - half), (x + r, high + .012 * k, z + half), skin, top, bottom, ("y", 45 * k) if k else None, (x, 8, z)) for k in range(4)]


def plate(r, low, high, patch, glow=False, at=(8, 8)):
    """The same as a plain plate."""
    x, z = at
    half = r * math.tan(math.pi / 8)
    return [box((x - r, low - .012 * k, z - half), (x + r, high + .012 * k, z + half), patch, ("y", 45 * k) if k else None, glow, origin=(x, 8, z)) for k in range(4)]


def plough():
    """What he pushes along when he runs: a wedge of crystal glass with a row of spikes, its edge ahead."""
    half = [glass((8, 1, -8.6), (31, 15, -7.4), AQUA, ("y", -40), (8, 8, -8)), glass((8, 3, -11), (27, 11, -10.2), PLUM, ("y", -40), (8, 8, -10.6)),
            box((8, .4, -9), (31, 1.6, -7), SHINE, ("y", -40), glow=True, origin=(8, 8, -8)), box((8, 14.6, -8.6), (28, 15.6, -7.4), PALE, ("y", -40), glow=True, origin=(8, 8, -8))]
    for k, (out, tall) in enumerate(((4, 9), (9.5, 10), (15, 9), (20.5, 7.4))):  # they lie forward, along the ground
        a = math.radians(40)
        x, z = 8 + out * math.cos(a), -8 + out * math.sin(a)
        half += crystal(x, z, 3.6 - .3 * k, tall, ("x", -76), (SEA, VIOLET, SEA, ROSY)[k], 5 + 2 * (k % 2))
    edge = crystal(8, -6, 4.6, 10, ("x", -78), SEA, 8) + [box((7, .4, -9), (9, 15.6, -7), WHITE, ("y", 45), glow=True, origin=(8, 8, -8))]
    return edge + both(half)


def along_way(n, points):
    """For every pixel: how far along a curve its nearest point is, 0 to 1, and how far beside it the pixel lies (left of the way below 0)."""
    u, v = grid(n)
    way = np.array(spline(points, closed=False, steps=24))
    off = (u[..., None] - way[:, 0]) ** 2 + (v[..., None] - way[:, 1]) ** 2
    near = off.argmin(-1)
    ahead = np.gradient(way, axis=0)[near]
    side = np.sign((u - way[near, 0]) * -ahead[..., 1] + (v - way[near, 1]) * ahead[..., 0])
    return near / (len(way) - 1), np.sqrt(off.min(-1)) * side


def geoda_podrzut():
    """A blow of the horn from below: a tusk of crystal that swings up on the right, with two traces behind it."""
    n = 96
    out = np.zeros((n, n, 4))
    for points, wide, ramp in ((((-.86, .5), (-.2, .56), (.2, .16), (.2, -.4), (-.02, -.78)), .05, AMETHYST), (((-.84, .68), (-.04, .68), (.42, .22), (.44, -.4), (.2, -.86)), .08, AMETHYST),
                               (((-.7, .84), (.12, .78), (.66, .26), (.7, -.36), (.44, -.9)), .2, TEAL)):
        along, across = along_way(n, points)
        s = np.where((along > 0) & (along < 1), along, 0)
        out = blade(out, along, across, wide * np.sin(np.pi * s ** .75) ** .8, ramp)
    return out


def spikes():
    """Three crystals that stay behind where he ran."""
    return (crystal(8, 8, 5, 20, ("x", 14), VIOLET, 8) + crystal(3.6, 9, 4, 14, ("z", 20), SEA, 8) + crystal(12.6, 7, 4.2, 15, ("z", -18), VIOLET, 8)
            + crystal(8, 13, 3.4, 11, ("x", 34), ROSY, 8) + plate(6.4, 6.6, 8.4, STONE))


def horn_tower():
    """His horn as high as a tower: plates of shell below, ridged crystal above. It stands 22 below the middle."""
    parts, y = [], -14.0
    for k in range(10):
        r, tall = 12.4 * (1 - k / 10) ** .8 + .8, 5.2 - .16 * k
        at = (8, 6 + .16 * k * k)  # it bends back a little
        if k < 4:
            parts += tier(r, y, y + tall, VIOLET, .75 - .1 * k, 1 - .1 * k, at) + plate(r + 1.3, y + tall - 1.7, y + tall - .3, (LIGHT, PALE)[k % 2], at=at)
        else:
            parts += tier(r, y, y + tall + .4, SEA, max(0, .7 - .12 * (k - 4)), .9 - .12 * (k - 4), at) + plate(r + .5, y + .1, y + .9, SHINE, True, at)
        y += tall
    for angle in range(0, 360, 45):  # a crown of crystals around its foot
        for e in crystal(8, -5.4, 4.4, 13 + 4 * (angle // 45 % 2), None, (VIOLET, ROSY)[angle // 45 % 2], -14):
            e["rotation"] = {"axis": "y", "angle": angle + 22.5, "origin": [8, 8, 6]}
            parts.append(e)
    return parts


# ---------------------------------------------------------------- 127 the little miner: thread, grindstone, diamond

def geoda_scianki():
    """Facets of cut stones one can look through: above triangles with their tip up, below steps; violet, teal, ice and rose."""
    n = 48
    out = np.zeros((2 * n, 4 * n, 4))
    v, u = np.mgrid[0:n, 0:n]
    y, x = (v + .5) / n, (u + .5) / n * 2 - 1
    for k, (colour, lit) in enumerate((((146, 86, 240), (226, 196, 255)), ((52, 206, 214), (196, 255, 248)), ((186, 220, 255), (255, 255, 255)), ((246, 116, 220), (255, 214, 250)))):
        for row in range(2):
            wide = y if row == 0 else .62 + .38 * y
            inside = np.abs(x) < wide
            edge = (wide - np.abs(x)) * n / 2 * (.9 if row == 0 else 1)
            edge = np.minimum(edge, (1 - y) * n)
            if row:
                edge = np.minimum(edge, y * n + .5)
            shade = np.where(x < 0, .62, .34) + np.where((x / np.maximum(wide, .01) > -.38) & (x / np.maximum(wide, .01) < .22), .2, 0)
            shade = np.where((y * 7 - x * 1.6) % 3.4 < .5, 1, shade)
            if row:
                shade = np.where(np.abs(y - .46) < .02, 1, shade)
            rgb = (np.array(colour) * (1 - shade[..., None]) + np.array(lit) * shade[..., None]) / 255
            alpha = .24 + .3 * shade
            line = edge < 1.5
            rgb[line], alpha[line] = .25 * np.array(lit) / 255 + .75, .95
            cell = np.concatenate([rgb, np.where(inside, alpha, 0)[..., None]], -1)
            out[row * n:(row + 1) * n, k * n:(k + 1) * n] = cell
    return out


CRACKED = -1


def geoda_spekana():
    """The cracks on a facet just before it breaks: white with rose around them, nothing in between."""
    n = 48
    v, u = np.mgrid[0:n, 0:n]
    y, x = (v + .5) / n, (u + .5) / n * 2 - 1
    line = np.zeros((n, n))
    rng = np.random.default_rng(23)
    for k in range(9):  # from one point just below the middle outwards
        a, px, py = TURN * (k + rng.uniform(-.25, .25)) / 9, .05, .62
        for _ in range(9):
            a += rng.uniform(-.55, .55)
            qx, qy = px + .17 * math.cos(a), py + .085 * math.sin(a)
            for t in np.linspace(0, 1, 12):
                line = np.maximum(line, np.hypot((x - px - (qx - px) * t) / 2, y - py - (qy - py) * t) < .01)
            px, py = qx, qy
    line = np.where(np.abs(x) < y, line, 0)
    return paint(np.maximum(line.astype(float), np.where(np.abs(x) < y, blur(line.astype(float), 1.5) * .8, 0)), ROSE, 9)


def facet(way, narrow, wide, half, colour, step=False, middle=(8, 8)):
    """One facet: from its narrow end (height, distance from the axis of the stone) to its wide one, `half` as wide at that end.
    `way` is the side of the stone it lies on: north, south, east or west. The colour CRACKED draws only the cracks on it."""
    (y0, r0), (y1, r1) = narrow, wide
    sign, long = (1 if way in ("south", "east") else -1), math.hypot(y1 - y0, r1 - r0)
    y, r = (y0 + y1) / 2, sign * (r0 + r1) / 2
    cx, cz = middle
    skin, u, v, w, h = ('c', 0, 0, 16, 16) if colour == CRACKED else ('f', colour * 4, 8 if step else 0, 4, 8)
    flat_on = way in ("north", "south")  # these turn around x, the others around z
    angle = math.atan2(y0 - y1, sign * (r1 - r0)) if flat_on else math.atan2(y1 - y0, sign * (r1 - r0))
    # A sheet may be longer than what is left of the model beside its place. So it lies in the middle of the model, and
    # the point it turns around is chosen so that it lands where it belongs.
    at = np.array([y, cz + r]) if flat_on else np.array([cx + r, y])
    turned = np.array([[math.cos(angle), -math.sin(angle)], [math.sin(angle), math.cos(angle)]])
    around = np.linalg.solve(np.eye(2) - turned, at - turned @ np.array([8, 8]))
    if flat_on:
        frm, to, axis, origin, turn = (cx - half, 8, 8 - long / 2), (cx + half, 8, 8 + long / 2), "x", (cx, *around), 0
    else:
        frm, to, axis, origin, turn = (8 - long / 2, 8, cz - half), (8 + long / 2, 8, cz + half), "z", (*around, cz), 90
    faces = {}
    for side in ("up", "down"):
        faces[side] = {"uv": [u, v, u + w, v + h] if side == "up" or turn else [u, v + h, u + w, v], "texture": "#" + skin, "tintindex": 0}
        if turn:
            faces[side]["rotation"] = 270
    return {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "shade": False, "light_emission": 15, "faces": faces,
            "rotation": {"axis": axis, "angle": round(math.degrees(angle), 3), "origin": [round(float(c), 3) for c in origin]}}


WAYS = ("north", "east", "south", "west")


def cracked(wide, up, down):
    """Cracks all over a stone like the ones below, its belt in the middle of the model."""
    return [facet(way, (8 + tip, 0), (8, wide), wide, CRACKED) for tip in (up, -down) for way in WAYS]


def point_up(wide, foot, tip, colours, rim=SHINE):
    """The upper half of a raw diamond: four triangles over a bright belt."""
    parts = [facet(way, (tip, 0), (foot, wide), wide, colours[k % len(colours)]) for k, way in enumerate(WAYS)]
    for turn in (0, 90, 180, 270):
        parts.append(box((8 - wide, foot - .7, 8 - wide - .4), (8 + wide, foot + .5, 8 - wide + .5), rim, ("y", turn) if turn else None, glow=True))
    return parts


def point_down(wide, foot, tip, colours):
    return [facet(way, (tip, 0), (foot, wide), wide, colours[k % len(colours)]) for k, way in enumerate(WAYS)]


def pane(colour):
    """A single facet that breaks off."""
    return [facet("north", (16, 8), (0, 8), 9, colour)]


def mandible():
    """His right jaw, crystal with teeth of quartz; it turns around the middle of the model and bites ahead."""
    parts, x, z, long = [], 9.0, 8.4, 4.8
    for k, out in enumerate((52, 32, 10, -16, -42, -66)):
        a, wide = math.radians(out), 6 - .8 * k
        mx, mz, half = x + long / 2 * math.sin(a), z - long / 2 * math.cos(a), wide / 2
        parts.append(box((mx - half, 8 - half, mz - long / 2 - .5), (mx + half, 8 + half, mz + long / 2 + .5), (MID, BRIGHT, TEALED, TEALED, SHINE, WHITE)[k], ("y", -out), glow=k > 3, origin=(mx, 8, mz)))
        if 0 < k < 5:
            parts.append(box((mx - half - 1.8, 7.2, mz - .8), (mx - half + .4, 8.8, mz + .8), WHITE, ("y", -out), origin=(mx, 8, mz)))
        x, z = x + long * math.sin(a), z - long * math.cos(a)
    return parts


def seam():
    """A stitch: a thread of crystal with the peg that holds it at its far end."""
    parts = thread()
    for low, high, wide, skin in ((-3, 3, 4.4, VIOLET), (-7, -2.6, 2.8, VIOLET)):
        parts.append(faced((8 - wide / 2, 8 - wide / 2, low), (8 + wide / 2, 8 + wide / 2, high), skin, .1, .6, ("z", 45)))
    return parts + [box((5.4, 5.4, 2.4), (10.6, 10.6, 4), GILTED, ("z", 45))]


def grindstone():
    """The stone he turns into: a wheel of crystal with teeth, standing on its edge."""
    parts = []
    for k in range(4):
        half = 12 * math.tan(math.pi / 8)
        parts.append(glass((6.2 - .01 * k, 8 - 12, 8 - half), (9.8 + .01 * k, 8 + 12, 8 + half), (PLUM, AQUA)[k % 2], ("x", 45 * k) if k else None))
        parts.append(box((5.6 - .01 * k, 8 - 5.4, 8 - 2.2), (10.4 + .01 * k, 8 + 5.4, 8 + 2.2), GILTED, ("x", 45 * k) if k else None))
    for k in range(12):
        parts.append(box((6.6, 18.6, 6.4), (9.4, 21.4, 9.6), (SHINE, LIGHT, WHITE)[k % 3], ("x", 30 * k) if k else None, glow=True))
        parts.append(box((7.2, 21, 7.6), (8.8, 24.6, 9.4), WHITE, ("x", 30 * k) if k else None, glow=True))
    return parts


def geoda_snop(phase=0.0):
    """A sheaf of sparks as it leaves a grindstone, up and to the right."""
    n = 64
    u, v = grid(n)
    x, y = u + .92, .8 - v
    r, a = np.hypot(x, y), np.degrees(np.arctan2(y, x))
    heat = np.zeros((n, n))
    rng = np.random.default_rng(int(phase * 3) + 40)
    for k in range(46):
        way, start, long, thick = rng.uniform(-6, 84), rng.uniform(.08, 1.15), rng.uniform(.25, .6), rng.uniform(.018, .04)
        beside = r * np.radians(a - way) + .1 * r ** 2  # they fall a little
        on = (np.abs(beside) < thick) & (r > start) & (r < start + long) & (r < 1.78)
        heat = np.where(on, np.maximum(heat, .55 + .45 * (r - start) / long), heat)
    out = paint(np.maximum(heat, blur(heat, 1.3) * .8), GOLD, 9)
    return over(paint(np.clip(.95 - r * 4.2, 0, 1), QUARTZ, 8), out)


# ---------------------------------------------------------------- 128 the gargoyle that would rather be a statue

def statue():
    """He himself, asleep in stone: crouching on a block, his chin on his chest, his wings folded up behind him."""
    parts = [box((1, 8, .6), (15, 10, 15), ROCK), box((2, 10, 1.6), (14, 11.2, 14), STONE), box((4.4, 11.2, 5.4), (11.6, 21, 11.8), STONE), box((5.2, 12.4, 3.6), (10.8, 20, 6), PALE),
             box((4.4, 19.4, -1), (11.6, 25.4, 5.8), STONE), box((5.8, 19.6, -3.8), (10.2, 22.4, -.6), PALE), box((6.8, 21.8, -4.3), (9.2, 22.8, -3.2), ROCK), box((6.2, 20.4, -3.95), (9.8, 20.9, -3.4), DEEP),
             box((4.2, 24, -1.7), (11.8, 25.2, -.4), PALE), box((12.2, 11.2, 11), (15, 13, 13.6), ROCK), box((13.6, 11.2, 3.4), (15.2, 12.8, 11.6), STONE), box((13, 11.2, .8), (15.8, 13.6, 3.8), GILT)]
    fold = lambda frm, to, patch, glow=False: box(frm, to, patch, ("y", 24), glow, origin=(11, 8, 11))
    half = [box((10.4, 11.2, 5), (14.4, 17.4, 12.4), STONE), box((10.6, 11.2, 1.4), (14.4, 13, 6), ROCK), box((8.6, 11.2, 1.4), (10.8, 18.6, 4.2), STONE), box((8.4, 11.2, 0), (11, 12.6, 2.2), PALE),
            box((8.9, 22.7, -1.5), (11, 23.3, -.9), DEEP), box((9, 22, -1.35), (10.9, 22.7, -.9), PALE), box((11.4, 21.6, 1), (13.4, 24.8, 3.6), ROCK, ("z", -20), origin=(11.6, 23, 2)),
            fold((11, 12.4, 10.6), (14.4, 29, 11.6), ROCK), fold((14.2, 13.6, 10.6), (17.6, 25.4, 11.6), ROCK), fold((17.4, 15.4, 10.6), (20.2, 21.4, 11.6), ROCK),
            fold((11, 28, 10.2), (13, 31.4, 12), PINK, True), fold((11, 13, 10.2), (12.4, 28.4, 12), PALE), fold((14, 14.4, 10.3), (15, 26.6, 11.9), PALE), fold((17.2, 15.8, 10.3), (18.2, 22.6, 11.9), PALE)]
    return parts + both(half) + crystal(5.6, 2.4, 2.4, 6.2, ("z", 24), ROSY, 25) + crystal(10.4, 2.4, 2.4, 6.2, ("z", -24), ROSY, 25)


def rubble():
    """A piece of the stone he sheds when he wakes up."""
    return [box((4.6, 5, 5), (11, 10.4, 11), STONE), box((6, 9, 4), (10.6, 12, 9), ROCK), box((3.6, 6.4, 6.6), (6, 9, 10), ROCK), box((6.4, 6, 4.4), (8.2, 9.4, 5.4), PALE)]


def wing():
    """His right wing in quartz, spread upright like a fan; it turns around the middle of the model."""
    parts = [box((6, 6, 6.4), (10.4, 10.4, 9.6), PALE)]
    ribs = ((74, 23), (46, 24), (18, 22), (-10, 17))
    for k, (angle, long) in enumerate(ribs):
        parts.append(box((8, 7.2, 7.2), (8 + long, 8.8, 8.8), PALE, ("z", angle), glow=True))
        parts.append(box((8 + long - 2.4, 6.9, 6.9), (8 + long, 9.1, 9.1), SHINE, ("z", angle), glow=True))
        if k < 3:  # the skin between this rib and the next: three strips, each a little shorter than the last
            for j, short in enumerate((3, 5, 4)):
                parts.append(box((10, 8 - 3.2, 7.7 + .05 * j), (8 + long - short, 8 + 3.4, 8.2 + .05 * j), (PINK, BLUSH, PINK)[j], ("z", angle - 7 * (j + 1)), glow=j == 1))
    return parts


def rosette(lit):
    """A round window of cut crystal: nine long panes around nine round ones, dark stone between them."""
    def draw():
        n = 128 if lit else 64
        u, v = grid(n)
        r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
        lead = np.array((34, 24, 50)) / 255
        out = np.ones((n, n, 4))
        out[..., :3] = lead
        tone_ = lambda c: np.array(c) / 255
        panes = (((150, 84, 246), (212, 168, 255)), ((44, 200, 210), (184, 255, 246)), ((244, 98, 212), (255, 204, 246)))
        t = (a % 40) / 40 - .5  # across a long pane, -0.5 to 0.5
        k = (a // 40).astype(int)
        s = np.clip((r - .58) / .37, 0, 1)
        half = .43 * np.where(s < .62, 1, np.sqrt(np.clip(1 - ((s - .62) / .38) ** 2, 0, 1)))  # rounded at its outer end
        long = (r > .585) & (r < .95) & (np.abs(t) < half)
        for i, (dark, light) in enumerate(panes):
            here = long & (k % 3 == i)
            out[here, :3] = tone_(dark)
            out[here & (t < -.04), :3] = tone_(light)
            out[here & (np.abs(t + .02) < .06) | here & (np.abs(s - .3) < .05) & (t > 0), :3] = (tone_(dark) + tone_(light)) / 2
        b = np.radians(np.floor(a / 40) * 40 + 20 + 20)  # the round ones sit between them
        near = np.full((n, n), 9.0)
        for i in range(9):
            w = math.radians(40 * i)
            near = np.minimum(near, np.hypot(u - .44 * math.sin(w), v + .44 * math.cos(w)))
        ring = near < .118
        out[ring, :3] = tone_((250, 190, 70))
        out[near < .07, :3] = tone_((255, 238, 160))
        gap = (r > .31) & (r < .555) & (near > .15)
        out[gap, :3] = tone_((106, 60, 200))
        core = r < .27
        turn = (a // 20).astype(int) % 2
        out[core, :3] = np.where(turn[core][:, None], tone_((226, 250, 255)), tone_((176, 214, 255)))
        out[r < .13, :3] = 1
        if not lit:
            out[..., :3] = out[..., :3] * .3 + .06
        else:
            spark = ((u * 3 + v * 5) % 1.7 < .1) & (long | core | ring)
            out[spark, :3] = out[spark, :3] * .4 + .6
        out[..., 3] = r < .975
        return halo(out, (210, 160, 255), 4, .6) if lit else out
    return draw


def pane_of(dark, light):
    """One of the nine long panes that fly apart when the window bursts; its narrow end is at the bottom."""
    return lambda: drawn(32, [((58, 44, 78), [(-.34, .96), (-.66, -.36), (-.46, -.8), (0, -.96), (.46, -.8), (.66, -.36), (.34, .96)]),
                              (dark, [(-.24, .8), (-.5, -.34), (-.34, -.66), (0, -.78), (.34, -.66), (.5, -.34), (.24, .8)]),
                              (light, [(-.22, .74), (-.44, -.32), (-.3, -.6), (-.04, -.7), (-.04, .74)]), ((255, 255, 255), [(-.26, -.42), (.02, -.02)], .08)], glow=(light,))


def geoda_zzz():
    """He sleeps: two letters of a snore."""
    big = [(-.84, -.12), (-.1, -.12), (-.8, .8), (-.02, .8)]
    small = [(.24, -.84), (.76, -.84), (.28, -.24), (.82, -.24)]
    one = lambda way, thick: [((236, 214, 255), [a, b], thick) for a, b in zip(way, way[1:])]
    return drawn(32, one(big, .19) + one(small, .15), light=.1)


def frame():
    """The stone around the window, with crystals that grow out of it."""
    parts = hoop("z", 19, 3.4, 5.6, 10.4, (STONE, ROCK, STONE, PALE), 16)
    for k in range(16):
        grown = crystal(8, 8, 3.6 + (k % 3) * .6, 2.9 + .9 * (k * 5 % 4), None, (VIOLET, ROSY, SEA, VIOLET, CLEAR)[k % 5], 8 + 18.2, .1)
        for e in grown:
            e["rotation"] = {"axis": "z", "angle": 22.5 * k + 11.25, "origin": [8, 8, 8]}
        parts += grown
    return parts


# ---------------------------------------------------------------- 129 the kind giant of quartz

def finger():
    """A hand of quartz that warns with one finger; it wags around its wrist, 7 below the middle."""
    parts = [box((3.4, 1, 5.4), (12.6, 9.4, 11), PALE), box((4, .2, 5), (12, 2.4, 11.4), LIGHT), box((4.2, -3.6, 5.8), (11.8, .4, 10.6), BRIGHT), box((3.6, -5.2, 5.2), (12.4, -3, 11.2), GILT),
             box((3.6, 9, 5.6), (6.6, 20, 8.8), PALE), box((3.4, 13.4, 5.4), (6.8, 14.4, 9), LIGHT), box((3.9, 19.6, 5.8), (6.3, 21, 8.6), SHINE, glow=True), box((4.9, 3, 11), (11, 7.6, 11.8), TEALED, glow=True)]
    for x, tall in ((6.8, 10), (8.9, 9.6), (11, 9)):  # the other fingers are bent
        parts += [box((x, 5, 4.4), (x + 1.9, tall, 8), LIGHT), box((x + .1, 4.6, 5), (x + 1.8, 6.4, 7.6), BRIGHT)]
    parts += [box((2, 3.6, 4.6), (9, 6, 6.6), PALE, ("z", 18), origin=(3, 4.6, 5.6))]  # the thumb lies over them
    return parts


def fist():
    """His fist in quartz, the knuckles ahead; behind the wrist it is rough crystal, as if it had just been broken out of the rock."""
    parts = [box((1.4, 3, 1), (14.6, 14, 11), PALE), box((1, 9, 4), (15, 14.6, 10.4), LIGHT), box((3, 4, 10.6), (13, 13, 16), BRIGHT), box((2.4, 3.4, 13.4), (13.6, 13.6, 15), SHINE, glow=True),
             box((5.6, 14, 5), (10.4, 15.6, 9.8), TEALED, glow=True), box((-.6, 5, 2.4), (2, 9.4, 9), PALE)]
    for k, x in enumerate((1.2, 4.7, 8.2, 11.7)):  # four fingers, and a stud of crystal on every knuckle
        parts += [box((x, 3.4, -2.4), (x + 3.1, 13.4, 2.4), (LIGHT, PALE)[k % 2]), box((x + .1, 7.6, -2.9), (x + 3, 8.4, -2), MID)]
        parts += crystal(x + 1.55, -2, 2.6, 5, ("x", -90), SEA, 11)
    for x, y, tall, skin in ((8, 8.4, 13, CLEAR), (4.4, 11, 9, VIOLET), (11.6, 11.2, 10, CLEAR), (4.8, 5.4, 9.4, CLEAR), (11.4, 5.6, 8, VIOLET)):
        parts += crystal(x, 15, 4.4, tall, ("x", 90), skin, y)
    for x, z, tall, turn in ((4.4, 11, 7, ("z", 24)), (8, 12, 9, ("x", 30)), (11.6, 11, 7, ("z", -24))):
        parts += crystal(x, z, 3, tall, turn, VIOLET, 12.4)
    return parts


def beamed(texture, wide):
    """Like `crossed`, for light: every sheet shows only its bright upper side, so a ray has no dark half when one stands beside it."""
    half = 8 * wide
    return [{"from": [8 - half, 8, 0], "to": [8 + half, 8, 16], "shade": False, "light_emission": 15, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#" + texture, "tintindex": 0}},
             "rotation": {"axis": "z", "angle": a, "origin": [8, 8, 8]}} for a in (40, -40)]


def geoda_rdzen(phase):
    """The light out of the core in his chest: white in the middle, teal around it, rings of quartz that run along."""
    n = 32
    u, v = grid(n)
    x, y = np.abs(u), ((v + 1) / 2 + phase) % 1
    ring = np.clip(1 - np.abs(y - .5 - .12 * (1 - x) ** 2) / .1, 0, 1)
    heat = np.where(x < .2, 1, np.where(x < .52, .74 - .5 * (x - .2), np.clip(.62 - .7 * (x - .52), 0, 1)))
    return over(paint(np.where(x < .94, ring, 0) * .95, QUARTZ, 8), paint(heat, TEAL, 9))


def column():
    """One of the columns that march to the enemies: a bundle of quartz like the pipes of an organ. It grows out of the middle of the model."""
    parts = []
    for k, (x, z, wide, tall, skin) in enumerate(((8, 8, 7.4, 24, CLEAR), (2.6, 7, 5.4, 17.4, CLEAR), (13.6, 9, 5.4, 19.4, VIOLET), (6, 13.2, 5, 14, CLEAR), (10.6, 2.8, 5, 15, SEA),
                                                  (1.6, 12.4, 3.6, 9, VIOLET), (14.6, 3.6, 3.8, 9.6, CLEAR), (4.4, 2.2, 3.4, 7, ROSY), (12, 14.6, 3.4, 8, VIOLET))):
        parts += crystal(x, z, wide, tall, None, skin, 8)
        if k < 4:  # a bright ring around the shoulders
            half = wide / 2 + .3
            parts.append(box((x - half, 8 + .66 * tall, z - half), (x + half, 8.8 + .66 * tall, z + half), (SHINE, PALE)[k % 2], glow=True))
    return parts + plate(9.6, 6.8, 8.8, STONE)


def peak(x, z, wide, tall, turn, skin, foot, snow=2):
    """A mountain of crystal: like `crystal`, but in many steps, so that it runs up to a real point; the last `snow` steps are white."""
    made, line = [], ((0, 1), (.3, .88), (.46, .74), (.6, .59), (.73, .44), (.85, .29), (.94, .14), (1, 0))
    for k, ((low, w), (high, _)) in enumerate(zip(line, line[1:])):
        half, white = wide * w / 2, k >= len(line) - 1 - snow
        frm, to = (x - half, foot + low * tall - (.8 if k else 0), z - half), (x + half, foot + high * tall, z + half)
        made.append(box(frm, to, WHITE, turn, glow=True, origin=(x, foot, z)) if white else faced(frm, to, skin, 1 - high, 1 - low, turn, (x, foot, z)))
        if white and k == len(line) - 1 - snow:  # where the snow ends it hangs over a little
            made.append(box((x - half - .5, foot + low * tall - 1.6, z - half - .5), (x + half + .5, foot + low * tall + .6, z + half + .5), PALE, turn, glow=True, origin=(x, foot, z)))
    return made


def massif():
    """The whole mountain: one great peak behind, two shoulders beside it, low crystals in front, so whoever stands in the middle can still be seen.
    Its foot is 20 below the middle; its front is towards the player (+z)."""
    foot = -12
    parts = peak(8, -5, 21, 44, None, VIOLET, foot, 4) + peak(-4.6, -3, 15, 33, ("z", 8), CLEAR, foot, 1) + peak(21, -3.6, 15, 31, ("z", -9), VIOLET, foot, 3) + peak(-1, -9, 12, 37, None, SEA, foot, 3)
    parts += peak(-10.4, 5, 10, 22, ("z", 15), VIOLET, foot, 2) + peak(26.4, 4.4, 10, 24, ("z", -16), CLEAR, foot, 1)
    for x, z, wide, tall, turn, skin in ((1.6, 3, 4.6, 17, ("z", 7), SEA), (15, 2.6, 5, 19, ("z", -8), ROSY), (-13, 13, 5.4, 13, ("z", 24), VIOLET), (28.6, 13, 5, 12, ("z", -26), SEA),
                                         (-7, 19, 4.4, 9, ("x", 26), CLEAR), (22.6, 19.6, 4.6, 9.6, ("x", 26), VIOLET), (1.6, 23, 3.4, 5.6, ("x", 34), SEA), (14.4, 23.6, 3.6, 6, ("x", 32), CLEAR)):
        parts += crystal(x, z, wide, tall, turn, skin, foot)
    return parts + [box((-6, -13.6, -14), (22, -10.6, 3), ROCK), box((-14, -13.6, -4), (-2, -11, 17), STONE), box((18, -13.6, -5), (30, -11, 16.4), STONE)]


# ---------------------------------------------------------------- 130 the ronin who counts angles

def geoda_katomierz():
    """His protractor: thin rings with ticks, two rays and the angle between them. Almost nothing between the lines, so one sees through it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    beside = lambda step: np.radians(np.abs((a + step / 2) % step - step / 2)) * r  # how far from the next of the rays every `step` degrees
    at = lambda angle: np.radians(np.abs((a - angle + 180) % 360 - 180)) * r
    heat = np.maximum.reduce([np.where(np.abs(r - .95) < .017, 1, 0), np.where(np.abs(r - .8) < .011, .7, 0), np.where((beside(10) < .013) & (r > .87) & (r < .95), .75, 0),
                              np.where((beside(30) < .017) & (r > .76) & (r < .95), 1, 0), np.where((beside(90) < .012) & (r > .1) & (r < .72), .5, 0)])
    rays = np.maximum.reduce([np.where((np.minimum(at(38), at(322)) < .016) & (r < .95), 1, 0), np.where((np.abs(r - .52) < .016) & ((a < 38) | (a > 322)), .8, 0),
                              np.where((np.abs(r - .58) < .01) & ((a < 38) | (a > 322)), .55, 0), np.where(np.abs(r - .13) < .02, .9, 0)])
    out = over(paint(np.maximum(heat, blur(heat, 1.2) * .5), AMETHYST, 9), tone((r < .95).astype(float), (150, 104, 240), .13))
    return over(paint(np.maximum(rays, blur(rays, 1.2) * .5), TEAL, 9), out)


def half_sheet(first):
    """One half of an upright picture, in the place it has in the whole."""
    x0, x1 = (0, 8) if first else (8, 16)
    return standing("t", x0, x1, 0, 16, (x0, 0, x1, 16), (16 - x0, 16, 16 - x1, 0))


def spearhead():
    """The thrust that flies on when the spear has long stopped: a long blade of amethyst, its point ahead."""
    parts = [faced((8 - w / 2, 8 - w / 2, z0), (8 + w / 2, 8 + w / 2, z1), VIOLET, top, low, ("z", 45)) for w, z0, z1, top, low in ((3, -5, 8, .3, .8), (2.1, -10, -4.6, .15, .4), (1.1, -15, -9.6, 0, .2))]
    parts += [box((7.6, 7.6, -14), (8.4, 8.4, 20), WHITE, glow=True)]
    for angle in (0, 90, 180, 270):  # four thin fins behind the point
        parts.append(faced((7.6, 9.4, 1), (8.4, 13.4, 5), SEA, .1, .5, ("z", angle), (8, 8, 8)))
        parts.append(faced((7.6, 9.2, 5), (8.4, 11.6, 10), SEA, .3, .7, ("z", angle), (8, 8, 8)))
    return parts


def spear():
    """One of the three that come down where he worked it out: a shaft of amethyst, rings of gold, a blade of teal. The point is ahead."""
    parts = [faced((6.9, 6.9, 8), (9.1, 9.1, 30), VIOLET, .1, .7, ("z", 45)), faced((6.9, 6.9, -2), (9.1, 9.1, 8), VIOLET, .1, .7, ("z", 45)), box((6.2, 6.2, -3), (9.8, 9.8, -.6), GILTED, ("z", 45), glow=True),
             box((6.4, 6.4, 3), (9.6, 9.6, 4.6), GILT, ("z", 45), glow=True), box((6.4, 6.4, 14), (9.6, 9.6, 15.6), GILT, ("z", 45), glow=True), box((6.4, 6.4, 25), (9.6, 9.6, 26.6), GILT, ("z", 45), glow=True),
             box((6.7, 6.7, 29), (9.3, 9.3, 31.8), LIGHT, glow=True)]
    for w, z0, z1, top, low in ((4.4, -7, -2, .4, .7), (3.8, -11, -6.4, .2, .5), (2.4, -14, -10.6, 0, .25), (1.1, -16, -13.6, 0, .1)):
        parts.append(faced((8 - w / 2, 8 - w / 5, z0), (8 + w / 2, 8 + w / 5, z1), SEA, top, low))
        parts.append(faced((8 - w / 5, 8 - w / 2, z0), (8 + w / 5, 8 + w / 2, z1), SEA, top, low))
    return parts


def hairline():
    """A line so thin that one is not sure to have seen it; along the way ahead."""
    return [box((7.7, 7.7, 0), (8.3, 8.3, 16), WHITE, glow=True), faced((7.35, 7.35, 0), (8.65, 7.7, 16), VIOLET, .1, .4), faced((7.35, 8.3, 0), (8.65, 8.65, 16), VIOLET, .1, .4)]


def plumb():
    """The same, but it stands: from the middle of the model straight up."""
    return [box((7.75, 8, 7.75), (8.25, 32, 8.25), WHITE, glow=True), box((7.45, 8, 7.45), (8.55, 32, 7.75), WHITE, glow=True), box((7.45, 8, 8.25), (8.55, 32, 8.55), WHITE, glow=True)]


def blades():
    """What springs up along his line: needles of amethyst, all leaning ahead at the same angle."""
    return (crystal(8, 8, 2.6, 22, ("x", -16), VIOLET, 8) + crystal(5.6, 9.4, 1.9, 14, ("x", -16), SEA, 8) + crystal(10.5, 6.8, 1.9, 15.4, ("x", -16), VIOLET, 8)
            + crystal(7.4, 12, 1.5, 9, ("x", -16), CLEAR, 8) + [box((5, 7.4, 4), (11, 8.5, 13), DEEP)])


# ---------------------------------------------------------------- 131 the girl who collects everything that shines

JEWELS = (((132, 8, 40), (232, 34, 62), (255, 138, 128)), ((6, 104, 62), (34, 204, 112), (172, 255, 176)), ((22, 48, 168), (54, 120, 250), (160, 214, 255)), ((186, 104, 0), (255, 204, 40), (255, 246, 160)),
          ((92, 26, 170), (168, 84, 255), (226, 186, 255)), ((150, 180, 214), (226, 242, 255), (255, 255, 255)), ((172, 24, 122), (255, 96, 196), (255, 200, 236)), ((176, 58, 0), (255, 136, 30), (255, 214, 140)))
RUBY, EMERALD, SAPPHIRE, TOPAZ, PURPLE, DIAMOND, ROSE_STONE, CITRINE = range(8)


def geoda_klejnoty():
    """The skin of cut stones, eight colours side by side: above the facets that catch the light, below those that look down."""
    out = np.zeros((32, 64, 4))
    y, x = np.mgrid[0:16, 0:8]
    out[..., 3] = 1
    for k, (deep, body, lit) in enumerate(JEWELS):
        deep, body, lit = (np.array(c, float) for c in (deep, body, lit))
        edge = np.minimum(1, lit / 255 * .5 + .5) * 255
        tent = np.abs(x - 3.5) * 2  # facets are triangles: one row points down, one points up
        crown = np.where((tent > y * .9)[..., None], lit, np.where((x < 4)[..., None], body * .55 + lit * .45, body))
        crown = np.where((np.abs(tent - y * .9) < .8)[..., None], edge, crown)
        below = np.where((tent < 7 - y * .45)[..., None], np.where((x < 4)[..., None], body, body * .72 + deep * .28), np.where((x < 4)[..., None], body * .4 + deep * .6, deep))
        below = np.where((np.abs(tent - 7 + y * .45) < .7)[..., None], body * .3 + lit * .7, below)
        out[:16, 8 * k:8 * k + 8, :3], out[16:, 8 * k:8 * k + 8, :3] = crown / 255, below / 255
    return out


def geoda_olsnienie():
    """What comes out of the big geode when it opens: gold that blinds."""
    return over(star(QUARTZ, 5, 6, 96), over(star(GOLD, 14, 11, 96), star(ROSE, 9, 7, 96)))


def cut(frm, to, colour, below=False, turn=None):
    """A box with the skin of a cut stone."""
    u, v = colour * 2, 8 if below else 0
    faces = {way: {"uv": [u, v, u + 2, v + 8], "texture": "#j", "tintindex": 0} for way in ("north", "south", "east", "west")}
    faces["up"] = {"uv": [u + .5, 0, u + 1.5, 1], "texture": "#j", "tintindex": 0}
    faces["down"] = {"uv": [u, 8, u + 2, 12], "texture": "#j", "tintindex": 0}
    element = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "faces": faces, "shade": False, "light_emission": 15}
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [8, 8, 8]}
    return element


def brilliant(colour):
    """A round stone: a flat table, a wide waist, a point below."""
    parts = []
    for r, low, high, below in ((4.4, 11.6, 13, False), (6.2, 9.6, 11.7, False), (7, 8.6, 9.7, False), (6, 6.4, 8.7, True), (4.4, 4, 6.5, True), (2.8, 1.8, 4.1, True), (1.2, 0, 1.9, True)):
        for k in range(4):
            parts.append(cut((8 - r, low - .01 * k, 8 - r * .414), (8 + r, high + .01 * k, 8 + r * .414), colour, below, ("y", 45 * k) if k else None))
    return parts


def emerald_cut(colour):
    """A long stone with steps on all sides."""
    return [cut((8 - w, low, 8 - d), (8 + w, high, 8 + d), colour, below) for w, d, low, high, below in ((6.4, 3, 11.4, 12.6, False), (7.6, 4.4, 9.8, 11.5, False), (8.4, 5.4, 7.6, 9.9, False), (7.4, 4.4, 5.6, 7.7, True), (5.8, 3, 3.8, 5.7, True), (3.8, 1.6, 2.4, 3.9, True))]


def geode_ball(glow, skin):
    """A plain round stone, but light comes out of the crack around its waist, and the first crystals with it."""
    parts = plate(4.2, .4, 2.2, STONE) + plate(6.6, 2.1, 4.4, ROCK) + plate(7.8, 4.3, 6.8, STONE) + plate(7.3, 6.7, 9.3, glow, True) + plate(7.8, 9.2, 11.7, STONE) + plate(6.6, 11.6, 13.9, ROCK) + plate(4.2, 13.8, 15.6, STONE)
    for angle in (20, 92, 164, 236, 308):
        parts.append(faced((14.6, 6.9, 7), (17.2, 9.1, 9), skin, 0, .4, ("y", angle), (8, 8, 8)))
    return parts


def geode_half(skin, glow):
    """The same stone when it has broken: a bowl of rock, a white and a coloured rim, crystals inside."""
    parts = plate(4.6, .8, 3.2, ROCK) + plate(7, 3.1, 6.2, STONE) + plate(7.8, 6.1, 8, ROCK) + plate(7, 7.9, 8.5, WHITE) + plate(6, 8.4, 8.8, glow, True)
    for x, z, wide, tall, turn, other in ((8, 8, 3, 6.4, None, skin), (4.4, 7.4, 2.2, 4.8, ("z", 24), CLEAR), (11.6, 8.8, 2.4, 5, ("z", -24), skin), (7.4, 4.4, 2.2, 4.6, ("x", -24), skin), (8.8, 11.6, 2.2, 4.4, ("x", 24), CLEAR)):
        parts += crystal(x, z, wide, tall, turn, other, 8.6)
    return parts


def chest():
    """The lower half of the great geode, filled with treasure. The hinge is on its left (-x), the lock on its right."""
    parts = plate(9, -6, -2, ROCK) + plate(12.6, -2.1, 3, STONE) + plate(15, 2.9, 7.2, ROCK) + plate(14.2, 7.1, 7.9, WHITE) + plate(12.6, 7.8, 8.5, GILTED, True)
    for x, z, colour, turn in ((3.6, 5, RUBY, ("z", 14)), (12.6, 4, SAPPHIRE, ("x", 16)), (4.6, 12.4, EMERALD, ("x", -14)), (12.4, 12, ROSE_STONE, ("z", -14))):  # treasure up to the rim
        for w, low, high in ((2.6, 8, 10.4), (1.7, 10.3, 12)):
            parts.append(cut((x - w, low, z - w), (x + w, high, z + w), colour, False, turn))
    parts += crystal(8, 8, 4.6, 9, None, VIOLET, 8) + crystal(8, 2, 3, 6, ("x", -16), SEA, 8) + crystal(8.4, 14.4, 3, 6, ("x", 16), ROSY, 8)
    for z in (1.2, 12.4):  # hinges
        parts.append(box((-8, 4.6, z), (-5.4, 8.4, z + 2.4), GILT))
    parts += [box((22.2, 2.6, 5.4), (24, 7.4, 10.6), GILTED), box((23.6, 3.8, 7.2), (24.4, 6.2, 8.8), DEEP), box((19.8, -2, 6.4), (21, 2.8, 9.6), GILT)]
    for x, y, z in ((14, -1, -4.6), (0, 3.6, 19.8), (17.4, .6, 15)):
        parts.append(box((x, y, z), (x + 3, y + 2.6, z + 2.6), ROCK))
    return parts


def chest_lid():
    """The upper half: a dome of rock with a strap of gold; crystals hang inside. It turns around its left edge."""
    parts = plate(14.4, 8.1, 8.9, WHITE) + plate(15, 8.8, 13, ROCK) + plate(12.8, 12.9, 17, STONE) + plate(9, 16.9, 20, ROCK) + plate(12.6, 7.7, 8.2, BRIGHT, True)
    for x, z, wide, tall, turn, skin in ((8, 8, 4, 6, None, SEA), (2.6, 5, 3.4, 5, ("z", -10), VIOLET), (13.4, 5.4, 3.4, 5.4, ("z", 10), ROSY), (3.4, 12, 3.4, 5.2, ("x", -10), ROSY), (13, 12, 3.4, 5, ("x", -10), VIOLET), (8, .6, 3, 4.4, ("x", 12), CLEAR), (8, 15.6, 3, 4.4, ("x", -12), CLEAR)):
        parts += hanging(x, z, wide, tall, turn, skin, 7.9)
    parts += [box((22.4, 7.2, 6.4), (23.7, 13.4, 9.6), GILTED), box((20.2, 12.8, 6.4), (21.4, 17.4, 9.6), GILT), box((16.4, 16.8, 6.4), (17.6, 20.6, 9.6), GILTED), box((-1, 19.8, 6.4), (17.4, 20.7, 9.6), GILT)]
    for z in (1.2, 12.4):
        parts.append(box((-8, 8.4, z), (-5.4, 12.4, z + 2.4), GILT))
    for x, y, z in ((12, 9.4, -7.6), (1, 11.4, 19.4), (4, 15, -3)):
        parts.append(box((x, y, z), (x + 3, y + 2.6, z + 2.6), STONE))
    return parts


# ---------------------------------------------------------------- 132 the cutter who knows every weak spot

def threads(n, lines):
    """Lines of light: (points, thickness, brightness) each."""
    return pen(n, lambda d, at, unit: [d.line([at(*p) for p in points], fill=int(255 * bright), width=max(1, round(wide * unit))) for points, wide, bright in lines])


def geoda_pajeczyna():
    """What one light tap leaves on a stone: a web of cracks, white in the middle."""
    n = 64
    rng = np.random.default_rng(41)
    rays, lines = [], []
    for k in range(9):
        a, long, points = TURN * (k + rng.uniform(-.28, .28)) / 9, rng.uniform(.66, .94), [(0.0, 0.0)]
        for step in range(1, 6):
            a += rng.uniform(-.16, .16)
            points.append((long * step / 5 * math.cos(a), long * step / 5 * math.sin(a)))
        rays.append(points)
    for step, gap in ((1, 9), (2, 1), (3, 2)):  # threads across, not all the way round
        lines += [([rays[k][step], rays[(k + 1) % 9][step]], .025, .72) for k in range(9) if k % 3 != gap]
    lines += [(points[k:k + 2], .066 - .009 * k, 1) for points in rays for k in range(5)]
    line = threads(n, lines)
    u, v = grid(n)
    heat = np.maximum(line, np.clip(1 - np.hypot(u, v) / .2, 0, 1) ** .7)
    return paint(np.maximum(heat, blur(heat, 1.6) * .75), ROSE, 9)


def geoda_iskra():
    """The glint on a polished stone: four thin long rays, four short ones between them."""
    n = 64
    u, v = grid(n)
    heat = np.zeros((n, n))
    for turn, long, thick in ((0, .97, .075), (45, .5, .06)):
        a = math.radians(turn)
        x, y = u * math.cos(a) + v * math.sin(a), -u * math.sin(a) + v * math.cos(a)
        for p, q in ((np.abs(x), np.abs(y)), (np.abs(y), np.abs(x))):
            heat = np.maximum(heat, np.where(q < thick * np.clip(1 - p / long, 0, 1) ** 1.25, 1 - .45 * p / long, 0))
    core = np.clip(1.3 - np.hypot(u, v) / .15, 0, 1)
    return paint(np.maximum(np.maximum(heat, core), blur(np.maximum(heat, core), 2) * .7), QUARTZ, 9)


def geoda_lupa():
    """His magnifying glass. It has found the weak spot."""
    gold, shade, glass_, light, mark = (246, 188, 66), (176, 110, 28), (176, 232, 255), (240, 252, 255), (232, 40, 110)
    ring = [(-.18 + .56 * math.cos(TURN * k / 24), -.2 + .56 * math.sin(TURN * k / 24)) for k in range(25)]
    out = drawn(64, [(shade, [(.22, .2), (.84, .82)], (.13, .13)), (gold, [(.24, .18), (.8, .74)], (.06, .06)), (gold, ring, (.075, .075))], glow=())
    u, v = grid(64)
    inside = np.hypot(u + .18, v + .2) < .5
    lens = np.zeros((64, 64, 4))
    lens[inside] = (*(c / 255 for c in glass_), .3)
    lens[inside & (np.abs(u - v * -.6 + .5) < .07)] = (*(c / 255 for c in light), .7)
    lens = over(tone((threads(64, [([(-.4, -.42), (.04, .02)], .1, 1), ([(.04, -.42), (-.4, .02)], .1, 1)]) > .4).astype(float), mark), lens)
    return over(out, lens)


def hammer():
    """His little hammer: a violet head with faces of gold, struck to the right (x); it is held at the lower end."""
    return [box((7.1, -8, 7.1), (8.9, 13, 8.9), DARK), box((6.7, -8.6, 6.7), (9.3, -6.4, 9.3), GILT), box((6.8, -1, 6.8), (9.2, .4, 9.2), GILT),
            box((3.4, 11, 4.9), (12.6, 17.4, 11.1), MID), box((4.6, 11.6, 4.5), (11.4, 16.8, 11.5), BRIGHT), box((1.6, 10.4, 4.3), (4.2, 18, 11.7), GILTED), box((11.8, 10.4, 4.3), (14.4, 18, 11.7), GILTED),
            box((.8, 11.4, 5.3), (1.8, 17, 10.7), GILT), box((14.2, 11.4, 5.3), (15.2, 17, 10.7), GILT), box((6.6, 12.8, 4.1), (9.4, 15.6, 11.9), SHINE, glow=True)]


def chisel():
    """The great chisel; its edge is ahead."""
    parts = [box((6.4, 6.4, 8), (9.6, 9.6, 22), MID, ("z", 45)), box((6, 6, 6.6), (10, 10, 8.6), GILTED), box((6, 6, 20.6), (10, 10, 22.4), GILTED), box((5.4, 5.4, 22.2), (10.6, 10.6, 25.4), GILT), box((6.9, 6.9, 12), (9.1, 9.1, 14), SHINE, glow=True)]
    for w, h, z0, z1, patch in ((3.2, 3.2, -1, 7, GILT), (4.6, 2.6, -5, -.8, GILTED), (6.2, 1.8, -9, -4.8, GILTED), (7.6, 1, -12.4, -8.8, PALE), (8.4, .4, -14, -12.2, WHITE)):
        parts.append(box((8 - w / 2, 8 - h / 2, z0), (8 + w / 2, 8 + h / 2, z1), patch, glow=patch == WHITE))
    return parts


def polished(colour, crack=False):
    """Every second side of a round stone that stands on its tip. The other four are the same model turned by 45 degrees."""
    wide = math.tan(math.pi / 8)
    parts = []
    for way in WAYS:
        if crack:
            parts.append(facet(way, (-9, 0), (12.6, 18.2), 7.6, CRACKED))
            continue
        parts += [facet(way, (-9, .4), (11.6, 18), 18 * wide, colour), facet(way, (21.4, 10.6), (12.8, 18), 18 * wide, colour, True)]
    if not crack:
        for turn in (0, 90, 180, 270):  # the belt and the edge of the table
            parts.append(box((8 - 18 * wide, 11.5, 8 - 18.4), (8 + 18 * wide, 12.9, 8 - 17.8), WHITE, ("y", turn) if turn else None, glow=True))
            parts.append(box((8 - 10.6 * wide, 21.1, 8 - 10.9), (8 + 10.6 * wide, 21.7, 8 - 10.3), WHITE, ("y", turn) if turn else None, glow=True))
        parts.append(glass((8 - 10.6 * wide, 21.2, 8 - 10.6), (8 + 10.6 * wide, 21.5, 8 + 10.6), ROSE_GLASS))
        parts.append(glass((8 - 10.6, 21.2, 8 - 10.6 * wide), (8 + 10.6, 21.5, 8 + 10.6 * wide), ROSE_GLASS))
    return parts


def claw():
    """One of the golden claws that hold a stone in a ring: it stands on the far side (-z) and leans outwards."""
    lean = ("x", -38)
    return [box((6.2, 2, 6.4), (9.8, 14, 9.6), GILT, lean, origin=(8, 2, 8)), box((6.7, 13, 6.7), (9.3, 27, 9.3), GILTED, lean, origin=(8, 2, 8)), box((6.3, 26, 6.2), (9.7, 30, 11.4), GILTED, lean, origin=(8, 2, 8)), box((5.4, .4, 5.4), (10.6, 4.4, 10.6), GILT)]


# ---------------------------------------------------------------- 133 the wild archer: arrows of every colour and the great bow

RAINBOW = ((255, 58, 82), (255, 140, 40), (255, 222, 66), (84, 226, 116), (70, 176, 255), (156, 92, 255), (255, 122, 222))


def geoda_tecza():
    """A rainbow that is a bow: seven bands of colour, a golden grip at its highest point and golden ends on the ground."""
    w, h = 128, 64
    y, x = np.mgrid[0:h, 0:w]
    u, v = (x + .5 - w / 2) / (w / 2), (h - y - .5) / h  # u from side to side, v from the ground up
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, v))  # a: 0 at the top
    out = np.zeros((h, w, 4))
    outer, wide = .955, .05
    band = np.floor((outer - r) / wide)
    inside = (band >= 0) & (band < 7)
    part = ((outer - r) / wide) % 1
    rgb = np.array(RAINBOW)[np.clip(band, 0, 6).astype(int)] / 255
    rgb = np.where((part < .3)[..., None], rgb * .45 + .55, np.where((part > .75)[..., None], rgb * .78, rgb))
    run = (a * 1.1 + r * 30) % 34 < 3  # light that runs along it
    rgb = np.where(run[..., None], rgb * .5 + .5, rgb)
    out[..., :3], out[..., 3] = rgb, np.where(inside, .96, 0)
    rim = (np.abs(r - outer - .01) < .014) | (np.abs(r - outer + 7 * wide + .01) < .014)
    out = over(tone(rim.astype(float), (255, 255, 255), .95), out)
    middle = outer - 3.5 * wide
    gold = lambda where: np.where(((r - middle) / wide > 1.6)[..., None], np.array((255, 240, 170)), np.where(((r - middle) / wide < -2.2)[..., None], np.array((176, 110, 26)), np.array((246, 190, 66)))) / 255 * where[..., None]
    for where in ((np.abs(a) < 9) & (np.abs(r - middle) < 5.2 * wide), (np.abs(a) > 84) & (np.abs(r - middle) < 4.6 * wide), (np.abs(np.abs(a) - 45) < 2.2) & (np.abs(r - middle) < 4.2 * wide)):
        edge = where & ~(np.roll(where, 1, 0) & np.roll(where, -1, 0) & np.roll(where, 1, 1) & np.roll(where, -1, 1))
        out[where, :3], out[where, 3] = gold(where)[where], 1
        out[edge, :3] = np.array((112, 62, 18)) / 255
    gem = np.abs(u) / .055 + np.abs(v - middle) / .1
    out[gem < 1.3, :3], out[gem < 1, :3] = np.array((20, 70, 84)) / 255, np.array((92, 236, 226)) / 255
    out[(gem < 1) & (u < 0) & (v > middle), :3] = (.92, 1, 1)
    return out


def geoda_wstega():
    """The seven colours side by side, as an arrow draws them through the air."""
    n = 32
    out = np.zeros((n, n, 4))
    for x in range(2, 30):
        k = (x - 2) // 4
        colour = np.array(RAINBOW[k]) / 255
        out[:, x, :3] = colour * .5 + .5 if (x - 2) % 4 == 0 else colour
        out[:, x, 3] = .95
    rows = np.arange(n)
    for k, start in enumerate((3, 17, 26, 9, 21, 12, 29)):  # a few brighter grains
        out[(rows - start) % n < 4, 4 * k + 4, :3] = 1
    return out


def arrow(colour):
    """An arrow of light: a cut stone for a head, a thin shaft, three feathers. The point is ahead."""
    parts = [box((7.4, 7.4, -4), (8.6, 8.6, 25), WHITE, glow=True)]
    for w, z0, z1 in ((4.6, -6, -3.4), (3.6, -9, -5.9), (2.2, -12, -8.9), (1, -14.6, -11.9)):
        parts += [cut((8 - w / 2, 8 - w / 2, z0), (8 + w / 2, 8 + w / 2, z1), colour, w > 4, ("z", 45))]
    for angle in (0, 120, 240):
        for low, high, z0, z1 in ((8.4, 11, 15.6, 24), (10.9, 12.8, 18.4, 26.4)):
            parts.append(cut((7.55, low, z0), (8.45, high, z1), colour, False, ("z", angle) if angle else None))
    return parts


# ---------------------------------------------------------------- 134 the old master: diamonds, a cage of light, the greatest of all stones

def geoda_szlif():
    """Facets of a finished diamond, hardly to be seen through: left those in the light, right those in the shade; above with a point, below steps."""
    n = 32
    out = np.zeros((2 * n, 2 * n, 4))
    v, u = np.mgrid[0:n, 0:n]
    y, x = (v + .5) / n, (u + .5) / n * 2 - 1
    for shade in range(2):
        body, lit = (((96, 200, 255), (222, 250, 255)), ((46, 122, 232), (134, 206, 255)))[shade]
        for row in range(2):
            wide = y if row == 0 else .62 + .38 * y
            s = x / np.maximum(wide, .02)
            edge = np.minimum((wide - np.abs(x)) * n / 2 * (.9 if row == 0 else 1), (1 - y) * n)
            if row:
                edge = np.minimum(edge, y * n + .5)
            heat = np.where(s < -.3, .85, np.where(s < .25, .45, .1))
            heat = np.where((y * 5 + s * .8) % 2.2 < .5, np.minimum(1, heat + .4), heat)
            rgb = (np.array(body) * (1 - heat[..., None]) + np.array(lit) * heat[..., None]) / 255
            for k, (fx, fy) in enumerate(((-.45, .84), (.4, .66))):  # a little fire: one pink spark, one golden
                rgb = np.where((np.abs(s - fx) + np.abs(y - fy) * 1.6 < .1)[..., None], np.array(((255, 170, 232), (255, 240, 160))[k]) / 255, rgb)
            rgb[edge < 1.4] = 1
            out[row * n:(row + 1) * n, shade * n:(shade + 1) * n] = np.concatenate([rgb, np.where(np.abs(x) < wide, np.where(edge < 1.4, 1, .86), 0)[..., None]], -1)
    return out


def geoda_rozblysk():
    """The flash of a diamond: ice blue rays, a little violet and rose between them, as in a rainbow."""
    ice = ((0, 30, 90, 200, 0), (.12, 60, 130, 230, .5), (.32, 110, 196, 252, .92), (.56, 176, 232, 255, 1), (.8, 232, 250, 255, 1), (1, 255, 255, 255, 1))
    return over(star(ice, 26, 6, 96), over(star(ROSE, 9, 7, 96), star(AMETHYST, 15, 9, 96)))


def geoda_zajaczki():
    """The spots of light a turning diamond throws on the floor."""
    n = 96
    u, v = grid(n)
    out = np.zeros((n, n, 4))
    rng = np.random.default_rng(12)
    colours = ((255, 255, 255), (176, 236, 255), (255, 176, 232), (255, 240, 160), (170, 255, 224), (208, 176, 255))
    for ring, (count, away) in enumerate(((5, .3), (8, .56), (11, .84))):
        for k in range(count):
            a = TURN * (k + rng.uniform(-.2, .2) + ring * .5) / count
            x, y = away * math.cos(a), away * math.sin(a)
            along, across = (u - x) * math.cos(a) + (v - y) * math.sin(a), -(u - x) * math.sin(a) + (v - y) * math.cos(a)
            size = rng.uniform(.07, .1)
            off = np.abs(along) / (size * 1.5) + np.abs(across) / size  # little diamonds, their points outwards
            colour = colours[(k + ring * 2) % 6]
            out = over(tone(np.where(off < 1.7, .34, 0), colour), out)
            out = over(tone(np.where(off < 1, .92, 0), colour), out)
            out = over(tone(np.where(off < .45, 1, 0), (255, 255, 255)), out)
    return out


def finished(shade, wide=math.tan(math.pi / 8), r=18, tip=-9, belt=11.6, table=21.4):
    """Four sides of a diamond that points down: every second of its eight, or with `wide` 1 all there are."""
    parts = []
    for way in WAYS:
        for e, row in ((facet(way, (tip, .4), (belt, r), r * wide, 0), 0), (facet(way, (table, r * .6), (belt + .6, r), r * wide, 0, True), 1)):
            for one in e["faces"].values():  # the same facet, only from this picture
                u0, v0, u1, v1 = one["uv"]
                one["uv"], one["texture"] = [shade * 8 + u0 * 2, v0, shade * 8 + u1 * 2, v1], "#d"
            parts.append(e)
    flat_top = r * .6
    for k in range(1 if wide == 1 else 2):  # its table
        a, b = (flat_top * wide, flat_top) if k == 0 else (flat_top, flat_top * wide)
        e = box((8 - a, table - .3, 8 - b), (8 + a, table - .01 * k, 8 + b), WHITE, glow=True)
        for one in e["faces"].values():
            one["uv"], one["texture"] = [2.4, 10, 3.6, 13], "#d"
        parts.append(e)
    return parts


def bar(axis, start, end, at, thick, patch):
    """A rod of light in one plane: axis z: from (x, y) to (x, y); axis x: from (z, y) to (z, y); axis y: from (x, z) to (x, z)."""
    (a0, b0), (a1, b1) = start, end
    long, half = math.hypot(a1 - a0, b1 - b0), thick / 2
    angle = math.atan2(b1 - b0, a1 - a0) * (1 if axis == "z" else -1)
    turned = np.array([[math.cos(angle), -math.sin(angle)], [math.sin(angle), math.cos(angle)]]) if axis == "z" else np.array([[math.cos(angle), math.sin(angle)], [-math.sin(angle), math.cos(angle)]])
    middle = np.array([(a0 + a1) / 2, (b0 + b1) / 2])
    # Like the facets it lies in the middle of the model and turns around the point that brings it to its place.
    around = np.linalg.solve(np.eye(2) - turned, middle - turned @ np.array([8, 8]))
    if axis == "z":
        frm, to, origin = (8 - long / 2, 8 - half, at - half), (8 + long / 2, 8 + half, at + half), (around[0], around[1], at)
    elif axis == "x":
        frm, to, origin = (at - half, 8 - half, 8 - long / 2), (at + half, 8 + half, 8 + long / 2), (at, around[1], around[0])
    else:
        frm, to, origin = (8 - long / 2, at - half, 8 - half), (8 + long / 2, at + half, 8 + half), (around[0], at, around[1])
    return box(frm, to, patch, (axis, round(math.degrees(angle), 3)), True, origin=origin)


def cage():
    """Only the edges of a diamond. Whoever is inside can still be seen."""
    parts, wide, small, belt, top, tip = [], 22.0, 12.5, 12.0, 22.0, -11.0
    for side in (1, -1):
        for axis in ("z", "x"):
            parts.append(bar(axis, (8 + side * wide, belt), (8, tip), 8, 1.3, WHITE))
            parts.append(bar(axis, (8 + side * wide, belt), (8 + side * small, top), 8, 1.3, WHITE))
        for r, y, patch in ((wide, belt, SHINE), (small, top, WHITE)):
            parts.append(bar("y", (8 + side * r, 8), (8, 8 + r), y, 1.2, patch))
            parts.append(bar("y", (8 + side * r, 8), (8, 8 - r), y, 1.2, patch))
        for r, y in ((wide, belt), (small, top)):
            parts += [box((8 + side * r - 1.5, y - 1.5, 6.5), (8 + side * r + 1.5, y + 1.5, 9.5), SHINE, glow=True), box((6.5, y - 1.5, 8 + side * r - 1.5), (9.5, y + 1.5, 8 + side * r + 1.5), SHINE, glow=True)]
    return parts + [box((6.4, tip - 1.4, 6.4), (9.6, tip + 1.8, 9.6), SHINE, glow=True)]


PICTURES = {
    "geoda_barwy": (lambda: swatches(COLOURS, .06, 9, glow=(SHINE, GILTED)), 1, 0),
    "geoda_krysztal": (geoda_krysztal, 1, 0),
    "geoda_rysy": (geoda_rysy, 1, 0),
    "geoda_pyl": (geoda_pyl, 1, 0),
    "geoda_blysk": (geoda_blysk, 1, 0),
    "geoda_szpony": (geoda_szpony, 1, 0),
    "geoda_cztery_szpony": (geoda_cztery_szpony, 1, 0),
    "geoda_motyl_r": (butterfly((236, 112, 224), (255, 196, 246), (255, 250, 220)), 4, 1),
    "geoda_motyl_t": (butterfly((64, 204, 214), (176, 250, 240), (255, 226, 130)), 4, 1),
    "geoda_promien": (geoda_promien, 4, 1),
    "geoda_pryzmat": (geoda_pryzmat, 1, 0),
    "geoda_kalejdoskop": (geoda_kalejdoskop, 3, 3),
    "geoda_szkielko_1": (geoda_szkielko((240, 128, 232), (255, 200, 250)), 1, 0),
    "geoda_szkielko_2": (geoda_szkielko((58, 196, 200), (170, 252, 242)), 1, 0),
    "geoda_opal": (geoda_opal, 1, 0),
    "geoda_perla": (geoda_perla, 1, 0),
    "geoda_zagiel": (geoda_zagiel, 1, 0),
    "geoda_kregi": (geoda_kregi, 1, 0),
    "geoda_manta_cien": (geoda_manta_cien, 1, 0),
    "geoda_bum": (geoda_bum, 1, 0),
    "geoda_pekniecie": (geoda_pekniecie, 1, 0),
    "geoda_szklo": (geoda_szklo, 1, 0),
    "geoda_stozek": (geoda_stozek, 1, 0),
    "geoda_wzrok": (geoda_wzrok, 4, 1),
    "geoda_wypalone": (geoda_wypalone, 1, 0),
    "geoda_rogi": (geoda_rogi, 1, 0),
    "geoda_kopyto": (geoda_kopyto, 1, 0),
    "geoda_podrzut": (geoda_podrzut, 1, 0),
    "geoda_scianki": (geoda_scianki, 1, 0),
    "geoda_snop": (geoda_snop, 3, 1),
    "geoda_spekana": (geoda_spekana, 1, 0),
    "geoda_zzz": (geoda_zzz, 1, 0),
    "geoda_szyba_f": (pane_of((150, 84, 246), (212, 168, 255)), 1, 0),
    "geoda_szyba_t": (pane_of((44, 200, 210), (184, 255, 246)), 1, 0),
    "geoda_szyba_r": (pane_of((244, 98, 212), (255, 204, 246)), 1, 0),
    "geoda_rozeta": (rosette(True), 1, 0),
    "geoda_rozeta_ciemna": (rosette(False), 1, 0),
    "geoda_rdzen": (geoda_rdzen, 4, 1),
    "geoda_katomierz": (geoda_katomierz, 1, 0),
    "geoda_klejnoty": (geoda_klejnoty, 1, 0),
    "geoda_olsnienie": (geoda_olsnienie, 1, 0),
    "geoda_pajeczyna": (geoda_pajeczyna, 1, 0),
    "geoda_lupa": (geoda_lupa, 1, 0),
    "geoda_iskra": (geoda_iskra, 1, 0),
    "geoda_tecza": (geoda_tecza, 1, 0),
    "geoda_wstega": (geoda_wstega, 1, 0),
    "geoda_szlif": (geoda_szlif, 1, 0),
    "geoda_zajaczki": (geoda_zajaczki, 1, 0),
    "geoda_rozblysk": (geoda_rozblysk, 1, 0),
}

SKIN = {"s": "geoda_barwy", "k": "geoda_krysztal", "o": "geoda_opal", "g": "geoda_szklo", "f": "geoda_scianki", "c": "geoda_spekana", "j": "geoda_klejnoty", "d": "geoda_szlif"}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("geoda_rysy", "geoda_kalejdoskop", "geoda_kregi", "geoda_manta_cien", "geoda_wypalone", "geoda_kopyto", "geoda_katomierz", "geoda_zajaczki")}
    for name in ("geoda_pyl", "geoda_blysk", "geoda_szpony", "geoda_cztery_szpony", "geoda_motyl_r", "geoda_motyl_t", "geoda_pryzmat", "geoda_perla", "geoda_zagiel", "geoda_bum",
                 "geoda_pekniecie", "geoda_stozek", "geoda_rogi", "geoda_podrzut", "geoda_snop", "geoda_zzz", "geoda_szyba_f", "geoda_szyba_t", "geoda_szyba_r", "geoda_rozeta",
                 "geoda_rozeta_ciemna", "geoda_olsnienie", "geoda_pajeczyna", "geoda_lupa", "geoda_iskra", "geoda_rozblysk"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["geoda_witraz"] = ({"t": "geoda_rozeta"}, flat("t"))  # its light on the ground
    made["geoda_katomierz_stoi"] = ({"t": "geoda_katomierz"}, shining("t"), UPRIGHT)
    for side, first in (("l", True), ("p", False)):  # the same, cut in two
        made["geoda_katomierz_" + side] = ({"t": "geoda_katomierz"}, half_sheet(first), UPRIGHT)
    made["geoda_kalejdoskop_p"] = ({"t": "geoda_kalejdoskop"}, shining("t"), UPRIGHT)
    made["geoda_tecza"] = ({"t": "geoda_tecza"}, standing("t", -8, 24, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)  # two wide, one high
    for name in ("geoda_promien", "geoda_wzrok", "geoda_rdzen", "geoda_wstega"):
        made[name] = ({"t": name}, beamed("t", .5))
    for name in ("geoda_szkielko_1", "geoda_szkielko_2"):
        made[name] = ({"t": name}, flat("t") + [sheet_of("t", "x", 0, 16, 0, 16)])
    for name, parts in (("geoda_odlamek", splinter(VIOLET)), ("geoda_odlamek_t", splinter(SEA)), ("geoda_odlamek_b", splinter(CLEAR)), ("geoda_odlamek_r", splinter(ROSY)),
                        ("geoda_pantera", panther()), ("geoda_rana", wounds()), ("geoda_fala", breaker()), ("geoda_zadlo", sting()), ("geoda_ogon", tail()),
                        ("geoda_manta", ray_body()), ("geoda_manta_p", ray_wing()), ("geoda_manta_l", mirrored(ray_wing())),
                        ("geoda_kawalek", lump()), ("geoda_druza", druse()), ("geoda_skorupa_l", shell()), ("geoda_skorupa_p", mirrored(shell())),
                        ("geoda_okulary", spectacles()), ("geoda_pioro", feather()), ("geoda_soczewka", lens()), ("geoda_powieka_g", lid()), ("geoda_powieka_d", upside_down(lid())),
                        ("geoda_oko", eyeball()), ("geoda_nic", thread()),
                        ("geoda_polka", ledge()), ("geoda_grzebien", crest()), ("geoda_duch_gor", mountain()),
                        ("geoda_taran", plough()), ("geoda_kolce", spikes()), ("geoda_wieza", horn_tower()),
                        ("geoda_zuwaczka_p", mandible()), ("geoda_zuwaczka_l", mirrored(mandible())), ("geoda_szew", seam()), ("geoda_kolo", grindstone()),
                        ("geoda_surowy_g", point_up(21, -12, 27, (0, 1))), ("geoda_surowy_d", point_down(21, 28, -10, (1, 0))), ("geoda_scianka_f", pane(0)), ("geoda_scianka_t", pane(1)), ("geoda_surowy_rysy", cracked(10.8, 20.4, 19.4)),
                        ("geoda_gargulec", statue()), ("geoda_gruz", rubble()), ("geoda_skrzydlo_p", wing()), ("geoda_skrzydlo_l", mirrored(wing())), ("geoda_rama", frame()),
                        ("geoda_palec", finger()), ("geoda_piesc", fist()), ("geoda_kolumna", column()), ("geoda_gora", massif()),
                        ("geoda_grot", spearhead()), ("geoda_wlocznia", spear()), ("geoda_kreska", hairline()), ("geoda_pion", plumb()), ("geoda_ostrza", blades()),
                        ("geoda_kula_f", geode_ball(LIGHT, VIOLET)), ("geoda_kula_t", geode_ball(SHINE, SEA)), ("geoda_kula_r", geode_ball(BLUSH, ROSY)), ("geoda_skrzynia", chest()), ("geoda_wieko", chest_lid()),
                        ("geoda_polowka_f", geode_half(VIOLET, BRIGHT)), ("geoda_polowka_t", geode_half(SEA, TEALED)), ("geoda_polowka_r", geode_half(ROSY, PINK)),
                        ("geoda_klejnot_czerwony", brilliant(RUBY)), ("geoda_klejnot_zielony", emerald_cut(EMERALD)), ("geoda_klejnot_niebieski", emerald_cut(SAPPHIRE)), ("geoda_klejnot_zolty", brilliant(TOPAZ)),
                        ("geoda_klejnot_fioletowy", brilliant(PURPLE)), ("geoda_klejnot_bialy", brilliant(DIAMOND)), ("geoda_klejnot_rozowy", brilliant(ROSE_STONE)), ("geoda_klejnot_pomaranczowy", emerald_cut(CITRINE)),
                        ("geoda_mlotek", hammer()), ("geoda_dluto", chisel()), ("geoda_brylant_r", polished(3)), ("geoda_brylant_b", polished(2)), ("geoda_brylant_rysy", polished(0, True)), ("geoda_lapka", claw()),
                        ("geoda_scianka_r", pane(3)), ("geoda_scianka_b", pane(2)),
                        ("geoda_strzala_czerwona", arrow(RUBY)), ("geoda_strzala_pomaranczowa", arrow(CITRINE)), ("geoda_strzala_zolta", arrow(TOPAZ)), ("geoda_strzala_zielona", arrow(EMERALD)),
                        ("geoda_strzala_niebieska", arrow(SAPPHIRE)), ("geoda_strzala_fioletowa", arrow(PURPLE)), ("geoda_strzala_rozowa", arrow(ROSE_STONE)), ("geoda_strzala_biala", arrow(DIAMOND)),
                        ("geoda_diament_j", finished(0)), ("geoda_diament_c", finished(1)), ("geoda_diamencik", finished(0, 1, 12, -6, 9, 15)), ("geoda_klatka", cage())):
        used = {f["texture"][1:] for e in parts for f in e["faces"].values()}
        made[name] = ({key: SKIN[key] for key in sorted(used)}, parts)
    return made
