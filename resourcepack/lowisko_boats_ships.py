"""Wielkie Łowisko: the ships of stage 6. How they are made: lowisko_boats.py."""
import math

import lowisko_smooth as smooth
from lowisko_boats import (CREAM, DARK, GOLD, GOLD_DARK, GOLD_LIGHT, IRON, IRON_DARK, IRON_LIGHT, OAK, PINE, ROPE, ROPE_DARK, WARM, WHITE,
                           Ship, coat, lit, outfit, shade, tones)
from lowisko_boats_first import fregata, kuter

# ---------------------------------------------------------------- tools of a shipyard


def skin(part, lines, colour, thick=.6, lap=0, inner=0, mirror=True, edge=False):
    """A hull of planks. lines[i][j] is a point (x, y, z) of the right side: i counts from the bow, j from the keel.

    lap: so far the lower edge of a plank stands out over the one below it, like on the ships of the Vikings; inner: from
    this plank on (or inner(i)) one also sees the inner side; edge: whether the uppermost plank shows its upper edge.
    """
    for i, (a, b) in enumerate(zip(lines, lines[1:])):
        for j in range(len(a) - 1):
            low = [(p[0] + lap, p[1], p[2]) for p in (a[j], b[j])]
            tone = colour(i, j) if callable(colour) else colour
            if not tone:
                continue
            plank = smooth.board(low[0], a[j + 1], low[1], b[j + 1], thick + i % 2 * .04, tone, (1, .01, 0), .12)
            east = smooth.matrix(plank.turn)[0][0] >= 0
            sides = ["east" if east else "west"]
            if j >= (inner(i) if callable(inner) else inner):
                sides.append("west" if east else "east")
            if lap and j > 1:
                sides.append("down")
            if edge and j == len(a) - 2 or lap and j == len(a) - 3:
                sides.append("up")
            plank.sides = tuple(sides)
            part.lay(plank, mirror)


def across(lines, y):
    """[(z, half of the width there)] of a hull at a height, from the bow to the stern."""
    found = []
    for rib in lines:
        for p, q in zip(rib, rib[1:]):
            if p[1] <= y <= q[1]:
                k = (y - p[1]) / ((q[1] - p[1]) or 1)
                found.append((p[2] + (q[2] - p[2]) * k, p[0] + (q[0] - p[0]) * k))
                break
    return found


def at(table, z):
    """The value of a table [(z, value)] at z, in straight lines between its rows."""
    for (a, v), (b, w) in zip(table, table[1:]):
        if a <= z <= b:
            return v + (w - v) * (z - a) / ((b - a) or 1)
    return table[0][1] if z < table[0][0] else table[-1][1]


def floor(part, table, y, cuts, colours, thick=.5, spare=.35):
    """A deck of planks that lie across: from cut to cut one plank, as wide as the hull is there."""
    for i, (a, b) in enumerate(zip(cuts, cuts[1:])):
        wide = min(at(table, a), at(table, b)) - spare
        part.slat((-wide, y - thick, a), (wide, y, b), colours[i % len(colours)], sides=("up",))


def disc(part, middle, radius, thick, colour, axis=0, sides=("east",), rim=None, mirror=False, below=True):
    """A round plate with eight corners, seen along an axis: a shield, a wheel, a lid. below: whether one sees its rim from below."""
    names = (("west", "east"), ("down", "up"), ("north", "south"))
    half = radius * math.tan(math.pi / 8)
    long, short = [k for k in range(3) if k != axis]
    for k in range(4):
        size = [0, 0, 0]
        size[axis], size[long], size[short] = thick / 2, radius, half
        turn = [0, 0, 0]
        turn[axis] = k * 45
        ends = names[long][not below and k != 2:] if rim else ()
        part.slat([m - s for m, s in zip(middle, size)], [m + s for m, s in zip(middle, size)],
                  {"": rim or colour} | {s: colour for s in names[axis]}, turn, tuple(sides) + ends, mirror=mirror)


def pole(part, a, b, radius, colour, ends=(), over=0, mirror=False):
    """A round bar: two square ones, one of them turned by half a corner."""
    flat = max(range(3), key=lambda k: abs(b[k] - a[k]))
    names = (("west", "east"), ("down", "up"), ("north", "south"))
    sides = tuple(s for k in range(3) if k != flat for s in names[k]) + tuple(ends)
    side = radius * 1.7
    for roll in (0, 45):
        part.bar(a, b, side, side, colour, roll, sides, over + (roll and .02), mirror)


def path(part, points, wide, thick, colour, sides=smooth.SIDES, over=.3, mirror=False):
    """A bent bar through some points; wide and thick from its start to its end."""
    n = len(points) - 1
    names = (("west", "east"), ("down", "up"), ("north", "south"))
    for i, (a, b) in enumerate(zip(points, points[1:])):
        k = i / max(1, n - 1)
        tone = colour(i) if callable(colour) else colour
        long = max(range(3), key=lambda v: abs(b[v] - a[v]))  # its ends are hidden in the next one
        seen = [v for v in sides if i == n - 1 or v not in names[long]]
        part.bar(a, b, wide[0] + (wide[1] - wide[0]) * k, thick[0] + (thick[1] - thick[0]) * k, tone, 0, seen, over, mirror)


# ---------------------------------------------------------------- the ship of the Vikings

def smocza():
    """Low and long, both ends high: a dragon looks ahead, and its tail curls over the captain."""
    s = Ship("smocza", .24, 42.5, 13.6)
    s.coats = ["#a0622f", "#1f8f7d", "#d23b2c"]
    h = s.part("kadlub", (0, 11, 0))
    wood = coat(0, .76, .86, .94, 1)
    green = coat(1, .62, .8, 1)
    middle = [(.5, -3), (3.7, -2), (5.6, -.3), (6.4, 1.6), (6.7, 3.5), (6.6, 5.2)]
    ends = [(-1.8, 15.6), (.6, 18), (3.4, 19), (6.4, 19.5), (9.5, 19.7), (12.6, 19.8)]
    lines = []
    for t in (-1, -.93, -.79, -.56, -.2, .2, .56, .79, .93, 1):
        bend = abs(t) ** 2.7
        lines.append([(x * (1 - bend) ** .78 + .25, y + (high - y) * bend, t * far) for (x, y), (high, far) in zip(middle, ends)])
    skin(h, lines, lambda i, j: wood[(j * 2 + i % 2) % 4] if j < 4 else green[2], .5, .45, 2)
    rail = [rib[-1] for rib in lines]
    for a, b in zip(rail, rail[1:]):
        h.bar(a, b, 1.1, .7, green[1], sides=("west", "east", "up"), over=.2, mirror=True)
    floor(h, across(lines, 1.4), 1.4, (-12.4, -10, -7.6, -5.1, -2.6, -.1, 2.4, 4.9, 7.4, 9.9, 12.4), PINE, spare=-.35)
    for k in (-1, 1):  # a small deck at both ends
        floor(h, across(lines, 6), 6, [z * k for z in ((18.4, 16.8, 15, 13, 11) if k < 0 else (11, 13, 15, 16.8, 18.4))], OAK, spare=0)
        h.slat((-4.5, 1, 11.4 * k), (4.5, 5.9, 11 * k), wood[0], sides=("north" if k > 0 else "south",))
    # the stem, the neck and the head
    for k in (-1, 1):
        path(h, [(0, y, z * k) for y, z in [(-3.2, 9), (-2, 15.4), (.6, 18.1), (3.4, 19.2), (6.4, 19.6), (10, 19.8), (13, 19.9)]],
             (1.1, 1.5), (1.5, 1.7), lambda i: wood[0] if i < 4 else green[1])
    back = ("west", "east", "up", "south")
    h.bar((0, -3.2, -9.2), (0, -3.2, 9.2), 1.1, 1.5, wood[0], sides=("west", "east", "down"))
    neck = [(0, 12.4, -19.7), (0, 16.6, -20.1), (0, 20.4, -18.8), (0, 24.2, -16.6), (0, 27, -15.4)]
    path(h, neck, (2.1, 2.9), (2.6, 3.4), green[2], over=.5)
    path(h, [(0, y - .2, z - 1.35) for _, y, z in neck[:-1]], (1.3, 1.9), (.5, 1.2), CREAM, over=.3)
    for y, z, turn in ((15, -18.3, 5), (18.7, -17.6, 25), (22, -15.8, 32), (25.6, -13.6, 30), (28.4, -13.2, 60)):
        h.slat((-.3, y - 1.1, z - 1.1), (.3, y + 1.1, z + 1.1), GOLD, (45 + turn, 0, 0), back)
    h.slat((-2.3, 25.4, -19.4), (2.3, 29.8, -14.2), green[2], (8, 0, 0))
    h.slat((-1.8, 25.6, -23.9), (1.8, 28, -18.4), green[2], (4, 0, 0))
    h.slat((-1.3, 27.8, -22.8), (1.3, 28.6, -18.6), green[1], (-8, 0, 0))
    h.slat((-1.6, 23.4, -22.8), (1.6, 24.5, -16), green[1], (-14, 0, 0))
    h.slat((-1.1, 24.6, -22), (1.1, 25.8, -16.6), "#b3262e", (-8, 0, 0))
    h.slat((.5, 27.6, -23.9), (1.5, 28.7, -22.6), green[2], (10, 0, 0), ("east", "north", "up", "south"), mirror=True)
    h.slat((1, 24.4, -23.5), (1.6, 25.9, -22.8), WHITE, sides=("east", "north", "south", "down"), mirror=True)
    h.slat((1.3, 24.7, -20.9), (1.75, 25.8, -20.2), WHITE, sides=("east", "north", "south", "down"), mirror=True)
    h.slat((1.2, 27.4, -20.2), (2.7, 29.5, -17.4), lit("#ffd24a"), sides=("east", "north", "south"), mirror=True)
    h.slat((1.7, 27.9, -20.35), (2.8, 29.2, -19), "#1b1512", sides=("east", "north", "south"), mirror=True)
    h.slat((.9, 29.4, -20.2), (2.9, 30.2, -17), green[1], (-12, 0, -14), mirror=True)
    path(h, [(1.5, 29.6, -15.8), (2.6, 31.8, -13.8), (3, 33, -11.2)], (1.1, .7), (1.1, .7), lambda i: (GOLD, GOLD_LIGHT)[i], over=.15, mirror=True)
    for y, turn in ((28.4, 20), (26.8, -2), (25.4, -24)):
        h.slat((2.2, y - .8, -16.2), (2.6, y + .8, -11.8), "#d8402f", (turn, 24, 0), ("west", "east", "up"), mirror=True)
    # the tail
    tail = [(0, 12.4, 19.8), (0, 16.4, 20.8), (0, 20.2, 20.6), (0, 23.2, 18.6), (0, 24.2, 15.6), (0, 22.6, 13.3), (0, 20.4, 14), (0, 20.2, 16)]
    path(h, tail, (2, 1), (2.4, 1), green[2], over=.35)
    h.slat((-.4, 18.8, 15.6), (.4, 21.4, 18.2), GOLD, (45, 0, 0))
    for y, z, turn in ((14.6, 21.6, 0), (18.6, 22.1, 10), (22.6, 20.9, 40), (25, 17.8, 70)):
        h.slat((-.3, y - .9, z - .9), (.3, y + .9, z + .9), GOLD, (45 + turn, 0, 0), back)
    # the shields
    faces = ("#d8402f", "#f2c14a", "#2f6fb5", WHITE, "#d8402f")
    for i, z in enumerate((-9.6, -4.8, 0, 4.8, 9.6)):
        x, y = at([(p[2], p[0]) for p in rail], z), at([(p[2], p[1]) for p in rail], z)
        disc(h, (x + .95, y - .4, z), 2.15, .4, faces[i], sides=("east", "west"), rim=GOLD_DARK, mirror=True, below=False)
        h.slat((x + 1, y - 1, z - .6), (x + 1.7, y + .2, z + .6), IRON_LIGHT, sides=("east", "up", "north", "south"), mirror=True)
    # benches and what lies around
    for z in (-8.4, 2.6):
        h.slat((-6, 2.6, z), (6, 3.4, z + 2.8), OAK[2], sides=("up", "north", "south"))
    h.slat((-1.4, 1.4, -3.4), (1.4, 2.4, -.6), DARK[1], sides=smooth.SIDES[:2] + smooth.SIDES[3:])
    # the steering oar on the right side
    h.bar((5.2, 9.4, 13), (6.4, -2.4, 15.6), .7, .7, DARK[2])
    h.slat((6, -3.2, 14), (6.5, 2.4, 17), OAK[0], (13, 0, 6))
    h.bar((5.2, 9, 13), (2.8, 9, 12.4), .6, .6, DARK[2])
    m = s.part("zagiel", (0, 24, -2), "SAIL")
    pole(m, (0, 2, -2), (0, 41, -2), .75, DARK[3])
    m.slat((-.9, 41, -2.9), (.9, 42.6, -1.1), GOLD)
    m.bar((-12, 38, -3.4), (12, 38, -3.4), 1.1, 1.1, DARK[2], 45)
    rows = [(37.8, -3.6), (32.5, -6.6), (26, -8), (19.6, -7.4), (14.6, -5.2)]
    for i in range(7):
        x = -11.2 + 3.2 * i
        for (y0, z0), (y1, z1) in zip(rows, rows[1:]):
            m.bar((x + 1.6, y0, z0), (x + 1.6, y1, z1), 3.2, .3, coat(2) if i % 2 == 0 else WHITE, 0,
                  ("north", "south") + (("west",) if i == 0 else ()) + (("east",) if i == 6 else ()), .04)
    m.bar((11, 14.8, -5.4), (6, 6.2, -1), .3, .3, ROPE, mirror=True)
    for name, k in (("wiosla_prawe", 1), ("wiosla_lewe", -1)):
        o = s.part(name, (6.6 * k, 6.4, 0), "OAR_RIGHT" if k > 0 else "OAR_LEFT")
        for z in (-8, 0, 8):
            o.bar((2.4 * k, 6.4, z), (20 * k, 6.4, z), .6, .6, PINE[2], sides=("up", "down", "north", "south"))
            o.slat((19 * k, 6.15, z - 1.1), (25.6 * k, 6.65, z + 1.1), PINE[3])
            o.slat((21.6 * k, 6.1, z - 1.15), (23.2 * k, 6.7, z + 1.15), "#d8402f", sides=("up", "down"))
    s.seats = [(0, 6, 13), (3.4, 3.6, -7), (-3.4, 3.6, -7), (3.4, 3.6, 4), (-3.4, 3.6, 4)]
    outfit(s, naped=(0, 6, 20.4), ladownia=(0, 1.4, 8), latarnia=(0, 6, 17), echosonda=(-2.6, 6, 11.6), wyciagarka=(0, 6, -14))
    return s


def like(ship, name, unit, seats):
    """Only until the ship has a shape of its own."""
    ship.name, ship.unit, ship.seats = name, unit, seats
    return ship


def trawler():
    return like(kuter(), "trawler", 10.5 / 46, [(0, 6, 4), (7, 6, -5), (-7, 6, -5)])


def podwodna():
    return like(kuter(), "podwodna", 8.5 / 46, [(0, 7, 4), (7, 7, -5), (-7, 7, -5)])


def piracki():
    return like(fregata(), "piracki", 11 / 46, [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12), (5, 5, -4), (-5, 5, -4)])


SHIPS = (smocza, trawler, podwodna, piracki)
