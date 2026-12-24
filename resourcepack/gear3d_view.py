"""Pictures of worn 3D cosmetics on a player, lit like in the game (see gear3d.py). Only for looking at the drawings:
nothing here goes into the pack."""

import math

import numpy as np
from PIL import Image

import render3d
from gear3d_kit import rgb, straight, turned

# Where the zero of a place is on the figure, in pixels of the skin over the ground; the left limbs are mirror images.
PLACES = {"head": (0, 24, 0), "body": (0, 0, 0), "arm": (5, 22, 0), "leg": (2, 0, 0), "cape": (0, 24.6, 3), "pack": (0, 24, 2),
          "ornament": (0, 40, 0), "pet": (13, 0, 4)}
FLIP = np.diag([-1.0, 1.0, 1.0])

HAIR, SKIN, SHIRT, TROUSERS = "#4a3222", "#d8a684", "#3f4660", "#2c3040"


def daylight(normal):
    """How the game lights an entity: two suns and some light from everywhere, for six directions of the model."""
    n = straight(normal)
    total = sum(max(0.0, float(n @ np.array(sun)) / math.sqrt(1.53)) for sun in ((0.2, 1, -0.7), (-0.2, 1, 0.7)))
    return min(1.0, 0.4 + 0.6 * total)


def _face():
    """A plain face of our own: hair over the brow, blue eyes, a short beard."""
    rows = ("hhhhhhhh", "hhhhhhhh", "hhhsshhh", "hssssssh", "swisisiw", "sssnnsss", "hbbmmbbh", "hhbbbbhh")
    colors = {"h": HAIR, "s": SKIN, "w": "#f4f4f4", "i": "#2f6fae", "n": "#c4906e", "m": "#9a5a48", "b": "#5c402c"}
    rows = tuple(r.replace("swisisiw", "swissiws") for r in rows)
    return np.array([[(*rgb(colors[c]), 255) for c in row] for row in rows], np.uint8)


def _flat(color, w=8, h=8, seed=1, wild=6):
    rng = np.random.default_rng(seed)
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = np.clip(np.array(rgb(color)) + rng.integers(-wild, wild + 1, (h, w, 1)), 0, 255)
    out[..., 3] = 255
    return out


def player():
    """The faces of the player's own body."""
    hair, skin = _flat(HAIR, seed=2), _flat(SKIN, seed=3)
    side = skin.copy()
    side[:3] = hair[:3]
    side[3:5, 4:] = hair[3:5, 4:]
    for name, picture in (("face", _face()), ("hair", hair), ("skin", skin), ("east", side), ("west", side[:, ::-1]),
                          ("shirt", _flat(SHIRT, seed=4)), ("legs", _flat(TROUSERS, seed=5))):
        render3d._textures["gear3d:" + name] = picture
    every = render3d.FACES
    head = {"north": "face", "south": "hair", "east": "east", "west": "west", "up": "hair", "down": "skin"}
    boxes = [((-4, 24, -4), (4, 32, 4), head)]
    for low, high, name in (((-4, 12, -2), (4, 24, 2), "shirt"), ((4, 16, -2), (8, 24, 2), "shirt"), ((-8, 16, -2), (-4, 24, 2), "shirt"),
                            ((4, 12, -2), (8, 16, 2), "skin"), ((-8, 12, -2), (-4, 16, 2), "skin"),
                            ((0, 0, -2), (4, 12, 2), "legs"), ((-4, 0, -2), (0, 12, 2), "legs")):
        boxes.append((low, high, dict.fromkeys(every, name)))
    elements = [{"from": low, "to": high, "faces": {s: {"texture": "gear3d:" + t} for s, t in look.items()}} for low, high, look in boxes]
    return render3d.faces_of({"elements": elements})


def worn(baked, place, name, left=False, frame=0, move=(0, 0, 0), turn=None, about=(0, 0, 0)):
    """The faces of a baked piece on the figure. left: the mirror image, on the other arm or leg."""
    refs = f"gear3d:{name}/a", f"gear3d:{name}/b{frame}"
    if baked.still:
        render3d._textures[refs[0]] = np.asarray(baked.still)
    if baked.live:
        render3d._textures[refs[1]] = np.asarray(baked.live[frame % len(baked.live)])
    middle, size = baked.fit()
    out = []
    base = np.array(PLACES[place], float) + move
    for corners, normal, ref, uv, glowing in render3d.faces_of(baked.model(*refs, (middle, size)), glow_from=99):
        corners = [(c - 8) / size + middle for c in corners]
        if left:
            corners, normal = [c * (-1, 1, 1) for c in corners], normal * (-1, 1, 1)
        if turn is not None:
            corners, normal = [turn @ (c - about) + about for c in corners], turn @ normal
        spot = base * (-1, 1, 1) if left else base
        out.append(([c + spot for c in corners], normal, ref, uv, glowing))
    return out


def view(faces, size=640, yaw=180, pitch=8, middle=(0, 17, 0), reach=22):
    """The figure seen from outside; yaw 180 is its face, 0 its back."""
    spot = render3d.rotation("x", pitch) @ render3d.rotation("y", yaw) @ np.array(middle, float)
    fit = np.array((spot[0] - reach, spot[1] - reach, 0)), np.array((spot[0] + reach, spot[1] + reach, 0))
    return render3d.render(faces, size, yaw, pitch, 0.0, 2, fit, shade=daylight)[0]


def board(faces, angles, size=520, back=(116, 142, 178), **more):
    """Several views of the same figure in a row."""
    out = Image.new("RGBA", (size * len(angles), size), (*back, 255))
    for i, (yaw, pitch) in enumerate(angles):
        out.alpha_composite(view(faces, size, yaw, pitch, **more), (i * size, 0))
    return out


__all__ = ["PLACES", "board", "daylight", "player", "turned", "view", "worn"]
