"""Wielkie Łowisko: the ships of stage 6. How they are made: lowisko_boats.py."""
import math

import lowisko_smooth as smooth
from lowisko_boats import (CREAM, DARK, GOLD, GOLD_DARK, GOLD_LIGHT, IRON, IRON_DARK, IRON_LIGHT, OAK, PINE, ROPE, ROPE_DARK, WARM, WHITE,
                           Ship, coat, lit, outfit, shade, smaller, tones)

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
            if j == len(a) - 2:  # where the rail falls, the plank must not look out over it
                fall = abs(smooth.long(smooth.less(a[j + 1], low[0])) - smooth.long(smooth.less(b[j + 1], low[1]))) / 4
                plank.high = (plank.high[0], plank.high[1] - fall, plank.high[2])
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


def disc(part, middle, radius, thick, colour, axis=0, sides=("east",), rim=None, mirror=False, below=True,
         lean=(0, 0, 0)):
    """A round plate with eight corners, seen along an axis: a shield, a wheel, a lid. below: whether one sees its
    rim from below; lean: turned as a whole."""
    names = (("west", "east"), ("down", "up"), ("north", "south"))
    half = radius * math.tan(math.pi / 8)
    long, short = [k for k in range(3) if k != axis]
    for k in range(4):
        size = [0, 0, 0]
        size[axis], size[long], size[short] = thick / 2, radius, half
        spin = smooth.matrix([k * 45 if v == axis else 0 for v in range(3)])
        tilt = smooth.matrix(lean)
        turn = smooth.degrees(*(tuple(sum(tilt[r][v] * spin[v][c] for v in range(3)) for r in range(3)) for c in range(3)))
        ends = names[long][not below and k != 2:] if rim else ()
        part.slat([m - s for m, s in zip(middle, size)], [m + s for m, s in zip(middle, size)],
                  {"": rim or colour} | {s: colour for s in names[axis]}, turn, tuple(sides) + ends, mirror=mirror)


def pole(part, a, b, radius, colour, ends=(), over=0, mirror=False):
    """A round bar with eight sides: four flat bars, each turned by one corner more."""
    flat = max(range(3), key=lambda k: abs(b[k] - a[k]))
    sides = (("north", "south") if flat == 1 else ("up", "down")) + tuple(ends)
    for k in range(4):
        part.bar(a, b, 2 * radius * math.tan(math.pi / 8), 2 * radius, colour, 45 * k, sides, over, mirror)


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


RAIL = ("west", "east", "north", "south", "up")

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
    path(h, rail, (1.1, 1.1), (.7, .7), green[1], RAIL, .2, True)
    floor(h, across(lines, 1.4), 1.4, (-12.4, -10, -7.6, -5.1, -2.6, -.1, 2.4, 4.9, 7.4, 9.9, 12.4), PINE, spare=-.6)
    for k in (-1, 1):  # a small deck at both ends
        floor(h, across(lines, 6), 6, [z * k for z in ((18.4, 16.8, 15, 13, 11) if k < 0 else (11, 13, 15, 16.8, 18.4))], OAK, spare=0)
        for y in (1.2, 2.8, 4.4):
            wide = at(across(lines, y + .8), 11.2 * k) - .1
            h.slat((-wide, y - .1, 11.4 * k), (wide, y + 1.6, 11 * k), wood[0], sides=("north" if k > 0 else "south",))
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
    path(h, tail, (2, 1), (2.4, 1), green[2], over=.75)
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
    for z in (-8.4, 5.6):
        h.slat((-6, 2.6, z), (6, 3.4, z + 2.8), OAK[2], sides=("up", "north", "south"))
    h.slat((-1.4, 1.4, -3.4), (1.4, 2.4, -.6), DARK[1], sides=smooth.SIDES[:2] + smooth.SIDES[3:])
    # the steering oar on the right side
    h.bar((5.2, 9.4, 13), (6.4, -2.4, 15.6), .7, .7, DARK[2])
    h.slat((6, -3.2, 14), (6.5, 2.4, 17), OAK[0], (13, 0, 6))
    h.bar((5.2, 9.2, 13), (3.3, 8.8, 9.8), .6, .6, DARK[2], sides=smooth.SIDES)
    m = s.part("zagiel", (0, 24, -2), "SAIL")
    pole(m, (0, 2, -2), (0, 41, -2), .75, DARK[3])
    m.slat((-.9, 41, -2.9), (.9, 42.6, -1.1), GOLD)
    m.bar((-12, 38, -3.4), (12, 38, -3.4), 1.1, 1.1, DARK[2], 45)
    rows = [(37.8, -3.6), (32.5, -6.6), (26, -8), (20.6, -7.5), (16.4, -5.8)]  # high enough that the captain looks below it
    for i in range(7):
        x = -11.2 + 3.2 * i
        for (y0, z0), (y1, z1) in zip(rows, rows[1:]):
            m.bar((x + 1.6, y0, z0), (x + 1.6, y1, z1), 3.2, .3, coat(2) if i % 2 == 0 else WHITE, 0,
                  ("north", "south") + (("west",) if i == 0 else ()) + (("east",) if i == 6 else ()), .04)
    m.bar((11, 16.6, -6), (6, 6.2, -1), .3, .3, ROPE, mirror=True)
    for name, k in (("wiosla_prawe", 1), ("wiosla_lewe", -1)):
        o = s.part(name, (6.6 * k, 6.4, 0), "OAR_RIGHT" if k > 0 else "OAR_LEFT")
        for z in (-6, 0, 6):
            o.bar((1.6 * k, 6.4, z), (20 * k, 6.4, z), .6, .6, PINE[2], sides=("up", "down", "north", "south"))
            o.slat((19 * k, 6.15, z - 1.1), (25.6 * k, 6.65, z + 1.1), PINE[3])
            o.slat((21.6 * k, 6.1, z - 1.15), (23.2 * k, 6.7, z + 1.15), "#d8402f", sides=("up", "down"))
    # the captain sits on a chest beside the oar, and the winch is on the other side: one looks past the mast and the dragon
    h.slat((2.3, 5.6, 11.6), (4.5, 7, 14.6), DARK[1], sides=("up", "north", "south", "west"))
    h.slat((2.2, 6.2, 11.5), (4.5, 6.5, 14.7), GOLD_DARK, sides=("north", "south", "west"))
    s.seats = [(3.7, 7, 13), (3.4, 3.6, -7), (-3.4, 3.6, -7), (3.4, 3.6, 7), (-3.4, 3.6, 7)]
    outfit(s, naped=(0, 6, 20.4), ladownia=(0, 1.4, 2), latarnia=(0, 6, 17), echosonda=(-2.6, 6, 11.6), wyciagarka=(-1.6, 6, -13.6))
    smaller(s, wyciagarka=.55)
    return s


# ---------------------------------------------------------------- the ship of the pirates

BONE, INK = "#f6f1e2", "#15151a"


def skull(part, middle, k):
    """A white skull over two crossed bones on a sail or a flag, to be seen from both sides; k: its size."""
    x, y, z = middle

    def bit(x1, y1, x2, y2, deep, colour, turn=0):
        part.slat((x + x1 * k, y + y1 * k, z - deep), (x + x2 * k, y + y2 * k, z + deep), colour, (0, 0, turn), ("north", "south"))

    for turn in (32, -32):
        bit(-7.4, -2.6, 7.4, -1.2, .3 + turn / 2000, BONE, turn)
        for end in (-7, 7):  # the knobs of the bone
            c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
            u, v = end * c, end * s - 1.9
            bit(u - 1.2, v - 1.2, u + 1.2, v + 1.2, .28, BONE, 45 + turn)
    bit(-3.6, -.2, 3.6, 4.4, .4, BONE)
    bit(-2.6, -1.2, 2.6, 5.4, .42, BONE)
    bit(-1.9, -3.4, 1.9, 0, .4, BONE)
    for side in (-1, 1):
        bit(side * 1.7 - 1, .5, side * 1.7 + 1, 2.5, .47, INK, side * -10)
        bit(side * .75 - .16, -3.4, side * .75 + .16, -1.9, .47, INK)
    bit(-.45, -.9, .45, .2, .47, INK)


def cloth(part, rows, half, panels, colours, narrow=1.0):
    """A square sail full of wind: rows [(y, z), …] from its top; narrow: how wide the top is against the foot."""
    wide = 2 * half / panels
    for r, ((y0, z0), (y1, z1)) in enumerate(zip(rows, rows[1:])):
        k = narrow + (1 - narrow) * r / max(1, len(rows) - 2)
        for i in range(panels):
            x = (-half + wide * (i + .5)) * k
            edge = (("west",) if i == 0 else ()) + (("east",) if i == panels - 1 else ())
            part.bar((x, y0, z0), (x, y1, z1), wide * k, .3, colours[i % len(colours)], 0, ("north", "south") + edge, .1)


def piracki():
    """Dark wood, much gold and black sails: the ship for who has found all treasures."""
    s = Ship("piracki", 11 / 46, 40, 19)
    s.coats = ["#74452b", "#e0a62f", "#33343f"]
    h = s.part("kadlub", (0, 14, 0))
    wood = coat(0, .66, .82, .92, 1)
    gold = coat(1, .7, .86, 1)
    sail = coat(2, .78, 1)
    shape = [(.6, -4), (5.4, -2.7), (8, -.4), (9, 2.2), (9.1, 4.6), (8.7, 7)]
    stem = [(-2.6, 11), (-.8, 13.8), (1.6, 15.4), (4.4, 16.3), (7.2, 16.9), (10.2, 17.3)]
    lines = []
    for f in (1, .93, .8, .58, .3):
        bend = f ** 2.6
        lines.append([(x * (1 - bend) ** .72 + .3, y + (high - y) * bend, -4 - f * (far - 4)) for (x, y), (high, far) in zip(shape, stem)])
    for g in (0, .46, .73, 1):
        lines.append([(x * (1 - (.5, .4, .3, .22, .17, .15)[j] * g ** 2), y + (2.6, 2, 1.2, .6, .5, .5)[j] * g ** 2, -4 + g * (22 + j * .4))
                      for j, (x, y) in enumerate(shape)])
    skin(h, lines, lambda i, j: wood[(0, 1, 2, 1, 3)[j]] if (i + j) % 2 else wood[(0, 1, 2, 2, 2)[j]], .7, 0, lambda i: 2 if i < 3 else 3)
    rail = [rib[-1] for rib in lines]
    path(h, rail, (1.3, 1.3), (.8, .8), gold[2], RAIL, .2, True)
    path(h, [rib[3] for rib in lines], (.9, .9), (.6, .6), gold[1], RAIL, .15, True)  # a gold line under the guns
    path(h, [(0, -1.4, 19), (0, -3.7, 6), (0, -4.2, -6), (0, -2.8, -11.3), (0, 1.4, -15.9), (0, 7, -17.4), (0, 11.2, -17.9)], (1.2, 1.4), (1.3, 1.6), wood[0],
         ("west", "east", "down", "north", "up"))
    floor(h, across(lines, 3), 3, (-15.6, -14.4, -12, -9.6, -7.2, -4.8, -2.4, 0, 2.4, 4.8, 7.4), OAK, spare=-.55)
    # the castle at the stern: two steps up
    low = [[r[-1], (r[-1][0] - .2, 11.4, r[-1][2] + .3)] for r in lines[-3:]]
    top = [[r[1], (r[1][0] - .3, 14.6, r[1][2] + .5)] for r in low[1:]]
    skin(h, low, wood[2], .7, 0, 0)
    skin(h, top, wood[3], .7, 0, 0)
    for a, b, tone in ((low[0][1], low[1][1], gold[2]), (top[0][1], top[1][1], gold[2]), (low[1][1], low[2][1], gold[1])):
        h.bar(a, b, 1.2, .7, tone, over=.25, mirror=True)
    h.bar(top[0][0], top[0][1], .9, .9, gold[2], mirror=True)
    deck = [(7, 8.2), (20, 7.6)]
    floor(h, deck, 8, (7, 9.4, 11.8, 14.2, 16.6), OAK)
    h.slat((-7.2, 7.5, 16.6), (7.2, 10.4, 20), OAK[2], sides=("up", "north"))
    h.slat((-8.2, 3, 6.9), (8.2, 8, 7.3), wood[1], sides=("north",))
    h.slat((-8.4, 7.5, 6.5), (8.4, 8.3, 7.4), gold[1], sides=("up", "north", "down"))
    h.slat((-1.5, 3, 6.6), (1.5, 6.8, 7), DARK[1], sides=("north", "up", "west", "east"))
    h.slat((3, 4.4, 6.7), (5.4, 6.7, 7), WARM, sides=("north",), mirror=True)
    h.slat((2.7, 4.1, 6.8), (5.7, 7, 7), gold[1], sides=("north",), mirror=True)
    # the mirror of the stern with its windows
    for y0, y1, w0, back in ((-1.4, 4.4, 6, 18.4), (4.4, 8.2, 7.5, 19.6), (8.2, 14.4, 7.2, 20.2)):
        h.slat((-w0, y0, back - .5), (w0, y1, back + .3), wood[1 if y0 < 4 else 2], sides=("south", "north", "up", "west", "east") if y0 > 8 else ("south",))
    for y, w, back in ((4.2, 8, 19.6), (8.4, 7.8, 20.4), (14.2, 7.4, 20.5)):
        h.slat((-w, y - .4, back - .3), (w, y + .4, back + .9), gold[2], sides=("south", "up", "down", "west", "east"))
    for y, xs in ((6.3, (-4.8, -1.6, 1.6, 4.8)), (11.2, (-4, 0, 4))):
        for x in xs:
            h.slat((x - 1.2, y - 1.4, 19), (x + 1.2, y + 1.4, 20.75), gold[1], sides=("south",))
            h.slat((x - .85, y - 1.05, 19), (x + .85, y + 1.05, 20.8), WARM, sides=("south",))
    h.slat((-4.6, 14.6, 20.2), (4.6, 16, 21), wood[3])
    h.slat((-2.4, 15.8, 20.1), (2.4, 17.2, 21.1), gold[2])
    walls = ("west", "east", "north", "south")
    y, z = 15, 21  # the two lanterns
    h.slat((5.8, y, z - .4), (6.6, y + 1.6, z + .4), IRON_DARK, sides=walls, mirror=True)
    h.slat((5.2, y + 1.6, z - 1), (7.2, y + 4.2, z + 1), WARM, sides=walls + ("down",), mirror=True)
    h.slat((4.9, y + 4.2, z - 1.3), (7.5, y + 4.8, z + 1.3), gold[2], mirror=True)
    h.slat((5.6, y + 4.8, z - .6), (6.8, y + 5.6, z + .6), gold[1], sides=walls + ("up",), mirror=True)
    # the guns
    for z in (-8.4, -4, .4, 4.8):
        x = at(across(lines, 3.6), z)
        h.slat((x - .3, 2.8, z - 1.2), (x + .15, 5, z + 1.2), INK, sides=("east", "north", "south"), mirror=True)
        h.bar((x - .5, 3.8, z), (10.3, 3.8, z), 1.1, 1.1, IRON_DARK, sides=("up", "down", "north", "south"), mirror=True)
        h.slat((9.6, 3.1, z - .7), (10.4, 4.5, z + .7), {"": IRON, "east": INK}, sides=("east", "up", "down", "north", "south"), mirror=True)
        h.slat((x, 4.9, z - 1.2), (x + 1.7, 5.3, z + 1.2), "#b3262e", (0, 0, 32), ("up", "down", "east"), mirror=True)
    for z in (10.2, 15.6):  # windows in the sides of the castle
        x = at([(r[0][2], r[0][0]) for r in low], z)
        h.slat((x - .5, 8.3, z - 1.5), (x + .02, 10.9, z + 1.5), gold[1], sides=("east",), mirror=True)
        h.slat((x - .5, 8.7, z - 1.1), (x + .1, 10.5, z + 1.1), WARM, sides=("east",), mirror=True)
    h.slat((-.4, -2.6, 19.4), (.4, 4, 22.4), wood[0], (-6, 0, 0), ("west", "east", "south", "down"))  # the rudder
    # the bowsprit and the mermaid under it
    h.bar((0, 8.6, -14), (0, 13.6, -23.2), 1.2, 1.2, DARK[2])
    h.slat((-.8, 12.9, -23.6), (.8, 14.3, -22.2), gold[2], (28, 0, 0))
    sea = ("#1c7f74", "#25a08f", "#2fb8a2")
    path(h, [(0, -.2, -15.3), (0, 2.2, -17.2), (0, 4.4, -18.4), (0, 6.2, -19)], (1, 2.2), (.9, 1.9), lambda i: sea[i])
    h.slat((.1, -1.6, -16.4), (2, -.8, -14.8), sea[2], (0, 0, -30), mirror=True)
    h.bar((0, 6, -19), (0, 8.7, -20.2), 1.9, 1.5, gold[2])
    h.slat((-1, 8.7, -21.8), (1, 10.8, -19.8), "#f2c79c", (8, 0, 0))
    h.slat((.3, 9.6, -21.95), (.7, 10.1, -21.7), INK, (8, 0, 0), ("north",), mirror=True)
    h.slat((-1.25, 10.3, -21.7), (1.25, 11.3, -19.3), "#c4452c", (8, 0, 0))
    h.slat((-1.2, 6.6, -19.6), (1.2, 10.9, -18.7), "#a93824", (-16, 0, 0), ("west", "east", "down", "south"))
    h.bar((1, 8.2, -19.8), (2.7, 6.6, -17), .6, .6, "#f2c79c", sides=("west", "east", "up", "down"), mirror=True)
    # the wheel, a chest full of gold, barrels
    h.bar((2.4, 8, 9.4), (2.4, 10, 9.4), .7, .7, DARK[2])
    disc(h, (2.4, 10.6, 9.9), 1.7, .4, gold[1], 2, ("north", "south"), rim=gold[0])
    h.slat((-2, 10.4, 17.2), (2, 12.4, 19.4), DARK[3], sides=("north", "west", "east", "up"))
    h.slat((-1.7, 12.2, 17.5), (1.7, 13, 19), GOLD_LIGHT, sides=("north", "up", "west", "east"))
    h.slat((-2, 12.4, 19.2), (2, 14.4, 19.8), DARK[2], (-20, 0, 0))
    h.slat((-2.1, 11.6, 17), (2.1, 12.1, 17.3), GOLD, sides=("north",))
    for z in (-9, 2):  # ropes from the rails to the masts
        for dz in (1.4, 4.4):
            h.bar((8.4, 7.2, z + dz), (.9, 30 if z < 0 else 34, z + .6), .28, .28, ROPE_DARK, mirror=True)
    for name, z, course, upper in (("fok", -9, 10.4, 7), ("grot", 2, 11.4, 8)):
        m = s.part(name, (0, 24, z), "SAIL")
        up = 1.5 if z < 0 else 3.4
        pole(m, (0, 3, z), (0, 39 + up * 1.6, z), .85, DARK[2], ("up",))
        for y, half in ((28.6 + up, course + .8), (38 + up * 1.4, upper + .8)):
            m.bar((-half, y, z - 1.2), (half, y, z - 1.2), 1, 1, DARK[3], 45)
        cloth(m, [(28.4 + up, z - 1.5), (26.2 + up, z - 3.4), (16.2 + up, z - 3.4), (14.9 + up, z - 2.5)], course, 5, sail)
        cloth(m, [(37.6 + up * 1.4, z - 1.4), (35 + up * 1.4, z - 3.2), (30.4 + up, z - 2.6)], upper, 3, sail)
        skull(m, (0, 22 + up, z - 3.4), .8)
    m.slat((-2, 34.6, 0), (2, 37.4, 4), wood[2])  # the crow's nest
    flag = s.part("flaga", (0, 44, 2), "FLAG")
    flag.bar((0, 44, 2), (0, 51, 2), .5, .5, gold[1])
    flag.slat((-.12, 45.4, 2.2), (.12, 50.4, 9.6), sail[1], sides=("west", "east", "up", "south", "down"))
    flanks = ("west", "east")
    for turn in (35, -35):
        flag.slat((-.18, 46.6, 3.2), (.18, 47.2, 8.6), BONE, (turn, 0, 0), flanks)
    flag.slat((-.22, 47.3, 4.6), (.22, 49.6, 7.2), BONE, sides=flanks)
    flag.slat((-.22, 46.4, 5.1), (.22, 47.4, 6.7), BONE, sides=flanks)
    for z in (5, 6.1):
        flag.slat((-.26, 47.8, z), (.26, 48.6, z + .7), INK, sides=flanks)
    s.seats = [(2.6, 9.4, 13.4), (-3.4, 9.4, 13.4), (5, 5, 2), (-5, 5, 2), (5, 5, -7), (-5, 5, -7)]
    outfit(s, naped=(3.6, .8, 20.4), ladownia=(0, 3, -2.6), latarnia=(-6.4, 8, 9), echosonda=(5.6, 8, 9.4), wyciagarka=(0, 3, -12))
    return s


# ---------------------------------------------------------------- the submarine

def podwodna():
    """A yellow submarine with a round window for a nose. Its riders sit in the hatch and on the deck, so they can fish."""
    s = Ship("podwodna", 8.5 / 46, 45, 16.4)
    s.coats = ["#ffc22e", "#e4512f"]
    h = s.part("kadlub", (0, 9, 0))
    tint = coat(0, .66, .74, .82, .9, .95, 1, 1, .97)
    red = coat(1, .75, .88, 1)
    heart, brass = 1.2, (GOLD_DARK, GOLD, GOLD_LIGHT)
    lines = []
    for z, r in ((-21.6, .62), (-19.6, .79), (-16, .93), (-11, 1), (-9.6, 1.01), (3, 1.01), (7.6, 1), (9, .98), (13.6, .82), (17.6, .58), (21, .3)):
        lines.append([(8 * r * math.cos(math.radians(a)), heart + (1 - r) * 1.2 + 6.8 * r * math.sin(math.radians(a)), z)
                      for a in (-90, -67.5, -45, -22.5, 0, 22.5, 45, 67.5, 90)])
    skin(h, lines, lambda i, j: red[min(2, j // 2)] if i in (3, 6) else tint[j], .6, 0, 9)
    # the big round window in the bow and the two lamps beside it, which look like a face
    disc(h, (0, heart + .4, -21.6), 5.3, 1.2, brass[1], 2, ("north",), rim=brass[0])
    disc(h, (0, heart + .4, -21.75), 4.2, 1.2, lit("#ffe39a"), 2, ("north",))
    h.slat((-4.2, heart, -22.42), (4.2, heart + .8, -22), brass[1], sides=("north", "up", "down"))
    h.slat((-.4, heart - 3.8, -22.4), (.4, heart + 4.6, -22), brass[1], sides=("north", "west", "east"))
    pole(h, (5.4, 5.4, -19.4), (5.4, 5.4, -16), 1.35, IRON, mirror=True)
    disc(h, (5.4, 5.4, -19.5), 1.6, .8, lit("#fff6cf"), 2, ("north",), rim=brass[1], mirror=True)
    for z in (-5.4, .6, 6):  # the portholes
        r = 8 if z < 5 else 7.9
        x, y = r * math.cos(math.radians(22.5)), heart + 6.8 * math.sin(math.radians(22.5))
        disc(h, (x - .2, y, z), 2.35, .9, brass[1], 0, ("east",), rim=brass[0], mirror=True, lean=(0, 0, 20))
        disc(h, (x - .1, y + .04, z), 1.65, .9, WARM, 0, ("east",), mirror=True, lean=(0, 0, 20))
    # the deck
    h.slat((-4.4, 7.2, -17), (4.4, 8.2, 16.4), DARK[2], sides=("west", "east", "north", "south", "down"))
    for i, x in enumerate((-4.4, -2.2, 0, 2.2)):
        for a, b in ((-17, -5.4), (5.4, 16.4)):
            h.slat((x, 7.3, a), (x + 2.2, 8.26, b), OAK[(i * 2 + (a > 0)) % 4], sides=("up",))
    for a, b in ((-16.4, -6), (7, 15.8)):
        for z in (a, b):
            h.bar((4.1, 7.9, z), (4.1, 10.9, z), .5, .5, brass[0], sides=("west", "east", "north", "south"), mirror=True)
        h.bar((4.1, 10.9, a), (4.1, 10.9, b), .6, .6, brass[2], over=.3, mirror=True)
    for z in (-11, 14.4):
        h.slat((-1.9, 8, z - 1.6), (1.9, 9, z + 1.8), red[2], sides=smooth.SIDES[:2] + smooth.SIDES[3:])
    # the tower with the open hatch
    wall = [[(x, 7, z), (x * .9, 13.4, z * .92 + .2)] for x, z in ((1.9, -5.6), (4.2, -3.2), (4.4, 2.8), (2.1, 5.4))]
    skin(h, wall, lambda i, j: tint[(5, 6, 4)[i]], .6, 0, 0)
    for (x, _, z), (u, _, w), side in ((*wall[0], "north"), (*wall[-1], "south")):
        h.bar((0, 7, z), (0, 13.4, w), 2 * x, .6, tint[4], sides=("north", "south"))
    edge = [(0, 13.5, wall[0][1][2])] + [w[1] for w in wall] + [(0, 13.5, wall[-1][1][2])]
    path(h, edge, (1.1, 1.1), (.9, .9), red[2], over=.3, mirror=True)
    disc(h, (0, 10.6, -5.6), 1.7, .7, brass[1], 2, ("north",), rim=brass[0])
    disc(h, (0, 10.6, -5.7), 1.15, .7, WARM, 2, ("north",))
    disc(h, (0, 14.6, 8.2), 3.7, .7, tint[5], 1, ("up", "down"), rim=red[1], lean=(-28, 0, 0))
    h.slat((-.9, 14.7, 7.8), (.9, 15.5, 9.4), brass[1], (-28, 0, 0))
    disc(h, (0, 9.7, 0), 3.9, .6, DARK[1], 1, ("up",))
    # the periscope
    pole(h, (-5.2, 6, 3.4), (-5.2, 21, 3.4), .6, IRON_LIGHT)
    h.slat((-6.3, 12, 2.4), (-4, 13, 4.4), brass[1])
    h.slat((-6.2, 20.6, 1.2), (-4.2, 22.8, 4.6), tint[5])
    h.slat((-5.9, 20.9, .8), (-4.5, 22.5, 1.4), lit("#8fe9ff"), sides=("north", "west", "east", "up"))
    h.bar((4.6, 9, 4), (4.6, 24, 5), .3, .3, IRON_DARK)
    h.slat((4.2, 23.8, 4.6), (5, 24.6, 5.4), lit("#ff5a46"))
    # the fins
    for low, high, turn in (((-.45, 4, 14.8), (.45, 12.4, 19.6), -24), ((-.45, -8.6, 15), (.45, -1, 19.8), 20)):
        h.slat(low, high, red[2], (turn, 0, 0))
    h.slat((2, .8, 15.6), (9, 1.7, 20), red[1], (0, -20, 0), mirror=True)
    h.slat((6.8, -1.4, -15), (9.6, -.7, -11.4), red[1], (0, -14, 0), mirror=True)
    p = s.part("sruba", (0, heart + .9, 21.4), "SCREW")
    c = heart + .9
    pole(p, (0, c, 20.4), (0, c, 23), 1.3, brass[1], ("south",))
    for k in range(4):
        x, y = math.cos(k * math.pi / 2), math.sin(k * math.pi / 2)
        low = (2.8 * x - (1.9 if x else 1), c + 2.8 * y - (1.9 if y else 1), 21.4)
        high = (2.8 * x + (1.9 if x else 1), c + 2.8 * y + (1.9 if y else 1), 21.9)
        p.slat(low, high, brass[2], (28 * x, 28 * y, 0))
    s.seats = [(0, 10.9, .6), (0, 9, -11), (0, 9, 14.6)]
    outfit(s, naped=(5, 2, 17.4), ladownia=(-.4, 8, 9), latarnia=(3.2, 8, 7.4), echosonda=(-3, 8, -7), wyciagarka=(-1.9, 8, -15))
    return s


# ---------------------------------------------------------------- the trawler

def trawler():
    """A ship that works: a high bow, the bridge in front and a frame of pipes at the stern with a drum full of net."""
    s = Ship("trawler", 10.5 / 46, 44, 17.8)
    s.coats = ["#2a6db3", "#f59a23", "#e4572e"]
    h = s.part("kadlub", (0, 14, 0))
    blue, pipe, roof = coat(0, .7, .85, 1), coat(1, .72, .88, 1), coat(2, .8, 1)
    red, deck = ("#7c2a24", "#93342b"), 2.8
    shape = [(.6, -4.6), (5.8, -3.5), (8.1, .4), (8.7, 3.2), (8.8, 5.8)]
    stem = [(-3.4, 14.5), (-1.4, 17.4), (2, 19.4), (7.2, 21.3), (12.6, 22.7)]
    lines = []
    for f in (1, .95, .85, .7, .5, .27):
        bend = f ** 2.6
        lines.append([(x * (1 - bend) ** .7 + .3, y + (high - y) * bend, -4 - f * (far - 4)) for (x, y), (high, far) in zip(shape, stem)])
    for g in (0, .55, 1):
        lines.append([(x * (1 - (.4, .2, .11, .08, .08)[j] * g ** 2), y + (3, 1.8, 0, -.2, -.3)[j] * g ** 2, -4 + g * 25)
                      for j, (x, y) in enumerate(shape)])
    skin(h, lines, lambda i, j: (red[0], red[1], blue[2], blue[2])[j], .7, 0, 2)
    path(h, [rib[2] for rib in lines], (.7, .7), (1.2, 1.2), WHITE, RAIL, .12, True)
    rail = [rib[-1] for rib in lines]
    path(h, rail, (1.2, 1.2), (.8, .8), WHITE, RAIL, .2, True)
    path(h, [(0, -1.6, 20.6), (0, -4.8, 6), (0, -4.8, -6), (0, -3.7, -14.8), (0, 1, -19.2), (0, 7.6, -21.6), (0, 13, -22.8)],
         (1.2, 1.4), (1.2, 1.3), blue[0], ("west", "east", "down", "north", "up"))
    h.slat((-7.4, -1.4, 20.7), (7.4, .8, 21.2), red[1], sides=("south",))
    h.slat((-8, .6, 20.7), (8, 5.8, 21.3), blue[2], sides=("south", "north", "up"))
    h.slat((-8.4, 5.2, 20.5), (8.4, 6, 21.7), WHITE)
    floor(h, across(lines, deck), deck, (-8.6, -4.5, 0, 4, 6.4, 8.8, 11.2, 13.6, 16, 18.4, 20.8), PINE, spare=.1)
    floor(h, across(lines, 6.8), 6.8, (-20.6, -19, -17, -15, -12.8, -10.6, -8.4), PINE, spare=0)
    for i, (p, q) in enumerate(zip(rail[:3], rail[1:4])):  # a cover over the tip of the bow
        h.bar((0, p[1] - .1, p[2]), (0, q[1] - .1, q[2]), p[0] + q[0] - .5, .5, PINE[i], sides=("up", "south") if i == 2 else ("up",), over=.1)
    h.slat((-8.6, deck, -8.9), (8.6, 6.8, -8.5), blue[0], sides=("south",))
    # the house, white with warm windows
    h.slat((-5.8, 2.6, -8.6), (5.8, 9.6, 4.4), WHITE, sides=("west", "east", "north", "south"))
    h.slat((-6.3, 9.3, -9), (6.3, 9.9, 4.8), "#d9d4c4", sides=smooth.SIDES)
    h.slat((-5.9, 2.7, -8.7), (5.9, 4, 4.5), blue[1], sides=("west", "east", "south"))
    for z in (-5.6, -1.6):
        disc(h, (5.7, 7, z), 1.45, .8, GOLD, 0, ("east",), rim=GOLD_DARK, mirror=True, below=False)
        disc(h, (5.75, 7, z), .95, .8, WARM, 0, ("east",), mirror=True)
    disc(h, (5.8, 6.6, 2.4), 1.7, .7, "#f3603a", 0, ("east",), rim=WHITE, mirror=True, below=False)
    disc(h, (5.85, 6.6, 2.4), .8, .7, WHITE, 0, ("east",), mirror=True)
    h.slat((-1.3, 2.8, 4.3), (1.3, 8.4, 4.7), "#2b5a8c", sides=("south", "west", "east"))
    h.slat((-.7, 6, 4.4), (.7, 7.6, 4.8), WARM, sides=("south",))
    # the bridge: one looks through its windows, because the captain sits inside
    h.slat((-5.4, 9.9, -8.4), (5.4, 12.2, -8), WHITE, sides=("north", "south", "up"))
    h.slat((5, 9.9, -8.4), (5.4, 12.2, 1), WHITE, sides=("east", "west", "up"), mirror=True)
    h.slat((-5.4, 9.9, .8), (5.4, 17.4, 1.2), WHITE, sides=("north", "south", "west", "east"))
    h.slat((-5.4, 11.5, -8.5), (5.4, 12.1, -7.9), blue[2], sides=("north",))
    h.bar((5.1, 12, -8.2), (5.1, 17.4, -9.6), .7, .7, WHITE, sides=("west", "east", "north", "south"), mirror=True)
    h.slat((4.85, 12.2, -4), (5.4, 17.4, -3.2), WHITE, sides=("west", "east", "north", "south"), mirror=True)
    for a, b in ((-8.6, -4), (-3.2, .9)):
        h.slat((5.1, 12.2, a), (5.2, 17.4, b), lit("#ffd98a70"), sides=("west", "east"), mirror=True)
    h.slat((-3, 13, 1), (3, 16, 1.3), WARM, sides=("south",))
    h.slat((-6.3, 17.3, -10.6), (6.3, 18.1, 2.2), roof[1])
    h.slat((-5.2, 18, -9.4), (5.2, 18.6, 1.2), roof[0], sides=("up", "north", "west", "east", "south"))
    h.slat((-1.4, 12.2, -8), (1.4, 13, -6.8), DARK[2], sides=("up", "south", "west", "east"))
    h.slat((-3.8, 16.6, -10.9), (-2.4, 17.9, -10.3), lit("#fff6cf"), sides=("north", "west", "east", "down", "up"), mirror=True)
    # the funnel and the mast
    pole(h, (0, 9.6, 3), (0, 20, 4.2), 2.1, blue[2])
    pole(h, (0, 16.4, 3.8), (0, 18.6, 4.05), 2.25, pipe[2])
    pole(h, (0, 19.6, 4.16), (0, 21, 4.3), 2.3, "#22262e", ("up",))
    s.places["smoke"] = (0, 21.5, 4.4)
    pole(h, (-3.2, 18.4, -1), (-3.2, 30, -1), .5, IRON_LIGHT)
    h.bar((-6, 26, -1), (-.4, 26, -1), .5, .5, IRON_LIGHT)
    h.slat((-6.4, 26.2, -1.4), (-5.6, 27.2, -.6), lit("#ff5a46"))
    h.slat((-.8, 26.2, -1.4), (0, 27.2, -.6), lit("#59f7a1"))
    h.slat((-3.7, 30, -1.5), (-2.7, 31.2, -.5), lit("#fff6cf"))
    h.slat((.8, 18.5, -5.4), (3.2, 20.4, -3), WHITE)
    # the bow: an anchor on both sides, a pipe rail and rust where the water runs off
    x, z = 5.6, -16.4
    h.bar((x + 1.2, 7.8, z), (x + .5, 5, z + .3), .6, .5, IRON_DARK, mirror=True)
    h.bar((x + .3, 5.4, z - 1.8), (x + 1.6, 5.2, z + 1.6), .6, .8, IRON_DARK, mirror=True)
    pulpit = [(p[0] - .2, p[1] + 2.4, p[2] + .4) for p in rail[:6]]
    path(h, pulpit, (.4, .4), (.4, .4), IRON_LIGHT, over=.1, mirror=True)
    for p, q in zip(rail[1:6:2], pulpit[1::2]):
        h.bar(p, q, .4, .4, IRON_LIGHT, sides=("west", "east", "north", "south"), mirror=True)
    side = [(p[2], p[0]) for p in (rib[3] for rib in lines)]
    for z, low in ((-9.6, 1.6), (-1, 2), (7.6, 1.4), (15.4, 1.8)):
        x = at(side, z)
        h.slat((x - .5, low, z), (x + .12, 5.2, z + .7), "#a0592c", sides=("east",), mirror=True)
        h.slat((x - .5, low + 1.6, z + .7), (x + .1, 5.2, z + 1.3), "#8a4a26", sides=("east",), mirror=True)
    # the gear for the net
    path(h, [(7, 3, 12.6), (7, 13, 15), (6.4, 20, 18)], (1.1, 1.1), (1.1, 1.1), lambda i: pipe[1 + i], over=.4, mirror=True)
    h.bar((7, 3, 20.4), (6.5, 19.4, 18.2), 1, 1, pipe[1], mirror=True)
    h.bar((-7.4, 20.2, 18.2), (7.4, 20.2, 18.2), 1.4, 1.4, pipe[2])
    h.bar((-6.8, 13.4, 15.2), (6.8, 13.4, 15.2), .8, .8, pipe[1])
    h.slat((3.9, 17, 17.6), (5.3, 19.4, 18.8), IRON_DARK, mirror=True)
    net = ("#1f7a55", "#2c9a6b", "#3fbf86")
    disc(h, (0, 7.6, 15.4), 3.5, 10, net[1], 0, (), rim=net[0])
    for x in (-3.2, 0, 3.2):  # layers of net on the drum
        disc(h, (x, 7.6, 15.4), 3.8, 1.5, net[2], 0, ("west", "east"), rim=net[1])
    disc(h, (5.4, 7.6, 15.4), 4.5, .7, pipe[2], 0, ("east", "west"), rim=pipe[0], mirror=True)
    h.slat((5.2, 7, 14.8), (7.2, 8.2, 16), IRON, sides=("east", "up", "north", "south", "down"), mirror=True)
    sheets = [((11, 16.2, 4.6), (19.6, 17.9, 4.6)), ((19.8, 19.1, 4.6), (9, 21.9, 4)), ((9, 21.9, 4), (.6, 23.2, 2.8))]
    for (y0, z0, w0), (y1, z1, w1) in sheets:
        wide = (w0 + w1) / 2
        h.bar((0, y0, z0), (0, y1, z1), wide * 2, .1, net[1] + "78", sides=("north", "south"))
        for k in range(-2, 3):
            h.bar((w0 * k / 2, y0, z0), (w1 * k / 2, y1, z1), .35, .35, net[k % 2 + 1], sides=("north", "south") + ("west", "east") * (abs(k) > 1))
        for k in range(3):
            t = (k + .5) / 3
            y, z, w = y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, w0 + (w1 - w0) * t
            h.bar((-w, y, z), (w, y, z), .3, .3, net[2 - k % 2], sides=("north", "south"))
    for y, z, w in ((9, 22.1, 4.2), (1, 23, 2.9)):
        for x in (-w, 0, w):
            h.slat((x - .8, y - .8, z - .8), (x + .8, y + .8, z + .7), "#ff7a2f", (45, 0, 0))
    # crates with fish and ice, buoys on the rail
    for x, z, turn, box, fish in ((-5.2, 5.4, 4, "#3f86c6", "#f56a8f"), (5, 9.6, -5, "#e9e4d4", "#45c9f2"), (-5.2, 10.4, 8, "#d8402f", "#ffb52e")):
        h.slat((x - 2, deck, z - 1.5), (x + 2, deck + 2, z + 1.5), box, (0, turn, 0), smooth.SIDES[:2] + smooth.SIDES[3:])
        h.slat((x - 1.6, deck + 1.9, z - 1.1), (x + 1.6, deck + 2.15, z + 1.1), "#dff6ff", (0, turn, 0), ("up",))
        h.slat((x - 1.2, deck + 2, z - .5), (x + 1.2, deck + 2.7, z + .4), fish, (0, turn + 25, 0), smooth.SIDES[:2] + smooth.SIDES[3:])
    for z in (6.6, 10.4):
        h.bar((9.2, 5.8, z), (9.4, 4, z), .3, .3, ROPE, sides=("east", "south"), mirror=True)
        h.slat((8.7, 1.6, z - 1), (10.1, 4.2, z + 1), "#ff7a2f", mirror=True)
        h.slat((8.65, 2.6, z - 1.05), (10.15, 3.3, z + 1.05), WHITE, sides=("east", "north", "south"), mirror=True)
    r = s.part("radar", (2, 21, -4.2), "RADAR")
    r.bar((2, 20.2, -4.2), (2, 21.4, -4.2), .8, .8, IRON)
    r.slat((-1.6, 21.2, -4.7), (5.6, 22.4, -3.7), WHITE)
    r.slat((-1.65, 21.6, -4.75), (5.65, 22, -4.5), roof[1], sides=("north", "west", "east"))
    s.seats = [(0, 10.9, -3.6), (5, 5, 6.6), (-5, 5, 7.8)]
    outfit(s, naped=(5.8, 4, 21.4), ladownia=(0, deck, 8), latarnia=(3.6, 9.9, 3.2), echosonda=(3.4, 9.9, -6), wyciagarka=(0, 6.8, -14))
    return s


SHIPS = (smocza, trawler, podwodna, piracki)
