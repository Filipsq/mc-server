"""Wielkie Łowisko: the motorboats. How they are made: lowisko_boats.py.

Their hulls are skins of planks of which only the outer face is drawn (skin): as smooth as one likes for very few faces. What
one looks into, a cockpit, gets a lining of its own.
"""
import math

import lowisko_smooth as smooth
from lowisko_boats import CREAM, DARK, GOLD, IRON_LIGHT, PINE, ROPE, WHITE, Part, Ship, coat, lit, outfit, shade, smaller, tones

CHROME, CHROME_DARK, CHROME_LIGHT = "#c3ced8", "#8795a3", "#eef4f8"
GLASS = "#a9e4f480"
TEAL = "#1fa39a"
BLACK = tones("#262b33", .7, 1, 1.35)


def between(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def plank(part, p00, p01, p10, p11, colour, outside, over=.05, lift=0, **how):
    """Covers the four points (p00 to p10 is its long way) with a thin plank of which only the face that looks outside is drawn;
    both: also its back; lift: so far it stands out; reach: so much longer it is, to close the seams where a hull bends.

    A box has right angles. So a plank that gets narrower is made of strips along its two edges: two that are half as wide as
    its wide end, from where they fit, then two half as wide again and so on. Its outline is exact and nothing sticks out."""
    start, end = smooth.long(smooth.less(p01, p00)), smooth.long(smooth.less(p11, p10))
    if min(start, end) > .92 * max(start, end) or abs(start - end) < .16:
        return strip(part, p00, p01, p10, p11, colour, outside, over, lift, **how)
    if start > end:
        p00, p01, p10, p11, start, end = p10, p11, p00, p01, end, start
    wide = end / 2
    while True:
        t = max(0, (wide - start) / (end - start))
        for a, b, other in ((p00, p10, p11), (p01, p11, p10)):
            way = smooth.one(smooth.less(b, a))
            across = smooth.less(other, b)
            across = smooth.one(tuple(v - w * smooth.dot(across, way) for v, w in zip(across, way)))
            a = between(a, b, t)
            strip(part, a, tuple(v + w * wide for v, w in zip(a, across)), b, tuple(v + w * wide for v, w in zip(b, across)), colour,
                    outside,
                  over, lift, **how)
        if wide <= start or wide < .2:
            return None
        wide /= 2


def strip(part, p00, p01, p10, p11, colour, outside, over=.05, lift=0, thick=.2, both=False, mirror=True, reach=0):
    """One box whose outer face lies on the four points as well as a rectangle can."""
    run = smooth.one(smooth.less(between(p10, p11, .5), between(p00, p01, .5)))
    rise = smooth.less(between(p01, p11, .5), between(p00, p10, .5))
    up = smooth.one(smooth.less(rise, tuple(v * smooth.dot(rise, run) for v in run)))
    far = max(smooth.long(smooth.less(p10, p00)), smooth.long(smooth.less(p11, p01))) / 2 + over + reach
    high = max(smooth.long(smooth.less(p01, p00)), smooth.long(smooth.less(p11, p10))) / 2 + over
    wide = abs(run[0]) > .7  # its long way is the axis of the box it is nearest to, or it would leave the space of a model
    out = smooth.cross(run, up) if wide else smooth.cross(up, run)
    sides = ("north", "south") if wide else ("west", "east")
    sign = 1 if smooth.dot(out, outside) >= 0 else -1
    size = (far, high, thick / 2) if wide else (thick / 2, high, far)
    middle = tuple(sum(p) / 4 + o * sign * (lift - thick / 2) for *p, o in zip(p00, p01, p10, p11, out))
    turn = smooth.degrees(run, up, out) if wide else smooth.degrees(out, up, run)
    part.lay(smooth.Slat(smooth.less(middle, size), tuple(p + q for p, q in zip(middle, size)), colour, turn,
                         sides if both else (sides[sign > 0],)), mirror)


def skin(part, ribs, colour, closed=False, lap=.04, over=.05, mirror=True, reach=.2, outside=None, both=lambda i, j: False):
    """A smooth hull or tube. ribs: from the bow to the stern, each a list of points (x, y, z), as many in every rib. Between two
    ribs and two points lies one plank; colour(i, j): i from the bow, j along the rib, None for no plank; closed: the last
    point meets the first; lap: every next plank stands out a little more, so that no two lie in one plane;
    outside: where all of it looks, for a flat wall;
    both(i, j): which planks one also sees from behind, because they lean out and the rail does not hide them."""
    for i, (a, b) in enumerate(zip(ribs, ribs[1:])):
        count = len(a)
        middle = tuple(sum(p[k] for p in a + b) / count / 2 for k in range(3))
        for j in range(count if closed else count - 1):
            tone = colour(i, j) if callable(colour) else colour
            if not tone:
                continue
            corners = a[j], a[(j + 1) % count], b[j], b[(j + 1) % count]
            face = tuple(sum(v) / 4 for v in zip(*corners))
            out = outside or smooth.less(face, middle)
            plank(part, *corners, tone, out, over, (j % 2 if closed else j) * lap, mirror=mirror, reach=reach,
                  both=both(i, j))


def finer(ribs, by=2):
    """Ribs between the ribs, on a smooth curve through all of them: a box has right angles, so where a shape gets quickly
    narrower only short planks lie well."""
    out = []
    for i in range(len(ribs) - 1):
        a, b, c, d = (ribs[max(0, min(len(ribs) - 1, k))] for k in range(i - 1, i + 3))
        for step in range(by):
            t = step / by
            out.append([tuple(q + t * ((r - p) / 2 + t * (p - 2.5 * q + 2 * r - v / 2 + t * (1.5 * (q - r) + (v - p) / 2)))
                              for p, q, r, v in zip(*points)) for points in zip(a, b, c, d)])
    return out + [ribs[-1]]


def ring(part, middle, radius, wide, colour, count=8, axis=1, tilt=0, sides=smooth.SIDES):
    """A round frame of short sticks, like a steering wheel or a lifebuoy: axis is where its hole looks; tilt: degrees around x."""
    def at(k):
        a = 2 * math.pi * k / count
        p = [math.cos(a) * radius, math.sin(a) * radius]
        p.insert(axis, 0)
        c, s = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
        return middle[0] + p[0], middle[1] + p[1] * c - p[2] * s, middle[2] + p[1] * s + p[2] * c
    for k in range(count):
        part.bar(at(k), at(k + 1), wide, wide, colour, sides=sides, over=wide * .2)


def edge(part, line, wide, thick, colour, sides=smooth.SIDES, over=.1, mirror=True):
    """A rail along a line of points."""
    for a, b in zip(line, line[1:]):
        part.bar(a, b, wide, thick, colour, sides=sides, over=over, mirror=mirror)


def wheel(part, middle, radius, rim, spoke, tilt):
    """A steering wheel with three spokes; it looks back to the captain."""
    ring(part, middle, radius, .42, rim, 8, 1, tilt, ("up", "south", "west", "east"))
    c, s = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
    for a in (90, 210, 330):
        x, z = math.cos(math.radians(a)) * radius, math.sin(math.radians(a)) * radius
        part.bar(middle, (middle[0] + x, middle[1] - z * s, middle[2] + z * c), .34, .2, spoke, sides=("up", "down", "east", "west"))
    part.slat((middle[0] - .4, middle[1] - .2, middle[2] - .4), (middle[0] + .4, middle[1] + .25, middle[2] + .4), spoke, (tilt, 0, 0),
            ("up", "south"))


def screen(part, low, high, frame, glass=GLASS, wide=.45, mirror=True):
    """A pane whose lower edge is the line low and whose upper edge is the line high, with a frame around it."""
    middle = tuple((a + b) / 2 for a, b in zip(*low))
    plank(part, low[0], high[0], low[1], high[1], glass, (0, 0, -1), -.1, both=True, thick=.12, mirror=mirror)
    for a, b in (low, high, (low[0], high[0]), (low[1], high[1])):
        part.bar(a, b, wide, wide, frame, over=wide / 2, mirror=mirror)
    return middle


def pennant(ship, joint, high, colours, long=7, tall=3.6):
    """A flag that gets narrower to its end, as a part of its own that turns around its pole: joint is the foot of the pole."""
    f = ship.part("flaga", joint, "FLAG")
    x, y, z = joint
    f.slat((x - .22, y, z - .22), (x + .22, y + high, z + .22), CHROME, sides=("north", "south", "west", "east"))
    f.slat((x - .4, y + high, z - .4), (x + .4, y + high + .7, z + .4), GOLD)
    step, at, sway = long / len(colours), x, .45
    for k, colour in enumerate(colours):
        to = at + (sway if k % 2 == 0 else -sway)
        size, middle = tall * (1 - .24 * k), y + high - .3 - tall / 2
        f.bar((at, middle, z + .2 + k * step), (to, middle, z + .2 + (k + 1) * step), .16, size, colour, sides=("west", "east", "up",
                "south"), over=.03)
        at = to


def hoops(path, count=8):
    """The rings of a round tube along a path of (x, y, z, radius), for skin(): the first point is outside and above the middle."""
    rings = []
    for i, (x, y, z, r) in enumerate(path):
        way = smooth.one(smooth.less(path[max(0, i - 1)][:3], path[min(len(path) - 1, i + 1)][:3]))
        if x == 0 and i == 0 and path[1][0]:  # where both tubes meet
            way = (-1, 0, 0)
        side = smooth.one(smooth.cross(way, (0, 1, 0)))
        up = smooth.cross(side, way)
        turns = [2 * math.pi * (k + .5) / count for k in range(count)]
        rings.append([tuple(c + r * (math.cos(a) * p + math.sin(a) * q) for c, p, q in zip((x, y, z), side, up)) for a in turns])
    return rings


def disc(part, middle, radius, colour, mirror=True):
    """An eight-sided plate that closes a tube: four strips over each other, as wide as a side of it."""
    far, half = radius * math.cos(math.pi / 8), radius * math.sin(math.pi / 8)
    x, y, z = middle
    for turn in (0, 45, 90, 135):
        part.slat((x - far, y - half, z - .1), (x + far, y + half, z), colour, (0, 0, turn), ("south",), mirror=mirror)


def around(path, angle, away=0):
    """A line on the outside of a tube: angle 0 is outside at its middle, 90 on top."""
    a = math.radians(angle)
    line = []
    for (x, y, z, r), points in zip(path, hoops(path, 4)):
        middle = (x, y, z)
        side = smooth.one(smooth.less(between(points[0], points[3], .5), middle))
        up = smooth.one(smooth.less(between(points[0], points[1], .5), middle))
        line.append(tuple(c + (r + away) * (math.cos(a) * p + math.sin(a) * q) for c, p, q in zip(middle, side, up)))
    return line


def outboard(part, g, hood, stripe, accent=IRON_LIGHT):
    """An outboard motor from 0 at the top of the stern where it hangs; g: how big. A bigger one hides the one the boat came with."""
    w = 1.9 * g
    part.slat((-1.1 * g, -1.6, -1.6), (1.1 * g, .6, 1.2), BLACK[1], sides=("up", "west", "east", "north", "south"))  # the clamp
    part.slat((-w, .4, -1.8 * g), (w, 1.4, 2.6 * g + .8), BLACK[0], sides=("west", "east", "north", "south", "down"))
    part.slat((-w - .15, 1.2, -2 * g), (w + .15, 1.2 + 2.9 * g, 2.6 * g + 1), hood, (-4, 0, 0), ("up", "west", "east", "north", "south"))
    part.slat((-w - .25, 1.7 + .7 * g, -1.4 * g), (w + .25, 1.7 + 1.6 * g, 2.6 * g + 1.12), stripe, (-4, 0, 0), ("west", "east", "south"))
    part.slat((-w * .8, 1 + 2.9 * g, -1.5 * g), (w * .8, 1 + 3.7 * g, 2 * g + .7), shade(hood, .92), (-4, 0, 0), ("up", "west", "east",
            "north", "south"))
    part.slat((-.55 * g, -8, .8), (.55 * g, .5, 2.2 * g + .4), BLACK[1], sides=("west", "east", "north", "south"))
    part.slat((-1.3 * g, -4.7 - .05 * g, .4), (1.3 * g, -4.3 + .05 * g, 3 * g + .6), accent)
    part.slat((-.8 * g, -7.6, .2), (.8 * g, -6.1, 3 * g + .4), BLACK[1])


def propeller(part, middle, radius, colour, blades=3):
    """Three blades around an axis along the boat."""
    x, y, z = middle
    part.slat((x - .5, y - .5, z - .6), (x + .5, y + .5, z + .8), shade(colour, .8))
    for k in range(blades):
        part.slat((x - radius * .3, y + .3, z - .12), (x + radius * .3, y + radius, z + .12), colour, (0, 0, 360 * k / blades),
                sides=("north", "south", "up"), about=middle)


def runabout(t):
    """Half of the runabout's outline at a place from 0 (bow) to 1 (stern): keel, chine, waterline and three planks up to the rail."""
    full = math.sin(math.pi / 2 * min(1, t / .52)) ** .72
    fine = math.sin(math.pi / 2 * min(1, t / .62)) ** 1.05
    slim = 1 - .13 * max(0, (t - .45) / .55) ** 1.6
    rail, water = .45 + 7.75 * full * slim, .4 + 7.5 * fine * (slim + .02)
    top = 6.4 + 3.4 * (1 - t) ** 1.8
    out = []
    for y, share, rake in ((-3.4 + 1.8 * (1 - t) ** 5, 0, 6), (-1.5, .82, 4), (-.2, 1, 2.6), (1.7, 1, 1.9)):
        out.append((.3 + (water - .3) * share, y, -23 + rake + (45.6 - rake) * t))
    for k in (1, 2, 3):
        u = k / 3
        out.append((water + (rail - water) * u ** .8, 1.7 + (top - 1.7) * u, -23 + 1.9 * (1 - u) + (45.6 - 1.9 * (1 - u)) * t))
    return out


def motorowka():
    """A runabout of varnished mahogany: long fore deck with cream seams, chrome, two cockpits with cream seats and a flag."""
    s = Ship("motorowka", 7 / 46, 46, 16.6)
    s.coats = ["#a3461f", "#f6efdc"]
    h = s.part("kadlub", (0, 9, 0))
    wood, trim = coat(0, .62, .74, .86, 1), coat(1, .82, 1)
    steps = (0, .035, .08, .14, .215, .31, .42, .55, .7, .85, 1)
    ribs = [runabout(t) for t in steps]
    skin(h, ribs, lambda i, j: (BLACK[0], BLACK[0], trim[1], wood[1], wood[2], wood[3])[j], over=.16, both=lambda i, j: 3 < i < 8 and j > 2)
    rail = [r[-1] for r in ribs]

    def at(z):
        """Half of the width and the height of the rail there."""
        for a, b in zip(rail, rail[1:]):
            if z <= b[2]:
                break
        return between(a, b, (z - a[2]) / (b[2] - a[2]))[:2]
    edge(h, [(x + .1, y + .1, z) for x, y, z in rail], .7, .8, trim[1], ("up", "east", "west"))
    # the covering board along the rail and between them the planks of the deck
    for a, b in zip(rail, rail[1:]):
        w = 1.7 if b[2] < -16 else 1.9
        h.bar((a[0] - w / 2, a[1] + .12, a[2]), (b[0] - w / 2, b[1] + .12, b[2]), w, .3, wood[1], sides=("up",), over=.12, mirror=True)
    for a, b in (((0, 10.1, -23.25), (0, 1.4, -21.4)), ((0, 1.6, -21.4), (0, -3.4, -17.2))):  # the cutwater
        h.bar(a, b, 1.3, .8, CHROME, sides=("north", "east", "west", "up"))

    def deck(z0, z1, seams=True):
        (w0, y0), (w1, y1) = at(z0), at(z1)
        w = max(.6, min(w0, w1) - 1 + abs(w0 - w1) / 2)
        n = 5 if w > 4.4 else 3 if w > 1.6 else 1
        for k in range(n):
            x = -w + 2 * w * k / n
            h.bar((x + w / n, y0, z0), (x + w / n, y1, z1), 2 * w / n, .3, wood[3] if k % 2 == 0 else wood[2], sides=("up",))
            if k and seams:
                h.bar((x, y0 + .06, z0), (x, y1 + .06, z1), .22, .3, trim[0], sides=("up",))
    front, hatch, rear, back = -5.4, 5.4, 11.6, 19.6
    for z0, z1 in ((-22.7, -21.6), (-21.6, -20), (-20, -18), (-18, -14), (-14, -10), (-10, front + .3), (hatch, rear), (back, 22.6)):
        deck(z0, z1)
    # the transom with its name plate
    w, y = at(22.6)
    for k, (low, high) in enumerate(((-3, -.2), (-.2, 1.7), (1.7, 3.3), (3.3, 4.9), (4.9, y + .3))):
        h.slat((-w - .1, low, 22.3), (w + .1, high, 22.7 + k * .03), (BLACK[0], trim[1], wood[1], wood[2], wood[3])[k], sides=("south",
                "up") if k == 4 else ("south",))
    h.bar((-w - .3, y + .2, 22.7), (w + .3, y + .2, 22.7), .8, .8, trim[1], sides=("up", "north", "south", "east", "west"))
    h.slat((3.4, .3, 22.6), (4.6, 1.5, 23.6), CHROME, sides=("south", "up", "west", "east"), mirror=True)  # exhausts
    h.slat((3.65, .55, 23.5), (4.35, 1.25, 23.65), BLACK[0], sides=("south",), mirror=True)
    # the lining of the two cockpits
    for z0, z1 in ((front, hatch), (rear, back)):
        (w0, y0), (w1, y1) = at(z0), at(z1)
        plank(h, (w0 - 2.2, 1, z0), (w0 - 1.6, y0, z0), (w1 - 2.2, 1, z1), (w1 - 1.6, y1, z1), wood[1], (-1, 0, 0))
        plank(h, (w0 - 1.65, 3.6, z0), (w0 - 1.65, 5, z0), (w1 - 1.65, 3.6, z1), (w1 - 1.65, 5, z1), CREAM, (-1, 0, 0))
        w = max(w0, w1) - 1.95
        h.slat((-w, .8, z0), (w, 1, z1), DARK[2], sides=("up",))
        for low, far, k in ((1, w, 0), (3.4, w + .45, .02)):  # the hull is narrower below
            h.slat((-far, low, z1 - k), (far, y1 + .1, z1 + .2), wood[1], sides=("north",))
            h.slat((-far, low, z0 - .2), (far, y0 + .1, z0 + k), wood[1], sides=("south",))
    seat, seam, pipe = CREAM, shade(CREAM, .88), TEAL
    for z in (hatch, back):  # two benches: a cushion and a back, both quilted
        w = at(z)[0] - 1.8
        n = 5
        for k in range(n):
            x0, x1 = -w + 2 * w * k / n, -w + 2 * w * (k + 1) / n
            tone = seat if k % 2 else seam
            h.slat((x0, 3.6, z - 5.2), (x1, 4.6, z - .4), tone, sides=("up", "north"))
            h.slat((x0, 4.2, z - 1.5), (x1, 9.4, z - .4), tone, (-10, 0, 0), ("north", "south", "up"), (0, 4.2, z - 1))
        h.slat((-w, 1, z - 5), (w, 3.6, z - 4.8), wood[2], sides=("north",))
        h.slat((-w - .1, 9.2, z - 1.7), (w + .1, 10, z - .2), pipe, (-10, 0, 0), about=(0, 4.2, z - 1))
    # dashboard, wheel, dials
    w, y = at(front)
    h.slat((-w + 1.6, y - 3.3, front), (w - 1.6, y + .25, front + 1.1), wood[3], (18, 0, 0), ("south", "up", "down"))
    for x, big in ((-4.4, .6), (-2.8, .6), (-1.2, .8), (.6, .6)):
        h.slat((x - big, y - 1.4 - big, front + 1.1), (x + big, y - 1.4 + big, front + 1.25), CHROME_LIGHT, (18, 0, 0), ("south",), (0,
                y - 1.5, front + .55))
        h.slat((x - big * .65, y - 1.4 - big * .65, front + 1.1), (x + big * .65, y - 1.4 + big * .65, front + 1.32), BLACK[0], (18, 0,
                0), ("south",),
               (0, y - 1.5, front + .55))
    h.bar((3.4, y - 2.4, front + .6), (3.4, y - .7, front + 2.8), .5, .5, CHROME_DARK, sides=("up", "east", "west"))
    wheel(h, (3.4, y - .6, front + 2.9), 1.9, CREAM, CHROME, 52)
    # the windscreen: two panes that meet in a point
    low = (0, y + .7, front - 2.6), (w - 1.1, y + .4, front - .2)
    high = (0, y + 3.1, front - 1.4), (w - 1.3, y + 2.8, front + 1.3)
    screen(h, low, high, CHROME)
    # the engine under its hatch, with chrome vents
    w, y = at((hatch + rear) / 2)
    for x in (2, 4.3):
        for z in (6.4, 7.8, 9.2):
            h.slat((x, y + .1, z), (x + 1.7, y + .75, z + .8), CHROME, (24, 0, 0), ("up", "south"), mirror=True)
    # chrome on the fore deck: a cleat, two lights, the horn
    h.slat((-.35, 9, -19.6), (.35, 9.7, -17.4), CHROME, sides=("up", "east", "west"))
    h.slat((-1.1, 9.5, -18.9), (1.1, 9.9, -18.2), CHROME_LIGHT, sides=("up", "north", "south"))
    s_z = -12.6
    w, y = at(s_z)
    h.slat((w - 2.1, y + .2, s_z), (w - .9, y + 1.4, s_z + 2), CHROME, sides=("up", "east", "west", "south"), mirror=True)
    h.slat((w - 2.1, y + .2, s_z - .15), (w - .9, y + 1.4, s_z + .1), lit("#ffe9a8"), sides=("north",), mirror=True)
    pennant(s, (-5.4, 6.5, 21.2), 8.6, (TEAL, WHITE, TEAL))
    s.seats = [(3.4, 4.7, 2.6), (-3.4, 4.7, 2.6), (-3.2, 4.7, 16.6)]
    outfit(s, naped=(0, 6.4, 23), ladownia=(3.1, 4.6, 16.6), latarnia=(5.2, 6.6, 21.2), echosonda=(-2.6, 7, -4.2), wyciagarka=(-2.4,
            7.9, -12))
    smaller(s, wyciagarka=.7)
    return s


def ponton():
    """An inflatable: two fat tubes that meet in a raised bow, a rope around them, a console with a wheel and an outboard."""
    s = Ship("ponton", 4.6 / 46, 46, 23)
    s.coats = ["#f27a1a", "#f3f1ea"]
    h = s.part("kadlub", (0, 6, 0))
    tube, trim = coat(0, .62, .8, .92, 1), coat(1, .7, .88, 1)
    path = [(0, 6.6, -19.2, 3.5), (2.6, 6.4, -18.4, 3.5), (5.1, 5.8, -15.6, 3.55), (6.9, 5, -11.6, 3.6), (7.7, 4.3, -6.6, 3.6), (7.9,
            3.8, -1, 3.6),
            (7.9, 3.5, 9, 3.6), (7.9, 3.5, 17.2, 3.6)]
    light = (3, 3, 2, 1, 0, 0, 0, 1)  # from the outside over the top and the inside to the bottom
    white = (2, 2, 2, 1, 0, 0, 0, 1)
    skin(h, hoops(path), lambda i, j: None if j == 4 and i > 2 else trim[white[j]] if i == 5 else tube[light[j]], closed=True, reach=.15)
    for z0, z1, y, wide, colours in ((17.2, 21, 3.5, 3.72, trim), (21, 22.6, 3.6, 2.5, BLACK)):  # the ends in white and black caps
        skin(h, hoops([(7.9, y, z0, wide), (7.9, y, z1, wide)]), lambda i, j: None if j in (4, 5) else colours[white[j]], closed=True)
        disc(h, (7.9, y, z1), wide, colours[1])
    # the stiff bottom under the bow
    skin(h, [[(.2, 4, -18.4), (2, 5, -18)], [(.2, .2, -14), (4, 3.2, -14)], [(.2, -1, -9), (6.2, 1.4, -9)], [(.2, -1.2, 16.6), (6.6, .6,
            16.6)]],
         lambda i, j: trim[1])
    edge(h, around(path, -8, -.1), .7, 1.1, BLACK[1], ("east", "west", "up", "south", "north"), .1)
    # the floor of dark boards between them, and the bottom
    for k, (z0, z1, w) in enumerate(((-13, -8, 6.2), (-8, 17, 7.4))):
        for n in range(4):
            h.slat((-w + w * n / 2, 1, z0), (-w + w * (n + 1) / 2, 1.4, z1), BLACK[1 + n % 2], sides=("up",))
    h.bar((0, 1, -12.8), (0, 4.3, -18), 7, .3, BLACK[1], sides=("up",))
    h.slat((-5.4, -.8, 16.6), (5.4, 7, 17.8), BLACK[2], sides=("north", "south", "up"))  # the flat stern
    h.slat((-2.6, 7, 16.4), (2.6, 7.5, 18), CHROME, sides=("up", "north"))
    # the rope: it hangs in loops from eyes on the tubes
    high, low = around(path, 38, .25), around(path, 14, .45)
    eyes = [(0, 0), (1, 1), (3, 0), (4, 0), (5, 0), (5, .5), (6, 0), (6, .5), (6, .97)]
    spots = [between(high[i], high[min(i + 1, len(path) - 1)], t) for i, t in eyes]
    lows = [between(low[i], low[min(i + 1, len(path) - 1)], t) for i, t in eyes]
    for k, (a, b) in enumerate(zip(spots, spots[1:])):
        sag = between(lows[k], lows[k + 1], .5)
        if k == 0:
            sag = low[1]
        for p, q in ((a, sag), (sag, b)):
            h.bar(p, q, .5, .5, ROPE, sides=("up", "east", "north") if k < 2 else ("up", "east"), over=.1, mirror=True)
    for x, y, z in spots[1:]:
        h.slat((x - .6, y - .7, z - .6), (x + .5, y + .5, z + .6), BLACK[1], (0, 0, -40), ("east", "north", "south"), mirror=True)
    # a paddle strapped to each tube
    h.bar((7.7, 7.7, -5), (7.9, 7.5, 8), .6, .6, PINE[2], sides=("up", "east", "west", "south"), mirror=True)
    h.slat((6.9, 7.25, 8), (8.9, 7.7, 12.6), trim[2], sides=("up", "west", "east", "north"), mirror=True)
    h.slat((7.1, 7.2, 12.6), (8.7, 7.75, 13.4), tube[3], sides=("up", "west", "east", "south"), mirror=True)
    for z in (-3, 5.6):
        h.slat((6.8, 7, z), (8.9, 8.15, z + 1), BLACK[1], sides=("up", "east", "west", "north", "south"), mirror=True)
    # the console with its wheel and a low screen
    h.slat((-3.2, 1.4, -8.4), (3.2, 8.6, -5.6), trim[2], sides=("north", "west", "east", "up", "south"))
    h.slat((-3.25, 2.6, -8.5), (3.25, 4, -5.5), tube[3], sides=("north", "west", "east", "south"))
    h.slat((-3, 8.1, -7.7), (3, 9.4, -5.2), BLACK[1], (30, 0, 0), ("up", "south", "west", "east"))
    h.slat((-2.4, 8, -10.6), (2.4, 8.7, -8.4), BLACK[1], sides=("up", "down", "north", "west", "east"))  # here the sonar will stand
    for x in (-1.9, 0):
        h.slat((x - .6, 9.4, -7), (x + .6, 9.5, -5.8), lit("#7fe9ff") if x else CHROME_LIGHT, (30, 0, 0), ("up",), (0, 8.75, -6.45))
    plank(h, (-3, 9.2, -8.3), (-2.6, 12, -7), (3, 9.2, -8.3), (2.6, 12, -7), "#2b3a4aa0", (0, 0, -1), both=True, mirror=False)
    h.bar((-2.7, 12, -7), (2.7, 12, -7), .4, .4, CHROME)
    h.bar((0, 8.6, -5.6), (0, 9.8, -3.9), .6, .6, CHROME_DARK, sides=("up", "east", "west"))
    wheel(h, (0, 9.8, -3.8), 1.9, BLACK[1], CHROME, 50)
    # two seats: the captain's with a back, the bench for the guest at the stern
    for z in (1.6, 11):
        h.slat((-4.4, 1.4, z + .3), (4.4, 5.2, z + 4), trim[1], sides=("north", "south", "west", "east"))
        for x in (-4.6, 0):
            h.slat((x, 5.2, z), (x + 4.6, 6.3, z + 4.6), BLACK[2] if x else shade(BLACK[2], .88), sides=("up", "north", "south", "west",
                    "east"))
        h.slat((-4.4, 6.3, z + 4), (4.4, 10.2, z + 5), BLACK[2], (-10, 0, 0))
        h.slat((-4.5, 8.8, z + 3.9), (4.5, 9.5, z + 5.1), tube[3], (-10, 0, 0), ("north", "south", "west", "east"), (0, 8.25, z + 4.5))
    motor = Part("rzecz")
    outboard(motor, 1, trim[2], tube[3])
    for slat in motor.slats:
        slat.low, slat.high, slat.about = (tuple(p + q for p, q in zip(at, (0, 7, 18.4))) for at in (slat.low, slat.high, slat.about))
        h.lay(slat)
    # chrome at the bow: the ring for the anchor rope
    h.slat((-.9, 9.6, -20.2), (.9, 10.5, -18.4), BLACK[1], sides=("up", "north", "south", "west", "east"))
    h.bar((-.6, 10.6, -19.3), (.6, 10.6, -19.3), .8, .5, CHROME)
    screw = s.part("sruba", (0, .2, 22.4), "SCREW")
    propeller(screw, (0, .2, 22.4), 2.2, GOLD)
    s.seats = [(0, 6.4, 3.6), (0, 6.4, 13)]
    # the winch stands left of the bow, on a pad of rubber: straight ahead the captain looks at the water, on the right an animal sits
    h.slat((-7.6, 8.2, -17), (-2, 9.4, -14.4), BLACK[1], sides=("up", "north", "south", "west", "east"))
    outfit(s, ladownia=(0, 1.4, -12.4), latarnia=(-5, 7, 17.4), echosonda=(0, 8.7, -9.4), wyciagarka=(-4.8, 9.4, -15.7))
    smaller(s, ladownia=.85, latarnia=.8, echosonda=.75, wyciagarka=.5)
    s.fitted["naped"] = [(level, bigger(g, *look), s.unit, (0, 7, 18.4)) for level, g, *look in
                         ((1, 1.16, "#8a939e", "#3b444f"), (3, 1.32, "#d8352b", WHITE, CHROME), (5, 1.5, "#26305c", GOLD, GOLD))]
    return s


def bigger(g, *look):
    """An outboard that a shipwright hangs over the one of the boat."""
    motor = Part("rzecz")
    outboard(motor, g, *look)
    return motor


def skuter():
    """A jet ski: a pointed hood, a long narrow saddle to sit astride, footrests, a handlebar and the nozzle of the water jet."""
    s = Ship("skuter", 3.4 / 46, 46, 20)
    s.coats = ["#b4ee1c", "#2a2f3a"]
    h = s.part("kadlub", (0, 8, 0))
    neon, trim = coat(0, .6, .76, .9, 1), coat(1, .62, .8, 1)
    # the hood: half of its outline from the bumper over the shoulder to the ridge
    hood = [(-22.4, (.5, 6.6), (.45, 7), (.35, 7.4), (0, 7.5)), (-19.4, (3.7, 6.2), (3.2, 7.7), (1.9, 8.9), (0, 9.2)),
            (-15.4, (6.5, 5.8), (5.6, 8.1), (3.5, 10.2), (0, 10.8)), (-10.6, (8.6, 5.4), (7.2, 8.4), (4.4, 11.7), (0, 12.5)),
            (-6, (9.5, 5.1), (7.4, 8.4), (4.2, 12.6), (0, 13.6)), (-3.4, (9.7, 5), (6.4, 7.4), (3.2, 12.2), (0, 13.4))]
    shape = finer([[(x, y, z) for x, y in points] for z, *points in hood])
    skin(h, shape, lambda i, j: neon[j + 1], lap=.02)
    for j, i in ((0, 6), (1, 6), (2, 6)):  # a black flash across the three bands
        plank(h, shape[i][j], shape[i][j + 1], shape[i + 1][j], shape[i + 1][j + 1], trim[2 - (j == 0)], (1, 1, 0), 0, .16)
    plank(h, *(between(shape[i][1], shape[i][2], t) for i in (2, 4) for t in (.15, .8)), lit("#eaffff"), (1, 1, -1), 0, .3)  # head lights
    for low, high, w in ((4, 5.8, 9), (5.8, 7.8, 5.6), (7.8, 11.6, 2.9)):  # its back side
        h.slat((-w, low, -3.7), (w, high, -3.5), trim[0], sides=("south",))
    for a, b, inside in ((1, 2, (-1.8, -1.2)), (2, 3, (-.7, -2.4))):
        p, q = (hood[-1][a][0] - .3, hood[-1][a][1], -3.5), (hood[-1][b][0] - .3, hood[-1][b][1], -3.5)
        plank(h, p, (p[0] + inside[0], p[1] + inside[1], -3.5), q, (q[0] + inside[0], q[1] + inside[1], -3.5), trim[0], (0, 0, 1))
    edge(h, [(x - .15, y - .55, -3.7) for x, y in hood[-1][1:]], 1.3, 1.3, trim[2], ("up", "down", "south", "west", "east"),
            .25)  # the rim of the hood
    h.slat((-.9, 3.6, -22.9), (.9, 7.4, -21.6), BLACK[1], sides=("north", "west", "east", "up"))
    for a, b in zip(hood[1:], hood[2:]):  # a white stripe over the hood
        h.bar((0, a[4][1] + .1, a[0]), (0, b[4][1] + .1, b[0]), 1.3, .3, WHITE, sides=("up",), over=.05)
    # the hull below: bumper, side, chine and keel
    side = [(-22.6, (.4, 6.3), (.3, 4.6), (.2, 3.2)), (-18.8, (3.9, 5.9), (2.8, 2.6), (.2, .4)), (-14, (7, 5.4), (5.6, 1.4), (.2, -1.4)),
            (-7, (9.2, 4.9), (8, .5), (.2, -2.4)), (4, (9.8, 4.7), (8.8, 0), (.2, -2.6)), (21.6, (9.4, 4.7), (8.6, 0), (.2, -2))]
    below = finer([[(x, y, z) for x, y in points] for z, *points in side])
    skin(h, below, lambda i, j: trim[2 - 2 * j])
    edge(h, [between(p[0], p[1], .55) for p in below[2:]], .3, .7, neon[3], ("east",))
    rim = [(-22.6, .5, 6.5), (-18.8, 4, 6.1), (-14.4, 7, 5.6), (-9, 9, 5.2), (-3, 9.8, 4.9), (6, 9.9, 4.8), (21.8, 9.5, 4.8)]
    edge(h, [(x, y, z) for z, x, y in rim], 1, 1.1, BLACK[1], ("up", "down", "east", "north"))
    # the footrests with their ribs, the outer wall and the platform at the stern
    h.slat((3, 3.6, -5), (9.5, 4, 14.4), BLACK[0], sides=("up",), mirror=True)
    for z in (-1, 2, 5, 8, 11):
        h.slat((4.4, 4, z), (8.2, 4.25, z + .9), BLACK[2], sides=("up", "south"), mirror=True)
    h.bar((8.7, 5.5, -4.2), (8.7, 5.1, 14.4), 1.2, 2.6, neon[2], sides=("up", "east", "west"), mirror=True)
    h.slat((-9.6, 3.4, 14.4), (9.6, 5.6, 21.8), neon[3], sides=("up",))
    h.slat((-9.6, 3.4, 14.4), (9.6, 5.6, 14.5), neon[1], sides=("north",))
    for x in (-6.4, -2.2, 2):
        h.slat((x, 5.6, 15.4), (x + 4.4, 5.75, 21), BLACK[1], sides=("up",))
    h.slat((-9.4, 2.6, 21.6), (9.4, 5.6, 22), trim[2], sides=("south",))
    h.slat((-8.6, -1.6, 21.5), (8.6, 2.6, 21.9), trim[0], sides=("south",))
    h.slat((5.6, 3.6, 21.9), (8.6, 4.8, 22.2), lit("#ff3b4e"), sides=("south", "up", "west", "east"), mirror=True)
    h.slat((-3.4, 3.7, 21.95), (3.4, 4.7, 22.1), neon[3], sides=("south",))
    # the saddle: a narrow body of neon and black leather above it, higher behind
    body = [(-3.6, 3.4, 9.4), (1.5, 3.3, 7.8), (9, 3.6, 7.8), (14.4, 3.4, 8.2), (17.6, 2.4, 8.8)]
    skin(h, [[(w + .5, 3.6, z), (w, y, z)] for z, w, y in body], lambda i, j: neon[1 + (i > 0)], outside=(1, 0, 0))
    leather = [(-4, 1.7, 12.4, 2.6), (.5, 2.4, 10, 3.2), (3, 2.6, 9.6, 3.4), (8, 2.7, 9.7, 3.6), (10.4, 2.7, 10.8, 3.5), (15, 2.4, 11.2,
            3), (18, 1.6, 10.8, 2.2)]
    low = [9.2, 7.9, 7.6, 7.6, 7.7, 8.1, 8.7]
    pad = finer([[(out + .2, y0, z), (w, y - .5, z), (0, y, z)] for (z, w, y, out), y0 in zip(leather, low)])
    skin(h, pad, lambda i, j: BLACK[1 + j])
    edge(h, [p[1] for p in pad], .4, .4, neon[3], ("up", "east"))
    edge(h, [p[0] for p in pad[::2]], .5, .8, BLACK[1], ("up", "east"))
    h.slat((-2.6, 5.6, 17.4), (2.6, 10.4, 17.9), BLACK[1], sides=("south",))
    h.bar((-2, 9.4, 18.8), (2, 9.4, 18.8), .7, .7, CHROME, over=.3)  # the handle for who climbs aboard
    h.bar((2, 9.4, 17.6), (2, 9.4, 18.9), .6, .6, CHROME, mirror=True)
    # handlebar on its post, the dial, mirrors and a dark visor
    h.bar((0, 12, -7.2), (0, 16.6, -4.9), 1.8, 1.6, BLACK[1], sides=("north", "south", "west", "east"))
    h.slat((-2.2, 16.2, -6.4), (2.2, 17.4, -3.8), neon[2], (24, 0, 0))
    h.slat((-1.5, 17.4, -5.9), (1.5, 17.52, -4.2), lit("#6ff2ff"), (24, 0, 0), ("up",), (0, 16.8, -5.1))
    h.bar((1.8, 16.8, -4.9), (4.4, 17.2, -4.2), .9, .9, CHROME_DARK, mirror=True)
    h.bar((4.2, 17.2, -4.2), (8, 17, -2.6), 1.2, 1.2, BLACK[1], mirror=True)
    h.slat((7.9, 16.4, -3), (8.4, 17.6, -1.9), neon[3], mirror=True)
    plank(h, (0, 13.3, -9), (0, 16.4, -7), (3.8, 12.3, -7.6), (3.4, 15.2, -5.8), "#1d2b3ab0", (0, 0, -1), both=True)
    for x, y, z in ((6.9, 11.6, -7.8),):
        h.bar((5.4, 10.4, -8.6), (x, y, z), .7, .7, BLACK[1], sides=("up", "north", "south"), mirror=True)
        h.slat((x - .6, y - .4, z - 1.1), (x + 2.2, y + 1.5, z + .5), neon[2], (0, -10, 0), mirror=True)
        h.slat((x - .3, y - .1, z + .5), (x + 1.9, y + 1.2, z + .6), "#cdeefa", (0, -10, 0), ("south",), (x + .8, y + .55, z - .3), True)
    # the nozzle of the water jet
    nozzle(h, 1.9, CHROME_DARK, BLACK[0])
    s.seats = [(0, 9.9, 5.6)]
    outfit(s, ladownia=(0, 5.75, 19.6), latarnia=(-7.6, 5.7, 19.4), echosonda=(0, 12.4, -10.6))
    smaller(s, ladownia=.6, latarnia=.6, echosonda=.42)
    s.fitted["naped"] = [(level, jet(level), s.unit, (0, 0, 0)) for level in (1, 3, 5)]
    return s


def nozzle(part, radius, colour, hole, x=0, y=1.4, z=21.8, long=1.8):
    path = [(x, y, z, radius), (x, y, z + long, radius * .9)]
    skin(part, hoops(path), colour, closed=True, mirror=False, reach=0)
    disc(part, (x, y, z + long - .2), radius * .8, hole, mirror=False)


def jet(level):
    """The better engine of the jet ski: more and brighter nozzles."""
    p = Part("rzecz")
    metal, light = {1: (CHROME, "#3a6f8a"), 3: ("#d8352b", "#ff9a3c"), 5: (GOLD, "#6fe9ff")}[level]
    nozzle(p, 2.15, metal, lit(light) if level > 1 else light, long=2)
    if level > 1:
        for x in (-5, 5):
            nozzle(p, 1.3, metal, lit(light), x)
    return p


def scigacz():
    """The racer: two sharp pontoons with a short nose between them, a narrow cockpit, a big engine with pipes and a high wing."""
    s = Ship("scigacz", 8 / 46, 46, 16.4)
    s.coats = ["#e3242b", "#f6f5f0"]
    h = s.part("kadlub", (0, 8, 0))
    red, white = coat(0, .5, .72, .88, 1), coat(1, .72, .88, 1)
    # the pontoons: over the top, the side, the bottom outside, the bottom inside and the inner side
    ribs = [(-23.2, (5.8, 3.7), (6.1, 3.7), (6.1, 3.4), (5.95, 3.3), (5.8, 3.4)), (-18.6, (4.9, 5), (6.8, 4.9), (7.1, 2.4), (6, 1),
            (4.8, 2.3)),
            (-12.5, (4.3, 5.8), (7.4, 5.6), (7.8, 1.2), (6, -.8), (4.2, 1.2)), (-5, (4, 6.1), (7.6, 5.8), (8.1, .7), (6, -1.5), (4, .8)),
            (7, (4, 6.1), (7.6, 5.8), (8.1, .6), (6, -1.5), (4, .8)), (21.4, (4, 6.1), (7.4, 5.7), (7.9, .6), (6, -1.4), (4, .8))]
    ribs = finer([[(x, y, z) for x, y in points] for z, *points in ribs[:4]]) + [[(x, y, z) for x, y in points] for z, *points in ribs[4:]]
    skin(h, ribs, lambda i, j: None if j > 2 and i > 5 else (white if i < 2 else red)[(-1, -2, -3, -3,
            -3)[j]] if j != 2 or i < 2 else BLACK[1], closed=True, reach=.05)
    line = [between(p[1], p[2], .16) for p in ribs[2:]]
    edge(h, [(x + .05, y, z) for x, y, z in line], .3, .55, white[2], ("east",))
    h.slat((-4.2, 3, 21.4), (4.2, 5.9, 21.45), red[2], sides=("south",))
    h.slat((-1.2, 3, 21.4), (1.2, 5.92, 21.5), white[2], sides=("south",))
    h.slat((3.9, .4, 21.2), (7.7, 5.8, 21.6), BLACK[1], sides=("south",), mirror=True)
    h.slat((4.4, 3.4, 21.5), (7, 4.7, 21.8), lit("#ff5a3c"), sides=("south", "up"), mirror=True)
    # the deck between them, the nose and the cowl in front of the cockpit
    h.slat((-4.2, 3, -8.6), (4.2, 5.9, 21.4), {"north": red[1], "down": BLACK[0]}, sides=("down", "north"))
    h.slat((-4.2, 5.4, 10.6), (4.2, 5.9, 21.3), BLACK[2], sides=("up",))
    cowl = [(-17.4, (0, 4.4), (.3, 4.7), (.2, 5.1), (0, 5.2)), (-13.4, (0, 3.5), (2.4, 4.7), (1.6, 6), (0, 6.4)), (-9, (0, 3.2), (4,
            5.3), (2.9, 7.2), (0, 7.6)),
            (-5, (0, 3.2), (4.5, 5.9), (3.6, 8), (0, 8.5)), (-2.6, (0, 3.2), (4.5, 6), (3.8, 8.3), (0, 8.8))]
    cowl = finer([[(x, y, z) for x, y in points] for z, *points in cowl])
    skin(h, cowl, lambda i, j: (red[0], red[2], red[3])[j] if j or i < 5 else None, lap=.02)
    edge(h, [(.75, p[3][1] - .02, p[3][2]) for p in cowl[1:]], 1.5, .3, white[2], ("up",), .05)  # the racing stripe
    # the cockpit: outer walls down to the pontoons, black inside, a round edge
    wall = [((4.5, 6, -2.6), (3.8, 8.3, -2.6)), ((4.5, 6, 3), (3.9, 7.9, 3)), ((4.4, 6, 10.6), (3.8, 7.7, 10.6))]
    skin(h, [list(w) for w in wall], red[2], reach=.05, outside=(1, 0, 0))
    skin(h, [[(3.3, 1.8, z), (3.4, y, z)] for (_, (x, y, z)) in wall], BLACK[1], outside=(-1, 0, 0))
    edge(h, [(3.6, y, z) for (_, (x, y, z)) in wall], .8, .5, white[2], ("up", "east", "west"))
    h.slat((-3.4, 1.6, -2.6), (3.4, 1.8, 10.6), BLACK[0], sides=("up",))
    h.slat((-3.6, 1.8, 10.6), (3.6, 7.8, 10.8), BLACK[1], sides=("north",))
    h.slat((-3.7, 1.6, -3), (3.7, 8.6, -2.5), BLACK[1], sides=("south",))
    for x, big, colour in ((-2.2, .7, CHROME_LIGHT), (-.7, .6, lit("#7fe9ff")), (.7, .6, lit("#7fe9ff")), (2.2, .7, CHROME_LIGHT)):
        h.slat((x - big, 6.9 - big, -2.5), (x + big, 6.9 + big, -2.4), colour, sides=("south",))
    h.bar((0, 6, -2.5), (0, 7, -1), .5, .5, CHROME_DARK, sides=("up", "east", "west"))
    wheel(h, (0, 7.1, -.9), 1.35, BLACK[2], CHROME, 58)
    for z in (1.8, 8.2):  # two bucket seats
        h.slat((-2.1, 1.8, z - 2), (2.1, 4.4, z + 1.8), BLACK[2], sides=("up", "north"))
        for x, w, colour in ((0, .9, red[3]), (-1.6, .7, BLACK[2]), (1.6, .7, BLACK[2])):
            h.slat((x - w, 4, z + 1.5), (x + w, 9, z + 2.3), colour, (-8, 0, 0), ("north", "south", "up"), (0, 4, z + 1.9))
        h.slat((-1.1, 9, z + 1.4), (1.1, 10.4, z + 2.4), red[2], (-8, 0, 0), ("up", "west", "east", "north", "south"), (0, 4, z + 1.9))
        for side, turn in ((-1, 24), (1, -24)):
            h.slat((side * 2.6 - .25, 4, z + .2), (side * 2.6 + .25, 8, z + 2), BLACK[2], (-8, turn, 0), ("north", "up",
                    "west" if side > 0 else "east"))
    # a low screen that runs around the captain
    low, high = [(0, 8.8, -4.4), (2.5, 8.4, -3.9), (3.7, 8.2, -1.8), (3.8, 8, 1)], [(0, 10.2, -3.2), (2.2, 10, -2.8), (3.3, 9.7, -1),
            (3.6, 9, 1)]
    for a, b, c, d in zip(low, high, low[1:], high[1:]):
        plank(h, a, b, c, d, "#16324aa8", (.2, 0, -1), 0, both=True, thick=.1)
        h.bar(b, d, .25, .25, CHROME, sides=("up", "north", "south", "east"), over=.05, mirror=True)
    motor(h, red, white)
    # the wing on its struts, with the number of the boat on its ends and on the pontoons
    h.bar((4.6, 5.6, 17.2), (4.6, 14.2, 19.8), .6, 2, BLACK[1], sides=("north", "south", "west", "east"), mirror=True)
    h.slat((-8, 14, 17.8), (8, 14.6, 21.6), {"": red[2], "up": red[3], "north": red[1]}, (10, 0, 0), ("up", "down", "north", "south"))
    h.slat((-1.6, 14.02, 17.75), (1.6, 14.68, 21.65), white[2], (10, 0, 0), ("up", "down", "north", "south"), (0, 14.3, 19.7))
    h.slat((-8, 15.4, 20.8), (8, 15.8, 22.8), {"": white[1], "up": white[2]}, (24, 0, 0), ("up", "down", "north", "south"))
    for side in (-1, 1):
        h.slat((side * 8.2 - .2, 12.6, 17), (side * 8.2 + .2, 16.8, 23), white[2])
        seven(h, side, side * 8.43, 14.7, 20, 3, BLACK[0], 0)
        h.slat((side * 7.95 - .1, 1.1, .6), (side * 7.95 + .1, 5.2, 6.4), white[2], (0, 0, side * 5), ("east" if side > 0 else "west",))
        seven(h, side, side * 8.1, 3.15, 3.5, 3.3, BLACK[0], side * 5)
    screw = s.part("sruba", (0, .4, 22.6), "SCREW")
    propeller(screw, (0, .4, 22.6), 2.1, GOLD)
    h.bar((0, 1.4, 19), (0, .5, 22.4), .7, .7, CHROME_DARK, sides=("up", "down", "west", "east"))
    h.slat((-.3, .6, 20.4), (.3, 3.2, 21.6), BLACK[1], sides=("west", "east", "south"))
    s.seats = [(0, 4.5, 1.8), (0, 4.5, 8.2)]
    outfit(s, naped=(0, 6, 21), ladownia=(5.8, 6, 5.4), latarnia=(-5.8, 6, 8.6), echosonda=(0, 8, -7), wyciagarka=(-5.8, 5.9, -5))
    smaller(s, ladownia=.6, latarnia=.7, echosonda=.42, wyciagarka=.5)
    return s


def seven(part, side, x, y, z, tall, colour, turn):
    """The number 7, to be read from its side of the boat."""
    ahead, about, seen = -side, (x, y, z), ("east",) if side > 0 else ("west",)
    part.slat((x - .05, y + tall * .28, z - tall * .36), (x + .05, y + tall * .5, z + tall * .36), colour, (0, 0, turn), seen, about)
    # its leg runs from the upper end, which is on the right of who looks at it, down to the middle
    top, foot = z + ahead * tall * .24, z - ahead * tall * .12
    lean = math.degrees(math.atan2(top - foot, tall * .8))
    middle = (y - tall * .1, (top + foot) / 2)
    part.slat((x - .04, middle[0] - tall * .42, middle[1] - tall * .12), (x + .04, middle[0] + tall * .42, middle[1] + tall * .12), colour,
              (lean, 0, turn), seen)


def motor(h, red, white):
    """The big engine behind the cockpit: a block, two red covers, eight pipes and a scoop for air."""
    h.slat((-2.4, 5.9, 11.6), (2.4, 8.6, 18.4), BLACK[1], sides=("up", "west", "east", "north", "south"))
    h.slat((1.4, 7.6, 11.9), (3.3, 9.2, 18.1), red[3], (0, 0, -34), ("up", "east", "north", "south"), mirror=True)
    h.slat((1.9, 9.15, 12.3), (2.8, 9.4, 17.7), CHROME, (0, 0, -34), ("up", "west", "east"), (2.35, 8.4, 15), True)
    for k in range(4):
        z = 12.6 + k * 1.6
        h.bar((2.6, 7.2, z), (4.7, 7.6, z + .4), .8, .8, CHROME_DARK, sides=("up", "south"), mirror=True)
        h.bar((4.5, 7.3, z + .3), (5.8, 10.4, z + 1.8), .9, .9, CHROME, sides=("north", "south", "west", "east"), mirror=True)
        h.bar((5.72, 10.2, z + 1.7), (5.88, 10.6, z + 1.9), .7, .7, BLACK[0], sides=("up",), mirror=True)
    h.slat((-1.1, 8.6, 13), (1.1, 9.8, 17), CHROME_DARK, sides=("west", "east", "north", "south"))
    h.slat((-1.7, 9.6, 12), (1.7, 12, 16.6), {"": red[2], "up": red[3], "north": BLACK[0]}, (-6, 0, 0), ("up", "west", "east", "north",
            "south"))
    h.slat((-2, 11.6, 11.7), (2, 12.2, 13), white[2], (-6, 0, 0), ("up", "west", "east", "north", "south"))
    h.slat((-2, 9.4, 11.7), (2, 9.9, 13), white[1], (-6, 0, 0), ("north", "up", "west", "east"))


SHIPS = (ponton, skuter, motorowka, scigacz)
