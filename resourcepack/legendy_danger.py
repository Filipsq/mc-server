"""Danger signs of Legends: the red marks on the floor that say where a blow will land, and when.

One language for every enemy, whatever its region: pale red is where it will hit, bright red is how much of the
warning has passed, and a cream flash is the last moment. All signs lie flat, are one block large and centred on the
model origin; the plugin scales them (`DangerMarks`, `Pack`).

- `pole_0`, `pole_1`, `pole_2`: a plain field, waiting, filled and flashing. Plain on purpose: fields of any size lie
  side by side without a seam.
- `kreska`: the bright edge round the fields.
- `krag`, `kolo`: the circle under the blow of a common enemy and the disc that grows inside it.

`build(g)` writes `mchosting:legendy/znak/<name>`; `python3 legendy_danger.py` does only that.
"""

import numpy as np
from PIL import Image

WAITING = (255, 58, 44, 104)
FILLED = (255, 48, 22, 200)
FLASH = (255, 232, 176, 235)
EDGE = (255, 122, 92, 255)


def plain(colour):
    return Image.new("RGBA", (16, 16), colour)


def disc(paint, n=128):
    """A round picture; `paint(r)` gives a colour for every distance from the middle, 0 to 1."""
    axis = (np.arange(n) + .5) / n * 2 - 1
    u, v = np.meshgrid(axis, axis)
    r = np.hypot(u, v)
    # What is clear is still red: from afar the game mixes neighbouring pixels, and black ones would show as a dark rim.
    data = np.full((n, n, 4), (*EDGE[:3], 0), dtype=np.uint8)
    for inside, colour in paint(r):
        data[inside] = colour
    return Image.fromarray(data, "RGBA")


SIGNS = {
    "pole_0": lambda: plain(WAITING),
    "pole_1": lambda: plain(FILLED),
    "pole_2": lambda: plain(FLASH),
    "kreska": lambda: plain(EDGE),
    "krag": lambda: disc(lambda r: [(r < 1, WAITING), ((r < 1) & (r > .92), EDGE)]),
    "kolo": lambda: disc(lambda r: [(r < 1, FILLED)]),
}


def build(g):
    for name, draw in SIGNS.items():
        g.save(draw(), "textures", "item", "legendy", "znak", name + ".png")
        g.write_json({
            "textures": {"t": "mchosting:item/legendy/znak/" + name},
            "elements": [{"from": [0, 8, 0], "to": [16, 8, 16], "shade": False, "light_emission": 15, "faces": {
                "up": {"uv": [0, 0, 16, 16], "texture": "#t"}, "down": {"uv": [0, 0, 16, 16], "texture": "#t"}}}],
        }, "models", "item", "legendy", "znak", name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/znak/" + name}},
                     "items", "legendy", "znak", name + ".json")


if __name__ == "__main__":
    import generator
    build(generator)
