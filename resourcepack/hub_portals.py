"""The portals in the entrances of the hub: a see-through veil that whirls slowly, in the colour of the game behind it.

Every veil fills the opening of its entrance (7 blocks wide, the height depends on the arch, see `GateParts.arch`),
16 pixels to a block. The game itself plays the frames and blends them. `hub/.../PortalLook.java` says which game has
which veil; a new game needs a line in `VEILS` here and one there.

`build(g)` writes `mchosting:hub/portal_<game>`; `python3 hub_portals.py out.png` draws the first frames.
"""

import random
import sys

import numpy as np
from PIL import Image

WIDE, BLOCK = 7, 16
SIZE = WIDE * BLOCK
FRAMES, FRAME_TICKS = 16, 3
ARMS = 3
LEVELS = 9
SPARKS = 26

# Height at which the arch of the entrance begins, and the colours from the deep of the whirl to its brightest lines.
VEILS = {
    "lowy": (4, ("#1f7a12", "#5fd02a", "#c9ff5a", "#fdffd8")),
    "smecz": (3, ("#d4500a", "#ff8a1e", "#ffc84a", "#fff6d2")),
    "legendy": (5, ("#5a14b8", "#a03cf5", "#e08aff", "#fdeaff")),
    "lowisko": (4, ("#0a6f9c", "#14b8cf", "#6ff5e6", "#e8fffb")),
}


def opening(spring):
    """Which pixels are inside the arch, like GateParts.arch; row 0 is the top of the picture."""
    inside = np.zeros((SIZE, SIZE), bool)
    for u in range(-3, 4):
        high = int(spring + (10 - u * u) ** .5 - .2)
        inside[SIZE - min(high, WIDE) * BLOCK:, (u + 3) * BLOCK:(u + 4) * BLOCK] = True
    return inside


def edge(inside):
    """Pixels from the nearest stone of the arch, up to 24."""
    far = np.zeros(inside.shape)
    # What is around the picture counts as stone too.
    left = np.pad(inside, 1)
    for _ in range(24):
        far += left[1:-1, 1:-1]
        left = left & np.roll(left, 1, 0) & np.roll(left, -1, 0) & np.roll(left, 1, 1) & np.roll(left, -1, 1)
    return far


def ramp(value, colours):
    stops = np.array([[int(c[i:i + 2], 16) for i in (1, 3, 5)] for c in colours], float)
    at = np.clip(value, 0, 1) * (len(stops) - 1)
    low = np.minimum(at.astype(int), len(stops) - 2)
    return stops[low] + (stops[low + 1] - stops[low]) * (at - low)[..., None]


def frame(number, spring, colours):
    inside = opening(spring)
    high = min(spring + 2, WIDE)
    axis = (np.arange(SIZE) + .5) / BLOCK
    x, y = np.meshgrid(axis - WIDE / 2, WIDE - axis - high / 2)
    turn = 2 * np.pi * number / FRAMES
    # Waves that end where they began, so the last frame goes over into the first one.
    wave = (np.sin(1.3 * x + .9 * y + turn) + np.sin(-1.1 * x + 1.7 * y - turn + 1) + np.sin(2.3 * x - .6 * y + turn + 4)) / 3
    r, a = np.hypot(x, y * 1.05), np.arctan2(y, x)
    arms = .5 + .5 * np.cos(ARMS * a + 4.2 * np.log(r + .45) - turn + 1.1 * wave)
    fine = .5 + .5 * np.cos(2 * ARMS * a + 9 * np.log(r + .6) - 2 * turn + 2 * wave)
    value = .72 * arms ** 1.6 + .2 * fine ** 3 + .22 * np.exp(-(r / .8) ** 2)
    rim = np.clip(1 - (edge(inside) - 1) / 13, 0, 1) ** 1.7
    value = np.round((value * .8 * (1 - .75 * rim) + rim * .62) * LEVELS) / LEVELS
    alpha = np.clip(.3 + .34 * np.clip(value, 0, 1) + .34 * rim, 0, .92)
    colour = ramp(value, colours)
    chance = random.Random(spring * 97 + len(colours[0]))
    for _ in range(SPARKS):
        # A spark rises a little while it lives.
        col, row, born = chance.randrange(4, SIZE - 4), chance.randrange(12, SIZE - 2), chance.randrange(FRAMES)
        age = (number - born) % FRAMES
        if age < 7:
            glow = np.sin((age + 1) / 8 * np.pi)
            for dx, dy, part in ((0, 0, 1), (1, 0, .45), (-1, 0, .45), (0, 1, .45), (0, -1, .45)):
                at = (row - age + dy, col + dx)
                if 0 <= at[0] < SIZE:
                    colour[at] += (255 - colour[at]) * glow * part
                    alpha[at] += (.95 - alpha[at]) * glow * part
    out = np.dstack([colour, np.where(inside, alpha, 0) * 255])
    return Image.fromarray(np.round(np.clip(out, 0, 255)).astype(np.uint8), "RGBA")


def build(g):
    for game, (spring, colours) in VEILS.items():
        strip = Image.new("RGBA", (SIZE, SIZE * FRAMES))
        for i in range(FRAMES):
            strip.paste(frame(i, spring, colours), (0, i * SIZE))
        name = "portal_" + game
        g.save(strip, "textures", "item", "hub", name + ".png")
        g.write_json({"animation": {"frametime": FRAME_TICKS, "interpolate": True}},
                     "textures", "item", "hub", name + ".png.mcmeta")
        g.write_json({
            "textures": {"t": "mchosting:item/hub/" + name, "particle": "#t"},
            "elements": [{
                "from": [0, 0, 8], "to": [16, 16, 8], "shade": False, "light_emission": 15,
                "faces": {"north": {"texture": "#t", "uv": [16, 0, 0, 16]}, "south": {"texture": "#t", "uv": [0, 0, 16, 16]}},
            }],
        }, "models", "item", "hub", name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/hub/" + name}},
                     "items", "hub", name + ".json")


if __name__ == "__main__":
    sheet = Image.new("RGBA", (len(VEILS) * 460, 460), (70, 80, 90, 255))
    for i, (spring, colours) in enumerate(VEILS.values()):
        sheet.alpha_composite(frame(0, spring, colours).resize((448, 448), Image.NEAREST), (i * 460 + 6, 6))
    sheet.save(sys.argv[1])
