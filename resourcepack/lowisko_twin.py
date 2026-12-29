"""Jak złowić Lewiatana: the double of a player in a fight with a better fish (Java: Skin.java, Stance.java, Twin.java).

While the camera is behind the player the game does not draw the player at all, so the plugin builds a double out of these parts.
Every pixel of a skin is a little square of its own with a number, and the plugin sends the colours for the numbers: that is how
one set of models wears the skin of anybody. The order of the squares is that of `squares` here and of Skin.java there.

The joint of a part lies in the middle of its model (8, 8, 8) and the part hangs down from it; the body and the head stand on
theirs. The front is north. One pixel of a skin is one pixel of the model.

The rods are cut into five pieces, so that they bend; every piece begins at its joint and goes north.

Run it alone (python3 resourcepack/lowisko_twin.py) after lowisko_rods.py.
"""
import json
import os
import sys

FOLDER = "lowisko"

# Width, height and depth of a box, how far its top is above the joint, and which rows of the twelve of a limb it shows.
PARTS = {
    "glowa": (8, 8, 8, 8),
    "tulow": (8, 12, 4, 12),
    "ramie": (4, 6, 4, 2),
    "ramie_waskie": (3, 6, 4, 2),
    "przedramie": (4, 6, 4, 0),
    "przedramie_waskie": (3, 6, 4, 0),
    "udo": (4, 6, 4, 0),
    "lydka": (4, 6, 4, 0),
}

# Where the pieces of a rod begin, in cubes from the end of its grip.
JOINTS = (0, 14, 20, 26, 32)


def squares(w, h, d):
    """Every square of a box as (side, from, to) around the middle of its top, in the order of the colours."""
    x, z = w / 2, d / 2
    for row in range(h):
        for i in range(w):
            yield "north", (x - i - 1, -row - 1, -z), (x - i, -row, -z)
    for row in range(h):
        for i in range(w):
            yield "south", (-x + i, -row - 1, z), (-x + i + 1, -row, z)
    for row in range(h):
        for i in range(d):
            yield "east", (x, -row - 1, z - i - 1), (x, -row, z - i)
    for row in range(h):
        for i in range(d):
            yield "west", (-x, -row - 1, -z + i), (-x, -row, -z + i + 1)
    for side, y in (("up", 0), ("down", -h)):
        for row in range(d):
            for i in range(w):
                yield side, (x - i - 1, y, z - row - 1), (x - i, y, z - row)


def white(folder):
    """Where the palette of the rods has pure white: the squares take their colours from the plugin."""
    from PIL import Image

    image = Image.open(os.path.join(folder, "textures", "item", FOLDER, "paleta_wedki.png")).convert("RGBA")
    for y in range(16):
        for x in range(16):
            if image.getpixel((x, y)) == (255, 255, 255, 255):
                return [x + .25, y + .25, x + .75, y + .75]
    raise SystemExit("no white in the palette of the rods")


def body(g, uv):
    for name, (w, h, d, top) in PARTS.items():
        elements = []
        for i, (side, low, high) in enumerate(squares(w, h, d)):
            elements.append({"from": [round(v + 8 + (top if k == 1 else 0), 3) for k, v in enumerate(low)],
                             "to": [round(v + 8 + (top if k == 1 else 0), 3) for k, v in enumerate(high)],
                             "faces": {side: {"texture": "#p", "uv": uv, "tintindex": i}}})
        g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_wedki"}, "elements": elements},
                     "models", "item", FOLDER, f"blizniak_{name}.json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/blizniak_{name}",
                                "tints": [{"type": "minecraft:custom_model_data", "index": i, "default": 0xFFFFFF}
                                          for i in range(len(elements))]}},
                     "items", FOLDER, f"blizniak_{name}.json", compact=True)
        print(f"{name:18} {len(elements):4} squares")


def line(g, uv):
    """The fishing line: one block long and as thin as can be seen; the plugin pulls it to its length."""
    face = {"texture": "#p", "uv": uv}
    g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_wedki"},
                  "elements": [{"from": [7.8, 7.8, -8], "to": [8.2, 8.2, 8],
                                "faces": {side: face for side in ("east", "west", "up", "down")}}]},
                 "models", "item", FOLDER, "zylka.json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/zylka"}},
                 "items", FOLDER, "zylka.json", compact=True)


def rods(g, folder):
    """Every rod once more in five pieces. A slat belongs to the piece that its middle is in, or to the one of its ornament (``at``):
    the long ones end at the joints and reach a little over them (lowisko_rods_kit.py)."""
    from PIL import Image

    import lowisko
    import lowisko_rods

    image = Image.open(os.path.join(folder, "textures", "item", FOLDER, "paleta_wedki.png")).convert("RGB")
    places = {image.getpixel((i % 16, i // 16)): i for i in reversed(range(256))}
    palette = lowisko.Palette()
    most = 0
    for name, rod in lowisko_rods.rods():
        for slat in rod.slats:  # the same numbers for the same colours as in the picture that is there already
            for side in slat.sides:
                plain = slat.tone(side).partition("*")[0]
                palette.cells[plain] = places[lowisko.rgb(plain)]
        for i, start in enumerate(JOINTS):
            end = JOINTS[i + 1] if i + 1 < len(JOINTS) else 99
            own = [slat for slat in rod.slats if start <= max(0, slat.about[0] if slat.at is None else slat.at) < end]
            # Along the rod is north; up stays up; a cube is one pixel here.
            boxes = lowisko_rods.written(palette, own, 1, (8, 8, 8 + start), ((0, 0, 1), (0, 1, 0), (-1, 0, 0)))
            shape = {"textures": {"p": f"mchosting:item/{FOLDER}/paleta_wedki"}, "elements": boxes}
            most = max(most, len(boxes))
            g.write_json(shape, "models", "item", FOLDER, f"wedka_{name}_{i}.json", compact=True)
            g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/wedka_{name}_{i}"}},
                         "items", FOLDER, f"wedka_{name}_{i}.json", compact=True)
    print(len(lowisko_rods.RODS), "rods in", len(JOINTS), "pieces, the biggest of", most, "boxes")


def nothing(g):
    """What is in the hands of a player who sees themselves from behind: the game would draw it over everything."""
    g.write_json({"model": {"type": "minecraft:empty"}}, "items", FOLDER, "nic.json", compact=True)


def build(g):
    uv = white(g.NS)
    body(g, uv)
    line(g, uv)
    nothing(g)
    rods(g, g.NS)


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
