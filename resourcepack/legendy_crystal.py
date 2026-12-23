"""The great crystal of the Colosseum square, over the Source of Legends (item legendy/plaza/crystal).

A cut stone and not a picture of one: twenty-four facets close a solid that is as deep as it is wide, so it is a full
crystal from every side. A facet is a flat triangle that turns freely (see legendy_armor_kit.py); its picture is cut to
the triangle, and a thin bright bar on every edge covers the seams. The game lights the facets only a little while the
crystal turns, so most of the shade between neighbours is painted.

    cd resourcepack && python3 -c "import generator, legendy_crystal; legendy_crystal.build(generator)"
"""

import math

import numpy as np
from PIL import Image

from legendy_armor_kit import along, angles, unit

SIDES = 6
WIDE = 3.9              # from the axis to a corner of the girdle, in pixels of the model
TIP, FOOT = 15.8, .2    # the model is 16 pixels tall, like every showpiece
GIRDLE = 11.0, 8.6      # the upper corners and the lower ones, which stand between the upper
EDGE = .2               # thickness of the bright edges
SPLINTERS = (           # small stones that fly along: angle, distance, height, size, lean
    (25, 6.6, 10.6, 3.6, 14), (150, 7.0, 7.2, 2.8, -18), (262, 6.8, 9.4, 3.2, 10))

RAMP = [(0, (9, 74, 104)), (.3, (18, 132, 158)), (.55, (36, 196, 204)), (.78, (108, 240, 232)), (1, (236, 255, 252))]
GLINT = 176, 255, 246  # the edges
TONES = {"deep": -.27, "mid": -.05, "lit": .16}
AROUND = ("lit", "mid", "deep", "mid", "lit", "deep")  # no two neighbours alike


def picture(tone, w, h, seed):
    """One facet: light from the heart of the stone at its foot, and two slanted gleams, cut to a triangle."""
    x, y = np.meshgrid((np.arange(w) + .5) / w * 2 - 1, 1 - (np.arange(h) + .5) / h)
    half = 1 - y  # half the width of the triangle at this height
    heat = .5 + TONES[tone] + .26 * np.clip(1 - np.hypot(x * .9, y * 1.7), 0, 1) - .1 * y
    slant = x * .55 + y * 1.5
    for start, thick, light in ((.34 + .13 * seed, .1, .17), (.62 + .13 * seed, .04, .12)):
        heat = heat + light * (np.abs(slant - start) < thick)
    heat = heat - .1 * ((x > .28 * half) & (x < half))  # a second cut inside the facet
    heat = np.round(np.clip(heat, 0, 1) * 12) / 12
    stops = [s for s, _ in RAMP]
    rgb = np.stack([np.interp(heat, stops, [c[i] for _, c in RAMP]) for i in range(3)], -1)
    inside = np.abs(x) <= half + .7 / w  # a little more than the triangle: the bars hide it, and no gap can open
    return Image.fromarray(np.dstack([rgb, inside * 255]).round().astype(np.uint8), "RGBA")


def points(v):
    return [round(float(c), 4) for c in v]


def turn(m, origin):
    x, y, z = angles(m)
    return {"x": round(x, 3), "y": round(y, 3), "z": round(z, 3), "origin": points(origin)}


def facet(a, b, tip, texture, heart):
    """The triangle with the foot a-b, seen from outside. Both slanted sides are equally long."""
    a, b, tip = (np.array(p, float) for p in (a, b, tip))
    foot = (a + b) / 2
    up = tip - foot
    if np.dot(np.cross(b - a, up), foot - heart) < 0:
        a, b = b, a
    x, y = unit(b - a), unit(up)
    wide, high = np.linalg.norm(b - a), np.linalg.norm(up)
    return {"from": points(foot - (wide / 2, 0, 0)), "to": points(foot + (wide / 2, high, 0)),
            "rotation": turn(np.stack([x, y, np.cross(x, y)], 1), foot), "shade": False, "light_emission": 15,
            "faces": {"south": {"uv": [0, 0, 16, 16], "texture": "#" + texture}}}


def edge(a, b, heart, thick=EDGE):
    a, b = np.array(a, float), np.array(b, float)
    middle, half = (a + b) / 2, np.linalg.norm(b - a) / 2
    size = np.array((thick / 2, half, thick / 2))
    return {"from": points(middle - size), "to": points(middle + size),
            "rotation": turn(along(b - a, middle - heart), middle), "shade": False, "light_emission": 15,
            "faces": {side: {"uv": [0, 0, 2, 16], "texture": "#edge"} for side in ("north", "south", "east", "west")}}


def corners(count, wide, height, first):
    return [np.array((8 + wide * math.cos(a), height, 8 + wide * math.sin(a)))
            for a in (math.radians(first + 360 / count * i) for i in range(count))]


def stone():
    """The great crystal: a point above, a longer one below, and a girdle of triangles between them."""
    heart, tip, foot = np.array((8, sum(GIRDLE) / 2, 8)), (8, TIP, 8), (8, FOOT, 8)
    upper, lower = corners(SIDES, WIDE, GIRDLE[0], 0), corners(SIDES, WIDE, GIRDLE[1], 180 / SIDES)
    parts = []
    for i in range(SIDES):
        n = (i + 1) % SIDES
        parts += [facet(upper[i], upper[n], tip, "tall_" + AROUND[i], heart),
                  facet(upper[i], upper[n], lower[i], "low_" + AROUND[(i + 2) % SIDES], heart),
                  facet(lower[i], lower[n], upper[n], "low_" + AROUND[(i + 4) % SIDES], heart),
                  facet(lower[i], lower[n], foot, "tall_" + AROUND[(i + 3) % SIDES], heart)]
        parts += [edge(p, q, heart) for p, q in (
            (upper[i], upper[n]), (lower[i], lower[n]), (upper[i], lower[i]), (upper[n], lower[i]),
            (upper[i], tip), (lower[i], foot))]
    return parts


def splinter(angle, distance, height, size, lean):
    """A small stone of eight facets that leans to the side."""
    a, tilt = math.radians(angle), math.radians(lean)
    heart = np.array((8 + distance * math.cos(a), height, 8 + distance * math.sin(a)))

    def leaned(p):
        x, y, z = np.array(p) - (8, 8, 8)
        return heart + (x * math.cos(tilt) - y * math.sin(tilt), x * math.sin(tilt) + y * math.cos(tilt), z)

    ring = [leaned(p) for p in corners(4, size * .27, 8, angle)]
    parts = []
    for tip, turn_ in ((leaned((8, 8 + size * .45, 8)), 0), (leaned((8, 8 - size * .55, 8)), 1)):
        parts += [facet(ring[i], ring[(i + 1) % 4], tip, "tall_" + ("lit", "deep")[(i + turn_) % 2], heart) for i in range(4)]
    return parts


def model():
    parts = stone() + [part for one in SPLINTERS for part in splinter(*one)]
    names = sorted({f["texture"][1:] for part in parts for f in part["faces"].values()})
    return {"textures": {n: "mchosting:item/legendy/plaza/crystal_" + n for n in names} | {"particle": "#edge"}, "elements": parts}


def build(g):
    folder = "textures", "item", "legendy", "plaza"
    for seed, tone in enumerate(TONES):
        g.save(picture(tone, 32, 64, seed), *folder, f"crystal_tall_{tone}.png")
        g.save(picture(tone, 32, 32, seed), *folder, f"crystal_low_{tone}.png")
    g.save(Image.new("RGBA", (16, 16), (*GLINT, 255)), *folder, "crystal_edge.png")
    g.write_json(model(), "models", "item", "legendy", "plaza", "crystal.json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/plaza/crystal"}},
                 "items", "legendy", "plaza", "crystal.json")
