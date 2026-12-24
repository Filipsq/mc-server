"""What players wear, as real 3D models: whole sets that belong to the collections of the mcoin shop, hats and pets.
Every set has a file of its own (gear3d_<set>.py), all of them share gear3d_parts.py and the tools of gear3d_kit.py. Look
at the drawings on a player:

    python3 resourcepack/gear3d.py board.png [piece ...]
"""

import functools
import glob
import hashlib
import os
import pickle
import sys

import numpy as np

import gear3d_aurora
import gear3d_bat
import gear3d_capes
import gear3d_cloaks
import gear3d_galaxy
import gear3d_glacier
import gear3d_heaven
import gear3d_hats
import gear3d_hoods
import gear3d_perched
import gear3d_phoenix
import gear3d_rainbow
import gear3d_royal
import gear3d_sakura
import gear3d_storm
import gear3d_tree
from gear3d_kit import Baked, Box, turned

FILES = (gear3d_phoenix, gear3d_glacier, gear3d_aurora, gear3d_bat, gear3d_heaven, gear3d_sakura, gear3d_storm, gear3d_galaxy,
         gear3d_rainbow, gear3d_tree, gear3d_hats, gear3d_hoods, gear3d_perched,
         gear3d_capes, gear3d_cloaks, gear3d_royal)


def _all(what):
    return {name: value for file in FILES for name, value in getattr(file, what, {}).items()}


PIECES = _all("PIECES")  # name -> the function that draws it, where it is worn
MOVING = _all("MOVING")  # name -> its moving parts: "name:part" bakes one of them
JOINTS = _all("JOINTS")  # where moving parts join: the wing of a pet with its body; the parts of a cape, each with the one over it
COATS = _all("COATS")  # name of an armour -> the painted layer under its plates

BARE = {
    "head": (((0, 4, 0), (8, 8, 8)),),
    "body": (((0, 18, 0), (8, 12, 4)), ((0, 28, 0), (8, 8, 8))),
    "arm": (((1, -4, 0), (4, 12, 4)),),
    "leg": (((0, 6, 0), (4, 12, 4)),),
    "cape": (),
    "winged": (),
}


HERE = os.path.dirname(os.path.abspath(__file__))
BAKED = os.path.join(HERE, "build", "gear3d")


@functools.lru_cache(maxsize=None)
def _sources():
    """A name for the state of all the drawings: it changes with any of them."""
    out = hashlib.md5()
    for path in sorted(glob.glob(os.path.join(HERE, "gear3d*.py")) + glob.glob(os.path.join(HERE, "wings3d*.py"))):
        if not path.endswith(("gear3d_pack.py", "gear3d_view.py")):
            with open(path, "rb") as f:
                out.update(f.read())
    return out.hexdigest()[:12]


@functools.lru_cache(maxsize=None)
def baked(name):
    """A finished drawing. It takes seconds, so it is kept in build/gear3d until one of the drawings changes."""
    path = os.path.join(BAKED, f"{name.replace(':', '-')}-{_sources()}.pickle")
    if os.path.exists(path):
        with open(path, "rb") as f:
            return pickle.load(f)
    product, _, part = name.partition(":")
    draw, place = PIECES[product]
    under = [Box(None, at, size, np.eye(3)) for at, size in BARE[place]]
    out = Baked(MOVING[product][part]() if part else draw(), under)
    os.makedirs(BAKED, exist_ok=True)
    for old in glob.glob(os.path.join(BAKED, f"{name.replace(':', '-')}-*.pickle")):
        os.remove(old)
    with open(path + f".{os.getpid()}", "wb") as f:
        pickle.dump(out, f)
    os.replace(path + f".{os.getpid()}", path)
    return out


def main(path, names):
    import time

    import gear3d_view as look

    faces = look.player()
    total = 0
    for name in names or list(PIECES):
        start = time.time()
        b = baked(name)
        place = PIECES[name][1]
        both = place in ("arm", "leg")
        total += len(b.faces) * (1 + both)
        print(name, len(b.boxes), "boxes", len(b.faces), "faces", b.still and b.still.size, b.live and b.live[0].size, round(time.time() - start, 1), "s")
        for left in (False, True) if both else (False,):
            faces += look.worn(b, place, name, left, turn=turned(-4.6, 0, 0) if place == "cape" else None)
    print(total, "faces together")
    look.board(faces, ((208, 10), (270, 5), (332, 12), (180, 2), (0, 4)), 900, middle=(0, 18.5, 0), reach=20).save(path)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
