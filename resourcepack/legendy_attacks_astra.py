"""Shapes of the bow of stars (Astra): a star map. Thin lines join bright stars, arrows are comets, and a round piece of
the night sky opens over the hall. See `legendy_attacks.py`.

Everything that shines is cream white in the middle and turns lilac and night blue where it ends. A line of the map stops
a little before the star it leads to, as on a printed map: that is what makes stars and lines a constellation.
"""

import math

import numpy as np

import legendy_weapons
from legendy_attack_kit import LEAN, LOWEST, UPRIGHT, bands, blur, crossed, face, fbm, flat, over, paint, plane, sheet_of, shining, soft, standing, strip, tone
from weapon_kit import Sprite

NIGHT = ((0, 30, 26, 104, 0), (.12, 52, 44, 158, .3), (.26, 84, 76, 216, .62), (.42, 136, 122, 255, .9), (.6, 196, 180, 255, 1), (.76, 244, 226, 255, 1),
         (.88, 255, 249, 214, 1), (1, 255, 255, 255, 1))
SUN = ((0, 70, 44, 168, 0), (.12, 96, 66, 206, .34), (.28, 162, 116, 246, .7), (.42, 232, 170, 226, .94), (.56, 255, 214, 128, 1), (.74, 255, 238, 170, 1),
       (.9, 255, 252, 226, 1), (1, 255, 255, 255, 1))
FRAMES = 3


class Chart:
    """A star map of `w` x `h` pixels: how bright every pixel is."""

    def __init__(self, w, h):
        self.x, self.y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
        self.heat = np.zeros((h, w))

    def add(self, heat):
        self.heat = np.maximum(self.heat, heat)

    def line(self, a, b, wide=1.6, bright=.62, gap=5.0, glow=.24):
        """A thin line that keeps `gap` pixels away from both ends."""
        a, b = np.array(a, float), np.array(b, float)
        way = b - a
        long = np.hypot(*way)
        if long <= 2 * gap:
            return
        a, b = a + way * gap / long, b - way * gap / long
        way = b - a
        s = np.clip(((self.x - a[0]) * way[0] + (self.y - a[1]) * way[1]) / (way @ way), 0, 1)
        off = np.hypot(self.x - a[0] - s * way[0], self.y - a[1] - s * way[1])
        self.add(bright * soft(wide / 2 + .5 - off, 0, 1))
        self.add(glow * np.clip(1 - off / (wide * 2.6), 0, 1))

    def star(self, x, y, size, bright=1.0, thin=.5, slant=0.0):
        """Four rays, `size` pixels long; with `slant` four shorter ones between them."""
        if not size:
            return
        dx, dy = self.x - x, self.y - y

        def rays(u, v, reach):
            return np.clip(1.3 - (np.abs(u / reach) ** thin + np.abs(v / reach) ** thin) ** (1 / thin), 0, 1)
        self.add(bright * rays(dx, dy, size))
        if slant > .05:
            self.add(bright * .8 * rays((dx + dy) * .7071, (dx - dy) * .7071, size * slant))
        self.add(.4 * bright * np.clip(1 - np.hypot(dx, dy) / (size * .62), 0, 1))

    def ring(self, x, y, r, wide=1.5, bright=.6, glow=.22, part=None):
        """A circle; `part` (an array 0..1 for every angle) dims pieces of it."""
        dx, dy = self.x - x, self.y - y
        off = np.abs(np.hypot(dx, dy) - r)
        dim = 1 if part is None else part(np.arctan2(dy, dx))
        self.add(bright * dim * soft(wide / 2 + .5 - off, 0, 1))
        self.add(glow * dim * np.clip(1 - off / (wide * 2.8), 0, 1))

    def path(self, points, sizes, wide=1.6, bright=.62, closed=False, gap=.62):
        """A constellation: the points in turn, each a star of its size, joined by lines."""
        for (a, sa), (b, sb) in zip(zip(points, sizes), list(zip(points, sizes))[1:] + ([(points[0], sizes[0])] if closed else [])):
            self.line(a, b, wide, bright, gap * max(sa, sb))
        for (x, y), size in zip(points, sizes):
            self.star(x, y, size)

    def paint(self, ramp=NIGHT, levels=12):
        return paint(self.heat, ramp, levels)


def wave(t, shift=0.0):
    return .5 + .5 * math.cos(2 * math.pi * (t + shift))


# ---------------------------------------------------------------- stars

def gwiazda_duza(t):
    """A great star that twinkles: its long rays and the short ones between them take turns."""
    c = Chart(64, 64)
    c.star(32, 32, 27 + 5 * wave(t), 1, .5, .44 + .22 * wave(t, .5))
    return c.paint(SUN)


def gwiazda_mala(t):
    c = Chart(32, 32)
    c.star(16, 16, 12 + 4 * wave(t), 1, .55, .3 * wave(t, .5))
    return c.paint(SUN)


def gwiazda_blysk():
    """The flash of a shot and of a hit: eight thin rays, a broken ring, sparks at the ends."""
    c = Chart(128, 128)
    c.star(64, 64, 62, 1, .42, .62)
    c.ring(64, 64, 33, 1.4, .5, .2, lambda a: .25 + .75 * (np.cos(a * 4) < .25))
    rng = np.random.default_rng(5)
    for k in range(8):
        a, r = math.radians(22.5 + 45 * k + rng.uniform(-9, 9)), rng.uniform(36, 52)
        c.star(64 + math.cos(a) * r, 64 + math.sin(a) * r, rng.uniform(4, 8))
    return c.paint(SUN)


def gwiazda_pyl(t):
    """Star dust: small stars that light up one after another."""
    c = Chart(64, 64)
    rng = np.random.default_rng(21)
    for k in range(15):
        x, y, size = rng.uniform(7, 57), rng.uniform(7, 57), rng.uniform(3.2, 7.5)
        on = wave(t, k / 5)
        c.star(x, y, size * (.55 + .45 * on), .35 + .65 * on)
    return c.paint()


def gwiazda_krag():
    """A ring of the map: a thin line, a second one inside, and stars on it like beads."""
    c = Chart(128, 128)
    c.ring(64, 64, 58, 1.8, .72, .3)
    c.ring(64, 64, 52, 1, .3, .1, lambda a: (np.sin(a * 20) > -.2) * 1.0)
    for k in range(12):
        a = 2 * math.pi * k / 12
        c.star(64 + math.cos(a) * 58, 64 + math.sin(a) * 58, 6 if k % 3 else 11)
    return c.paint()


# ---------------------------------------------------------------- lines and arrows

def gwiazda_linia():
    """A piece of a line of the map, top ahead; the pieces join without a seam."""
    u, _ = plane(16, 64)
    off = np.abs(u)
    return paint(np.maximum(.66 * soft(.3 - off, 0, .16), .34 * np.clip(1 - off, 0, 1) ** 1.4), NIGHT, 12)


def gwiazda_strzala():
    """An arrow of light, its point at the top: a head like a drawn-out star, a thin shaft, feathers of blue light."""
    w, h = 32, 112
    c = Chart(w, h)
    dx, dy = np.abs(c.x - 16), c.y - 19
    head = np.clip(1.32 - (np.abs(dx / 13) ** .62 + np.abs(dy / np.where(dy < 0, 19, 27)) ** .62) ** (1 / .62), 0, 1)
    c.add(head)
    c.add(np.where((c.y > 19) & (c.y < 109), np.maximum(.97 * soft(1.5 - dx, 0, .9), .34 * np.clip(1 - dx / 6, 0, 1)), 0))
    barb = c.y - 78 - dx * 1.15  # the feathers slant back
    for k in range(3):
        c.add(np.where((dx < 11) & (barb > 9 * k) & (barb < 9 * k + 5.5), .62 - .022 * dx, 0))
    c.add(.3 * np.clip(1 - np.hypot(dx / 12, dy / 24), 0, 1))
    return c.paint(SUN)


def gwiazda_struna():
    """The string of the bow, one even colour. It is seen from the side, where the game takes light away."""
    return tone(np.ones((16, 16)), (196, 236, 255))


def gwiazda_promien():
    """The way of the great arrow: a white core and light that streams along it."""
    h, w = 64, 32
    u, v = plane(w, h)
    off = np.abs(u)
    grain = fbm((h, w), (2, 9), 31)
    heat = np.maximum(soft(.2 - off, 0, .1), .7 * soft(.42 - off, 0, .2))
    heat = np.maximum(heat, np.clip(1 - off, 0, 1) ** 1.2 * (.14 + .5 * soft(grain, .42, .72)))
    return paint(heat, NIGHT, 12)


def gwiazda_ogon(t):
    """The tail of a comet, its head at the top: threads of light that part behind it."""
    h, w = 96, 48
    u, v = plane(w, h)
    y = (v + 1) / 2
    wide = .3 + .62 * y ** .8
    across = np.abs(u) / wide
    threads = fbm((h, w), (3, 11), 41, -t)
    heat = np.clip(1 - across, 0, 1) ** .8 * (1 - y) ** .85 * (.5 + .9 * soft(threads, .36, .66))
    core = soft(.15 * (1 - y) - np.abs(u + .05 * np.sin(y * 9 + 2 * math.pi * t)), 0, .08) * (1 - y * .7)
    head = np.clip(1.15 - np.hypot(u / .52, (y - .06) / .1), 0, 1)
    return paint(np.maximum.reduce([heat, core, head]), NIGHT, 12)


def gwiazda_smuga():
    """A line drawn over the floor: a bright groove, a halo, and small stars that stay in it. The top is where it goes."""
    c = Chart(32, 256)
    c.line((16, 0), (16, 256), 3.4, .86, 0, .42)
    rng = np.random.default_rng(3)
    for k in range(9):
        c.star(16 + rng.uniform(-6, 6), 14 + 28.5 * k + rng.uniform(-6, 6), rng.uniform(5, 9))
    return c.paint()


# ---------------------------------------------------------------- constellations

def gwiazda_trojkat():
    """Three arrows met: a triangle with a star in every corner and one in the middle."""
    c = Chart(96, 96)
    corners = [(48 + math.sin(a) * 38, 53 - math.cos(a) * 38) for a in (0, 2 * math.pi / 3, 4 * math.pi / 3)]
    c.path(corners, [15, 15, 15], 1.8, .7, True, .6)
    for corner in corners:
        c.line(corner, (48, 53), 1, .3, 9, .1)
    c.star(48, 53, 8)
    return c.paint()


def gwiazda_uklad():
    """A small constellation that appears on whoever was hit."""
    c = Chart(96, 96)
    c.path([(12, 60), (30, 34), (47, 50), (66, 26), (84, 42)], [9, 13, 10, 16, 8], 1.7, .66)
    c.path([(47, 50), (58, 78)], [0, 11], 1.7, .66)
    return c.paint()


def gwiazda_pole():
    """The part of the floor the rain falls on: the plate of a star map, with a ring of ticks and constellations."""
    n = 160
    c = Chart(n, n)
    c.ring(80, 80, 76, 1.8, .7, .3)
    c.ring(80, 80, 69, 1, .34, .1)
    ticks = lambda a: (np.abs(np.sin(a * 24)) > .93) * 1.0
    c.ring(80, 80, 72.5, 6, .42, 0, ticks)
    c.ring(80, 80, 38, 1, .3, .1, lambda a: (np.sin(a * 18) > 0) * 1.0)
    for points, sizes in (([(28, 74), (44, 50), (66, 44), (84, 26), (108, 34)], (7, 10, 6, 12, 7)), ([(132, 66), (118, 86), (126, 110), (104, 122)], (10, 6, 8, 11)),
                          ([(42, 98), (56, 116), (78, 106), (86, 130)], (11, 7, 9, 7)), ([(80, 66), (96, 80), (78, 92), (66, 76)], (8, 6, 9, 6))):
        c.path(points, sizes, 1.3, .52)
    dark = np.where(np.hypot(c.x - 80, c.y - 80) < 76, .34, 0)
    return over(c.paint(), tone(dark, (22, 18, 74)))


def gwiazda_lukowa():
    """The stars around the great bow: its limbs drawn once more, larger. The right side is the way of the arrow."""
    c = Chart(64, 96)
    limb = [(45 - 45 * (k / 22) ** 2, 51 - 2 * k) for k in (20, 15, 8.5, 0, -8.5, -15, -20)]
    c.path(limb, (12, 7, 10, 16, 10, 7, 12), 1.8, .74)
    return c.paint(SUN)


# ---------------------------------------------------------------- the sky

def sky(w, h, seed, shift=0.0):
    """Night with a milky way across it (RGB 0..1)."""
    u, v = plane(w, h)
    cloud = fbm((h, w), (4, 6), seed)
    band = np.clip(1 - np.abs(v * .8 + u * .55 + (cloud - .5) * 1.1 + shift) / .62, 0, 1)
    deep = np.stack([np.full((h, w), c) for c in (14, 12, 52)], axis=-1)
    for heat, color in ((bands(.35 + .65 * cloud, 5) * .5, (40, 34, 122)), (bands(band, 6) * .8, (106, 66, 196)), (bands(np.clip(band * 1.7 - .8, 0, 1) * soft(cloud, .3, .7), 5), (226, 148, 232))):
        deep = deep * (1 - heat[..., None]) + np.array(color) * heat[..., None]
    return deep / 255


def gwiazda_okno(t):
    """A round piece of the night sky, seen from below at a slant. Twice as wide as it is high."""
    w, h = 192, 96
    c = Chart(w, h)
    dx, dy = (c.x - w / 2) / 90, (c.y - h / 2) / 42
    r = np.hypot(dx, dy)
    rng = np.random.default_rng(77)
    for k in range(58):
        a, away = rng.uniform(0, 6.3), math.sqrt(rng.uniform(0, .8))
        x, y, size = w / 2 + math.cos(a) * away * 90, h / 2 + math.sin(a) * away * 42, rng.choice((1.4, 1.8, 2.4, 5, 9), p=(.4, .28, .14, .12, .06))
        c.star(x, y, size * (.75 + .25 * wave(t, k / 7)) + .4, .55 + .45 * wave(t, k / 7), .6)
    c.path([(48, 40), (66, 28), (84, 38), (106, 30)], (6, 9, 6, 10), 1, .5)
    c.path([(108, 66), (128, 56), (146, 62)], (8, 6, 9), 1, .5)
    inside = r < 1
    c.heat = np.where(inside, c.heat, 0)
    rim = np.abs(r - .985)
    edge = np.maximum(soft(.03 - rim, 0, .012) * (.84 + .16 * np.sin(np.arctan2(dy, dx) * 3 + 2 * math.pi * t)), .44 * np.clip(1 - rim / .1, 0, 1))
    night = np.concatenate([sky(w, h, 78), (inside * .94)[..., None]], axis=-1)
    night[..., :3] *= (1 - .55 * soft(r, .62, .98))[..., None]
    return over(paint(edge, SUN, 12), over(c.paint(), night))


def gwiazda_deszcz(t):
    """Arrows on their way down, seen from the side; a frame later each is a quarter of the picture lower."""
    w, h = 64, 128
    heat = np.zeros((h, w))
    x, y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    rng = np.random.default_rng(13)
    for k in range(8):
        px, foot, long = round(5 + 7.6 * k + rng.uniform(-2, 2)) + .5, (rng.uniform(0, 128) + 128 * t) % 128, rng.uniform(46, 66)
        up, off = (foot - y) % 128, np.abs(x - px)  # how far above the point
        point = np.where(up < 9, .75 * np.minimum(up, 2.6 * (9 - up)), 0)  # a slender head with barbs
        heat = np.maximum(heat, soft(point + .45 - off, 0, .7) * (up < 9))
        heat = np.maximum(heat, np.where((up >= 8) & (up < 31), .8 * soft(1.1 - off, 0, .6), 0))
        barb = up - 23 - off * 1.4  # feathers, slanting up and away
        heat = np.maximum(heat, np.where((off < 3.2) & (barb > 0) & (barb < 7), .58, 0))
        heat = np.maximum(heat, np.where((up > 26) & (up < long), .5 * np.clip(1 - (up - 26) / (long - 26), 0, 1) * soft(1.2 - off, 0, .8), 0))
    fade = soft(y, 0, 26)
    return paint(np.maximum(heat, blur(heat, 1.5) * .5) * fade, NIGHT, 12)


def gwiazda_odprysk():
    """An arrow of light breaks on the floor: a low star with splinters that jump up. The floor is the lower edge."""
    c = Chart(64, 48)
    c.star(32, 40, 25, 1, .46)
    rng = np.random.default_rng(9)
    for k in range(9):
        a, far = math.radians(-168 + 19.5 * k), rng.uniform(17, 36)
        x, y = 32 + math.cos(a) * far, 40 + math.sin(a) * far
        c.line((32 + math.cos(a) * far * .45, 40 + math.sin(a) * far * .45), (x, y), 1.5, .6, 0, .16)
        c.star(x, y, rng.uniform(2.6, 5))
    return c.paint()


# ---------------------------------------------------------------- the falling star

def gwiazda_spadajaca(t):
    """A star that falls straight down: the star at the foot of the picture, its burning tail above."""
    w, h = 96, 224
    u, v = plane(w, h)
    y = (np.arange(h)[:, None] + .5) / h * np.ones((1, w))  # 0 at the end of the tail, 1 at the foot
    body = 178 / 224
    up = np.clip((body - y) / body, 0, 1)
    wide = .16 + .56 * (1 - up) ** 1.25
    threads = fbm((h, w), (4, 9), 51, t)
    tail = np.where(y < body, np.clip(1 - np.abs(u) / wide, 0, 1) ** .7 * (1 - up) ** .75 * (.42 + 1.0 * soft(threads, .34, .64)), 0)
    c = Chart(w, h)
    c.star(48, 178, 41 + 5 * wave(t), 1, .5, .5 + .14 * wave(t, .5))
    glow = np.clip(1 - np.hypot(c.x - 48, c.y - 178) / 44, 0, 1) ** 1.3 * .8
    return paint(np.maximum.reduce([tail, c.heat, glow]), SUN, 12)


def gwiazda_wybuch():
    """The star bursts: great rays, thinner ones between them, rings, and splinters of stars."""
    n = 192
    c = Chart(n, n)
    c.star(96, 96, 94, 1, .4, .72)
    x, y = c.x - 96, c.y - 96
    r, a = np.hypot(x, y), np.arctan2(y, x) / (2 * math.pi) % 1
    rng = np.random.default_rng(61)
    for k in range(26):
        middle, far, half = (k + rng.uniform(-.4, .4)) / 26, rng.uniform(48, 90), rng.uniform(.9, 2.2)
        off = np.abs((a - middle + .5) % 1 - .5) * 2 * math.pi * r
        c.add(np.where(r < far, soft(half * (1 - r / far) + .3 - off, 0, .7) * (.9 - .5 * r / far), 0))
        turn = 2 * math.pi * middle
        c.star(96 + math.cos(turn) * far, 96 + math.sin(turn) * far, rng.uniform(3, 8))
    c.ring(96, 96, 58, 2, .6, .24, lambda q: .3 + .7 * (np.sin(q * 5 + 1) > -.3))
    c.add(np.clip(1.25 - r / 25, 0, 1))
    return c.paint(SUN)


def gwiazda_slup(t):
    """Light that shoots up where the star fell; the floor is the lower edge."""
    w, h = 64, 192
    u, v = plane(w, h)
    y = (v + 1) / 2  # 1 at the foot
    streams = fbm((h, w), (3, 10), 71, t)
    wide = .4 + .5 * y ** 3
    heat = np.clip(1 - np.abs(u) / wide, 0, 1) ** .8 * (.3 + .75 * y) * (.45 + .9 * soft(streams, .36, .66)) * soft(y, 0, .3)
    core = soft(.17 * y ** .5 - np.abs(u), 0, .1) * soft(y, .02, .3)
    return paint(np.maximum(heat, core), SUN, 12)


def star_line(k, r=72.0, n=160):
    """Both ends of line `k` of the great star on a picture of `n` pixels; the first point is straight ahead."""
    at = lambda i: (n / 2 + math.sin(math.radians(144 * i)) * r, n / 2 - math.cos(math.radians(144 * i)) * r)
    return at(k), at(k + 1)


def gwiazda_slad():
    """What the great star leaves on the floor: its burnt lines, still warm, and a glow where the fallen one lies."""
    n = 160
    c = Chart(n, n)
    for k in range(5):
        c.line(*star_line(k), 2, .5, 0, .24)
        c.star(*star_line(k)[0], 8, .8)
    c.add(.6 * np.clip(1 - np.hypot(c.x - 80, c.y - 80) / 20, 0, 1))
    soot = Chart(n, n)
    for k in range(5):
        soot.line(*star_line(k), 7, 1, -3, .5)
    dark = np.maximum(soot.heat, np.clip(1.3 - np.hypot(c.x - 80, c.y - 80) / 34, 0, 1)) * (.7 + .5 * fbm((n, n), (9, 9), 81))
    return over(c.paint(), tone(bands(np.clip(dark, 0, 1), 4), (18, 14, 40), .6))


# ---------------------------------------------------------------- the bow itself

def bow(pull):
    """The bow with its string pulled `pull` (0..1): the limbs bend towards the archer."""
    plain = legendy_weapons.finish("astra", legendy_weapons.astra())
    s = Sprite(plain.mats, plain.grip, plain.grip_x)
    bend = lambda y: round(4.4 * pull * min(1, abs(y - 24) / 21) ** 2)
    for (x, y), mat in plain.px.items():
        if mat != "string":
            s.dot(x - bend(y), y, mat, plain.shade.get((x, y)))
    for x0, y0, x1, y1, z, mat, shade in plain.extras:
        off = bend((y0 + y1) / 2)
        s.box(x0 - off, y0, x1 - off, y1, z, mat, shade)
    return s


def nocked(pull):
    """The column of the drawing in which the arrow sits on the string."""
    return round(12 - 12 * pull)


def pulled(pull):
    """The texture of the bow frame by frame."""
    strip_ = []

    def maker(t):
        if not strip_:
            strip_.append(np.asarray(bow(pull).texture(), dtype=float) / 255)
        side = strip_[0].shape[1]
        k = round(t * strip_[0].shape[0] / side)
        return strip_[0][k * side:(k + 1) * side]
    return maker


def string(sprite, pull, half=.36):
    """The pulled string: two straight pieces that run from the tips of the limbs to the arrow."""
    nock, y, tip = nocked(pull) - 8, 24.5 + sprite.base(), 12 - round(4.4 * pull) - 8
    parts = []
    for side in (1, -1):
        away, high = tip + .5 - nock, 21
        long, angle = math.hypot(away, high), math.degrees(math.atan2(away, high))
        low, top = (y, y + long) if side > 0 else (max(LOWEST, y - long), y)
        shine = face("s", (2, 2, 14, 14))
        parts.append({"from": [nock - half, round(low, 3), 8 - half], "to": [nock + half, round(top, 3), 8 + half], "shade": False, "light_emission": 15,
                      "faces": {way: shine for way in ("north", "south", "east", "west", "up", "down")},
                      "rotation": {"axis": "z", "angle": round(-side * angle, 2), "origin": [nock, y, 8]}})
    return parts


def on_the_string(sprite, nock, wide=5.0):
    """The arrow of light on the bow, on two sheets that cross along its way (+x)."""
    y, tip = 24.5 + sprite.base(), nock + 33
    sheets = []
    for angle in (LEAN, -LEAN):
        sheets.append({"from": [nock - 8, y, 8 - wide], "to": [tip - 8, y, 8 + wide], "shade": False, "light_emission": 15,
                       "faces": {"up": {**face("a", (0, 0, 16, 16)), "rotation": 90}, "down": {**face("a", (0, 16, 16, 0)), "rotation": 270}},
                       "rotation": {"axis": "x", "angle": angle, "origin": [8, y, 8]}})
    return sheets


def fan(sprite, nock, spread=11, wide=5.0):
    """Three arrows on the string at once, in the plane of the bow."""
    y = 24.5 + sprite.base()
    return [{"from": [nock - 8, y - wide, 8], "to": [nock + 25, y + wide, 8], "shade": False, "light_emission": 15,
             "faces": {"south": {**face("a", (0, 0, 16, 16)), "rotation": 90}, "north": {**face("a", (0, 0, 16, 16)), "rotation": 270}},
             "rotation": {"axis": "z", "angle": angle, "origin": [nock - 8, y, 8]}} for angle in (-spread, 0, spread)]


def looks():
    """The bow with its stars around it, right after the great shot."""
    return {"reka_astra_mapa": ({"o": "gwiazda_lukowa"}, [stars_around()])}


def stars_around():
    return sheet_of("o", "z", 0, 32, -16, 32, at=8)


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("gwiazda_krag", "gwiazda_pole", "gwiazda_slad")}
    for name in ("gwiazda_duza", "gwiazda_mala", "gwiazda_blysk", "gwiazda_pyl", "gwiazda_trojkat", "gwiazda_uklad", "gwiazda_wybuch"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    upright = lambda half, foot, top: (standing("t", 8 - half, 8 + half, foot, top, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name in ("gwiazda_linia", "gwiazda_promien", "gwiazda_ogon"):
        made[name] = ({"t": name}, crossed("t", .5))
    made["gwiazda_smuga"] = ({"t": "gwiazda_smuga"}, [sheet_of("t", "y", 0, 16, 0, 16)])
    made["gwiazda_okno"] = ({"t": "gwiazda_okno"}, strip("t", 1, .5), UPRIGHT)
    # One block high, feet on the ground; the falling star has its middle on the origin.
    made["gwiazda_deszcz"] = ({"t": "gwiazda_deszcz"}, *upright(4, 8, 24))
    made["gwiazda_odprysk"] = ({"t": "gwiazda_odprysk"}, *upright(32 / 3, 8 - 16 / 6, 24 - 16 / 6))
    made["gwiazda_slup"] = ({"t": "gwiazda_slup"}, *upright(16 / 6, 8, 24))
    made["gwiazda_spadajaca"] = ({"t": "gwiazda_spadajaca"}, *upright(48 / 14, 8 - 46 / 14, 8 + 178 / 14))
    made["gwiazda_strzala"] = ({"t": "gwiazda_strzala"}, crossed("t", 32 / 112 / 2))
    for name, pull in (("pol", .45), ("pelny", 1)):
        drawn = bow(pull)
        held, bent = legendy_weapons.held("astra", drawn), legendy_weapons.relief(drawn) + string(drawn, pull)
        parts = bent + on_the_string(drawn, nocked(pull))
        light = {"t": "gwiazda_luk_" + name, "a": "gwiazda_strzala", "s": "gwiazda_struna"}
        made["reka_astra_" + name] = (light, parts, held)
        if pull == 1:
            made["reka_astra_trzy"] = (light, bent + fan(drawn, nocked(pull)), held)
            made["reka_astra_mapa_pelny"] = ({**light, "o": "gwiazda_lukowa"}, parts + [stars_around()], held)
    return made


PICTURES = {
    "gwiazda_duza": (gwiazda_duza, FRAMES, 2), "gwiazda_mala": (gwiazda_mala, FRAMES, 2), "gwiazda_blysk": (gwiazda_blysk, 1, 1), "gwiazda_pyl": (gwiazda_pyl, FRAMES, 3),
    "gwiazda_krag": (gwiazda_krag, 1, 1), "gwiazda_linia": (gwiazda_linia, 1, 1), "gwiazda_promien": (gwiazda_promien, 1, 1), "gwiazda_ogon": (gwiazda_ogon, FRAMES, 2),
    "gwiazda_smuga": (gwiazda_smuga, 1, 1), "gwiazda_trojkat": (gwiazda_trojkat, 1, 1), "gwiazda_uklad": (gwiazda_uklad, 1, 1), "gwiazda_pole": (gwiazda_pole, 1, 1),
    "gwiazda_lukowa": (gwiazda_lukowa, 1, 1), "gwiazda_okno": (gwiazda_okno, FRAMES, 4), "gwiazda_deszcz": (gwiazda_deszcz, 4, 1), "gwiazda_odprysk": (gwiazda_odprysk, 1, 1),
    "gwiazda_spadajaca": (gwiazda_spadajaca, FRAMES, 2), "gwiazda_wybuch": (gwiazda_wybuch, 1, 1), "gwiazda_slup": (gwiazda_slup, FRAMES, 2), "gwiazda_slad": (gwiazda_slad, 1, 1),
    "gwiazda_luk_pol": (pulled(.45), 8, 3), "gwiazda_luk_pelny": (pulled(1), 8, 3), "gwiazda_strzala": (gwiazda_strzala, 1, 1), "gwiazda_struna": (gwiazda_struna, 1, 1),
}
