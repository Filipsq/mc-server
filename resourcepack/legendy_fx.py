"""Effect geometry for Legends combat: glowing shapes the plugin scales, spins, tints and fades.

Every shape is drawn in white and grey; the plugin colours it through the dye tint, so one shape
serves every element. Each shape comes in four fade steps (`name`, `name_1` .. `name_3`), because
item models cannot change opacity on their own. All shapes are one block large and centred on the
model origin, so a layer's scale in `efekty.yml` is its size in blocks.

Flat shapes lie on the ground with the top of their picture pointing forward; standing shapes
face the viewer; beams run forward and pillars run up from the origin.

`build(g)` writes `mchosting:legendy/fx/<name>`; `python3 legendy_fx.py sheet out.png` draws them.
"""

import math
import random
import sys

import numpy as np
from PIL import Image

N = 64
FADES = (1.0, .68, .42, .2)


def grid(n=N):
    axis = (np.arange(n) + .5) / n * 2 - 1
    u, v = np.meshgrid(axis, axis)
    return u, v, np.hypot(u, v), np.arctan2(v, u)


def steps(a, levels=5):
    """Posterises alpha so shapes keep crisp, hand-drawn bands instead of a soft photo glow."""
    return np.round(np.clip(a, 0, 1) * levels) / levels


def soft(x, lo, hi):
    return np.clip((x - lo) / (hi - lo), 0, 1)


def crescent(c1, r1, c2, r2):
    u, v, _, _ = grid()
    d1 = np.hypot(u, v - c1)
    d2 = np.hypot(u, v - c2)
    inside = (d1 < r1) & (d2 > r2)
    edge = soft(r1 - d1, 0, .16)  # bright leading edge, softer inside
    alpha = np.where(inside, .45 + .55 * (1 - edge), 0) * soft(.98 - np.abs(u), 0, .12)
    lum = np.where(inside, 1 - .35 * edge, 0)
    return lum, steps(alpha)


def ring(inner, outer, soften=0.0):
    _, _, r, _ = grid()
    inside = (r > inner) & (r < outer)
    t = soft(r, inner, outer)
    alpha = np.where(inside, (t ** 2 if soften else 1), 0)
    return np.where(inside, .7 + .3 * t, 0), steps(alpha, 6)


def vortex():
    _, _, r, a = grid()
    arms = np.sin(3 * a + 7 * r)
    alpha = soft(arms, .1, .5) * soft(1 - r, 0, .35) * soft(r, .05, .2)
    return .65 + .35 * soft(arms, .3, 1), steps(alpha)


def magic_circle(seed=3):
    u, v, r, a = grid(128)
    alpha = np.zeros_like(r)
    for lo, hi in ((.92, .97), (.80, .83), (.50, .53)):
        alpha = np.maximum(alpha, ((r > lo) & (r < hi)).astype(float))
    # A six-pointed star between the rings.
    for k in range(6):
        t = math.radians(60 * k + 30)
        d = np.abs(u * math.cos(t) + v * math.sin(t) - .40)
        alpha = np.maximum(alpha, ((d < .018) & (r < .80)).astype(float))
    # Rune marks around the rim.
    rng = random.Random(seed)
    for k in range(18):
        t0 = 2 * math.pi * k / 18
        for cell in range(6):
            if rng.random() < .55:
                rr = .845 + .025 * (cell % 3)
                tt = t0 + .09 * (cell // 3) + .05
                alpha = np.maximum(alpha, ((np.abs(r - rr) < .012) & (np.abs(((a - tt + math.pi) % (2 * math.pi)) - math.pi) < .035)).astype(float))
    alpha = np.maximum(alpha, (r < .06).astype(float))
    return np.where(alpha > 0, 1.0, 0), alpha


def flare():
    u, v, r, _ = grid()
    star = np.maximum(soft(.045 * (1 - np.abs(u)) - np.abs(v), -.03, .02) * soft(1 - np.abs(u), 0, .5),
                      soft(.045 * (1 - np.abs(v)) - np.abs(u), -.03, .02) * soft(1 - np.abs(v), 0, .5))
    core = soft(.3 - r, 0, .3)
    alpha = np.maximum(star, core)
    return np.ones_like(r), steps(alpha, 6)


def glow():
    _, _, r, _ = grid()
    return np.ones_like(r), steps(soft(1 - r, 0, 1) ** 1.6, 8)


def beam(across_u):
    u, v, _, _ = grid()
    d = np.abs(u if across_u else v)
    return .6 + .4 * soft(.35 - d, 0, .3), steps(soft(.95 - d, 0, .6), 6)


def bolt(seed=5):
    rng = random.Random(seed)
    alpha = np.zeros((N, N))

    def strike(x, y0, y1, width):
        y = y0
        while y < y1:
            nx = min(N - 6, max(5, x + rng.randint(-7, 7)))
            ny = min(y1, y + rng.randint(5, 9))
            for i in range(ny - y + 1):
                cx = x + (nx - x) * i / max(1, ny - y)
                for dx in range(-width - 2, width + 3):
                    px = int(cx + dx)
                    if 0 <= px < N and y + i < N:
                        alpha[y + i, px] = max(alpha[y + i, px], 1 if abs(dx) <= width else .35)
            if rng.random() < .3 and width > 0:
                strike(int(nx), ny, min(y1, ny + 14), 0)
            x, y = nx, ny

    strike(N // 2, 0, N - 1, 1)
    return np.where(alpha >= 1, 1.0, .75), alpha


def rune(seed):
    rng = random.Random(seed)
    alpha = np.zeros((N, N))
    cell = 8
    for cy in range(1, 7):
        for cx in range(1, 4):
            if rng.random() < .55:
                for x in (cx, 7 - cx):
                    alpha[cy * cell:(cy + 1) * cell - 2, x * cell:(x + 1) * cell - 2] = 1
    alpha[cell:7 * cell - 2, 30:34] = np.maximum(alpha[cell:7 * cell - 2, 30:34], rng.random() < .7)
    return np.ones((N, N)), alpha


def rift():
    u, v, _, _ = grid()
    rng = random.Random(11)
    jag = np.array([rng.uniform(-.06, .06) for _ in range(N)])[:, None]
    half = .34 * soft(1 - np.abs(v), 0, 1) ** .7 + jag * soft(1 - np.abs(v), 0, .4)
    d = np.abs(u)
    inside = d < half
    rim = soft(half - d, 0, .09)
    return np.where(inside, 1 - .9 * rim, 0), np.where(inside, 1.0, steps(soft(half + .1 - d, 0, .1) * .5))


def petal():
    u, v, _, _ = grid(32)
    inside = (np.abs(u) < .55 * np.sqrt(np.clip(1 - v * v, 0, 1)) * (1 - .35 * v))
    return np.where(inside, .75 + .25 * soft(-u, -.5, .5), 0), inside.astype(float)


def shard():
    u, v, _, _ = grid(32)
    inside = (np.abs(u) < .5 * (1 - (v + 1) / 2)) & (v > -.95)
    return np.where(inside, .7 + .3 * soft(u, -.4, .4), 0), inside.astype(float)


def wing():
    u, v, r, a = grid()
    # A fan of feathers spreading from the lower right corner.
    x, y = u - .85, v - .8
    rr, aa = np.hypot(x, y), np.degrees(np.arctan2(-y, -x))
    alpha = np.zeros_like(r)
    for k in range(7):
        centre = 8 + k * 12
        length = 1.75 - .11 * abs(k - 2.5)
        feather = (np.abs(aa - centre) < 5.2 * soft(length - rr, 0, .5) + .5) & (rr < length) & (rr > .12)
        alpha = np.maximum(alpha, feather.astype(float))
    alpha = np.maximum(alpha, (rr < .3).astype(float))
    return .7 + .3 * soft(rr, 0, 1.6), alpha


def water_wall():
    u, v, _, _ = grid()
    crest = -.55 + .16 * np.sin(u * 6) + .08 * np.sin(u * 13 + 1)
    inside = v > crest
    foam = soft(crest + .16 - v, 0, .16)
    alpha = np.where(inside, .55 + .45 * foam, 0) * soft(1 - np.abs(u), 0, .1)
    return np.where(inside, .6 + .4 * foam, 0), steps(alpha, 6)


def clock():
    u, v, r, a = grid(128)
    alpha = ((r > .9) & (r < .97)).astype(float)
    for k in range(12):
        t = 2 * math.pi * k / 12
        tick = (np.abs(((a - t + math.pi) % (2 * math.pi)) - math.pi) < (.05 if k % 3 == 0 else .025)) & (r > .72) & (r < .88)
        alpha = np.maximum(alpha, tick.astype(float))
    alpha = np.maximum(alpha, ((np.abs(u) < .03) & (v < 0) & (v > -.62)).astype(float))  # minute hand
    alpha = np.maximum(alpha, ((np.abs(v) < .04) & (u > 0) & (u < .42)).astype(float))  # hour hand
    alpha = np.maximum(alpha, (r < .07).astype(float))
    return np.where(alpha > 0, 1.0, 0), alpha


def star():
    u, v, r, a = grid(32)
    edge = .42 + .5 * np.abs(np.cos(2.5 * (a + math.pi / 2))) ** 3
    inside = r < edge * .95
    return np.where(inside, 1.0, 0), inside.astype(float)


def cone():
    u, v, _, _ = grid()
    along = (1 - v) / 2  # 0 near the mouth (bottom), 1 far away (top)
    half = .08 + .85 * along
    rng = np.random.default_rng(4)
    noise = rng.random((N, N))
    inside = np.abs(u) < half
    alpha = np.where(inside, soft(half - np.abs(u), 0, .3) * (.55 + .45 * noise) * soft(1 - along, 0, .25), 0)
    return .65 + .35 * noise, steps(alpha)


def cracks():
    rng = random.Random(9)
    alpha = np.zeros((N, N))
    for k in range(9):
        angle = 2 * math.pi * k / 9 + rng.uniform(-.2, .2)
        x = y = N / 2
        for i in range(30):
            angle += rng.uniform(-.35, .35)
            x += math.cos(angle)
            y += math.sin(angle)
            if not (1 <= x < N - 1 and 1 <= y < N - 1):
                break
            alpha[int(y), int(x)] = 1
            if i < 12:
                alpha[int(y), int(x) + 1] = 1
    alpha[N // 2 - 3:N // 2 + 3, N // 2 - 3:N // 2 + 3] = 1
    return np.ones((N, N)), alpha


def speedlines():
    u, v, r, a = grid()
    rng = np.random.default_rng(2)
    spokes = rng.random(48)[((a + math.pi) / (2 * math.pi) * 48).astype(int) % 48]
    alpha = (spokes > .55) * soft(r, .25 + .3 * spokes, .5 + .3 * spokes) * soft(1 - r, 0, .15)
    return np.ones_like(r), steps(alpha, 4)


FLAT = {  # lying on the ground / in the slash plane
    "arc": lambda: crescent(.35, 1.25, .62, 1.3),
    "crescent": lambda: crescent(.35, 1.25, .85, 1.35),
    "ring": lambda: ring(.86, .97),
    "shock": lambda: ring(.45, .98, soften=1),
    "vortex": vortex,
    "circle": magic_circle,
    "clock": clock,
    "cracks": cracks,
    "cone": cone,
}
STANDING = {  # upright, facing along the forward axis
    "flare": flare,
    "glow": glow,
    "rift": rift,
    "rune_a": lambda: rune(1),
    "rune_b": lambda: rune(2),
    "rune_c": lambda: rune(5),
    "rune_d": lambda: rune(8),
    "petal": petal,
    "shard": shard,
    "wing": wing,
    "wave": water_wall,
    "star": star,
    "lines": speedlines,
}

SHADES = 8  # grey levels of the palette used by solid shapes


def image(lum, alpha, fade):
    a = np.clip(alpha, 0, 1) * fade
    l = np.clip(lum, 0, 1)
    data = np.zeros(lum.shape + (4,), dtype=np.uint8)
    for c in range(3):
        data[..., c] = np.where(a > 0, 255 * l, 255)
    data[..., 3] = 255 * a
    return Image.fromarray(data, "RGBA")


def face(texture, uv=(0, 0, 16, 16)):
    return {"uv": list(uv), "texture": "#" + texture, "tintindex": 0}


def plane(axis, texture, lo=0, hi=16, at=8, uv=(0, 0, 16, 16), span=(0, 16)):
    """A two-sided sheet. axis y: flat; z: standing across the view; x: standing along the view.

    The game draws the bottom face of a flat sheet with the picture turned back to front, so that face gets
    its picture flipped here: seen from below, a slash arc must still bulge forward.
    """
    a, b = span
    if axis == "y":
        frm, to, sides = [a, at, lo], [b, at, hi], ("up", "down")
    elif axis == "z":
        frm, to, sides = [a, lo, at], [b, hi, at], ("north", "south")
    else:
        frm, to, sides = [at, lo, a], [at, hi, b], ("east", "west")
    faces = {side: face(texture, uv) for side in sides}
    if axis == "y":
        faces["down"] = face(texture, (uv[0], uv[3], uv[2], uv[1]))
    return {"from": frm, "to": to, "shade": False, "light_emission": 15, "faces": faces}


def solid(frm, to, shade):
    """A box in one grey level of the palette."""
    u = (shade + .5) * 16 / SHADES
    uv = (u - .4, 2, u + .4, 14)
    return {"from": list(frm), "to": list(to), "shade": False, "light_emission": 15,
            "faces": {side: face("p", uv) for side in ("north", "south", "east", "west", "up", "down")}}


def crystal():
    parts = []
    for y0, y1, half, shade in ((8, 10, 1.5, 4), (10, 15, 3, 6), (15, 19, 2.2, 7), (19, 22, 1.2, 6), (22, 24, .5, 7)):
        parts.append(solid((8 - half, y0, 8 - half), (8 + half, y1, 8 + half), shade))
    parts.append(solid((10, 9, 6.5), (12, 14, 8), 5))
    parts.append(solid((4.5, 9, 8), (6, 13, 9.5), 3))
    return parts


def spike():
    parts = []
    for i in range(6):
        half = 2.6 * (1 - i / 6) + .4
        parts.append(solid((8 - half, 8 + i * 2.7, 8 - half), (8 + half, 8 + (i + 1) * 2.7, 8 + half), 3 + i % 2 + i // 2))
    return parts


def rock():
    return [
        solid((3, 4, 4), (13, 12, 12), 3), solid((5, 2, 6), (11, 4, 11), 2), solid((4, 12, 5), (10, 14, 10), 5),
        solid((1, 6, 6), (3, 10, 10), 2), solid((13, 5, 5), (15, 9, 9), 4), solid((6, 6, 2), (11, 11, 4), 4),
        solid((5, 5, 12), (10, 10, 14), 2),
    ]


def dragon_head():
    return [
        solid((3, 5, 2), (13, 12, 10), 4),  # skull
        solid((4, 5, -6), (12, 10, 2), 5),  # snout
        solid((4, 2, -5), (12, 4, 4), 3),  # lower jaw, open
        solid((5, 10, -6), (7, 11, -4), 7), solid((9, 10, -6), (11, 11, -4), 7),  # nostril ridges
        solid((3, 9, 3), (5, 11, 5), 7), solid((11, 9, 3), (13, 11, 5), 7),  # eyes
        solid((2, 12, 6), (4, 17, 9), 6), solid((12, 12, 6), (14, 17, 9), 6),  # horns
        solid((2, 16, 9), (4, 19, 12), 7), solid((12, 16, 9), (14, 19, 12), 7),
        solid((5, 4, -5), (6, 5, -4), 7), solid((10, 4, -5), (11, 5, -4), 7),  # fangs
        solid((5, 4, -1), (6, 5, 0), 7), solid((10, 4, -1), (11, 5, 0), 7),
        solid((4, 6, 10), (12, 11, 14), 3),  # neck
    ]


def build(g):
    base = ("textures", "item", "legendy", "fx")
    textures = {}
    for name, draw in {**FLAT, **STANDING}.items():
        textures[name] = draw()
    textures["beam_h"] = beam(True)
    textures["beam_v"] = beam(False)
    textures["bolt"] = bolt()
    palette = (np.tile((np.arange(SHADES * 2) // 2 + 2) / (SHADES + 1), (16, 1)), np.ones((16, SHADES * 2)))
    textures["palette"] = palette

    models = {}
    for name in FLAT:
        models[name] = ({"t": name}, [plane("y", "t")])
    for name in STANDING:
        models[name] = ({"t": name}, [plane("z", "t")])
    # Thin slash arcs also get a second, tilted sheet so they are never seen edge-on.
    for name in ("arc", "crescent"):
        models[name] = ({"t": name}, [plane("y", "t"), dict(plane("y", "t"), rotation={"angle": 22.5, "axis": "x", "origin": [8, 8, 8]})])
    # Runs forward from the origin: one block long, scaled along z by the plugin.
    models["beam"] = ({"h": "beam_h", "v": "beam_v"},
                      [plane("y", "h", lo=-8, hi=8), plane("x", "v", span=(-8, 8))])
    # Rises from the origin: scaled along y.
    models["pillar"] = ({"h": "beam_h"}, [plane("z", "h", lo=8, hi=24), plane("x", "h", lo=8, hi=24)])
    models["bolt"] = ({"t": "bolt"}, [plane("z", "t", lo=8, hi=24), plane("x", "t", lo=8, hi=24)])
    models["orb"] = ({"t": "glow", "p": "palette"},
                     [plane("y", "t"), plane("z", "t"), plane("x", "t"), solid((6, 6, 6), (10, 10, 10), 7)])
    models["blade"] = ({"t": "shard"}, [plane("z", "t", lo=8, hi=24, span=(4, 12)), plane("x", "t", lo=8, hi=24, span=(4, 12))])
    models["spiral"] = ({"t": "vortex"}, [
        dict(plane("y", "t", at=8 + 5 * i), rotation={"angle": (-45, -22.5, 0, 22.5)[i], "axis": "y", "origin": [8, 8, 8]})
        for i in range(4)])
    models["bird"] = ({"w": "wing", "t": "glow"}, [
        dict(plane("y", "w", span=(8, 24)), rotation={"angle": 22.5, "axis": "z", "origin": [8, 8, 8]}),
        # The other wing is the same picture mirrored left to right.
        dict(plane("y", "w", span=(-8, 8), uv=(16, 0, 0, 16)), rotation={"angle": -22.5, "axis": "z", "origin": [8, 8, 8]}),
        plane("y", "t", lo=0, hi=20, span=(4, 12)), plane("x", "t", lo=4, hi=12, span=(0, 20)),
    ])
    models["meteor"] = ({"p": "palette", "t": "cone", "g": "glow"},
                        rock() + [plane("z", "t", lo=8, hi=40, span=(-2, 18)), plane("x", "t", lo=8, hi=40, span=(-2, 18)),
                                  plane("y", "g", lo=-4, hi=20, span=(-4, 20), at=6)])
    for name, maker in (("crystal", crystal), ("spike", spike), ("rock", rock), ("dragon", dragon_head)):
        models[name] = ({"p": "palette"}, maker())

    for step, fade in enumerate(FADES):
        suffix = "" if step == 0 else f"_{step}"
        for name, (lum, alpha) in textures.items():
            g.save(image(lum, alpha, fade), *base, name + suffix + ".png")
        for name, (texmap, elements) in models.items():
            g.write_json({
                "textures": {k: "mchosting:item/legendy/fx/" + v + suffix for k, v in texmap.items()},
                "elements": elements,
            }, "models", "item", "legendy", "fx", name + suffix + ".json", compact=True)
            g.write_json({"model": {
                "type": "minecraft:model", "model": "mchosting:item/legendy/fx/" + name + suffix,
                "tints": [{"type": "minecraft:dye", "default": -1}],
            }}, "items", "legendy", "fx", name + suffix + ".json")
    return sorted(models)


def sheet(path):
    names = list(FLAT) + list(STANDING) + ["beam_h", "bolt"]
    draws = {**FLAT, **STANDING, "beam_h": lambda: beam(True), "bolt": bolt}
    cell = 136
    cols = 8
    out = Image.new("RGBA", (cols * cell, (len(names) + cols - 1) // cols * cell), (22, 20, 38, 255))
    for i, name in enumerate(names):
        lum, alpha = draws[name]()
        tile = image(lum, alpha, 1).resize((128, 128), Image.NEAREST)
        out.alpha_composite(tile, (i % cols * cell + 4, i // cols * cell + 4))
    out.save(path)


if __name__ == "__main__":
    if sys.argv[1] == "sheet":
        sheet(sys.argv[2])
