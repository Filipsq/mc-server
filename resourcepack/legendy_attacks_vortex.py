"""Shapes of the mechanical crossbow (Vortex). See `legendy_attacks.py`.

The idea: it is a machine. Its bolts run on rails of light, every shot throws out a casing, it shows a sight on what it
hits, and for the big shots it folds out into a cannon. Metal is grey steel and brass, everything the machine draws in
the air is cyan like a display, and only what burns is orange.
"""

import math

import numpy as np

import legendy_weapons
from legendy_attack_kit import (LEAN, TURN, UPRIGHT, blur, box, facing, fbm, flat, grid, noise, over, paint, pen, plane,
                                puff, sheet_of, shining, soft, star, swatches)

# The light of a display, and the fire of a rocket.
NEON = ((0, 0, 70, 104, 0), (.14, 0, 112, 156, .3), (.34, 22, 172, 216, .7), (.56, 74, 228, 255, .95),
        (.78, 180, 249, 255, 1), (1, 246, 255, 255, 1))
FIRE = ((0, 120, 30, 0, 0), (.16, 190, 56, 6, .5), (.38, 248, 116, 18, .92), (.62, 255, 186, 56, 1), (.82, 255, 236, 150, 1), (1, 255, 255, 240, 1))
SMOKE = ((0, 40, 48, 60, 0), (.2, 58, 68, 84, .5), (.5, 98, 110, 128, .72), (.8, 150, 162, 178, .8), (1, 204, 214, 226, .88))


def neon_szyna():
    """A piece of rail, seen from above: two lines of light, sleepers between them, a bright thread in the middle."""
    u, v = plane(24, 96)
    rails = soft(.13 - np.abs(np.abs(u) - .74), 0, .06)
    sleeper = soft(.05 - np.abs((v * 4) % 1 - .5) / 4, 0, .012) * (np.abs(u) < .74) * .62
    thread = soft(.12 - np.abs(u), 0, .05)
    glow = .2 * np.clip(1 - np.abs(u), 0, 1)
    return paint(np.maximum.reduce([rails * .85, sleeper, thread, glow]), NEON, 9)


def neon_iskry():
    """Sparks off metal: thin hot strokes that fly outwards, each with a drop of light at its end."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rng = np.random.default_rng(15)
    heat = np.zeros((n, n))
    for k in range(17):
        middle, near, far = (k + rng.uniform(-.35, .35)) / 17, rng.uniform(.06, .3), rng.uniform(.5, .96)
        off = np.abs((a - middle + .5) % 1 - .5) * TURN * r
        s = np.clip((r - near) / (far - near), 0, 1)
        heat = np.maximum(heat, np.where((r > near) & (r < far), soft(.006 + .016 * s - off, 0, .012) * (.4 + .6 * s), 0))
        heat = np.maximum(heat, soft(.034 - np.hypot(u - math.cos(middle * TURN) * far * .97, v - math.sin(middle * TURN) * far * .97), 0, .02))
    return paint(np.maximum(heat, blur(heat, 2) * .5), FIRE, 9)


def neon_celownik():
    """The sight of the machine: brackets that close on the target."""
    n = 128

    def draw(d, at, unit):
        w = int(.05 * unit)
        for sx in (-1, 1):
            for sy in (-1, 1):
                d.line([at(sx * .92, sy * .5), at(sx * .92, sy * .92), at(sx * .5, sy * .92)], fill=255, width=w, joint="curve")
        box_ = [*at(-.56, -.56), *at(.56, .56)]
        for start in (20, 110, 200, 290):
            d.arc(box_, start, start + 50, fill=220, width=int(.036 * unit))
        for c, s in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            d.line([at(c * .2, s * .2), at(c * .42, s * .42)], fill=255, width=int(.034 * unit))
        d.polygon([at(0, -.07), at(.07, 0), at(0, .07), at(-.07, 0)], fill=255)
        for k in range(4):  # a reading next to it
            d.line([at(.66, -.3 + .1 * k), at(.66 + (.16, .1, .2, .13)[k], -.3 + .1 * k)], fill=170, width=int(.028 * unit))
    lines = pen(n, draw)
    return paint(np.maximum(lines, blur(lines, 2.4) * .5), NEON, 9)


def neon_krag():
    """A ring on the floor made of segments, with traces like those on a circuit board."""
    n = 192
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(v, u)) % 360
    segment = (a / 30) % 1
    heat = soft(.03 - np.abs(r - .93), 0, .016) * (segment < .84)
    heat = np.maximum(heat, soft(.014 - np.abs(r - .82), 0, .01) * .7 * ((a / 10) % 1 < .6))

    def traces(d, at, unit):
        for k in range(12):
            t = math.radians(k * 30 + 13)
            t2 = t + math.radians(8 if k % 2 else -8)
            p = lambda ang, far: at(math.cos(ang) * far, math.sin(ang) * far)
            d.line([p(t, .8), p(t, .68), p(t2, .56 if k % 3 else .46)], fill=190, width=int(.018 * unit))
            x, y = p(t2, .56 if k % 3 else .46)
            s = .026 * unit
            d.ellipse([x - s, y - s, x + s, y + s], fill=255)
    heat = np.maximum(heat, pen(n, traces))
    return paint(np.maximum(heat, blur(heat, 2.6) * .45), NEON, 9)


def neon_siatka():
    """The pulse on the floor: a net of squares, some of them alight, that runs out towards its edge."""
    n = 224
    u, v = grid(n)
    r = np.hypot(u, v)
    size = 13
    x, y = (u + 1) / 2 * size, (v + 1) / 2 * size
    ix, iy = np.clip(x.astype(int), 0, size - 1), np.clip(y.astype(int), 0, size - 1)
    rng = np.random.default_rng(5)
    lit, across, down = rng.random((size, size)), rng.random((size + 1, size + 1)), rng.random((size + 1, size + 1))
    near = lambda c: np.abs(c - np.round(c))
    kx, ky = np.round(x).astype(int), np.round(y).astype(int)
    lines = np.maximum(soft(.06 - near(x), 0, .03) * (.35 + .65 * across[iy, kx]), soft(.06 - near(y), 0, .03) * (.35 + .65 * down[ky, ix]))
    knots = soft(.13 - np.maximum(near(x), near(y)), 0, .05) * (across[ky, kx] > .55)
    cells = (lit[iy, ix] > .84) * .4
    inside = r < .97 - .06 * rng.random((size, size))[iy, ix]
    edge = soft(.02 - np.abs(r - .97), 0, .012)
    heat = np.maximum.reduce([lines * .8, knots, cells]) * inside * (.45 + .55 * soft(r, .15, .85))
    return paint(np.maximum(heat, edge), NEON, 9)


def neon_kopula():
    """The bubble of the pulse, seen from outside: hexagons, dense towards its rim."""
    n = 160
    u, v = grid(n)
    r = np.hypot(u, v)
    bulge = np.where(r < 1, np.arcsin(np.clip(r, 0, .999)) / np.maximum(r, 1e-6), 1)
    x, y = u * bulge * 3.2, v * bulge * 3.2
    q, s = x * 2 / math.sqrt(3), y - x / math.sqrt(3)
    qr, sr = np.round(q), np.round(s)
    tr = np.round(-q - s)
    dq, ds, dt = np.abs(qr - q), np.abs(sr - s), np.abs(tr + q + s)
    qr = np.where((dq > ds) & (dq > dt), -sr - tr, qr)
    sr = np.where(~((dq > ds) & (dq > dt)) & (ds > dt), -qr - tr, sr)
    cx, cy = qr * math.sqrt(3) / 2, sr + qr / 2
    ax, ay = np.abs(x - cx), np.abs(y - cy)
    off = .5 - np.maximum(ay, ax * math.sqrt(3) / 2 + ay / 2)
    glow = np.random.default_rng(3).random(997)[(np.abs(qr * 131 + sr * 17).astype(int)) % 997]
    rim = r ** 5
    heat = np.where(r < .97, np.maximum(soft(.07 - off, 0, .05) * (.3 + .6 * rim), (glow > .82) * .22 + .34 * rim), 0)
    heat = np.maximum(heat, soft(.028 - np.abs(r - .955), 0, .02))
    return paint(heat, NEON, 9)


def neon_zaklocenia(phase=0.0):
    """A broken screen: squares and lines that jump. Laid over whatever the pulse has switched off."""
    n = 48
    rng = np.random.default_rng(int(phase * 40) + 3)
    out = np.zeros((n, n, 4))
    colors = ((74, 240, 255), (255, 70, 170), (240, 255, 255), (20, 110, 150))
    for k in range(17):
        w, h = int(rng.integers(2, 13)), int(rng.choice([1, 2, 3, 5]))
        x, y = int(np.clip(rng.normal(n / 2, n / 5), 1, n - w - 1)), int(np.clip(rng.normal(n / 2, n / 4.4), 1, n - h - 1))
        out[y:y + h, x:x + w] = (*(np.array(colors[k % 4]) / 255), rng.choice([.5, .8, 1]))
    return out


def neon_prad(phase=0.0):
    """An arc of current between two ends; every picture takes another way."""
    n = 96
    rng = np.random.default_rng(int(phase * 30) + 11)

    def draw(d, at, unit):
        x = np.linspace(-.96, .96, 11)
        y = np.concatenate([[0], np.cumsum(rng.uniform(-.24, .24, 9)), [0]]) * np.sin(np.linspace(0, math.pi, 11)) ** .5
        d.line([at(*p) for p in zip(x, y)], fill=255, width=int(.05 * unit), joint="curve")
        for k in (3, 5, 7):
            way = rng.choice([-1, 1])
            d.line([at(x[k], y[k]), at(x[k] + .13, y[k] + .2 * way), at(x[k] + .2, y[k] + .46 * way)], fill=190, width=int(.03 * unit))
    line = pen(n, draw)
    return paint(np.maximum(line, blur(line, 3) * .6), NEON, 9)


def neon_plomien(phase=0.0):
    """The flame behind a rocket, seen from the side: it begins at the top."""
    u, v = plane(32, 64)
    s = (v + 1) / 2
    lick = noise((64, 32), (5, 3), 7, -phase)
    wide = (.62 - .5 * s) * (.8 + .4 * lick) * soft(1.02 - s, 0, .3)
    heat = np.clip(1.25 - np.abs(u) / np.maximum(wide, 1e-3), 0, 1) * (1.05 - .6 * s)
    return paint(heat, FIRE, 8)


def neon_wybuch():
    """The ball of an explosion: white inside, cyan at its torn edge, orange where the metal burns."""
    n = 128
    u, v = grid(n)
    r = np.hypot(u, v)
    torn = fbm((n, n), (9, 9), 12)
    edge = .64 + .34 * torn
    ball = np.clip((edge - r) / .5, 0, 1)
    cold = paint(np.where(ball > 0, .24 + .9 * ball, 0), NEON, 7)
    hot = fbm((n, n), (6, 6), 28)
    fire = paint(np.where((ball > .06) & (ball < .75), soft(hot, .46, .7) * .8, 0), FIRE, 7)
    return over(fire, cold)


# ---------------------------------------------------------------- things made of metal

STEEL, GREY, DARK, BLACK, GOLD, BRASS, BRONZE, WOOD, CYAN, WHITE, ORANGE, RED = range(12)


def neon_metal():
    """Swatches: steel light, steel, dark steel, black, brass light, brass, dark brass, wood, cyan, white, orange, red."""
    return swatches(((206, 216, 230), (150, 162, 182), (74, 86, 108), (26, 32, 46), (255, 208, 122), (214, 144, 62), (136, 82, 34), (96, 62, 42),
                     (74, 240, 255), (232, 255, 255), (255, 150, 40), (255, 70, 60)), .07, 4, glow=(8, 9, 10, 11))


def lit(frm, to, patch, **k):
    return box(frm, to, patch, glow=True, **k)


def octagon(x, y, z, r, front, back, patch, glow=False):
    """A short drum along the way ahead, out of two boxes."""
    half = r * .92
    return [box((x - half, y - half, z + front), (x + half, y + half, z + back), patch, glow=glow),
            box((x - half, y - half, z + front + .02), (x + half, y + half, z + back - .02), patch, turn=("z", 45), origin=(x, y, z), glow=glow)]


def bolt():
    """A bolt: its tip ahead."""
    return [box((7.5, 7.5, 2), (8.5, 8.5, 14), STEEL), lit((6.9, 6.9, 0), (9.1, 9.1, 3.4), CYAN, turn=("z", 45)), lit((7.4, 7.4, -1.6), (8.6, 8.6, .4), WHITE),
            box((7.2, 7.2, 5), (8.8, 8.8, 6), BRASS), box((7.8, 5.6, 11), (8.2, 10.4, 14.6), DARK), box((5.6, 7.8, 11), (10.4, 8.2, 14.6), DARK),
            lit((7.3, 7.3, 14), (8.7, 8.7, 14.8), CYAN)]


def casing():
    """An empty casing."""
    return [box((6, 6, 3), (10, 10, 11), GOLD), box((6.02, 6.02, 3.02), (9.98, 9.98, 10.98), BRASS, turn=("z", 45)), box((5.4, 5.4, 11), (10.6, 10.6, 12.6), BRONZE), box((6.8, 6.8, 2.6), (9.2, 9.2, 3.2), BLACK)]


def rocket():
    """A rocket, its nose ahead."""
    parts = octagon(8, 8, 8, 2.3, -5, 5, STEEL) + octagon(8, 8, 8, 2.5, -2.4, -1, BRASS) + octagon(8, 8, 8, 2.5, 3.6, 5.2, DARK)
    parts += octagon(8, 8, 8, 1.7, -7, -4.9, GREY) + [lit((7, 7, -.6), (9, 9, 1.4), CYAN), lit((7.5, 7.5, -1.8), (8.5, 8.5, -.4), WHITE)]
    for turn in (45, -45):
        parts.append(box((7.7, 3.2, 10.4), (8.3, 12.8, 14.2), BRASS, turn=("z", turn)))
    return parts + [lit((6.9, 6.9, 13), (9.1, 9.1, 13.8), ORANGE)]


def gear():
    """A brass gear."""
    parts = [box((4, 4, 7), (12, 12, 9), BRASS), box((4.02, 4.02, 7.02), (11.98, 11.98, 8.98), BRASS, turn=("z", 45)), box((6, 6, 6.6), (10, 10, 9.4), GOLD, turn=("z", 22.5)), box((7, 7, 6.4), (9, 9, 9.6), BLACK)]
    return parts + [box((2, 7, 7.1), (14, 9, 8.9), GOLD, turn=("z", a)) for a in (0, 45, 90, 135)]


def screw():
    """A bolt of steel: a head with six sides and a thread."""
    parts = [box((5, 6, 3), (11, 10, 5.6), STEEL, turn=("z", a)) for a in (0, 60, 120)]
    return parts + [box((7, 7, 5.6), (9, 9, 13), GREY)] + [box((6.7, 6.7, z), (9.3, 9.3, z + .7), DARK) for z in (6.6, 8.2, 9.8, 11.4)]


def grenade():
    """The ball of the pulse."""
    parts = [box((4.6, 3.4, 4.6), (11.4, 12.6, 11.4), GREY), box((3.4, 4.6, 4.6), (12.6, 11.4, 11.4), GREY), box((4.6, 4.6, 3.4), (11.4, 11.4, 12.6), GREY)]
    parts += [lit((3.1, 7.2, 4.4), (12.9, 8.8, 11.6), CYAN), lit((4.4, 7.2, 3.1), (11.6, 8.8, 12.9), CYAN)]
    return parts + [box((6, 12.4, 6), (10, 13.6, 10), BRASS), lit((7.2, 13.4, 7.2), (8.8, 15, 8.8), RED)]


def legs():
    """Its legs, which fold out when it lands."""
    parts = []
    for axis, angle, at in (("z", 42, (11, 5)), ("z", -42, (5, 5)), ("x", -42, (5, 11)), ("x", 42, (5, 5))):
        x, z = (at[0], 8) if axis == "z" else (8, at[1])
        parts += [box((x - .7, -2.4, z - .7), (x + .7, 5.4, z + .7), DARK, turn=(axis, angle), origin=(x, 5, z)), box((x - 1.1, -3.2, z - 1.1), (x + 1.1, -2, z + 1.1), BRASS, turn=(axis, angle), origin=(x, 5, z))]
    return parts


def launcher():
    """A launcher for the shoulder: six tubes ahead, a plate behind, a light on top."""
    parts = [box((2.4, 3.4, 1), (13.6, 12.6, 14), DARK), box((1.8, 2.8, 2.6), (14.2, 13.2, 5), GREY), box((1.8, 2.8, 10.4), (14.2, 13.2, 12.6), GREY),
             box((2, 12.4, 5), (14, 13.4, 10.4), STEEL), box((5, 13.2, 6), (11, 14.4, 9.6), BRASS), lit((6.4, 14.2, 6.8), (9.6, 15, 8.8), CYAN),
             box((6, -.4, 6), (10, 3.6, 10), BRONZE), box((5.4, 1, 5.4), (10.6, 2.2, 10.6), BRASS)]
    for x in (4.6, 8, 11.4):
        for y in (5.8, 10.2):
            parts += [box((x - 1.5, y - 1.5, .4), (x + 1.5, y + 1.5, 1.4), BRASS), box((x - 1.1, y - 1.1, .1), (x + 1.1, y + 1.1, 1), BLACK), lit((x - .55, y - .55, -.5), (x + .55, y + .55, .6), ORANGE)]
    return parts


# ---------------------------------------------------------------- the crossbow itself, folded out

def crossbow():
    sprite = legendy_weapons.finish("vortex", legendy_weapons.vortex())
    return sprite, legendy_weapons.relief(sprite), {"fixed": {"translation": [round(-c, 3) + 0.0 for c in legendy_weapons.handle_end(sprite)]}}


def neon_kusza():
    """The picture of the crossbow, for its folded-out forms."""
    drawn = legendy_weapons.finish("vortex", legendy_weapons.vortex()).texture()
    return np.asarray(drawn.crop((0, 0, drawn.width, drawn.width)).convert("RGBA")).astype(float) / 255


def upper(y0, y1, r, patch, glow=False):
    """A piece of a barrel that runs along the crossbow (+y)."""
    half = r * .92
    return [box((8 - half, y0, 8 - half), (8 + half, y1, 8 + half), patch, glow=glow),
            box((8 - half, y0 + .02, 8 - half), (8 + half, y1 - .02, 8 + half), patch, turn=("y", 45), glow=glow)]


def cannon(open_):
    """The crossbow turns into a cannon: its arms fold ahead and a barrel comes out. `open_` 0..1."""
    _, parts, pose = crossbow()
    kept = [dict(p, faces=dict(p["faces"])) for p in parts if p["to"][1] <= 11.5 and p["from"][2] >= 3 and p["to"][2] <= 13]
    top = 13 + 13 * open_
    made = upper(8, top, 2.7, DARK) + upper(9, 11, 3.5, BRASS) + upper(top - 2.2, top, 3.7, GREY) + upper(top - .7, top + .3, 2.2, CYAN, True)
    for k in range(int(1 + 3 * open_)):
        made += upper(12.4 + 3 * k, 13.2 + 3 * k, 3.1, CYAN, True)
    for turn in (0, 90):  # four arms around the barrel
        for side in (-1, 1):
            z = 8 + side * 3.4
            hinge = (8, 12, z)
            lean = side * (82 - 66 * open_)
            arm = [box((6.8, 12, z - 1), (9.2, 20.5, z + 1), STEEL), box((7.3, 13, z + side * .9 - .4), (8.7, 19, z + side * .9 + .4), CYAN, glow=True), box((6.5, 19.6, z - 1.4), (9.5, 21.4, z + 1.4), BRASS)]
            if turn:  # the second pair lies across: the same arm with x and z changed over
                arm = [dict(p, **{"from": [p["from"][2], p["from"][1], p["from"][0]], "to": [p["to"][2], p["to"][1], p["to"][0]]}) for p in arm]
                hinge = (z, 12, 8)
            for p in arm:
                p["rotation"] = {"axis": "z" if turn else "x", "angle": round(-lean if turn else lean, 3), "origin": list(hinge)}
            made += arm
    return kept + made, pose


def drum(phase):
    """The crossbow with a drum of five bolts on its back; `phase` 0..1 of the step from one bolt to the next."""
    _, parts, pose = crossbow()
    x, z, half = 3.2, 8, 3.0
    r = half + .35
    made = [box((x - half, 6.6, z - half), (x + half, 12.4, z + half), DARK), box((x - half, 6.62, z - half), (x + half, 12.38, z + half), DARK, turn=("y", 45), origin=(x, 9, z)),
            box((x - r, 8.6, z - r), (x + r, 10.2, z + r), BRASS), box((x - r, 8.62, z - r), (x + r, 10.18, z + r), BRASS, turn=("y", 45), origin=(x, 9, z)),
            box((x + 1.6, 7.4, z - 1.2), (6.6, 11.4, z + 1.2), GREY), box((x - .8, 5.8, z - .8), (x + .8, 13.2, z + .8), GOLD, turn=("y", 45), origin=(x, 9, z))]
    for k in range(5):
        made.append(lit((x - .68, 6.1, z + 1.3), (x + .68, 13, z + 2.66), CYAN if k else WHITE, turn=("y", (k + phase) * 72), origin=(x, 9, z)))
    return parts + made, pose


PICTURES = {
    "neon_szyna": (neon_szyna, 1, 0),
    "neon_iskry": (neon_iskry, 1, 0),
    "neon_celownik": (neon_celownik, 1, 0),
    "neon_krag": (neon_krag, 1, 0),
    "neon_siatka": (neon_siatka, 1, 0),
    "neon_kopula": (neon_kopula, 1, 0),
    "neon_zaklocenia": (neon_zaklocenia, 4, 2),
    "neon_prad": (neon_prad, 4, 1),
    "neon_plomien": (neon_plomien, 4, 1),
    "neon_wybuch": (neon_wybuch, 1, 0),
    "neon_dym": (lambda: puff(64, 14, SMOKE), 1, 0),
    "neon_wylot": (lambda: star(NEON, 31, 6), 1, 0),
    "neon_metal": (neon_metal, 1, 0),
    "neon_kusza": (neon_kusza, 1, 0),
}


def crossed(texture, wide):
    """A long picture on two sheets that cross along the way ahead, so it shows from every side; `wide` in blocks."""
    half = 8 * wide
    return [sheet_of(texture, "y", 8 - half, 8 + half, 0, 16, turn=("z", a)) for a in (LEAN, -LEAN)]


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("neon_krag", "neon_siatka")}
    for name in ("neon_iskry", "neon_celownik", "neon_kopula", "neon_zaklocenia", "neon_prad", "neon_wybuch", "neon_wylot"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["neon_dym"] = ({"t": "neon_dym"}, facing("t"))
    made["neon_szyna"] = ({"t": "neon_szyna"}, crossed("t", .25))
    made["neon_plomien"] = ({"t": "neon_plomien"}, crossed("t", .5))
    for name, parts in (("neon_belt", bolt), ("neon_luska", casing), ("neon_rakieta", rocket), ("neon_zebatka", gear), ("neon_sruba", screw),
                        ("neon_granat", grenade), ("neon_nozki", legs), ("neon_wyrzutnia", launcher)):
        made[name] = ({"s": "neon_metal"}, parts())
    for name, (parts, pose) in (("reka_vortex_pol", cannon(.45)), ("reka_vortex_dzialo", cannon(1)), ("reka_vortex_beben", drum(0)), ("reka_vortex_beben2", drum(.5))):
        made[name] = ({"t": "neon_kusza", "s": "neon_metal"}, parts, pose)
    return made
