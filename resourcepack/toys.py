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
        # Shared colours of the collections' details; a model only takes the ones it uses.
        "white": n("#fbf8f2", "#e4dcd0", seed + 4, light="#ffffff"),
        "bone": n("#ece4d4", "#c8bca8", seed + 5),
        "gold": n("#f0c040", "#c08a20", seed + 6, light="#fff0a0"),
        "violet": n("#a050f0", "#6a24b8", seed + 7, light="#d8a8ff"),
        "bolt": kit.solid("#4af0e8", "#c8fff8"),
        "petal": n("#ffd6e4", "#ff8ab4", seed + 8, light="#ffffff"),
        "pollen": kit.solid("#ffe070", "#e8a020"),
        "leaf": n("#4cc040", "#2e8a2a", seed + 9, light="#a8f070"),
        **{f"r{i}": kit.solid(c, wearables_shade(c, 0.8))
           for i, c in enumerate(("#ff4a5a", "#ff9a2a", "#ffd83a", "#3ae07a", "#5ac8ff", "#9a5cff"))},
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


def swung(parts, origin, angle):
    """Turns boxes around the vertical axis through origin, so a wing stands out from the side."""
    for e in parts:
        e["rotation"] = {"origin": list(origin), "axis": "y", "angle": angle, "rescale": False}
    return parts


def star_front(el, cx, cy, face, size, texture, light=15, depth=0.3):
    """A four-pointed star standing out of a face that looks to -z (face = its z)."""
    return [el([cx - size, cy - 0.3, face - depth], [cx + size, cy + 0.3, face], texture, light=light),
            el([cx - 0.3, cy - size, face - depth], [cx + 0.3, cy + size, face], texture, light=light),
            el([cx - 0.65, cy - 0.65, face - depth - 0.15], [cx + 0.65, cy + 0.65, face], texture, light=light)]


def star_side(el, face, cy, cz, size, texture, light=15, depth=0.3):
    """The same on a face that looks to -x (face = its x)."""
    return [el([face - depth, cy - 0.3, cz - size], [face, cy + 0.3, cz + size], texture, light=light),
            el([face - depth, cy - size, cz - 0.3], [face, cy + size, cz + 0.3], texture, light=light),
            el([face - depth - 0.15, cy - 0.65, cz - 0.65], [face, cy + 0.65, cz + 0.65], texture, light=light)]


def flower_side(el, face, cy, cz, petal="#petal"):
    """A blossom of four petals on a face that looks to -x."""
    return [el([face - 0.35, cy - 1.2, cz - 0.5], [face, cy + 1.2, cz + 0.5], petal),
            el([face - 0.35, cy - 0.5, cz - 1.2], [face, cy + 0.5, cz + 1.2], petal),
            el([face - 0.55, cy - 0.35, cz - 0.35], [face, cy + 0.35, cz + 0.35], "#pollen", light=6)]


def flower_front(el, cx, cy, face, petal="#petal", size=1.2):
    """A blossom on a face that looks to -z."""
    return [el([cx - size, cy - 0.5, face - 0.35], [cx + size, cy + 0.5, face], petal, light=4),
            el([cx - 0.5, cy - size, face - 0.35], [cx + 0.5, cy + size, face], petal, light=4),
            el([cx - 0.35, cy - 0.35, face - 0.55], [cx + 0.35, cy + 0.35, face], "#pollen", light=6)]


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
    if theme == "zorzy" and is_boot:        # B03: a glowing violet platform, turquoise straps, a screen on the cuff
        return [el([4.2, -1.4, 0.2], [11.8, 0, 13.6], "#violet", light=12),
                el([4.6, 3.8, 3.4], [11.4, 5.2, 6.2], "#trim"), el([4.6, 8.8, 6.6], [11.4, 10.2, 13.4], "#trim"),
                el([6.2, 12.4, 5.8], [9.8, 14.4, 6.2], "#dark"), el([6.8, 12.9, 5.6], [9.2, 13.9, 5.8], "#violet", light=15),
                el([7.6, 13.2, 5.5], [8.4, 13.6, 5.6], "#gem", light=15)]
    if theme == "zorzy":                    # R03: turquoise studs on the fingers, violet lines of energy
        return [*[el([4.3 + 2.02 * i, 11.4, 4.8], [5.6 + 2.02 * i, 12.6, 5.2], "#shine", light=12) for i in range(4)],
                el([4.3, 5.3, 4.85], [11.7, 5.6, 5], "#violet", light=12),
                *both(el([3.85, 5.4, 6], [4, 10, 6.4], "#violet", light=12)),
                el([4.6, 0.8, 5], [11.4, 1.2, 5.2], "#violet", light=12)]
    if theme == "otchlani" and is_boot:     # B04: a bat's wing on each side, a violet gem, spikes on the toe
        wing = swung([el([3.6, 11.2, 8.6], [3.9, 18, 15.6], "#violet", light=4),
                      el([3.6, 10.2, 9.4], [3.9, 11.2, 11.4], "#violet", light=4),
                      el([3.6, 10.2, 12.8], [3.9, 11.2, 15], "#violet", light=4),
                      el([3.45, 17.6, 8.4], [4, 18.4, 16.4], "#dark"), el([3.45, 12.2, 11.8], [4, 17.6, 12.4], "#dark"),
                      el([3.45, 10.8, 15.4], [4, 18.4, 16.2], "#dark"),
                      el([3.45, 18.4, 8.4], [4, 19.8, 9], "#bone"), el([3.45, 18.4, 15.8], [4, 19.4, 16.4], "#bone")],
                     (4, 12, 8.6), -22.5)
        out = [p for e in wing for p in both(e)]
        return out + [el([7, 9.8, 6.4], [9, 12.2, 6.8], "#violet", light=15), el([7.5, 10.4, 6.2], [8.5, 11.6, 6.4], "#gem", light=15),
                      el([5.4, 2.4, 0.1], [6.2, 3.4, 0.7], "#bone"), el([7.6, 2.4, 0.1], [8.4, 3.6, 0.7], "#bone"),
                      el([9.8, 2.4, 0.1], [10.6, 3.4, 0.7], "#bone")]
    if theme == "otchlani":                 # R04: claws over the fingers, a bat on the back of the hand
        out = []
        for i, top in enumerate((13.6, 14.6, 14.2, 13)):
            x = 4 + 2.02 * i
            out += [el([x + 0.45, top + 0.7, 5.3], [x + 1.4, top + 2.3, 6.5], "#bone"),
                    el([x + 0.65, top + 2.3, 5.1], [x + 1.2, top + 3.3, 5.8], "#bone")]
        out += [el([4.8, 8.1, 4.05], [11.2, 8.9, 4.3], "#violet", light=12), el([6.2, 8.9, 4.05], [9.8, 9.7, 4.3], "#violet", light=12),
                el([5.2, 7.5, 4.05], [6.2, 8.1, 4.3], "#violet", light=12), el([9.8, 7.5, 10.8], [10.8, 8.1, 4.3], "#violet", light=12),
                *[el([4.6 + 1.4 * i, 0, 4.9], [5.4 + 1.4 * i, 1.2, 5.2], "#violet", light=8) for i in range(5)]]
        return out
    if theme == "niebios" and is_boot:      # B05: a white wing on each side, golden laurels and a medallion
        wing = swung([el([3.4, 9, 8.6], [4.4, 15.6, 10.4], "#white", light=6),
                      el([3.4, 10, 10.4], [4.3, 17, 12.2], "#white", light=6),
                      el([3.4, 11.2, 12.2], [4.2, 18.4, 14], "#white", light=6),
                      el([3.4, 12.6, 14], [4.1, 19.4, 15.6], "#white", light=6),
                      el([3.2, 15.2, 8.4], [4.5, 16, 10.6], "#gold", light=8)],
                     (4.4, 12, 8.6), -22.5)
        out = [p for e in wing for p in both(e)]
        return out + [el([5, 10.8, 5.8], [6.4, 13.6, 6.2], "#gold", light=6), el([9.6, 10.8, 5.8], [11, 13.6, 6.2], "#gold", light=6),
                      el([7.1, 7.8, 6.3], [8.9, 9.8, 6.8], "#gold", light=10), el([7.6, 8.3, 6.1], [8.4, 9.3, 6.3], "#gem", light=15)]
    if theme == "niebios":                  # R05: feathers on the outer side, a golden star on the back
        return [el([12, 2.4, 9.6], [13.4, 9, 11.2], "#white", light=6), el([12, 3.4, 9.8], [14.4, 10.6, 11],
                                                                                          "#white", light=6),
                el([12, 4.6, 10], [15.2, 12, 10.8], "#white", light=6),
                *star_front(el, 8, 8.6, 4.3, 2.4, "#gold"), el([4.2, 2.6, 4.4], [11.8, 3, 4.6], "#gold", light=6)]
    if theme == "sakury" and is_boot:       # B06: white laces and cherry blossoms on the side and the cuff
        out = [el([5.6, 9.8 + 1.6 * i, 6.5], [10.4, 10.4 + 1.6 * i, 6.8], "#white") for i in range(2)]
        out += [el([5.6, 6.2, 2.4 + 1.6 * i], [10.4, 6.5, 3 + 1.6 * i], "#white") for i in range(3)]
        out += [p for e in flower_side(el, 5, 10.6, 9.4) + flower_side(el, 4.8, 4.4, 11.2) for p in both(e)]
        return out + flower_front(el, 9.8, 13.4, 6.2) + [el([4.4, 11.6, 8.6], [5, 12, 12.6], "#dark")]
    if theme == "sakury":                   # R06: a blossoming branch over the back of the hand
        return [el([4.4, 6.1, 4.6], [9, 6.6, 5], "#dark"), el([8.6, 6.4, 4.6], [11.4, 6.9, 5], "#dark"),
                *flower_front(el, 5.4, 9.4, 4.3, size=1.6), *flower_front(el, 8.8, 6.9, 4.6, size=1.6),
                *flower_front(el, 10.6, 9.8, 4.3, size=1.6), *flower_front(el, 7.6, 12.2, 5.2, size=1.2),
                *flower_side(el, 4, 3.6, 7.6), *flower_side(el, 4, 7.6, 9.8)]
    if theme == "cyber" and is_boot:        # B07 Burza: a turquoise bolt on the side, a golden gem, a golden strap
        bolt = [el([4.5, 12, 10.8], [5, 14, 12.4], "#bolt", light=15), el([4.5, 10.4, 9.6], [5, 12, 11.4], "#bolt", light=15),
                el([4.5, 9.4, 9.6], [5, 10.4, 12.6], "#bolt", light=15), el([4.5, 7.2, 8.4], [5, 9.4, 10.2], "#bolt", light=15),
                el([4.5, 6.2, 7.6], [5, 7.2, 9], "#bolt", light=15)]
        out = [p for e in bolt for p in both(e)]
        return out + [el([7, 12.4, 5.8], [9, 14.4, 6.2], "#gold", light=6), el([7.5, 12.9, 5.6], [8.5, 13.9, 5.8], "#bolt", light=15),
                      el([4.6, 3.6, 4.2], [11.4, 4.8, 5.4], "#gold"), el([7.4, 3.4, 4], [8.6, 5, 4.2], "#bolt", light=15)]
    if theme == "cyber":                    # R07 Burza: a turquoise core on the golden plate, sparks at the sides
        arcs = [el([3.2, 6, 7], [3.6, 7.4, 7.4], "#bolt", light=15), el([3.4, 7.2, 7.2], [3.8, 8.2, 8.4], "#bolt", light=15),
                el([3, 8, 8.2], [3.4, 9.6, 8.6], "#bolt", light=15)]
        return [p for e in arcs for p in both(e)] + [
            el([7.2, 8, 3.7], [8.8, 9.2, 3.9], "#bolt", light=15),
            *[el([4.4 + 2.02 * i, 12.4, 4.9], [5.6 + 2.02 * i, 13.2, 5.2], "#gold", light=6) for i in range(4)],
            el([4.6, 1.2, 5], [11.4, 1.6, 5.2], "#bolt", light=12)]
    if theme == "galaktyki" and is_boot:    # B08: golden stars on the cuff, little stars down the leg
        out = star_front(el, 8, 13.4, 6.2, 1.6, "#gold") + star_front(el, 6.4, 9.2, 6.8, 0.9, "#white")
        out += [p for e in star_side(el, 4.4, 13.4, 9.9, 1.4, "#gold") + star_side(el, 5, 9.4, 11.2, 0.8, "#white")
                for p in both(e)]
        return out + [el([4.3, 0.2, 0.5], [11.7, 0.6, 13.3], "#gold", light=6)]
    if theme == "galaktyki":                # R08: a bright star and a nebula on the back, a gold diamond on the cuff
        return [*star_front(el, 8, 6.3, 5, 1.6, "#white"), *star_front(el, 5.4, 11.8, 5.2, 0.7, "#white"),
                *star_front(el, 10.6, 12.6, 5.2, 0.7, "#gold"), el([7.4, 0.8, 4.8], [8.6, 2.6, 5.2], "#gold", light=10),
                el([7.6, 2.8, 4.3], [8.4, 4.6, 4.6], "#gold", light=10)]
    if theme == "teczowe" and is_boot:      # B09: a rainbow on the sides, white laces, toe and sole
        out = [el([4.4, 2.1, 0.6], [11.6, 5.1, 4.1], "#white"), el([4.3, 0.4, 0.5], [11.7, 1.6, 13.3], "#white"),
               el([4.3, -0.2, 0.5], [11.7, 0.4, 13.3], "#r0")]
        out += [el([5.6, 9.8 + 1.6 * i, 6.5], [10.4, 10.4 + 1.6 * i, 6.8], "#white") for i in range(2)]
        stripes = [el([4.7, 6.4 + 1.05 * i, 6.9], [5, 7.45 + 1.05 * i, 13.1], f"#r{5 - i}", light=4) for i in range(6)]
        out += [p for e in stripes for p in both(e)]
        return out + [el([5.8 + 0.8 * i, 13, 6], [6.6 + 0.8 * i, 13.8, 6.2], f"#r{i}", light=10) for i in range(6)]
    if theme == "teczowe":                  # R09: every finger another colour of the rainbow, a rainbow cuff
        out = []
        for i, top in enumerate((13.6, 14.6, 14.2, 13)):
            x = 4 + 2.02 * i
            out.append(el([x - 0.08, 10.5, 5.1], [x + 1.94, top + 0.1, 10.9], f"#r{i}", light=4))
        out.append(el([11.9, 5.5, 6.5], [14.3, 9.5, 9.7], "#r4", light=4))
        out += [el([4.05 + 1.32 * i, 2.9, 4.4], [5.35 + 1.32 * i, 4.5, 4.6], f"#r{i}", light=8) for i in range(6)]
        return out
    if theme == "natury" and is_boot:       # B10: a crown of leaves, moss on the toe, a flower and a buckle
        out = [el([3.8, 13, 5.8], [8.1, 15.8, 9.7], "#leaf"), el([7.9, 13.4, 5.6], [12.2, 16.2, 9.1], "#leaf"),
               el([3.6, 12.6, 9.5], [7.5, 15.4, 14.1], "#leaf"), el([7.3, 13.2, 9.9], [12.4, 15.6, 14.2], "#leaf"),
               el([5, 10.4, 6.4], [6.4, 13, 6.8], "#leaf"), el([9.6, 10.8, 6.4], [11, 13, 6.8], "#leaf"),
               el([5, 5, 0.9], [8.2, 5.4, 3.4], "#leaf"), el([8.6, 2.8, 0.5], [10.8, 4.6, 0.7], "#leaf"),
               el([6.6, 9.4, 6.45], [9.4, 10.8, 6.8], "#gold"), el([7.4, 9.8, 6.3], [8.6, 10.4, 6.45], "#dark")]
        return out + [p for e in flower_side(el, 3.6, 14.4, 8, "#white") for p in both(e)]
    if theme == "natury":                   # R10: vines with leaves around the hand, an emerald on the back
        return [el([3.9, 5.5, 4.75], [12.1, 6.1, 11.25], "#leaf"), el([3.9, 9.4, 4.75], [12.1, 10, 11.25], "#leaf"),
                el([3.2, 6.6, 7], [4, 8.4, 9], "#leaf"), el([12.2, 9.6, 7.2], [13.4, 11.2, 9], "#leaf"),
                el([5, 10, 4.4], [6.6, 11.4, 4.8], "#leaf"), el([9.6, 4.6, 4.4], [11.2, 5.8, 4.8], "#leaf"),
                el([7.1, 7.6, 3.6], [8.9, 9.6, 3.9], "#gem", light=12)]
    return []


def single(kit, theme, is_boot):
    """One glove (a right one) or one boot, before it is doubled into the pair; wearables.py paints the
    game's armour layer from it, so the body shows the same thing as the shop."""
    return (boot(kit) if is_boot else glove(kit)) + extras(kit, theme, is_boot)


def seed_of(name):
    return 800 + 10 * [n for n, _, _ in wearables.names()].index(name)


def wearable(kit, name, theme, is_boot, seed):
    one = single(kit, theme, is_boot)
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


def ankle_wing(kit):
    """The small wing that the Niebios boots carry at each ankle in the game (Wearers.updateAnkles): its
    joint with the leg is the middle of the model, the feathers reach back (+z) and up."""
    el = kit.element
    return [el([7.5, 6.6, 8], [8.5, 12.6, 9.8], "#white", light=6),
            el([7.55, 7.6, 9.8], [8.45, 14.4, 11.6], "#white", light=6),
            el([7.6, 8.8, 11.6], [8.4, 15.8, 13.4], "#white", light=6),
            el([7.65, 10.2, 13.4], [8.35, 16.8, 15], "#white", light=6),
            el([7.7, 11.8, 15], [8.3, 17.4, 16.4], "#white", light=6),
            el([7.3, 6.4, 7.4], [8.7, 8, 10], "#gold", light=8),
            el([7.2, 6.9, 8.2], [8.8, 7.5, 9], "#gem", light=15)]


def build(kit):
    import gear3d
    for name, theme, is_boot in wearables.names():
        if name in gear3d.PIECES:
            continue
        wearable(kit, name, theme, is_boot, seed_of(name))
    tex = theme_textures(kit, "niebios", seed_of("buty_niebios"))
    wing = ankle_wing(kit)
    kit.pet_model("buty_niebios_skrzydelko", {k: tex[k] for k in headwear.used(wing)}, wing)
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
