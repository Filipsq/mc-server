"""DRAVEN, the Dragon Greatsword: the sword is heavy, and behind every blow stands a piece of a dragon.

Wings, a paw, a tail, a head and at last the whole mouth: each attack shows another part of the same animal, so that a
player who has seen all of them has met the dragon. Its body is built of boxes in the red scales and the horn of the
sword itself; only what burns, smokes or flies is a picture.
One weapon of legendy_attacks.py, which explains the parts of such a file and builds it."""

import math

import numpy as np
from PIL import Image, ImageDraw

from legendy_attack_kit import (GLIDING, HIGHEST, LOWEST, UPRIGHT, blur, cracks, crossed, face, fbm, flat, gliding, noise, over, paint, plane, puff, sheet_of, shining, soft, standing, star,
                                swath, swept, tone)

FIRE = [(0, 74, 8, 6, 0), (.16, 126, 20, 10, .6), (.36, 206, 50, 14, .95), (.58, 255, 122, 26, 1), (.8, 255, 204, 84, 1), (1, 255, 249, 214, 1)]
SMOKE = [(0, 30, 23, 26, 0), (.25, 48, 38, 42, .7), (.6, 82, 68, 70, .88), (1, 128, 110, 106, .95)]
DUST = [(0, 120, 100, 84, 0), (.3, 150, 128, 106, .45), (.7, 198, 176, 148, .75), (1, 238, 222, 196, .9)]
HIDE = 64  # side of the picture the body is cut from: scales, belly, horn and mouth, a quarter each


# ---------------------------------------------------------------- the skin of the dragon

def smok_skora():
    """Top left the scales of the back, top right the plates of the belly, below them horn, and mouth over embers."""
    n = HIDE // 2
    y, x = np.mgrid[0:n, 0:n]
    rng = np.random.default_rng(5)
    out = np.ones((HIDE, HIDE, 4))
    row = y // 5
    a, b = (x + 4 * (row % 2)) % 8 - 3.5, y % 5
    edge = np.abs(a) / 4 + (b / 5) ** 2.2
    lit = np.where(edge > .98, .34, np.where((b == 3) & (np.abs(a) < 2.6), 1.0, .62 + .1 * (2 - b) / 2))
    lit = lit + rng.random((n // 4 + 1, n // 4 + 1))[row % 8, ((x + 4 * (row % 2)) // 8) % 8] * .16 - .08
    ramp = [(0, 44, 12, 14), (.35, 92, 26, 22), (.62, 160, 46, 34), (.8, 202, 78, 50), (1, 236, 132, 84)]
    out[:n, :n, :3] = np.stack([np.interp(lit, [r[0] for r in ramp], [r[i] for r in ramp]) for i in (1, 2, 3)], axis=-1) / 255
    plate = np.where(y % 6 == 5, .5, np.where(y % 6 == 0, 1.12, 1.0)) * (1 - .05 * rng.random((n, n)))
    out[:n, n:, :3] = np.clip(np.array([226, 160, 104]) / 255 * plate[..., None], 0, 1)
    grain = 1 - .16 * (noise((n, n), (4, 16), 8) > .62) - .05 * rng.random((n, n))
    horn = np.array([[250, 236, 204], [214, 186, 138]]) / 255
    out[n:, :n, :3] = np.clip((horn[0] + (horn[1] - horn[0]) * (y / n)[..., None]) * grain[..., None], 0, 1)
    mouth = np.where((y % 4 == 3) & (rng.random((n, n)) > .3), .72, 1.0)
    out[n:, n:, :3] = np.clip(np.array([142, 34, 32]) / 255 * mouth[..., None], 0, 1)
    ember = paint(.5 + .5 * fbm((n // 2, n), (3, 5), 21), FIRE, 6)
    out[n + n // 2:, n:, :3] = ember[..., :3]
    return out


SCALES, BELLY, HORN, MOUTH, EMBER, EYE = (0, 0, 8), (8, 0, 8), (0, 8, 8), (8, 8, 4), (8, 12, 4), None


def part(frm, to, kind=SCALES, turn=None, origin=None, glow=False):
    """A box of the body. One pixel of the skin for each pixel of the model, so that the scales stay equally large."""
    faces = {}
    x, y, room = kind
    for side in ("north", "south", "east", "west", "up", "down"):
        a, b = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[side]
        w, h = min(7.9, (to[a] - frm[a]) / 4), min(room - .1, (to[b] - frm[b]) / 4)
        u, v = x + (abs(frm[a]) * 1.7 % max(.01, 8 - w)), y + (abs(frm[b]) * 1.3 % max(.01, room - h))
        faces[side] = face("s", (u, v, u + w, v + h))
    element = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "faces": faces}
    if glow:
        element["light_emission"] = 15
        element["shade"] = False
    if turn:
        middle = [(p + q) / 2 for p, q in zip(frm, to)]
        element["rotation"] = {"axis": turn[0], "angle": round(turn[1], 3), "origin": [round(c, 3) for c in (origin or middle)]}
    return element


def bar(a, b, y0, y1, wide, kind=SCALES, more=0.0):
    """A box that lies on the ground plan from `a` to `b` (x, z). Before it is turned it lies along z or across,
    whichever is nearer, or the other way if only that keeps it inside the space of a model."""
    dx, dz = b[0] - a[0], b[1] - a[1]
    cx, cz, half = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, math.hypot(dx, dz) / 2 + more
    angle = -math.degrees(math.atan2(dx, -dz))
    nearer = round(angle / 90)
    for quarter in (nearer, nearer + 1):
        x, z = (wide / 2, half) if quarter % 2 == 0 else (half, wide / 2)
        if min(cx - x, cz - z) >= LOWEST and max(cx + x, cz + z) <= HIGHEST:
            break
    return part((cx - x, y0, cz - z), (cx + x, y1, cz + z), kind, ("y", angle - 90 * quarter), (cx, y0, cz))


def tooth(x, z, root, long, wide, lean=0.0, axis="z"):
    """Horn that gets thinner: three boxes. `long` below zero hangs down."""
    out = []
    for share, size in ((.45, 1.0), (.8, .68), (1.0, .36)):
        y0, y1 = sorted((root, root + long * share))
        out.append(part((x - wide * size / 2, y0, z - wide * size / 2), (x + wide * size / 2, y1, z + wide * size / 2), HORN, (axis, lean) if lean else None, (x, root, z)))
    return out


def head():
    """The upper half of a head that looks ahead (-z). The hinge of the jaws is the middle of the model."""
    b = [part((2, 8, 1), (14, 16, 13)), part((3.4, 8.6, -9), (12.6, 13.6, 2)), part((4.2, 8.6, -13), (11.8, 12.4, -8.6)),
         part((3.2, 5, 12), (12.8, 14.6, 19)), part((4, 13.2, -7), (12, 14.4, 2), SCALES, ("x", -4), (8, 13.2, 2)),
         part((3, 8, -12.6), (13, 8.7, 8), MOUTH)]
    for s in (-1, 1):
        m = lambda x: 8 + s * x
        box = lambda x0, x1, y0, y1, z0, z1, *r: part((min(m(x0), m(x1)), y0, z0), (max(m(x0), m(x1)), y1, z1), *r)
        b += [box(2.4, 6.6, 14.6, 17.4, -1.4, 5, HORN, ("x", 14)), box(5.9, 6.5, 11.6, 14, -.4, 3.2, EMBER, None, None, True), box(6.2, 6.62, 11.2, 14.2, 1.1, 1.8, MOUTH),
              box(1.6, 3.2, 12.2, 13.6, -12.2, -10),
              box(3, 5.6, 14.6, 17.4, 9, 17, HORN, ("x", -24), (8, 15, 10)), box(3.3, 5.3, 19.2, 21.2, 15.4, 23, HORN, ("x", -8), (8, 20, 16)), box(3.6, 5, 20.6, 21.8, 22, 27, HORN, ("x", 12), (8, 21, 22)),
              box(5.6, 8.2, 9, 11.4, 8, 14.6, HORN, ("y", s * 22), (m(6), 10, 8))]
        for k, z in enumerate((-12.2, -9.4, -6.6, -3.8, -1)):
            b += tooth(m(3.4 if k == 0 else 4.0), z, 8.8, -(3.4, 2.4, 3.0, 2.2, 2.6)[k], 1.5)
    return b


def jaw():
    b = [part((3.4, 4.6, -9.6), (12.6, 7.4, 9)), part((4.4, 5, -12.8), (11.6, 7.4, -9.4)), part((4, 7.2, -11.6), (12, 7.8, 8), MOUTH),
         part((6.2, 7.8, -8), (9.8, 8.5, 6), EMBER, None, None, True), part((6, 3.4, -11), (10, 4.7, -6), HORN)]
    for s in (-1, 1):
        for k, z in enumerate((-11.6, -8, -5.2, -2.4)):
            b += tooth(8 + s * 3.7, z, 7.2, (3.2, 2.2, 2.6, 2.0)[k], 1.4)
    return b


def tail():
    """Seen from above it winds outwards to the right: what lags behind when the body turns to the left. It begins 8
    pixels away from the middle, thin, so that it never fills the eyes of the player, and ends at 22."""
    out, points = [], []
    for k in range(13):
        t = k / 12
        a, r = math.radians(165 * t ** .82), 8 + 13.4 * t ** .8
        points.append((8 + r * math.sin(a), 8 - r * math.cos(a), 1 - t))
    for k, ((x0, z0, t0), (x1, z1, t1)) in enumerate(zip(points, points[1:])):
        t = 1 - (t0 + t1) / 2
        thick = 1.5 + 3.6 * min(1, .25 + t * 3.4) * (1 - t) ** .7
        out += [bar((x0, z0), (x1, z1), 8 - thick / 2, 8 + thick / 2, thick * 1.1, SCALES, .5), bar((x0, z0), (x1, z1), 8 - thick / 2 - .3, 8 - thick / 4, thick * .8, BELLY, .4)]
        out += tooth((x0 + x1) / 2, (z0 + z1) / 2, 8 + thick / 2 - .3, 1.3 + thick * .34, .9 + thick * .22)
    x, z, _ = points[-1]
    dx, dz = x - points[-2][0], z - points[-2][1]
    size = math.hypot(dx, dz)
    dx, dz = dx / size, dz / size
    out.append(bar((x, z), (x + dx * 3.4, z + dz * 3.4), 6.7, 9.3, 3.2, HORN))
    for s in (-1, 1):
        out.append(bar((x + dx * .6, z + dz * .6), (x + dx * 2.2 - dz * s * 4, z + dz * 2.2 + dx * s * 4), 7.2, 8.8, 1.5, HORN))
    out.append(bar((x + dx * 3, z + dz * 3), (x + dx * 6, z + dz * 6), 7.3, 8.7, 1.5, HORN))
    return out


def paw():
    """A front paw that has just come down: the wrist behind, three fingers ahead at 0 and 36 degrees to the sides, and
    claws that stand in the ground (y = 8 is the floor)."""
    out = [part((3.6, 10, 9), (12.4, 15.6, 16)), part((4.4, 13, 13), (11.6, 21, 20), SCALES, ("x", -18), (8, 14, 16)), part((4, 8.4, 9.6), (12, 10.2, 15.6), BELLY)]
    for turn in (-36, 0, 36):
        a = math.radians(turn)
        at = lambda r: (8 + r * math.sin(a) + turn / 36 * 2.2, 10.5 - r * math.cos(a))
        out += [bar(at(-1.5), at(4.6), 10.6, 15, 3.8, SCALES), bar(at(4), at(8.6), 10, 13.8, 3.2, SCALES), bar(at(4.2), at(6.6), 13.4, 14.8, 1.6, HORN),
                bar(at(8.2), at(11.2), 10, 13.2, 2.4, HORN), bar(at(10.6), at(12.8), 7.6, 12, 1.8, HORN), bar(at(12.2), at(13.6), 5.6, 9.6, 1.1, HORN)]
    return out


def mouth(upper):
    """The mouth of the ultimate, 48 pixels long. Its hinge is 22 pixels behind the middle, where the player stands."""
    b = []
    if upper:
        b += [part((-3, 9, 13), (19, 20, 31)), part((-1.4, 9, -4), (17.4, 16, 14)), part((.6, 9, -13), (15.4, 14, -3.4)), part((2.4, 9.4, -16), (13.6, 13, -12.4)),
              part((-2, 8.2, -13), (18, 9.2, 30), MOUTH), part((1, 14.8, -9), (15, 17.6, 14), SCALES, ("x", -6), (8, 15.2, 14))]
        b += [part((7, 17.4 + .5 * k, 24 - 7 * k), (9, 21.6 - .9 * k, 27.6 - 7 * k), HORN, ("x", -20)) for k in range(3)]
        for s in (-1, 1):
            m = lambda x: 8 + s * x
            box = lambda x0, x1, y0, y1, z0, z1, *r: part((min(m(x0), m(x1)), y0, z0), (max(m(x0), m(x1)), y1, z1), *r)
            b += [box(10.8, 11.7, 13, 17.4, 14.5, 21, EMBER, None, None, True), box(11.5, 11.9, 12.6, 17.8, 17, 18.2, MOUTH), box(6, 12.4, 17.6, 21, 12.4, 23, HORN, ("x", 10)),
                  box(3.6, 6.4, 13, 15.4, -14, -10.4), box(5, 9.4, 19, 23, 25, 32, HORN, ("x", -26), (8, 20, 26)), box(10.6, 14.6, 11, 14.6, 22, 32, HORN, ("y", s * 24), (m(11), 12, 22))]
            for k in range(9):
                z = -11.5 + 4.1 * k
                b += tooth(m(6.4 if k == 0 else 8.0 if k < 4 else 9.2), z, 9.4, -(7.4, 4.8, 6.0, 4.4, 5.6, 4.0, 5.0, 3.6, 4.2)[k], 2.6 if k else 3.0)
        b += tooth(5.2, -14, 9.6, -5.4, 2.4) + tooth(10.8, -14, 9.6, -5.4, 2.4)
        return b
    for s in (-1, 1):
        m = lambda x: 8 + s * x
        rail = [(8.6, 27), (9.4, 12), (8.6, 0), (6.4, -10), (2.0, -15)]
        for (x0, z0), (x1, z1) in zip(rail, rail[1:]):
            b += [bar((m(x0), z0), (m(x1), z1), 6.4, 9.4, 3.6, SCALES, .8), bar((m(x0 - 1.1), z0), (m(x1 - 1.1), z1), 9, 9.9, 1.8, MOUTH, .4)]
        for k in range(9):
            z = -10.6 + 4.1 * k
            x = np.interp(z, [p[1] for p in rail[::-1]], [p[0] for p in rail[::-1]])
            b += tooth(m(float(x)), z, 9, (6.6, 4.4, 5.4, 4.0, 5.0, 3.8, 4.6, 3.4, 3.8)[k], 2.5)
        b += tooth(m(2.6), -14.6, 9, 5.0, 2.3)
    return b


# ---------------------------------------------------------------- pictures

def inked(w, h, draw, scale=4):
    """Line work on a picture that need not be square, in its own pixels."""
    big = Image.new("L", (w * scale, h * scale), 0)
    draw(ImageDraw.Draw(big), lambda p: (p[0] * scale, p[1] * scale), scale)
    return np.asarray(big.resize((w, h), Image.BOX)).astype(float) / 255


def wing(open_):
    """A leather wing, hinged at the left edge; `open_` goes from 0 (folded) to 1."""
    def picture():
        w, h = 96, 64
        mix = lambda a, b: a + (b - a) * open_
        shoulder, elbow, wrist = (1, 27), (mix(13, 25), mix(17, 12)), (mix(18, 47), mix(6, 7))
        tips = []
        for angle, long in ((20, 49), (54, 53), (84, 53)):
            a = math.radians(mix(80 + angle * .12, angle))
            tips.append((wrist[0] + long * mix(.82, 1) * math.cos(a), wrist[1] + long * mix(.82, 1) * math.sin(a)))
        body = (1, 50)

        def scallop(a, b, pull):
            c = ((a[0] + b[0]) / 2 + (wrist[0] - (a[0] + b[0]) / 2) * pull, (a[1] + b[1]) / 2 + (wrist[1] - (a[1] + b[1]) / 2) * pull)
            return [((1 - t) ** 2 * a[0] + 2 * t * (1 - t) * c[0] + t * t * b[0], (1 - t) ** 2 * a[1] + 2 * t * (1 - t) * c[1] + t * t * b[1]) for t in np.linspace(0, 1, 14)]
        hem = scallop(tips[0], tips[1], .42) + scallop(tips[1], tips[2], .4) + scallop(tips[2], body, .34)
        skin = inked(w, h, lambda d, at, s: d.polygon([at(p) for p in [shoulder, elbow, wrist] + hem], fill=255))
        bones = [(shoulder, elbow, 5), (elbow, wrist, 4.4)] + [(wrist, tip, 2.6) for tip in tips]
        line = inked(w, h, lambda d, at, s: [d.line([at(a), at(b)], fill=255, width=int(z * s)) for a, b, z in bones])
        high = inked(w, h, lambda d, at, s: [d.line([at((a[0], a[1] - z * .22)), at((b[0], b[1] - z * .22))], fill=255, width=int(z * .4 * s)) for a, b, z in bones])
        near = blur(line, 5)
        veins = noise((h, w), (10, 7), 4)
        v = np.arange(h)[:, None] / h
        lit = np.clip(.72 - near * .9 + .16 * (veins > .62) - .12 * v, 0, 1)
        ramp = [(0, 62, 16, 18, 1), (.3, 98, 26, 24, 1), (.55, 146, 42, 32, 1), (.8, 196, 74, 46, 1), (1, 226, 116, 70, 1)]
        out = paint(np.where(skin > .5, np.maximum(lit, .02), 0), ramp, 7)
        rim = np.clip(blur(1 - skin, 1.6) * 2.2, 0, 1) * (skin > .5) * (v > .18)
        out = over(paint(np.where(rim > .3, .3 + .62 * rim * (.7 + .5 * noise((h, w), (9, 13), 9)), 0), FIRE, 7), out)
        out = over(tone(line > .45, (118, 38, 30)), out)
        out = over(tone(high > .4, (224, 122, 82)), out)
        claws = inked(w, h, lambda d, at, s: d.polygon([at((wrist[0] - 2.4, wrist[1] + 1)), at((wrist[0] + 2.6, wrist[1] + 1)), at((wrist[0] + 2.2, wrist[1] - 7))], fill=255))
        out = over(tone(claws > .4, (246, 230, 196)), out)
        out[..., 3] = (out[..., 3] > .5).astype(float)
        return out
    return picture


def flames(shape, cells, seed, phase, tall=.9, base=1.18):
    """A wall of fire: hot at the foot, torn into tongues at the top."""
    h, w = shape
    y = 1 - (np.arange(h)[:, None] + .5) / h
    x = (np.arange(w)[None, :] + .5) / w * 2 - 1
    top = tall * (.62 + .38 * noise((h, w), (1, cells[1]), seed)[:1]) * np.clip(1.06 - np.abs(x) ** 3.2, 0, 1)
    turmoil = fbm(shape, cells, seed + 3, phase)
    return np.where(y < top * 1.12, base - .95 * (y / np.maximum(top, .05)) ** 1.1 + .85 * (turmoil - .5), 0) * np.clip((1 - np.abs(x)) / .08, 0, 1)


def smok_sciana(phase):
    """The front of the breath, seen from behind or ahead."""
    return paint(flames((64, 96), (4, 7), 31, phase), FIRE, 8)


def smok_kula(phase):
    """A ball of fire that has left the mouth, with its own smoke around it."""
    n = 64
    u, v = plane(n, n)
    r = np.hypot(u, v)
    boil = fbm((n, n), (4, 4), 17, phase)
    heat = 1.2 - r / .74 + .9 * (boil - .5)
    dark = np.where(r < .93 - .3 * fbm((n, n), (6, 6), 23, phase), .45 + .3 * boil, 0) * np.clip((.96 - r) / .1, 0, 1)
    return over(paint(np.where(r < .92, heat, 0), FIRE, 8), paint(dark, SMOKE, 6))


def smoke(seed):
    def picture():
        out = puff(48, seed, SMOKE, 8)
        u, v = plane(48, 48)
        below = np.where(out[..., 3] > .5, np.clip(.5 * (v + .25) - .25 * np.abs(u), 0, 1), 0)[..., None]  # the fire it comes from lights it from below
        out[..., :3] = np.clip(out[..., :3] * (1 - below) + np.array([214, 84, 34]) / 255 * below, 0, 1)
        return out
    return picture


def smok_wachlarz(phase):
    """The breath from above: it comes out of the mouth at the foot of the picture and is hottest at its front."""
    n = 128
    u, v = plane(n, n)
    x, y = u, (1 - v) / 2 * 2  # the mouth is at (0, 0), the end of the way at 2
    r, a = np.hypot(x, y) / 2, np.degrees(np.arctan2(x, np.maximum(y, 1e-6)))
    share = np.abs(a) / 27
    streak = fbm((n, n), (6, 10), 41, phase)
    ray = noise((1, 360), (1, 40), 7)[0][np.clip(a * 3 + 180, 0, 359).astype(int)]
    heat = np.where((share < 1) & (r < 1), .42 + .62 * soft(r, .2, .92) * (1 - .3 * share) + .5 * (streak - .5) + .22 * (ray - .5), 0)
    heat *= np.clip((1 - share) / .22, 0, 1) * np.clip((1 - r) / .07, 0, 1) * soft(r, .02, .12)
    return paint(heat, FIRE, 8)


def gash_heat(across, along, w, h, phase, seed):
    """One claw mark: `across` -1..1 over its width at the widest, `along` 0 at the start and 1 at the end."""
    wide = np.clip(np.sin(np.pi * np.clip(along, 0, 1) ** .72), 0, 1) ** .8
    wobble = (noise((h, w), (9, 1), seed) - .5) * .5 + (noise((h, w), (23, 1), seed + 1) - .5) * .24
    off = np.abs(across - wobble)
    char = np.where((off < .86 * wide + .04) & (along > 0) & (along < 1), 1, 0)
    lava = np.clip(1.12 - off / np.maximum(.5 * wide, 1e-3), 0, 1) * (.74 + .5 * (fbm((h, w), (10, 2), seed + 5, phase) - .3)) * (along > .01) * (along < .985)
    return char, lava


def smok_rysa(phase):
    """The ground torn open by one claw, lava inside. The claw went in at the foot of the picture."""
    w, h = 32, 128
    u, v = plane(w, h)
    char, lava = gash_heat(u / .78, (1 - v) / 2, w, h, phase, 61)
    glow = np.clip(blur(lava, 4) * .5, 0, 1)
    out = paint(np.where(glow > .08, glow, 0), FIRE, 7)
    return over(paint(lava, FIRE, 8), over(tone(char, (38, 20, 18), .94), out))


def smok_krater(phase):
    """Where the dragon came down: burnt ground, cracks, and three claw marks along the way it came."""
    n = 192
    u, v = plane(n, n)
    r = np.hypot(u * 1.42, v)
    burnt = np.clip(1.02 - r / .92, 0, 1) ** .6 * (.8 + .5 * (fbm((n, n), (9, 9), 71) - .5))
    out = tone(np.where(r < .92, burnt, 0), (30, 18, 18), .78)
    net = cracks(n, 77, .8, .9)
    out = over(paint(net * np.clip(1.05 - r, 0, 1) * (.75 + .25 * phase), FIRE, 7), over(tone(net > .1, (24, 12, 12), .9), out))
    for k, (x, long) in enumerate(((-.36, .74), (0, .97), (.36, .74))):
        char, lava = gash_heat((u - x - .05 * v * (k - 1)) / .115, (v / long + 1) / 2, n, n, phase, 80 + k)
        halo = blur(lava, 5) * .5
        out = over(paint(np.where(halo > .08, halo, 0), FIRE, 7), out)
        out = over(paint(lava, FIRE, 8), over(tone(char, (34, 16, 14), .96), out))
    return out


def smok_smuga():
    """The way of the blade: a hot cutting edge, dark red steel behind it and smoke that frays inside."""
    n = 128
    u, v, r, t = swept(n, 118)
    inner, outer = .5 + .34 * np.clip(t, 0, 1) ** 1.2, .975
    s = (outer - r) / np.maximum(outer - inner, 1e-6)
    left = np.where((t >= 0) & (t < 1), np.clip(1.2 - 1.2 * t, 0, 1), 0)
    fray = fbm((n, n), (10, 10), 91)
    body = np.where((s > 0) & (s < 1), 1, 0) * left
    haze = body * np.clip(1.1 - s - .5 * (fray - .3) * (1 + t), 0, 1)
    out = paint(haze * .8, SMOKE, 7)
    red = np.where((s > 0) & (s < .55), np.clip(1 - s / .55, 0, 1) ** .6 * .5, 0) * left
    edge = np.where((s > 0) & (s < .16), 1 - (s / .16) ** 2 * .5, 0) * left
    return over(paint(np.maximum(red, edge), FIRE, 9), out)


def smok_blysk():
    return star(FIRE, 15, 7, 80)


def smok_drapniecie():
    """Three claws went over it."""
    n = 80
    u, v = plane(n, n)
    x, y = (u + v) / math.sqrt(2), (v - u) / math.sqrt(2)
    heat = np.zeros((n, n))
    for k, (shift, long) in enumerate(((-.4, .72), (0, .95), (.4, .72))):
        bow = shift + .13 * (1 - (y / long) ** 2)
        wide = .105 * np.clip(1 - (y / long) ** 2, 0, 1) ** .8
        heat = np.maximum(heat, np.where(np.abs(y) < long, np.clip(1.25 - np.abs(x - bow) / np.maximum(wide, 1e-3) * .8, 0, 1), 0))
    glow = blur(heat, 3) * .45
    return over(paint(heat, FIRE, 8), paint(np.where(glow > .1, glow, 0), FIRE, 6))


def smok_iskry(phase):
    """A handful of embers; each one flickers in its own time."""
    n = 32
    out = np.zeros((n, n, 4))
    rng = np.random.default_rng(12)
    for k in range(9):
        a, away = rng.uniform(0, 2 * math.pi), rng.uniform(2, 13)
        x, y, big = int(16 + away * math.cos(a)), int(16 + away * math.sin(a)), 2 if k % 3 == 0 else 1
        shade = FIRE[(3, 4, 3, 2)[(k + round(phase * 4)) % 4]]
        out[max(0, y - big):y + 1, max(0, x - big):x + 1] = np.array(shade[1:5]) / [255, 255, 255, 1]
    return out


def smok_podmuch():
    """Dust that a wing throws outwards (to the top of the picture)."""
    n = 96
    u, v = plane(n, n)
    r = np.hypot(u, v + -1.0) / 2
    a = np.degrees(np.arctan2(u, 1.0 - v))
    grain = fbm((n, n), (7, 12), 33)
    ray = noise((1, 360), (1, 46), 5)[0][np.clip(a * 3 + 180, 0, 359).astype(int)]
    heat = np.where((r > .3) & (r < .97) & (np.abs(a) < 46), .3 + .8 * soft(r, .3, .86) + .7 * (grain - .5) + .4 * (ray - .5), 0)
    return paint(heat * np.clip((46 - np.abs(a)) / 12, 0, 1) * np.clip((.97 - r) / .08, 0, 1), DUST, 6)


def smok_krag():
    """A burning ring that runs over the floor."""
    n = 160
    u, v = plane(n, n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    wave = noise((1, n * 4), (1, 26), 14)[0][(a * n * 4).astype(int) % (n * 4)]
    outer = .97 - .09 * wave
    s = (outer - r) / (.16 + .14 * wave)
    edge = np.minimum(.42 + s * 1.9, 1.24 - s * 1.05)  # red outside: a pale rim would fade to olive over grass
    heat = np.where((s > 0) & (s < 1), edge + .4 * (fbm((n, n), (12, 12), 15) - .5), 0)
    haze = np.where((s >= .7) & (s < 2.6), (2.6 - s) / 1.9 * .6 * (.6 + fbm((n, n), (9, 9), 16)), 0)
    return over(paint(heat, FIRE, 8), paint(haze, SMOKE, 6))


def smok_otoczka(phase):
    """Fire that licks around the blade; the middle stays free for the blade itself."""
    w, h = 48, 64
    u, v = plane(w, h)
    y = (1 - v) / 2
    body = np.abs(u) - .42 * np.clip((.93 - y) / .16, 0, 1)
    lick = fbm((h, w), (7, 5), 51, phase)
    reach = .46 * np.clip(y / .2, 0, 1) * np.clip((1.02 - y) / .3, 0, 1)
    heat = np.where((body > -.1) & (body < reach), 1.06 - np.clip(body, 0, 1) / np.maximum(reach, 1e-3) + 1.1 * (lick - .55), 0)
    return paint(heat, FIRE, 7)


# ---------------------------------------------------------------- models

def looks():
    """The burning sword: fire around the broad blade, which begins above the guard."""
    fire = [sheet_of("f", "z", -5, 21, 0, 30, at=8), sheet_of("f", "x", -2, 18, 0, 30, at=8)]
    return {"reka_draven_ogien": ({"f": "smok_otoczka"}, fire)}


def models():
    made = {}
    for name in ("smok_wachlarz", "smok_rysa", "smok_krater", "smok_podmuch", "smok_krag"):
        made[name] = ({"t": name}, flat("t"))
    made["smok_smuga"] = ({"t": "smok_smuga"}, swath("t"))
    for name in ("smok_blysk", "smok_drapniecie", "smok_iskry", "smok_kula", "smok_dym_1", "smok_dym_2"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # One and a half blocks wide, one high, its foot in the middle of the model.
    made["smok_sciana"] = ({"t": "smok_sciana"}, standing("t", -4, 20, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for k in range(3):  # folded, half open, open; one block from the hinge to the tip
        for side, letter in ((1, "p"), (-1, "l")):
            made[f"smok_skrzydlo_{k + 1}{letter}"] = ({"t": f"smok_skrzydlo_{k + 1}"}, gliding("t", side, 16, 3.5, 14.2), GLIDING)
    made["smok_zagarniecie"] = ({"t": "smok_skrzydlo_3"}, [sheet_of("t", "y", 8, 24, 3, 13.7, turn=("z", 16))])
    for name, body in (("smok_glowa", head()), ("smok_zuchwa", jaw()), ("smok_ogon", tail()), ("smok_lapa", paw()), ("smok_paszcza_g", mouth(True)), ("smok_paszcza_d", mouth(False))):
        made[name] = ({"s": "smok_skora"}, body)
    return made


PICTURES = {
    "smok_skora": (smok_skora, 1, 1), "smok_skrzydlo_1": (wing(0), 1, 1), "smok_skrzydlo_2": (wing(.55), 1, 1), "smok_skrzydlo_3": (wing(1), 1, 1),
    "smok_sciana": (smok_sciana, 4, 1), "smok_kula": (smok_kula, 4, 1), "smok_dym_1": (smoke(3), 1, 1), "smok_dym_2": (smoke(9), 1, 1), "smok_wachlarz": (smok_wachlarz, 4, 1),
    "smok_rysa": (smok_rysa, 3, 3), "smok_krater": (smok_krater, 2, 5), "smok_smuga": (smok_smuga, 1, 1), "smok_blysk": (smok_blysk, 1, 1), "smok_drapniecie": (smok_drapniecie, 1, 1),
    "smok_iskry": (smok_iskry, 4, 2), "smok_podmuch": (smok_podmuch, 1, 1), "smok_krag": (smok_krag, 1, 1), "smok_otoczka": (smok_otoczka, 4, 1),
}
