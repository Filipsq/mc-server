"""The stage on which eggs of Legends hatch (HatchStage.java and its helpers in the plugin).

The stage stands right before the eyes of the player: a round dais, podiums with turning rings of runes, a shelf for
the second row, glows and sparks, the two halves of every egg and the glowing crack between them, and the plates with
the names. All of it is drawn here from scratch.

Conventions shared with the plugin (StagePart.java):
  * a model's middle (8, 8, 8) is where the display stands; whatever is round has a radius of one block (16 px), so
    the scale of the display is the radius in blocks. The top of a podium is y = 8;
  * flat lights look towards +z and are grey, the plugin dyes them. The game lights a surface by where it looks and
    is only fair to those that look up, so the plugin leans the lights back;
  * a picture cannot fade in the game, so what fades has a paler copy (`_b`, `_c`);
  * the game drops pixels with an alpha below 1/10, so the ends of soft edges are sprinkled instead.

`build(g)` writes `mchosting:legendy/scena/...` and the fonts `mchosting:legendy_scena/...`;
`python3 legendy_scena.py` does only that, `python3 legendy_scena.py 12 40` only the halves of these eggs.
"""

import json
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
RESOURCES = os.path.join(HERE, "..", "legendy", "src", "main", "resources", "jajka")
FOLDER = ("item", "legendy", "scena")
INTER = "/usr/share/fonts/opentype/inter/Inter-%s.otf"

GOLD, GOLD_LIGHT, GOLD_DARK = (229, 164, 66), (255, 214, 116), (158, 98, 44)
PURPLE, PURPLE_DARK = (92, 72, 134), (58, 44, 92)
NAVY, NAVY_DARK, SLATE = (38, 41, 74), (22, 24, 46), (52, 66, 92)


# ------------------------------------------------------------------------------------------------- pictures


def grid(n, m=None):
    """The place of every texel, -1..1 across and up, and its distance and direction from the middle."""
    m = m or n
    x, y = (np.arange(n) + .5) / n * 2 - 1, 1 - (np.arange(m) + .5) / m * 2
    u, v = np.meshgrid(x, y)
    return u, v, np.hypot(u, v), np.arctan2(v, u)


def smooth(x, lo, hi):
    t = np.clip((x - lo) / (hi - lo), 0, 1)
    return t * t * (3 - 2 * t)


BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 + 1 / 32


def light(alpha, lum=1.0):
    """A grey picture with a soft edge that the game can show."""
    h, w = alpha.shape
    alpha = np.clip(alpha, 0, 1)
    level = np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w]
    floor = 27 / 255
    alpha = np.where(alpha < floor, np.where(alpha / floor > level + .12, floor, 0), alpha)
    grey = np.round(np.clip(np.broadcast_to(lum, alpha.shape), 0, 1) * 255).astype(np.uint8)
    return Image.fromarray(np.dstack([grey] * 3 + [np.round(alpha * 255).astype(np.uint8)]), "RGBA")


def paint(lum_rgb, mask):
    return Image.fromarray(np.dstack([np.clip(np.round(lum_rgb), 0, 255).astype(np.uint8),
                                      np.where(mask, 255, 0).astype(np.uint8)]), "RGBA")


def shrink(image, n):
    """Smaller, without dark edges around the clear parts."""
    a = np.asarray(image).astype(float)
    a[..., :3] *= a[..., 3:] / 255
    k = image.width // n
    a = a.reshape(image.height // k, k, n, k, 4).mean(axis=(1, 3))
    a[..., :3] = np.where(a[..., 3:] > 0, a[..., :3] * 255 / np.maximum(a[..., 3:], 1), 0)
    return Image.fromarray(np.round(a).astype(np.uint8), "RGBA")


def noise(i, j, seed=0):
    n = (np.asarray(i, np.int64) * 374761393 + np.asarray(j, np.int64) * 668265263 + seed * 97531) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535.0


# ------------------------------------------------------------------------------------------------- lights


def glow(strength=1.0, n=256):
    _, _, r, _ = grid(n)
    t = np.clip(1 - r, 0, 1)
    return light(strength * (.62 * t ** 2.2 + .55 * np.exp(-(r / .26) ** 2)))


def blaze(n=512):
    """The burst itself: nothing can be seen through its middle."""
    _, _, r, _ = grid(n)
    return light(np.clip(1.55 * np.clip(1 - r, 0, 1) ** 1.7, 0, 1))


def flare(strength=1.0):
    u, v, _, _ = grid(256, 64)
    across = np.clip(1 - np.abs(u), 0, 1)
    thick = .10 + .42 * across ** 2.5
    return light(strength * across ** 1.1 * np.exp(-(v / thick) ** 2) * 1.05)


def ring(strength=1.0):
    _, _, r, _ = grid(256)
    line = np.exp(-((r - .945) / .016) ** 2)
    inner = .30 * smooth(r, .62, .94) * (r < .945)
    return light(strength * np.maximum(line, inner))


def rays(strength=1.0, seed=11, n=256):
    _, _, r, a = grid(n)
    rng = random.Random(seed)
    alpha = np.zeros_like(r)
    for k in range(22):
        middle = 2 * math.pi * (k + rng.uniform(-.3, .3)) / 22
        half, reach, power = rng.uniform(.022, .075), rng.uniform(.62, 1), rng.uniform(.45, 1)
        off = np.abs((a - middle + math.pi) % (2 * math.pi) - math.pi)
        alpha = np.maximum(alpha, power * np.clip(1 - off / half, 0, 1) ** .8 * np.clip(1 - r / reach, 0, 1) ** 1.1)
    return light(strength * alpha * smooth(r, .02, .14) * 1.1)


def beam(strength=1.0):
    """A column of light, brightest at its foot."""
    u, v, _, _ = grid(64, 256)
    h = (v + 1) / 2
    wide = .55 + .4 * h
    core = np.exp(-(u / (wide * .62)) ** 2)
    streaks = .82 + .18 * np.sin(u * 19) * np.sin(u * 7 + 1)
    return light(strength * .95 * core * streaks * (1 - h) ** .9 * smooth(h, 0, .03))


def spark():
    u, v, _, _ = grid(64)
    u, v = np.abs(u), np.abs(v)
    star = np.clip(1 - (u ** .52 + v ** .52), 0, 1)
    return light(np.clip(star * 5, 0, 1))


def comet():
    """A light with a tail, flying to the right."""
    u, v, _, _ = grid(128, 32)
    head = np.exp(-(((u - .74) / .13) ** 2 + (v / .55) ** 2))
    tail = np.clip((u + 1) / 1.74, 0, 1) ** 1.8 * (u < .8) * np.exp(-(v / (.08 + .5 * np.clip((u + 1) / 1.8, 0, 1))) ** 2)
    return light(np.clip(head * 1.3 + tail * .8, 0, 1))


def pool(strength=1.0):
    """Light that lies on the top of a podium."""
    _, _, r, _ = grid(128)
    return light(strength * np.clip(1 - r, 0, 1) ** 1.3 * .95)


def shadow():
    _, _, r, _ = grid(128)
    return light(.62 * (1 - smooth(r, .45, 1)), 0)


def sheet(middle, edge, lying=False):
    """Dims what is behind the stage, more towards the sides; it stands on the ground, and the lying one goes on there."""
    u, v, _, _ = grid(128, 16 if lying else 128)
    far = np.clip(np.hypot(u * 1.35, 0 if lying else (v + 1) * .7), 0, 1.4) / 1.4
    alpha = middle + (edge - middle) * smooth(far, .12, .95)
    # Between two steps of a byte the picture would show rings.
    speck = (noise(*np.meshgrid(np.arange(alpha.shape[1]), np.arange(alpha.shape[0]))) - .5) / 255
    return light(alpha + speck)


# How much of the view the frame's picture covers to the side and up, and how far its border is drawn out.
FRAME, FRAME_ENDS = (2.25, 1.55), (5.2, 2.5)


def frame(edge, n=128):
    """Dims what is beyond the stage, for screens that see more than usual: clear where the eggs are, darker and darker
    around them and evenly dark from before its border on."""
    u, v, _, _ = grid(n)
    return light(edge * smooth(np.hypot(u * FRAME[0] / 1.25, v * FRAME[1] / .85), .85, 1.75))


def endless(name, texture, side="south", half=(6, 6), ends=(24, 24), down=False):
    """A flat picture whose border is drawn out to the sides, and up and down when it stands, so that no screen
    sees where it ends. The pieces share their corners, so there is no gap between them."""
    wide, high = half
    across = ((8 - ends[0], 8 - wide, 0, .05), (8 - wide, 8 + wide, 0, 16), (8 + wide, 8 + ends[0], 15.95, 16))
    if side == "up":
        rows = ((8 - high, 8 + high, 0, 16),)
    else:
        rows = ((8 + high, 8 + ends[1], 0, .05), (8 - high, 8 + high, 0, 16))
        if down:
            rows += ((8 - ends[1], 8 - high, 15.95, 16),)
    parts = []
    for x0, x1, u0, u1 in across:
        for a0, a1, v0, v1 in rows:
            box = {"from": [x0, 8, a0], "to": [x1, 8, a1]} if side == "up" else {"from": [x0, a0, 8], "to": [x1, a1, 8]}
            parts.append({**box, "light_emission": 15,
                          "faces": {side: {"texture": "#t", "uv": [u0, v0, u1, v1], "tintindex": 0}}})
    return {"textures": {"t": name_of(texture)}, "elements": parts}


def turned(cx, cy, r, degrees):
    a = math.radians(degrees)
    return cx + r * math.cos(a), cy + r * math.sin(a)


def runes(which, n=256):
    """Rings of thin lines with marks: they turn over the top of a podium."""
    k = 4
    size = n * k
    image = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    d = ImageDraw.Draw(image)
    c, unit = size / 2, size / 2
    white = (255, 255, 255, 255)

    def circle(r, w):
        d.ellipse((c - r * unit, c - r * unit, c + r * unit, c + r * unit), outline=white, width=round(w * unit))

    def polygon(sides, r, turn, w, step=1):
        points = [turned(c, c, r * unit, turn + 360 * i / sides) for i in range(sides)]
        for i in range(sides):
            d.line((points[i], points[(i + step) % sides]), fill=white, width=round(w * unit))

    rng = random.Random(5 + which)
    if which == 0:
        circle(.985, .016)
        circle(.90, .009)
        circle(.70, .010)
        for i in range(24):
            a = 15 * i
            if i % 3 == 0:
                for t in range(-3, 4):
                    p, q = turned(c, c, .925 * unit, a + t * .8), turned(c, c, .985 * unit, a + t * .8)
                    d.line((p, q), fill=white, width=round(.018 * unit))
            else:
                p, q = turned(c, c, .90 * unit, a), turned(c, c, .94 * unit, a)
                d.line((p, q), fill=white, width=round(.012 * unit))
        # Little letters between the outer circles.
        for i in range(8):
            a = 45 * i + 22.5
            for t in range(4):
                b = a + (t - 1.5) * 4.6
                p, q = turned(c, c, .925 * unit, b), turned(c, c, (.955 + .012 * rng.random()) * unit, b + 1.2)
                d.line((p, q), fill=white, width=round(.012 * unit))
                p, q = turned(c, c, .94 * unit, b - 1), turned(c, c, .94 * unit, b + 1.6)
                d.line((p, q), fill=white, width=round(.010 * unit))
        polygon(7, .70, 12, .008)
        polygon(7, .70, 12, .006, 3)
    else:
        circle(.84, .014)
        circle(.78, .007)
        circle(.50, .010)
        for i in range(36):
            p, q = turned(c, c, .78 * unit, 10 * i), turned(c, c, (.84 if i % 3 == 0 else .805) * unit, 10 * i)
            d.line((p, q), fill=white, width=round((.03 if i % 9 == 0 else .010) * unit))
        for turn in (0, 45):
            polygon(4, .78, turn, .008)
        polygon(3, .50, 90, .008)
        polygon(3, .50, 270, .008)
    a = np.asarray(shrink(image, n))[..., 3] / 255.0
    return light(np.clip(a * 1.35, 0, 1))


# ------------------------------------------------------------------------------------------------- stone and wood


def facets(sides, u, v):
    """How far a texel is from the middle, measured to the sides of a polygon (1 = on its edge's circle)."""
    step = 2 * math.pi / sides
    a = np.arctan2(v, u)
    # A side of the polygon looks along +z of the model, which is down in the picture.
    off = (a + math.pi / 2 + step / 2) % step - step / 2
    return np.hypot(u, v) * np.cos(off) / math.cos(step / 2)


def podium_top(n=256):
    u, v, _, a = grid(n)
    r = facets(16, u, v)
    lum = np.zeros((n, n, 3))
    lum[:] = (26, 30, 52)
    lum += np.array((16, 20, 34)) * np.clip(1 - r, 0, 1)[..., None]
    # Panels cut into the stone, two rings of them.
    seam = np.abs((a / (2 * math.pi) * 16) % 1 - .5) > .5 - .02 / np.maximum(r, .1)
    lum[(r > .44) & (r < .80) & seam] = (17, 19, 36)
    lum[np.abs(r - .44) < .010] = (17, 19, 36)
    lum[np.abs(r - .455) < .006] = (56, 62, 96)
    lum[np.abs(r - .80) < .010] = (17, 19, 36)
    # The golden rim: a light outer edge, a warm middle, a dark inner step.
    for lo, hi, color in ((.835, .86, GOLD_DARK), (.86, .885, PURPLE), (.885, .91, PURPLE_DARK), (.91, .935, GOLD_DARK),
                          (.935, .975, GOLD), (.975, 1.01, GOLD_LIGHT)):
        lum[(r >= lo) & (r < hi)] = color
    i, j = np.meshgrid(np.arange(n) // 2, np.arange(n) // 2)
    lum *= (.96 + .08 * noise(i, j, 3))[..., None]
    return paint(lum, r <= 1)


def podium_step(n=256):
    """The lower, wider ring that the podium stands on."""
    u, v, _, a = grid(n)
    r = facets(16, u, v)
    lum = np.zeros((n, n, 3))
    lum[:] = SLATE
    seam = np.abs((a / (2 * math.pi) * 16) % 1 - .5) > .485
    lum[seam] = (38, 48, 72)
    lum[r < .915] = (24, 28, 48)
    lum[r > .975] = (84, 104, 138)
    i, j = np.meshgrid(np.arange(n) // 2, np.arange(n) // 2)
    lum *= (.95 + .10 * noise(i, j, 4))[..., None]
    return paint(lum, (r <= 1) & (r > .8))


def rows(bands, w, h, seed=0, edge=True):
    """A picture of level bands, given from the top as (rows, colour), with slightly lighter upper edges."""
    out = np.zeros((h, w, 3))
    y = 0
    for tall, color in bands:
        out[y:y + tall] = color
        if tall > 2:
            out[y] = np.minimum(np.array(color) * 1.22, 255)
            out[y + tall - 1] = np.array(color) * .82
        y += tall
    assert y == h, (y, h)
    i, j = np.meshgrid(np.arange(w) // 2, np.arange(h) // 2)
    out *= (.95 + .10 * noise(i, j, seed))[..., None]
    if edge:
        out[:, 0] *= 1.12
        out[:, -1] *= .86
    return paint(out, np.ones((h, w), bool))


def podium_side():
    return rows(((3, GOLD_LIGHT), (3, GOLD), (2, GOLD_DARK), (10, (104, 82, 150)), (2, PURPLE_DARK), (3, GOLD_LIGHT),
                 (3, GOLD), (2, GOLD_DARK), (4, NAVY_DARK)), 48, 32, 7)


def podium_foot():
    return rows(((3, (96, 118, 154)), (15, (62, 78, 108)), (6, (44, 56, 82))), 48, 24, 8)


def dais(n=512):
    """The round floor of the stage: slabs of lavender stone inside a navy ring with golden lines."""
    u, v, r, a = grid(n)
    lum = np.zeros((n, n, 3))
    tones = np.array([(150, 140, 166), (138, 129, 158), (163, 153, 176), (128, 124, 152), (146, 134, 158)], float)
    # Slabs in courses, each course shifted, joints two texels wide.
    course = 40
    y = np.arange(n)
    row = y // course
    for k in range(n // course + 1):
        rng = random.Random(100 + k)
        x, first = -rng.randrange(60), True
        while x < n:
            wide = rng.choice((56, 64, 72, 84))
            x0, x1 = max(0, x), min(n, x + wide)
            band = np.where(row == k)[0]
            if x1 > x0 and len(band):
                y0, y1 = band[0], band[-1] + 1
                color = tones[rng.randrange(len(tones))] * rng.uniform(.95, 1.05)
                lum[y0:y1, x0:x1] = color
                lum[y0:min(y1, y0 + 2), x0:x1] = color * 1.09
                lum[y0:y1, x0:min(x1, x0 + 2)] = color * 1.07
                lum[max(y0, y1 - 2):y1, x0:x1] = color * .66
                lum[y0:y1, max(x0, x1 - 2):x1] = color * .70
                for _ in range(2):      # chips
                    cx, cy = rng.randrange(x0, x1), rng.randrange(y0, y1)
                    lum[cy:cy + 4, cx:cx + rng.choice((6, 10, 14))] = color * .86
            x += wide
    i, j = np.meshgrid(np.arange(n) // 4, np.arange(n) // 4)
    lum *= (.955 + .09 * noise(i, j, 21))[..., None]

    def line(lo, hi, color, dashes=0):
        ring_ = (r >= lo) & (r < hi)
        if dashes:
            ring_ &= (a / (2 * math.pi) * dashes) % 1 < .72
        lum[ring_] = color
    line(.600, .612, (196, 158, 102))
    line(.625, .690, (52, 45, 82))
    line(.640, .675, (60, 52, 94))
    line(.690, .706, GOLD)
    line(.702, .706, GOLD_DARK)
    line(.905, .915, GOLD_DARK)
    line(.915, .932, GOLD)
    line(.932, .982, (52, 45, 82))
    line(.982, 1.0, GOLD_LIGHT)
    lum *= (1.06 - .20 * smooth(r, .25, .9))[..., None]
    return paint(lum, r <= 1)


def shelf_front(w=192, h=80):
    """The front of the shelf under the second row: planks of navy and plum with golden pins."""
    lum = np.zeros((h, w, 3))
    plank = 16
    for k in range(w // plank):
        color = np.array(((56, 50, 88), (56, 50, 88), (104, 78, 108), (62, 56, 96))[k % 4 if k % 6 != 5 else 2], float)
        lum[:, k * plank:(k + 1) * plank] = color
        lum[:, k * plank] = color * 1.18
        lum[:, (k + 1) * plank - 1] = color * .70
        lum[8:11, k * plank + 2:(k + 1) * plank - 2] = GOLD_LIGHT
        lum[11, k * plank + 2:(k + 1) * plank - 2] = GOLD_DARK
    lum[:5] = np.array(NAVY_DARK) * 1.1
    lum[-7:] = np.array((40, 36, 66))
    lum[-7] = (86, 78, 128)
    lum *= (1.06 - .22 * np.arange(h)[:, None] / h)[..., None]
    i, j = np.meshgrid(np.arange(w) // 2, np.arange(h) // 2)
    lum *= (.95 + .10 * noise(i, j, 31))[..., None]
    return paint(lum, np.ones((h, w), bool))


def shelf_edge():
    return rows(((2, (150, 128, 196)), (8, (100, 82, 148)), (2, PURPLE_DARK), (2, GOLD_LIGHT), (5, GOLD),
                 (2, GOLD_DARK), (3, NAVY_DARK)), 192, 24, 9, edge=False)


def shelf_top(w=192, h=64):
    lum = np.zeros((h, w, 3))
    lum[:] = (112, 95, 156)
    i, j = np.meshgrid(np.arange(w), np.arange(h))
    lum[(i % 48) < 1] = (92, 78, 134)
    lum[(i % 48) == 1] = (126, 108, 170)
    lum[-6:-4] = GOLD
    lum[-3:] = (140, 120, 186)
    lum *= (.955 + .09 * noise(i // 2, j // 2, 33))[..., None]
    return paint(lum, np.ones((h, w), bool))


# ------------------------------------------------------------------------------------------------- models


ALL = [0, 0, 16, 16]


def plane(name, texture, tint=True, half=None, side="south", y=8):
    """A flat picture through the middle, looking to one side."""
    w, h = half or (16, 16)
    if side == "up":
        box = {"from": [8 - w, y, 8 - h], "to": [8 + w, y, 8 + h]}
    else:
        box = {"from": [8 - w, 8 - h, 8], "to": [8 + w, 8 + h, 8]}
    face = {"texture": "#t", "uv": ALL}
    if tint:
        face["tintindex"] = 0
    return {"textures": {"t": name_of(texture)}, "elements": [{**box, "light_emission": 15, "faces": {side: face}}]}


def name_of(texture):
    return "mchosting:" + "/".join(FOLDER) + "/" + texture


def write(g, name, model, tint=False):
    g.write_json(model, "models", *FOLDER, *(name + ".json").split("/"), compact=True)
    item = {"type": "minecraft:model", "model": name_of(name)}
    if tint:
        item["tints"] = [{"type": "minecraft:dye", "default": -1}]
    g.write_json({"model": item}, "items", *FOLDER[1:], *(name + ".json").split("/"))


def drum(radius, y0, y1, texture, sides=16):
    """The outside of a prism; every box carries two sides that look away from each other."""
    out = []
    apothem, half = radius * math.cos(math.pi / sides), radius * math.sin(math.pi / sides)
    for k in range(sides // 2):
        face = {"texture": texture, "uv": ALL}
        box = {"from": [round(8 - half, 3), y0, round(8 - apothem, 3)], "to": [round(8 + half, 3), y1, round(8 + apothem, 3)],
               "faces": {"north": face, "south": face}}
        if k:
            box["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 360 / sides * k}
        out.append(box)
    return out


# Must match StagePart.java: the podium's foot is this far below its top, for a radius of one block.
PODIUM_TALL = 6.4 / 16


def podium():
    flat = lambda t, y, r: {"from": [8 - r, y, 8 - r], "to": [8 + r, y, 8 + r],
                            "faces": {"up": {"texture": t, "uv": ALL}}}
    inner = 14.4
    return {"textures": {"top": name_of("podest_gora"), "side": name_of("podest_bok"), "step": name_of("podest_stopien"),
                         "foot": name_of("podest_dol")},
            "elements": [flat("#top", 8, inner), flat("#step", 4.8, 16)] + drum(inner, 4.8, 8, "#side")
            + drum(16, 1.6, 4.8, "#foot")}


def dais_model():
    names = ("a", "b", "c", "d")
    boxes = []
    for i, name in enumerate(names):
        x, z = -16 + 24 * (i % 2), -16 + 24 * (i // 2)
        boxes.append({"from": [x, 8, z], "to": [x + 24, 8, z + 24], "faces": {"up": {"texture": "#" + name, "uv": ALL, "tintindex": 0}}})
    return {"textures": {n: name_of("scena_" + n) for n in names}, "elements": boxes}


def shelf():
    """One piece of the shelf, three blocks wide: its top is y = 8, its front is z = 8, it goes back one block."""
    face = lambda texture, uv=ALL: {"texture": texture, "uv": uv, "tintindex": 0}
    side, edge = face("#front", [0, 0, 5.333, 16]), face("#edge", [0, 0, 5.333, 16])
    return {"textures": {"front": name_of("polka_przod"), "edge": name_of("polka_brzeg"), "top": name_of("polka_gora")},
            "elements": [
                {"from": [-16, 4, -8.75], "to": [32, 8, 8],
                 "faces": {"south": face("#edge"), "up": face("#top"), "east": edge, "west": edge}},
                {"from": [-15.5, -12, -8], "to": [31.5, 4, 7.25], "faces": {"south": face("#front"), "east": side, "west": side}}]}


def cube():
    faces = {f: {"texture": "#t", "uv": ALL, "tintindex": 0} for f in ("north", "south", "east", "west", "up", "down")}
    return {"textures": {"t": name_of("kostka")}, "elements": [
        {"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 15, "faces": faces}]}


def crystals():
    """Three cut gems in the turquoise of the crystals ◆: what the Ultimate egg gives most often."""
    boxes = []
    for x, z, foot, r, crown, tip, rz in ((8, 8, 1.2, 4.3, 3.0, 8.2, 0), (2.9, 9.0, .6, 2.7, 1.9, 5.2, 13), (13.1, 9.0, .6, 2.7, 1.9, 5.2, -13)):
        gem(boxes, (x, foot + tip, z), r, crown, tip, rz)
    return {"textures": {"t": name_of("krysztaly")}, "elements": boxes}


GEM_SIDES = 8


def gem(boxes, middle, r, crown, tip, tilt):
    """A cut gem with its girdle around {@code middle}: a flat table, sloping sides and a point below, every facet a thin sheet."""
    half = math.pi / GEM_SIDES
    table, apothem = r * .62, math.cos(half)

    def facet(k, y0, r0, y1, r1, column):
        # A sheet from the edge at y0 to the edge at y1; its picture is clear beside the facet.
        d0, d1 = r0 * apothem, r1 * apothem
        lean = math.atan2(d1 - d0, y1 - y0)
        wide = max(r0, r1) * math.sin(half)
        low, far = y0 * math.cos(lean) + d0 * math.sin(lean), d0 * math.cos(lean) - y0 * math.sin(lean)
        long = math.hypot(d1 - d0, y1 - y0)
        turn = 2 * half * k
        shade = GEM_SHADES[k % GEM_SIDES]
        # The turns go x, y, z; the tilt of the whole gem comes last.
        boxes.append({"from": [round(middle[0] - wide, 3), round(middle[1] + low, 3), round(middle[2] + far, 3)],
                      "to": [round(middle[0] + wide, 3), round(middle[1] + low + long, 3), round(middle[2] + far, 3)],
                      "rotation": {"origin": list(middle), "x": round(math.degrees(lean), 3), "y": round(math.degrees(turn), 3), "z": tilt},
                      "light_emission": 15,
                      "faces": {"south": {"texture": "#t", "uv": [column * 4, shade * 4, column * 4 + 4, shade * 4 + 4]}}})
    for k in range(GEM_SIDES):
        facet(k, 0, r, crown, table, 0)
        facet(k, -tip, 0.001, 0, r, 1)
    top = table * apothem
    boxes.append({"from": [round(middle[0] - top, 3), round(middle[1] + crown, 3), round(middle[2] - top, 3)],
                  "to": [round(middle[0] + top, 3), round(middle[1] + crown, 3), round(middle[2] + top, 3)],
                  "rotation": {"origin": list(middle), "x": 0, "y": 0, "z": tilt}, "light_emission": 15,
                  "faces": {"up": {"texture": "#t", "uv": [8, 0, 12, 4]}}})


# Which row of the picture a side of the gem has: no two neighbours are as bright.
GEM_SHADES = (0, 2, 1, 3, 2, 3, 1, 2)


def crystal_skin(n=64):
    """Rows: four shades. Columns: a side of the crown, a side of the point, the table."""
    shades = [((214, 255, 255), (150, 255, 255)), ((150, 255, 255), (96, 246, 255)), ((108, 246, 255), (62, 222, 250)), ((78, 226, 250), (40, 196, 236))]
    out = np.zeros((4 * n, 4 * n, 4))
    u, v = np.meshgrid((np.arange(n) + .5) / n * 2 - 1, (np.arange(n) + .5) / n)
    for row, (top, bottom) in enumerate(shades):
        for column in range(3):
            if column == 2:
                q = (np.arange(n) + .5) / n * 2 - 1
                a, b = np.abs(u), np.abs(q[:, None] * np.ones(n))
                edge = 1 - np.maximum(np.maximum(a, b), (a + b) / math.sqrt(2) / math.cos(math.pi / 8) * math.cos(math.pi / 8))
                t = np.clip(.5 + .5 * (u * .6 + v - .5), 0, 1)
                top, bottom = (222, 255, 255), (160, 250, 255)
            else:
                width = .62 + .38 * v if column == 0 else 1 - v
                edge = width - np.abs(u)
                t = v if column == 0 else .25 + .75 * v
            color = np.array(top) * (1 - t[..., None]) + np.array(bottom) * t[..., None]
            color = np.where((edge < 2.2 / n * (1 if column < 2 else 1))[..., None], np.minimum(color * 1.0 + 70, 255), color)
            cell = np.dstack([color, np.where(edge > -1.0 / n, 255, 0)])
            out[row * n:row * n + n, column * n:column * n + n] = cell
    return Image.fromarray(np.clip(np.round(out), 0, 255).astype(np.uint8), "RGBA")


# ------------------------------------------------------------------------------------------------- the halves of eggs


CUT, TEETH, WAVES = 8.3, 1.25, 9     # px over the model's floor, up and down, teeth around the egg


def cut(theta):
    """Height of the crack in a direction from the egg's axis (radians)."""
    t = (theta / (2 * math.pi) * WAVES) % 1
    saw = 4 * abs(t - .5) - 1
    # Not every tooth is equally large.
    k = math.floor(theta / (2 * math.pi) * WAVES) % WAVES
    size = (1, .72, .95, .6, 1, .8, .66, .95, .75)[k]
    return CUT + TEETH * saw * size


def crack_strip(stage, n=512, h=48):
    """The crack, unrolled: its bright core and the light around it. The front of the egg is the middle."""
    theta = ((np.arange(n) + .5) / n * 2 - 1) * math.pi
    y = CUT + 2 * TEETH * 1.6 * (.5 - (np.arange(h) + .5) / h)
    line = np.array([cut(t) for t in theta])
    slope = np.abs(np.gradient(line, theta[1] - theta[0])) / 5.6
    off = np.abs(y[:, None] - line[None, :]) / np.sqrt(1 + slope ** 2)[None, :]
    reach = (.20, .52, 1.2)[stage]
    ends = np.clip((reach - np.abs(theta) / math.pi) / .07, 0, 1)[None, :]
    wide = (.16, .22, .30)[stage]
    core = np.clip((wide * ends - off) / .06, 0, 1)
    halo = np.clip(1 - off / ((.8, 1.05, 1.4)[stage] * np.maximum(ends, .01)), 0, 1) ** 1.6 * (ends > 0) * .8
    return core, halo


def crack_picture(stage):
    core, halo = crack_strip(stage)
    a = np.vstack([np.asarray(light(core)), np.asarray(light(halo))])
    return Image.fromarray(a, "RGBA")


class Shell:
    """What of an egg's shell looks to each side around the crack."""

    def __init__(self, egg, eggs):
        self.egg, self.eggs = egg, eggs
        self.unit = eggs.SHRINK

    def height(self, row):
        return self.eggs.BASE + row * self.unit

    def columns(self, k, row):
        """Runs of equal depth on side k at a row of cells: (first column, last column + 1, depth)."""
        runs = []
        for h in range(16):
            hit = np.where(self.egg.local[k][h, row, :])[0]
            depth = int(hit.max()) + 1 if len(hit) else 0
            if depth and runs and runs[-1][2] == depth and runs[-1][1] == h:
                runs[-1][1] = h + 1
            elif depth:
                runs.append([h, h + 1, depth])
        return runs

    def spot(self, k, h, depth):
        """A point of side k, column edge h and depth: x and z in the finished model."""
        a, d = (h - 8) * self.unit, (depth - 8) * self.unit
        return [(8 + a, 8 + d), (8 + d, 8 - a), (8 - a, 8 - d), (8 - d, 8 + a)][k]

    def wall(self, k, h0, h1, depth, y0, y1, out=0.0):
        """A flat box on side k."""
        depth += out / self.unit
        (xa, za), (xb, zb) = self.spot(k, h0, depth), self.spot(k, h1, depth)
        return ([round(min(xa, xb), 3), round(y0, 3), round(min(za, zb), 3)],
                [round(max(xa, xb), 3), round(y1, 3), round(max(za, zb), 3)])

    def theta(self, k, h, depth):
        x, z = self.spot(k, h, depth)
        return math.atan2(x - 8, z - 8)


def halves(number, egg, eggs, model):
    """The lower and the upper half of an egg's model, and the three stages of its crack."""
    shell = Shell(egg, eggs)
    lo, hi = CUT - TEETH, CUT + TEETH
    first = next(r for r in range(16) if shell.height(r + 1) > lo)
    last = next(r for r in range(16) if shell.height(r + 1) >= hi)
    inner = {"texture": "#in", "uv": [0, 0, 8, 8]}
    dark = {"texture": "#in", "uv": [8, 0, 16, 16]}
    parts = {"dol": [], "gora": []}
    boxes = len(egg_shell(eggs, egg))
    for i, e in enumerate(model["elements"]):
        y0, y1 = e["from"][1], e["to"][1]
        if "rotation" in e or y1 <= lo or y0 >= hi:
            middle = (y0 + y1) / 2
            parts["gora" if middle > CUT else "dol"].append(e)
            continue
        for part, a, b in (("dol", y0, lo if i < boxes else CUT), ("gora", hi if i < boxes else CUT, y1)):
            if b - a < .05:
                continue
            faces = {}
            for name, face in e["faces"].items():
                if (name == "up" and part == "dol") or (name == "down" and part == "gora"):
                    continue
                uv = list(face["uv"])
                if name not in ("up", "down"):
                    v0, v1 = uv[1], uv[3]
                    uv[1], uv[3] = v0 + (v1 - v0) * (y1 - b) / (y1 - y0), v0 + (v1 - v0) * (y1 - a) / (y1 - y0)
                    uv = [round(x, 4) for x in uv]
                faces[name] = {**face, "uv": uv}
            if i < boxes:
                faces["up" if part == "dol" else "down"] = inner
            if faces:
                parts[part].append({**e, "from": [e["from"][0], round(a, 3), e["from"][2]],
                                    "to": [e["to"][0], round(b, 3), e["to"][2]], "faces": faces})
    # The teeth: a strip of shell for every column of cells, cut off at the crack.
    names, back = ("south", "east", "north", "west"), ("north", "west", "south", "east")
    for k in range(4):
        for row in range(first, last + 1):
            bottom, top = max(lo, shell.height(row)), min(hi, shell.height(row + 1))
            if top - bottom < .02:
                continue
            for h0, h1, depth in shell.columns(k, row):
                for h in range(h0, h1):
                    edge = cut(shell.theta(k, h + .5, depth))
                    for part, a, b in (("dol", bottom, min(top, edge)), ("gora", max(bottom, edge), top)):
                        if b - a < .03:
                            continue
                        start, end = shell.wall(k, h, h + 1, depth, a, b)
                        v = lambda y: (eggs.BASE + 14 - y) / shell.unit * eggs.TEX
                        uv = egg._view_uv(names[k], h * eggs.TEX, v(b), (h + 1) * eggs.TEX, v(a))
                        parts[part].append({"from": start, "to": end, "faces": {
                            names[k]: {"texture": "#t", "uv": [round(x, 4) for x in uv]}, back[k]: dark}})
    crack = []
    for k in range(4):
        # The shell is widest around the crack, one row of cells tells its shape there.
        row = min(range(first, last + 1), key=lambda r: abs(shell.height(r + .5) - CUT))
        reach = TEETH * 1.6
        for h0, h1, depth in shell.columns(k, row):
            u = lambda h: 8 + shell.theta(k, h, depth) / math.pi * 8
            u0, u1 = u(h0), u(h1)
            if k == 2:      # behind the egg the direction jumps from one half turn to the other
                if h0 < 8 < h1:
                    spans = ((h0, 8, u0, 16), (8, h1, 0, u1))
                else:
                    spans = ((h0, h1, u0, u1),)
            else:
                spans = ((h0, h1, u0, u1),)
            for a, b, ua, ub in spans:
                for out, v0, tint in ((.30, 8, 0), (.36, 0, None)):
                    start, end = shell.wall(k, a, b, depth, CUT - reach, CUT + reach, out)
                    face = {"texture": "#t", "uv": [round(ua, 3), v0, round(ub, 3), v0 + 8]}
                    if tint is not None:
                        face["tintindex"] = tint
                    crack.append({"from": start, "to": end, "light_emission": 15, "faces": {names[k]: face}})
    skin = model["textures"]["t"]
    return ({part: {"textures": {"t": skin, "in": name_of("skorupka")}, "elements": e} for part, e in parts.items()},
            crack)


def egg_shell(eggs, egg):
    return egg._shell_elements()


def shell_inside():
    """Left: the light in the egg. Right: the inner side of the shell."""
    u, v, _, _ = grid(16)
    lum = np.zeros((16, 16, 3))
    lum[:, :8] = (255, 246, 214)
    lum[:, 8:] = (120, 104, 132)
    lum[8:, 8:] = (92, 80, 108)
    return paint(lum, np.ones((16, 16), bool))


def egg_parts(g, only=None):
    import legendy_eggs as eggs
    import legendy_eggs_art as art
    for number in range(len(art.RECIPES) * eggs.PER_REGION):
        if only and number not in only:
            continue
        egg = art.make(number)
        elements, _ = egg.build()
        key = "mchosting:item/legendy/jajka/egg" + str(number)
        parts, crack = halves(number, egg, eggs, {"textures": {"t": key}, "elements": elements})
        for part, model in parts.items():
            write(g, f"{part}/{number}", model)
        for stage in range(3):
            write(g, f"rysa{stage}/{number}", {"textures": {"t": name_of("rysa%d" % stage)}, "elements": crack}, tint=True)


# ------------------------------------------------------------------------------------------------- letters


LETTERS = ("ABCDEFGHIJKLMNOPQRSTUVWXYZĄĆĘŁŃÓŚŹŻ" "abcdefghijklmnopqrstuvwxyząćęłńóśźż" "0123456789" " .,:!?'-–/×+%()•▲„”")
# Every glyph is this much wider than its letter (outline on both sides and the pixel the game adds); BACK takes it back.
BACK = "\uf800"
PLATES, PLATE = "\ue000", (240, 66)
# The colours of the ranks, as in Rank.java: from common to Ultimate.
SIZES = {"duzy": ("Black", 58, 4), "sredni": ("Black", 33, 2), "maly": ("Black", 19, 1), "liczby": ("Black", 31, 0)}


def letters(name):
    """One size of the letters: a picture with a cell for each, its font file, and how wide each letter is."""
    weight, size, rim = SIZES[name]
    chars = "×0123456789" if name == "liczby" else LETTERS     # the numbers lie on a chip and have no outline
    font = ImageFont.truetype(INTER % weight, size)
    ascent, descent = font.getmetrics()
    top = math.ceil(ascent * .98)       # accents over capital letters still fit
    cell_h = top + math.ceil(descent * .9) + 2 * rim
    widths = {c: round(font.getlength(c)) for c in chars}
    slack = 4                           # some letters reach over their own width
    extra = 2 * rim + slack + 1
    cell_w = max(widths.values()) + 2 * rim + slack + 2
    across = 16
    down = -(-len(chars) // across)
    image = Image.new("RGBA", (across * cell_w, down * cell_h), (0, 0, 0, 0))
    for i, c in enumerate(chars):
        cell = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
        d = ImageDraw.Draw(cell)
        at = (rim, rim + top)
        if c != " ":
            if name == "duzy":
                d.text((at[0], at[1] + 3), c, font=font, anchor="ls", fill=(14, 12, 34, 255), stroke_width=rim,
                       stroke_fill=(14, 12, 34, 255))
            d.text(at, c, font=font, anchor="ls", fill=(255, 255, 255, 255), stroke_width=rim, stroke_fill=(14, 12, 34, 255))
            d.text(at, c, font=font, anchor="ls", fill=(255, 255, 255, 255))
        # The game takes a letter's width from its last column that is not fully clear: this pixel is, almost.
        x = widths[c] + 2 * rim + slack - 1
        if cell.getpixel((x, 0))[3] == 0:
            cell.putpixel((x, 0), (255, 255, 255, 1))
        assert not np.asarray(cell)[:, x + 1:, 3].any(), (name, c)
        image.paste(cell, (i % across * cell_w, i // across * cell_h))
    lines = [chars[i:i + across].ljust(across, "\0") for i in range(0, len(chars), across)]
    file = {"providers": [
        {"type": "space", "advances": {BACK: -extra}},
        {"type": "bitmap", "file": "mchosting:font/legendy_scena/%s.png" % name, "height": cell_h, "ascent": rim + top,
         "chars": lines}]}
    return image, file, widths


RANKS = (0xDDE6F5, 0x7DF58C, 0x63E6F7, 0xC08BFF, 0xFFC83D, 0xFF6B6B, 0xFF7AD1, 0xFFD86B)


def rounded(size, radius, fill, outline, width, k=4):
    image = Image.new("RGBA", (size[0] * k, size[1] * k), (0, 0, 0, 0))
    ImageDraw.Draw(image).rounded_rectangle((0, 0, size[0] * k - 1, size[1] * k - 1), radius * k, fill, outline, width * k)
    return shrink(image, size[0])


def plates():
    """A dark plate for every rank, and the pieces of a small label that can have any width."""
    w, h = PLATE
    image = Image.new("RGBA", (w, h * len(RANKS)), (0, 0, 0, 0))
    for i, color in enumerate(RANKS):
        rim = (color >> 16, color >> 8 & 255, color & 255, 255)
        plate = Image.new("RGBA", PLATE, (0, 0, 0, 0))
        plate.alpha_composite(rounded((w, h - 4), 15, (8, 9, 24, 255), None, 0), (0, 4))
        plate.alpha_composite(rounded((w, h - 4), 15, (15, 18, 40, 255), rim, 2))
        image.paste(plate, (0, i * h))
    return image


LABEL = 34


def label(color):
    """The left end, the middle (16 px) and the right end of a label."""
    whole = rounded((64, LABEL), 9, (15, 18, 40, 255), color, 2)
    image = Image.new("RGBA", (48, LABEL), (0, 0, 0, 0))
    image.paste(whole.crop((0, 0, 16, LABEL)), (0, 0))
    image.paste(whole.crop((24, 0, 40, LABEL)), (16, 0))
    image.paste(whole.crop((48, 0, 64, LABEL)), (32, 0))
    return image


def chip():
    """The same three pieces of a filled label, for how many eggs there are; white, so it takes any colour."""
    whole = rounded((64, LABEL), 9, (255, 255, 255, 255), None, 0)
    image = Image.new("RGBA", (48, LABEL), (0, 0, 0, 0))
    for i, x in enumerate((0, 24, 48)):
        image.paste(whole.crop((x, 0, x + 16, LABEL)), (i * 16, 0))
    return image


def header_star(n=30):
    image = np.asarray(spark().resize((n, n), Image.LANCZOS))[..., 3] / 255.0
    return light(np.clip(image * 1.4, 0, 1))


def lines_of_light(w=64, h=9):
    """The thin line with a diamond at its end, beside the heading; the second one is mirrored."""
    u, v = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    a = np.where(np.abs(v - h / 2) < 1, 1.0, 0)
    a = np.maximum(a, (np.abs(u - 5) + np.abs(v - h / 2) < 4.4).astype(float))
    one = np.asarray(light(a))
    return Image.fromarray(np.hstack([one, one[:, ::-1]]), "RGBA")


def fonts(g):
    metrics = ["# How wide the letters of the hatching stage are, in pixels (generated by resourcepack/legendy_scena.py):",
               "# size, then letter and width in turn."]
    for name in SIZES:
        image, file, widths = letters(name)
        g.save(image, "textures", "font", "legendy_scena", name + ".png")
        g.write_json(file, "font", "legendy_scena", name + ".json", compact=True)
        metrics.append(name + " " + " ".join("%04x %d" % (ord(c), w) for c, w in widths.items()))
    g.save(plates(), "textures", "font", "legendy_scena", "tabliczki.png")
    chars = [chr(ord(PLATES) + i) for i in range(len(RANKS))]
    providers = [{"type": "space", "advances": {BACK: -1}},
                 {"type": "bitmap", "file": "mchosting:font/legendy_scena/tabliczki.png", "height": PLATE[1], "ascent": 0,
                  "chars": chars}]
    code = 0xe010
    sheets = [(rank_rgb(c), "etykieta%d" % i) for i, c in enumerate(RANKS)]
    for color, name in sheets:
        g.save(label(color), "textures", "font", "legendy_scena", name + ".png")
        providers.append({"type": "bitmap", "file": "mchosting:font/legendy_scena/%s.png" % name, "height": LABEL,
                          "ascent": 0, "chars": ["".join(chr(code + j) for j in range(3))]})
        code += 4
    g.save(chip(), "textures", "font", "legendy_scena", "zeton.png")
    providers.append({"type": "bitmap", "file": "mchosting:font/legendy_scena/zeton.png", "height": LABEL, "ascent": 0,
                      "chars": ["\ue044\ue045\ue046"]})
    g.save(header_star(), "textures", "font", "legendy_scena", "gwiazdka.png")
    g.save(lines_of_light(), "textures", "font", "legendy_scena", "linie.png")
    providers.append({"type": "bitmap", "file": "mchosting:font/legendy_scena/gwiazdka.png", "height": 30, "ascent": 0,
                      "chars": ["\ue040"]})
    providers.append({"type": "bitmap", "file": "mchosting:font/legendy_scena/linie.png", "height": 9, "ascent": 0,
                      "chars": ["\ue041\ue042"]})
    g.write_json({"providers": providers}, "font", "legendy_scena", "tabliczki.json", compact=True)
    with open(os.path.join(RESOURCES, "litery.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(metrics) + "\n")


def rank_rgb(color):
    return color >> 16, color >> 8 & 255, color & 255, 255


# ------------------------------------------------------------------------------------------------- output


LIGHTS = {
    "blask": lambda: glow(n=512), "blask_b": lambda: glow(.62), "blask_c": lambda: glow(.32),
    "blysk": lambda: blaze(), "smuga": lambda: flare(), "smuga_b": lambda: flare(.5),
    "promienie": lambda: rays(), "promienie_b": lambda: rays(.5, n=256),
    "fala": lambda: ring(), "fala_b": lambda: ring(.6), "fala_c": lambda: ring(.3), "iskra": lambda: spark(), "kometa": lambda: comet(),
    "slup": lambda: beam(), "slup_b": lambda: beam(.5),
}
SHAPES = {"smuga": (16, 4), "smuga_b": (16, 4), "kometa": (16, 4), "slup": (4, 16), "slup_b": (4, 16)}
LYING = {"runy0": lambda: runes(0), "runy1": lambda: runes(1), "poswiata": lambda: pool(), "poswiata_b": lambda: pool(.5),
         "cien": shadow}
SHEETS = {"zaslona0": (.12, .30), "zaslona1": (.26, .56), "zaslona2": (.42, .74), "zaslona3": (.58, .86)}
STONES = {"podest_gora": podium_top, "podest_stopien": podium_step, "podest_bok": podium_side, "podest_dol": podium_foot,
          "polka_przod": shelf_front, "polka_brzeg": shelf_edge, "polka_gora": shelf_top, "krysztaly": crystal_skin,
          "skorupka": shell_inside}


def build(g, only=None):
    if not only:
        def picture(name, image):
            g.save(image, "textures", *FOLDER, name + ".png")
        for name, draw in LIGHTS.items():
            picture(name, draw())
            write(g, name, plane(name, name, half=SHAPES.get(name)), tint=True)
        for name, draw in LYING.items():
            picture(name, draw())
            write(g, name, plane(name, name, side="up"), tint=True)
        for i in range(2):      # the same rings of runes, standing
            write(g, "krag%d" % i, plane("krag%d" % i, "runy%d" % i), tint=True)
        for name, (middle, edge) in SHEETS.items():
            picture(name, sheet(middle, edge))
            write(g, name, endless(name, name), tint=True)
            low = name.replace("zaslona", "cien_ziemi")     # the same over the ground around the stage
            picture(low, sheet(middle, edge, lying=True))
            write(g, low, endless(low, low, "up", (6, 16)), tint=True)
            round_it = name.replace("zaslona", "rama")      # before the eyes, where the screen is wider than the stage
            picture(round_it, frame(edge))
            write(g, round_it, endless(
                round_it, round_it, half=(10, 10), ends=[10 * e / f for e, f in zip(FRAME_ENDS, FRAME)], down=True), tint=True)
        for name, draw in STONES.items():
            picture(name, draw())
        floor = dais()
        for i, name in enumerate("abcd"):
            x, y = i % 2 * 256, i // 2 * 256
            picture("scena_" + name, floor.crop((x, y, x + 256, y + 256)))
        picture("kostka", Image.new("RGBA", (8, 8), (255, 255, 255, 255)))
        for stage in range(3):
            picture("rysa%d" % stage, crack_picture(stage))
        write(g, "podest", podium())
        write(g, "scena", dais_model(), tint=True)
        write(g, "polka", shelf(), tint=True)
        write(g, "kostka", cube(), tint=True)
        write(g, "krysztaly", crystals())
        fonts(g)
    egg_parts(g, only)


if __name__ == "__main__":
    import generator
    build(generator, {int(a) for a in sys.argv[1:]})
