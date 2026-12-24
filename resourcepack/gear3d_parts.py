"""Shapes that several of the 3D sets share: feathers, folds of cloth, burning cracks (tools: gear3d_kit.py)."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import T, along, mix, ramp, rgb, turned, unit

K = T / wings3d_kit.PX  # the wings are drawn with more pixels for a unit
EYE = np.array((0, 27.65, 0))  # of the wearer, over the ground


def calm(image, step=3):
    """Makes the outline of a feather change only every `step` rows: fewer, clearer stairs and half as many boxes."""
    p = np.asarray(image).copy()
    h, w = p.shape[:2]
    for end in range(h, 0, -step):
        rows = [y for y in range(max(0, end - step), end) if p[y, :, 3].any()]
        if not rows:
            continue
        run = np.flatnonzero(p[rows[-1], :, 3])
        x0, x1 = run[0], run[-1]
        for y in range(max(0, end - step), end):
            own = np.flatnonzero(p[y, :, 3])
            if not len(own):
                p[y] = p[rows[0]]
                own = np.flatnonzero(p[y, :, 3])
            for x in range(w):
                p[y, x] = p[y, min(max(x, own[0]), own[-1])] if x0 <= x <= x1 else 0
    return Image.fromarray(p)


def plume(rnd, length, width, colors, shadow, light, step=3, **more):
    """A feather `length` pixels of the skin long (wings3d_kit.feather)."""
    return calm(wings3d_kit.feather(rnd, length * K, width * K, colors, shadow, light, **more), step)


GILD = ("#7a4208", "#d08a1a", "#ffd050")


def gilded(rnd, length, width, **more):
    """A feather of beaten gold."""
    return plume(rnd, length, width, GILD, "#4a2404", "#fff8c4", **{**{"blunt": 1.2, "power": 1.5, "slits": 0, "root": 0.3, "skew": 0.3,
                                                                     "contrast": 1.2, "barb": 4}, **more})


def fan(p, base, ways, pictures, thick=0.45, step=0.35, pair=True, sides="nsewu", curve=0):
    """Feathers that spread from a place in a plane that goes through the wearer's eyes: they show their broad sides to
    everybody in front and behind, but only a thin edge to the player who wears them."""
    for i, (way, picture) in enumerate(zip(ways, pictures)):
        at = np.array(base, float) + (0, 0, step * i)
        face = unit(np.cross(at - EYE, (0, 1, 0)))
        p.slice(picture, at, way - face * (face @ way), face if face[2] > 0 else -face, thick, pair=pair, sides=sides, curve=curve)


def pleats(p, picture, high, tops, lows, rows, columns, depth, profile, thick=0.45, sides="ns"):
    """Cloth that hangs in folds: strips that stand to each other like the sides of an accordion. tops and lows: half of
    its width at the upper and the lower edge; depth: how deep the folds are there; profile(t): how far the cloth is off
    the back, t from 0 at the top to 1. The picture covers the whole cloth. Returns place(u, v, off): a point `off` in
    front of the cloth, u from 0 to 1 across and v from 0 to 1 down, and the direction the cloth looks to there."""
    w, h = picture.width, picture.height
    for r in range(rows):
        v0, v1 = r / rows, (r + 1) / rows
        v = (v0 + v1) / 2
        half = tops + (lows - tops) * v
        deep = depth[0] + (depth[1] - depth[0]) * v
        z0, z1 = profile(v0), profile(v1)
        lean = math.degrees(math.atan2(z1 - z0, high / rows))
        for c in range(columns):
            u0, u1 = c / columns, (c + 1) / columns
            x0, x1 = (u0 * 2 - 1) * half, (u1 * 2 - 1) * half
            a, b = (0, deep) if c % 2 else (deep, 0)
            fold = -math.degrees(math.atan2(b - a, x1 - x0))
            fan = math.degrees(math.atan2((lows - tops) * ((u0 + u1) - 1), high))
            m = turned(-lean, 0, 0) @ turned(0, 0, fan) @ turned(0, fold, 0)
            wide = math.hypot(x1 - x0, b - a) + thick * abs(b - a) / (x1 - x0) + 0.06  # the folds close on the outside too
            long = math.hypot(high / rows, z1 - z0) + 0.1
            rect = (round(u0 * w), round(v0 * h), round(u1 * w), round(v1 * h))
            edge = sides + ("w" if c == 0 else "") + ("e" if c == columns - 1 else "") + ("d" if r == rows - 1 else "") + ("u" if r == 0 else "")
            p.picture(picture, ((x0 + x1) / 2, -high * v, (z0 + z1) / 2 + deep / 2), (wide, long, thick), m, sides=edge, rect=rect, ghost=False)

    def place(u, v, off=0.0):
        half = tops + (lows - tops) * v
        deep = depth[0] + (depth[1] - depth[0]) * v
        step = 0.05
        lean = math.atan2(profile(min(1, v + step)) - profile(max(0, v - step)), high * (min(1, v + step) - max(0, v - step)))
        out = np.array((0, math.sin(lean), math.cos(lean)))
        return np.array(((u * 2 - 1) * half, -high * v, profile(v) + deep + 0.25)) + out * off, out

    return place


CAPE = 20.0  # how long a cape is, without what hangs from its hem
CAPE_JOINTS = ((0, 0, 0), (0, -5.714, 1.0), (0, -11.429, 1.6))  # its three parts, each with the one over it: rows 2 and 4 of 7


def drape(p, picture, tops=4.9, lows=7.4, depth=(0.35, 1.25)):
    """The cloth of a cape in deep folds, the zero is the middle of its upper edge. Returns place(u, v, off) (see pleats)
    and at(x, y, off) with x and y in pixels of the skin, y counted down from the upper edge."""

    def profile(t):
        return 0.5 + 0.5 * math.sin(t * math.pi) * 0.6 + 2.4 * t**2

    place = pleats(p, picture, CAPE, tops, lows, 7, 10, depth, profile)

    def at(x, y, off=0.0):
        v = y / CAPE
        return place((x / (tops + (lows - tops) * v) + 1) / 2, v, off)

    return place, at


def ember_frames(count=8):
    from wings3d import ember_frame

    return [ember_frame(i, count) for i in range(count)]


def crack(rnd, w, h, frames=8, branches=2, wide=1):
    """Burning cracks on a clear ground, their light running down: live frames of w x h pixels."""
    heat = {}

    def walk(x, y, way, left):
        while 0 <= x < w and 0 <= y < h and left > 0:
            heat[x, y] = 2
            left -= 1
            if rnd.random() < 0.62:
                y += 1
            else:
                x += way if rnd.random() < 0.75 else -way
    x = rnd.randrange(w // 4, max(w // 4 + 1, 3 * w // 4))
    walk(x, 0, rnd.choice((-1, 1)), h * 3)
    for _ in range(branches):
        spots = sorted(heat)
        bx, by = spots[rnd.randrange(len(spots))]
        walk(bx, by, rnd.choice((-1, 1)), rnd.randrange(h // 3, h))
    for (x, y), v in list(heat.items()):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + dx < w and 0 <= y + dy < h and (x + dx, y + dy) not in heat and rnd.random() < 0.8:
                heat[x + dx, y + dy] = 1
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for (x, y), v in heat.items():
            wave = 0.5 + 0.5 * math.sin(2 * math.pi * i / frames - y * 0.45 + x * 0.1)
            color = ramp(("#ff7a14", "#ffa626", "#ffd850", "#fff6c0"), wave) if v == 2 else ramp(("#6a1206", "#a82a08", "#d84a0a"), wave)
            image.putpixel((x, y), tuple(int(c) for c in color) + (255,))
        out.append(image)
    return out


def cracks(p, at, size, turn, seed=1, sides="n", pair=False, branches=2):
    """Lays burning cracks over a side of a plate: `at` is the middle of that side."""
    import random

    frames = crack(random.Random(seed), max(4, round(size[0] * T)), max(4, round(size[1] * T)), branches=branches)
    p.picture(frames, at, (size[0], size[1], 0.0), turn, pair, sides, 15)


def shard(p, at, way, length, width, tones, face=(0, 0, 1), light=5, core=True, pair=False, sides="nsewu", step=2, thick=0.5, roll=0.0):
    """A cut crystal with a sharp tip that grows from `at` along `way`; tones: dark, main, bright and its edges. Its core
    stands across it, so that it is as thick as it is wide from every side."""
    from wings3d import crystal_picture

    tilt = p.rnd.choice((-0.25, 0.25))
    picture = calm(crystal_picture(p.rnd, length * K, width * K, *tones[:3], tilt=tilt, edge=tones[3]), step)
    m = along(way, face, roll)
    p.slice(picture, at, way, thick=thick, light=light, thin=0, pair=pair, sides=sides, m=m)
    if core:
        bright = (tones[1], mix(tones[1], tones[2], 0.5), tones[2])
        inner = calm(crystal_picture(p.rnd, length * 0.86 * K, width * 0.55 * K, *bright, tilt=tilt, edge=tones[3]), step)
        p.slice(inner, np.array(at, float) + m @ (0, length * 0.04, 0), way, thick=thick, light=light + 2, thin=0, pair=pair, sides=sides,
                m=m @ turned(0, 90, 0))


def fur(rnd, width, length, tones):
    """A lock of fur that hangs down: tones from the root to the tips of the hair."""
    w, h = max(4, round(width * T)), max(4, round(length * T))
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    x = 0
    while x < w:
        wide = rnd.choice((2, 3, 3, 4))
        long = h * rnd.uniform(0.62, 1.0)
        shade = rnd.uniform(-0.12, 0.1)
        for y in range(h):
            t = y / long
            half = wide / 2 * (1 - max(0.0, (t - 0.55) / 0.45) ** 1.6) if t <= 1 else 0
            for i in range(wide):
                if x + i < w and abs(i + 0.5 - wide / 2) <= half:
                    f = t * 0.85 + shade + (0.14 if i == 0 else -0.2 if i == wide - 1 else 0) + rnd.uniform(-0.05, 0.05)
                    image.putpixel((x + i, y), tuple(int(v) for v in ramp(tones, max(0, min(1, f)))) + (255,))
        x += wide - (1 if rnd.random() < 0.3 else 0)
    return image


def pelt(p, spots, width, length, tones, drop=0.6, layers=2, sides="ns", pair=False, stretch=None):
    """Fur along a line: spots are (place, the way it looks to); drop: how much the hair hangs down (0 stands out straight,
    1 hangs); stretch(i): longer or shorter locks along the line."""
    for i, (at, out) in enumerate(spots):
        at, out = np.array(at, float), unit(out)
        for k in range(layers):
            hang = drop + 0.22 * k
            way = unit(out * (1 - hang) + np.array((0, -hang, 0)))
            long = length * (1 - 0.16 * k) * (stretch(i) if stretch else 1) * p.rnd.uniform(0.94, 1.06)
            face = unit(out * hang + np.array((0, 1 - hang, 0)) + (0, 0.001, 0))
            p.picture(fur(p.rnd, width, long, tones), at + way * long / 2 + face * (0.55 - 0.45 * k), (width, long, 0.0),
                      along(-way, face), pair, sides)


def snowflake(size, colour="#e8fbff", dark="#7cc4f4"):
    """A six-armed snowflake, a picture of size x size pixels."""
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for i in range(6):
        a = math.radians(60 * i + 90)
        way = np.array((math.cos(a), math.sin(a)))
        for d in np.arange(0, c + 0.1, 0.35):
            x, y = c + way[0] * d, c + way[1] * d
            image.putpixel((round(x), round(y)), rgb(colour) + (255,))
        for at, long in ((0.45, 0.34), (0.72, 0.24)):
            for turn_ in (-60, 60):
                b = a + math.radians(turn_)
                for d in np.arange(0, c * long + 0.1, 0.35):
                    x, y = c + way[0] * c * at + math.cos(b) * d, c + way[1] * c * at + math.sin(b) * d
                    if image.getpixel((round(x), round(y)))[3] == 0:
                        image.putpixel((round(x), round(y)), rgb(dark) + (255,))
    return image


def glow_lines(w, h, lines, tones, frames=16, wide=1, speed=2):
    """Lines of light on a clear ground, a pulse running along each of them: live frames of w x h pixels. lines: lists of
    corners in pixels; tones: from dark to bright."""
    spots = {}
    for line in lines:
        d = 0.0
        for (x0, y0), (x1, y1) in zip(line, line[1:]):
            n = max(1, round(max(abs(x1 - x0), abs(y1 - y0)) * 2))
            for i in range(n + 1):
                x, y = x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n
                for dx in range(wide):
                    for dy in range(wide):
                        spots.setdefault((round(x) + dx, round(y) + dy), d + math.hypot(x1 - x0, y1 - y0) * i / n)
            d += math.hypot(x1 - x0, y1 - y0)
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for (x, y), d in spots.items():
            if 0 <= x < w and 0 <= y < h:
                wave = 0.5 + 0.5 * math.cos(2 * math.pi * (d / 26 - speed * i / frames))
                image.putpixel((x, y), tuple(int(c) for c in ramp(tones, 0.25 + 0.75 * wave**2)) + (255,))
        out.append(image)
    return out


def veil(p, path, frames, high, up=(0, 1, 0), light=12, pair=False, sides="ns"):
    """A curtain of light that stands on a line of places; frames are pictures of the whole of it, spread out. up: which way
    it stands, the same everywhere or one for every place; where the line is bent the parts lie a little over each other,
    so that the curtain stays closed at its upper edge."""
    w, h = (frames[0] if isinstance(frames, list) else frames).size
    path = [np.array(q, float) for q in path]
    n = len(path) - 1
    ups = [unit(np.array(u, float)) for u in (up if isinstance(up, list) else [up] * n)]
    for i, (a, b) in enumerate(zip(path, path[1:])):
        x = unit(b - a)
        y = unit(ups[i] - x * (ups[i] @ x))
        m = np.stack([x, y, np.cross(x, y)], 1)
        long = float(np.linalg.norm(b - a))
        turn = max(math.acos(max(-1.0, min(1.0, float(ups[i] @ ups[k])))) for k in (max(0, i - 1), min(n - 1, i + 1)))
        wide = 1 + high * turn * 0.75 / long  # how much wider the part has to be than its foot
        middle = (i + 0.5) / n
        x0, x1 = (round(w * max(0, min(1, middle + s * wide / 2 / n))) for s in (-1, 1))
        off = ((x0 + x1) / 2 / w - middle) * n * long
        p.picture(frames, (a + b) / 2 + x * off + y * high / 2 + m[:, 2] * 0.06 * (-1) ** i, ((x1 - x0) / w * n * long + 0.04, high, 0.0), m, pair, sides,
                  light, (x0, 0, x1, h))


def web(p, a, b, c, tones, sag=0.3, veins=2, rim=None, pair=False, light=0, dark="#08040e"):
    """The skin between two fingers of a wing: a is where they meet, b and c are their tips; sag: how deep its free edge is
    cut out; tones: from the bones to the free edge; rim: the colour of that edge."""
    a, b, c = (np.array(q, float) for q in (a, b, c))
    y = unit(a - (b + c) / 2)
    n = unit(np.cross(b - a, c - a))
    x = np.cross(y, n)
    if x @ (c - b) < 0:
        x, n = -x, -n
    flat = np.array([((q - a) @ x, (q - a) @ y) for q in (a, b, c)])
    deep = flat[1:].mean(0) * (1 - sag)
    edge = [(1 - t) ** 2 * flat[1] + 2 * t * (1 - t) * deep + t * t * flat[2] for t in np.linspace(0, 1, 9)]
    low, high = flat.min(0) - 0.12, flat.max(0) + 0.12
    w, h = (max(3, math.ceil((high[i] - low[i]) * T)) for i in (0, 1))
    low, high = (low + high) / 2 - np.array((w, h)) / 2 / T, (low + high) / 2 + np.array((w, h)) / 2 / T

    def place(q):
        return (q[0] - low[0]) * T, (high[1] - q[1]) * T

    big = Image.new("L", (w * 4, h * 4), 0)
    from PIL import ImageDraw

    ImageDraw.Draw(big).polygon([(u * 4, v * 4) for u, v in map(place, [flat[0], *edge])], fill=255)
    solid = np.asarray(big.resize((w, h), Image.BOX)) > 110
    lines = Image.new("L", (w, h), 0)
    pen = ImageDraw.Draw(lines)
    for i in range(veins):
        pen.line([place(flat[0]), place(edge[round(8 * (i + 1) / (veins + 1))])], fill=255)
    lines = np.asarray(lines) > 0
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    root, far = np.array(place(flat[0])), max(np.linalg.norm(flat[1]), np.linalg.norm(flat[2])) * T
    pad = np.pad(solid, 1)
    for v in range(h):
        for u in range(w):
            if not solid[v, u]:
                continue
            t = math.hypot(u - root[0], v - root[1]) / far
            f = t * 1.05 - 0.05 + p.rnd.uniform(-0.04, 0.04) + 0.05 * math.sin(u * 0.8 + v * 0.3)
            colour = ramp(tones, max(0, min(1, f)))
            if lines[v, u]:
                colour = mix(colour, dark, 0.45)
            if rim and t > 0.45 and not (pad[v + 2, u + 1] and pad[v + 1, u] and pad[v + 1, u + 2]):
                colour = rgb(rim)
            image.putpixel((u, v), tuple(int(k) for k in colour) + (255,))
    middle = a + x * (low[0] + high[0]) / 2 + y * (low[1] + high[1]) / 2
    p.picture(image, middle, (w / T, h / T, 0.0), np.stack([x, y, np.cross(x, y)], 1), pair, "ns", light)


def wing(p, wrist, tips, tones, bone, claw, wide=0.8, root=None, sag=0.3, rim=None, pair=True, bend=0.0, veins=2):
    """A small wing of skin: long fingers from the wrist to their tips with claws at the ends, skin between them; root: where
    its lower edge comes back to the body; bend: how much the fingers are curved."""
    wrist, tips = np.array(wrist, float), [np.array(t, float) for t in tips]
    for i, tip in enumerate(tips):
        way = tip - wrist
        side = np.cross(way, np.cross(tips[-1] - wrist, tips[0] - wrist))
        middle = wrist + way * 0.5 + (unit(side) * bend if np.linalg.norm(side) > 1e-6 else 0)
        p.horn([bone, bone, claw], (wrist, middle, tip + way * 0.12), wide * (1.15 if i == 0 else 0.85), wide * 0.35, 5, pair)
    corners = tips + ([np.array(root, float)] if root is not None else [])
    for a, b in zip(corners, corners[1:]):
        web(p, wrist, a, b, tones, sag, veins, rim, pair)


def flower(p, at, size, out, colours, heart=("#ffd040", "#e02868"), petals=5, cup=24, spin=0.0, pair=False, light=4, shape=None):
    """A flower of petals that open like a cup towards `out`; colours: from the root of a petal to its tip."""
    from wings3d import petal

    at, out = np.array(at, float), unit(out)
    face = along(np.cross(out, (0.31, 0.17, 0.94)), out)  # its z looks along `out`
    long = size * 0.55
    for i in range(petals):
        picture = (shape or petal)(p.rnd, colours)
        m = face @ turned(0, 0, spin + 360 / petals * i) @ turned(cup, 0, 0)
        p.picture(picture, at + out * (0.04 + 0.03 * i) + m @ (0, long / 2, 0), (long * picture.width / picture.height, long, 0.0), m, pair, "ns", light)
    p.box("bloom", at + out * size * 0.06, (size * 0.24, size * 0.24, size * 0.2), face @ turned(0, 0, spin), pair, light=light + 4, edge=0.3)


def falling_petals(rnd, w, h, count, colours, frames=16):
    """Petals that sail down through the picture: live frames."""
    from wings3d import falling

    return falling(rnd, w, h, count, colours, frames)


def hoop(p, at, r, m, mat, wide, thick, n=16, picture=None, light=0, pair=False, part=(0, 1)):
    """A ring that lies around the height of m: n straight pieces, `wide` from its inner to its outer edge. picture: what its
    broad sides show, once around. part: which part of the way around is there, 0 behind and 0.5 in front."""
    at, long = np.array(at, float), 2 * (r + wide / 2) * math.tan(math.pi / n) + 0.02
    for i in range(n):
        if not part[0] <= (i + 0.5) / n <= part[1]:
            continue
        k = m @ turned(0, 360 / n * i + 180 / n, 0)
        if picture is None:
            p.box(mat, at + k @ (0, 0.03 * (i % 2), r), (long, thick, wide), k, pair, light=light, edge=0.6)
        else:
            w, h = (picture[0] if isinstance(picture, list) else picture).size
            p.picture(picture, at + k @ (0, 0.03 * (i % 2), r), (long, wide, thick), k @ turned(90, 0, 0), pair, "ns", light, (round(w * i / n), 0, round(w * (i + 1) / n), h))


def star(size, tones=("#ffffff", "#ffe070", "#d8901c"), points=5):
    """A star of metal, a picture of size x size pixels."""
    image, c = Image.new("RGBA", (size, size), (0, 0, 0, 0)), (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy = x - c, y - c
            r, a = math.hypot(dx, dy) / (c + 0.4), (math.atan2(dx, -dy) * points / (2 * math.pi)) % 1
            edge = 0.42 + 0.58 * abs(a - 0.5) ** 1.3 * 2 ** 1.3
            if r <= edge:
                image.putpixel((x, y), tuple(int(v) for v in ramp(tones, 0.15 + 0.5 * r + (0.35 if a < 0.5 else 0) - 0.2 * (dy < 0))) + (255,))
    return image


def outlined(p, picture, at, size, m, thick=0.5, pair=False, light=0, step=1):
    """A picture of any shape as a plate: its two broad sides and a narrow side along every straight piece of its outline that
    is at least `step` pixels long. size: how wide it is; it looks along -z and z of m."""
    w, h = picture.size
    k = size / w
    at = np.array(at, float)
    p.picture(picture, at, (size, h * k, thick), m, pair, "ns", light)
    solid = np.pad(np.asarray(picture)[..., 3] > 0, 1)
    for side, dx, dy in (("u", 0, -1), ("d", 0, 1), ("w", -1, 0), ("e", 1, 0)):
        free = solid[1:-1, 1:-1] & ~solid[1 + dy : h + 1 + dy, 1 + dx : w + 1 + dx]
        for i, row in enumerate(free if side in "ud" else free.T):
            x = 0
            while x < len(row):
                end = x
                while end < len(row) and row[end]:
                    end += 1
                if end - x >= step:
                    r = (x, i, end, i + 1) if side in "ud" else (i, x, i + 1, end)
                    p.picture(picture, at + m @ (((r[0] + r[2]) / 2 - w / 2) * k, (h / 2 - (r[1] + r[3]) / 2) * k, 0), ((r[2] - r[0]) * k, (r[3] - r[1]) * k, thick), m, pair, side, light, r)
                x = max(end, x + 1)
