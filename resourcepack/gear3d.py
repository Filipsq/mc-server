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
import re
import sys

import numpy as np

import gear3d_aurora
import gear3d_bat
import gear3d_capes
import gear3d_cloaks
import gear3d_critters
import gear3d_flyers
import gear3d_galaxy
import gear3d_glacier
import gear3d_heaven
import gear3d_hats
import gear3d_hoods
import gear3d_ornaments
import gear3d_owner
import gear3d_packs
import gear3d_perched
import gear3d_pets
import gear3d_phoenix
import gear3d_rainbow
import gear3d_royal
import gear3d_sakura
import gear3d_skies
import gear3d_storm
import gear3d_tree
from gear3d_kit import Baked, Box, turned

FILES = (gear3d_phoenix, gear3d_glacier, gear3d_aurora, gear3d_bat, gear3d_heaven, gear3d_sakura, gear3d_storm, gear3d_galaxy,
         gear3d_rainbow, gear3d_tree, gear3d_hats, gear3d_hoods, gear3d_perched,
         gear3d_capes, gear3d_cloaks, gear3d_royal, gear3d_owner, gear3d_packs, gear3d_ornaments, gear3d_pets, gear3d_critters, gear3d_flyers, gear3d_skies)


def _all(what):
    return {name: value for file in FILES for name, value in getattr(file, what, {}).items()}


PIECES = _all("PIECES")  # name -> the function that draws it, where it is worn
JOINTS = _all("JOINTS")  # where moving parts join: those of a cape, each with the one over it; those of a pet or a backpack by name
SIZES = _all("SIZES")  # how big a pet is, 1 being drawn in pixels of the skin
COATS = _all("COATS")  # name of an armour -> the painted layer under its plates

BARE = {
    "head": (((0, 4, 0), (8, 8, 8)),),
    "body": (((0, 18, 0), (8, 12, 4)), ((0, 28, 0), (8, 8, 8))),
    "arm": (((1, -4, 0), (4, 12, 4)),),
    "leg": (((0, 6, 0), (4, 12, 4)),),
    "cape": (),
    "pack": (((0, -6, -2), (8, 12, 4)),),
    "ornament": (),
    "pet": (),
}


HERE = os.path.dirname(os.path.abspath(__file__))
BAKED = os.path.join(HERE, "build", "gear3d")


@functools.lru_cache(maxsize=None)
def _sources(name):
    """A name for the state of a drawing: it changes with the file it is drawn in and with every file that one imports."""
    files, out = [PIECES[name][0].__module__], hashlib.md5()
    for file in files:
        with open(os.path.join(HERE, file + ".py"), encoding="utf-8") as f:
            text = f.read()
        out.update(text.encode())
        files += [found for found in re.findall(r"^(?:from|import) (gear3d\w*|wings3d\w*|legendy_armor_kit)", text, re.M) if found not in files]
    return out.hexdigest()[:12]


@functools.lru_cache(maxsize=None)
def baked(name):
    """A finished drawing. It takes seconds, so it is kept in build/gear3d until its drawing changes."""
    path = os.path.join(BAKED, f"{name}-{_sources(name)}.pickle")
    if os.path.exists(path):
        with open(path, "rb") as f:
            return pickle.load(f)
    draw, place = PIECES[name]
    out = Baked(draw(), [Box(None, at, size, np.eye(3)) for at, size in BARE[place]])
    os.makedirs(BAKED, exist_ok=True)
    for old in glob.glob(os.path.join(BAKED, f"{name}-*.pickle")):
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
