"""Parts of animals for hoods, masks, hats and pets: rounded bodies, ears, eyes, paws, tails (tools: gear3d_kit.py, plates:
gear3d_form.py). An animal looks towards -z like the player."""

import math

import numpy as np
from PIL import Image

from gear3d_form import plate, rope, skin, solid, squircle, tube
from gear3d_kit import MATERIALS, T, along, mix, ramp, rgb, turned, unit

MATERIALS.update({
    "ginger": (("#7a3008", "#b04c0c", "#e07418", "#f8982c", "#ffb85c", "#ffe0a8"), "fur", 0.2, 0.3),
    "snowy": (("#8c94b8", "#bcc4e0", "#e2e6f6", "#f8f8ff", "#ffffff", "#ffffff"), "fur", 0.16, 0.3),
    "ashen": (("#2c3044", "#444a64", "#626a88", "#848cac", "#a8b0cc", "#d8dcf0"), "fur", 0.2, 0.3),
    "inky": (("#08080e", "#12121c", "#1e1e2c", "#2e2e42", "#464660", "#7c7ca0"), "fur", 0.2, 0.3),
    "piggy": (("#b04464", "#d8648c", "#f48cae", "#ffaac6", "#ffc8da", "#ffeaf2"), "skin", 0.18, 0.3),
    "rosy": (("#c04870", "#e06c94", "#f890b4", "#ffb0cc", "#ffd0e0", "#ffffff"), "plain", 0.16, 0.2),
    "sandy": (("#7c4c1c", "#a86c2c", "#d09448", "#ecb86c", "#ffd898", "#fff4d8"), "fur", 0.2, 0.3),
    "inkblack": (("#040408", "#08080e", "#101018", "#1c1c28", "#3c3c50", "#9090b0"), "plain", 0.1, 0.3),
    "ivory": (("#a89878", "#d0c4a4", "#ece4cc", "#fbf6e6", "#ffffff", "#ffffff"), "plain", 0.24, 0.5),
})


def orb(p, mat, at, size, n=12, rows=6, k=2.6, m=None, span=(0.72, 0.42), end=68, **more):
    """A rounded body. size: half of its width, height and length; k: between a ball (2) and a box; m: how it is turned."""
    at, m = np.array(at, float), np.eye(3) if m is None else m
    rings = []
    for t in np.linspace(-end, end, rows + 1):
        s, c = math.sin(math.radians(t)), math.cos(math.radians(t))
        y, r = math.copysign(abs(s) ** (2 / k), s) * size[1], c ** (2 / k)
        rings.append([at + m @ (x * size[0], y, z * size[2]) for x, z in (squircle(360 * i / n + 180 / n, r, k) for i in range(n))])
    skin(p, mat, rings, lids="az", span=span, **more)
    inner = 1.34 if k >= 2.5 else 1.94 * 3 ** (-1 / k)  # the corners of a box must stay inside a ball
    solid(p, at, np.array(size) * inner, m, more.get("pair", False), mat if isinstance(mat, str) else None)
    return rings


def lock(wide, long, tones, points=3):
    """A lock of hair with a few points, its tips up. wide and long in units; tones from the root to the tips."""
    w, h = max(3, round(wide * T)), max(3, round(long * T))
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        t = 1 - (y + 0.5) / h  # 0 at the root
        for x in range(w):
            u = (x + 0.5) / w
            k = u * points % 1
            middle = 1 - abs(u - 0.5) * 0.9
            if t < 0.42 * middle + (1 - 0.42) * middle * (1 - abs(k - 0.5) * 2) ** 0.8 and abs(u - 0.5) < 0.36 + 0.5 * t:
                shade = -0.14 if k > 0.72 else 0.1 if k < 0.35 else 0
                image.putpixel((x, y), tuple(int(q) for q in ramp(tones, min(1, max(0, t * 1.05 + shade)))) + (255,))
    return image


def ear(p, mat, inner, at, way, wide, long, deep=1.0, face=(0, 0, -1), rim=0.45, pair=False, light=0, bulge=0.12, lean=0.0, glow=0, tuft=None):
    """A pointed ear with a hollow of another colour. way: from its root to its tip; face: where its hollow looks; lean:
    how far its tip goes to the side."""
    m = along(way, -np.array(face, float))  # z of m: away from the hollow
    at = np.array(at, float)

    def place(u, t, z):
        half = wide / 2 * (1 - t) ** 0.75 + wide * bulge * math.sin(math.pi * min(1, t * 1.2)) * (1 - t)
        return at + m @ (u * half + lean * t * t, long * t, z)

    steps = (0, 0.3, 0.62, 0.85, 1)
    left, right = [place(-1, t, 0) for t in steps], [place(1, t, 0) for t in steps]
    # the hollow, seen along +z of m: its right is at -x
    deep_in = -0.1
    outline = [place(0.86, 0, deep_in), place(-0.86, 0, deep_in)] + [place(-0.86, t * 0.94, deep_in) for t in steps[1:]] + [place(0.86, t * 0.94, deep_in) for t in steps[-2:0:-1]]
    plate(p, inner, outline, light=glow or 3, pair=pair, span=(0.75, 0.4))
    back = [[place(u, t, deep * math.cos(u * math.pi / 2) * (1 - t * 0.8) + 0.05) for t in steps] for u in (-1, -0.5, 0, 0.5, 1)]
    skin(p, mat, back, False, span=(0.6, 0.6), pair=pair)
    rope(p, mat, [*left, *right[-2::-1]], rim, rim * 1.1, m[:, 2], pair=pair, light=light, edge=0.4, lap=rim * 0.5, ghost=True)
    if tuft:
        for x, turn in ((-0.35, 14), (0.2, -8)):
            p.slice(lock(wide * 0.5, long * 0.55, tuft), at + m @ (x * wide * 0.5, 0.1, -0.25), m @ turned(0, 0, turn) @ (0, 1, 0), m @ (0, 0, -1), 0.0, sides="ns", pair=pair)
    return m


def gaze(w=6, h=7, iris="#50c850", dark="#0a0a14", closed=False, slit=False, bright=0.35):
    """An eye: dark, with a coloured lower half and two lights in it. closed: a smiling line; bright: how much of its colour
    the middle of the eye has."""
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            u, v = (x + 0.5 - w / 2) / (w / 2), (y + 0.5 - h / 2) / (h / 2)
            if closed:
                if abs(v - (0.3 - 0.8 * (1 - u * u))) < 1.25 / h * 1.6:
                    image.putpixel((x, y), rgb(dark) + (255,))
                continue
            r = (abs(u) ** 2.6 + abs(v) ** 2.6) ** (1 / 2.6)
            if r > 1.04:
                continue
            c = rgb(dark)
            if r < 0.86:
                c = mix(dark, iris, max(0, min(1, bright + 0.75 * v)))
                if (abs(u) < 0.24 if slit else math.hypot(u, v * 0.9) < 0.42):
                    c = rgb(dark)
            image.putpixel((x, y), tuple(int(q) for q in c) + (255,))
    if not closed:
        image.putpixel((1 if w < 6 else 1, 1), (255, 255, 255, 255))
        if w > 4:
            image.putpixel((2, 1), (255, 255, 255, 255))
            image.putpixel((1, 2), (255, 255, 255, 255))
            image.putpixel((w - 2, h - 3), tuple(int(q) for q in mix(iris, "#ffffff", 0.7)) + (255,))
    return image


def dragon_eye(iris="#ffc818", rim="#201004", light="#fff4a0"):
    """A burning eye with a slit, 8 x 6 pixels; its inner corner is at the left."""
    rows = ("....xxx.", "..xxiipx", ".xilipix", "xilipiix", ".xxiiix.", "...xxx..")
    image = Image.new("RGBA", (8, 6), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                image.putpixel((x, y), rgb({"x": rim, "p": rim, "i": iris, "l": light}[c]) + (255,))
    return image


def eyes(p, at, size, picture, turn=(0, -14, 0), light=4, deep=0.35):
    """A pair of eyes that stand out a little."""
    p.picture(picture, at, (size, size * picture.height / picture.width, deep), turn, True, "n", light)


def snout(p, mat, at, size, nose, nose_size=(0.9, 0.6, 0.5), mouth="#401828", tongue=False, paint=None):
    """Two round cheeks, a nose and a mouth. size: half of the width, height and length of one cheek."""
    at = np.array(at, float)
    orb(p, mat, at + (size[0] * 0.72, 0, 0), size, 8, 4, 2.4, pair=True, span=(0.8, 0.5), paint=paint)
    tip = at + (0, size[1] * 0.75, -size[2])
    p.box(nose, tip, nose_size, (12, 0, 0), light=3)
    p.box(nose, tip + (0, nose_size[1] * 0.42, 0.04), (nose_size[0] * 0.7, nose_size[1] * 0.4, nose_size[2] * 0.9), (12, 0, 0), tone=0.25)
    line = Image.new("RGBA", (1, 1), rgb(mouth) + (255,))
    p.picture(line, at + (0, -0.05, -size[2] * 1.0), (0.22, size[1] * 0.9, 0.1), sides="nsew")
    if tongue:
        p.box("rosy", at + (0, -size[1] * 1.1, -size[2] * 0.75), (0.9, 1.5, 0.35), (14, 0, 0), edge=0.3)
    return tip


def whiskers(p, at, long, colour="#ffffff", n=3):
    """Thin hairs at both sides of a nose."""
    hair = Image.new("RGBA", (1, 1), rgb(colour) + (255,))
    for i in range(n):
        a = (i - (n - 1) / 2) * 13
        way = turned(0, 0, a) @ np.array((1.0, 0, 0))
        way = turned(0, -24, 0) @ way
        p.picture(hair, np.array(at, float) + way * long / 2, (0.16, long, 0.16), along(way, (0, 0, 1)), True, "nsew", 4)


def paw(p, mat, at, size, m=None, toes="#c07890", n=3, pair=False):
    """A foot with toes. size: half of its width, height and length."""
    m = np.eye(3) if m is None else m
    orb(p, mat, at, size, 8, 3, 2.8, m, pair=pair, span=(0.78, 0.5))
    line = Image.new("RGBA", (1, 1), rgb(toes) + (255,))
    for i in range(n - 1):
        x = (i - (n - 2) / 2) * size[0] * 0.8
        p.picture(line, np.array(at, float) + m @ (x, 0.05, -size[2] * 0.98), (0.2, size[1] * 0.9, 0.12), m, pair, "nsew")


def limb(p, part, mat, spots, sizes, foot, size, n=7, toes="#c07890", k=2.3, ahead=0.5, claws=None, **more):
    """A leg of an animal and its mirror image, a part of its own ("przod_p", "tyl_p"): a tube from the hip to the ankle and
    a paw. size: half of its width, height and length; ahead: how far it stands out to the front; claws: their material."""
    p.part, before = part, p.part
    tube(p, mat, spots, sizes, n, (0, 0, -1), k, "a", pair=True, **more)
    at = np.array(spots[-1], float) * (1, 0, 1) + (0, size[1], -ahead * size[2])
    paw(p, foot, at, size, toes=toes, pair=True)
    if claws:
        for x in (-0.6, 0, 0.6):
            p.horn(claws, (at + (x * size[0], 0, -size[2] * 0.85), at + (x * size[0], -size[1] * 0.55, -size[2] * 1.35)), size[0] * 0.42, size[0] * 0.2, 1, True)
    p.part = before
    return at


def coat_of(marks, base=200):
    """A paint() for plates from marks: (colour, strength(x, y, z)) laid over each other in this order. base: how bright the
    coat under them is; where it is darker than that, so are the marks."""

    def paint(picture, spot):
        light = picture.mean(2, keepdims=True) / base
        for colour, strength in marks:
            k = np.clip(strength(spot[..., 0], spot[..., 1], spot[..., 2]), 0, 1)[..., None]
            picture = picture * (1 - k) + np.array(rgb(colour), float) * np.clip(light, 0.45, 1.25) * k
        return picture

    return paint


def spot(at, r, soft=0.25):
    """A round mark for coat_of: 1 within r of a place, fading over `soft` of it. r: one number or one for every axis."""
    at, r = np.array(at, float), np.array(r if isinstance(r, tuple) else (r,) * 3, float)

    def strength(x, y, z):
        d = np.sqrt(((x - at[0]) / r[0]) ** 2 + ((y - at[1]) / r[1]) ** 2 + ((z - at[2]) / r[2]) ** 2)
        return (1 + soft - d) / soft

    return strength


def butterfly(w=15, h=11, frames=8, tones=("#1c4cc8", "#38a8ff", "#c8f4ff"), edge="#101030"):
    """A butterfly that beats its wings, seen from above."""
    out = []
    for i in range(frames):
        open_ = 0.35 + 0.65 * abs(math.cos(math.pi * i / frames))
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        c = w // 2
        for y in range(h):
            for x in range(w):
                u, v = abs(x - c) / open_, y - h * 0.42
                upper, lower = math.hypot((u - 3.6) / 3.8, (v + 1.0) / 3.4), math.hypot((u - 2.7) / 2.6, (v - 3.2) / 2.6)
                r = min(upper, lower)
                if r <= 1:
                    colour = edge if r > 0.8 else mix(tones[0], tones[1], 1 - r) if r > 0.4 else tones[2]
                    image.putpixel((x, y), tuple(int(q) for q in rgb(colour) if True) + (255,))
        for y in range(1, h - 1):
            image.putpixel((c, y), rgb(edge) + (255,))
        out.append(image)
    return out


__all__ = ["MATERIALS", "butterfly", "coat_of", "dragon_eye", "ear", "eyes", "gaze", "limb", "lock", "orb", "paw", "snout", "spot", "tube", "unit", "whiskers"]
