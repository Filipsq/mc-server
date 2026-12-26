"""The five upgrades of a boat (Upgrade.java) as small models for the window of the boat builder: a propeller, a crate
with ice, a lantern, a screen that shows fish and a winch. lowisko_map.py turns them into the pictures of the window.

Every box has one colour from a small palette picture; the game shades the sides by itself.
"""
from PIL import Image

COLOURS = {
    "steel": "#9fb2c4", "steel_dark": "#55677c", "steel_light": "#dbe7f2", "gold": "#ffc93c", "gold_light": "#ffe99a",
    "bronze": "#d98a3a", "bronze_light": "#f7b968", "bronze_dark": "#8a4e1c", "wood": "#a8703a", "wood_light": "#cf9552",
    "wood_dark": "#6e431f", "ice": "#bdefff", "ice_light": "#f0fdff", "ice_dark": "#7fd0f2", "fish": "#ff8a3c", "fish_dark": "#d8551c",
    "light": "#ffd83c", "light_hot": "#fff6b0", "light_low": "#ffcf3c", "navy": "#223a5e", "navy_dark": "#14243c", "screen": "#0f5a4a",
    "blip": "#7dffb0", "sea": "#27a87c", "red": "#ff5a46", "red_dark": "#c22f28", "rope": "#e2c48c", "rope_dark": "#a9824a",
}
NAMES = list(COLOURS)


def box(a, b, colour, axis=None, angle=0, origin=(8, 8, 8)):
    i = NAMES.index(colour)
    u, v = i % 8 * 2, i // 8 * 2
    face = {"uv": [u + .5, v + .5, u + 1.5, v + 1.5], "texture": "#p"}
    e = {"from": list(a), "to": list(b), "faces": {side: face for side in ("north", "south", "east", "west", "up", "down")}}
    if axis:
        e["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}
    return e


def naped():
    out = [box((6.6, 6.6, 1), (9.4, 9.4, 9), "steel_dark"), box((6.6, 6.6, 1.1), (9.4, 9.4, 9), "steel", "z", 45)]
    for angle in (45, -45):
        out.append(box((0, 6.8, 9), (16, 9.2, 10), "bronze_dark", "z", angle))
        # A blade is widest in the middle: three boxes on every side.
        for near, far, half, colour in ((6.2, 3.4, 1.9, "bronze"), (3.4, -1, 2.9, "bronze_light"), (-1, -2.6, 1.8, "gold_light")):
            out += [box((far, 8 - half, 8.8), (near, 8 + half, 10.2), colour, "z", angle),
                    box((16 - near, 8 - half, 8.8), (16 - far, 8 + half, 10.2), colour, "z", angle)]
    return out + [box((5.6, 5.6, 8), (10.4, 10.4, 11.6), "gold"), box((5.6, 5.6, 8.1), (10.4, 10.4, 11.5), "bronze", "z", 45),
                  box((6.8, 6.8, 11.6), (9.2, 9.2, 13), "gold_light")]


def ladownia():
    out = [box((2, 1, 2), (14, 2, 14), "wood_dark"), box((3, 2, 3), (13, 8.4, 13), "ice")]
    for low, colour in ((2, "wood"), (5.4, "wood_light")):
        out += [box((2, low, 13), (14, low + 3, 14), colour), box((2, low, 2), (14, low + 3, 3), colour),
                box((2, low, 3), (3, low + 3, 13), colour), box((13, low, 3), (14, low + 3, 13), colour)]
    for x in (1.4, 12.6):
        for z in (1.4, 12.6):
            out.append(box((x, .6, z), (x + 2, 9.4, z + 2), "wood_dark"))
    return out + [box((3.6, 8, 8.4), (7.8, 11.4, 12.6), "ice_light", "y", 22.5), box((8.6, 8, 8.6), (12.4, 10.6, 12.4), "ice_dark", "y", -22.5),
                  box((8.8, 8, 3.6), (12.6, 12, 7.4), "ice_light", "y", 22.5), box((3.8, 8, 4), (7.4, 9.8, 7.6), "ice_dark"),
                  box((6, 8, 6.6), (9.4, 14, 8.8), "fish", "z", -22.5), box((5, 13.4, 7), (10.6, 16.6, 8.4), "fish_dark", "z", -22.5)]


def latarnia():
    out = [box((3.6, 0, 3.6), (12.4, 1.6, 12.4), "bronze_dark"), box((4.4, 1.6, 4.4), (11.6, 3, 11.6), "bronze"),
           box((5, 3, 5), (11, 10, 11), "light"), box((4.9, 4.8, 4.9), (11.1, 8, 11.1), "light_hot")]
    for x in (4.2, 10.6):
        for z in (4.2, 10.6):
            out.append(box((x, 3, z), (x + 1.2, 10.4, z + 1.2), "bronze_dark"))
    return out + [box((3.6, 10.2, 3.6), (12.4, 11.6, 12.4), "bronze"), box((5, 11.6, 5), (11, 13, 11), "bronze_dark"),
                  box((6.6, 13, 6.6), (9.4, 14, 9.4), "gold"), box((5.6, 14, 7.5), (6.6, 17, 8.5), "steel"),
                  box((9.4, 14, 7.5), (10.4, 17, 8.5), "steel"), box((5.6, 17, 7.5), (10.4, 18, 8.5), "steel_light")]


def echosonda():
    return [box((3.6, 0, 5), (12.4, 1.2, 11), "steel_dark"), box((6.6, 1.2, 6.8), (9.4, 3.4, 9.2), "steel"),
            box((1, 3, 6), (15, 14.6, 10), "navy"), box((1, 14, 5.8), (15, 15, 10.4), "steel_light"), box((1, 2.6, 5.8), (15, 3.6, 10.4), "steel"),
            box((.6, 3, 5.8), (1.8, 14.6, 10.4), "steel"), box((14.2, 3, 5.8), (15.4, 14.6, 10.4), "steel_dark"),
            box((1.8, 3.6, 10), (14.2, 14, 10.1), "screen"), box((1.8, 3.6, 10.1), (14.2, 5, 10.3), "sea"),
            box((1.8, 12.4, 10.1), (14.2, 13, 10.3), "sea"), box((4, 7, 10.1), (9.6, 10.4, 10.5), "blip"),
            box((5, 6.4, 10.1), (8.6, 11, 10.45), "blip"), box((9.6, 8, 10.1), (10.8, 9.4, 10.5), "blip"),
            box((10.8, 6.4, 10.1), (12.4, 11, 10.5), "blip"), box((5.2, 8.8, 10.5), (6.2, 9.8, 10.6), "navy_dark"),
            box((12, 15, 7.6), (12.8, 18, 8.4), "steel_light"), box((11.6, 18, 7.2), (13.2, 19.6, 8.8), "red")]


def wyciagarka():
    drum = (8, 7.4, 8)
    out = [box((0, 0, 2.6), (14, 1.6, 13.4), "navy"), box((.6, 1.6, 3.6), (2.4, 12.4, 12.4), "steel"), box((11.6, 1.6, 3.6), (13.4, 12.4, 12.4), "steel"),
           box((2.4, 4, 4.6), (11.6, 10.8, 11.4), "rope", "x", 0, drum), box((2.4, 4, 4.6), (11.6, 10.8, 11.4), "rope", "x", 45, drum)]
    for x in (3.6, 6.4, 9.2):
        for angle in (0, 45):
            out.append(box((x, 3.7, 4.3), (x + 1.2, 11.1, 11.7), "rope_dark", "x", angle, drum))
    return out + [box((13.4, 6.6, 7.2), (15, 8.2, 8.8), "steel_dark"), box((15, 6, 7), (16.2, 13.6, 9), "red"),
                  box((16.2, 12, 7.2), (19.6, 13.8, 8.8), "gold"), box((.2, 6.4, 7), (.6, 8.4, 9), "gold"),
                  box((6.6, 1.8, 11.6), (7.6, 5, 12.4), "rope"), box((6.2, .8, 13.4), (8, 3, 14.6), "steel_light")]


def build(g):
    palette = Image.new("RGBA", (16, 16))
    for i, colour in enumerate(COLOURS.values()):
        tone = tuple(int(colour[k:k + 2], 16) for k in (1, 3, 5)) + (255,)
        palette.paste(tone, (i % 8 * 2, i // 8 * 2, i % 8 * 2 + 2, i // 8 * 2 + 2))
    g.save(palette, "textures", "item", "lowisko", "czesci.png")
    for name, make in {"naped": naped, "ladownia": ladownia, "latarnia": latarnia, "echosonda": echosonda, "wyciagarka": wyciagarka}.items():
        g.write_json({"gui_light": "front", "textures": {"p": "mchosting:item/lowisko/czesci", "particle": "mchosting:item/lowisko/czesci"}, "elements": make()},
                     "models", "item", "lowisko", f"czesc_{name}.json", compact=True)
