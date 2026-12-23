"""Shapes of the time katana (Chronos): brass clockwork, and mint light for everything that time has let go of.

Nothing here glides. A clock moves in jumps, so a cut leaves its single frames in the air, hands stand still between two
ticks, and what hangs in stopped time is made of glass. See `legendy_attacks.py`.
"""

import math

import numpy as np

from legendy_attack_kit import UPRIGHT, blur, cracks, crossed, fbm, flat, grid, over, paint, pen, plane, sheet_of, shining, soft, standing, swath, swept

BRASS = [(0, 34, 18, 6, 0), (.12, 74, 42, 18, .85), (.34, 136, 84, 34, 1), (.58, 206, 152, 70, 1), (.8, 250, 216, 130, 1), (1, 255, 250, 226, 1)]
MINT = [(0, 6, 60, 58, 0), (.22, 26, 128, 122, .5), (.5, 74, 222, 200, .85), (.78, 172, 255, 238, .96), (1, 252, 255, 253, 1)]
GLASS = [(0, 10, 70, 72, 0), (.2, 30, 128, 126, .26), (.48, 96, 226, 208, .5), (.78, 196, 255, 242, .88), (1, 255, 255, 255, 1)]
NIGHT = [(0, 4, 26, 32, 0), (.3, 6, 40, 46, .5), (.7, 16, 78, 82, .58), (1, 54, 146, 140, .68)]
ARC = 118  # degrees of the way that the pictures of a cut show
STROKES = {"I": (.5, [((0, -1), (0, 1))]), "V": (1.0, [((-.42, -1), (0, 1)), ((0, 1), (.42, -1))]), "X": (1.0, [((-.42, -1), (.42, 1)), ((-.42, 1), (.42, -1))])}
HOURS = ("XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI")


# ---------------------------------------------------------------- parts of a clock

def numeral(d, at, unit, text, x, y, size, turn=0.0, heat=1.0, wide=.2):
    """A Roman number of height 2 * `size` around x, y; `turn` degrees to the right."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    long = sum(STROKES[k][0] for k in text)
    left = -long / 2
    for k in text:
        step, lines = STROKES[k]
        for (ax, ay), (bx, by) in lines:
            p = [((left + step / 2 + px) * size, py * size) for px, py in ((ax, ay), (bx, by))]
            d.line([at(x + px * c - py * s, y + px * s + py * c) for px, py in p], fill=int(255 * heat), width=max(1, int(wide * size * unit)))
        left += step
    for py in (-1, 1):  # serifs run through the whole number
        p = [(-long / 2 * size, py * size), (long / 2 * size, py * size)]
        d.line([at(x + px * c - q * s, y + px * s + q * c) for px, q in p], fill=int(255 * heat), width=max(1, int(wide * .7 * size * unit)))


def circle(d, at, unit, r, wide, heat):
    a, b = at(-r, -r), at(r, r)
    d.ellipse([*a, *b], outline=int(255 * heat), width=max(1, int(wide * unit)))


def spoke(d, at, unit, angle, r0, r1, wide, heat):
    s, c = math.sin(math.radians(angle)), -math.cos(math.radians(angle))
    d.line([at(r0 * s, r0 * c), at(r1 * s, r1 * c)], fill=int(255 * heat), width=max(1, int(wide * unit)))


def wheel(d, at, r, teeth, high, heat, turn=0.0):
    """The outline of a cogwheel, filled."""
    points = []
    for k in range(teeth):
        for part, out in ((-.3, 0), (-.18, 1), (.18, 1), (.3, 0)):
            a = math.radians(turn + 360 * (k + part) / teeth)
            points.append(at((r + high * out) * math.sin(a), -(r + high * out) * math.cos(a)))
    d.polygon(points, fill=int(255 * heat))


def disc(d, at, r, heat):
    d.ellipse([*at(-r, -r), *at(r, r)], fill=int(255 * heat))


def hand(d, at, unit, angle, long, wide, heat, tail=.0):
    """A hand with a ring before its point, like on an old pocket watch."""
    s, c = math.sin(math.radians(angle)), -math.cos(math.radians(angle))
    p = lambda along, side: at(along * s + side * c, along * c - side * s)
    d.polygon([p(-tail, wide * .8), p(-tail, -wide * .8), p(long * .66, -wide * .45), p(long * .66, wide * .45)], fill=int(255 * heat))
    r = long * .075 + wide
    (x, y) = (long * .73 * s, long * .73 * c)
    d.ellipse([*at(x - r, y - r), *at(x + r, y + r)], outline=int(255 * heat), width=max(1, int(wide * .9 * unit)))
    d.polygon([p(long * .8, wide * .9), p(long * .8, -wide * .9), p(long, 0)], fill=int(255 * heat))


# ---------------------------------------------------------------- the cut, frame by frame

def frozen(r, behind, at):
    """The katana as it stood `at` degrees behind the blade: its glass body and its bright edge."""
    a = np.radians(behind - at)
    along, side = r * np.cos(a), r * np.sin(a)
    side = side + .07 * np.clip(along, 0, 1) ** 2 - .03
    half = .036 * np.clip((.975 - along) / .2, 0, 1) ** .55
    inside = (along > .2) & (along < .975) & (np.abs(side) < half) & (np.cos(a) > 0)
    return np.where(inside, 1, 0), np.where(inside & (side < -half + .02), 1, 0)


def frames(places, rim):
    """Stop-motion: the blade stands in the air at several places at once, on the minute track of a dial."""
    def drawing():
        n = 192
        u, v, r, t = swept(n, ARC)
        behind = t * ARC
        out = np.zeros((n, n, 4))
        for at, strength in places:
            body, edge = frozen(r, behind, at)
            shown = paint(np.where(edge > 0, 1.0, body * .52) * (body > 0), GLASS, 9)
            shown[..., 3] *= strength
            out = over(shown, out)
        alive = (behind > 1) & (behind < ARC - 1)
        step = np.abs((behind / 5.9 + .5) % 1 - .5) * 5.9  # degrees to the next minute mark
        five = np.abs((behind / 29.5 + .5) % 1 - .5) * 29.5
        marks = np.where(alive & (r > .905) & (r < .955) & (np.radians(step) * r < .0065), .72, 0)
        marks = np.maximum(marks, np.where(alive & (r > .86) & (r < .965) & (np.radians(five) * r < .011), 1, 0))
        marks = np.maximum(marks, np.where(alive & (np.abs(r - .972) < .009), .8, 0))
        track = paint(marks * rim, BRASS, 9)
        return over(out, track)
    return drawing


def czas_smuga():
    """The real cut between two frames: a thin bright line with the light of the blade behind it."""
    n = 192
    u, v, r, t = swept(n, ARC)
    alive = (t >= 0) & (t < 1)
    line = np.where(alive, np.clip(1 - np.abs(r - .945) / (.018 * np.clip(1 - t, 0, 1) + .004), 0, 1) * np.clip(1 - t, 0, 1) ** .5, 0)
    veil = np.where(alive & (r < .95) & (r > .95 - .3 * np.clip(1 - t, 0, 1) ** 1.4), .62 * np.clip(1 - t, 0, 1) ** 1.6 * soft(r, .5, .95), 0)
    comb = np.where(alive & (r > .62) & (r < .94), (np.abs((t * 14 + .5) % 1 - .5) < .09) * .8 * np.clip(1 - t, 0, 1) ** 1.2 * soft(r, .6, .9), 0)
    return over(paint(line, MINT, 9), over(paint(comb, MINT, 7), paint(veil, GLASS, 7)))


def czas_widmo():
    """The katana's own past: only light, with the grip in the middle of the picture."""
    n = 192
    u, v, r, t = swept(n, 360)
    body, edge = frozen(r, np.where(t > .5, t - 1, t) * 360, 0)
    guard = np.where((np.abs(np.hypot(u, v + .17) - .055) < .017) | (np.hypot(u, v + .17) < .022), .8, 0)
    grip = np.where((np.abs(u) < .017) & (v > -.12) & (v < .02), .6, 0)
    line = np.maximum(np.maximum(np.where(edge > 0, 1.0, body * .62), guard), grip)
    glow = blur(line, 5) * .8
    return over(paint(line, GLASS, 9), paint(np.where(glow > .08, glow, 0), MINT, 6))


# ---------------------------------------------------------------- dials and hands

def czas_tarcza():
    """The dial on the floor."""
    n = 256

    def draw(d, at, unit):
        for r, wide, heat in ((.985, .022, .8), (.93, .008, .66), (.66, .008, .6), (.63, .014, .8)):
            circle(d, at, unit, r, wide, heat)
        for k in range(60):
            spoke(d, at, unit, 6 * k, .935 if k % 5 else .9, .965, .008 if k % 5 else .02, .72 if k % 5 else 1)
        for k, text in enumerate(HOURS):
            a = math.radians(30 * k)
            numeral(d, at, unit, text, .785 * math.sin(a), -.785 * math.cos(a), .082, 30 * k, .95)
        for k in range(48):
            spoke(d, at, unit, 7.5 * k, .34, .6, .006, .34 + .2 * (k % 2))
        wheel(d, at, .27, 16, .05, .5)
        disc(d, at, .2, .16)
        circle(d, at, unit, .235, .012, .9)
        for k in range(6):
            spoke(d, at, unit, 60 * k, .05, .2, .026, .62)
        disc(d, at, .06, .85)
    line = pen(n, draw)
    u, v = grid(n)
    r = np.hypot(u, v)
    inside = r < .985
    light = np.where(inside, .32 + .22 * soft(r, .2, .95) + .16 * (fbm((n, n), (5, 5), 4) - .5), 0)
    glow = blur(line, 3) * .34
    return over(paint(line, BRASS, 9), over(paint(np.where(inside & (glow > .06), glow, 0), MINT, 6), paint(light, NIGHT, 8)))


def czas_wskazowka():
    """A hand that lies on the dial; its foot is the lower edge."""
    w, h = 32, 160

    def draw(d, at, unit):
        a = lambda x, y: at(x * .2, y)
        d.polygon([a(-.42, 1), a(.42, 1), a(.26, -.3), a(-.26, -.3)], fill=int(255 * .72))
        d.polygon([a(-.42, 1), a(0, 1), a(0, -.3), a(-.26, -.3)], fill=255)
        d.ellipse([*a(-.92, -.62), *a(.92, -.26)], outline=int(255 * .95), width=int(.055 * unit))
        d.ellipse([*a(-.3, -.5), *a(.3, -.38)], fill=int(255 * .7))
        d.polygon([a(-.5, -.6), a(.5, -.6), a(0, -1)], fill=int(255 * .74))
        d.polygon([a(-.5, -.6), a(0, -.62), a(0, -1)], fill=255)
    line = pen(h, draw)[:, (h - w) // 2:(h + w) // 2]
    glow = blur(line, 3) * .75
    return over(paint(line, BRASS, 9), paint(np.where(glow > .1, glow, 0), MINT, 6))


def czas_zegar(step):
    """The dial that stands before the player at the second cut. The hand has jumped `step` hours on from X."""
    def drawing():
        n = 112

        def draw(d, at, unit):
            circle(d, at, unit, .97, .03, .85)
            circle(d, at, unit, .87, .012, .6)
            for k in range(60):
                spoke(d, at, unit, 6 * k, .885 if k % 5 else .8, .95, .012 if k % 5 else .035, .6 if k % 5 else .95)
        line = pen(n, draw)

        def lit(d, at, unit):  # the hours that are over
            for k in range(step + 1):
                a = math.radians(300 + 30 * k)
                numeral(d, at, unit, HOURS[(10 + k) % 12], .66 * math.sin(a), -.66 * math.cos(a), .115, 0, 1, .24)
            hand(d, at, unit, 300 + 30 * step, .84, .05, 1.0, .16)
            disc(d, at, .07, .8)
        lights = pen(n, lit)
        glow = blur(lights, 3) * .8
        return over(paint(lights, MINT, 9), over(paint(line, BRASS, 9), paint(np.where(glow > .1, glow, 0), MINT, 5)))
    return drawing


def czas_zebatka():
    """A cogwheel that lies on the floor and turns against the dial."""
    n = 96

    def draw(d, at, unit):
        wheel(d, at, .8, 18, .15, .55)
        circle(d, at, unit, .78, .06, .9)
        disc(d, at, .58, .0)
        for k in range(5):
            spoke(d, at, unit, 72 * k, .1, .66, .12, .62)
            spoke(d, at, unit, 72 * k, .1, .66, .04, .95)
        circle(d, at, unit, .62, .05, .8)
        disc(d, at, .2, .7)
        disc(d, at, .09, 1)
    return paint(pen(n, draw), BRASS, 9)


def czas_kolko():
    """A small wheel that flies off."""
    def draw(d, at, unit):
        wheel(d, at, .68, 9, .26, .62)
        circle(d, at, unit, .66, .12, .95)
        disc(d, at, .4, 0)
        for k in range(4):
            spoke(d, at, unit, 90 * k + 20, 0, .5, .16, .8)
        disc(d, at, .18, 1)
    return paint(pen(32, draw), BRASS, 8)


# ---------------------------------------------------------------- stopped time

def czas_ciecie():
    """A cut that hangs in the air and does not move: a line as thin as a hair, with the light of the blade still on it."""
    w, h = 144, 48
    u, v = plane(w, h)
    v = v - .34 * (u * u - .4)
    thin = np.clip(1 - np.abs(u), 0, 1)
    core = np.clip(1.3 - np.abs(v) / (.075 * thin ** .5 + .001), 0, 1)
    veil = np.where((v > 0) & (v < .62 * thin ** .8), .42 * (1 - v / np.maximum(.62 * thin ** .8, 1e-3)) * thin ** .4, 0)
    comb = np.where((v > 0) & (v < .5 * thin) & (np.abs((u * 9 + .5) % 1 - .5) < .07), .6, 0)
    return over(paint(core, MINT, 9), paint(np.maximum(veil, comb * (veil > 0)), GLASS, 9))


def czas_uwolnione():
    """The same cut when time runs again: open, white, and its pane breaks."""
    w, h = 144, 48
    u, v = plane(w, h)
    v = v - .34 * (u * u - .4)
    thin = np.clip(1 - np.abs(u), 0, 1)
    body = np.clip(1.25 - np.abs(v) / (.56 * thin ** 1.2 + .001), 0, 1)
    rng = np.random.default_rng(7)
    spikes = np.zeros((h, w))
    for k in range(18):
        x, lean, long = rng.uniform(-.8, .8), rng.uniform(-.5, .5), rng.uniform(.4, .95)
        for side in (-1, 1):
            along = np.clip(side * v / long, 0, 1)
            spikes = np.maximum(spikes, np.where((side * v > 0) & (np.abs(u - x - lean * .2 * along) < .014 * (1 - along)), .9 - .5 * along, 0))
    return paint(np.maximum(body, spikes), MINT, 9)


def czas_postac():
    """Somebody who stood here a moment ago: a still picture, made of lines like an old screen."""
    w, h = 48, 96

    def draw(d, at, unit):
        a = lambda x, y: at(x * .5, y)
        for points in ([(-.36, -1), (.36, -1), (.36, -.52), (-.36, -.52)], [(-.36, -.5), (.36, -.5), (.36, .24), (-.36, .24)], [(-.66, -.5), (-.38, -.5), (-.38, .16), (-.66, .16)],
                       [(.38, -.5), (.62, -.5), (.9, .02), (.68, .12)], [(-.36, .26), (-.02, .26), (-.1, 1), (-.42, 1)], [(.02, .26), (.36, .26), (.46, 1), (.14, 1)]):
            d.polygon([a(*p) for p in points], fill=255)
    body = pen(h, draw)[:, (h - w) // 2:(h + w) // 2]
    inside = body > .5
    edge = inside & (blur(body, 1.2) < .8)
    lines = .42 + .16 * (np.arange(h)[:, None] % 4 < 2) + .14 * (fbm((h, w), (6, 3), 5) - .5)
    glow = blur(body, 4) * .5
    return over(paint(np.where(edge, 1, np.where(inside, lines, 0)), GLASS, 9), paint(np.where(~inside & (glow > .1), glow, 0), MINT, 5))


def czas_szklo():
    """A splinter of a moment."""
    def draw(d, at, unit):
        p = [(-.3, -.86), (.5, -.3), (.26, .8), (-.52, .34)]
        d.polygon([at(*q) for q in p], fill=int(255 * .5))
        d.polygon([at(*p[0]), at(*p[1]), at(0, .1)], fill=int(255 * .8))
        d.line([at(*q) for q in p + p[:1]], fill=255, width=max(1, int(.09 * unit)))
    return paint(pen(32, draw), GLASS, 8)


def czas_pyl():
    """Dust that has stopped falling."""
    u, v = grid(16)
    a = np.abs(u) + np.abs(v)
    return over(paint(np.where(a < .55, 1.1 - a, 0), BRASS, 5), paint(np.clip(1 - np.hypot(u, v) / .95, 0, 1) * .6, MINT, 4))


# ---------------------------------------------------------------- light

def czas_blysk():
    """A tick made visible: a star in a ring of twelve marks."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    ray = np.maximum(np.clip(1 - np.abs(v) / (.12 * np.clip(1 - np.abs(u), 0, 1) ** 1.6 + .001), 0, 1), np.clip(1 - np.abs(u) / (.12 * np.clip(1 - np.abs(v), 0, 1) ** 1.6 + .001), 0, 1))
    heat = np.maximum(ray, np.clip(1.2 - r / .36, 0, 1))
    marks = np.where((r > .6) & (r < .84) & (np.radians(np.abs((a / 30 + .5) % 1 - .5) * 30) * r < .035), .9, 0)
    return over(paint(heat, MINT, 7), paint(marks, BRASS, 7))


def czas_szrama():
    """What a hit leaves on an enemy: a watch that has been cut and stands still."""
    n = 96

    def draw(d, at, unit):
        circle(d, at, unit, .74, .05, .8)
        for k in range(12):
            spoke(d, at, unit, 30 * k, .56, .68, .05 if k % 3 == 0 else .03, .9)
        hand(d, at, unit, 300, .5, .05, .9)
        hand(d, at, unit, 20, .36, .06, .9)
        disc(d, at, .08, 1)
    watch = pen(n, draw)
    u, v = grid(n)
    along, away = (u - v) / math.sqrt(2), (u + v) / math.sqrt(2)
    gap = np.abs(away) < .05
    line = np.where(np.abs(along) < 1, np.clip(1.3 - np.abs(away) / (.06 * np.clip(1 - np.abs(along), 0, 1) ** .6 + .001), 0, 1), 0)
    glow = blur(line, 3) * .6
    return over(paint(line, MINT, 9), over(paint(np.where(gap, 0, watch), BRASS, 9), paint(np.where(glow > .1, glow, 0), MINT, 5)))


def czas_puls():
    """One tick that runs over the floor: a thin ring with minute marks."""
    n = 192
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    line = np.clip(1 - np.abs(r - .95) / .022, 0, 1)
    minute, five = np.radians(np.abs((a / 6 + .5) % 1 - .5) * 6) * r, np.radians(np.abs((a / 30 + .5) % 1 - .5) * 30) * r
    marks = np.maximum(np.where((r > .87) & (r < .94) & (minute < .008), .7, 0), np.where((r > .78) & (r < .94) & (five < .014), 1, 0))
    haze = np.where((r < .95) & (r > .6), .3 * soft(r, .6, .95), 0)
    return over(paint(np.maximum(line, marks), MINT, 8), paint(haze, MINT, 5))


def czas_pekniecia():
    """The dial breaks: cracks of light from its middle to its rim."""
    n = 256
    line = cracks(n, 21, .8, .97, (6, 11, 15, 19))
    line = line if line.ndim == 2 else line[..., 3]
    glow = blur(line, 4) * .8
    return over(paint(line, MINT, 9), paint(np.where(glow > .1, glow, 0), MINT, 5))


def czas_blask(phase):
    """Light around the blade, in short dashes that jump from place to place."""
    w, h = 48, 96
    u, v = plane(w, h)
    y = (1 - v) / 2
    side = np.abs(u)
    dash = ((y * 12 + phase) % 1) < .62
    heat = np.where((side > .2) & (side < .3) & dash, 1, 0) + np.where((side >= .3) & (side < .72), .55 * np.clip(1 - (side - .3) / .42, 0, 1) ** 1.5, 0)
    ends = np.clip(y / .08, 0, 1) * np.clip((1.0 - y) / .22, 0, 1)
    return paint(heat * ends, MINT, 8)


# ---------------------------------------------------------------- models

def looks():
    """The blade begins at (16, 14) of the sprite, which is (8, -2) of the model, and is 30 long."""
    return {"reka_chronos_blask": ({"o": "czas_blask"}, [sheet_of("o", "z", -2, 18, -3, 26, at=8), sheet_of("o", "x", -2, 18, -3, 26, at=8)])}


def models():
    made = {}
    for name in ("czas_tarcza", "czas_zebatka", "czas_puls", "czas_pekniecia"):
        made[name] = ({"t": name}, flat("t"))
    for name in ("czas_klatki_1", "czas_klatki_2", "czas_klatki_3", "czas_smuga", "czas_widmo"):
        made[name] = ({"t": name}, swath("t"))
    for name in ("czas_kolko", "czas_szklo", "czas_pyl", "czas_blysk", "czas_szrama", "czas_zegar_0", "czas_zegar_1", "czas_zegar_2", "czas_zegar_3"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # Three blocks wide and one high, their middle in the middle of the model.
    for name in ("czas_ciecie", "czas_uwolnione"):
        made[name] = ({"t": name}, standing("t", -16, 32, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # One block wide, its feet in the middle of the model.
    made["czas_postac"] = ({"t": "czas_postac"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["czas_wskazowka"] = ({"t": "czas_wskazowka"}, [sheet_of("t", "y", 6.4, 9.6, 0, 16)])  # one block long, lies on the dial
    made["czas_igla"] = ({"t": "czas_wskazowka"}, crossed("t", .2))
    return made


PICTURES = {
    "czas_klatki_1": (frames(((8, 1.0), (30, .86), (52, .66), (74, .46), (96, .28)), 1.0), 1, 1), "czas_klatki_2": (frames(((8, .8), (30, .56), (52, .3)), .9), 1, 1), "czas_klatki_3": (frames(((8, .45),), .7), 1, 1),
    "czas_smuga": (czas_smuga, 1, 1), "czas_widmo": (czas_widmo, 1, 1), "czas_tarcza": (czas_tarcza, 1, 1), "czas_wskazowka": (czas_wskazowka, 1, 1), "czas_zebatka": (czas_zebatka, 1, 1), "czas_kolko": (czas_kolko, 1, 1),
    "czas_zegar_0": (czas_zegar(0), 1, 1), "czas_zegar_1": (czas_zegar(1), 1, 1), "czas_zegar_2": (czas_zegar(2), 1, 1), "czas_zegar_3": (czas_zegar(3), 1, 1), "czas_ciecie": (czas_ciecie, 1, 1), "czas_uwolnione": (czas_uwolnione, 1, 1),
    "czas_postac": (czas_postac, 1, 1), "czas_szklo": (czas_szklo, 1, 1), "czas_pyl": (czas_pyl, 1, 1), "czas_blysk": (czas_blysk, 1, 1), "czas_szrama": (czas_szrama, 1, 1),
    "czas_puls": (czas_puls, 1, 1), "czas_pekniecia": (czas_pekniecia, 1, 1), "czas_blask": (czas_blask, 4, 2),
}
