"""Things worn on the head (kosmetyki, slot GLOWA): hats, hair, ears, masks and little animals
that sit on the head. Our own models.

The plugin shows the model in the player's helmet slot, so the game draws it on the head and turns
it with the head. With the "head" display scale of 1.6 one model unit is exactly one pixel of the
player's skin and the head is the cube from 4 to 12 on every axis: its top is y=12, the face is
the side at z=4 (north) and the eyes are at y 7..8. Everything keeps at least 0.6 away from the
head so it also clears the skin's outer layer.

`build(kit)` writes the models (kit is the generator module). Run this file on its own to draw
a preview picture of all of them on a plain mannequin:  python3 headwear.py out.png
"""

import math
import os
import sys

from PIL import Image, ImageDraw


def mirror(e):
    """The same box on the other side of the head (x flipped)."""
    out = dict(e)
    out["from"] = [16 - e["to"][0], e["from"][1], e["from"][2]]
    out["to"] = [16 - e["from"][0], e["to"][1], e["to"][2]]
    if "rotation" in e:
        r = dict(e["rotation"])
        r["origin"] = [16 - r["origin"][0], r["origin"][1], r["origin"][2]]
        if r["axis"] != "x":
            r["angle"] = -r["angle"]
        out["rotation"] = r
    return out


def both(e):
    return [e, mirror(e)]


def textures(kit):
    n = kit.noise_texture
    return {
        "red": n("#d83a3a", "#a82424", 201, light="#f06a5a"),
        "red_dark": n("#8e1a1a", "#6a1010", 202),
        "white": n("#f4f4f4", "#d4d8de", 203, light="#ffffff"),
        "black": n("#1c1c22", "#0e0e12", 204, light="#30303a"),
        "knit": n("#3a8ae0", "#2a6ab8", 205, light="#6ab0f4"),
        "purple": n("#6a2ab0", "#4a1a88", 206, light="#8a48d0"),
        "gold": n("#f0b82a", "#c08a18", 207, light="#ffe066"),
        "star": n("#fff6c0", "#ffe066", 208),
        "hair": n("#4a2c18", "#32200e", 209, light="#6a4024"),
        "pink": n("#ff9ac0", "#e870a0", 210, light="#ffc8dc"),
        "grey": n("#8a8a94", "#6a6a74", 211, light="#a8a8b2"),
        "fox": n("#f08a2a", "#c86818", 212, light="#ffae50"),
        "lens": n("#14141c", "#08080c", 213, light="#2a2a40"),
        "cat": n("#f0a040", "#c87820", 230, light="#ffc070"),
        "dog": n("#9a6a3a", "#70481e", 231, light="#b88a54"),
        "dog_dark": n("#5a3818", "#40240c", 232),
        "cream": n("#f4e4c4", "#dcc8a0", 233, light="#fff4dc"),
        "pig": n("#f4a0b0", "#dc8094", 234, light="#ffc0cc"),
        "pig_dark": n("#d87088", "#b85870", 235),
        "bird": n("#3aa0f0", "#2278c8", 236, light="#70c4ff"),
        "yellow": n("#ffd84a", "#e0b020", 237, light="#fff08a"),
        "orange": n("#ff8a1f", "#d86a08", 238),
        "green": n("#5ae06a", "#30b040", 239),
        "tan": n("#b8834a", "#946430", 240, light="#d4a268"),
        "tan_dark": n("#6a4420", "#4e3014", 241),
        "dragon": n("#3aa84a", "#288a38", 242, light="#62cc6a"),
        "dragon_belly": n("#c8e88a", "#a8cc6a", 243),
        "panda": n("#f8f4ec", "#dcd6c8", 244, light="#ffffff"),
        "cat_grey": n("#8a8e9c", "#6c707e", 245, light="#a8acba"),
        "steel": n("#3a3e4c", "#262a36", 246, light="#565a6a"),
        "bone": n("#f4f0e4", "#d8d2c0", 247),
        "c0": n("#ff4d4d", "#d83030", 220), "c1": n("#ffa64d", "#e08830", 221),
        "c2": n("#fff04d", "#e0cc30", 222), "c3": n("#5cff5c", "#38d838", 223),
        "c4": n("#4dc3ff", "#30a0e0", 224), "c5": n("#b44dff", "#9030e0", 225),
    }


def models(kit):
    """name -> elements; names follow the Cosmetic enum (glowa_*)."""
    el = kit.element
    rot = kit.rot
    wr = kit.with_rotation

    cap = [
        el([3.4, 10.2, 3.4], [12.6, 12.9, 12.6], "#red"),
        el([4.2, 12.9, 4.2], [11.8, 13.7, 11.8], "#red"),
        el([7.3, 13.7, 7.3], [8.7, 14.1, 8.7], "#white"),
        el([3.8, 10.2, 0.4], [12.2, 10.9, 3.4], "#red_dark"),       # the peak
        el([6.4, 10.9, 3.15], [9.6, 12.5, 3.4], "#white"),          # a patch on the front
    ]
    winter = [
        el([3.3, 10.4, 3.3], [12.7, 13.2, 12.7], "#knit"),
        el([3.1, 9.4, 3.1], [12.9, 10.9, 12.9], "#white"),          # the turned-up edge
        el([4.4, 13.2, 4.4], [11.6, 14.2, 11.6], "#knit"),
        el([5.6, 14.2, 5.6], [10.4, 14.9, 10.4], "#knit"),
        el([6.4, 14.9, 6.4], [9.6, 17.6, 9.6], "#white"),           # the pompom
        el([6, 15.4, 6.9], [10, 17.1, 9.1], "#white"),
        el([6.9, 15.4, 6], [9.1, 17.1, 10], "#white"),
    ]
    top_hat = [
        el([1.8, 11.6, 1.8], [14.2, 12.3, 14.2], "#black"),
        el([4, 12.3, 4], [12, 18.6, 12], "#black"),
        el([3.8, 12.3, 3.8], [12.2, 13.6, 12.2], "#red"),
        el([3.7, 18.6, 3.7], [12.3, 19.1, 12.3], "#black"),
    ]
    wizard = [
        el([0.8, 11.5, 0.8], [15.2, 12.2, 15.2], "#purple"),
        el([3.9, 12.2, 3.9], [12.1, 14.4, 12.1], "#purple"),
        el([3.6, 12.2, 3.6], [12.4, 13.2, 12.4], "#gold"),          # the band
        el([7, 12.1, 3.3], [9, 13.3, 3.6], "#star", light=15),      # a glowing buckle
        el([4.9, 14.4, 5], [11.1, 16.6, 11.2], "#purple"),
        el([5.9, 16.6, 6.2], [10.1, 18.6, 10.6], "#purple"),
        el([6.7, 18.6, 7.4], [9.3, 20.2, 10.4], "#purple"),
        el([7.2, 20.2, 8.6], [8.8, 21.3, 11.2], "#purple"),         # the tip leans back
        el([7.5, 20.4, 11.2], [8.5, 21.1, 12.4], "#star", light=15),
    ]
    heights = [14.6, 16.2, 17, 17, 16.2, 14.8]
    mohawk = [el([7.1, 12, 3.4 + i * 1.5], [8.9, heights[i], 4.9 + i * 1.5], f"#c{i}") for i in range(6)]
    mohawk.append(el([7.1, 8.5, 12.4], [8.9, 13.6, 13.2], "#c5"))   # runs down the back of the head
    afro = [
        el([2.4, 10.7, 2.6], [13.6, 15.4, 6], "#hair"),             # over the forehead
        el([2.4, 8.6, 6], [13.6, 15.4, 13.6], "#hair"),
        el([3.4, 15.4, 3.6], [12.6, 16.8, 12.6], "#hair"),
        el([4.8, 16.8, 5], [11.2, 17.6, 11.2], "#hair"),
        el([1.6, 10.2, 5], [14.4, 14.4, 12.6], "#hair"),            # wider at the sides
        el([3.4, 9.6, 13.6], [12.6, 14.6, 14.4], "#hair"),
        el([3.2, 6.6, 11], [12.8, 8.6, 13.4], "#hair"),             # down the neck
    ]
    band = el([3.4, 12, 7.4], [12.6, 12.6, 8.6], "#black")
    cat = [band, *both(el([3.9, 12.4, 7.2], [7.1, 14, 8.8], "#grey")),
           *both(el([4.5, 14, 7.3], [6.5, 15, 8.7], "#grey")),
           *both(el([5, 15, 7.4], [6, 15.8, 8.6], "#grey")),
           *both(el([4.7, 12.8, 6.95], [6.3, 14.4, 7.2], "#pink"))]
    ear = wr(el([4.5, 12.3, 7.3], [6.7, 18.4, 8.7], "#white"), rot(22.5, "z", (5.6, 12.3, 8)))
    inner = wr(el([5.05, 13.2, 7.05], [6.15, 17.6, 7.3], "#pink"), rot(22.5, "z", (5.6, 12.3, 8)))
    bunny = [band, *both(ear), *both(inner)]
    glasses = [
        *both(el([4.2, 6.5, 3], [7.5, 8.7, 3.45], "#lens")),
        el([7.5, 7.7, 3.1], [8.5, 8.3, 3.45], "#black"),            # the bridge
        *both(el([3.2, 7.7, 3.2], [3.7, 8.3, 8.6], "#black")),      # the arms
        *both(el([3.2, 7.7, 3], [4.2, 8.3, 3.45], "#black")),
        el([4.6, 7.9, 2.95], [5.5, 8.4, 3], "#white"),              # a glint
    ]
    fox = [
        el([3.9, 5.4, 2.9], [12.1, 10.8, 3.45], "#fox"),
        *both(el([3.9, 5.4, 2.8], [6.2, 7, 2.9], "#white")),        # white cheeks
        el([6.7, 5.4, 2], [9.3, 7.2, 2.9], "#white"),               # the snout
        el([7.4, 6.5, 1.7], [8.6, 7.2, 2], "#black"),
        *both(el([4.8, 7.8, 2.8], [6.8, 8.4, 2.9], "#black")),      # eye slits
        *both(el([3.9, 10.8, 2.9], [6.5, 12.6, 3.45], "#fox")),     # ears
        *both(el([4.4, 12.6, 2.9], [6, 13.6, 3.45], "#fox")),
        *both(el([4.7, 11, 2.8], [5.8, 12.4, 2.9], "#black")),
        *both(el([3.2, 7.6, 3.3], [3.5, 8.4, 12.7], "#red_dark")),  # the string around the head
        el([3.2, 7.6, 12.5], [12.8, 8.4, 12.8], "#red_dark"),
    ]
    # Little animals that sit on top of the head and look where the player looks.
    kitten = [
        el([5, 12.6, 5.6], [11, 15.4, 11.6], "#cat"),               # lying body
        el([5.6, 14.6, 3], [10.4, 18.4, 6.6], "#cat"),              # head
        *both(el([5.8, 18.4, 4.2], [7.2, 19.6, 5.6], "#cat")),      # ears
        *both(el([6.1, 18.4, 4.15], [6.9, 19.1, 4.2], "#pink")),
        *both(el([6.2, 16.6, 2.95], [7.2, 17.5, 3], "#green")),     # eyes
        el([7.6, 16, 2.9], [8.4, 16.4, 3], "#pink"),
        el([6.6, 14.6, 2.9], [9.4, 15.9, 3], "#cream"),             # white chin
        *both(el([5.7, 12.6, 4], [7.1, 13.5, 5.6], "#cream")),      # front paws
        el([11, 12.6, 6.2], [12.2, 13.7, 12.4], "#cat"),            # tail curled along the side
        el([11, 12.6, 5.2], [12.2, 13.7, 6.2], "#cream"),
    ]
    puppy = [
        el([5.2, 12.6, 6], [10.8, 16, 11.6], "#dog"),               # sitting body
        el([5.4, 15.2, 3], [10.6, 19, 6.8], "#dog"),
        el([6.8, 15.4, 1.8], [9.2, 17, 3], "#cream"),               # muzzle
        el([7.5, 16.5, 1.55], [8.5, 17.05, 1.8], "#black"),
        el([7.6, 14.9, 1.9], [8.4, 15.4, 2.8], "#pink"),            # tongue
        *both(el([4.5, 15.6, 3.8], [5.4, 18.8, 6.2], "#dog_dark")),  # floppy ears
        *both(el([6.1, 17.4, 2.95], [7, 18.2, 3], "#black")),
        el([8.9, 17.2, 2.9], [10.6, 18.8, 3], "#dog_dark"),         # a patch over one eye
        *both(el([5.6, 12.6, 4.6], [7, 13.6, 6], "#cream")),
        wr(el([7.4, 14, 11.6], [8.6, 17.4, 12.6], "#dog_dark"), rot(-22.5, "x", (8, 14, 11.6))),  # tail up
    ]
    piglet = [
        el([4.8, 12.6, 5.2], [11.2, 16.6, 12], "#pig"),
        el([5.2, 13.4, 2.6], [10.8, 18, 5.6], "#pig"),
        el([6.6, 14.4, 1.7], [9.4, 16.3, 2.6], "#pig_dark"),        # snout
        *both(el([7, 15, 1.65], [7.6, 15.8, 1.7], "#black")),
        *both(el([5.2, 18, 3.2], [6.8, 19, 4.8], "#pig_dark")),     # ears
        *both(el([5.9, 16.6, 2.55], [6.8, 17.4, 2.6], "#black")),
        *both(el([4.9, 12.6, 5.4], [6.3, 13.4, 6.8], "#pig_dark")),  # trotters
        el([7.5, 15.2, 12], [8.5, 16.2, 12.8], "#pig_dark"),        # curly tail
        el([8.1, 16, 12.5], [8.9, 16.9, 13.2], "#pig_dark"),
    ]
    bird = [
        *both(el([6.7, 12.6, 7.6], [7.3, 13.8, 8.2], "#orange")),   # legs
        el([6, 13.6, 6], [10, 17, 10.6], "#bird"),
        el([6.6, 13.5, 5.6], [9.4, 15.6, 6.4], "#yellow"),          # belly
        el([6.4, 16.2, 4.4], [9.6, 19.4, 7.6], "#bird"),
        el([7.4, 17.1, 3.3], [8.6, 17.9, 4.4], "#orange"),          # beak
        *both(el([6.35, 17.8, 5], [6.4, 18.6, 5.8], "#black")),     # eyes on the sides
        *both(el([5.4, 14.2, 6.6], [6, 16.6, 10.2], "#bird")),      # folded wings
        el([7, 14.6, 10.6], [9, 15.4, 12.8], "#bird"),              # tail
        el([7.5, 19.4, 5.2], [8.5, 20.3, 6.8], "#yellow"),          # crest
    ]
    def recolour(parts, **swap):
        out = []
        for part in parts:
            part = dict(part, faces={k: dict(f, texture="#" + swap.get(f["texture"][1:], f["texture"][1:]))
                                     for k, f in part["faces"].items()})
            out.append(part)
        return out

    black_cap = recolour(cap, red="black", red_dark="steel", white="c4")
    white_cap = recolour(cap, red="white", red_dark="grey", white="c0")

    def hood(cloth, lining):
        """Covers the top, the sides and the back of the head; the face stays open."""
        return [
            el([3.3, 12, 3.3], [12.7, 13, 12.9], cloth),
            el([3.3, 3.4, 12], [12.7, 12, 12.9], cloth),              # the back
            *both(el([3.3, 3.4, 4.6], [4, 12, 12], cloth)),           # the sides
            el([3.3, 10.8, 3.3], [12.7, 12, 4], lining),              # the rim over the forehead
            *both(el([3.3, 3.4, 3.3], [4.5, 10.8, 4.6], lining)),     # and beside the cheeks
            *both(el([4.5, 3.4, 3.5], [5.6, 4.4, 4.2], cloth)),       # the ties under the chin
        ]

    cat_hood = hood("#cat_grey", "#white") + [
        *both(el([3.8, 13, 6.4], [6.6, 14.6, 8.4], "#cat_grey")), *both(el([4.3, 14.6, 6.6], [6.1, 15.8, 8.2], "#cat_grey")),
        *both(el([4.5, 13.2, 6.2], [5.9, 15, 6.4], "#pink")),
        *both(el([4.9, 11.2, 3.1], [6.3, 11.8, 3.3], "#black")),      # sleepy eyes on the rim
        el([7.5, 11, 3.1], [8.5, 11.5, 3.3], "#pink"),
    ]
    panda_hood = hood("#panda", "#panda") + [
        *both(el([3.4, 12.6, 6], [6.4, 15.2, 8.6], "#black")),        # round ears
        *both(el([4.6, 10.9, 3.1], [6.6, 11.9, 3.3], "#black")),      # eye patches
        *both(el([5.3, 11.2, 3], [5.9, 11.7, 3.15], "#white")),
        el([7.4, 10.9, 3.1], [8.6, 11.5, 3.3], "#black"),
    ]
    dragon_hood = hood("#dragon", "#dragon_belly") + [
        *both(el([4.6, 13, 8], [5.8, 15.4, 9.2], "#yellow")), *both(el([4.2, 15, 9], [5.2, 16.8, 10], "#yellow")),  # horns
        *[el([7.4, 13, 4.4 + 2 * i], [8.6, 14.4 - 0.2 * i, 5.8 + 2 * i], "#orange") for i in range(4)],      # the crest
        el([7.4, 5 + 0, 12.9], [8.6, 11.6, 13.7], "#orange"),
        *both(el([4.8, 11, 3.1], [6.2, 11.8, 3.3], "#yellow", light=12)),
        *both(el([5.3, 11, 3], [5.7, 11.8, 3.15], "#black")),
        *both(el([5, 10.2, 3.2], [5.8, 10.8, 3.6], "#bone")),          # teeth over the forehead
        *both(el([6.6, 10.2, 3.2], [7.4, 10.8, 3.6], "#bone")),
    ]
    cowboy = [
        el([0.6, 11.6, 1.2], [15.4, 12.2, 14.8], "#tan"),              # the brim
        *both(el([0.2, 12.2, 2.4], [1.6, 13.2, 13.6], "#tan")),        # turned up at the sides
        el([4, 12.2, 4], [12, 15.4, 12], "#tan"),
        *both(el([4.4, 15.4, 4.4], [7.2, 16.2, 11.6], "#tan")),        # the dent on top
        el([3.8, 12.2, 3.8], [12.2, 13.2, 12.2], "#tan_dark"),         # the band
        el([7.2, 12.1, 3.5], [8.8, 13.3, 3.8], "#gold"),
    ]
    pirate = [
        el([2.6, 11.4, 2.6], [13.4, 12.2, 13.4], "#black"),
        el([3.4, 12.2, 4.4], [12.6, 14.6, 12.4], "#black"),
        el([2.2, 12.2, 2.4], [13.8, 15.6, 3.4], "#black"),             # the front turned up
        el([4.4, 15.6, 2.4], [11.6, 16.6, 3.4], "#black"),
        *both(el([2.2, 12.2, 3.4], [3.2, 14.6, 12.6], "#black")),
        el([2.2, 12.2, 2.2], [13.8, 12.8, 2.4], "#gold"),              # gold trim
        el([6.9, 13.3, 2.15], [9.1, 15.1, 2.4], "#bone"),              # the skull
        el([7.3, 12.9, 2.15], [8.7, 13.3, 2.4], "#bone"),
        *both(el([7.2, 14, 2.05], [7.8, 14.6, 2.2], "#black")),
        el([5.6, 13.1, 2.2], [10.4, 13.5, 2.35], "#bone"),             # crossed bones, simply
        el([12.4, 14.6, 5], [13.2, 18.4, 6.2], "#red"),                # a feather
        el([12.4, 18.4, 5.6], [13.2, 19.4, 7.4], "#red"),
    ]
    headphones = [
        el([3.6, 12.2, 7], [12.4, 13, 9], "#steel"),                   # the band over the head
        el([4.6, 13, 7.2], [11.4, 13.4, 8.8], "#black"),
        *both(el([3.1, 9.4, 7], [3.9, 13, 9], "#steel")),
        *both(el([2.5, 5.6, 5.6], [4, 10, 10.4], "#black")),           # the cups
        *both(el([2.1, 6.2, 6.2], [2.5, 9.4, 9.8], "#steel")),
        *both(el([2, 6.8, 6.8], [2.2, 8.8, 9.2], "#c4", light=15)),    # glowing rings, coloured in turn
        *both(el([2.3, 5.9, 5.9], [2.6, 6.3, 10.1], "#c5", light=15)),
        *both(el([2.3, 9.3, 5.9], [2.6, 9.7, 10.1], "#c0", light=15)),
        *both(el([2.3, 6.3, 5.9], [2.6, 9.3, 6.3], "#c3", light=15)),
        *both(el([2.3, 6.3, 9.7], [2.6, 9.3, 10.1], "#c1", light=15)),
        el([3.2, 5, 4], [3.8, 5.6, 5.8], "#steel"),                    # the microphone
        el([3.4, 4.6, 3.4], [4.4, 5.4, 4.2], "#c4", light=15),
    ]
    # The animals sit down into the hair: a few pixels lower than the top of the head.
    for animal, drop in ((kitten, 1.5), (puppy, 1.5), (piglet, 1.5), (bird, 2.0)):
        for part in animal:
            part["from"][1] = round(part["from"][1] - drop, 3)
            part["to"][1] = round(part["to"][1] - drop, 3)
            if "rotation" in part:
                part["rotation"]["origin"][1] = round(part["rotation"]["origin"][1] - drop, 3)
    return {
        "glowa_kotek": kitten, "glowa_piesek": puppy, "glowa_swinka": piglet, "glowa_ptaszek": bird,
        "glowa_czapka": cap, "glowa_zimowa": winter, "glowa_cylinder": top_hat, "glowa_czarodziej": wizard,
        "glowa_irokez": mohawk, "glowa_afro": afro, "glowa_kocie_uszy": cat, "glowa_krolicze_uszy": bunny,
        "glowa_okulary": glasses, "glowa_maska_lisa": fox,
        "glowa_czapka_czarna": black_cap, "glowa_czapka_biala": white_cap, "glowa_kaptur_kotka": cat_hood,
        "glowa_kaptur_pandy": panda_hood, "glowa_kaptur_smoka": dragon_hood, "glowa_kowboj": cowboy,
        "glowa_pirat": pirate, "glowa_sluchawki": headphones,
    }


def used(elements):
    keys = []
    for e in elements:
        for face in e["faces"].values():
            key = face["texture"][1:]
            if key not in keys:
                keys.append(key)
    return keys


def bounds(elements):
    lo = [min(e["from"][i] for e in elements) for i in range(3)]
    hi = [max(e["to"][i] for e in elements) for i in range(3)]
    return lo, hi


GUI_ROTATION = (25, 145, 0)


def display(elements):
    """On the head in skin pixels; in menus the model alone, turned to show its front, centred."""
    lo, hi = bounds(elements)
    centre = [(lo[i] + hi[i]) / 2 - 8 for i in range(3)]
    scale = min(1.0, 13 / max(hi[i] - lo[i] for i in range(3)))
    rx, ry = (math.radians(a) for a in GUI_ROTATION[:2])
    x, y, z = centre
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    y = y * math.cos(rx) - z * math.sin(rx)
    return {
        "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.6, 1.6, 1.6]},
        "gui": {"rotation": list(GUI_ROTATION), "translation": [round(-x * scale, 2), round(-y * scale, 2), 0],
                "scale": [round(scale, 3)] * 3},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    }


def build(kit):
    import gear3d
    tex = textures(kit)
    for name, elements in models(kit).items():
        if name in gear3d.PIECES:
            continue
        kit.pet_model(name, {k: tex[k] for k in used(elements)}, elements, display=display(elements))


# ---- preview: a small renderer for box models, seen from the front and a bit from the side ----

def corners(e):
    f, t = e["from"], e["to"]
    pts = [[(f, t)[i][0], (f, t)[j][1], (f, t)[k][2]] for i in (0, 1) for j in (0, 1) for k in (0, 1)]
    r = e.get("rotation")
    if r:
        a = math.radians(r["angle"])
        c, s = math.cos(a), math.sin(a)
        o = r["origin"]
        out = []
        for p in pts:
            x, y, z = (p[i] - o[i] for i in range(3))
            if r["axis"] == "x":
                y, z = y * c - z * s, y * s + z * c
            elif r["axis"] == "y":
                x, z = x * c + z * s, -x * s + z * c
            else:
                x, y = x * c - y * s, x * s + y * c
            out.append([x + o[0], y + o[1], z + o[2]])
        pts = out
    return pts


# Corner indices (i*4 + j*2 + k) of each face, and how bright it is.
FACES = {"west": ((0, 1, 3, 2), 0.74), "east": ((4, 5, 7, 6), 0.74), "down": ((0, 1, 5, 4), 0.5),
         "up": ((2, 3, 7, 6), 1.0), "north": ((0, 2, 6, 4), 0.88), "south": ((1, 3, 7, 5), 0.6)}


def render(elements, colors, unit=14, yaw=28, pitch=18):
    """Draws box elements with a depth buffer; colors maps "#key" to rgb. The viewer stands in
    front of the face (north), a bit to the side and above."""
    import numpy as np

    cy, sy, cp, sp = (f(math.radians(a)) for a in (yaw, pitch) for f in (math.cos, math.sin))

    def project(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        x, z = x * cy - z * sy, x * sy + z * cy
        y, z = y * cp + z * sp, -y * sp + z * cp
        return (-x * unit, -y * unit, z)

    quads = []
    for e in elements:
        pts = [project(p) for p in corners(e)]
        for face, (idx, light) in FACES.items():
            if face in e["faces"]:
                color = colors[e["faces"][face]["texture"]]
                light = 1.0 if e.get("light_emission") else light
                quads.append(([pts[i] for i in idx], [min(255, round(c * light)) for c in color]))
    xs = [q[0] for quad, _ in quads for q in quad]
    ys = [q[1] for quad, _ in quads for q in quad]
    ox, oy = min(xs) - 2, min(ys) - 2
    w, h = int(max(xs) - ox) + 3, int(max(ys) - oy) + 3
    rgba = np.zeros((h, w, 4), dtype=np.uint8)
    depth = np.full((h, w), np.inf, dtype=np.float32)
    for quad, color in quads:
        for tri in ((quad[0], quad[1], quad[2]), (quad[0], quad[2], quad[3])):
            (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = [(p[0] - ox, p[1] - oy, p[2]) for p in tri]
            area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
            if abs(area) < 1e-6:
                continue
            left, right = max(0, int(min(x0, x1, x2))), min(w, int(max(x0, x1, x2)) + 2)
            top, bottom = max(0, int(min(y0, y1, y2))), min(h, int(max(y0, y1, y2)) + 2)
            gx, gy = np.meshgrid(np.arange(left, right) + 0.5, np.arange(top, bottom) + 0.5)
            b1 = ((gx - x0) * (y2 - y0) - (x2 - x0) * (gy - y0)) / area
            b2 = ((x1 - x0) * (gy - y0) - (gx - x0) * (y1 - y0)) / area
            b0 = 1 - b1 - b2
            z = b0 * z0 + b1 * z1 + b2 * z2
            region = depth[top:bottom, left:right]
            hit = (b0 >= -0.01) & (b1 >= -0.01) & (b2 >= -0.01) & (z < region - 0.01)
            region[hit] = z[hit]
            rgba[top:bottom, left:right][hit] = color + [255]
    return Image.fromarray(rgba, "RGBA")


def mannequin(kit):
    """A plain grey figure down to the chest, in the same coordinates as the headwear."""
    el = kit.element
    return [el([4, 4, 4], [12, 12, 12], "#skin"), el([4, -3, 6], [12, 4, 10], "#shirt"),
            el([0, -3, 6], [4, 4, 10], "#skin2"), el([12, -3, 6], [16, 4, 10], "#skin2"),
            el([5, 7, 3.9], [7, 8, 4], "#eye"), el([9, 7, 3.9], [11, 8, 4], "#eye")]


def preview(kit, path):
    tex = textures(kit)
    colors = {"#" + k: tuple(round(sum(p[i] for p in image.convert("RGB").getdata()) / 256) for i in range(3))
              for k, image in tex.items()}
    colors.update({"#skin": (150, 152, 160), "#skin2": (134, 136, 144), "#shirt": (96, 100, 112), "#eye": (40, 42, 50)})
    names = {"glowa_kotek": "Kotek", "glowa_piesek": "Piesek", "glowa_swinka": "Świnka", "glowa_ptaszek": "Ptaszek",
             "glowa_czapka": "Czapka z daszkiem", "glowa_zimowa": "Zimowa czapka", "glowa_cylinder": "Cylinder",
             "glowa_czarodziej": "Kapelusz czarodzieja", "glowa_irokez": "Tęczowy irokez", "glowa_afro": "Wielkie afro",
             "glowa_kocie_uszy": "Kocie uszy", "glowa_krolicze_uszy": "Królicze uszy",
             "glowa_okulary": "Ciemne okulary", "glowa_maska_lisa": "Maska lisa"}
    all_models = models(kit)
    cell_w, cell_h, cols = 300, 440, 5
    rows = (len(all_models) + cols - 1) // cols
    sheet = Image.new("RGBA", (cell_w * cols, cell_h * rows), (24, 26, 34, 255))
    d = ImageDraw.Draw(sheet)
    for i, (name, elements) in enumerate(all_models.items()):
        pic = render(mannequin(kit) + elements, colors)
        x, y = (i % cols) * cell_w, (i // cols) * cell_h
        d.rounded_rectangle((x + 8, y + 8, x + cell_w - 8, y + cell_h - 8), radius=14, fill=(36, 39, 50, 255))
        sheet.alpha_composite(pic, (x + (cell_w - pic.width) // 2, y + cell_h - 62 - pic.height))
        label = names[name]
        f = kit.font(20)
        d.text((x + (cell_w - f.getlength(label)) / 2, y + cell_h - 46), label, font=f, fill=(255, 255, 255, 255))
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    sheet.save(path)


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    preview(generator, sys.argv[1] if len(sys.argv) > 1 else "headwear-preview.png")
