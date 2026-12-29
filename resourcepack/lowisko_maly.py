#!/usr/bin/env python3
"""The little Lewiatan that swims with a boat: the seven models of the big one with only those faces that somebody can see on a
fish of three and a half blocks. Looks at every model from 25 sides and takes away, bit by bit, the faces whose loss changes the
picture least; what stands out against the water counts most. Run it alone (python3 resourcepack/lowisko_maly.py) after lowisko_giants.py."""

import json
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack")
PACK, OUT = (sys.argv[1:3] + [HERE, HERE])[:2] if len(sys.argv) > 2 else (HERE, HERE)
KEEP = float(sys.argv[3]) if len(sys.argv) > 3 else .5
PARTS = ("c0", "c1", "c1b", "c2", "c3", "c4", "c5")
SIDE = 110
FACES = {"north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
         "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
         "up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0))}
SHADE = {"north": .8, "south": .8, "west": .6, "east": .6, "up": 1, "down": .5}


def turn(rot):
    if not rot:
        return np.eye(3), np.zeros(3)
    if "axis" in rot:
        axis, a = "xyz".index(rot["axis"]), np.radians(rot["angle"])
        m = np.eye(3); i, j = (axis + 1) % 3, (axis + 2) % 3
        m[i, i] = m[j, j] = np.cos(a); m[j, i] = np.sin(a); m[i, j] = -np.sin(a)
    else:
        m = np.eye(3)
        for axis, name in enumerate("xyz"):
            a = np.radians(rot.get(name, 0)); one = np.eye(3); i, j = (axis + 1) % 3, (axis + 2) % 3
            one[i, i] = one[j, j] = np.cos(a); one[j, i] = np.sin(a); one[i, j] = -np.sin(a)
            m = one @ m
    return m, np.array(rot.get("origin", (8, 8, 8)), float)


def quads(model, palette):
    out = []
    high, wide = palette.shape[:2]
    for n, e in enumerate(model["elements"]):
        a, b = np.array(e["from"], float), np.array(e["to"], float)
        m, o = turn(e.get("rotation"))
        for side, f in e["faces"].items():
            c = np.array([[(b if k else a)[i] for i, k in enumerate(corner)] for corner in FACES[side]])
            c = (c - o) @ m.T + o
            u = f["uv"]; px = palette[min(high - 1, int((u[1] + u[3]) / 32 * high)), min(wide - 1, int((u[0] + u[2]) / 32 * wide))]
            out.append((n, side, c, px[:3] * SHADE[side], px[3]))
    return out


def looks():
    for up in (8, 32, 62):
        for k in range(8):
            yield np.radians(k * 45 + 10), np.radians(up)
    yield 0., np.radians(89)


def fragments(shape, scale, middle):
    """For every face the pixels it covers and how near it is there, from all sides."""
    face, pixel, depth = [], [], []
    for v, (yaw, up) in enumerate(looks()):
        way = np.array([np.sin(yaw) * np.cos(up), np.sin(up), np.cos(yaw) * np.cos(up)])
        right = np.array([np.cos(yaw), 0, -np.sin(yaw)]); high = np.cross(way, right)
        for i, (_, _, c, _, _) in enumerate(shape):
            p = c - middle
            if np.cross(c[1] - c[0], c[3] - c[0]) @ way >= 0:
                continue  # seen from behind: the game does not draw it
            x, y, z = p @ right * scale + SIDE / 2, SIDE / 2 - p @ high * scale, p @ way
            x0, x1, y0, y1 = int(max(0, np.floor(x.min()))), int(min(SIDE, np.ceil(x.max()) + 1)), int(max(0, np.floor(y.min()))), int(min(SIDE, np.ceil(y.max()) + 1))
            if x0 >= x1 or y0 >= y1:
                continue
            ux, uy, wx, wy = x[1] - x[0], y[1] - y[0], x[3] - x[0], y[3] - y[0]
            det = ux * wy - uy * wx
            if abs(det) < 1e-9:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1) + .5 - x[0], np.arange(y0, y1) + .5 - y[0])
            s, t = (gx * wy - gy * wx) / det, (ux * gy - uy * gx) / det
            inside = (s >= 0) & (s <= 1) & (t >= 0) & (t <= 1)
            if inside.any():
                yy, xx = np.nonzero(inside)
                face.append(np.full(len(yy), i)); pixel.append(v * SIDE * SIDE + (yy + y0) * SIDE + xx + x0)
                depth.append((z[0] + s * (z[1] - z[0]) + t * (z[3] - z[0]))[inside])
    return np.concatenate(face), np.concatenate(pixel), np.concatenate(depth)


def thin(shape, keep):
    points = np.concatenate([c for _, _, c, _, _ in shape]); middle = (points.min(0) + points.max(0)) / 2
    scale = (SIDE - 4) / np.linalg.norm(points.max(0) - points.min(0))
    face, pixel, depth = fragments(shape, scale, middle)
    order = np.lexsort((-depth, pixel)); face, pixel = face[order], pixel[order]
    colour = np.array([c for _, _, _, c, _ in shape] + [(10, 60, 90)], float)
    alive = np.ones(len(shape), bool); water = len(shape); want = int(len(shape) * keep)
    while alive.sum() > want:
        on = alive[face]; f, p = face[on], pixel[on]
        first = np.r_[True, p[1:] != p[:-1]]; at = np.nonzero(first)[0]
        top = f[at]; nxt = np.where((at + 1 < len(f)) & (np.r_[p, -1][at + 1] == p[at]), np.r_[f, water][at + 1], water)
        lost = np.abs(colour[top] - colour[nxt]).sum(1) + np.where(nxt == water, 160, 0)
        cost = np.bincount(top, lost, len(shape))
        cost[~alive] = np.inf
        gone = np.argsort(cost)[:max(1, min(alive.sum() - want, int(alive.sum() * .04)))]
        gone = gone[np.isfinite(cost[gone])]
        alive[gone] = False
    return alive


def main():
    models = os.path.join(PACK, "assets/mchosting/models/item/lowisko"); items = os.path.join(OUT, "assets/mchosting/items/lowisko")
    made = os.path.join(OUT, "assets/mchosting/models/item/lowisko")
    os.makedirs(items, exist_ok=True); os.makedirs(made, exist_ok=True)
    palette = np.asarray(Image.open(os.path.join(PACK, "assets/mchosting/textures/item/lowisko/paleta_wielkie.png")).convert("RGBA"), float)
    before = after = 0
    for part in PARTS:
        model = json.load(open(os.path.join(models, f"wielka_lewiatan_{part}.json")))
        shape = quads(model, palette); alive = thin(shape, KEEP)
        left = {(n, side) for (n, side, *_), a in zip(shape, alive) if a}
        elements = []
        for n, e in enumerate(model["elements"]):
            faces = {s: f for s, f in e["faces"].items() if (n, s) in left}
            if faces:
                elements.append({**e, "faces": faces})
        before += len(shape); after += len(left); model["elements"] = elements
        json.dump(model, open(os.path.join(made, f"maly_lewiatan_{part}.json"), "w"), separators=(",", ":"))
        json.dump({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/maly_lewiatan_{part}"}}, open(os.path.join(items, f"maly_lewiatan_{part}.json"), "w"))
    print(before, "->", after)


def build(generator):
    """Called by generator.py after the big one is made."""
    main()


if __name__ == "__main__":
    main()
