"""Wielkie Łowisko: smooth shapes for the animals of the fiord, the volcano and the sunken city.

The tools have the names and the arguments of the ones in lowisko.py, lowisko_fish.py and lowisko_fish_kit.py, but what they
make is flat planks at any angle (lowisko_smooth.py) instead of stairs of cubes: a body is a row of rings with eight to
twelve flat sides, a fin a handful of strips. That looks smoother and is much lighter to draw.

A smooth body still remembers which cubes it would have had. Nobody sees them, but the other tools can ask where its skin,
its back or its belly is, and what lies inside of it is not drawn. At the end soft() clears them away.
"""
import itertools
import math

import lowisko
import lowisko_fish as first
import lowisko_fish_kit as kit
import lowisko_smooth as smooth
from lowisko import EYE, SHINE, bump
from lowisko_giants import FIN, PLATE, STICK, apart, between, close, curve, plank

HOLLOW, GLASS = "hollow", "glass"  # cubes that are only remembered: inside a body, and inside one that can be looked through


def name(f, part):
    return "ogon" if part is f.tail else "cialo"


def add(f, part, a, b, wide, thick, normal, colour, faces, mirror=False, skin=False):
    """A plank from a to b, see lowisko_giants.plank."""
    slat = plank(a, b, wide, thick, normal, colour, faces)
    found = [slat, slat.mirrored()] if mirror else [slat]
    f.slats[name(f, part)] += found
    if faces is PLATE:  # it lies on the skin, nobody sees its back
        f.lying |= {id(slat) for slat in found}
    if skin:
        f.skins += [(name(f, part), slat, a, b, wide, normal) for slat in found]


def remember(f, sculpt, colour, part, keep=False):
    """Lets one of the old tools put its cubes, but keeps only where they are."""
    part = f.body if part is None else part
    ghost = GLASS if "~" in colour else HOLLOW
    fresh = lowisko.Fish(f.pivot)
    sculpt(fresh, ghost)
    for p, c in (fresh.body | fresh.tail).items():
        if not (keep and p in part) and not (ghost == GLASS and p in part):
            part[p] = c


def rings(f, frames, colour, part=None, power=2.3, sides=None, caps=(True, True), high=.8, edge=False, slant=True, inner=False):
    """A skin around frames (middle, across, up, half of the width, half of the height, along 0..1). edge: with an edge on
    its back and its belly instead of a flat side; slant: longer planks where the body is slanted, so that there is no hole between
    them; inner: one can see their inner side too."""
    part = f.body if part is None else part
    big = max(max(fr[3], fr[4]) for fr in frames)
    n = sides or (8 if big < 3.2 else 10 if big < 5 else 12)
    turn = 360 / n
    angles = [-90 - (0 if edge else turn / 2) + turn * k for k in range(n + 1)]

    def corner(frame, a):
        middle, across, up, w, h = frame[:5]
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        c, s = math.copysign(abs(c) ** (2 / power), c), math.copysign(abs(s) ** (2 / power), s)
        return tuple(m + p * w * c + q * h * s for m, p, q in zip(middle, across, up)), c, s

    def tone(t, up, side, p):
        return colour(t, up, side, *(math.floor(v) for v in p)) if callable(colour) else colour

    for one, two in zip(frames, frames[1:]):
        way = smooth.less(two[0], one[0])
        middle = between(one[0], two[0], .5)
        for a, b in zip(angles, angles[1:]):
            (p, c1, s1), (q, c2, s2), (r, *_), (s, *_) = corner(one, a), corner(one, b), corner(two, a), corner(two, b)
            start, end = between(p, q, .5), between(r, s, .5)
            across = tuple(v - u + y - x for u, v, x, y in zip(p, q, r, s))
            out = smooth.one(smooth.cross(across, smooth.less(end, start)))
            centre = between(start, end, .5)
            if smooth.dot(out, smooth.less(centre, middle)) < 0:
                out = tuple(-v for v in out)
            tint = tone((one[5] + two[5]) / 2, (s1 + s2) / 2, abs(c1 + c2) / 2, tuple(v - o * .5 for v, o in zip(centre, out)))
            if not tint:
                continue
            wide = max(smooth.long(smooth.less(q, p)), smooth.long(smooth.less(s, r))) + .12
            run = smooth.less(end, start)
            over = .02 + slant * min(.35, abs(smooth.dot(smooth.one(across), run)) / smooth.dot(run, run) * wide / 2 / 1.4)  # a slanted side needs more
            sunk = [tuple(v - o * high / 2 for v, o in zip(e, out)) for e in (between(start, end, -over), between(start, end, 1 + over))]
            add(f, part, *sunk, wide, high, out, tint, ("out", "in") if inner else ("out",), skin=True)
    for frame, other, wanted in ((frames[0], frames[1], caps[0]), (frames[-1], frames[-2], caps[1])):
        if wanted and max(frame[3], frame[4]) > .3:
            middle, across, up, w, h, t = frame
            out = smooth.one(smooth.less(middle, other[0]))
            tint = tone(t, 0, 0, tuple(v - o * .5 for v, o in zip(middle, out)))
            if tint:
                more = 1.1 if other[3] > w * 1.1 and other[4] > h * 1.1 else 1.04  # behind a round end is room for a larger lid
                plate(f, part, middle, out, across, up, w, h, tint, power, more)


def plate(f, part, middle, out, across, up, w, h, colour, power=2.3, more=1.04):
    """A round lid: some squares over each other."""
    corner, big = .5 ** (1 / power), max(w, h)
    rim = lambda x: (1 - x ** power) ** (1 / power)
    shapes = [(corner * more, corner * more)]
    if big > 1.6:
        shapes += [(.97, rim(.95)), (rim(.95), .97)]
    if big > 3:
        shapes += [(.88, rim(.86)), (rim(.86), .88)]
    for i, (x, y) in enumerate(shapes):
        lift = tuple(m + o * (i * .04 - .4) for m, o in zip(middle, out))
        a, b = (tuple(m + u * h * y * k for m, u in zip(lift, up)) for k in (-1, 1))
        add(f, part, a, b, w * x * 2, .8, out, colour, ("out",), skin=True)


def facing(f, y, z, side, part=None):
    """Where a line through (y, z) comes out of the skin on one side of the fish, and the direction out of it there."""
    best = None
    for where, slat, a, b, wide, normal in f.skins:
        if where != name(f, f.body if part is None else part):
            continue
        middle, out = between(a, b, .5), normal
        if slat.about[0] * middle[0] < 0:  # the one that was mirrored
            middle, out = (-middle[0], *middle[1:]), (-out[0], *out[1:])
        if out[0] * side < .12:
            continue
        x = middle[0] - ((y - middle[1]) * out[1] + (z - middle[2]) * out[2]) / out[0]
        way = smooth.less(b, a)
        off = smooth.less((x, y, z), middle)
        if smooth.long(smooth.less(off, tuple(w * smooth.dot(off, way) / smooth.dot(way, way) for w in way))) > wide / 2 + .3:
            continue
        if abs(smooth.dot(off, way)) / smooth.dot(way, way) > .55:
            continue
        if best is None or (x - best[0][0]) * side > 0:
            best = ((x + out[0] * .4, y + out[1] * .4, z + out[2] * .4), out)
    return best


def surface(f, y, z, side, part=None):
    """How far out the skin is there, or the cubes, if there is no smooth body."""
    found = facing(f, y, z, side, part)
    if found:
        return found[0][0]
    cubes = f.body if part is None else part
    xs = [x for (x, b, c) in cubes if b == math.floor(y) and c == math.floor(z) and (x >= 0) == (side > 0)]
    return (max(xs) + 1 if side > 0 else min(xs)) if xs else side * 1.0


class Soft(lowisko.Fish):
    def __init__(self, pivot):
        super().__init__(pivot)
        self.skins, self.lying = [], set()

    def torso(self, length, high, wide, peak, colour, nose=.5, thin=.22, steps=(0, .09, .22, .37, .52, .66, .8, .9, 1)):
        remember(self, lambda f, c: lowisko.Fish.torso(f, length, high, wide, peak, lambda *a: c, nose, thin), "", self.body)
        def frame(t):
            size = max(bump(min(.999, max(t, .035)), peak, nose), thin if t > peak else 0)
            return (0, 0, -length / 2 + length * t), (1, 0, 0), (0, 1, 0), max(wide / 2 * size, .9), max(high / 2 * size, .6), t
        rings(self, [frame(t) for t in steps], colour, self.body)

    def eyes(self, y, z, big=2, ring=None):
        for side in (-1, 1):
            found = facing(self, y + big / 2, z + big / 2, side)
            if not found:
                eye(self, side, surface(self, y + big / 2, z + big / 2, side), y, z, big, ring, self.body, (side, 0, 0))
                continue
            place, skin = (tuple(p - o * .4 for p, o in zip(found[0], found[1]))), found[1]
            tilt = lambda v, low, high: max(low, min(high, v / abs(skin[0])))
            out = smooth.one((side, tilt(skin[1], -.3, .45), tilt(skin[2], -.36, .2)))
            back, up = square(side, out)
            lift, half = 0, big / 2 + (.7 if ring else 0)
            for u in (-half, -half / 2, 0, half / 2, half):  # so far out that the head does not cover a corner of it
                for v in (-half, -half / 2, 0, half / 2, half):
                    edge = facing(self, *(place[i] + back[i] * u + up[i] * v for i in (1, 2)), side)
                    if edge:
                        lift = max(lift, smooth.dot(smooth.less(edge[0], place), out) - .4 * smooth.dot(edge[1], out))
            lift = min(lift, 1.1)
            eye(self, side, place[0] + out[0] * lift, y + out[1] * lift, z + out[2] * lift, big, ring, self.body, out, more=lift)

    def fork(self, long, high, colour, hollow=.55):
        z, thick = self.pivot, 1.5
        for s in (1, -1):
            for i, (back, up) in enumerate(((1, 1), (1 - hollow * .32, .64), (1 - hollow * .66, .3))):
                tone = colour(i, i) if callable(colour) else colour
                strip(self, self.tail, (0, .8 * s * (1 - i * .3), z - .8), (0, (high + 1) * up * s, z + long * back), high * .36 + .9, thick - i * .14, tone)

    def side_fins(self, y, z, long, colour, out=3):
        for side in (-1, 1):
            x = surface(self, y + .5, z + 1, side)
            for i, (far, back) in enumerate(((1, 1.05), (.8, 1.2), (.5, 1.25))):
                a = (x - side * .8, y + .4, z + .4 + long * .26 * i)
                strip(self, self.body, a, (x + side * out * far, y + .4 - out * .45 * far, z + long * back - .4 + i * .1), long * .34 + .3, .9 - i * .08,
                      colour if i != 1 else shade(colour, 1.14), (0, 1, 0))


def square(side, out):
    """The two edges of a square on one side of the fish that looks out: one along the fish, one up."""
    back = smooth.one(smooth.cross((0, side, 0), out))
    return back, tuple(side * v for v in smooth.cross(out, back))


def eye(f, side, x, y, z, big, ring, part, out, glow=EYE, more=0):
    """A square eye that looks to the side, a little up and to the front: what is around it, the eye and the light in it.
    more: how much deeper its pieces are, when it stands out of the head."""
    out = smooth.one(out)
    back, up = square(side, out)
    middle = (x, y + big / 2, z + big / 2)
    def piece(y1, z1, y2, z2, lift, colour, deep=1.6):
        along, deep = big / 2 - (z1 + z2) / 2, deep + more
        a, b = (tuple(m + o * (lift - deep / 2) + p * along + u * (v - big / 2) for m, o, p, u in zip(middle, out, back, up)) for v in (y1, y2))
        add(f, part, a, b, z2 - z1, deep, out, colour, PLATE)
    if ring:
        piece(-.7, -.7, big + .7, big + .7, .45, ring, 2.4)
    piece(0, 0, big, big, .8, glow)
    piece(big * .5 + .1, .1, big - .1, big * .5 - .1, 1, SHINE)


def shade(colour, much):
    """The same colour lighter or darker; what glows and glass stay as they are."""
    if len(colour) > 7:
        return colour
    return "#" + "".join(f"{min(255, round(int(colour[i:i + 2], 16) * much)):02x}" for i in (1, 3, 5))


def strip(f, part, a, b, wide, thick, colour, normal=(1, 0, 0), mirror=False, tip=None):
    """A strip of a fin; tip: another colour for its end."""
    if smooth.long(smooth.less(b, a)) < .3:
        return
    add(f, part, a, b, wide, thick, normal, colour, ("out", "in") if "~" in colour else STICK if tip else FIN, mirror)
    if tip:
        long = smooth.long(smooth.less(b, a))
        add(f, part, between(a, b, max(.3, 1 - 1.5 / long)), between(a, b, 1 + .4 / long), wide + .06, thick + .12, normal, tip, ("out", "in", "end", "left", "right", "start"), mirror)


def fan(f, z, y, long, high, colour, edge=None, part=None, at=(-1, 0), notch=.0, start=.3, step=1, strips=5):
    """A tail fin that opens to the back; high is half of its height at the end."""
    part = f.tail if part is None else part
    thick = max(1.2, (at[1] - at[0] + 1) * .7)
    for i in range(strips):
        v = 1 - 2 * i / (strips - 1)
        end = (0, y + .0 + high * v * .92, z + long * (1 - .24 * v * v - notch * (1 - abs(v))))
        tone = colour(i, i) if callable(colour) else colour if i % 2 == 0 else shade(colour, 1.12)
        strip(f, part, (0, y + high * start * v * .8, z - .8), end, high * 2 / strips * 1.18, thick - abs(i - strips // 2) * .13, tone, tip=edge)


def poly(f, corners, colour, part=None, at=(-1, 0), axis="x", edge=None, mirror=False, keep=True, step=1, rims=None, strips=None, way=None, lean=0):
    """A flat shape made of strips that run from its root (between its first and its last corner) to its far end, or in the
    given way. edge: the colour of their ends."""
    part = f.body if part is None else part
    root = between(corners[0], corners[-1], .5)
    if way is None:
        far = max(corners, key=lambda p: math.dist(p, root))
        way = (far[0] - root[0], far[1] - root[1])
    long = math.hypot(*way)
    d, q = (way[0] / long, way[1] / long), (-way[1] / long, way[0] / long)
    spots = [((p[0] - root[0]) * d[0] + (p[1] - root[1]) * d[1], (p[0] - root[0]) * q[0] + (p[1] - root[1]) * q[1]) for p in corners]
    low, high = min(p[1] for p in spots), max(p[1] for p in spots)
    n = strips or max(2, min(7, round((high - low) / 2.3)))
    wide, half = (high - low) / n, (at[1] - at[0] + 1) / 2
    middle, thick = (at[0] + at[1] + 1) / 2, max(half * 2 - .4, .8)
    def reach(v):
        hits = [a + (c - a) * (v - b) / (e - b) for (a, b), (c, e) in zip(spots, spots[1:] + spots[:1]) if (b > v) != (e > v)]
        return (min(hits), max(hits)) if hits else None
    def place(s, v):
        a, b = root[0] + d[0] * s + q[0] * v, root[1] + d[1] * s + q[1] * v
        return {"x": (middle, b, a), "y": (a, middle, b), "z": (a, b, middle)}[axis]
    normal = {"x": (1, 0, 0), "y": (0, 1, 0), "z": (0, 0, 1)}[axis]
    for i in range(n):
        v = low + wide * (i + .5)
        found = [r for r in (reach(v + wide * k) for k in (-.3, 0, .3)) if r]
        if not found:
            continue
        start, end = min(r[0] for r in found) - .2, sum(r[1] for r in found) / len(found)
        a, b = place(start, v), place(end, v)
        if callable(colour):
            m = place((start + end) / 2, v)
            u = {"x": (m[2], m[1]), "y": (m[0], m[2]), "z": (m[0], m[1])}[axis]
            tone = colour(math.floor(u[0]), math.floor(u[1]))
        else:
            tone = colour if i % 2 == 0 else shade(colour, 1.12)
        strip(f, part, a, b, wide * 1.12, thick - i % 3 * .12, tone, normal, mirror, edge)


def wing(f, x0, n, rule, colour, part=None, keep=True, mirror=True, strips=3):
    """A pair of thin fins that grow out of the sides: rule(0..1) says how high they are there and from which z to which."""
    part = f.body if part is None else part
    pieces = 2 if n > 6 else 1
    main, last = (kit.tone(colour, i, 0) for i in (0, n - 1))
    for i in range(strips):
        for k in range(pieces):
            ends = []
            for u in (k / pieces, (k + 1) / pieces):
                y, z1, z2 = rule(u)
                ends.append((x0 - .8 + (n + .8) * u, y + .5, z1 + (z2 + 1 - z1) * (i + .5) / strips))
                wide = (z2 + 1 - z1) / strips
            close = k == pieces - 1
            broad = max((rule(u)[2] + 1 - rule(u)[1]) / strips for u in (k / pieces, (k + 1) / pieces))
            if not close:
                add(f, part, *ends, broad * 1.15, 1 - i * .08, (0, 1, 0), main, STICK, mirror)
            else:
                strip(f, part, *ends, broad * 1.15, 1.04 - i * .08, main if i != 1 else shade(main, 1.12), (0, 1, 0), mirror, last if last != main else None)


def rod(f, points, thick, colour, part=None, mirror=False, keep=True, cut=9):
    """A bent stick through the points; thick is its radius, .5 is one cube."""
    part = f.body if part is None else part
    if not callable(thick) and thick <= .6:
        points = [tuple(math.floor(v) + .5 for v in p) for p in points]
    whole, done = sum(math.dist(a, b) for a, b in zip(points, points[1:])), 0
    for i, (a, b) in enumerate(zip(points, points[1:])):
        long = math.dist(a, b)
        if long < .1:
            continue
        s = (done + long / 2) / whole
        r = kit.tone(thick, s) * 2
        way = smooth.less(b, a)
        out = smooth.cross(way, (1, 0, 0)) if abs(way[0]) < long * .9 else (0, 1, 0)
        tone = colour(s, *(math.floor(v) for v in between(a, b, .5))) if callable(colour) else colour
        add(f, part, between(a, b, -.4 * r / long if i else 0), b, r, r - i % 2 * .05, out, tone, ("out", "in", "left", "right", "end") if i == len(points) - 2 else STICK + ("end",), mirror)
        done += long


def limb(f, points, colour, part=None, mirror=False):
    rod(f, [tuple(v + 1 for v in p) for p in points], .9, (lambda s, *p: colour(s)) if callable(colour) else colour, part, mirror)


def tube(f, line, colour, part=None, at=0, keep=False, power=2, more=1):
    """A bent body. line: points (z, y, radius, half of the width); colour(along, towards the back, side, x, y, z)."""
    remember(f, lambda g, c: first.tube(g, line, lambda *a: c, None, at, False, power), "", part, keep)
    marks = [0]
    for a, b in zip(line, line[1:]):
        marks.append(marks[-1] + math.dist(a[:2], b[:2]))
    at_mark = lambda k, m: curve([(s, p[k]) for s, p in zip(marks, line)], m)
    places = [a + (b - a) * i / (more + 1) for a, b in zip(marks, marks[1:]) for i in range(more + 1)] + [marks[-1]]
    frames = []
    for m in places:
        dz, dy = (at_mark(k, min(marks[-1], m + .3)) - at_mark(k, max(0, m - .3)) for k in (0, 1))
        long = math.hypot(dz, dy)
        frames.append(((at, at_mark(1, m), at_mark(0, m)), (1, 0, 0), (0, dz / long, -dy / long), at_mark(3, m), at_mark(2, m), m / marks[-1]))
    rings(f, frames, colour, part, max(power, 2.2))


def loft(f, z1, z2, mid, high, wide, colour, part=None, power=2.3, step=3.0):
    """A straight body from z1 to z2: mid, high and wide say where its middle is and how big it is, for 0..1 along."""
    remember(f, lambda g, c: first.loft(g, z1, z2, mid, high, wide, lambda *a: c, None, power), "", part)
    n = max(2, round((z2 + 1 - z1) / step))
    places = sorted({.0, .4 / n, 1.0, *(i / n for i in range(n + 1))})
    if part is None and z1 < f.pivot < z2:  # the tail begins with a ring of its own
        places = sorted({*(t for t in places if abs(t * (z2 + 1 - z1) + z1 - f.pivot) > 1), (f.pivot - z1) / (z2 + 1 - z1)})
    inner = lambda t: min(.975, max(.045, t))
    rings(f, [((0, mid(inner(t)), z1 + (z2 + 1 - z1) * t), (1, 0, 0), (0, 1, 0), max(wide(inner(t)), .9), max(high(inner(t)), .6), t) for t in places], colour, part, power)


def ball(f, x, y, z, wide, high, long, colour, part=None, power=2, mirror=False, keep=False, where=None, smoothly=None):
    """An egg, or with a bigger power a box with round corners."""
    if smoothly is False or smoothly is None and (max(wide, high, long) < 2.3 or power >= 5 or min(wide, high, long) < 1.2) or where:
        kit.ball(f, x, y, z, wide, high, long, colour, part, power, mirror, keep, where)
        return
    glass = colour if isinstance(colour, str) else ""
    remember(f, lambda g, c: kit.ball(g, x, y, z, wide, high, long, c, None, power, mirror), glass, part, keep)
    marks = (-.93, -.66, -.23, .23, .66, .93) if long > 5 and power < 3 else (-.96, -.8, -.4, .4, .8, .96) if long > 3 else (-.94, -.6, .6, .94)
    for side in (1, -1) if mirror else (1,):
        frames = []
        for u in marks:
            size = (1 - abs(u) ** power) ** (1 / power)
            frames.append(((x * side, y, z + long * u), (1, 0, 0), (0, 1, 0), wide * size, high * size, (u + 1) / 2))
        rings(f, frames, (lambda t, up, s, *p: colour(*p)) if callable(colour) else colour, part, power)


def lathe(f, x, z, y1, y2, radius, colour, part=None, keep=False, squash=1.0, steps=None):
    """Something round that stands upright: radius says how wide it is for 0..1 from below."""
    glass = colour if isinstance(colour, str) else ""
    remember(f, lambda g, c: kit.lathe(g, x, z, y1, y2, radius, c, None, False, squash), glass, part, keep)
    tall = y2 + 1 - y1
    n = steps or max(1, round(tall / 2.6))
    frames = [((x, y1 + tall * i / n, z), (1, 0, 0), (0, 0, 1), radius(min(.985, max(.015, i / n))) * squash, radius(min(.985, max(.015, i / n))), i / n) for i in range(n + 1)]
    rings(f, frames, (lambda t, up, s, *p: colour(*p)) if callable(colour) else colour, part, 2)


def drum(f, axis, x, y, z, radius, half, colour, part=None, mirror=False, keep=False, hole=0, sides=None):
    """A disc or a pipe along an axis; half of its length, hole is the radius of what is missing in the middle."""
    glass = colour if isinstance(colour, str) else ""
    remember(f, lambda g, c: kit.drum(g, axis, x, y, z, radius, half, c, None, mirror, False, hole), glass, part, keep)
    part = f.body if part is None else part
    along, across, up = {"x": ((1, 0, 0), (0, 0, 1), (0, 1, 0)), "y": ((0, 1, 0), (1, 0, 0), (0, 0, 1)), "z": ((0, 0, 1), (1, 0, 0), (0, 1, 0))}[axis]
    for side in (1, -1) if mirror else (1,):
        middle = (x * side, y, z)
        place = lambda s: tuple(m + a * s for m, a in zip(middle, along))
        if hole:
            n = sides or (10 if radius > 4 else 8)
            r, tone = (radius + hole) / 2, colour if isinstance(colour, str) else None
            for k in range(n):
                v, half_side = math.tau * (k + .5) / n, radius * math.tan(math.pi / n)
                out = tuple(u * math.cos(v) + w * math.sin(v) for u, w in zip(across, up))
                along_rim = tuple(w * math.cos(v) - u * math.sin(v) for u, w in zip(across, up))
                p, q = (tuple(m + o * r + t * half_side * e for m, o, t in zip(middle, out, along_rim)) for e in (-1, 1))
                add(f, part, p, q, half * 2 - k % 2 * .06, radius - hole, out, tone or colour(*(math.floor(v) for v in between(p, q, .5))), STICK)
            continue
        cuts = [-half]
        if callable(colour) and half > 1:
            probe = lambda s: colour(*(math.floor(v) for v in tuple(p + u * (radius - .6) for p, u in zip(place(s), up))))
            s = -half
            while s < half - 1:
                if probe(s + .5) != probe(min(half - .1, s + 1.5)):
                    cuts.append(s + 1)
                s += 1
        cuts.append(half)
        frames = [(place(s), across, up, radius, radius, (s + half) / half / 2) for s in cuts]
        rings(f, frames, (lambda t, u, s, *p: colour(*p)) if callable(colour) else colour, part, 2, sides)


def crest(part, z, down=False):
    return first.crest(part, z, down)


def ridge(f, z1, heights, colour, down=False, part=None, group=2.4, lean=.35):
    """A fin on the back, or under the belly, of strips that lean back: so many cubes high at z1, z1 + 1 and so on."""
    part = f.body if part is None else part
    n = max(1, round(len(heights) / group))
    wide = len(heights) / n
    for i in range(n):
        at = z1 + wide * (i + .5)
        k = min(len(heights) - 1, int(wide * (i + .5)))
        base = crest(part, math.floor(at), down)
        if base is None:
            continue
        base, high = (base, -heights[k]) if down else (base + 1, heights[k])
        tone = colour(i, i) if callable(colour) else colour if i % 2 == 0 else shade(colour, 1.12)
        strip(f, part, (0, base - math.copysign(1, high), at - .3), (0, base + high, at + abs(high) * lean), wide * 1.12, 1.5 - i % 2 * .12, tone)


def hump(f, z1, z2, tall, colour, down=False, front=.5, part=None):
    """A round fin from z1 to z2, highest at the given part of its length."""
    n = z2 - z1 + 1
    ridge(f, z1, [max(1, round(tall * bump((i + .5) / n, front, .7))) for i in range(n)], colour, down, part)


def spot(f, y1, z1, y2, z2, colour, part=None, lift=.3):
    """Paint on the skin of both sides; a spot upon another one needs more lift."""
    for side in (1, -1):
        found = facing(f, (y1 + y2 + 1) / 2, (z1 + z2 + 1) / 2, side, part)
        if not found:
            kit.spot(f, y1, z1, y2, z2, colour, part)
            return
        place, out = found
        up = smooth.one(smooth.less((0, 1, 0), tuple(v * out[1] for v in out)))
        half = tuple(v * (y2 + 1 - y1) / 2 for v in up)
        tone = kit.tone(colour, 0, y1, z1)
        add(f, f.body if part is None else part, smooth.less(place, half), tuple(p + h for p, h in zip(place, half)), z2 + 1 - z1, lift, out, tone, PLATE)


def vein(f, points, colour, wide=1, part=None):
    """A line on the skin of both sides, from point to point (y, z)."""
    for side in (1, -1):
        found = [facing(f, y, z, side, part) for y, z in points]
        for a, b in zip(found, found[1:]):
            if a and b:
                out = smooth.one(tuple(p + q for p, q in zip(a[1], b[1])))
                add(f, f.body if part is None else part, between(a[0], b[0], -.08), between(a[0], b[0], 1.08), wide, .6, out, colour, PLATE)


def split(f, behind=None):
    """What is behind the joint goes to the part that the game wags."""
    first.split(f, behind)
    behind = behind or (lambda x, y, z: z >= f.pivot - .3)
    away = [s for s in f.slats["cialo"] if behind(*((p + q) / 2 for p, q in zip(s.low, s.high)))]
    f.slats["cialo"] = [s for s in f.slats["cialo"] if s not in away]
    f.slats["ogon"] += away
    f.skins = [("ogon" if s[1] in away else s[0], *s[1:]) for s in f.skins]


def finish(f):
    """Leaves out what is hidden in a body and turns the cubes that are left into boxes."""
    solid = {n: {p for p, c in cubes.items() if c != GLASS and "~" not in c} for n, cubes in (("cialo", f.body), ("ogon", f.tail))}
    skins = {id(s[1]): s for s in f.skins}
    for n, slats in f.slats.items():
        shown = []
        for slat in slats:
            if id(slat) in skins and "~" not in slat.tone(slat.sides[0]):
                _, _, a, b, wide, normal = skins[id(slat)]
                flip = -1 if slat.about[0] * (a[0] + b[0]) < 0 else 1
                side = smooth.one(smooth.cross(normal, smooth.less(b, a)))
                spots = [tuple(p + o * deep + s * wide * k for p, o, s in zip(between(a, b, t), smooth.one(normal), side)) for t in (0, .5, 1) for k in (-.5, 0, .5) for deep in (.6, 1.4)]
                if all((math.floor(x * flip), math.floor(y), math.floor(z)) in solid[n] for x, y, z in spots):
                    continue
            shown.append(slat)
        f.slats[n] = shown
        inside = lambda p, cubes=solid[n]: tuple(math.floor(v) for v in p) in cubes
        close([slat for slat in shown if id(slat) not in skins and "~" not in slat.tone(slat.sides[0])], inside, inside, f.lying)
        f.slats[n] = [slat for slat in shown if slat.sides]
    for n, cubes in (("cialo", f.body), ("ogon", f.tail)):
        cubes = {p: c for p, c in cubes.items() if c != GLASS}
        hollow = {p for p, c in cubes.items() if c == HOLLOW}
        deep = {p for p in hollow if all((p[0], p[1] + v, p[2] + w) in solid[n] for v, w in ((0, 1), (0, -1), (1, 0), (-1, 0)))}
        full = solid[n] - hollow | deep  # the outer cubes of a round body stick out of its skin
        unseen = {p for p in full if all(tuple(a + b for a, b in zip(p, step)) in full for step in lowisko.SIDES.values())}
        if len(hollow) < len(cubes):
            best = min((lowisko.shape(cubes, full, inner, axes) for axes in itertools.permutations(range(3)) for inner in (hollow | unseen, hollow)),
                       key=lambda found: sum(len(box[3]) for box in found))
            f.slats[n] += [smooth.Slat(low, tuple(v + 1 for v in high), colour, sides=seen) for low, high, colour, seen in best]
        if f.slats[n]:
            apart(f.slats[n])
    f.body, f.tail = {}, {}
    return f


def soft(fish):
    """The animals of an island, finished."""
    return {name: (lambda sculpt=sculpt: finish(sculpt())) for name, sculpt in fish.items()}
