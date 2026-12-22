"""The kit the shapes of the Legends attacks are drawn with; see `legendy_attacks.py`.

First come the pictures: brushes that return numpy arrays (heat 0..1, or RGBA 0..1). Then the models: flat and
standing sheets that are lit like something that glows, and boxes for the shapes with a body.
"""

import math
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

TURN = 2 * math.pi
LOWEST, HIGHEST = -16, 32  # the space of a model, in pixels; its middle is at 8


# ---------------------------------------------------------------- colour

def grid(n):
    axis = (np.arange(n) + .5) / n * 2 - 1
    u, v = np.meshgrid(axis, axis)
    return u, v


def plane(w, h):
    """The same for a picture that is not square: -1..1 on both sides."""
    return np.meshgrid((np.arange(w) + .5) / w * 2 - 1, (np.arange(h) + .5) / h * 2 - 1)


def soft(x, lo, hi):
    return np.clip((x - lo) / (hi - lo), 0, 1)


def paint(heat, ramp, levels=9):
    """Heat 0..1 to colour; a few flat bands instead of a smooth glow keep the hand-drawn look of the game."""
    h = np.round(np.clip(heat, 0, 1) * levels) / levels
    at = [stop[0] for stop in ramp]
    out = np.stack([np.interp(h, at, [stop[i] for stop in ramp]) for i in range(1, 5)], axis=-1)
    out[..., :3] /= 255
    out[..., 3] = np.where(h <= 0, 0, out[..., 3])
    return out


def over(top, bottom):
    a = top[..., 3:4]
    b = bottom[..., 3:4] * (1 - a)
    alpha = a + b
    rgb = (top[..., :3] * a + bottom[..., :3] * b) / np.maximum(alpha, 1e-6)
    return np.concatenate([rgb, alpha], axis=-1)


def tone(mask, color, alpha=1.0):
    """One colour (0..255) where `mask` is, for shadows, ink and other things that do not glow."""
    out = np.zeros((*mask.shape, 4))
    out[..., :3] = np.array(color) / 255
    out[..., 3] = np.clip(mask, 0, 1) * alpha
    return out


def bands(x, levels):
    """0..1 in a few flat steps, like the game's own hand-drawn pictures."""
    return np.round(np.clip(x, 0, 1) * levels) / levels


# ---------------------------------------------------------------- brushes

def noise(shape, cells, seed, scroll=0.0):
    """Smooth value noise that repeats; `scroll` 0..1 moves it once around downwards, so frames loop."""
    rng = np.random.default_rng(seed)
    cy, cx = cells
    table = rng.random((cy, cx))
    h, w = shape
    y = (np.arange(h) / h + scroll) * cy
    x = np.arange(w) / w * cx
    y0, x0 = np.floor(y).astype(int), np.floor(x).astype(int)
    fy, fx = (y - y0)[:, None], (x - x0)[None, :]
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    at = lambda a, b: table[(y0 + a) % cy][:, (x0 + b) % cx]
    return (at(0, 0) * (1 - fy) + at(1, 0) * fy) * (1 - fx) + (at(0, 1) * (1 - fy) + at(1, 1) * fy) * fx


def fbm(shape, cells, seed, scroll=0.0):
    a = noise(shape, cells, seed, scroll)
    b = noise(shape, (cells[0] * 2, cells[1] * 2), seed + 1, scroll)
    c = noise(shape, (cells[0] * 4, cells[1] * 4), seed + 2, scroll)
    return a * .55 + b * .3 + c * .15


def blur(heat, radius):
    """A soft halo around line work; `heat` is 0..1."""
    return np.asarray(Image.fromarray((np.clip(heat, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius))) / 255


def swept(n, length):
    """Polar coordinates of a swing seen from above: `r`, and 0 at the weapon (top of the picture) to 1 at the end of
    the trail, `length` degrees behind it on the left, the way a swing from left to right leaves it."""
    u, v = grid(n)
    behind = np.degrees(np.arctan2(-u, -v)) % 360
    return u, v, np.hypot(u, v), behind / length


def crescent(n, top=-.9, hollow=-.4, tips=.3, reach=.97):
    """Coordinates of a sickle that flies towards the top of the picture: `along` -1..1 from tip to tip, `across` 0 at
    the hollow inner edge to 1 at the cutting edge, and where the sickle is. `top` and `hollow` are the heights of the
    two edges in the middle, `tips` the height at which they meet at the sides."""
    u, v = grid(n)

    def arc(high):  # the circle through (0, high) and both tips
        middle = (reach ** 2 + tips ** 2 - high ** 2) / (2 * (tips - high))
        return middle, middle - high
    c0, r0 = arc(top)
    c1, r1 = arc(hollow)
    out, into = r0 - np.hypot(u, v - c0), np.hypot(u, v - c1) - r1
    inside = (out > 0) & (into > 0) & (v < tips)
    return u, v, u / reach, np.where(inside, into / np.maximum(out + into, 1e-6), 0), inside


def ribbon(n, curve, half, samples=96):
    """A band along a curve. `curve(t)` gives the x and y of its middle and `half(t)` half its width, both for an array
    0..1. Returns where the band is, how far along (0..1) and how far across it (-1..1) every pixel lies."""
    t = np.linspace(0, 1, samples)
    x, y = curve(t)
    dx, dy = np.gradient(x), np.gradient(y)
    size = np.maximum(np.hypot(dx, dy), 1e-9)
    u, v = grid(n)
    near = ((u[..., None] - x) ** 2 + (v[..., None] - y) ** 2).argmin(axis=-1)
    a, b = u - x[near], v - y[near]
    along, side = (a * dx[near] + b * dy[near]) / size[near], (b * dx[near] - a * dy[near]) / size[near]
    wide = np.maximum(np.broadcast_to(half(t), t.shape)[near], 1e-6)
    beyond = (near == 0) & (along < 0) | (near == samples - 1) & (along > 0)
    return (np.abs(side) < wide) & ~beyond & (np.abs(along) < 3 / samples + 1.5 / n), near / (samples - 1), side / wide


def bolt(n, points, width):
    """A line through points, `width` thick at its start and thinning out to its end."""
    u, v = grid(n)
    heat = np.zeros((n, n))
    count = len(points) - 1
    for k, ((x0, y0), (x1, y1)) in enumerate(zip(points, points[1:])):
        dx, dy = x1 - x0, y1 - y0
        s = np.clip(((u - x0) * dx + (v - y0) * dy) / max(dx * dx + dy * dy, 1e-9), 0, 1)
        off = np.hypot(u - x0 - s * dx, v - y0 - s * dy)
        wide = width * (1 - .7 * (k + s) / count)
        heat = np.maximum(heat, soft(wide * 1.25 - off, 0, wide * .5 + 1e-6))
    return heat


def pen(n, draw, scale=4):
    """Line drawings in 0..1, drawn larger and scaled down so thin lines stay clean."""
    big = Image.new("L", (n * scale, n * scale), 0)
    draw(ImageDraw.Draw(big), lambda x, y: ((x + 1) / 2 * n * scale, (y + 1) / 2 * n * scale), n * scale / 2)
    return np.asarray(big.resize((n, n), Image.BOX)).astype(float) / 255


def star(ramp, seed, points=8, n=96):
    """The flash of a hit: uneven rays around a white heart."""
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rng = np.random.default_rng(seed)
    heat = np.zeros((n, n))
    for k in range(points * 2):
        middle = (k + rng.uniform(-.22, .22)) / (points * 2)
        tall = (rng.uniform(.8, 1) if k % 2 == 0 else rng.uniform(.4, .62))
        wide = rng.uniform(.05, .075) if k % 2 == 0 else rng.uniform(.035, .055)
        off = np.abs((a - middle + .5) % 1 - .5) * 2 * math.pi * r
        s = r / tall
        heat = np.maximum(heat, np.where((s < 1) & (off < wide * np.clip(1 - s, 0, 1)), 1.06 - .72 * s, 0))
    heat = np.maximum(heat, np.clip(1.25 - r / .3, 0, 1))
    return paint(heat, ramp, 9)


def puff(n, seed, ramp, lobes=9):
    """A cloud of round lumps lit from above, for sprites that face the viewer."""
    u, v = grid(n)
    rng = random.Random(seed)
    heat = np.zeros((n, n))
    for k in range(lobes):
        angle, away = rng.uniform(0, 2 * math.pi), rng.uniform(.1, .56)
        x, y, size = math.cos(angle) * away, math.sin(angle) * away * .8 + .05, rng.uniform(.26, .42)
        d = np.hypot(u - x, v - y)
        lit = .62 + .38 * np.clip(((y - v) * .8 + (x - u) * .3) / size, -1, 1)
        heat = np.maximum(heat, np.where(d < size, lit, 0))
    grain = fbm((n, n), (8, 8), seed + 40)
    heat = np.where(heat > 0, np.clip(heat - .35 * soft(grain, .45, .8), .12, 1), 0)
    return paint(heat, ramp, 6)


def glint(n, ramp, thin=.05, tall=.45):
    """Light on a blade: one long ray across, one short, and a small heart."""
    u, v = grid(n)
    a, b = np.abs(u), np.abs(v)
    heat = np.maximum(np.where(b < thin * np.clip(1 - a, 0, 1) ** 1.4, 1.05 - .5 * a, 0),
                      np.where(a < thin * np.clip(1 - b / tall, 0, 1) ** 1.4, 1.05 - .5 * b / tall, 0))
    heat = np.maximum(heat, np.where(a / .24 + b / .2 < 1, 1, 0))
    return paint(np.maximum(heat, blur(heat, n / 40) * .6), ramp, 8)


def cracks(n, seed=12, width=1.0, reach=.96, cells=(5, 9, 12, 15)):
    """Broken ground: a net of cracks, wide around the blow and thinning out until single cracks run on alone."""
    u, v = grid(n)
    r = np.hypot(u, v)
    rng = np.random.default_rng(seed)
    points = [(0.0, 0.0)] if not cells[0] else []
    for ring, count in enumerate(cells):
        away = (.17, .42, .68, .93)[ring] * reach
        turn = rng.random() * 6.3
        for k in range(count):
            a = turn + 2 * math.pi * (k + rng.uniform(-.3, .3)) / count
            points.append((math.cos(a) * away * rng.uniform(.84, 1.12), math.sin(a) * away * rng.uniform(.84, 1.12)))
    wobble = .035
    x = u + wobble * (fbm((n, n), (12, 12), seed + 1) * 2 - 1)
    y = v + wobble * (fbm((n, n), (12, 12), seed + 2) * 2 - 1)
    far = np.stack([np.hypot(x - px, y - py) for px, py in points])
    order = np.sort(far, axis=0)[:2]
    owner = np.argsort(far, axis=0)[:2]
    # Every border between two pieces keeps its own strength, so the net breaks up into single cracks outside.
    pair = (np.minimum(*owner) * 131 + np.maximum(*owner) * 17) % 97
    strength = np.random.default_rng(seed + 3).random(97)[pair]
    alive = strength > soft(r, .3 * reach, .92 * reach) * .92
    wide = width * (.05 * (1 - .72 * np.clip(r / reach, 0, 1)) + .004)
    line = soft(wide - (order[1] - order[0]), 0, .018) * alive * soft(reach - r, 0, .06)
    return line


# ---------------------------------------------------------------- models

def face(texture, uv, tint=0):
    return {"uv": [round(x, 3) for x in uv], "texture": "#" + texture, "tintindex": tint}


def sheet_of(texture, axis, u0, u1, v0, v1, at=8.0, uv=(0, 0, 16, 16), turn=None, origin=(8, 8, 8)):
    """A two-sided picture. axis y: lies flat, `v0` is its forward edge; axis z: stands across the view; axis x: along it.

    For standing pictures `v0`..`v1` are heights. `turn` is (axis, angle).
    """
    if axis == "y":
        element = {"from": [u0, at, v0], "to": [u1, at, v1], "faces": {
            "up": face(texture, uv), "down": face(texture, (uv[0], uv[3], uv[2], uv[1]))}}
    elif axis == "z":
        element = {"from": [u0, v0, at], "to": [u1, v1, at], "faces": {
            "north": face(texture, uv), "south": face(texture, uv)}}
    else:
        element = {"from": [at, v0, u0], "to": [at, v1, u1], "faces": {
            "east": face(texture, uv), "west": face(texture, uv)}}
    element["shade"] = False
    element["light_emission"] = 15
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(origin)}
    return element


def flat(texture):
    return [sheet_of(texture, "y", 0, 16, 0, 16)]


def facing(texture):
    return [sheet_of(texture, "z", 0, 16, 0, 16)]


LEAN = 40
# See `standing`: flattens the leaning sheets into one upright picture.
UPRIGHT = {"fixed": {"scale": [1, round(1 / math.sin(math.radians(LEAN)), 4), .001]}}


def lying(texture, x0, x1, z0, z1, y, uv, turn):
    """A sheet seen only from the side it calls up. `turn` is (axis, angle) around the middle of the model's ground plan."""
    return {"from": [round(x0, 4), round(y, 4), z0], "to": [round(x1, 4), round(y, 4), z1], "shade": False, "light_emission": 15,
            "faces": {"up": face(texture, uv)}, "rotation": {"axis": turn[0], "angle": turn[1], "origin": [8, round(y, 4), 8]}}


def standing(texture, x0, x1, foot, top, uv, other):
    """An upright picture as bright as one that lies on the ground, from `foot` to `top`.

    The game lights item models by the direction their faces point: up is full light, sideways little more than half,
    so standing flames would look brown. The light goes by the axis nearest to the face, taken before the model is
    scaled. These sheets lean back far enough to count as facing up; the `fixed` transform of the model (`UPRIGHT`)
    then presses them flat, and they stand upright in full light. One sheet for each side: `uv` seen from behind,
    `other` from the front.
    """
    middle = 8 + ((foot + top) / 2 - 8) * math.sin(math.radians(LEAN))
    half = (top - foot) / 2
    return [lying(texture, x0, x1, 8 - half, 8 + half, middle, uv, ("x", LEAN)),
            lying(texture, x0, x1, 8 - half, 8 + half, middle, other, ("x", -LEAN))]


def shining(texture, foot=0.0):
    """A picture like a sign: 16 high, standing in full light, and never mirrored."""
    return standing(texture, 0, 16, foot, foot + 16, (0, 0, 16, 16), (16, 16, 0, 0))


# See `gliding`: the transform that turns one of its two sheets over, in the plane across the flight.
OVER = -45
PULL = 4  # the most the game allows
GLIDING = {"fixed": {"rotation": [0, 0, OVER], "scale": [1, PULL, 1]}}


def gliding(texture, side, reach, z0, z1):
    """A wing that is in full light from above and from below, hinged at the middle, `reach` wide.

    A flat sheet is dark on its lower side. Here two sheets lean to different sides and both count as facing up (see
    `standing`). The transform `GLIDING` stretches and turns the model, and then the effect has to press it flat: its
    height must be about a fiftieth of its width (`scale: [3, 0.06, 3]`). The stretched sheets come out in one plane,
    one of them upside down: that is the side seen from below, still lit from above.
    """
    lean, over = math.radians(LEAN), math.radians(OVER)
    sheets = []
    for angle in (-LEAN, LEAN):
        # How far the end of the sheet gets from the hinge after the transform, for each unit of its width.
        pull = math.cos(over) * math.cos(lean) - math.sin(over) * PULL * math.sin(math.copysign(lean, angle))
        edge = 8 + side * reach / pull
        uv = (0, 0, 16, 16) if edge > 8 else (16, 0, 0, 16)
        sheets.append(lying(texture, min(8, edge), max(8, edge), z0, z1, 8, uv, ("z", angle)))
    return sheets


def strip(texture, wide=2.0, high=.5):
    """A long picture that faces the viewer, `wide` x `high` blocks, in full light (needs `UPRIGHT`)."""
    return standing(texture, 8 - 8 * wide, 8 + 8 * wide, 8 - 8 * high, 8 + 8 * high, (0, 0, 16, 16), (16, 16, 0, 0))


def alongside(texture, long=1.0, high=1.0):
    """A picture that stands along the way ahead, `long` x `high` blocks, its right side in front: what runs or swims,
    seen from the side. Lit like `standing`: two sheets lean to the sides, and the transform presses them flat.

    Returns the sheets and the transform.
    """
    half, z0, z1 = 8 * high, 8 - 8 * long, 8 + 8 * long
    sheets = []
    for angle, uv, turn in ((LEAN, (16, 0, 0, 16), 90), (-LEAN, (0, 0, 16, 16), 270)):
        sheet = lying(texture, 8 - half, 8 + half, z0, z1, 8, uv, ("z", angle))
        sheet["faces"]["up"]["rotation"] = turn
        sheets.append(sheet)
    return sheets, {"fixed": {"scale": [.001, round(1 / math.sin(math.radians(LEAN)), 4), 1]}}


def crossed(texture, wide):
    """A long picture on two sheets that cross along the way ahead, so it shows from every side; `wide` in blocks."""
    half = 8 * wide
    return [sheet_of(texture, "y", 8 - half, 8 + half, 0, 16, turn=("z", a)) for a in (LEAN, -LEAN)]


def swath(texture):
    """The way of a swing: two sheets a little apart, so that the band still shows when it is seen from its edge."""
    return [sheet_of(texture, "y", 0, 16, 0, 16, at=7.8), sheet_of(texture, "y", .3, 15.7, .3, 15.7, at=8.3)]


def tilted(texture):
    """A flat shape that flies gets a second, tilted sheet for the same reason."""
    return flat(texture) + [sheet_of(texture, "y", 0, 16, 0, 16, turn=("x", 22.5))]


SWATCH = 32  # side of a picture of swatches: 4 x 4 patches of 8 pixels


def swatches(colors, rough=.07, seed=2, glow=()):
    """Patches of slightly uneven colour for the boxes of a model, four in a row; those in `glow` stay even."""
    rng = np.random.default_rng(seed)
    out = np.zeros((SWATCH, SWATCH, 4))
    for k, color in enumerate(colors):
        px, py = k % 4 * 8, k // 4 * 8
        shade = np.ones((8, 8)) if k in glow else 1 + rng.choice([-2, -1, 0, 0, 1, 1.6], (8, 8)) * rough
        rgb = np.clip(np.array(color[:3]) / 255 * shade[..., None], 0, 1)
        out[py:py + 8, px:px + 8, :3] = rgb
        out[py:py + 8, px:px + 8, 3] = color[3] if len(color) > 3 else 1
    return out


def box(frm, to, patch, turn=None, glow=False, texture="s", origin=(8, 8, 8)):
    """A box in the colour of swatch number `patch`. The swatch is not stretched: long sides show more of it."""
    px, py = patch % 4, patch // 4
    faces = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        a, b = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[side]
        w, h = min(3.9, (to[a] - frm[a]) / 4 + .5), min(3.9, (to[b] - frm[b]) / 4 + .5)
        u, v = px * 4 + .05, py * 4 + .05
        faces[side] = face(texture, (u, v, u + w, v + h))
    element = {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "faces": faces}
    if glow:
        element["light_emission"] = 15
        element["shade"] = False
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(origin)}
    return element
