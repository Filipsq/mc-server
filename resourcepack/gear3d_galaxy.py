"""The set of the galaxy: plates cut from the night sky in golden frames, planets on the shoulders and a ring around the
head like the one of Saturn."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import MATERIALS, T, Piece, lean, mix, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, hoop, outlined, star

MATERIALS.update({
    "cosmos": (("#0c0730", "#22105e", "#42209a", "#6e38d0", "#b064f4", "#ffe4ff"), "sky", 0.2, 0.7),
    "void": (("#06040f", "#0e0a22", "#1a123c", "#2a1e5a", "#40307e", "#8c78d0"), "sky", 0.2, 0.7),
    "nova": (("#8a1cf0", "#a83cff", "#c464ff", "#e094ff", "#f8c8ff", "#ffffff"), "plain", 0.0, 0.2),
})
DARK = "#0a0420"
HAZE = ("#2c1478", "#6030c4", "#b05cf0", "#ffb4f4", "#ffffff")


def clouds(rnd, across, down, soft=True):
    """Smooth random values from -1 to 1 for u, v in 0..1; they join at both ends of u."""
    grid = np.array([[rnd.uniform(-1, 1) for _ in range(across)] for _ in range(down + 1)])

    def at(u, v):
        x, y = np.asarray(u) % 1 * across, np.clip(v, 0, 0.9999) * down
        i, j = np.floor(x).astype(int), np.floor(y).astype(int)
        a, b = x - i, y - j
        if soft:
            a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
        low = grid[j, i % across] * (1 - a) + grid[j, (i + 1) % across] * a
        return low * (1 - b) + (grid[j + 1, i % across] * (1 - a) + grid[j + 1, (i + 1) % across] * a) * b

    return at


def world(kind, rnd):
    """The map of a planet: a function that gives the colours (0..255) for u around it and v from its top to its foot."""
    big, small, fine = clouds(rnd, 3, 4), clouds(rnd, 7, 8), clouds(rnd, 16, 18)
    if kind == "giant":  # bands of gas with a storm
        tones = np.array([rgb(c) for c in ("#4c1690", "#7c30b8", "#b850cc", "#ec80cc", "#ffb0cc", "#ffdcc8")], float)

        def value(u, v):
            wave = v + 0.02 * np.sin(2 * math.pi * (2 * u + 3 * v)) + 0.02 * small(u, v)
            storm = np.exp(-(((u % 1 - 0.55) / 0.13) ** 2 + ((v - 0.62) / 0.07) ** 2))
            return 0.47 + 0.3 * np.sin(21 * wave) + 0.16 * np.sin(47 * wave + 1) + 0.1 * fine(u, v) + 0.6 * storm

    elif kind == "ocean":  # seas, islands and white clouds
        tones = np.array([rgb(c) for c in ("#0c3cb0", "#1868e0", "#2c98ff", "#3cc070", "#8ce060", "#ffffff")], float)

        def value(u, v):
            land = big(u, v) + 0.6 * small(u, v)
            cloud = small(u + 0.4, v * 0.7) + 0.7 * fine(u, v)
            out = np.where(land > 0.22, 0.6 + 0.25 * fine(u, v), 0.18 + 0.3 * np.clip(land + 0.5, 0, 1))
            return np.where((cloud > 0.62) | (abs(v - 0.5) > 0.42), 1.0, out)

    elif kind == "rust":  # red sand with craters
        tones = np.array([rgb(c) for c in ("#5c1c0c", "#983810", "#d0601c", "#f49040", "#ffc080", "#fff0d8")], float)
        holes = [(rnd.random(), rnd.uniform(0.15, 0.85), rnd.uniform(0.05, 0.12)) for _ in range(5)]

        def value(u, v):
            out = 0.5 + 0.3 * big(u, v) + 0.14 * fine(u, v)
            for x, y, r in holes:
                d = np.hypot(((u - x + 0.5) % 1 - 0.5) * 1.0, (v - y) * 1.0) / r
                out = np.where(d < 0.75, 0.16, np.where(d < 1.15, 0.85, out))
            return out

    else:  # a sun: seething light
        tones = np.array([rgb(c) for c in ("#a020f0", "#d050ff", "#ff90f8", "#ffc8ff", "#ffffff", "#ffffff")], float)

        def value(u, v):
            return 0.55 + 0.3 * small(u, v) + 0.25 * fine(u, v)

    def colour(u, v):
        k = np.clip(value(u, v), 0, 1) * (len(tones) - 1)
        low = np.floor(k).astype(int)
        part = np.round((k - low) * 2)[..., None] / 2
        return tones[low] * (1 - part) + tones[np.minimum(low + 1, len(tones) - 1)] * part

    return colour


def planet(p, at, r, kind, m=None, pair=False, light=4, turns=False):
    """A round world: 26 flat sides with one map drawn across them. turns: it spins around the height of m."""
    m, at = np.eye(3) if m is None else m, np.array(at, float)
    side = 2 * r * math.tan(math.pi / 8)
    w = max(3, round(side * T))
    frames, ways = 32 if turns else 1, 2  # how often the map goes around; after one of them it looks as at the start
    colour = world(kind, p.rnd)
    x, up = np.meshgrid((np.arange(w) + 0.5) / w - 0.5, 0.5 - (np.arange(w) + 0.5) / w)
    core = {"ocean": "sapphire", "rust": "gold"}.get(kind, "nova")
    for turn, size in ((0, (1.36, 0.86, 1.36)), (45, (1.36, 0.84, 1.36)), (0, (0.74, 1.7, 0.74))):  # nothing shines through the seams
        p.box(core, at, np.array(size) * r, m @ turned(0, turn, 0), pair, edge=0)

    def plate(k, shape):
        spots = np.stack([x * side, up * side, np.full_like(x, r)], -1) @ k.T
        lat = 0.5 - np.arcsin(spots[..., 1] / np.linalg.norm(spots, axis=-1)) / math.pi
        long = np.arctan2(spots[..., 0], spots[..., 2]) / (2 * math.pi)
        shade = np.clip(1.1 - 0.42 * np.maximum(0, lat - 0.35), 0, 1.1)[..., None]
        if turns:
            shade = shade * lean(m @ k @ (0, 0, 1))
        pictures = []
        for i in range(frames):
            c = np.clip(colour(long * ways + i / frames, lat) * shade, 0, 255)
            pictures.append(Image.fromarray(np.dstack([c, np.where(shape, 255, 0)]).astype(np.uint8), "RGBA"))
        p.picture(pictures if turns else pictures[0], at + m @ k @ (0, 0, r), (side + 0.06, side + 0.06, 0.0), m @ k, pair, "s", light, whole=True)

    for i in range(8):
        for tip in (0, -45, 45):
            narrow = 0.5 if tip == 0 else 0.3536 + 0.2929 * up * (1 if tip > 0 else -1) + 0.45 / w
            plate(turned(0, 45 * i, 0) @ turned(tip, 0, 0), np.abs(x) <= narrow)
    for s in (-90, 90):
        plate(turned(s, 0, 0), (np.abs(x) + np.abs(up)) * 0.7071 <= 0.5 + 0.3 / w)


def crescent(size, tones=("#fff4b0", "#ffd050", "#e09a20", "#8a5210")):
    """A crescent moon whose tips point up, a picture of size x size pixels."""
    image, c = Image.new("RGBA", (size, size), (0, 0, 0, 0)), (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy = (x - c) / (c + 0.5), (y - c) / (c + 0.5)
            far, cut = math.hypot(dx, dy), math.hypot(dx, dy + 0.36) / 0.76
            if far <= 1 and cut >= 1:
                rim = min(1 - far, (cut - 1) * 0.8)
                image.putpixel((x, y), tuple(int(v) for v in ramp(tones, max(0, min(1, 0.55 + 0.35 * dy + 0.2 * dx - (0.5 if rim < 0.09 and dy < 0.55 else 0) + (0.3 if far > 0.9 else 0))))) + (255,))
    return image


def ring_picture(rnd, w=192, h=10, frames=16):
    """The ring of a planet, spread out: bands of dust with a glint that runs around it."""
    bands = [rnd.random() for _ in range(h)]
    dust = [[rnd.random() for _ in range(w)] for _ in range(h)]
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            if y in (3,):  # a gap, as in the ring of Saturn
                continue
            for x in range(w):
                wave = 0.5 + 0.5 * math.cos(2 * math.pi * (x / w * 3 - i / frames))
                t = 0.25 + 0.4 * bands[y] + 0.3 * wave**3 + 0.12 * (dust[y][x] - 0.5)
                c = ramp(("#a8640c", "#e8a83c", "#ffdc80", "#ffffff") if y < 3 else ("#4a1ca4", "#8a44e8", "#e08cff", "#fff0ff"), max(0, min(1, t)))
                if dust[y][x] > 0.985 and (x + i) % 8 < 5:
                    c = rgb("#ffffff")
                image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
        out.append(image)
    return out


def twinkles(p, spots, dark="#b070ff", size=1.8, turns=True):
    light = wings3d_kit.sparkle("#ffffff", dark)
    for i, spot in enumerate(spots):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], spot, (size, size, 0.0), (0, 40 * i * turns, 0), sides="ns", light=15)


def moon_sign(p, at, size, m, pair=False, thick=0.7):
    """A golden crescent whose tips point up; it looks along -z of m."""
    outlined(p, crescent(round(size * T)), at, size, m, thick, pair)


def galaxy_helm():
    """A dome of night sky under golden arcs, a crescent moon on the brow, and around it all the ring of a planet with small
    worlds on it."""
    p = Piece(221, DARK)
    rnd = p.rnd
    p.box("cosmos", (0, 9.6, 0.5), (5.6, 1.6, 7.8))
    p.box("cosmos", (3.95, 8.6, 0.5), (3.6, 1.3, 8.0), (0, 0, -38), True)
    p.box("cosmos", (0, 8.5, 4.8), (6.8, 1.3, 3.0), (42, 0, 0))
    p.box("cosmos", (0, 8.7, -4.0), (6.6, 1.3, 3.0), (-36, 0, 0))
    p.box("cosmos", (0, 4.6, 5.1), (7.6, 7.4, 1.0), rim=("gold", "d", 1))
    p.box("cosmos", (4.5, 4.6, 4.5), (2.0, 7.4, 1.0), (0, 45, 0), True, rim=("gold", "d", 1))
    p.box("cosmos", (5.1, 4.9, 1.2), (1.0, 6.8, 6.0), (0, 0, 0), True, rim=("gold", "d", 1))
    # golden arcs from ear to ear and from the brow to the neck
    for k, (r, wide) in enumerate(((6.35, 0.7),)):
        for i in range(9):
            a = math.radians(-80 + 20 * i)
            p.box("gold", (math.sin(a) * 5.75, 4.6 + math.cos(a) * r, 0.6), (2.3, 0.7, wide), (0, 0, -math.degrees(a)), edge=0.7)
    for i in range(8):
        a = math.radians(-62 + 22 * i)
        p.box("gold", (0, 4.6 + math.cos(a) * 6.2, 0.4 + math.sin(a) * 6.0), (0.8, 0.7, 2.6), (math.degrees(a), 0, 0), edge=0.7)
    p.round("gold", (0, 11.1, 0.5), 1.4, 0.7)
    planet(p, (0, 12.5, 0.5), 1.25, "sun", turned(20, 30, 0), light=15, turns=True)
    # the frame of the face
    p.box("gold", (0, 7.4, -4.9), (8.6, 1.1, 1.0), (-4, 0, 0))
    p.box("gold", (5.4, 7.4, 0.2), (0.8, 1.1, 9.2), (0, 0, 0), True)
    p.box("cosmos", (4.95, 3.0, -2.6), (1.0, 5.6, 3.6), (0, 0, 0), True, rim=("gold", "dw", 1))
    p.box("cosmos", (4.7, 1.4, -4.3), (0.9, 3.4, 2.0), (0, 28, 0), True, rim=("gold", "udew", 1))
    outlined(p, star(17), (0, 5.4, 5.75), 4.2, turned(0, 180, 0), 0.5, light=8)
    outlined(p, star(13), (5.75, 5.6, 1.4), 3.2, turned(0, -90, 0), 0.4, True, 8)
    # the moon with its star
    m = turned(-8, 0, 0)
    moon_sign(p, (0, 10.2, -5.8), 7.5, m, thick=0.9)
    outlined(p, star(15), (0, 11.0, -5.9), 3.6, m, 0.7, light=12)
    # the ring and its worlds
    tilt = turned(17, 0, 8)
    middle = np.array((0, 8.8, 0.2))
    hoop(p, middle, 10.4, tilt, None, 2.9, 0.0, 24, ring_picture(rnd), 12)
    for g, r, kind, size in ((64, 10.6, "ocean", 1.8), (150, 10.2, "rust", 1.3), (262, 10.7, "giant", 2.0), (205, 10.2, "ocean", 0.9)):
        at = middle + tilt @ (math.sin(math.radians(g)) * r, 0.2, -math.cos(math.radians(g)) * r)
        planet(p, at, size, kind, turned(12, g, 16), light=5, turns=size > 1.5)
        if kind == "giant":
            hoop(p, at, 2.7, turned(24, 0, 20), "gold", 0.6, 0.25, 10, light=6)
    twinkles(p, ((6.6, 14.4, -5.0), (-8.6, 13.2, 3.0), (2.6, 16.4, 4.4), (-4.2, 15.6, -4.0), (9.4, 5.6, 6.6)))
    return p


def swirl_plate(p, at, size, m, thick=0.6, pair=False, phase=0.0):
    """A galaxy that turns in a golden frame; it looks along -z of m."""
    from wings3d import swirl

    at = np.array(at, float)
    p.round("void", at, size / 2, thick, m @ turned(90, 0, 0), pair, edge=0.2)
    p.picture(swirl(round(size * 4 * 0.94), 16, phase), at - m @ (0, 0, thick / 2 + 0.06), (size * 0.94, size * 0.94, 0.0), m, pair, "n", 15)
    hoop(p, at - m @ (0, 0, thick * 0.2), size / 2 + 0.15, m @ turned(90, 0, 0), "gold", 0.55, thick * 1.5, 12, pair=pair)


def robe(rnd, w, h):
    """Cloth of night sky with golden stars and a golden hem."""
    image = Image.new("RGBA", (w, h))
    cloud = {(x // 3, y // 4): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        for x in range(w):
            t = y / h
            c = ramp(("#140a3c", "#2a1470", "#4c28a8", "#7c44d4"), t * 0.85 + 0.12 * cloud[x // 3, y // 4])
            d = min(x, w - 1 - x)
            r = rnd.random()
            if d == 0 or y >= h - 2 or y == h - 5:
                c = ramp(("#fff0a0", "#f0b430", "#b87414"), 0.2 + 0.6 * t)
            elif r > 0.985:
                c = rgb("#ffffff")
            elif r > 0.965:
                c = rgb("#e8a8ff")
            image.putpixel((x, y), tuple(int(max(0, min(255, v))) for v in c[:3]) + (255,))
    return image


def galaxy_armour():
    """Plates of night sky with golden edges, a galaxy that turns over the heart, a planet on each shoulder and a long robe
    with stars on chains."""
    p = Piece(223, DARK)
    rnd = p.rnd
    p.box("void", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("cosmos", (2.3, 20.7, -3.5), (4.7, 5.6, 1.4), (8, -15, 0), True, rim=("gold", "udew", 1))
    p.box("cosmos", (1.9, 16.2, -3.4), (4.0, 3.2, 1.0), (6, -8, 12), True, rim=("gold", "ud", 1))
    p.box("cosmos", (0, 14.3, -3.3), (6.8, 1.9, 1.0), (6, 0, 0), rim=("gold", "ud", 1))
    m = turned(6, 0, 0)
    swirl_plate(p, (0, 19.9, -4.9), 5.0, m, 0.9)
    for i, g in enumerate((-60, 60, 180, 0, 120, -120)):
        k = m @ turned(0, 0, g)
        p.box("gold", np.array((0, 19.9, -4.95)) + k @ (0, 3.0, 0), (0.9, 0.9, 0.8), k @ turned(0, 0, 45), edge=0.7)
    # collar
    p.box("gold", (2.35, 24.0, -3.5), (4.9, 1.1, 1.0), (22, -16, 8), True)
    p.box("cosmos", (4.8, 25.0, 0), (1.0, 2.4, 6.4), (0, 0, -24), True, rim=("gold", "u", 1))
    p.box("cosmos", (0, 24.9, 2.8), (8.8, 2.4, 0.8), (-14, 0, 0), rim=("gold", "u", 1))
    # shoulders with their planets
    arms = len(p.boxes)
    for at, size, z in (((6.7, 24.6, 0), (4.4, 1.2, 6.8), -26), ((8.4, 23.0, 0), (4.0, 1.2, 7.6), -52), ((9.4, 21.0, 0), (3.4, 1.1, 7.0), -76)):
        k = turned(0, 0, z)
        p.box("cosmos", at, size, (0, 0, z), True)
        p.box("gold", np.array(at) + k @ (size[0] / 2 - 0.1, 0.12, 0), (0.7, 1.4, size[2] + 0.4), (0, 0, z), True)
        for s in (-1, 1):
            p.box("gold", np.array(at) + k @ (0, 0.1, s * size[2] / 2), (size[0], 1.3, 0.45), (0, 0, z), True)
    ring = ring_picture(rnd, 128, 8, 16)
    for s, kind, tilt in ((1, "giant", 24), (-1, "ocean", -20)):
        at = np.array((s * 8.3, 27.0, 0.0))
        planet(p, at, 2.4, kind, turned(10, 20, tilt), light=6, turns=True)
        hoop(p, at, 3.75, turned(14, 0, -tilt), None, 1.5, 0.0, 14, ring, 12)
        planet(p, at + (s * 3.4, 1.9, -1.8), 0.75, "rust" if s > 0 else "sun", light=8)
    outlined(p, star(13), (10.6, 21.4, 0), 2.9, turned(0, -90, 0) @ turned(-6, 0, 0), 0.5, True, 8)
    p.shoulders(arms)
    # belt
    p.box("void", (0, 12.7, 0), (9.6, 1.7, 6.2))
    p.box("gold", (0, 13.5, 0), (9.9, 0.5, 6.5))
    p.box("gold", (0, 11.9, 0), (9.9, 0.5, 6.5))
    p.round("gold", (0, 12.7, -3.5), 1.9, 0.8, (90, 0, 0))
    outlined(p, star(13, ("#ffffff", "#f4b8ff", "#b060f0")), (0, 12.75, -4.1), 3.0, np.eye(3), 0.5, light=15)
    # the robe
    cloth = len(p.boxes)
    for x, z, wide, long, y, lean, side in ((2.75, -3.75, 3.4, 8.2, -7, 7, 1), (5.35, 0, 5.6, 7.6, -90, 9, 1), (2.6, 3.75, 4.4, 8.0, 187, 7, 1)):
        k = turned(0, y, 0) @ turned(-lean, 0, 0)
        p.picture(robe(rnd, round(wide * 4), round(long * 4)), np.array((x, 11.9, z)) + k @ (0, -long / 2, 0), (wide, long, 0.5), k, True, "nsewd")
        p.picture(robe(rnd, round(wide * 3.2), round(long * 2.8)), np.array((x, 11.9, z)) + k @ (0.2, -long * 0.35, -0.55), (wide * 0.8, long * 0.7, 0.4), k, True, "nsewd")
    # stars on chains
    for x, z, long in ((1.0, -4.4, 3.4), (4.6, -4.4, 4.6), (6.6, -2.2, 3.6), (6.6, 2.2, 4.4)):
        p.box("gold", (x, 11.8 - long / 2, z), (0.25, long, 0.25), (0, 0, 0), True, edge=0.4)
        out = unit((max(0, x - 4.4), 0, z if x < 5 else 0))
        p.picture(star(9), (x, 11.4 - long, z), (1.9, 1.9, 0.3), turned(0, math.degrees(math.atan2(out[0], out[2])), 0), True, "ns", 10)
    p.skirt(cloth)
    # the back lies flat, so that a cape and wings fit over it
    p.box("void", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("cosmos", (2.2, 19.4, 2.62), (3.7, 7.0, 0.6), (0, 0, 0), True, rim=("gold", "udew", 1))
    p.box("gold", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    twinkles(p, ((11.6, 27.6, 2.4), (-12.0, 25.4, -2.6), (5.0, 29.0, -2.2), (-5.4, 28.8, 2.4)))
    return p


def galaxy_gauntlet():
    """Night sky in golden frames, a galaxy that turns on the back of the hand and a small world that circles the arm."""
    p = Piece(227, DARK)
    p.box("void", (1.3, -6.7, 0), (5.8, 4.8, 6.5))
    for s in (-1, 1):
        p.box("cosmos", (1.5, -6.6, s * 3.4), (4.4, 3.8, 0.8), rim=("gold", "udew", 1))
        p.picture(star(11), (1.5, -6.6, s * 3.86), (2.5, 2.5, 0.0), sides="n" if s < 0 else "s", light=12)
    p.box("cosmos", (4.4, -6.6, 0), (1.0, 4.0, 5.6), (0, 0, 3), rim=("gold", "udew", 1))
    swirl_plate(p, (5.1, -6.6, 0), 3.3, turned(0, -90, 3), 0.6)
    # the cuff with points like the rays of a star
    p.box("cosmos", (4.6, -3.9, 0), (0.8, 2.4, 7.0), (0, 0, -18), rim=("gold", "ud", 1))
    for s in (-1, 1):
        p.box("cosmos", (1.4, -3.9, s * 3.65), (6.0, 2.4, 0.8), (s * 16, 0, 0), rim=("gold", "ud", 1))
    # the world on its path
    tilt = turned(10, 0, -24)
    hoop(p, (2.0, -5.4, 0), 6.0, tilt, None, 1.0, 0.0, 16, ring_picture(p.rnd, 128, 6, 16), 12, part=(0.0, 0.56))
    planet(p, np.array((2.0, -5.4, 0)) + tilt @ (5.6, 0.1, -2.6), 1.25, "ocean", turned(20, 30, 10), light=6)
    # the wrist and the hand
    p.box("gold", (1.3, -8.95, 0), (6.2, 0.8, 6.9))
    p.box("void", (1.25, -10.3, 0), (5.7, 2.3, 6.4))
    p.box("cosmos", (4.2, -10.1, 0), (0.8, 2.0, 5.8), (0, 0, 3), rim=("gold", "ud", 1))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("nova", (4.7, -10.1, z), (0.5, 0.75, 0.75), (45, 0, 3), light=15)
        p.box("gold", (4.0, -11.4, z), (1.0, 1.3, 1.3), (0, 0, 8))
        p.box("cosmos", (3.6, -12.5, z), (1.1, 1.3, 1.15), (0, 0, -12), rim=("gold", "d", 1))
    p.box("cosmos", (0.4, -11.4, -3.4), (1.2, 1.4, 1.1), (12, 0, 0))
    twinkles(p, ((7.4, -2.6, 2.0), (6.4, -9.6, -3.4)), size=1.5)
    return p


def galaxy_boot():
    """A boot of night sky with golden stars around the collar, a moon on the shin and a golden tip that curls up."""
    p = Piece(229, DARK)
    p.box("gold", (0.7, 0.5, -0.9), (5.5, 1.0, 8.3))
    p.box("nova", (0.7, 1.1, -0.9), (5.6, 0.35, 8.4), light=13)
    p.box("cosmos", (0.65, 2.6, 0.1), (5.3, 2.6, 6.5))
    p.box("cosmos", (0.65, 2.2, -3.8), (5.2, 2.0, 2.8), (-6, 0, 0), rim=("gold", "d", 1))
    p.box("cosmos", (0.65, 3.5, -2.9), (4.6, 1.0, 3.6), (-24, 0, 0), rim=("gold", "d", 1))
    p.horn(["cosmos", "gold", "gold"], ((0.65, 2.0, -4.6), (0.65, 2.4, -7.2), (0.65, 4.8, -7.2)), 2.6, 0.6, 5)
    p.box("cosmos", (0.6, 6.0, 0), (5.2, 5.0, 6.4))
    p.box("cosmos", (0.65, 6.0, -3.45), (4.0, 4.4, 0.9), (-4, 0, 0), rim=("gold", "udew", 1))
    moon_sign(p, (0.65, 6.1, -4.05), 3.3, turned(-4, 0, 0))
    p.box("nova", (0.65, 6.6, -4.1), (0.8, 0.8, 0.6), (-4, 0, 45), light=15)
    p.box("gold", (0.65, 3.85, 0.3), (5.5, 0.6, 6.3))
    p.box("cosmos", (3.35, 5.8, 0.1), (0.7, 3.6, 5.6), rim=("gold", "udew", 1))
    swirl_plate(p, (3.85, 5.7, 0.2), 2.9, turned(0, -90, 0), 0.4)
    p.box("cosmos", (0.65, 5.8, 3.45), (4.2, 3.6, 0.8), rim=("gold", "udew", 1))
    # the collar
    p.box("cosmos", (0.7, 8.8, -3.55), (5.4, 2.4, 0.8), (-12, 0, 0), rim=("gold", "ud", 1))
    p.box("cosmos", (0.7, 8.6, 3.55), (5.4, 2.4, 0.8), (12, 0, 0), rim=("gold", "ud", 1))
    p.box("cosmos", (3.65, 8.8, 0), (0.8, 2.6, 7.0), (0, 0, -14), rim=("gold", "ud", 1))
    outlined(p, star(13), (0.7, 9.2, -4.3), 3.0, turned(-12, 0, 0), 0.5, light=10)
    outlined(p, star(13), (4.35, 9.2, -1.7), 2.8, turned(0, -90, 0) @ turned(-14, 0, 0), 0.5, light=10)
    outlined(p, star(13), (4.35, 9.2, 1.9), 2.8, turned(0, -90, 0) @ turned(-14, 0, 0), 0.5, light=10)
    # a small world above the ankle
    hoop(p, (3.2, 5.0, 0.6), 4.0, turned(14, 0, -18), None, 0.8, 0.0, 14, ring_picture(p.rnd, 128, 6, 16), 12, part=(0.0, 0.5))
    planet(p, (7.0, 6.3, 0.8), 1.0, "giant", turned(20, 30, 10), light=6)
    p.horn(["cosmos", "gold"], ((0.65, 2.6, 3.4), (0.65, 3.0, 5.2), (0.65, 5.0, 5.9)), 1.5, 0.4, 4)
    twinkles(p, ((5.6, 11.2, 0.4), (4.8, 2.2, 4.0)), size=1.5)
    return p


def star_cloth(rnd, w, h):
    """Deep space: a band of light goes across it, thousands of stars, a golden border along the sides."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    cloud = [{(x // k, y // k): rnd.uniform(-1, 1) for x in range(w) for y in range(h)} for k in (3, 6)]
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#0a0528", "#150a44", "#241062", "#321a7c"), t)
            way = 0.80 - 0.42 * (x / w) + 0.05 * math.sin(x * 0.25)  # the middle of the milky way
            glow = max(0, 1 - abs(t - way) * 5.2 + 0.28 * cloud[0][x // 3, y // 3] + 0.22 * cloud[1][x // 6, y // 6])
            c = mix(c, ramp(HAZE, min(1, glow)), min(1, glow * 1.1))
            r, d = rnd.random(), min(x, w - 1 - x)
            if d in (1, 2):
                c = ramp(("#fff0a0", "#f0b430", "#b87414"), 0.3 * (d - 1) + 0.5 * t)
            elif d in (0, 3):
                c = rgb("#6a3c0c" if d == 0 else "#0a0420")
            elif r > 0.985:
                c = rgb("#ffffff")
            elif r > 0.955:
                c = mix(c, "#d8b0ff", 0.6)
            px[x, y] = tuple(int(max(0, min(255, v))) for v in c[:3]) + (255,)
    return image


def galaxy_cape():
    """Deep space with the milky way; a planet with its ring comes out of it, two galaxies turn beside it and golden stars
    hang from the hem."""
    p = Piece(231, DARK)
    rnd = p.rnd
    place, at = drape(p, star_cloth(rnd, 60, 80))
    from wings3d import swirl

    def on(x, y, off):
        return at(x, y, off)[0]

    middle, out = at(0.2, 9.0, 1.7)
    p.part = "2"  # in one piece on the middle board, though it reaches over the joints
    planet(p, middle, 3.7, "giant", turned(12, 20, 24), light=5, turns=True)
    hoop(p, middle, 5.9, turned(24, 0, 20), None, 2.4, 0.0, 22, ring_picture(rnd), 12)
    p.part = ""
    planet(p, on(4.6, 3.6, 1.4), 1.3, "ocean", turned(10, 20, 30), light=6)
    planet(p, on(-4.7, 14.4, 1.4), 1.0, "rust", turned(40, 20, 10), light=6)
    tilt = -math.degrees(math.atan2(out[1], out[2]))
    for i, (x, y, size) in enumerate(((3.6, 16.0, 5.0), (-3.6, 3.6, 3.6))):
        p.picture(swirl(round(size * 4), 16, i * 1.1), on(x, y, 1.2), (size, size, 0.0), turned(tilt + 14, 12 * (-1) ** i, 0), sides="ns", light=15)
    twinkles(p, [on(x, y, 1.5) for x, y in ((-5.2, 7.6), (5.4, 11.6), (-1.0, 15.4), (1.6, 2.6), (-5.4, 17.6), (0.6, 18.6))], turns=False)
    for i in range(7):  # stars on chains under the hem
        u = 0.07 + 0.86 * i / 6
        spot, _ = place(u, 0.97, 0.35)
        long = (1.6, 2.6, 1.8, 3.2, 1.8, 2.6, 1.6)[i]
        p.box("gold", spot + np.array((0, -long / 2, 0.1)), (0.25, long, 0.25), edge=0.4)
        p.picture(star(11 if i % 2 else 9), spot + np.array((0, -long - 0.8, 0.1)), (2.4 if i % 2 else 1.9,) * 2 + (0.3,), sides="ns", light=10)
    # the yoke
    p.horn("cosmos", ((-5.3, 0.2, 0.7), (-2.6, -1.4, 1.8), (2.6, -1.4, 1.8), (5.3, 0.2, 0.7)), 2.1, 2.1, 7, tip=False, flat=0.7)
    p.horn("gold", ((-4.7, -0.6, 1.8), (-2.0, -3.0, 2.4), (2.0, -3.0, 2.4), (4.7, -0.6, 1.8)), 0.6, 0.6, 9, tip=False)
    moon_sign(p, (0, -1.4, 2.9), 4.2, turned(0, 180, 0))
    p.box("nova", (0, -0.8, 2.9), (0.95, 0.95, 0.8), (0, 0, 45), light=15)
    p.round("gold", (4.9, 0.2, 1.5), 1.8, 1.0, (90, 0, 0), True)
    outlined(p, star(13), (4.9, 0.2, 2.4), 3.0, turned(0, 180, 0), 0.5, True, 10)
    return p


def galaxy_coat(coat):
    """Under the plates: sleeves and trousers of night sky with golden bands."""
    top, low = coat(5), coat(6)
    top.sleeve("void", 7, "cosmos", drop=(2.6, 1.0, 0.0, 0.0), tone=0.06)
    low.all("chest", 0, 12, "void").all("leg", 0, 12, "void", tone=0.03)
    low.put("leg", "front", 0.5, 2, 3, 4, "cosmos", rim=("gold", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "cosmos", rim=("gold", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_galaktyki": (galaxy_helm, "head"),
    "zbroja_galaktyki": (galaxy_armour, "body"),
    "rekawice_galaktyki": (galaxy_gauntlet, "arm"),
    "buty_galaktyki": (galaxy_boot, "leg"),
    "peleryna_galaktyki": (galaxy_cape, "cape"),
}
JOINTS = {"peleryna_galaktyki": CAPE_JOINTS}
COATS = {"zbroja_galaktyki": galaxy_coat}
