"""Wielkie Łowisko: what several boats are built of, all out of slats (lowisko_smooth.py): smooth hulls, decks of planks, sails full
of wind, round things. Only what a player can see gets a face: inner ends and undersides are left out.

Everything is counted in the cubes of the boat: the bow looks to -z, y is 0 at the water, and the middle is x = 0.
"""
import math

import lowisko_smooth as smooth

AROUND = ("north", "south", "east", "west")
OPEN = AROUND + ("up",)  # a box that stands on something


def lines(stations, levels):
    """The lines of a hull as points [station][level], for one side of it.

    stations, from the bow to the stern: (z, half of the width, height of the rail, depth of the keel);
    levels, from below: (height, width, lean): the height is a part of the rail's, or below the water a negative part of the
    keel's; the width a part of the station's; lean says how far the bow and half as much the next station go forward there.
    """
    out = []
    for i, (z, half, top, keel) in enumerate(stations):
        lean = 1 if i == 0 else .5 if i == 1 else 0
        out.append([(half * wide, top * high if high >= 0 else keel * high, z - lean * ahead) for high, wide, ahead in levels])
    return out


def skin(part, grid, colour, inner=1, thick=.7, rows=None, first=0):
    """The planks between the lines. colour(row, station) or one tone for each row; inner: so many rows from above are seen
    from the deck as well, in the tone after the last one if there is one."""
    count = len(grid[0]) - 1
    for i in range(first, len(grid) - 1):
        for j in rows or range(count):
            a, b = grid[i], grid[i + 1]
            tone = colour(j, i) if callable(colour) else colour[j]
            back = colour[count] if not callable(colour) and len(colour) > count else tone
            plank = smooth.board(a[j], a[j + 1], b[j], b[j + 1], thick, {"east": tone, "": back}, (1, 0, 0),
                                 sides=("east", "west") if j >= count - inner else ("east",))
            plank.low, plank.high = (plank.low[0], plank.low[1] - .04, plank.low[2] - .2), (plank.high[0], plank.high[1] + .04, plank.high[2] + .2)
            part.lay(plank, True)


def strake(part, grid, level, wide, thick, colour, lift=0, out=0, sides=("up", "east", "west"), first=0):
    """A rail or a stripe along one line of the hull."""
    line = [(row[level][0] + out, row[level][1] + lift, row[level][2]) for row in grid[first:]]
    for a, b in zip(line, line[1:]):
        part.bar(a, b, wide, thick, colour, over=.12, sides=sides, mirror=True)


def stem(part, grid, wide, thick, colour, over=.2):
    """The post at the very bow."""
    for a, b in zip(grid[0], grid[0][1:]):
        part.bar((0, *a[1:]), (0, *b[1:]), wide, thick, colour, over=over, sides=OPEN)


def transom(part, grid, colour, out=.4, post=None):
    """The flat end of the hull, a board for every row, and posts at its corners."""
    last = grid[-1]
    for j, (a, b) in enumerate(zip(last, last[1:])):
        half = (a[0] + b[0]) / 2
        part.slat((-half, a[1], a[2] - .3), (half, b[1], a[2] + out), colour[j], sides=("south", "north", "up"))
        if post and b[1] > .5:
            part.bar(a, b, .9, 1, post, over=.1, sides=("south", "east"), mirror=True)


def beam(grid, z, y):
    """Half of the inner width of a hull at a place along it and a height."""
    def at(row):
        for a, b in zip(row, row[1:]):
            if a[1] <= y <= b[1]:
                return a[0] + (b[0] - a[0]) * (y - a[1]) / max(.01, b[1] - a[1])
        return row[-1][0] if y > row[-1][1] else row[0][0]
    for a, b in zip(grid, grid[1:]):
        if a[-1][2] <= z <= b[-1][2]:
            t = (z - a[-1][2]) / (b[-1][2] - a[-1][2])
            return at(a) * (1 - t) + at(b) * t
    return at(grid[0] if z < 0 else grid[-1])


def deck(part, grid, y, low, high, shades, edge, wide=2, inset=.35, edging=1.6):
    """A floor of long planks from z = low to high, with a board along both sides that follows the hull."""
    reach = lambda z: beam(grid, z, y) - inset
    steps = [low] + [row[-1][2] for row in grid if low + .5 < row[-1][2] < high - .5] + [high]
    most = max(reach(z) for z in steps)
    x, k = 0, 0
    while x < most - .4:
        def fits(z):
            return reach(z) >= x + wide * .8
        spots = [low + (high - low) * i / 60 for i in range(61)]
        inside = [z for z in spots if fits(z)]
        if inside:
            tone = shades[k % len(shades)]
            for side in ((-wide / 2, wide / 2),) if k == 0 else ((x, x + wide), (-x - wide, -x)):
                part.slat((side[0], y - .4, min(inside)), (side[1], y, max(inside)), tone, sides=("up",))
        x, k = x + (wide / 2 if k == 0 else wide), k + 1
    for a, b in zip(steps, steps[1:]):
        broad = max(edging, abs(reach(b) - reach(a)) * .9)
        way = math.atan2(reach(b) - reach(a), b - a)
        side = broad / 2 * math.cos(way), broad / 2 * math.sin(way)
        part.bar((reach(a) - side[0], y - .15, a + side[1]), (reach(b) - side[0], y - .15, b + side[1]), broad, .4, edge, sides=("up",), over=.1, mirror=True)


def cloth(part, across, up, belly, z, colour, rows=3, cols=3, back=None, holes=()):
    """A square sail full of wind, on both sides. across(t): (left, right) at the height t from 0 below to 1 above; up: (low,
    high); belly: how far the wind blows it forward. colour: one, or for (row, column). Returns the place of its front for
    marks on it: spot(x, y)."""
    def edges(n):  # the middle is broad and flat, that is where the mark is
        return [0, .26, .74, 1] if n == 3 else [i / n for i in range(n + 1)]
    def point(s, t):
        left, right = across(t)
        # The two bends are added, so that every piece is flat and its edges meet those of its neighbours.
        bow = .55 * math.sin(math.pi * (.06 + .9 * t)) + .45 * math.sin(math.pi * s)
        return left + (right - left) * s, up[0] + (up[1] - up[0]) * t, z - belly * bow
    s, t = edges(cols), edges(rows)
    for r in range(rows):
        for c in range(cols):
            if (r, c) in holes:
                continue
            tone = colour(r, c) if callable(colour) else colour
            tile = smooth.board(point(s[c], t[r]), point(s[c], t[r + 1]), point(s[c + 1], t[r]), point(s[c + 1], t[r + 1]), .3,
                                tone if back is None else {"east": tone, "": back}, (0, 0, -1), sides=("east", "west"))
            tile.low, tile.high = (tile.low[0], tile.low[1] - .06, tile.low[2] - .06), (tile.high[0], tile.high[1] + .06, tile.high[2] + .06)
            part.lay(tile)
    return lambda x, y: (x, y, point((x - across((y - up[0]) / (up[1] - up[0]))[0]) / (across(.5)[1] - across(.5)[0]), (y - up[0]) / (up[1] - up[0]))[2])


def rod(part, axis, middle, low, high, radius, colour, cap=None, ends=("up",), edges=8, mirror=False):
    """A round thing along an axis (0 x, 1 y, 2 z) with eight or four sides; cap: the colour of its ends, ends: which are seen."""
    names = (("west", "east"), ("down", "up"), ("north", "south"))
    a, b = [i for i in range(3) if i != axis]
    flat = radius * math.tan(math.pi / edges) if edges > 4 else radius
    for k in range(edges // 2 if edges > 4 else 1):
        lo, hi = [0, 0, 0], [0, 0, 0]
        lo[axis], hi[axis] = low, high
        lo[a], hi[a] = middle[0] - radius, middle[0] + radius
        lo[b], hi[b] = middle[1] - flat, middle[1] + flat
        turn = [0, 0, 0]
        turn[axis] = k * 360 / edges
        sides = names[a] if edges > 4 else names[a] + names[b]
        part.slat(lo, hi, {side: colour[k % len(colour)] if isinstance(colour, (list, tuple)) else colour for side in sides}
                  | {"": cap or (colour[-1] if isinstance(colour, (list, tuple)) else colour)}, tuple(turn), tuple(sides) + tuple(ends if cap or edges == 4 else ()), mirror=mirror)


def mast(part, x, z, low, high, thick, colour, thin=.65):
    """A mast that gets thinner in the middle of its height."""
    half = low + (high - low) * .55
    part.slat((x - thick / 2, low, z - thick / 2), (x + thick / 2, half, z + thick / 2), colour, sides=OPEN)
    thick *= thin
    part.slat((x - thick / 2, half, z - thick / 2), (x + thick / 2, high, z + thick / 2), colour, sides=OPEN)


def window(part, axis, at, low, high, glass, frame, out=.12, rim=.35):
    """A pane in a frame on a wall that looks along an axis (0: both sides of the boat, 2: to the bow, -2: to the stern); at: the
    place of the wall; low, high: the corners of the pane in the two other directions."""
    if axis == 0:
        for grow, tone, step in ((rim, frame, out), (0, glass, out * 2)):
            part.slat((at - .2, low[0] - grow, low[1] - grow), (at + step, high[0] + grow, high[1] + grow), tone, sides=("east",), mirror=True)
    else:
        way, side = (-1, "north") if axis > 0 else (1, "south")
        for grow, tone, step in ((rim, frame, out), (0, glass, out * 2)):
            part.slat((low[0] - grow, low[1] - grow, at - .2 * way), (high[0] + grow, high[1] + grow, at + step * way), tone, sides=(side,))


def ring(part, axis, middle, low, high, radius, wide, colour, sides=None, edges=8):
    """A thin ring around an axis: a steering wheel, a life belt. radius: to the middle of its rim."""
    names = (("west", "east"), ("down", "up"), ("north", "south"))
    a, b = [i for i in range(3) if i != axis]
    half = (radius + wide / 2) * math.tan(math.pi / edges)
    for k in range(edges):
        lo, hi, about, turn = [0, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0, 0]
        lo[axis], hi[axis], about[axis] = low, high, (low + high) / 2
        lo[a], hi[a], about[a] = middle[0] - half, middle[0] + half, middle[0]
        lo[b], hi[b], about[b] = middle[1] + radius - wide / 2, middle[1] + radius + wide / 2, middle[1]
        turn[axis] = k * 360 / edges
        part.slat(lo, hi, colour, tuple(turn), sides or names[axis] + names[b], tuple(about))


def wing(part, tack, clew, head, bands, x=0, hem=2.8, most=4):
    """A sail with three corners along the middle of the boat, given as (y, z): tack and clew are the lower ones in front and
    behind. bands: (up to which height, colour). Rows of straight cloth, and along each slanted edge a hem that hides their steps."""
    def edge(corner, y):
        return corner[1] + (head[1] - corner[1]) * (y - corner[0]) / (head[0] - corner[0])
    low = tack[0]
    for k, (high, tone) in enumerate(bands):
        rows = max(1, math.ceil((high - low) / most))
        for r in range(rows):
            a, b = low + (high - low) * r / rows, low + (high - low) * (r + 1) / rows
            front, behind = max(edge(tack, a), edge(tack, b)), min(edge(clew, a), edge(clew, b))
            if behind - front > .2:
                part.slat((x - .22, a, front), (x + .22, b, behind), tone, sides=("east", "west"))
        for corner, inside in ((tack, 1), (clew, -1)):
            lean = abs(head[1] - corner[1]) / (head[0] - corner[0])
            if lean < .05:
                continue
            a = low + (lean * hem * .7 if low == tack[0] else -lean * hem)
            b = high - (hem / lean * .8 if high == head[0] else 0)
            size = math.hypot(1, lean)
            shift = inside * hem / 2 / size, -lean * hem / 2 / size  # half of the hem lies inside of the edge
            part.bar((x, a + shift[1], edge(corner, a) + shift[0]), (x, b + shift[1], edge(corner, b) + shift[0]), .4 - k * .02, hem, tone,
                     sides=("east", "west"))
        low = high
