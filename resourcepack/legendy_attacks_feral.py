"""Shapes of the beast gauntlets (Feral). See `legendy_attacks.py`.

The idea: a beast lives in the gauntlets. The gauntlets strike themselves; what they leave are its marks: three
scratches side by side, a paw print in the floor, teeth that snap shut, and when it is let out, the beast itself.
"""

import math

import numpy as np

from legendy_attack_kit import (UPRIGHT, alongside, blur, box, facing, fbm, flat, grid, paint, pen, plane,
                                puff, ribbon, shining, soft, star, strip, swatches, swath, swept)

# From the glow around a claw to its white-hot edge.
BEAST = ((0, 120, 46, 0, 0), (.14, 176, 72, 8, .32), (.34, 232, 124, 18, .7), (.56, 255, 184, 40, .94),
         (.78, 255, 230, 128, 1), (1, 255, 255, 236, 1))
HIDE = ((0, 60, 30, 14, 0), (.2, 104, 54, 22, .9), (.5, 164, 92, 36, 1), (.8, 214, 138, 62, 1), (1, 250, 196, 110, 1))
DUST = ((0, 96, 78, 60, 0), (.3, 122, 102, 80, .5), (.65, 164, 142, 114, .72), (1, 206, 186, 154, .85))


def bestia_pazury():
    """Three scratches, torn from the upper right to the lower left: wide in the middle, ragged at the far end."""
    n = 128
    heat = np.zeros((n, n))
    for k, (move, long) in enumerate(((-.36, .8), (0, 1), (.36, .86))):
        curve = lambda t, m=move, l=long: ((.86 - 1.72 * t) * l + m * .62 + .16 * np.sin(t * math.pi), (-.86 + 1.72 * t) * l + m * .62 + .1 * np.sin(t * math.pi))
        inside, along, side = ribbon(n, curve, lambda t: .118 * np.sin(np.clip(t, .02, .98) * math.pi) ** .75 * (1 - .25 * t))
        rough = fbm((n, n), (14, 14), 31 + k)
        core = np.clip(1.28 - np.abs(side) * (1 + .7 * rough), 0, 1)
        heat = np.maximum(heat, np.where(inside, core * np.where(along > .7, 1 - .6 * soft(rough, .4, .7) * (along - .7) / .3, 1), 0))
    return paint(np.maximum(heat, blur(heat, 3.2) * .5), BEAST, 9)


def bestia_smuga():
    """The way of the claws through the air: three bands side by side."""
    n = 160
    u, v, r, t = swept(n, 150)
    alive = (t > 0) & (t < 1)
    heat = np.zeros((n, n))
    for middle, wide, long in ((.92, .05, 1), (.765, .046, .86), (.61, .04, .7)):
        s = np.clip(t / long, 0, 1)
        half = wide * (1 - s) ** .7
        heat = np.maximum(heat, np.where(alive & (t < long), np.clip(1.3 - np.abs(r - middle) / np.maximum(half, 1e-3), 0, 1) * (1 - .62 * s), 0))
    veil = np.where(alive & (r > .5) & (r < .96), .22 * np.clip(1 - t, 0, 1) ** 1.6 * (.6 + .6 * fbm((n, n), (8, 8), 4)), 0)
    return paint(np.maximum(heat, np.maximum(veil, blur(heat, 2.4) * .4)), BEAST, 9)


def paw(u, v, size=1.0):
    """A paw print: where the pads are (0..1, softer at their edges) and the points of the claws."""
    def pad(x, y, a, b, turn=0.0):
        c, s = math.cos(turn), math.sin(turn)
        du, dv = (u - x * size) * c + (v - y * size) * s, -(u - x * size) * s + (v - y * size) * c
        return np.clip((1 - np.hypot(du / (a * size), dv / (b * size))) * 4, 0, 1)
    pads = np.maximum.reduce([
        pad(0, .4, .36, .3), pad(-.24, .5, .24, .24), pad(.24, .5, .24, .24),
        pad(-.56, .02, .17, .24, .5), pad(-.21, -.24, .18, .26, .14), pad(.21, -.24, .18, .26, -.14), pad(.56, .02, .17, .24, -.5)])
    claws = np.maximum.reduce([pad(-.7, -.34, .06, .17, .5), pad(-.27, -.68, .06, .18, .14), pad(.27, -.68, .06, .18, -.14), pad(.7, -.34, .06, .17, -.5)])
    return pads, claws


def bestia_trop():
    """The print of a huge paw, burnt into the floor."""
    n = 128
    u, v = grid(n)
    wob = .03 * (fbm((n, n), (10, 10), 8) * 2 - 1)
    pads, claws = paw(u + wob, v + wob)
    grain = fbm((n, n), (12, 12), 15)
    edge = np.clip(1 - np.abs(pads - .5) * 2.2, 0, 1)
    heat = np.where(pads > .04, .3 + .22 * grain + .5 * edge, 0)
    heat = np.maximum(heat, claws * 1.0)
    return paint(np.maximum(heat, blur(np.maximum(pads, claws), 4) * .34), BEAST, 9)


def bestia_krag():
    """The ring of a punch, seen from the front: a jagged edge, short strokes flying outwards."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / (2 * math.pi) % 1
    saw = np.abs((a * 18) % 1 - .5) * 2
    heat = np.clip(1.2 - np.abs(r - (.6 + .07 * saw)) / .055, 0, 1)
    rng = np.random.default_rng(3)
    k = (a * 18).astype(int) % 18
    long, off = rng.uniform(.1, .26, 18)[k], np.abs((a * 18) % 1 - .5) * 2 * math.pi * r / 18
    out = (r - .72) / long
    heat = np.maximum(heat, np.where((out > 0) & (out < 1) & (off < .03 * (1 - out)), 1 - .5 * out, 0))
    return paint(np.maximum(heat, blur(heat, 2.6) * .5), BEAST, 9)


def bestia_fala():
    """A ring of sound on the floor: three saw-toothed waves, each fainter than the one before it."""
    n = 192
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / (2 * math.pi) % 1
    heat = np.zeros((n, n))
    for at, high, wide, strong in ((.86, .07, .034, 1), (.66, .06, .024, .72), (.48, .05, .018, .5)):
        saw = np.abs((a * 28 + at * 3) % 1 - .5) * 2
        heat = np.maximum(heat, np.clip(1.2 - np.abs(r - at - high * (saw - .5)) / wide, 0, 1) * strong)
    return paint(np.maximum(heat, blur(heat, 3) * .45), BEAST, 9)


def bestia_smugi():
    """Strokes of speed behind a fist, seen from above: they begin at the top."""
    n = 96
    u, v = grid(n)
    rng = np.random.default_rng(12)
    heat = np.zeros((n, n))
    for k in range(9):
        x, top, long = -.8 + .2 * k, rng.uniform(-.96, -.5), rng.uniform(.8, 1.4)
        s = (v - top) / long
        heat = np.maximum(heat, np.where((s > 0) & (s < 1), soft(.05 * (1 - s) - np.abs(u - x), 0, .02) * (1 - .5 * s), 0))
    return paint(heat, BEAST, 8)


# ---------------------------------------------------------------- the beast

def _run(phase):
    """One picture of the beast at a gallop, head to the right: `phase` 0..1 of its stride."""
    def draw(d, at, half):
        turn = phase * 2 * math.pi
        apart, lift = math.cos(turn), .06 * math.sin(turn)  # 1 = all legs apart, -1 = gathered under the body
        y0 = -.16 - lift

        def poly(*points):
            d.polygon([at(x, y) for x, y in points], fill=255)

        def limb(*joints):  # (x, y, half width) from the body down
            for (x, y, w), (x2, y2, w2) in zip(joints, joints[1:]):
                long = math.hypot(x2 - x, y2 - y) or 1
                nx, ny = (y2 - y) / long, -(x2 - x) / long
                poly((x + nx * w, y + ny * w), (x2 + nx * w2, y2 + ny * w2), (x2 - nx * w2, y2 - ny * w2), (x - nx * w, y - ny * w))
            for x, y, w in joints:
                (px, py), r = at(x, y), w * half
                d.ellipse([px - r, py - r, px + r, py + r], fill=255)

        # Hips, a narrow belly, a deep chest and high shoulders.
        poly((-.62, y0 - .12), (-.46, y0 - .26), (-.16, y0 - .2 - .05 * apart), (.12, y0 - .36), (.36, y0 - .36), (.54, y0 - .12),
             (.46, y0 + .2), (.26, y0 + .3), (0, y0 + .14 - .06 * apart), (-.28, y0 + .1 - .04 * apart), (-.46, y0 + .16), (-.64, y0 + .08))
        for k in range(8):  # the mane, blown backwards
            x, tall = .5 - .1 * k, (.2, .26, .3, .3, .26, .22, .16, .12)[k]
            poly((x + .08, y0 - .26), (x - .16, y0 - .3 - tall - .03 * math.sin(k * 2.1 + turn)), (x - .1, y0 - .22))
        hx, hy = .56, y0 - .2 + .05 * apart
        poly((hx - .22, hy - .2), (hx + .02, hy - .2), (hx + .12, hy - .11), (hx + .36, hy - .06), (hx + .4, hy + .02), (hx + .36, hy + .07), (hx + .1, hy + .08), (hx - .2, hy + .24))
        poly((hx - .1, hy + .1), (hx + .08, hy + .16), (hx + .28, hy + .22), (hx + .26, hy + .29), (hx + .02, hy + .29), (hx - .2, hy + .22))
        for x in (.16, .24, .33):  # upper teeth
            poly((hx + x - .025, hy + .06), (hx + x + .025, hy + .06), (hx + x, hy + .15))
        poly((hx - .16, hy - .14), (hx - .24, hy - .36), (hx + .0, hy - .18))
        limb((-.58, y0 - .06, .07), (-.76, y0 - .2 - .08 * apart, .05), (-.94, y0 - .2 - .16 * apart, .035))
        poly((-.88, y0 - .24 - .14 * apart), (-1, y0 - .34 - .2 * apart), (-.98, y0 - .1 - .16 * apart), (-.88, y0 - .14 - .14 * apart))
        # Legs: the far ones a part of a step behind the near ones.
        for hip, way, late, thick in ((-.46, -1, .14, .1), (.3, 1, .18, .09), (-.5, -1, 0, .13), (.36, 1, .05, .115)):
            swing, high = math.cos(turn + late * 2 * math.pi), max(0, -math.sin(turn + late * 2 * math.pi))
            foot = (hip + .4 * way * swing, .66 - .2 * high)
            knee = ((hip + foot[0]) / 2 - .09 * way, (y0 + foot[1]) / 2 + .1)
            limb((hip, y0 + .02, thick), (*knee, thick * .72), (*foot, .05))
            limb((foot[0] - .02, foot[1] + .02, .055), (foot[0] + .1, foot[1] + .03, .045))
    return pen(128, draw, 3)


def bestia_zwierz(phase=0.0):
    """The beast at a gallop, seen from the side: a spirit, hottest along its outline."""
    body = _run(phase)
    n = len(body)
    u, v = grid(n)
    rim = np.clip(body - blur(body, 1.5) * .98, 0, 1) * 2.1
    heat = np.where(body > .4, .3 + .2 * fbm((n, n), (9, 5), 22) + .16 * soft(-v, -.1, .6) + rim, 0)
    turn = phase * 2 * math.pi
    eye = np.hypot(u - .63, (v + .42 + .06 * math.sin(turn) - .05 * math.cos(turn)) * 1.3)
    heat = np.where(eye < .075, np.where(eye < .042, 1, .14), heat)
    return paint(np.maximum(heat, blur(body, 3.4) * .34), BEAST, 9)


def bestia_kly():
    """One row of teeth, points down, seen from the front."""
    u, v = plane(96, 48)
    heat = np.zeros_like(u)
    for x, wide, tall in ((-.82, .13, .7), (-.56, .15, 1.0), (-.28, .12, .72), (0, .11, .62), (.28, .12, .72), (.56, .15, 1.0), (.82, .13, .7)):
        s = (v + .9) / (1.8 * tall)
        w = wide * np.clip(1 - s, 0, 1) ** .8
        heat = np.maximum(heat, np.where((s > 0) & (s < 1), np.clip(1.3 - np.abs(u - x) / np.maximum(w, 1e-3) * .9, 0, 1), 0))
    gum = np.where(v < -.62, .5, 0) * (np.abs(u) < .96)
    return paint(np.maximum(np.maximum(heat, gum), blur(heat, 2) * .5), BEAST, 8)


def bestia_siersc():
    """Swatches: hide light, mid, dark, mane, teeth, eye, tongue, nose."""
    return swatches(((240, 172, 74), (206, 122, 40), (138, 70, 22), (255, 206, 96), (255, 250, 226), (255, 255, 200), (190, 50, 34), (60, 26, 14)),
                    .09, 5, glow=(4, 5))


LIGHT, MID, DARK, MANE, TOOTH, EYE, TONGUE, NOSE = range(8)


def head():
    """The head of the beast, looking ahead (-z), its lower jaw missing: that one opens."""
    parts = [box((2.4, 5, 3), (13.6, 13, 12), MID), box((3.4, 12.6, 3.6), (12.6, 14.2, 11), LIGHT),
             box((4.4, 5.6, -4), (11.6, 9.4, 3.2), LIGHT), box((4.9, 9.2, -3.4), (11.1, 10.4, 3.4), MID), box((6, 8.6, -4.8), (10, 10.6, -3.2), NOSE),
             # brows and eyes
             box((3, 10.6, 2), (7, 12.4, 3.6), DARK, turn=("z", -14), origin=(5, 11.5, 2.8)), box((9, 10.6, 2), (13, 12.4, 3.6), DARK, turn=("z", 14), origin=(11, 11.5, 2.8)),
             box((3.9, 9.4, 2.4), (6.4, 10.8, 3.4), EYE, glow=True), box((9.6, 9.4, 2.4), (12.1, 10.8, 3.4), EYE, glow=True),
             # ears
             box((2, 13, 5), (5, 18, 7), MID, turn=("z", 18), origin=(3.5, 13, 6)), box((11, 13, 5), (14, 18, 7), MID, turn=("z", -18), origin=(12.5, 13, 6)),
             box((2.8, 13.4, 4.7), (4.2, 16.6, 5.4), DARK, turn=("z", 18), origin=(3.5, 13, 6)), box((11.8, 13.4, 4.7), (13.2, 16.6, 5.4), DARK, turn=("z", -18), origin=(12.5, 13, 6))]
    # upper teeth
    for x, tall in ((4.6, 3.4), (6.2, 1.5), (7.5, 1.5), (8.8, 1.5), (10.2, 3.4)):
        parts.append(box((x, 5.6 - tall, -3.8), (x + 1.2, 5.8, -2.8), TOOTH, glow=True))
    for z in (-1.6, .4):
        parts += [box((4.5, 4.2, z), (5.3, 5.8, z + 1), TOOTH, glow=True), box((10.7, 4.2, z), (11.5, 5.8, z + 1), TOOTH, glow=True)]
    # the mane: two rows of locks that fly backwards
    for row, (z, out, size) in enumerate(((9, 0, 6), (12, 1.2, 7.4))):
        for k, (x, y, a) in enumerate(((1.6, 4, 40), (.4, 8, 20), (2, 12, -10), (6.6, 14, 0), (11.2, 12, 10), (12.8, 8, -20), (11.6, 4, -40))):
            wide = 3.0
            parts.append(box((x, y - 1 + (row * .6), z), (x + wide, y + 3, z + size), MANE if (k + row) % 2 else LIGHT, turn=("x", 22.5 if y > 8 else -12), origin=(x + 1.5, y + 1, z)))
    return parts


def jaw():
    """The lower jaw; the hinge is in the middle of the model."""
    parts = [box((4.6, 6.4, -3), (11.4, 8.4, 8.6), MID), box((5.6, 8.2, -2), (10.4, 8.8, 6), TONGUE), box((4.4, 6, 4), (11.6, 9, 9.4), DARK)]
    for x, tall in ((4.8, 2.8), (6.4, 1.3), (7.5, 1.3), (8.6, 1.3), (10, 2.8)):
        parts.append(box((x, 8.2, -2.8), (x + 1.1, 8.4 + tall, -1.8), TOOTH, glow=True))
    return parts


def shard():
    """A splinter of the beast's energy."""
    return [box((6.6, 4, 6.8), (9.4, 12, 9.2), MANE, turn=("z", 22.5), glow=True), box((7.4, 2.4, 7.4), (8.6, 13.6, 8.6), TOOTH, turn=("z", 22.5), glow=True)]


PICTURES = {
    "bestia_pazury": (bestia_pazury, 1, 0),
    "bestia_smuga": (bestia_smuga, 1, 0),
    "bestia_trop": (bestia_trop, 1, 0),
    "bestia_krag": (bestia_krag, 1, 0),
    "bestia_fala": (bestia_fala, 1, 0),
    "bestia_smugi": (bestia_smugi, 1, 0),
    "bestia_zwierz": (bestia_zwierz, 6, 1),
    "bestia_kly": (bestia_kly, 1, 0),
    "bestia_blysk": (lambda: star(BEAST, 17, 7), 1, 0),
    "bestia_kurz": (lambda: puff(64, 9, DUST), 1, 0),
    "bestia_siersc": (bestia_siersc, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("bestia_trop", "bestia_fala", "bestia_smugi")}
    made["bestia_smuga"] = ({"t": "bestia_smuga"}, swath("t"))
    made["bestia_pazury"] = ({"t": "bestia_pazury"}, shining("t"), UPRIGHT)
    made["bestia_krag"] = ({"t": "bestia_krag"}, shining("t"), UPRIGHT)
    made["bestia_blysk"] = ({"t": "bestia_blysk"}, shining("t"), UPRIGHT)
    made["bestia_kly"] = ({"t": "bestia_kly"}, strip("t", 1.6, .8), UPRIGHT)
    made["bestia_kurz"] = ({"t": "bestia_kurz"}, facing("t"))
    # The scratches once more, in the floor, and the strokes of speed standing up.
    made["bestia_rysy"] = ({"t": "bestia_pazury"}, flat("t"))
    made["bestia_ped"] = ({"t": "bestia_smugi"}, shining("t"), UPRIGHT)
    sheets, pressed = alongside("t", 2.2, 2.2)
    made["bestia_zwierz"] = ({"t": "bestia_zwierz"}, sheets, pressed)
    made["bestia_leb"] = ({"s": "bestia_siersc"}, head())
    made["bestia_zuchwa"] = ({"s": "bestia_siersc"}, jaw())
    made["bestia_odprysk"] = ({"s": "bestia_siersc"}, shard())
    return made
