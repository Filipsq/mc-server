"""Pictures of the extras for shots in Łowcy ({@code lowy_extras.py}).

Every look has a small piece (a petal, a star, a flame), silk for its ribbon, a line of light and a wreath. Sakura,
Galaktyka and Feniks also have the big pictures that open at the end of an attack.
"""

import math
import random
from typing import Callable, NamedTuple

from PIL import Image

from lowy_shots_kit import picture

WHITE = (255, 255, 255)


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, k):
    k = min(1, max(0, k))
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))


def ramp(stops, t):
    """The colour at {@code t} between pairs of a place and its colour."""
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        if t <= t1:
            return mix(c0, c1, (t - t0) / (t1 - t0))
    return stops[-1][1]


def empty(wide, high):
    return Image.new("RGBA", (wide, high), (0, 0, 0, 0))


def paint(wide, high, colour):
    """{@code colour(x, y)} gives each pixel, seen from its middle; None leaves it empty."""
    image = empty(wide, high)
    for y in range(high):
        for x in range(wide):
            found = colour(x + .5, y + .5)
            if found:
                image.putpixel((x, y), found if len(found) == 4 else (*found, 255))
    return image


def turned(image, degrees):
    """The picture turned to the left. Its pixels stay whole, which they do not if it is turned as it is."""
    if degrees % 90 == 0:
        return image.rotate(degrees, expand=True)
    big = image.resize((image.width * 6, image.height * 6), Image.NEAREST).rotate(degrees, Image.BICUBIC, expand=True)
    small = big.resize((round(big.width / 6), round(big.height / 6)), Image.BOX)
    small.putalpha(small.getchannel("A").point(lambda a: 255 if a > 120 else 0))
    return small


def stepped(size, height, colours):
    """Pixel art from a height: {@code height(dx, dy)} is 0 at the edge and 1 at the heart, {@code dx} from -1 to 1."""
    half = size / 2

    def colour(x, y):
        h = height((x - half) / half, (y - half) / half)
        return None if h <= 0 else colours[min(len(colours) - 1, int(h * len(colours)))]

    return paint(size, size, colour)


# ---------------------------------------------------------------- small pieces, 16x16

def petal(size, half, notch, seed, light=0.0):
    """A petal of a cherry blossom: its base is the middle of the lower edge, its tip has a notch."""
    pale, soft, pink, rose, deep, wine = (rgb(c) for c in ("#ffe8f2", "#ffc9de", "#ff9ec5", "#f471a6", "#de4280",
                                                           "#962256"))
    rnd = random.Random(seed)
    stops = [(0, wine), (.1, deep), (.26, rose), (.5, pink), (.76, soft), (1, pale)]

    def edge(angle):
        k = abs(angle) / half
        return 0 if k >= 1 else math.cos(k * math.pi / 2) ** .5 * (1 - notch * math.exp(-(abs(angle) / .062) ** 1.6))

    # The widest a petal gets decides how the picture fills its square.
    wide = max(math.sin(a / 100 * half) * edge(a / 100 * half) for a in range(100))

    def colour(x, y):
        dx, dy = (x - size / 2) / (size / 2 - .5) * wide, (size - y) / (size - 1)
        r, angle = math.hypot(dx, dy), math.atan2(dx, dy)
        limit = edge(angle)
        if r > limit:
            return None
        found = ramp(stops, min(1, r * .97 + light))
        # Veins fan out of the base and are gone before the tip.
        for vein in (-.42, -.21, 0, .21, .42):
            far = abs(angle - vein * half * 1.7) * r * size
            if far < .75 and .16 < r < .8 - abs(vein) * .3:
                found = mix(found, deep, .3 * (1 - r))
        # The left half lies a little in the shade, so that the petal looks folded along its middle.
        if angle < 0:
            found = mix(found, rose, .13)
        if r / limit > .3 and min((limit - r) * size, (half - abs(angle)) * r * size * 1.4) < 1.5:
            found = mix(found, WHITE, .85)
        return mix(found, WHITE, .18) if rnd.random() < .1 else found

    image = paint(size, size, colour)
    image.info["wide"] = wide
    return image


def sparkle(colours, arms=4, thin=.17, short=.5):
    """A star of light: long straight arms, and shorter ones between them."""

    def height(dx, dy):
        best = 0
        for i in range(arms * 2):
            angle = i * math.pi / arms
            along = dx * math.cos(angle) + dy * math.sin(angle)
            aside = abs(-dx * math.sin(angle) + dy * math.cos(angle))
            long, wide = (1, thin) if i % 2 == 0 else (short, thin * 1.15)
            if 0 <= along < long:
                best = max(best, (1 - along / long) * .9 + .1 - aside / wide * (.25 + .5 * along / long))
        return best

    return stepped(16, height, colours)


def star(light, main, shade, rim):
    """A star with five points, cut like a gem."""

    def colour(x, y):
        dx, dy = x - 8, y - 8.7
        r, angle = math.hypot(dx, dy), (math.atan2(dx, -dy) + 2 * math.pi) % (2 * math.pi)
        fifth = 2 * math.pi / 5
        k = (angle + fifth / 2) % fifth - fifth / 2
        # The straight edge between a point and the notch beside it.
        outer, inner = 8.6, 4.1
        ax, ay, bx, by = outer, 0, inner * math.cos(fifth / 2), inner * math.sin(fifth / 2)
        limit = (ax * by - ay * bx) / ((by - ay) * math.cos(k) - (bx - ax) * math.sin(abs(k)))
        if r > limit:
            return None
        if limit - r < 1.25:
            return rim
        if r < 1.8:
            return light
        return main if k < 0 else mix(main, shade, .75)

    return paint(16, 16, colour)


def snowflake(light, main, shade):
    """Eight arms with small branches."""
    points = {(0, 0): light, (1, 0): light, (2, 0): main, (3, 0): light, (4, 0): main, (5, 0): light, (6, 0): main,
              (7, 0): light, (1, 1): main, (2, 1): shade, (3, 2): shade, (4, 1): main, (5, 1): None, (5, 2): main,
              (6, 1): None, (2, 2): light, (3, 3): main, (4, 4): light, (5, 5): main, (4, 2): None, (5, 3): shade,
              (4, 3): shade, (6, 2): shade}
    image = empty(16, 16)
    for (a, b), found in points.items():
        if found:
            for x, y in {(sx * p, sy * q) for p, q in ((a, b), (b, a)) for sx in (1, -1) for sy in (1, -1)}:
                image.putpixel((8 + x, 8 + y), (*found, 255))
    return image


def leaf(light, main, shade, rim):
    """A leaf with its veins; the stalk is at the bottom."""

    def colour(x, y):
        along, aside = (15 - y) / 14, x - 8
        if along < .14:
            return shade if abs(aside) < .8 else None
        limit = 6.2 * math.sin(math.pi * ((along - .14) / .9) ** .72) ** .85
        if abs(aside) > limit:
            return None
        if limit - abs(aside) < 1.1:
            return rim
        if abs(aside) < .8:
            return light
        if (y + abs(aside)) % 4 < 1:
            return mix(main, light, .55)
        return main if aside < 0 else mix(main, shade, .6)

    return paint(16, 16, colour)


def feather(light, main, shade, rim, wide=16, high=16, spot=None, slim=1.0):
    """A feather with its quill at the bottom. {@code spot} is an eye near the tip, like a peacock's."""

    def colour(x, y):
        along, aside = (high - y) / high, (x - wide / 2) / (wide / 2) / slim
        quill = abs(aside) * slim * wide / 2 < max(.8, wide / 32 * (1.6 - along))
        if along < .12:
            return light if quill else None
        limit = math.sin(math.pi * ((along - .1) / .92) ** 1.25) ** .7
        # The barbs run up and out, and some of them have parted.
        barb = (y + abs(aside) * wide * .42) % (high / 8)
        if abs(aside) > limit * (1 if barb > high / 40 else .55 + .3 * along):
            return None
        if spot:
            r = math.hypot((x - wide / 2) / (wide * .3), (y - high * .2) / (high * .1))
            for reach, found in spot:
                if r < reach:
                    return found
        if quill:
            return light
        if limit - abs(aside) < 2.4 / wide / slim:
            return rim
        found = ramp([(0, light), (.35, main), (1, shade)], abs(aside) * .55 + along * .5)
        return mix(found, light, .35) if barb < high / 14 else found

    return paint(wide, high, colour)


def eye(rim, iris, dark):
    """The eye that looks out of the abyss."""

    def colour(x, y):
        dx, dy = (x - 8) / 8, (y - 8) / 8
        lid = .72 * (1 - abs(dx) ** 1.7)
        if abs(dy) > lid:
            return None
        if lid - abs(dy) < .16:
            return rim
        r = math.hypot(dx, dy)
        if r > .47:
            return dark
        if abs(dx) < .1:
            return dark
        return WHITE if dx < 0 and dy < -.1 and r < .4 else mix(iris, rim, r * 1.5)

    return paint(16, 16, colour)


def scale(light, main, shade, rim):
    """A scale of a dragon with its ridge."""

    def colour(x, y):
        dx, dy = (x - 8) / 8, y / 16
        limit = 1 if dy < .4 else math.sqrt(max(0, 1 - ((dy - .4) / .6) ** 2))
        top = .14 * abs(dx)
        if abs(dx) > limit * .97 or dy < top:
            return None
        if limit - abs(dx) < .17 or dy < top + .08 or dy > .92:
            return rim
        if abs(dx) < .13:
            return light
        found = ramp([(0, light), (.4, main), (1, shade)], dy * .9 + (.18 if dx > 0 else 0))
        return mix(found, light, .4) if int(y) % 5 == 0 and abs(dx) > .3 else found

    return paint(16, 16, colour)


def flame(seed, colours, wide=16, high=16):
    """A flame with three tongues; {@code colours} go from its edge to its heart."""
    rnd = random.Random(seed)
    lean = [rnd.uniform(-.8, .8) for _ in range(3)]

    def height(dx, dy):
        up = (1 - dy) / 2
        best = 0
        for at, tall, half, sway in ((-.42, .66, .4, lean[0]), (.44, .56, .38, lean[1]), (0, 1, .6, lean[2])):
            if up < tall:
                k = up / tall
                middle = at * (1 - .4 * k) + .16 * sway * math.sin(k * 3)
                width = half * (math.sin(math.pi * (.2 + .8 * k)) ** .8 * .75 + .32 * (1 - k)) + .02
                best = max(best, 1 - abs(dx - middle) / width) if width > .02 else best
        return best * (1.12 - .5 * up) if best > 0 else 0

    return stepped(max(wide, high), height, colours)


SOUL = ("................",
        ".....oooooo.....",
        "....oppppppo....",
        "...oppwwwwppo...",
        "...opwwwwwwpo...",
        "..oppwwwwwwppo..",
        "..opwddwwddwpo..",
        "..opwddwwddwpo..",
        "..opwwwwwwwwpo..",
        "..opwwwddwwwpo..",
        "..opwwwddwwwpo..",
        "..oppwwwwwwppo..",
        "..oppppwwppppo..",
        "..opoppppppopo..",
        "..oo.oppppo.oo..",
        "......oooo......")

BOLT = (".........oooo...",
        "........owwco...",
        ".......owwco....",
        "......owwco.....",
        ".....owwco......",
        "....owwcoooo....",
        "...owwwwwwco....",
        "...occcwwco.....",
        "....ooowwo......",
        ".....owwco......",
        "....owwco.......",
        "....owco........",
        "...owco.........",
        "...oco..........",
        "..oco...........",
        "..oo............")

CRYSTAL = (".......oo.......",
           "......opwo......",
           ".....oppwwo.....",
           "....omppwwwo....",
           "...ommppwwwwo...",
           "...ommpppwwpo...",
           "..odmmppppppmo..",
           "..odmmmpppmmmo..",
           "..oddmmmppmmmo..",
           "...oddmmmmmmo...",
           "...odddmmmmdo...",
           "....odddmmdo....",
           ".....oddmdo.....",
           "......oddo......",
           ".......oo.......",
           "................")

DROP = (".......oo.......",
        ".......owo......",
        "......owco......",
        "......owcco.....",
        ".....owcccо.....".replace("о", "o"),
        ".....owccbo.....",
        "....owcccbbo....",
        "...owcccccbbo...",
        "...owccccccbo...",
        "..owwcccccbbbo..",
        "..owwccccccbbo..",
        "..owccccccbbbo..",
        "..obccccccwbbo..",
        "...obcccwwbbo...",
        "....obbbbbbo....",
        ".....oooooo.....")


# ---------------------------------------------------------------- silk

SILK_WIDE, SILK_LONG = 32, 256


def tiled(t, times, shift=0.0):
    """A wave from -1 to 1 that fits so many times into a piece of silk."""
    return math.sin(2 * math.pi * (t * times + shift))


def silk(body, line, edge, brim=lambda t, side: 1.0, patches=()):
    """
    A piece of silk; its end fits its beginning. {@code body(u, t)} is its colour across ({@code u} from -1 to 1) and
    along ({@code t} from 0 to 1), {@code brim(t, side)} how wide it is there. {@code patches} are pictures sewn onto
    it: a picture, where it is across and along, its turn in degrees.
    """

    def colour(x, y):
        u, t = (x - SILK_WIDE / 2) / (SILK_WIDE / 2), y / SILK_LONG
        off = (brim(t, -1 if u < 0 else 1) - abs(u)) * SILK_WIDE / 2
        if off < 0:
            return None
        if off < 2:
            return edge
        if off < 3:
            return line
        return body(u, t)

    image = paint(SILK_WIDE, SILK_LONG, colour)
    for patch, across, along, turn in patches:
        sewn = turned(patch, turn)
        x = round(SILK_WIDE / 2 * (1 + across) - sewn.width / 2)
        y = round(SILK_LONG * along - sewn.height / 2)
        for shift in (-SILK_LONG, 0, SILK_LONG):  # so that a patch on the seam is whole
            image.alpha_composite(sewn, (x, y + shift)) if 0 <= y + shift <= SILK_LONG - sewn.height else None
    return image


def satin(shade, main, light, folds=2, seed=0.0):
    """Shiny cloth in soft folds."""

    def body(u, t):
        shine = math.exp(-((u - .32 - .16 * tiled(t, folds, seed)) / .2) ** 2)
        shine += .5 * math.exp(-((u + .46 + .12 * tiled(t, folds, seed + .3)) / .13) ** 2)
        return mix(mix(shade, main, 1 - .6 * abs(u) + .25 * tiled(t, folds, seed + .1)), light, shine * .75)

    return body


def cloudy(stops, seed, waves=5):
    """Clouds of colour that repeat with the silk."""
    rnd = random.Random(seed)
    parts = [(rnd.randint(1, 4), rnd.uniform(-2.4, 2.4), rnd.random(), rnd.uniform(.5, 1)) for _ in range(waves)]
    whole = sum(p[3] for p in parts)

    def body(u, t):
        v = sum(math.sin(2 * math.pi * (times * t + shift) + lean * u) * big for times, lean, shift, big in parts)
        return ramp(stops, .5 + .72 * v / whole)

    return body


def jagged(count, deep, seed=0):
    """Teeth along the edge of the silk, all leaning the same way."""
    rnd = random.Random(seed)
    teeth = [(rnd.uniform(.55, 1), rnd.uniform(.55, 1)) for _ in range(count)]

    def brim(t, side):
        place = (t * count + (.5 if side > 0 else 0)) % count
        return 1 - deep * (place % 1) * teeth[int(place)][0 if side < 0 else 1]

    return brim


def scalloped(count, deep):
    def brim(t, side):
        return 1 - deep * (1 - abs(math.sin(math.pi * (t * count + (.5 if side > 0 else 0)))) ** .6)

    return brim


def zigzag(count, deep):
    def brim(t, side):
        k = (t * count) % 1
        return 1 - deep * (.5 + side * (.5 - abs(2 * k - 1)))

    return brim


def blossom(size=22):
    """Five white petals around a golden middle."""
    pink, rose = rgb("#ff9ec5"), rgb("#f471a6")

    def colour(x, y):
        dx, dy = (x - size / 2) / (size / 2), (y - size / 2) / (size / 2)
        r, angle = math.hypot(dx, dy), math.atan2(dx, -dy)
        k = abs(math.cos(angle * 2.5))
        limit = .5 + .48 * k ** .7 - (.16 if k > .97 else 0)
        if r > limit:
            return None
        if r < .2:
            return rgb("#ffd84a")
        if r < .34:
            return rgb("#ffb23c") if int(math.degrees(angle) / 24) % 2 else rose
        return mix(WHITE, pink, .1 if limit - r < .14 else .75 - r)

    return paint(size, size, colour)


def planet(size=18):
    """A striped planet with a ring."""
    light, main, shade, ring = (rgb(c) for c in ("#ffd6f6", "#e07af0", "#8a3fd0", "#8ff0ff"))

    def colour(x, y):
        dx, dy = (x - size / 2) / (size / 2), (y - size / 2) / (size / 2)
        ex, ey = dx * .94 + dy * .34, (-dx * .34 + dy * .94) / .3
        far = math.hypot(ex, ey)
        ball = math.hypot(dx, dy) < .6
        if .76 < far < 1 and not (ball and ey < 0):
            return ring
        if not ball:
            return None
        band = ramp([(0, light), (.5, main), (1, shade)], (dx + dy + .9) / 1.9)
        return mix(band, light, .4) if int((dy - dx * .36 + 1) * 5) % 2 else band

    return paint(size, size, colour)


# ---------------------------------------------------------------- lines of light and wreaths

def arc(pale, main, size=64):
    """A line of light around the middle: bright at its head, thin and gone at its tail."""
    return lines(pale, main, 0, 1, 250, size, 3, True)


def lines(pale, main, head, count, long, size=64, thick=2.2, back=False):
    """
    So many lines of light around the middle, each {@code long} degrees. The first has its head at {@code head}
    degrees from the right, and they run downwards there, or upwards if they go {@code back}.
    """

    def colour(x, y):
        dx, dy = x - size / 2, y - size / 2
        behind = math.degrees(math.atan2(dy, dx)) - head
        t = (behind if back else -behind) % (360 / count) / long
        half = .7 + (thick - .7) * (1 - t)
        off = abs(math.hypot(dx, dy) - (size / 2 - 3))
        if t > 1 or off > half:
            return None
        found = ramp([(0, WHITE), (.45, pale), (1, main)], min(1, off / half * .9 + t * .6))
        return (*found, round(255 * (1 - t) ** .6))

    return paint(size, size, colour)


def wreath(bit, pale, main, count=10, size=160):
    """Two thin circles with small pieces between them."""

    def colour(x, y):
        r = math.hypot(x - size / 2, y - size / 2)
        return WHITE if abs(r - 78) < 1.1 else pale if abs(r - 60) < .8 else main if abs(r - 76) < 1 else None

    image = paint(size, size, colour)
    for i in range(count):
        angle = 360 * i / count
        piece = turned(bit if i % 2 == 0 else bit.resize((11, 11), Image.BOX), -angle)
        spot = math.sin(math.radians(angle)), -math.cos(math.radians(angle))
        image.alpha_composite(piece, tuple(round(size / 2 + 68 * f - side / 2) for f, side in zip(spot, piece.size)))
    return image


# ---------------------------------------------------------------- the big pictures

def stamens(size=64, count=17, short=.42, long=.96):
    """The middle of a cherry blossom: a deep star, threads that run out of it and their golden heads."""
    rose, deep = rgb("#f471a6"), rgb("#de4280")
    rnd = random.Random(4)
    half = size / 2

    def middle(x, y):
        r, angle = math.hypot(x - half, y - half) / half, math.atan2(y - half, x - half)
        reach = .2 + .13 * abs(math.cos(angle * 2.5)) ** 3
        stops = [(0, rgb("#ffec8c")), (.3, rgb("#ffce48")), (.45, deep), (1, rose)]
        return ramp(stops, r / reach) if r < reach else None

    image = paint(size, size, middle)
    for i in range(count):
        angle = i * 2 * math.pi / count + rnd.uniform(-.07, .07)
        far = (long if i % 2 == 0 else (short + long) / 2) * rnd.uniform(.9, 1) - .06
        for step in range(int(half * .3), int(half * far)):
            spot = int(half + math.cos(angle) * step), int(half + math.sin(angle) * step)
            image.putpixel(spot, (*mix(deep, rose, step / half), 255))
        cx, cy = int(half + math.cos(angle) * half * far), int(half + math.sin(angle) * half * far)
        for x in range(cx - 1, cx + 2):
            for y in range(cy - 1, cy + 2):
                if 0 <= x < size and 0 <= y < size:
                    image.putpixel((x, y), (*rgb("#ffe260" if x - cx + y - cy < 1 else "#eca424"), 255))
    return image


def _noise(seed):
    """Soft clouds: a value from 0 to 1 for a place."""
    rnd = random.Random(seed)
    grid = [[rnd.random() for _ in range(64)] for _ in range(64)]

    def at(x, y):
        x0, y0 = math.floor(x), math.floor(y)
        fx, fy = x - x0, y - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a, b = (grid[(y0 + i) % 64][x0 % 64] * (1 - fx) + grid[(y0 + i) % 64][(x0 + 1) % 64] * fx for i in (0, 1))
        return a * (1 - fy) + b * fy

    return lambda x, y: at(x, y) * .55 + at(x * 2.1 + 9, y * 2.1) * .3 + at(x * 4.3, y * 4.3 + 5) * .15


ARMS = 2
WIND = .32  # how tightly the arms of the galaxy are wound


def _arm(r, angle):
    """How close a place is to the middle of an arm, from 0 to 1."""
    turn = (angle - math.log(max(r, .02)) / WIND) * ARMS
    return .5 + .5 * math.cos(turn)


def galaxy(size=128):
    """A galaxy from above, its arms from gold in the middle to pink, violet and blue outside."""
    clouds = _noise(5)
    stops = [(0, rgb("#fffbe6")), (.1, rgb("#ffe9b8")), (.24, rgb("#ff9ad8")), (.45, rgb("#c95cff")),
             (.68, rgb("#6d6bff")), (1, rgb("#5fdcff"))]
    night = rgb("#1b0e52")

    def colour(x, y):
        dx, dy = (x - size / 2) / (size / 2), (y - size / 2) / (size / 2)
        r, angle = math.hypot(dx, dy), math.atan2(dy, dx)
        cloud = clouds(x / 9, y / 9)
        reach = 1 - r - .22 * (1 - _arm(r, angle)) * r
        if reach <= 0:
            return None
        arm = _arm(r, angle + .8 * (cloud - .5))
        core = math.exp(-(r / .17) ** 2)
        glow = core * 1.3 + arm ** 1.8 * (.5 + .95 * cloud) * (1.12 - .5 * r) + .12
        # Few steps of light, like pixel art.
        step = min(6, round(min(1, glow) * 6)) / 6
        found = mix(night, ramp(stops, r + .2 * (cloud - .5)), .12 + step * 1.05)
        found = mix(found, WHITE, max(0, step - .7) * 1.3)
        return (*found, round(255 * min(1, reach * 7) * (.55 + .45 * step)))

    return paint(size, size, colour)


def galaxy_stars(size=128, count=150):
    """The stars of the galaxy, most of them in its arms."""
    rnd = random.Random(12)
    image = empty(size, size)
    tones = [WHITE, rgb("#fff2c0"), rgb("#ffd0f4"), rgb("#bfeaff"), rgb("#d6c8ff")]
    placed = 0
    while placed < count:
        r, angle = rnd.uniform(.12, .97), rnd.uniform(0, 2 * math.pi)
        if rnd.random() > .12 + .88 * _arm(r, angle) ** 1.5:
            continue
        x, y = int(size / 2 + math.cos(angle) * r * size / 2), int(size / 2 + math.sin(angle) * r * size / 2)
        tone = tones[rnd.randrange(len(tones))]
        cross = placed % 9 == 0 and 3 < x < size - 4 and 3 < y < size - 4
        spots = [(0, 0, 255)]
        if cross:
            spots += [(dx * k, dy * k, 230 - 70 * k) for k in (1, 2) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        elif placed % 3 == 0:
            spots += [(1, 0, 255), (0, 1, 255), (1, 1, 255)]
        for dx, dy, alpha in spots:
            if 0 <= x + dx < size and 0 <= y + dy < size:
                image.putpixel((x + dx, y + dy), (*tone, alpha))
        placed += 1
    return image


# ---------------------------------------------------------------- the looks

class Look(NamedTuple):
    """The pictures of a look. {@code tumbles} tells pieces that turn in the air from those that stand upright."""

    bit: Image.Image
    tumbles: bool
    silk: Image.Image
    pale: tuple
    main: tuple
    wreath: str = ""  # a picture of the Legends, or empty for one of its own
    ring: Callable = wreath


def _looks():
    made = {}

    def look(name, bit, tumbles, cloth, pale, main, ring=""):
        made[name] = Look(bit, tumbles, cloth, rgb(pale), rgb(main), ring)

    flower = blossom()
    look("sakura", petal(16, .72, .2, 1, .16), True,
         silk(satin(rgb("#f77fb0"), rgb("#ffa3c8"), WHITE), rgb("#f471a6"), WHITE,
              patches=[(flower, 0, (i + .5) / 4, 36 * i) for i in range(4)]),
         "#ffe3ef", "#ff9ec5", "sakura_krag")

    light = sparkle([rgb(c) for c in ("#5a35c8", "#9a62ff", "#ff9af0", "#ffe0fb", "#ffffff")])
    night = [(0, rgb("#120a3a")), (.35, rgb("#3b1f9e")), (.6, rgb("#8a3fe8")), (.8, rgb("#e85ad8")), (1, rgb("#ffb6ee"))]
    dust = random.Random(8)
    dots = [(paint(2, 2, lambda x, y, c=c: rgb(c)), dust.uniform(-.7, .7), dust.random(), 0)
            for c in ("#ffffff", "#bff4ff", "#ffd0f4") * 9]
    look("galaktyka", light, True,
         silk(cloudy(night, 3), rgb("#2a1466"), rgb("#8ff0ff"),
              patches=dots + [(planet(), .05, .25, 0), (light, -.1, .5, 0), (planet(), -.05, .75, 40), (light, .1, .98, 0)]),
         "#ffd6f6", "#9a7bff", "gala_krag")

    plume = feather(*(rgb(c) for c in ("#fff6c8", "#ffb52e", "#f0560f", "#a8240c")), slim=.6)
    look("feniks", plume, True,
         silk(satin(rgb("#8c1608"), rgb("#d8340e"), rgb("#ff9a3a"), 2, .2), rgb("#7a1206"), rgb("#ffd75e"),
              jagged(14, .34, 2), [(plume, 0, (i + .5) / 6, 180 if i % 2 else 0) for i in range(6)]),
         "#ffe08a", "#ff9a2e", "feniks_krag")

    fire = flame(3, [rgb(c) for c in ("#c22a0a", "#f0560f", "#ff8a1f", "#ffc23a", "#fff0a0")])
    look("ogien", fire, False,
         silk(cloudy([(0, rgb("#6a1006")), (.45, rgb("#b8260a")), (.8, rgb("#f0560f")), (1, rgb("#ff9a24"))], 6),
              rgb("#5a0e06"), rgb("#ffc23a"), jagged(11, .42, 5), [(fire, 0, (i + .5) / 5, 0) for i in range(5)]),
         "#ffd84a", "#ff8a2b", "feniks_krag")

    flake = snowflake(WHITE, rgb("#c4ecff"), rgb("#6db4ee"))
    look("lod", flake, True,
         silk(satin(rgb("#4a9be0"), rgb("#8fd2ff"), WHITE, 3), rgb("#3a86d0"), WHITE,
              jagged(9, .3, 7), [(flake, 0, (i + .5) / 5, 0) for i in range(5)]),
         "#ffffff", "#9fdcff", "lod_szron")

    soul = picture(SOUL, {"o": "#17717c", "p": "#58d8dc", "w": "#d8fffa", "d": "#0b3f4a"})
    look("dusze", soul, False,
         silk(cloudy([(0, rgb("#0c4a56")), (.45, rgb("#1f97a4")), (.8, rgb("#5ae0e4")), (1, rgb("#c8fff8"))], 11),
              rgb("#0c4a56"), rgb("#9ffcf4"), scalloped(9, .34), [(soul, 0, (i + .5) / 4, 0) for i in range(4)]),
         "#c8fff8", "#4fd8e0")

    bolt = picture(BOLT, {"o": "#2f4fd8", "w": "#ffffff", "c": "#ffe45a"})
    look("burza", bolt, False,
         silk(cloudy([(0, rgb("#141a5c")), (.5, rgb("#2b45c0")), (.85, rgb("#4a86ff")), (1, rgb("#a8dcff"))], 14),
              rgb("#141a5c"), rgb("#bfe6ff"), zigzag(12, .3), [(bolt, 0, (i + .5) / 5, 0) for i in range(5)]),
         "#ffffff", "#8fd0ff", "piorun_krag")

    green = leaf(*(rgb(c) for c in ("#d8ffb0", "#6fd04c", "#2f9a4a", "#1c6a34")))
    look("liscie", green, True,
         silk(satin(rgb("#2f8f3c"), rgb("#5cc04a"), rgb("#d0ff9a"), 2, .4), rgb("#1c6a34"), rgb("#b8f088"),
              scalloped(11, .3), [(green, .28 * (-1) ** i, (i + .5) / 7, 50 * (-1) ** i) for i in range(7)]),
         "#d8ffb0", "#7ddc5a")

    gold = star(*(rgb(c) for c in ("#fffbe0", "#ffe05a", "#f0a828", "#a8600f")))
    look("gwiazdy", gold, True,
         silk(satin(rgb("#1c1c66"), rgb("#3a3fa8"), rgb("#9a8cff"), 2, .1), rgb("#14144a"), rgb("#ffe27a"),
              patches=[(paint(2, 2, lambda x, y: WHITE), dust.uniform(-.7, .7), dust.random(), 0) for _ in range(22)]
              + [(gold, .1 * (-1) ** i, (i + .5) / 5, 18 * (-1) ** i) for i in range(5)]),
         "#ffffff", "#ffe27a")

    gem = picture(CRYSTAL, {"o": "#4a1a8a", "p": "#e0a8ff", "w": "#fff4ff", "m": "#b05cf0", "d": "#7a34c8"})
    look("kres", gem, False,
         silk(cloudy([(0, rgb("#1a0a33")), (.5, rgb("#4a1f8a")), (.8, rgb("#9a4fe0")), (1, rgb("#e0a8ff"))], 21),
              rgb("#1a0a33"), rgb("#e0a8ff"), lambda t, side: .72 if (t * 16 + (side > 0) * .5) % 1 < .3 else 1,
              [(gem, 0, (i + .5) / 5, 0) for i in range(5)]),
         "#f0d8ff", "#c07aff", "kres_wieniec")

    drop = picture(DROP, {"o": "#1a5cc0", "w": "#ffffff", "c": "#6cd0ff", "b": "#2f94ea"})
    look("woda", drop, False,
         silk(satin(rgb("#1668c8"), rgb("#38a8f4"), rgb("#d8f8ff"), 3, .2), rgb("#1458b0"), WHITE,
              scalloped(7, .38), [(drop, .12 * (-1) ** i, (i + .5) / 5, 0) for i in range(5)]),
         "#e0fbff", "#5fd0ff", "woda_krag")

    ray = sparkle([rgb(c) for c in ("#c07a10", "#f0b030", "#ffdc5a", "#fff4b0", "#ffffff")], 4, .24, .72)
    look("blask", ray, True,
         silk(satin(rgb("#e09a20"), rgb("#ffcc44"), WHITE, 2, .3), rgb("#b87412"), rgb("#fff6c8"),
              patches=[(ray, 0, (i + .5) / 5, 0) for i in range(5)]),
         "#fffbe0", "#ffd86a", "swiatlo_halo")

    watching = eye(*(rgb(c) for c in ("#b070ff", "#f4c8ff", "#160828")))
    look("otchlan", watching, False,
         silk(cloudy([(0, rgb("#07030f")), (.5, rgb("#1c0c3a")), (.85, rgb("#4a1f9a")), (1, rgb("#8a4ff0"))], 31),
              rgb("#07030f"), rgb("#b070ff"), jagged(10, .36, 9), [(watching, 0, (i + .5) / 4, 0) for i in range(4)]),
         "#e0c8ff", "#9a5cff")

    plate = scale(*(rgb(c) for c in ("#ffe0ff", "#e070f0", "#9a34c8", "#5a1484")))
    look("smok", plate, True,
         silk(satin(rgb("#7a22a8"), rgb("#c050e0"), rgb("#ffd0ff"), 2, .6), rgb("#5a1484"), rgb("#ffc8ff"),
              scalloped(13, .3), [(plate, x, (i + (.5 if x == 0 else 0)) / 9, 0) for i in range(9) for x in (-.42, 0, .42)
                                  if x or i % 1 == 0]),
         "#ffd8ff", "#f07aff")

    ember = sparkle([rgb(c) for c in ("#c8480c", "#ff8a24", "#ffc040", "#fff0a8", "#ffffff")], 2, .3, .5)
    look("iskry", ember, True,
         silk(cloudy([(0, rgb("#241a1a")), (.55, rgb("#4a3230")), (.8, rgb("#a8481c")), (1, rgb("#ff9a34"))], 41),
              rgb("#241a1a"), rgb("#ffb050"), jagged(12, .26, 12), [(ember, 0, (i + .5) / 6, 0) for i in range(6)]),
         "#fff0c0", "#ffb050")
    return made


LOOKS = _looks()


def ring(name):
    """The wreath of a look that has one of its own."""
    look = LOOKS[name]
    return wreath(look.bit, look.pale, look.main)


def spark(look):
    """A small piece, and beside it the line of light that it draws as a firework bursts: thin and gone at its end."""

    def colour(x, y):
        t = y / 16
        return (*ramp([(0, WHITE), (.14, look.pale), (.5, look.main), (1, look.main)], t), round(255 * (1 - t) ** .6))

    image = empty(32, 16)
    image.paste(look.bit, (0, 0))
    image.paste(paint(16, 16, colour), (16, 0))
    return image


FEATHER = tuple(rgb(c) for c in ("#fff6c8", "#ffb52e", "#f0560f", "#b0280c"))
FEATHER_EYE = ((.42, rgb("#ffffff")), (.62, rgb("#5ae8ff")), (.8, rgb("#1f6ad8")), (1, rgb("#ffe27a")))
