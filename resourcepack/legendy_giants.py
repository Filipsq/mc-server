"""What the giants of the lairs share: the boss of a region met in a lair of his own (see Lair.java) is five times the
size of a man at the head alone, so he has skins of his own, 64 x 64 texels with two texels to a unit; the 16 x 16 tiles
of legendy_rigs.py would show as blocks on him.

Skeld is drawn by legendy_lair.py, Kragor by legendy_crater.py, Veyra by legendy_summit.py, the goblin king by
legendy_camp.py.
"""

import os
import random

from PIL import Image

from legendy_rigs import MATERIALS, PACK, Rig, _json, _mix, _rgb, shaded

SIZE = 64
# Texels of a skin to one unit of the model.
FINE = 2
# The skins of all giants: name -> (painter, shading from top to bottom, whether it glows).
SKINS = {}


def noise(rng, size, step):
    """Soft clouds that go round the edges of the tile, 0 to 1."""
    n = size // step
    grid = [[rng.random() for _ in range(n)] for _ in range(n)]

    def at(x, y):
        u, v = x / step, y / step
        i, j = int(u), int(v)
        a, b = u - i, v - j
        a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
        g = lambda p, q: grid[q % n][p % n]
        return (g(i, j) * (1 - a) + g(i + 1, j) * a) * (1 - b) + (g(i, j + 1) * (1 - a) + g(i + 1, j + 1) * a) * b
    return at


def ice(base, dark, light):
    """Old ice: broad facets, thin cracks and a few bright glints."""
    def paint(rng):
        points = [(rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.random()) for _ in range(26)]
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                near = sorted((min(abs(x - a), SIZE - abs(x - a)) + min(abs(y - b), SIZE - abs(y - b)) * .7, t)
                              for a, b, t in points)
                c = _mix(_rgb(base), _rgb(light if near[0][1] > .5 else dark), abs(near[0][1] - .5) * 1.1)
                if near[1][0] - near[0][0] < 1:
                    c = _mix(c, _rgb(light), .7)
                out[x, y] = c
        return out
    return paint


def skins(table, seed):
    """Paints the skins of one giant; seed is the number of the first."""
    for index, (name, (paint, depth, *glows)) in enumerate(table.items()):
        SKINS[name] = (paint, depth, bool(glows))
        rng = random.Random(seed + index)
        colours = paint(rng)
        tile = Image.new("RGB", (SIZE, SIZE))
        for (x, y), c in colours.items():
            light = 1.12 - depth * (y / (SIZE - 1)) + (.10 if y < 2 else 0)
            tile.putpixel((x, y), tuple(max(0, min(255, int(v * light))) for v in c))
        tile.save(os.path.join(PACK, "textures", "item", "legendy", "r_" + name + ".png"))


class Giant(Rig):
    """A rig whose own skins are finer than one texel to a unit, and which leaves out faces nobody can see."""

    def b(self, bone, mat, x, y, z, w, h, d, r=None):
        mat = self.swap.get(mat, mat)
        if mat not in SKINS:
            super().b(bone, mat, x, y, z, w, h, d, r)
            return
        MATERIALS.setdefault(mat, (None, 0, SKINS[mat][2]))
        super().b(bone, mat, x, y, z, w, h, d, r)
        k = FINE * 16 / SIZE
        faces = shaded(mat, w * k, h * k, d * k, self.count)
        self.boxes[bone][-1]["faces"] = faces

    def write(self, key, table=True):
        for boxes in self.boxes.values():
            hide(boxes)
        super().write(key, table)


SIDES = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}


def hide(boxes):
    """Leaves out faces that lie inside another box of the same bone."""
    for e in boxes:
        if "rotation" in e:
            continue
        for side, (axis, end) in SIDES.items():
            if len(e["faces"]) == 1:
                break
            if side not in e["faces"]:
                continue
            at = e["to" if end else "from"][axis]
            for o in boxes:
                if o is e or "rotation" in o or not o["from"][axis] + .05 < at < o["to"][axis] - .05:
                    continue
                if all(o["from"][k] <= e["from"][k] and e["to"][k] <= o["to"][k] for k in range(3) if k != axis):
                    e["faces"].pop(side)
                    break


# How the props stand: their foot is sixteen units under the middle of the model, so that they may be 36 units tall.
FOOT = -16


def plane(texture, x, y, z, w, h, d, turn=None, uv=(0, 0, 16, 16)):
    """A sheet of light without thickness, seen from both sides; one of w, h, d is zero."""
    sides = ("east", "west") if w == 0 else ("up", "down") if h == 0 else ("north", "south")
    e = {"from": [round(v + 8, 3) for v in (x, y, z)], "to": [round(v + 8, 3) for v in (x + w, y + h, z + d)],
         "shade": False, "light_emission": 15,
         "faces": {side: {"uv": list(uv), "texture": "#" + texture} for side in sides}}
    if turn:
        e["rotation"] = {"origin": [8, 8, 8], "axis": turn[0], "angle": turn[1]}
    return e


def picture(name, textures, elements, display=None):
    """Something that glows, drawn on sheets (see plane)."""
    model = {"textures": textures, "elements": elements, **({"display": display} if display else {})}
    _json(model, "models", "item", "legendy", name + ".json")
    _json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + name}},
          "items", "legendy", name + ".json")
