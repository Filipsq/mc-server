"""Wielkie Łowisko: more tools to sculpt with, for the animals of the four far islands (the first ones are in lowisko.py
and lowisko_fish.py).

Every tool puts cubes into f.body, or into the given part. Places are (x, y, z) with 0 between the two middle cubes, the
nose at -z. A colour may be a rule that is asked for every cube.
"""
import math

from lowisko import noise

AXES = {"x": (2, 1, 0), "y": (0, 2, 1), "z": (0, 1, 2)}  # the two directions of a flat shape and the one it is thick in


def tone(colour, *place):
    return colour(*place) if callable(colour) else colour


def grain(seed, *tones, size=2):
    """A rule that mixes some colours in spots."""
    return lambda x, y, z: tones[int(noise(x // size, y // size, z // size, seed) * len(tones))]


def cells(f, found, colour, part, mirror, keep):
    part = f.body if part is None else part
    for p in found:
        for q in (p, (-1 - p[0], p[1], p[2])) if mirror else (p,):
            if not (keep and q in part):
                part[q] = tone(colour, *q)


def ball(f, x, y, z, wide, high, long, colour, part=None, power=2, mirror=False, keep=False, where=None):
    """An egg, or with a bigger power a box with round corners: its middle and half of its size on every axis."""
    found = [(a, b, c)
             for a in range(math.floor(x - wide) - 1, math.ceil(x + wide) + 1)
             for b in range(math.floor(y - high) - 1, math.ceil(y + high) + 1)
             for c in range(math.floor(z - long) - 1, math.ceil(z + long) + 1)
             if abs((a + .5 - x) / wide) ** power + abs((b + .5 - y) / high) ** power
             + abs((c + .5 - z) / long) ** power <= 1 and (where is None or where(a, b, c))]
    cells(f, found, colour, part, mirror, keep)


def lathe(f, x, z, y1, y2, radius, colour, part=None, keep=False, squash=1.0):
    """Something round that stands upright, like a pot or a hat: radius says how wide it is for 0..1 from below."""
    found = []
    for y in range(y1, y2 + 1):
        r = radius((y - y1 + .5) / (y2 - y1 + 1))
        n = math.ceil(r) + 1
        found += [(a, y, c) for a in range(math.floor(x) - n, math.ceil(x) + n) for c in range(math.floor(z) - n, math.ceil(z) + n)
                  if math.hypot((a + .5 - x) / squash, c + .5 - z) <= r]
    cells(f, found, colour, part, False, keep)


def drum(f, axis, x, y, z, radius, half, colour, part=None, mirror=False, keep=False, hole=0):
    """A disc or a pipe along an axis; half of its length, hole is the radius of what is missing in the middle."""
    a, b, c = AXES[axis]
    middle, size = (x, y, z), [radius] * 3
    size[c] = half
    found = []
    for i in range(math.floor(x - size[0]) - 1, math.ceil(x + size[0]) + 1):
        for j in range(math.floor(y - size[1]) - 1, math.ceil(y + size[1]) + 1):
            for k in range(math.floor(z - size[2]) - 1, math.ceil(z + size[2]) + 1):
                off = [v + .5 - m for v, m in zip((i, j, k), middle)]
                if hole <= math.hypot(off[a], off[b]) <= radius and abs(off[c]) <= half:
                    found.append((i, j, k))
    cells(f, found, colour, part, mirror, keep)


def inside(corners, u, v):
    hit = False
    for (a, b), (c, d) in zip(corners, corners[1:] + corners[:1]):
        if (b > v) != (d > v) and u < (c - a) * (v - b) / (d - b) + a:
            hit = not hit
    return hit


def poly(f, corners, colour, part=None, at=(-1, 0), axis="x", edge=None, mirror=False, keep=True, step=1,
         rims=((1, 0), (-1, 0), (0, 1), (0, -1))):
    """A flat shape with corners: (z, y) for a fin, axis "y": (x, z) seen from above, "z": (x, y) from the front. It is
    as thick as at says; edge is another colour for its rim, on the sides that rims names. With step 2 its slopes have bigger stairs, which halves the
    number of boxes of a big wing."""
    a, b, c = AXES[axis]
    us, vs = [p[0] for p in corners], [p[1] for p in corners]
    flat = {(u, v) for u in range(math.floor(min(us)), math.ceil(max(us)) + 1)
            for v in range(math.floor(min(vs)), math.ceil(max(vs)) + 1) if inside(corners, u // step * step + step / 2, v // step * step + step / 2)}
    for u, v in flat:
        rim = edge and any((u + d, v + e) not in flat for d, e in rims)
        for w in range(at[0], at[1] + 1):
            p = [0, 0, 0]
            p[a], p[b], p[c] = u, v, w
            cells(f, [tuple(p)], edge if rim else (lambda x, y, z: tone(colour, u, v)), part, mirror, keep)


def rod(f, points, thick, colour, part=None, mirror=False, keep=True):
    """A bent stick through the points, for arms, horns and feelers: thick is its radius, .5 is one cube. A rule for the
    colour gets the way along it (0..1) first."""
    whole, done, seen = sum(math.dist(a, b) for a, b in zip(points, points[1:])), 0, {}
    for a, b in zip(points, points[1:]):
        long = math.dist(a, b)
        steps = max(1, math.ceil(long * 2))
        for i in range(steps + 1):
            s = (done + long * i / steps) / whole
            r = tone(thick, s)
            x, y, z = (a[k] + (b[k] - a[k]) * i / steps for k in range(3))
            if r <= .6:
                seen.setdefault((math.floor(x), math.floor(y), math.floor(z)), s)
                continue
            n = math.ceil(r) + 1
            for p in ((p, q, o) for p in range(math.floor(x) - n, math.floor(x) + n + 1)
                      for q in range(math.floor(y) - n, math.floor(y) + n + 1)
                      for o in range(math.floor(z) - n, math.floor(z) + n + 1)):
                if math.dist((p[0] + .5, p[1] + .5, p[2] + .5), (x, y, z)) <= r:
                    seen.setdefault(p, s)
        done += long
    for p, s in seen.items():
        cells(f, [p], tone(colour, s, *p) if callable(colour) else colour, part, mirror, keep)


def limb(f, points, colour, part=None, mirror=False):
    """An arm two cubes thick. It bends in steps of two, so it is much lighter to draw than a rod."""
    whole, done = sum(math.dist(a, b) for a, b in zip(points, points[1:])), 0
    for a, b in zip(points, points[1:]):
        long = math.dist(a, b)
        steps = max(1, math.ceil(long))
        for i in range(steps + 1):
            corner = [math.floor((a[k] + (b[k] - a[k]) * i / steps) / 2) * 2 for k in range(3)]
            s = (done + long * i / steps) / whole
            cells(f, [(corner[0] + x, corner[1] + y, corner[2] + z) for x in (0, 1) for y in (0, 1) for z in (0, 1)],
                  colour(s) if callable(colour) else colour, part, mirror, True)
        done += long


def wing(f, x0, n, rule, colour, part=None, keep=True, mirror=True):
    """A thin wing that grows out of the side from x0 on, n cubes wide: rule(0..1) says how high it is there and from
    which z to which it goes; colour(i, z) with i counted from the body."""
    last = None
    for i in range(n):
        row = rule(i / max(1, n - 1))
        if row is None:
            continue
        y, z1, z2 = round(row[0]), round(row[1]), round(row[2])
        ys = [y] if last is None or abs(y - last) <= 1 else range(min(y, last + 1), max(y, last - 1) + 1)
        last = y
        cells(f, [(x0 + i, b, z) for b in ys for z in range(z1, z2 + 1)], lambda x, y, z: tone(colour, i, z), part, mirror,
              keep)


def spot(f, y1, z1, y2, z2, colour, part=None):
    """Paint on the skin of both sides."""
    part = f.body if part is None else part
    for y in range(y1, y2 + 1):
        for z in range(z1, z2 + 1):
            xs = [x for (x, b, c) in part if b == y and c == z]
            if xs:
                part[max(xs), y, z] = part[min(xs), y, z] = tone(colour, 0, y, z)


def fan(f, z, y, long, high, colour, edge=None, part=None, at=(-1, 0), notch=.0, start=.3, step=1):
    """A round tail fin that opens from (z, y) to the back; high is half of its height at the end."""
    n = 10
    rim = [(z + long * (1 - .28 * (v * v) - notch * (1 - abs(v))), y + high * v) for v in (1 - 2 * i / n for i in range(n + 1))]
    poly(f, [(z, y + high * start), *rim, (z, y - high * start)], colour, f.tail if part is None else part, at, edge=edge,
         keep=False, step=step)


def look(f, x, y, z, big=2, white=None, part=None):
    """Eyes that stand on both sides at a given place (x counts outwards), looking sideways."""
    from lowisko import EYE, SHINE

    part = f.body if part is None else part
    if white:
        cells(f, [(x - 1, y + b, z + c) for b in range(-1, big + 1) for c in range(-1, big + 1)], white, part, True, False)
    cells(f, [(x, y + b, z + c) for b in range(big) for c in range(big)], EYE, part, True, False)
    cells(f, [(x, y + big - 1, z)], SHINE, part, True, False)


def cap(f, where, colour, part=None):
    """One more layer on top of everything, like snow: where(x, z)."""
    part = f.body if part is None else part
    tops = {}
    for x, y, z in part:
        tops[x, z] = max(y, tops.get((x, z), y))
    for (x, z), y in tops.items():
        if where(x, z):
            part[x, y + 1, z] = tone(colour, x, y + 1, z)


def hang(f, where, long, colour, part=None):
    """What hangs down from the belly, like fur or icicles: where(x, z), long(x, z) cubes."""
    part = f.body if part is None else part
    ends = {}
    for x, y, z in part:
        ends[x, z] = min(y, ends.get((x, z), y))
    for (x, z), y in ends.items():
        if where(x, z):
            for i in range(1, int(long(x, z)) + 1):
                part[x, y - i, z] = tone(colour, x, y - i, z)
