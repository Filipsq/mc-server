"""What the tree of skills puts into the hotbar (Levels.java and Charms.java) as small models: the coral tree itself, the
gull that carries fish to the market and the golden fish. Also the signs of the three wishes for the window of the golden
fish; lowisko_windows.py puts them into the font.

Every box has one colour from a small palette picture; the game shades the sides by itself.
"""
import math

from PIL import Image, ImageDraw

COLOURS = {
    "gold": "#ffc22e", "gold_light": "#ffe27a", "gold_pale": "#fff3b8", "gold_dark": "#e08a14", "fin": "#ff8a2a", "fin_dark": "#e0601a",
    "white": "#ffffff", "ink": "#12202e", "ruby": "#ff4a5e", "crown": "#fff06a", "crown_dark": "#f0b21e", "mouth": "#b8401e",
    "stone": "#2a6e78", "stone_dark": "#1b4a56", "sand": "#e8cf96", "coral": "#1fb8a6", "coral_light": "#5fe0c8", "coral_dark": "#15857c",
    "red": "#ff8a76", "red_dark": "#e05a4a", "red_light": "#ffc4b4", "green": "#7beb80", "green_dark": "#3cb85a", "green_light": "#c8ffc0",
    "blue": "#6fc6ff", "blue_dark": "#3a8fe0", "blue_light": "#c4e8ff", "sun": "#ffd257", "sun_dark": "#e0a01e", "sun_light": "#fff0b0",
    "feather": "#f4f8fb", "feather_low": "#cfdbe4", "wing": "#8fa6b8", "wing_dark": "#5f7688", "tip": "#22303c", "beak": "#ffb02e", "beak_dark": "#e07a14",
    "bag": "#d8553c", "bag_dark": "#a8382a", "strap": "#7a4a24", "foot": "#ff9a3c",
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


def fish():
    """The nose is on the left, and the side to the player is the one with more light."""
    out = [box((3.4, 5, 5), (11, 12, 11), "gold"), box((2, 6, 5.6), (3.4, 11, 10.4), "gold"), box((11, 6, 5.8), (12.6, 11, 10.2), "gold"),
           box((4.4, 12, 5.8), (10.2, 13, 10.2), "gold_light"), box((4.4, 4, 5.8), (10, 5, 10.2), "gold_pale"),
           box((2.6, 5.6, 4.9), (9.6, 7.6, 11.1), "gold_pale"), box((12.6, 7, 6.6), (14, 10, 9.4), "gold_dark"),
           box((1.2, 7, 6.4), (2, 8, 9.6), "mouth"), box((7.6, 9.4, 4.8), (9, 10.6, 11.2), "gold_light"), box((9.4, 7.8, 4.8), (10.6, 9, 11.2), "gold_light"),
           # The tail: two lobes like a veil.
           box((13.2, 8.4, 7), (19.4, 12.4, 9), "fin", "z", 22.5, (13.2, 8.6, 8)), box((13.2, 4.8, 7), (19.4, 8.8, 9), "fin", "z", -22.5, (13.2, 8.6, 8)),
           box((17.4, 9, 6.9), (20.2, 11.8, 9.1), "fin_dark", "z", 22.5, (13.2, 8.6, 8)), box((17.4, 5.4, 6.9), (20.2, 8.2, 9.1), "fin_dark", "z", -22.5, (13.2, 8.6, 8)),
           box((9.4, 12.6, 7), (13.2, 15.6, 9), "fin", "z", -22.5, (9.4, 12.6, 8)), box((7.6, 1.6, 7), (10.8, 4.6, 9), "fin", "z", 22.5, (9, 4.4, 8))]
    for z0, z1, way in ((11, 11.5, 1), (4.5, 5, -1)):
        out += [box((3.4, 8.2, z0), (6.2, 11.2, z1), "white"), box((3.4, 8.6, z0 + (.3 if way > 0 else -.3)), (5.3, 10.8, z1 + .3 * way), "ink"),
                box((3.7, 9.8, z0 + (.6 if way > 0 else -.6)), (4.5, 10.6, z1 + .5 * way), "white"),
                box((6.8, 5.4, z0), (10.4, 8, z1 + .9 * way) if way > 0 else (10.4, 8, z1), "fin", "z", -22.5, (6.8, 7, 8))]
    # The crown.
    out += [box((3.8, 13, 5.6), (8.6, 14.6, 10.4), "crown_dark"), box((3.6, 13.3, 5.4), (8.8, 14, 10.6), "crown")]
    for x in (3.8, 5.6, 7.4):
        high = 17.2 if x == 5.6 else 16.2
        for z in (5.6, 9.2):
            out.append(box((x, 14.6, z), (x + 1.2, high, z + 1.2), "crown"))
        out.append(box((x + .1, high, 9.1), (x + 1.1, high + 1, 10.1), "ruby" if x == 5.6 else "gold_pale"))
    return out + [box((5.5, 13.2, 10.4), (6.9, 14.4, 10.9), "ruby")]


def tree():
    """The coral of the window: a trunk with one bough for every branch of the skills."""
    out = [box((3, 0, 4), (13, 1.6, 12), "stone_dark"), box((4, 1.4, 4.6), (12, 2.6, 11.4), "stone"), box((2, 0, 5.4), (14, 1, 10.6), "sand"),
           box((6.6, 2.4, 6.4), (9.4, 8.4, 9.6), "coral"), box((7, 8, 6.8), (9, 11.4, 9.2), "coral_light"),
           box((6.2, 2.2, 6), (9.8, 3.8, 10), "coral_dark")]

    def bough(side, low, long, angle, tone, high):
        x = 8 + side * .6
        at = (x, low, 8)
        out.append(box((x - 1, low - .6, 7), (x + 1, low + long, 9), "coral" if long > 6 else "coral_light", "z", -side * angle, at))
        dx, dy = side * math.sin(math.radians(angle)) * long, math.cos(math.radians(angle)) * long
        tx, ty = x + dx, low + dy
        out.append(box((tx - .9, ty - .8, 7.1), (tx + .9, ty + high, 8.9), tone + "_dark"))

        def bud(bx, by, r):
            """Round enough: a cube with a flatter one through every side of it."""
            out.append(box((bx - r, by - r * .7, 8 - r * .7), (bx + r, by + r * .7, 8 + r * .7), tone))
            out.append(box((bx - r * .7, by - r, 8 - r * .7), (bx + r * .7, by + r, 8 + r * .7), tone))
            out.append(box((bx - r * .7, by - r * .7, 8 - r), (bx + r * .7, by + r * .7, 8 + r), tone))
            out.append(box((bx - r * .55, by + r * .1, 8 + r * .6), (bx + r * .1, by + r * .7, 8 + r + .1), tone + "_light"))

        bud(tx, ty + high + 1.5, 2)
        bud(tx + side * 2.3, ty + high - .3, 1.25)
        bud(tx - side * 1.7, ty + high - .5, 1.05)

    bough(-1, 4.6, 6.4, 67.5, "red", 1)
    bough(1, 4.6, 6.4, 67.5, "sun", 1)
    bough(-1, 8.4, 4.6, 45, "green", 1.4)
    bough(1, 8.4, 4.6, 45, "blue", 1.4)
    return out + [box((7.2, 11.2, 7.2), (8.8, 13.6, 8.8), "coral_light"), box((6.8, 13.4, 6.8), (9.2, 15.4, 9.2), "white"),
                  box((7.3, 13.9, 6.4), (8.7, 14.9, 9.6), "coral_light")]


def gull():
    """It comes from the right with the bag for the fish."""
    out = [box((4.6, 6, 6), (12.4, 9.8, 10), "feather"), box((5.6, 5.2, 6.4), (11.6, 6, 9.6), "feather_low"), box((3, 7.8, 6.2), (6.4, 12, 9.8), "feather"),
           box((3.4, 12, 6.6), (6, 12.8, 9.4), "feather"), box((12.4, 7, 6.6), (15, 9.2, 9.4), "feather"), box((14.6, 7.6, 6.2), (17, 8.8, 9.8), "tip"),
           box((.4, 8.9, 7.1), (3, 10.3, 8.9), "beak"), box((.2, 8.3, 7.3), (1.6, 9.2, 8.7), "beak_dark"),
           box((3.6, 9.9, 9.7), (4.9, 11.2, 10.1), "ink"), box((3.6, 9.9, 5.9), (4.9, 11.2, 6.3), "ink"), box((3.7, 10.6, 10), (4.2, 11.1, 10.2), "white")]
    # The wings are up; both can be seen.
    for z, way in ((9.6, -1), (6.4, 1)):
        at = (9, 9.4, z)
        out += [box((6.4, 9.2, z - .6), (11.6, 14.4, z + .6), "wing", "x", way * -22.5, at), box((7.2, 14.2, z - .5), (12.4, 18.2, z + .5), "wing_dark", "x", way * -22.5, at),
                box((8.4, 18, z - .45), (13.2, 20.4, z + .45), "tip", "x", way * -22.5, at)]
    return out + [box((7.4, 2.6, 7.4), (8.2, 6, 8.6), "strap"), box((9.4, 2.6, 7.4), (10.2, 6, 8.6), "strap"),
                  box((6.4, -1.6, 6.2), (11.2, 3, 9.8), "bag"), box((6.2, 1.4, 6), (11.4, 3.4, 10), "bag_dark"), box((8.2, .4, 9.8), (9.4, 1.8, 10.3), "sun")]


def bars():
    """Three bars, each higher than the one before, and an arrow that goes up with them: the statistics."""
    out = [box((1, 0, 5), (15, 1.6, 11), "stone_dark"), box((1.6, 1.4, 5.6), (14.4, 2.2, 10.4), "stone")]
    for x, high, tone in ((2, 5, "red"), (6.2, 8, "sun"), (10.4, 11, "green")):
        out += [box((x, 2, 6), (x + 3.6, high, 10), tone), box((x - .1, high - 1.2, 5.9), (x + 3.7, high, 10.1), tone + "_light"),
                box((x + 2.8, 2, 5.95), (x + 3.65, high - 1.2, 10.05), tone + "_dark")]
    at = (6, 11.6, 11)
    return out + [box((0, 10.8, 10.4), (11.6, 12.4, 11.6), "white", "z", 22.5, at), box((10.2, 9.2, 10.3), (11.8, 12.6, 11.7), "white", "z", 22.5, at),
                  box((8.4, 10.9, 10.3), (11.8, 12.5, 11.7), "white", "z", 22.5, at)]


# name of the item: (the shapes, how it is tilted and turned in a slot)
MODELS = {"drzewko": (tree, 8, 0), "mewa": (gull, 10, -24), "zlota_rybka": (fish, 10, -20), "statystyki": (bars, 12, -20)}


def items(g, turned):
    """The models with the way they lie in a slot, in the hand and on the big picture of a window."""
    palette = Image.new("RGBA", (16, 16))
    for i, colour in enumerate(COLOURS.values()):
        tone = tuple(int(colour[k:k + 2], 16) for k in (1, 3, 5)) + (255,)
        palette.paste(tone, (i % 8 * 2, i // 8 * 2, i % 8 * 2 + 2, i // 8 * 2 + 2))
    g.save(palette, "textures", "item", "lowisko", "talizmany.png")
    for name, (make, tilt, turn) in MODELS.items():
        shape = {"gui_light": "front", "textures": {"p": "mchosting:item/lowisko/talizmany", "particle": "mchosting:item/lowisko/talizmany"}, "elements": make()}
        for look, room in (("", 16), ("duza_", 50)):
            hand = {"rotation": [6, -28, 0], "translation": [1.2, 3.2, .4], "scale": [.46] * 3}
            display = {"gui": turned([shape], tilt, turn, room), "firstperson_righthand": hand, "firstperson_lefthand": hand,
                       "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 4, 1], "scale": [.5] * 3}, "ground": {"translation": [0, 3, 0], "scale": [.5] * 3}}
            g.write_json(shape | {"display": display} if not look else {"parent": f"mchosting:item/lowisko/{name}", "display": {"gui": display["gui"]}},
                         "models", "item", "lowisko", f"{look}{name}.json", compact=True)
            g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{look}{name}"}} | ({"oversized_in_gui": True} if look else {}),
                         "items", "lowisko", f"{look}{name}.json", compact=True)


# ---- the window of the golden fish -------------------------------------------------------------------------------------


def knowledge(big, size, rgb, ink):
    """Experience: a green pearl with a star of light, like the ones the game gives."""
    def paint(d, u):
        d.ellipse((4 * u, 4 * u, 96 * u, 96 * u), fill=rgb(ink))
        d.ellipse((11 * u, 11 * u, 89 * u, 89 * u), fill=rgb("#2f9a3c"))
        d.ellipse((13 * u, 12 * u, 84 * u, 80 * u), fill=rgb("#7beb80"))
        d.ellipse((22 * u, 18 * u, 66 * u, 58 * u), fill=rgb("#c8ffc0"))
        points = []
        for i in range(8):
            a, r = i * math.pi / 4, 30 if i % 2 == 0 else 8
            points.append(((50 + r * math.cos(a)) * u, (48 + r * math.sin(a)) * u))
        d.polygon(points, fill=rgb("#ffffff"))
    return big(size, paint)


def unknown(big, size, rgb, ink):
    """A fish nobody has seen yet."""
    def paint(d, u):
        for grow, body, tail in ((7, ink, ink), (0, "#5cb8ff", "#3a8fe0")):
            d.polygon([((66 - grow) * u, 50 * u), ((95 + grow) * u, (20 - grow) * u), ((95 + grow) * u, (80 + grow) * u)], fill=rgb(tail))
            d.ellipse(((8 - grow) * u, (22 - grow) * u, (78 + grow) * u, (78 + grow) * u), fill=rgb(body))
        d.arc((30 * u, 32 * u, 56 * u, 56 * u), 170, 405, fill=rgb("#ffffff"), width=round(8 * u))
        d.line((43 * u, 53 * u, 43 * u, 61 * u), fill=rgb("#ffffff"), width=round(8 * u))
        d.ellipse((38 * u, 65 * u, 48 * u, 75 * u), fill=rgb("#ffffff"))
    return big(size, paint)
