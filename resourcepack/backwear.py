"""Backpacks (kosmetyki): 3D models that the plugin keeps on the back, stiff, with a friend looking out of the bag.

`build(kit)` writes the pack files (kit is the generator module). Our own models.
"""

import headwear

# ---- the backpack, in the same coordinates as headwear.py: one unit is one pixel of the skin, the
# body is x 4..12, the shoulders are at y=4 and the back is the plane z=10 (behind is +z).

def pack_textures(kit):
    n = kit.noise_texture
    return {
        "leather": n("#9a5a2a", "#7a421a", 301, light="#b87440"),
        "leather_dark": n("#6a3a16", "#4e280c", 302),
        "leather_light": n("#c08a50", "#a06c38", 303, light="#d8a468"),
        "gold": n("#f0b82a", "#c08a18", 304, light="#ffe066"),
        "fox": n("#f08a2a", "#d06c18", 305, light="#ffae50"),
        "white": n("#f8f4ec", "#dcd4c4", 306),
        "black": n("#1c1c22", "#0e0e12", 307),
    }


def pack_elements(kit):
    el, both = kit.element, headwear.both
    parts = [
        el([4.6, -6.5, 10], [11.4, 2.5, 13.6], "#leather"),              # the bag
        el([4.4, 0.6, 10], [11.6, 3, 14], "#leather_dark"),              # the lid
        el([5.6, -5.8, 13.6], [10.4, -2, 14.8], "#leather_light"),       # the front pocket
        el([5.4, -2.6, 13.6], [10.6, -1.6, 15], "#leather_dark"),        # and its flap
        el([7.4, -3.2, 15], [8.6, -2, 15.3], "#gold"),
        el([7.5, -1, 14], [8.5, 3.05, 14.3], "#leather_light"),          # the strap that closes the lid
        el([7.2, 0, 14.3], [8.8, 1.2, 14.6], "#gold"),
        el([5.6, -7, 10.4], [10.4, -6.5, 13.2], "#leather_dark"),        # the bottom
        el([5.3, 3, 12.4], [10.7, 7.2, 16.2], "#fox"),                   # the fox: its head looks back
        el([7, 3.2, 16.2], [9, 4.8, 17.4], "#white"),                    # snout
        el([7.6, 4.3, 17.4], [8.4, 4.9, 17.7], "#black"),                # nose
    ]
    for e in (
        el([3.8, -6, 10.6], [4.6, -2.5, 13], "#leather_light"),          # side pockets
        el([5, 2.4, 9.9], [6.2, 4.1, 10.2], "#leather_dark"),            # where the straps start
        el([5.3, 3, 16.2], [7, 4.6, 16.4], "#white"),                    # cheeks
        el([6.1, 5.2, 16.2], [6.9, 6, 16.4], "#black"),                  # eyes
        el([5.4, 7.2, 13.4], [7, 8.6, 14.6], "#fox"),                    # ears with dark tips
        el([5.7, 8.6, 13.5], [6.7, 9.5, 14.5], "#black"),
        el([5.8, 7.3, 14.6], [6.6, 8.3, 14.7], "#white"),
        el([5.7, 2.5, 14], [6.9, 3.3, 14.9], "#fox"),                    # paws on the lid
    ):
        parts += both(e)
    parts += [el([11.4, -5.4, 11], [13.4, -3.4, 13], "#fox"), el([13.4, -5, 11.3], [14.6, -3.8, 12.7], "#white")]  # tail
    return parts


# ---- more backpacks: the same bag in other colours with another friend looking out of it ----

def shade(color, by):
    r, g, b = (int(color[i:i + 2], 16) for i in (1, 3, 5))
    return "#%02x%02x%02x" % tuple(max(0, min(255, round(v * by))) for v in (r, g, b))


PACKS = {
    # name: bag, pocket, metal, head, face (snout, cheeks), dark (eyes, nose), accent, kind
    "plecak_panda": ("#2a2a32", "#f4f0e8", "#c8d0d8", "#f8f4ec", "#f8f4ec", "#1c1c22", "#1c1c22", "panda"),
    "plecak_czarny_kotek": ("#6a3a9a", "#9a62c8", "#f0b82a", "#24222c", "#3a3644", "#5ce06a", "#f08aa8", "cat"),
    "plecak_maly_smok": ("#7a2a22", "#a84a32", "#f0b82a", "#3aa84a", "#8ad86a", "#1c1c22", "#f0d040", "dragon"),
    "plecak_aksolotl": ("#3a8ac8", "#6ab4e8", "#f8f4ec", "#f8a8c8", "#fcc8dc", "#1c1c22", "#d85a8a", "axolotl"),
    "plecak_zabka": ("#c8a83a", "#e8cc5a", "#f8f4ec", "#5ab83a", "#a8e070", "#1c1c22", "#f8f4ec", "frog"),
    "plecak_krolik": ("#e89ab8", "#f8c4d8", "#f8f4ec", "#f8f4ec", "#f8f4ec", "#3a2a32", "#f08aa8", "rabbit"),
    "plecak_duszek": ("#2a3a6a", "#4a62a8", "#a8e8ff", "#e8f6ff", "#e8f6ff", "#1a2444", "#a8e8ff", "ghost"),
}


def friend_textures(kit, name):
    bag, pocket, metal, head, face, dark, accent, _ = PACKS[name]
    n, seed = kit.noise_texture, 400 + 10 * list(PACKS).index(name)
    return {
        "bag": n(bag, shade(bag, 0.78), seed, light=shade(bag, 1.2)),
        "bag_dark": n(shade(bag, 0.68), shade(bag, 0.5), seed + 1),
        "pocket": n(pocket, shade(pocket, 0.82), seed + 2, light=shade(pocket, 1.12)),
        "metal": n(metal, shade(metal, 0.78), seed + 3, light=shade(metal, 1.2)),
        "head": n(head, shade(head, 0.86), seed + 4, light=shade(head, 1.1)),
        "face": n(face, shade(face, 0.9), seed + 5),
        "dark": n(dark, shade(dark, 0.7), seed + 6),
        "accent": n(accent, shade(accent, 0.8), seed + 7, light=shade(accent, 1.15)),
    }


def friend_elements(kit, name):
    el, both, kind = kit.element, headwear.both, PACKS[name][7]
    parts = [
        el([4.6, -6.5, 10], [11.4, 2.5, 13.6], "#bag"),
        el([4.4, 0.6, 10], [11.6, 3, 14], "#bag_dark"),                  # the lid
        el([5.6, -5.8, 13.6], [10.4, -2, 14.8], "#pocket"),
        el([5.4, -2.6, 13.6], [10.6, -1.6, 15], "#bag_dark"),
        el([7.4, -3.2, 15], [8.6, -2, 15.3], "#metal"),
        el([7.5, -1, 14], [8.5, 3.05, 14.3], "#pocket"),
        el([7.2, 0, 14.3], [8.8, 1.2, 14.6], "#metal"),
        el([5.6, -7, 10.4], [10.4, -6.5, 13.2], "#bag_dark"),
    ]
    paired = [
        el([3.8, -6, 10.6], [4.6, -2.5, 13], "#pocket"),                 # side pockets
        el([5, 2.4, 9.9], [6.2, 4.1, 10.2], "#bag_dark"),                # where the straps start
        el([5.7, 2.5, 14], [6.9, 3.3, 14.9], "#head"),                   # paws on the lid
    ]
    eyes = el([6.1, 5.2, 16.2], [6.9, 6, 16.4], "#dark")
    if kind == "frog":                                                    # a wide, low head with eyes on top
        parts += [el([4.9, 3, 12.2], [11.1, 6.2, 16.2], "#head"), el([5.6, 3, 16.2], [10.4, 4.2, 16.5], "#face"),
                  el([6.4, 3.5, 16.5], [9.6, 3.8, 16.6], "#dark")]
        paired += [el([5.2, 6.2, 14.2], [7.2, 7.8, 16.2], "#head"), el([5.5, 6.5, 16.2], [6.9, 7.6, 16.4], "#accent"),
                   el([6, 6.7, 16.4], [6.7, 7.4, 16.5], "#dark")]
        paired[2] = el([5.5, 2.5, 14], [7.1, 3.2, 15.2], "#head")
    elif kind == "ghost":                                                 # round, no ears, a wavy hem
        parts += [el([5.3, 3, 12.4], [10.7, 7.4, 16.2], "#head"), el([5.9, 7.4, 13], [10.1, 8.2, 15.6], "#head"),
                  el([7.3, 3.6, 16.2], [8.7, 4.6, 16.4], "#dark"),
                  el([11.4, -5.4, 11.4], [12.8, -3.6, 12.8], "#accent"), el([12.8, -4.4, 11.7], [13.8, -2.6, 12.5], "#accent")]
        paired += [el([5.9, 5, 16.2], [6.9, 6.4, 16.4], "#dark"), el([5.3, 2.2, 14.9], [6.5, 3, 16.2], "#head")]
        paired[2] = el([4.6, 4, 13.4], [5.3, 5.4, 15], "#head")           # small arms at the sides
    else:
        parts += [el([5.3, 3, 12.4], [10.7, 7.2, 16.2], "#head")]
        paired.append(eyes)
    if kind == "panda":
        parts += [el([7, 3.3, 16.2], [9, 4.6, 16.9], "#face"), el([7.6, 4.1, 16.9], [8.4, 4.7, 17.1], "#dark")]
        paired += [el([5.7, 4.6, 16.2], [7.2, 6.4, 16.35], "#accent"),    # the patches round the eyes
                   el([6.2, 5.2, 16.35], [6.8, 5.8, 16.45], "#face"),
                   el([5, 6.6, 13.4], [6.8, 8.4, 14.8], "#accent")]       # round ears
        paired.remove(eyes)
    elif kind == "cat":
        parts += [el([7.2, 3.4, 16.2], [8.8, 4.5, 16.8], "#face"), el([7.7, 4.3, 16.8], [8.3, 4.7, 17], "#accent"),
                  el([11.4, -5.6, 11.4], [12.6, -1, 12.6], "#head"), el([12, -1, 11.4], [13.2, 0.4, 12.6], "#head")]
        paired += [el([5.4, 7.2, 13.4], [7, 8.6, 14.6], "#head"), el([5.7, 8.6, 13.5], [6.7, 9.5, 14.5], "#head"),
                   el([5.8, 7.3, 14.6], [6.6, 8.5, 14.7], "#accent"),
                   el([5.1, 4, 16.2], [6.5, 4.2, 16.3], "#face")]         # whiskers
    elif kind == "dragon":
        parts += [el([6.6, 3.1, 16.2], [9.4, 5.2, 18.2], "#head"), el([6.8, 3.1, 18.2], [9.2, 3.9, 18.4], "#face"),
                  el([7.5, 7.2, 12.8], [8.5, 8, 15.8], "#accent"),        # the crest
                  el([11.4, -5.4, 11], [13.6, -3.6, 12.8], "#head"), el([13.6, -4.8, 11.4], [15, -3.2, 12.4], "#accent")]
        paired += [el([6.8, 4.6, 18.2], [7.4, 5.2, 18.4], "#dark"),       # nostrils
                   el([5.6, 7.2, 13], [6.6, 9, 14], "#accent"),           # horns
                   el([5.2, 8.6, 12.6], [6, 10, 13.4], "#accent"),
                   el([2.2, -1, 11.6], [4.6, 2.6, 12], "#accent"),        # little wings on the bag
                   el([1.2, 0.6, 11.6], [2.2, 3.6, 12], "#head")]
    elif kind == "axolotl":
        parts += [el([6.4, 3.1, 16.2], [9.6, 4.4, 16.8], "#face"), el([7, 3.5, 16.8], [9, 3.75, 16.9], "#dark")]
        for i, (y, reach) in enumerate(((6.4, 2.2), (5.2, 2.8), (4, 2.2))):  # three gills on each side
            paired.append(el([5.3 - reach, y, 13.6 + 0.3 * i], [5.3, y + 0.8, 14.4 + 0.3 * i], "#accent"))
        paired[paired.index(eyes)] = el([5.6, 5, 16.2], [6.3, 5.7, 16.4], "#dark")
    elif kind == "rabbit":
        parts += [el([7.1, 3.3, 16.2], [8.9, 4.6, 16.8], "#face"), el([7.6, 4.3, 16.8], [8.4, 4.8, 17], "#accent"),
                  el([11.4, -5.6, 11.2], [13.2, -3.8, 13], "#head")]      # a round tail
        paired += [el([5.7, 7.2, 13.6], [7.1, 11.6, 14.8], "#head"), el([6, 7.6, 14.8], [6.8, 11, 14.9], "#accent")]
    for e in paired:
        parts += both(e)
    return parts


SKIN_PIXEL = 0.9  # model units per skin pixel: the player is 32 pixels and 1.8 blocks tall


def to_model(e):
    """The same box in the model the plugin shows: top of the model (y=16) is the shoulder line,
    the back of the body is z=9 and behind the player is -z (see Wearers.rideBack)."""
    f, t = e["from"], e["to"]
    x0, x1 = (round(8 + (v - 8) * SKIN_PIXEL, 3) for v in (f[0], t[0]))
    y0, y1 = (round(16 + (v - 4) * SKIN_PIXEL, 3) for v in (f[1], t[1]))
    z0, z1 = (round(9 - (v - 10) * SKIN_PIXEL, 3) for v in (t[2], f[2]))
    out = dict(e, **{"from": [x0, y0, z0], "to": [x1, y1, z1]})
    faces = dict(e["faces"])
    if "north" in faces and "south" in faces:
        faces["north"], faces["south"] = faces["south"], faces["north"]
    out["faces"] = faces
    return out


PACK_DISPLAY = {
    "gui": {"rotation": [20, 215, 0], "translation": [0, -4.5, 0], "scale": [0.85, 0.85, 0.85]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    # On the player's back the model is turned around, so the bag lies on the back and the friend looks
    # backwards, away from the player; the shift keeps the side that touches the back (z = 10) in place.
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 4], "scale": [1, 1, 1]},
}


def build(kit):
    tex = pack_textures(kit)
    elements = pack_elements(kit)
    kit.pet_model("plecak_lisek", {k: tex[k] for k in headwear.used(elements)}, [to_model(e) for e in elements],
                  display=PACK_DISPLAY)
    for name in PACKS:
        tex, elements = friend_textures(kit, name), friend_elements(kit, name)
        kit.pet_model(name, {k: tex[k] for k in headwear.used(elements)}, [to_model(e) for e in elements],
                      display=PACK_DISPLAY)
