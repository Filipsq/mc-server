"""Wielkie Łowisko: the motorboats. How they are made: lowisko_boats.py.

Their hulls are skins of planks of which only the outer face is drawn (skin): as smooth as one likes for very few faces. What
one looks into, a cockpit, gets a lining of its own.
"""
import math

import lowisko_smooth as smooth
from lowisko_boats import CREAM, DARK, GOLD, GOLD_DARK, IRON, IRON_DARK, IRON_LIGHT, WHITE, Ship, coat, lit, outfit, shade, tones

CHROME, CHROME_DARK, CHROME_LIGHT = "#c3ced8", "#8795a3", "#eef4f8"
GLASS = "#a9e4f480"
TEAL, TEAL_DARK = "#1fa39a", "#16807a"
BLACK = tones("#262b33", .7, 1, 1.35)


def between(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def plank(part, p00, p01, p10, p11, colour, outside, over=.05, lift=0, thick=.2, both=False, mirror=True, reach=0):
    """The thin plank that covers four points (p00 to p10 is its long way) and shows only the face that looks outside;
    both: also its back; lift: so far it stands out; reach: so much longer it is, to close the seams where a hull bends."""
    slat = smooth.board(p00, p01, p10, p11, thick, colour, outside, over)
    out = smooth.matrix(slat.turn)
    axis = tuple(row[0] for row in out)
    east = smooth.dot(axis, outside) >= 0
    slat.low, slat.high = (*slat.low[:2], slat.low[2] - reach), (*slat.high[:2], slat.high[2] + reach)
    slat.sides = ("west", "east") if both else ("east",) if east else ("west",)
    if lift:
        push = tuple(v * (lift if east else -lift) for v in axis)
        slat.low, slat.high, slat.about = (tuple(p + q for p, q in zip(at, push)) for at in (slat.low, slat.high, slat.about))
    part.lay(slat, mirror)


def skin(part, ribs, colour, closed=False, lap=.04, over=.05, mirror=True, inside=False, reach=.2):
    """A smooth hull or tube. ribs: from the bow to the stern, each a list of points (x, y, z), as many in every rib. Between two
    ribs and two points lies one plank; colour(i, j): i from the bow, j along the rib, None for no plank; closed: the last
    point meets the first; lap: every next plank stands out a little more, so that no two lie in one plane."""
    for i, (a, b) in enumerate(zip(ribs, ribs[1:])):
        count = len(a)
        middle = tuple(sum(p[k] for p in a + b) / count / 2 for k in range(3))
        for j in range(count if closed else count - 1):
            tone = colour(i, j) if callable(colour) else colour
            if not tone:
                continue
            corners = a[j], a[(j + 1) % count], b[j], b[(j + 1) % count]
            face = tuple(sum(v) / 4 for v in zip(*corners))
            out = smooth.less(face, middle)
            plank(part, *corners, tone, smooth.less((0, 0, 0), out) if inside else out, over, (j % 2 if closed else j) * lap, mirror=mirror, reach=reach)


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
    part.slat((middle[0] - .4, middle[1] - .2, middle[2] - .4), (middle[0] + .4, middle[1] + .25, middle[2] + .4), spoke, (tilt, 0, 0), ("up", "south"))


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
        f.bar((at, middle, z + .2 + k * step), (to, middle, z + .2 + (k + 1) * step), .16, size, colour, sides=("west", "east", "up", "south"), over=.03)
        at = to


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
    skin(h, ribs, lambda i, j: (BLACK[0], BLACK[0], trim[1], wood[1], wood[2], wood[3])[j])
    rail = [r[-1] for r in ribs]

    def at(z):
        """Half of the width and the height of the rail there."""
        for a, b in zip(rail, rail[1:]):
            if z <= b[2]:
                break
        return between(a, b, (z - a[2]) / (b[2] - a[2]))[:2]
    edge(h, [(x + .1, y + .1, z) for x, y, z in rail], .7, .8, trim[1], ("up", "east", "north", "south"))
    # the covering board along the rail and between them the planks of the deck
    for a, b in zip(rail, rail[1:]):
        w = 1.7 if b[2] < -16 else 1.9
        h.bar((a[0] - w / 2, a[1] + .12, a[2]), (b[0] - w / 2, b[1] + .12, b[2]), w, .3, wood[1], sides=("up",), over=.12, mirror=True)
    for a, b in (((0, 10.2, -22.9), (0, 1.4, -21)), ((0, 1.6, -21), (0, -3.4, -16.8))):  # the cutwater
        h.bar(a, b, .9, .8, CHROME, sides=("north", "east", "west", "up"))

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
    for z0, z1 in ((-22.7, -21.6), (-21.6, -20), (-20, -18), (-18, -14), (-14, -10), (-10, front), (hatch, rear), (back, 22.6)):
        deck(z0, z1)
    # the transom with its name plate
    w, y = at(22.6)
    for k, (low, high) in enumerate(((-3, -.2), (-.2, 1.7), (1.7, 3.3), (3.3, 4.9), (4.9, y + .3))):
        h.slat((-w - .1, low, 22.3), (w + .1, high, 22.7 + k * .03), (BLACK[0], trim[1], wood[1], wood[2], wood[3])[k], sides=("south", "up") if k == 4 else ("south",))
    h.bar((-w - .3, y + .2, 22.7), (w + .3, y + .2, 22.7), .8, .8, trim[1], sides=("up", "north", "south", "east", "west"))
    h.slat((3.4, .3, 22.6), (4.6, 1.5, 23.6), CHROME, sides=("south", "up", "west", "east"), mirror=True)  # exhausts
    h.slat((3.65, .55, 23.5), (4.35, 1.25, 23.65), BLACK[0], sides=("south",), mirror=True)
    # the lining of the two cockpits
    for z0, z1 in ((front, hatch), (rear, back)):
        (w0, y0), (w1, y1) = at(z0), at(z1)
        plank(h, (w0 - 1.6, 1, z0), (w0 - 1.6, y0, z0), (w1 - 1.6, 1, z1), (w1 - 1.6, y1, z1), wood[1], (-1, 0, 0))
        plank(h, (w0 - 1.65, 3.6, z0), (w0 - 1.65, 5, z0), (w1 - 1.65, 3.6, z1), (w1 - 1.65, 5, z1), CREAM, (-1, 0, 0))
        w = max(w0, w1) - 1.4
        h.slat((-w, .8, z0), (w, 1, z1), DARK[2], sides=("up",))
        h.slat((-w, 1, z1), (w, y1 + .1, z1 + .2), wood[1], sides=("north",))
        h.slat((-w, 1, z0 - .2), (w, y0 + .1, z0), wood[1], sides=("south",))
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
        h.slat((x - big, y - 1.4 - big, front + 1.1), (x + big, y - 1.4 + big, front + 1.25), CHROME_LIGHT, (18, 0, 0), ("south",), (0, y - 1.5, front + .55))
        h.slat((x - big * .65, y - 1.4 - big * .65, front + 1.1), (x + big * .65, y - 1.4 + big * .65, front + 1.32), BLACK[0], (18, 0, 0), ("south",),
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
            h.slat((x, y + .1, z), (x + 1.7, y + .75, z + .8), CHROME, (24, 0, 0), ("up", "north", "south"), mirror=True)
    # chrome on the fore deck: a cleat, two lights, the horn
    h.slat((-.35, 9, -19.6), (.35, 9.7, -17.4), CHROME, sides=("up", "east", "west", "north", "south"))
    h.slat((-1.1, 9.5, -18.9), (1.1, 9.9, -18.2), CHROME_LIGHT)
    s_z = -12.6
    w, y = at(s_z)
    h.slat((w - 2.1, y + .2, s_z), (w - .9, y + 1.4, s_z + 2), CHROME, sides=("up", "east", "west", "south"), mirror=True)
    h.slat((w - 2.1, y + .2, s_z - .15), (w - .9, y + 1.4, s_z + .1), lit("#ffe9a8"), sides=("north", "up", "east", "west"), mirror=True)
    pennant(s, (-5.4, 6.5, 21.2), 8.6, (TEAL, WHITE, TEAL))
    s.seats = [(3.4, 4.7, 2.6), (-3.4, 4.7, 2.6), (-3.2, 4.7, 16.6)]
    outfit(s, naped=(0, 6.4, 23), ladownia=(3.1, 4.6, 16.6), latarnia=(5.2, 6.6, 21.2), echosonda=(-2.6, 7, -4.2), wyciagarka=(0, 7.9, -11))
    return s


def ponton():
    s = motorowka()
    s.name = "ponton"
    s.unit, s.seats = 4.6 / 46, [(0, 9, 4), (0, 9, 14)]
    s.fitted = {}
    return s


def skuter():
    s = motorowka()
    s.name = "skuter"
    s.unit, s.seats, s.fitted = 3.4 / 46, [(0, 12, 6)], {}
    return s


def scigacz():
    s = motorowka()
    s.name = "scigacz"
    s.unit, s.seats = 8 / 46, [(0, 6, 6), (0, 6, 14)]
    s.fitted = {}
    return s


SHIPS = (ponton, skuter, motorowka, scigacz)
