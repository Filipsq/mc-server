"""The inside of the portals between the rooms of a Legends dungeon: layers of a whirlpool seen into its depth.

The plugin (`Vortex.java`, `Portal.java`) hangs rings of spiral arms one behind another, each deeper, smaller and
darker, and lets them flow into the depth. Between the arms the next layers and the starry end show through, so the
view shifts when a player walks past. All shapes but the light at the end are grey; the plugin dyes them in the
colour of the room that waits behind.

Pixels are either full or empty: half-clear layers would hide each other in the game.

`build(g)` writes `mchosting:legendy/portal/<name>`; `python3 legendy_portal.py sheet out.png` draws them.
"""

import random
import sys

import numpy as np
from PIL import Image

N = 64
# Has to match Vortex.java: every ring is this much smaller than the one before it, and the arms wind this fast.
SHRINK, WIND = .74, 1.5
ARMS = 5


def grid():
    axis = (np.arange(N) + .5) / N * 2 - 1
    u, v = np.meshgrid(axis, -axis)
    return np.hypot(u, v), np.arctan2(v, u)


def picture(lum, mask):
    grey = np.round(np.clip(lum, 0, 1) * 255).astype(np.uint8)
    return Image.fromarray(np.dstack([grey] * 3 + [np.where(mask, 255, 0).astype(np.uint8)]), "RGBA")


def arms():
    """A ring of spiral arms. The spiral goes on in the next, smaller ring, so the layers join into one whirl."""
    r, a = grid()
    phase = (a - WIND * np.log(np.maximum(r, .01))) / (2 * np.pi) * ARMS % 1
    fine = (a - WIND * np.log(np.maximum(r, .01))) / (2 * np.pi) * ARMS * 3 % 1
    inside = (r <= 1) & (r > SHRINK * .97)
    lum = np.select([phase < .1, phase < .26, phase < .44, phase < .56], [1, .84, .66, .48], .34)
    # Thin loose strands between the broad arms.
    strand = (phase > .66) & (phase < .9) & (fine < .4)
    return picture(np.where(strand, .55, lum), inside & ((phase < .56) | strand))


def abyss():
    """The far end: dark, a little lighter towards the middle, with faint arms and stars."""
    r, a = grid()
    phase = (a - WIND * np.log(np.maximum(r, .01))) / (2 * np.pi) * ARMS % 1
    lum = .1 + .16 * np.clip(1 - r, 0, 1) + np.where(phase < .4, .05, 0)
    lum = np.round(lum * 24) / 24
    rng = random.Random(7)
    for _ in range(70):
        x, y = rng.randrange(N), rng.randrange(N)
        lum[y, x] = rng.choice((.5, .7, 1))
    return picture(lum, r <= 1)


def throat():
    """A dark collar behind the first rings: it hides the stones of the gate from players who look in from the side."""
    r, a = grid()
    phase = (a - WIND * np.log(np.maximum(r, .01))) / (2 * np.pi) * ARMS % 1
    lum = np.round((.12 + .1 * np.clip((1 - r) / .4, 0, 1) + np.where(phase < .4, .05, 0)) * 24) / 24
    return picture(lum, (r <= 1) & (r > .66 + .05 * np.cos(2 * np.pi * phase)))


def lid():
    """The portal from behind: a closed whirl, so nobody sees the layers from the wrong side."""
    r, a = grid()
    phase = (a + WIND * np.log(np.maximum(r, .01))) / (2 * np.pi) * ARMS % 1
    lum = np.select([phase < .1, phase < .3, phase < .5], [.8, .6, .42], .22) * (.55 + .45 * r)
    return picture(np.where(r < .12, 1, lum), r <= 1)


def core():
    """The light at the end, four frames that the game itself plays."""
    r, a = grid()
    frames = []
    for i in range(4):
        beat = (0, .03, .05, .02)[i]
        rays = .34 + beat + .3 * np.abs(np.cos(2 * a + i * .2)) ** 9 + .16 * np.abs(np.sin(2 * a)) ** 14
        frames.append(picture(np.select([r < .2 + beat, r < .3 + beat], [1, .93], .8), r < rays))
    strip = Image.new("RGBA", (N, N * len(frames)))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, N * i))
    return strip


SHAPES = {"arms": arms, "abyss": abyss, "throat": throat, "lid": lid, "core": core}


def build(g):
    for name, draw in SHAPES.items():
        path = ("textures", "item", "legendy", "portal", name + ".png")
        g.save(draw(), *path)
        if name == "core":
            g.write_json({"animation": {"frametime": 4}}, *path[:-1], name + ".png.mcmeta")
        g.write_json({
            "textures": {"t": "mchosting:item/legendy/portal/" + name},
            "elements": [{
                "from": [0, 0, 8], "to": [16, 16, 8], "shade": False, "light_emission": 15,
                "faces": {
                    "north": {"texture": "#t", "uv": [0, 0, 16, 16], "tintindex": 0},
                    "south": {"texture": "#t", "uv": [16, 0, 0, 16], "tintindex": 0},
                },
            }],
        }, "models", "item", "legendy", "portal", name + ".json", compact=True)
        g.write_json({"model": {
            "type": "minecraft:model", "model": "mchosting:item/legendy/portal/" + name,
            "tints": [{"type": "minecraft:dye", "default": -1}],
        }}, "items", "legendy", "portal", name + ".json")


def sheet(path):
    out = Image.new("RGBA", (len(SHAPES) * 264, 264), (40, 60, 90, 255))
    for i, draw in enumerate(SHAPES.values()):
        out.alpha_composite(draw().crop((0, 0, N, N)).resize((256, 256), Image.NEAREST), (i * 264 + 4, 4))
    out.save(path)


if __name__ == "__main__" and len(sys.argv) > 2 and sys.argv[1] == "sheet":
    sheet(sys.argv[2])
