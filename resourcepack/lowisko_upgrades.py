"""The five upgrades of a boat (Upgrade.java) for the window of the boat builder: the same things that the shipwright fits to
the boat (lowisko_boats.py), each at the level that shows best what it is. lowisko_map.py turns them into the pictures of the
window. They share one small palette picture of their own.
"""
from PIL import Image

import lowisko_boats as boats

LOOKS = {"naped": (boats.engine, 2), "ladownia": (boats.hold, 1), "latarnia": (boats.lamp, 1), "echosonda": (boats.sonar, 1), "wyciagarka": (boats.winch, 1)}


def model(draw, level):
    """The thing as large as a model may be, with its front, which looks to the captain, to the south."""
    shape = draw(level).elements(1, 1, (0, 0, 0))
    points = [corner for box in shape for corner in boats.smooth.corners(box)]
    low, high = ([pick(p[i] for p in points) for i in range(3)] for pick in (min, max))
    k = 15 / max(b - a for a, b in zip(low, high))
    for box in shape:
        for at, key in [(box, "from"), (box, "to")] + ([(box["rotation"], "origin")] if "rotation" in box else []):
            at[key] = [round(8 + (v - (low[i] + high[i]) / 2) * k, 3) for i, v in enumerate(at[key])]
    return shape


def build(g):
    boats.cells.clear()  # a palette of its own, the pictures of the boats are already written
    palette = {"p": "mchosting:item/lowisko/czesci", "particle": "mchosting:item/lowisko/czesci"}
    for name, (draw, level) in LOOKS.items():
        g.write_json({"gui_light": "front", "textures": palette, "elements": model(draw, level)}, "models", "item", "lowisko", f"czesc_{name}.json", compact=True)
    picture = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in boats.cells.items():
        picture.putpixel((i % 16, i // 16), (*boats.rgb(colour), 255))
    g.save(picture, "textures", "item", "lowisko", "czesci.png")
