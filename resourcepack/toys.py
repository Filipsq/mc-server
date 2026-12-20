"""Chunky, toy-like 3D models: every pair of gloves and boots, and the animals of the pets that the game
draws itself (so that the shop shows everything in one style). The gloves and boots are also the items'
models in the inventory; on the body the game still draws them as armour layers (wearables.py).

    python3 resourcepack/toys.py board.png     # all of them on one board

The front of every model is -z, like the other pets of ours.
"""
import sys

from PIL import Image

import headwear
import wearables

both = headwear.both


def hexa(c):
    return "#%02x%02x%02x" % tuple(c[:3])


def moved(parts, dx=0, dz=0):
    out = []
    for e in parts:
        e = dict(e)
        e["from"] = [e["from"][0] + dx, e["from"][1], e["from"][2] + dz]
        e["to"] = [e["to"][0] + dx, e["to"][1], e["to"][2] + dz]
        out.append(e)
    return out


def theme_textures(kit, theme, seed):
    base, accent, glow, _, _ = wearables.THEMES[theme]
    n = kit.noise_texture
    return {
        "main": n(hexa(base[3]), hexa(base[2]), seed, light=hexa(accent[0])),
        "dark": n(hexa(base[1]), hexa(base[0]), seed + 1),
        "trim": n(hexa(accent[1]), hexa(accent[0]), seed + 2, light=hexa(accent[2])),
        "shine": n(hexa(accent[2]), hexa(accent[1]), seed + 3, light=hexa(accent[3])),
        "gem": kit.solid(hexa(accent[3]), hexa(accent[2])),
        "glow": kit.solid(hexa(glow), hexa(accent[3])),
    }


def glove(kit):
    """One mitten with its fingers up and the back of the hand to the front; the thumb is at +x."""
    el = kit.element
    parts = [
        el([4.6, 0, 5.2], [11.4, 3.2, 10.8], "#dark"),                 # the cuff
        el([4, 2.8, 4.6], [12, 4.6, 11.4], "#trim"),
        el([4.3, 4.6, 4.9], [11.7, 5.1, 11.1], "#glow", light=15),     # a line of light over the cuff
        el([4, 5.1, 5], [12, 10.6, 11], "#main"),                      # the hand
        el([12, 5.6, 6.6], [14.2, 9.4, 9.6], "#main"),                 # the thumb
        el([12.4, 9.4, 7], [13.8, 10.4, 9.2], "#shine"),
        el([4.8, 7.2, 4.3], [11.2, 10, 5], "#trim"),                   # the plate over the knuckles
        el([6.8, 7.7, 3.9], [9.2, 9.5, 4.3], "#gem", light=15),
        el([7.4, 5.6, 4.6], [8.6, 6.8, 5], "#shine", light=10),
    ]
    for i, top in enumerate((13.6, 14.6, 14.2, 13)):                   # four fingers, each with a bright tip
        x = 4 + 2.02 * i
        parts.append(el([x, 10.6, 5.2], [x + 1.86, top, 10.8], "#main"))
        parts.append(el([x + 0.2, top, 5.6], [x + 1.66, top + 0.7, 10.4], "#shine", light=8))
    return parts


def boot(kit):
    """One boot with its toe to the front."""
    el = kit.element
    return [
        el([4.4, 0, 0.6], [11.6, 1.5, 13.2], "#dark"),                 # the sole
        el([4.2, 1.5, 0.4], [11.8, 2.2, 13.4], "#glow", light=15),     # a glowing line around it
        el([4.8, 2.2, 1], [11.2, 6.2, 13], "#main"),                   # the foot
        el([4.5, 2.2, 0.7], [11.5, 5, 4], "#trim"),                    # the toe cap
        el([5.6, 5, 1.6], [10.4, 5.6, 3.6], "#shine", light=8),
        el([5, 6.2, 6.8], [11, 13, 13], "#main"),                      # the leg
        el([4.4, 12.2, 6.2], [11.6, 14.6, 13.6], "#trim"),             # the cuff
        el([4.7, 14.6, 6.5], [11.3, 15.1, 13.3], "#shine", light=8),
        el([4.7, 7.6, 6.5], [11.3, 9.2, 13.3], "#dark"),               # the strap and its buckle
        el([6.8, 7.3, 6], [9.2, 9.5, 6.5], "#gem", light=15),
        el([7.3, 10, 6.4], [8.7, 11.4, 6.8], "#shine", light=10),
        *both(el([4.1, 3, 8.4], [4.8, 4.6, 11.6], "#shine", light=8)),  # a bright mark on each side
    ]


def extras(kit, theme, is_boot):
    """What only this collection has, after the boards of the 40 premium cosmetics."""
    el = kit.element
    if theme == "ogniste" and is_boot:      # B01: red horns around the cuff, lava in the cracks
        return [
            *both(el([3.8, 13.4, 7], [5.2, 17.4, 8.8], "#trim")), *both(el([3.8, 13.4, 10.6], [5.2, 16.4, 12.4], "#trim")),
            el([6.8, 13.4, 12.8], [9.2, 17, 14.2], "#trim"), el([6.8, 13.4, 5.6], [9.2, 16, 6.8], "#trim"),
            el([5.8, 9.6, 6.7], [6.3, 12.2, 6.8], "#gem", light=15), el([6.3, 10.6, 6.7], [7.4, 11.1, 6.8], "#gem", light=15),
            el([9.4, 6.4, 6.7], [9.9, 9.8, 6.8], "#gem", light=15),
            *both(el([4.7, 3, 5], [4.8, 3.5, 9], "#gem", light=15)), *both(el([4.7, 3.5, 8.5], [4.8, 6, 9], "#gem", light=15)),
            *both(el([4.9, 8, 9], [5, 12, 9.5], "#gem", light=15)), *both(el([4.9, 9.6, 9.5], [5, 10.1, 12], "#gem", light=15)),
            el([5.4, 6.25, 3], [10.6, 6.35, 3.5], "#gem", light=15), el([7.8, 6.25, 3.5], [8.3, 6.35, 6.4], "#gem", light=15),
        ]
    if theme == "ogniste":                  # R01: glowing cracks over the back of the hand and the fingers
        return [
            el([4.6, 6.2, 4.85], [11.4, 6.6, 5], "#gem", light=15), el([5.6, 5.2, 4.85], [6, 7.2, 5], "#gem", light=15),
            el([10, 5.2, 4.85], [10.4, 7.2, 5], "#gem", light=15),
            *[el([4.5 + 2.02 * i, 11.8, 5.05], [5.4 + 2.02 * i, 12.2, 5.2], "#gem", light=15) for i in range(4)],
            *[el([4.85 + 2.02 * i, 10.7, 5.05], [5.15 + 2.02 * i, 13, 5.2], "#gem", light=15) for i in range(4)],
            *both(el([3.9, 6, 6], [4, 6.4, 10], "#gem", light=15)),
        ]
    if theme == "lodowe" and is_boot:       # B02: a crown of ice crystals around the cuff
        shards = []
        for x, z, top in ((4, 6, 18), (6.4, 5.6, 16.4), (9, 5.6, 17.4), (11, 6.4, 16), (3.8, 9.4, 16.8), (11.2, 9.6, 18.4),
                          (4.4, 12.6, 17.2), (7.2, 13, 16), (10.4, 12.6, 17.8)):
            shards.append(el([x - 0.7, 13.6, z - 0.7], [x + 0.7, top - 1, z + 0.7], "#shine", light=8))
            shards.append(el([x - 0.35, top - 1, z - 0.35], [x + 0.35, top, z + 0.35], "#gem", light=15))
        return shards + [*both(el([4.6, 8.6, 9.2], [4.8, 11, 9.8], "#gem", light=15)),
                         *both(el([4.6, 9.5, 8.3], [4.8, 10.1, 10.7], "#gem", light=15)),
                         el([5.4, 2.6, 0.4], [6.6, 4.4, 0.7], "#gem", light=10), el([9.4, 2.6, 0.4], [10.6, 4.4, 0.7], "#gem", light=10)]
    if theme == "lodowe":                   # R02: crystals on the knuckles, the cuff and the side
        shards = []
        for x, top in ((4.9, 16.6), (7, 18.4), (9, 17.4), (11, 15.8)):
            shards.append(el([x - 0.7, 9, 3.6], [x + 0.7, top - 1.2, 4.9], "#shine", light=8))
            shards.append(el([x - 0.35, top - 1.2, 3.9], [x + 0.35, top, 4.6], "#gem", light=15))
        return shards + [el([2.4, 5.4, 6.6], [4, 10.4, 8], "#shine", light=8), el([2.8, 10.4, 6.9], [3.6, 12, 7.7], "#gem", light=15),
                         el([2.6, 3, 9], [4, 7, 10.4], "#shine", light=8),
                         *[el([4.4 + 2.5 * i, 3.2, 4.3], [5.2 + 2.5 * i, 4.2, 4.6], "#gem", light=15) for i in range(3)]]
    return []


def wearable(kit, name, theme, is_boot, seed):
    one = (boot(kit) if is_boot else glove(kit)) + extras(kit, theme, is_boot)
    if is_boot:
        pair = moved(one, dx=-4.4) + moved(one, dx=4.4, dz=2)
    else:
        pair = moved(one, dx=4.8) + moved([headwear.mirror(e) for e in one], dx=-4.8)
    tex = theme_textures(kit, theme, seed)
    kit.pet_model(name, {k: tex[k] for k in headwear.used(pair)}, pair)


# ---- the animals ----

def quad(kit, ears="pointed", tail="thin", snout=True, patches=False):
    """A small four-legged animal with a big head: #main fur, #second for the snout, belly and tips,
    #dark for the legs' ends, the ears' tips and the eyes."""
    el = kit.element
    parts = [
        el([5, 3, 5], [11, 8.4, 13], "#main"),
        el([5.5, 2.6, 5.6], [10.5, 3, 12.4], "#second", faces=("down", "north", "south", "east", "west")),
        el([4.4, 5.6, -0.6], [11.6, 12, 5.6], "#main"),                # the head
        *both(el([5.3, 8.8, -0.8], [6.5, 10.1, -0.6], "#eye")),
        *both(el([5, 0, 5.4], [7, 3, 7.4], "#legs")), *both(el([5, 0, 10.4], [7, 3, 12.4], "#legs")),
    ]
    if snout:
        parts += [el([6.4, 6, -2], [9.6, 8.4, -0.6], "#second"), el([7.4, 7.8, -2.3], [8.6, 8.5, -2], "#eye")]
    if patches:
        parts += both(el([4.9, 8.2, -0.75], [6.9, 10.6, -0.62], "#legs"))
        parts += both(el([5.5, 9, -0.9], [6.3, 9.8, -0.76], "#second"))
    if ears == "pointed":
        parts += both(el([4.6, 12, 2], [6.6, 13.6, 3.6], "#main")) + both(el([5, 13.6, 2.2], [6.2, 14.6, 3.4], "#legs"))
    elif ears == "round":
        parts += both(el([3.8, 11.2, 2], [6.2, 13.6, 3.6], "#legs"))
    elif ears == "long":
        parts += both(el([5, 12, 2.4], [6.6, 16.8, 3.8], "#main")) + both(el([5.4, 12.6, 2.2], [6.2, 16, 2.4], "#second"))
    if tail == "bushy":
        parts += [el([6.4, 4, 13], [9.6, 7.4, 17], "#main"), el([6.8, 4.4, 17], [9.2, 7, 19.2], "#second")]
    elif tail == "thin":
        parts += [el([7.4, 6, 13], [8.6, 7.2, 17], "#main"), el([7.4, 7.2, 15.8], [8.6, 10.4, 17], "#main")]
    elif tail == "stub":
        parts += [el([6.8, 5, 13], [9.2, 7.4, 14.8], "#second")]
    return parts


def fur(kit, main, second, legs, seed, eye="#16161c"):
    n = kit.noise_texture
    return {"main": n(main, wearables_shade(main, 0.86), seed, light=wearables_shade(main, 1.12)),
            "second": n(second, wearables_shade(second, 0.9), seed + 1),
            "legs": n(legs, wearables_shade(legs, 0.8), seed + 2), "eye": kit.solid(eye)}


def wearables_shade(color, by):
    r, g, b = (int(color[i:i + 2], 16) for i in (1, 3, 5))
    return "#%02x%02x%02x" % tuple(max(0, min(255, round(v * by))) for v in (r, g, b))


def animals(kit):
    el, n, solid = kit.element, kit.noise_texture, kit.solid
    out = {
        "pet_kotek": (fur(kit, "#f0a040", "#fff0d8", "#c87820", 600, eye="#2a6a2a"), quad(kit)),
        "pet_lisek": (fur(kit, "#f08a2a", "#fff4e8", "#3a2418", 610), quad(kit, tail="bushy")),
        "pet_wilczek": (fur(kit, "#9aa0ac", "#eef0f4", "#5a6070", 620), quad(kit, tail="bushy")),
        "pet_krolik": (fur(kit, "#f6f2ea", "#ffb8cc", "#e4dccc", 630), quad(kit, ears="long", tail="stub")),
        "pet_panda": (fur(kit, "#f8f4ec", "#f8f4ec", "#1c1c22", 640), quad(kit, ears="round", tail="stub", patches=True)),
    }
    shell = quad(kit, ears="none", tail="thin", snout=True)
    shell += [el([4.4, 4, 4.4], [11.6, 9.6, 13.6], "#legs"), *[el([4.2, 4.2, 5.6 + 2.4 * i], [11.8, 9.9, 6.6 + 2.4 * i], "#second") for i in range(3)]]
    shell += both(el([4.8, 11.4, 2.6], [5.8, 13.4, 3.6], "#main"))
    out["pet_pancernik"] = (fur(kit, "#d8a888", "#f0d0b4", "#a86a4a", 650), shell)

    out["pet_kurczak"] = ({"white": n("#fff6e0", "#f0dcb0", 660, light="#ffffff"), "beak": solid("#ffa820", "#e08010"),
                           "red": solid("#e8302a", "#b81818"), "eye": solid("#16161c")}, [
        el([5.2, 3, 5], [10.8, 8.6, 11.4], "#white"), el([5.8, 8, 2.4], [10.2, 12.8, 6.8], "#white"),
        el([6.8, 9.4, 0.8], [9.2, 10.6, 2.4], "#beak"), el([7.4, 8.2, 1.6], [8.6, 9.4, 2.4], "#red"),
        el([7.4, 12.8, 3], [8.6, 14.2, 5.8], "#red"),
        *both(el([5.6, 10.6, 2.2], [6.4, 11.6, 2.4], "#eye")),
        *both(el([4.4, 4, 6], [5.2, 7.6, 10.2], "#white")),
        el([6.4, 7, 11.4], [9.6, 10.4, 12.8], "#white"),
        *both(el([6.2, 0, 7.4], [7.2, 3, 8.4], "#beak")), *both(el([5.8, 0, 6.2], [7.6, 0.5, 8.4], "#beak")),
    ])
    out["pet_zabka"] = ({"green": n("#5ac83a", "#3aa028", 670, light="#86e060"), "belly": n("#e8f4a0", "#ccdc7a", 671),
                         "white": solid("#ffffff", "#d8e8d8"), "eye": solid("#16161c")}, [
        el([4.4, 1.6, 3.6], [11.6, 6.4, 12], "#green"),
        el([5, 1.2, 4.2], [11, 1.6, 11.4], "#belly", faces=("down", "north", "south", "east", "west")),
        el([5, 2.4, 3.3], [11, 3.6, 3.6], "#belly"), el([5.6, 3.4, 3.2], [10.4, 3.7, 3.5], "#eye"),
        *both(el([4.6, 6.4, 4], [7, 8.6, 6.4], "#green")), *both(el([5, 6.9, 3.7], [6.6, 8.3, 4], "#white")),
        *both(el([5.5, 7.2, 3.5], [6.2, 8, 3.7], "#eye")),
        *both(el([2.6, 0, 8.6], [4.8, 2.8, 13], "#green")), *both(el([3.6, 0, 3], [5.2, 2, 5.4], "#green")),
    ])
    gills = []
    for i, (y, reach) in enumerate(((6.6, 2), (5.2, 2.8), (3.8, 2))):
        gills += both(el([4.4 - reach, y, 2.4 + 0.5 * i], [4.4, y + 0.9, 3.4 + 0.5 * i], "#gill"))
    out["pet_aksolotl"] = ({"pink": n("#ffa8c8", "#f088b0", 680, light="#ffc8dc"), "gill": n("#e85a8a", "#c83a6a", 681),
                            "eye": solid("#16161c")}, [
        el([5.4, 2, 4], [10.6, 6, 13], "#pink"), el([4.4, 2.4, -1], [11.6, 7.6, 4.6], "#pink"),
        el([7.2, 2.4, 13], [8.8, 6.6, 19], "#gill"), el([6, 3.4, -1.2], [10, 3.7, -1], "#eye"),
        *both(el([5, 5, -1.2], [5.9, 5.9, -1], "#eye")),
        *both(el([4, 0.6, 5], [5.4, 2.4, 6.6], "#pink")), *both(el([4, 0.6, 10.4], [5.4, 2.4, 12], "#pink")),
        *gills,
    ])
    out["latajacy_nietoperz"] = ({"fur": n("#5a4638", "#40302a", 690, light="#74604e"), "wing": n("#3a2c28", "#2a1e1c", 691),
                                  "pink": solid("#e89aa8"), "eye": solid("#ffe070", "#ffffff")}, [
        el([6, 4.6, 6], [10, 9.6, 9.6], "#fur"), el([5.4, 9, 5], [10.6, 13.6, 9.4], "#fur"),
        *both(el([5.4, 13.6, 6.4], [7, 16, 7.6], "#fur")), *both(el([5.8, 14, 6.2], [6.6, 15.4, 6.4], "#pink")),
        *both(el([6, 11, 4.8], [7, 12, 5], "#eye", light=12)), el([7.4, 9.8, 4.7], [8.6, 10.5, 5], "#pink"),
        *both(el([0.6, 6.6, 7.4], [6, 11.4, 8], "#wing")), *both(el([-3, 8, 7.4], [0.6, 11, 8], "#wing")),
        *both(el([-4.6, 9.4, 7.4], [-3, 10.8, 8], "#wing")),
        *both(el([6.6, 3.4, 7.2], [7.4, 4.6, 8], "#fur")),
    ])
    out["latajacy_pszczolka"] = ({"yellow": n("#ffcb3a", "#f0a820", 700, light="#ffe470"), "black": n("#2a2218", "#18120c", 701),
                                  "wing": solid("#eaf8ff", "#b8e0f4"), "eye": solid("#16161c", "#3a3a48")}, [
        el([5, 4.6, 3], [11, 10.6, 13], "#yellow"),
        el([4.9, 4.5, 6], [11.1, 10.7, 7.6], "#black"), el([4.9, 4.5, 9.4], [11.1, 10.7, 11], "#black"),
        el([7.4, 6.6, 13], [8.6, 7.8, 14.6], "#black"),
        *both(el([5.4, 7.4, 2.8], [6.8, 9.2, 3], "#eye")),
        *both(el([6, 10.6, 3.4], [6.6, 12.4, 4], "#black")),
        *both(el([1.6, 10.6, 5.6], [7.4, 11.1, 10.6], "#wing", light=6)),
        *both(el([5.4, 3.4, 5], [6.2, 4.6, 5.8], "#black")), *both(el([5.4, 3.4, 9], [6.2, 4.6, 9.8], "#black")),
    ])
    out["latajacy_papuga"] = ({"red": n("#e8362a", "#c0201a", 710, light="#ff6a4a"), "blue": n("#2a7ae8", "#1a56c0", 711, light="#5aa0ff"),
                               "yellow": n("#ffd23a", "#e8a818", 712), "beak": solid("#2a2a30", "#48485a"),
                               "white": solid("#ffffff"), "eye": solid("#16161c")}, [
        el([5.8, 3, 6], [10.2, 10, 10.4], "#red"), el([5.6, 9.4, 4.4], [10.4, 14.2, 9], "#red"),
        el([7, 10.4, 2.8], [9, 12.4, 4.4], "#beak"), el([7.4, 9.6, 3.2], [8.6, 10.4, 4.4], "#beak"),
        *both(el([5.4, 11.4, 5], [5.6, 13, 6.6], "#white")), *both(el([5.3, 11.8, 5.4], [5.45, 12.6, 6.2], "#eye")),
        el([7.2, 14.2, 5.4], [8.8, 15.6, 8.4], "#yellow"),
        *both(el([4.8, 4, 6.4], [5.8, 9.4, 10.2], "#blue")), *both(el([4.6, 4, 7.4], [4.8, 7.4, 9.8], "#yellow")),
        el([6.8, -1.4, 9.6], [9.2, 4, 11.2], "#blue"), el([7.4, -3, 9.8], [8.6, -1.4, 11], "#yellow"),
        *both(el([6.6, 1.6, 7], [7.4, 3, 7.8], "#beak")),
    ])
    out["latajacy_allay"] = ({"blue": n("#5ad4ff", "#34b4f0", 720, light="#a8ecff"), "deep": solid("#1e4a9a", "#143478"),
                              "wing": solid("#d8f8ff", "#a8ecff")}, [
        el([6, 3, 6.6], [10, 8, 9.6], "#blue", light=6), el([5, 8, 5], [11, 13.6, 10], "#blue", light=6),
        *both(el([5.8, 10, 4.8], [6.8, 11.6, 5], "#deep")),
        *both(el([2.2, 5, 9.6], [6, 10.4, 10.1], "#wing", light=15)), *both(el([1, 7, 9.6], [2.2, 9.6, 10.1], "#wing", light=15)),
        *both(el([4.8, 4.6, 7], [6, 7.6, 8.6], "#blue", light=6)),
        el([7.4, 13.6, 7], [8.6, 14.6, 8.2], "#wing", light=15),
    ])
    legs = []
    for i, (x, z, length) in enumerate(((3.6, 3.6, 5), (7.2, 3.6, 3.4), (10.8, 3.6, 4.4), (3.6, 7.2, 3.6), (7.2, 7.2, 5.4),
                                        (10.8, 7.2, 3), (3.6, 10.8, 4.6), (7.2, 10.8, 3.2), (10.8, 10.8, 5))):
        legs.append(el([x, 6 - length, z], [x + 1.6, 6, z + 1.6], "#grey"))
    out["latajacy_ghast"] = ({"white": n("#f6f8ff", "#dfe4f0", 730, light="#ffffff"), "grey": n("#d0d6e4", "#b8c0d0", 731),
                              "eye": solid("#3a4050"), "blush": solid("#ffb0c0")}, [
        el([3, 6, 3], [13, 16, 13], "#white"), *legs,
        *both(el([4.6, 10.6, 2.8], [6.4, 11.4, 3], "#eye")), el([7, 8.2, 2.8], [9, 9.2, 3], "#eye"),
        *both(el([4, 9.2, 2.85], [5.2, 9.9, 3], "#blush")),
    ])
    return out


def build(kit):
    for i, (name, theme, is_boot) in enumerate(wearables.names()):
        wearable(kit, name, theme, is_boot, 800 + 10 * i)
    for name, (textures, elements) in animals(kit).items():
        kit.pet_model(name, {k: textures[k] for k in headwear.used(elements)}, elements)


def names(kit):
    return [name for name, _, _ in wearables.names()] + list(animals(kit))


if __name__ == "__main__":
    import generator
    import render3d
    build(generator)
    all_names = names(generator)
    size, cols = 224, 7
    board = Image.new("RGBA", (cols * size, ((len(all_names) + cols - 1) // cols) * size), (16, 36, 58, 255))
    for i, name in enumerate(all_names):
        board.alpha_composite(render3d.item(name, size=size, yaw=145)[0], ((i % cols) * size, (i // cols) * size))
    board.save(sys.argv[1])
