"""Pictures of whole collections for the shop: a figure that wears everything of one theme at once, put together from
the same drawings as the models of the pack.

    python3 resourcepack/outfits.py board.png     # every collection, with its wings and with its cape
"""
import os
import re
import sys

import numpy as np
from PIL import Image

import cores
import gear3d
import gear3d_pack
import gear3d_view
import render3d
import sparks
import wings3d
from gear3d_kit import turned

HERE = os.path.dirname(os.path.abspath(__file__))
SOURCE = os.path.join(HERE, "..", "kosmetyki", "src", "main", "java", "pl", "mchosting", "server", "kosmetyki", "Collection.java")
SIZE = 640
BLOCK = 1 / 0.9375    # wings3d counts in sixteenths of a block, the figure in pixels of the skin

# The owner's outfit is made for the owner's own skin, so its figure has the colours of that one.
FIGURES = {"WLASCICIEL": {"shirt": "#1D2536", "legs": "#171D2B", "skin": "#F0B32A", "eyes": "#15100A"}}


def collections():
    """(ENUM NAME, title, [helmet, armour, gloves, boots, cape, wings]) of every collection, in the order of the enum;
    the one that comes with a rank has no wings."""
    with open(SOURCE, encoding="utf-8") as f:
        found = re.findall(r'(\w+)\(\s*"([^"]+)",((?:\s*Cosmetic\.\w+,?)+)\)', f.read())
    return [(name, title, re.findall(r"Cosmetic\.(\w+)", parts)) for name, title, parts in found]


def coat(name):
    """What an armour paints on the arms, the trunk and the legs under its plates, as boxes around the figure."""
    refs = []
    for i, layer in enumerate(gear3d.COATS[name](gear3d_pack.Coat)):
        refs.append(f"outfits:{name}{i}")
        render3d._textures[refs[-1]] = np.asarray(layer.picture())

    def limb(ref, x, wide, left, grow, y=12, mirror=False):
        u = {"outer": (left, left + 4), "front": (left + 4, left + 4 + wide), "inner": (left + 4 + wide, left + 8 + wide),
             "back": (left + 8 + wide, left + 8 + 2 * wide)}
        sides = {"east": "inner", "west": "outer"} if mirror else {"east": "outer", "west": "inner"}
        faces = {}
        for side, strip in {**sides, "north": "front", "south": "back"}.items():
            a, b = u[strip] if mirror else u[strip][::-1] if side in ("north", "south") else u[strip]
            faces[side] = {"uv": [a / 4, 10, b / 4, 16], "texture": ref}
        return {"from": [x - grow, y - grow, -2 - grow], "to": [x + wide + grow, y + 12 + grow, 2 + grow], "faces": faces}

    top, low = refs
    return render3d.faces_of({"elements": [
        limb(top, 4, 4, 40, 1.0), limb(top, -8, 4, 40, 1.0, mirror=True), limb(low, 0, 4, 0, 0.5, 0),
        limb(low, -4, 4, 0, 0.5, 0, True), limb(low, -4, 8, 16, 0.5)]}, glow_from=99)


def dressed(parts, wings, figure=None):
    """The faces of a figure in all of it: with the wings or with the cape, which take the same place."""
    out = sparks.body(**(figure or {}))
    wings = wings and any(part.lower() in wings3d.WINGS for part in parts)
    for name in (part.lower() for part in parts):
        if name in wings3d.WINGS:
            if wings:
                out += [([c * BLOCK for c in corners], *rest) for corners, *rest in wings3d.worn(name)[1]]
            continue
        place = gear3d.PIECES[name][1]
        if place == "cape" and wings:
            continue
        for left in (False, True) if place in ("arm", "leg") else (False,):
            out += gear3d_view.worn(gear3d.baked(name), place, name, left, turn=turned(-4.6, 0, 0) if place == "cape" else None)
        if name in gear3d.COATS:
            out += coat(name)
    return out


def picture(parts, wings, size=SIZE, figure=None):
    """The figure from the front, cut to what there is of it."""
    out = render3d.render(dressed(parts, wings, figure), size, 205, 10, 0.01, 2, lamp=(0.62, 0.46))[0]
    return out.crop(out.getbbox())


def _draw(job):
    return picture(*job)


def pictures(which=None, wings=True, size=SIZE):
    """These collections, or every one in the order of the enum, each on its figure."""
    return cores.each(_draw, [(parts, wings, size, FIGURES.get(name)) for name, _, parts in which or collections()])


def board(path, cell=360):
    lines = -(-len(collections()) // 5)
    out = Image.new("RGB", (5 * cell, 2 * lines * cell), (16, 36, 58))
    for row, wings in enumerate((True, False)):
        for i, one in enumerate(pictures(None, wings, cell)):
            out.paste(one, (i % 5 * cell + (cell - one.width) // 2, (2 * (i // 5) + row) * cell + (cell - one.height) // 2), one)
    out.save(path)


if __name__ == "__main__":
    sys.path.insert(0, HERE)
    board(sys.argv[1] if len(sys.argv) > 1 else "outfits.png")
