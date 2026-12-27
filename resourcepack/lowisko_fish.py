"""Wielkie Łowisko: the other sixteen animals of Port Latarnia. The tools and the first eight are in lowisko.py.

Not every animal has a tail fin, but each has a part that the game wags around the joint: the claws of a crab, the arms
of an octopus, the curl of a seahorse.
"""
import math

from lowisko import SIDES, Fish, bump


def ease(u):
    u = min(1, max(0, u))
    return u * u * (3 - 2 * u)


def loft(f, z1, z2, mid, high, wide, colour, part=None, power=2.3):
    """A straight body from z1 to z2: mid, high and wide say where its middle is and how big it is, for 0..1 along."""
    part = f.body if part is None else part
    for z in range(z1, z2 + 1):
        t = (z - z1 + .5) / (z2 - z1 + 1)
        m, h, w = mid(t), max(high(t), .6), max(wide(t), .9)
        for y in range(math.floor(m - h) - 1, math.ceil(m + h) + 1):
            for x in range(-math.ceil(w) - 1, math.ceil(w) + 1):
                up, side = (y + .5 - m) / h, (x + .5) / w
                if abs(up) ** power + abs(side) ** power <= 1:
                    part[x, y, z] = colour(t, up, abs(side), x, y, z)


def tube(f, line, colour, part=None, at=0, keep=False, power=2):
    """A bent body. line: points (z, y, radius, half of the width); colour(along, towards the back, side, x, y, z)."""
    part = f.body if part is None else part
    whole = sum(math.dist(a[:2], b[:2]) for a, b in zip(line, line[1:]))
    dots, done = [], 0
    for a, b in zip(line, line[1:]):
        long = math.dist(a[:2], b[:2])
        steps = max(1, round(long * 3))
        for i in range(steps + 1):
            u = i / steps
            dots.append([a[k] + (b[k] - a[k]) * u for k in range(4)]
                        + [(done + long * u) / whole, (b[0] - a[0]) / long, (b[1] - a[1]) / long])
        done += long
    reach = max(d[2] for d in dots) + 1
    across = math.ceil(max(d[3] for d in dots) + abs(at)) + 1
    for z in range(math.floor(min(d[0] for d in dots) - reach), math.ceil(max(d[0] for d in dots) + reach) + 1):
        for y in range(math.floor(min(d[1] for d in dots) - reach), math.ceil(max(d[1] for d in dots) + reach) + 1):
            near = min(dots, key=lambda d: (z + .5 - d[0]) ** 2 + (y + .5 - d[1]) ** 2)
            dz, dy = z + .5 - near[0], y + .5 - near[1]
            off = math.hypot(dz, dy) / near[2]
            if off > 1:
                continue
            up = (near[5] * dy - near[6] * dz) / near[2]
            for x in range(-across, across):
                side = (x + .5 - at) / near[3]
                if off ** power + abs(side) ** power <= 1 and not (keep and (x, y, z) in part):
                    tone = colour(near[4], up, abs(side), x, y, z)
                    if tone:
                        part[x, y, z] = tone


def crest(part, z, down=False):
    ys = [y for (x, y, zz) in part if zz == z and x == 0]
    return (min(ys) if down else max(ys)) if ys else None


def ridge(f, z1, heights, colour, down=False, part=None):
    """A fin on the back, or under the belly: so many cubes high at z1, z1 + 1 and so on."""
    part = f.body if part is None else part
    for i, high in enumerate(heights):
        z, base = z1 + i, crest(part, z1 + i, down)
        if base is None:
            continue
        for k in range(1, high + 1):
            y = base - k if down else base + k
            for x in (-1, 0):
                part.setdefault((x, y, z), colour(z, k) if callable(colour) else colour)


def hump(f, z1, z2, tall, colour, down=False, front=.5, part=None):
    """A round fin from z1 to z2, highest at the given part of its length."""
    n = z2 - z1 + 1
    ridge(f, z1, [max(1, round(tall * bump((i + .5) / n, front, .7))) for i in range(n)], colour, down, part)


def fin(f, shape, colour, part=None, xs=(-1, 0)):
    """Like Fish.plate, for long fish: shape(z, y) says where the thin fin is."""
    part = f.body if part is None else part
    for y in range(-24, 24):
        for z in range(-24, 24):
            if shape(z, y):
                for x in xs:
                    part.setdefault((x, y, z), colour(z, y) if callable(colour) else colour)


def skin(f, y, z, side):
    xs = [x for (x, yy, zz) in f.body if yy == y and zz == z and (x >= 0) == (side > 0)]
    return (max(xs) if side > 0 else min(xs)) if xs else None


def paint(f, where, colour, part=None):
    part = f.body if part is None else part
    for p in part:
        if where(*p):
            part[p] = colour(*p) if callable(colour) else colour


def split(f, behind=None):
    """What is behind the joint goes to the part that the game wags."""
    behind = behind or (lambda x, y, z: z >= f.pivot)
    for p in [p for p in f.body if behind(*p)]:
        f.tail[p] = f.body.pop(p)


def both(f, cubes, colour, part=None):
    """The same cubes on the left and on the right: x counts from the middle outwards, 0 is next to it."""
    part = f.body if part is None else part
    for x, y, z in cubes:
        part[x, y, z] = part[-1 - x, y, z] = colour


def rays(a, b, by=0):
    """A fin of two colours in stripes: by 0 along the fish, by 1 upwards."""
    return lambda z, y: a if (z, y)[by] % 2 else b


def makrela():
    f = Fish(10)
    f.hull([(-12, -1, 1, 2), (-11, -2, 2, 3), (-8, -3, 3, 4), (-2, -3, 3, 4), (4, -2, 2, 3), (8, -1, 1, 2)], 11,
           [(1, "#1fb8a0"), (0, "#a8fff0"), (-1, "#d8f4ff"), (-9, "#ffffff")], "#12706e", "#ffffff")
    for z in (-5, -2.4, .2, 2.4):  # the tiger stripes of a mackerel
        f.mark(.8, z, 2.9, z + 1.1, "#0d4a55", 24)
    fin, tip = ("#1a9a90", "#27b5a4"), "#9ff4dc"
    f.web([(-5, 2.6), (-2, 2.6)], [(-3.6, 6.6), (-1, 6)], 2.4, fin, tip)
    f.web([(2, 2)], [(5, 4.8)], 2, fin, tip)
    f.web([(3, -1.8)], [(6, -4.6)], 2, "#a8e4e8", "#ffffff")
    for s in (1, -1):  # the small fins before its tail
        f.ray((7, s * 1.2), (8.4, s * 2.8), 1, "#1a9a90")
    f.web([(10, .6), (10, 0), (10, 0), (10, -.6)], [(18, 7), (14.4, 2.6), (14.4, -2.6), (18, -7)], 2.4, fin, tip, True)
    f.paddles(-1, -5, 5, 1.8, "#27b5a4", tip)
    f.eye(-1.5, -10, 3.4, "#ffe07a")
    f.put(-1, -1, -13, 0, -1, -13, "#ffb0a0")
    return f


def dorsz():
    f = Fish(11)
    f.hull([(-13, -3, 1, 3), (-12, -4, 3, 4), (-9, -5, 5, 5), (-4, -5, 5, 5), (1, -4, 4, 4), (5, -3, 3, 3), (9, -2, 2, 2)], 12,
           [(2, "#d9a03c"), (1, "#fff0b0"), (-2, "#eec05a"), (-9, "#fff4dc")], "#9a6a24", "#fff4dc", soft=2)
    for y, z in ((2.6, -3), (-.6, -1.6), (2.4, 1.4), (-1, 3), (1.8, 6)):
        f.mark(y, z, y + 1.2, z + 1.8, "#a8732a")
    fin, tip = ("#b9812f", "#cc9640"), "#ffdf8a"
    f.web([(-6, 4.6), (-4, 4.6)], [(-5, 9), (-2, 8.4)], 2.8, fin, tip)
    f.web([(-1, 4.4), (2, 3.6)], [(1.4, 8.6), (4.4, 7)], 2.8, fin, tip)
    f.web([(6, 2.6), (8, 1.8)], [(8.6, 6), (10.6, 4.6)], 2.2, fin, tip)
    f.web([(0, -4.4), (3, -3.6)], [(2, -7.6), (5, -6.6)], 2.6, fin, tip)
    f.web([(11, 1), (11, 0), (11, -1)], [(18, 4.4), (18.4, 0), (18, -4.4)], 4.2, fin, tip, True)
    f.paddles(-1, -4, 6, 2, "#cc9640", tip)
    f.ray((-11.5, -3.8), (-12.4, -7), .9, "#fff4dc")  # the whisker on its chin
    f.eye(.4, -11, 3.8, "#ffe89a")
    f.mark(-1.6, -12.8, -.9, -9.4, "#8a5a2a")
    return f


def leszcz():
    f = Fish(8)
    f.hull([(-10, -2, 1, 2), (-9, -4, 3, 3), (-7, -6, 6, 3), (-4, -8, 8, 4), (2, -6, 6, 3), (5, -4, 4, 3), (7, -2, 2, 2)], 9,
           [(5, "#c98a2e"), (-1, "#ffcf5a"), (-4, "#ffe59a"), (-9, "#fff8e0")], "#7a4a24", "#fff8e0", soft=2)
    for y, z in ((3, -2), (1, 0), (3, 2), (-1.4, 2), (1, 4), (-3, .2)):
        f.mark(y, z, y + 1.1, z + 1.1, "#fff4c4", 45)
    fin, tip = ("#b57ad0", "#c78fe0"), "#ffd4f4"
    f.web([(-2, 7.6), (4, 5)], [(1.4, 14.6), (4, 12), (6, 9.4), (7.6, 7)], 2.7, fin, tip)
    f.web([(0, -7), (5, -4)], [(2.4, -11.6), (5, -10), (7.4, -7.6)], 2.8, fin, tip)
    f.web([(-4, -7.4)], [(-2, -11)], 2.4, fin, tip)
    f.web([(8, 1), (8, .3), (8, -.3), (8, -1)], [(16.4, 8.4), (14, 4), (14, -4), (16.4, -8.4)], 3, fin, tip, True)
    f.paddles(-2.4, -2, 6, 2, "#c78fe0", tip)
    f.eye(.4, -8.4, 3.8, "#ffffff")
    f.put(-1, -2, -11, 0, -2, -11, "#ff9e8a")
    return f


def fladra():
    f = Fish(8)
    back, light, spot = "#e0a050", "#f0bc70", "#ff6a2a"
    for z1, z2, half in ((-13, -11, 3), (-11, -8, 5), (-8, 1, 7), (1, 4, 5), (4, 8, 3)):
        f.put(-half, 0, z1, half - 1, 0, z2 - 1, "#fff4dc")
        f.put(-half, 1, z1, half - 1, 1, z2 - 1, light)
    f.put(-4, 2, -10, 3, 2, 3, back)
    f.web([(4, .9, -8), (5, .9, -4), (5, .9, 0), (4, .9, 4)], [(8.6, .7, -8), (10.6, .6, -3.6), (10.6, .6, 1.6), (7.6, .7, 6.6)], 4.8,
          ("#c98438", "#d9964a"), "#ffd890", mirror=True, roll=90, tip=.22)
    for x, z, y in ((1.4, -4, 3), (-3.2, -2, 3), (.4, 1, 3), (4.6, -5, 2), (-6.4, -5.4, 2), (4.8, -.6, 2), (-6.2, -1, 2), (-1, 5, 2)):
        f.card((x, y, z), (x + 1.6, y + .1, z + 1.6), spot, ("up",), mirror=False)
    for x in (-3.4, .6):  # both eyes are on its upper side
        f.bulb(x, 2.6, -10.4, 2.6, "#ffe9a0", mirror=False)
    f.card((-2, .4, -13.6), (2, 1.2, -13), "#ff9e8a", SIDES, mirror=False)
    f.web([(-1, 1, 7), (0, 1, 7), (1, 1, 7)], [(-3.6, 1, 14.4), (0, 1, 15), (3.6, 1, 14.4)], 4, ("#d9964a", "#c98438"), "#ffd890", True, roll=90)
    return f


def ciernik():
    f = Fish(6)
    f.hull([(-8, -2, 2, 2), (-7, -3, 3, 3), (-4, -4, 4, 4), (1, -3, 3, 3), (4, -2, 2, 2)], 7,
           [(1, "#2fc0c8"), (0, "#a8f4e4"), (-1, "#e4fff4"), (-9, "#ff5a3c")], "#1a7f94", "#ff5a3c")
    for i, (z, high) in enumerate(((-3, 8), (0, 8), (3, 6))):  # the three spines on its back
        f.ray((z, 2.4), (z + 1.4, high), 1.5, "#0f5a6e")
        f.ray((z + 1.1, high - 1), (z + 1.6, high + .8), 1, "#e4fff4", .7)
    for z in (-1, 1.4, 3.8):
        f.mark(-.8, z, 1.8, z + .9, "#1f97a4")
    fin, tip = ("#ff7a4a", "#ff9060"), "#ffe0a0"
    f.web([(0, -3.4), (3, -2.4)], [(2, -6.6), (5, -5)], 2.4, fin, tip)
    f.web([(6, .8), (6, 0), (6, -.8)], [(11.6, 3.6), (11.4, 0), (11.6, -3.6)], 3, ("#2fc0c8", "#58d8d8"), "#e4fff4", True)
    f.paddles(-1.2, -2, 4.6, 1.8, "#58d8d8", "#e4fff4")
    f.eye(-1.2, -7, 3.6, "#5fe8ff")
    f.put(-1, -2, -9, 0, -2, -9, "#ffb0a0")
    return f


def krewetka():
    f = Fish(7)
    shell, deep, pale = "#ff8a6a", "#f0573c", "#ffe0cc"
    f.snake([(-10, 0, 3.4, 3), (-6, 1.4, 5.4, 4.6), (-2, 2.6, 6, 5), (1, 3, 5.6, 4.8), (4, 2.4, 5, 4.2), (7, .6, 4, 3.4), (8.8, -2.4, 3, 2.8), (8.6, -5, 2.2, 2.2)],
            (shell, "#ff9e7e"), pale, share=.3)
    for z, y, h, w, turn in ((1, 3, 6.3, 5.6, 4), (4, 2.4, 5.8, 5.1, 22), (7, .6, 5, 4.5, 42)):  # its rings
        f.card((-w / 2, y - h / 2, z - .5), (w / 2, y + h / 2, z + .5), deep, mirror=False, turn=turn, sides=SIDES)
    f.web([(0, -5, 8.4), (0, -5, 8.6), (0, -5, 8.8)], [(0, -8.6, 4.8), (0, -9.6, 8), (0, -8.4, 11.4)], 2.8, (deep, shell), pale, True, thick=2)
    f.ray((-8, 2.4), (-14, 4), 1.2, deep, 1)  # the spike between its eyes
    f.ray((1, 1.4, -9), (3.6, 5, -15), .6, deep, .6, mirror=True)  # feelers
    f.ray((3.6, 5, -15), (5.4, 4.4, -20), .5, deep, .5, mirror=True)
    f.ray((1, -.8, -10), (2.8, -2.6, -16), .6, shell, .6, mirror=True)
    for z in (-7, -4.6, -2.2):  # legs
        f.ray((1.4, -.6, z), (2.6, -4.4, z - 1), .9, deep, .9, mirror=True)
    for z in (.6, 3):
        f.ray((1, 0, z), (1.4, -2.8, z + 1.4), 1.4, pale, .6, mirror=True)
    f.eye(1, -10, 3, "#ffffff", x=1.8)
    return f


def wegorz():
    f = Fish(6)
    line = [(-15, -1, 4, 4), (-11, .6, 4.6, 4.2), (-7, 2.2, 4.6, 4), (-3, 2, 4.4, 3.6), (1, 0, 4.2, 3.4), (5, -1.6, 4, 3),
            (9, -1, 3.6, 2.6), (13, 1.4, 3, 2.2), (17, 3.6, 2.2, 1.6), (20, 4.4, 1.4, 1.2)]
    f.snake(line, "#5f9f3a", "#ffe87a")
    f.snake([(z, y + h / 2 + .3, 1.6, .8) for z, y, h, w in line[3:]], ("#a8dc4a", "#94cc42"), first=False)  # one long fin
    f.snake([(z, y + h / 2 - .1, .8, w * .7) for z, y, h, w in line], "#2f6f3a")  # its dark back
    f.card((-2.4, -3, -18), (2.4, .6, -14.6), "#5f9f3a", SIDES, mirror=False)
    f.card((-2.2, -3.4, -18.2), (2.2, -1.8, -14.4), "#ffe87a", SIDES, mirror=False)
    f.card((-2, .5, -17.6), (2, 1.2, -14), "#2f6f3a", SIDES, mirror=False)
    f.paddles(-.8, -11.4, 4, 1.8, "#a8dc4a", "#ffe87a", x=1.8)
    f.eye(-1.8, -17, 3, "#fff0a0", x=2.3)
    return f


def szczupak():
    f = Fish(11)
    f.hull([(-21, -2, 0, 2), (-17, -2, 1, 3), (-13, -3, 3, 4), (-9, -4, 4, 4), (4, -3, 3, 4), (7, -3, 3, 3), (10, -2, 2, 2)], 12,
           [(2, "#4fa83c"), (-1, "#8fd84a"), (-2, "#d8f07a"), (-9, "#fff8d8")], "#2a6f34", "#fff8d8")
    for i, z in enumerate((-7, -4, -1, 2, 5)):  # rows of pale spots
        f.mark(.4 + i % 2 * .8, z, 1.4 + i % 2 * .8, z + 1.7, "#eaff9a")
    f.card((-1.6, -2.6, -22), (1.6, -1.4, -14), "#8fd84a", SIDES, mirror=False)  # the lower jaw is the longer one
    f.mark(-1.2, -20.6, -.6, -13.4, "#1f4a2a")
    red, tip = ("#ff6a3a", "#ff8048"), "#ffd07a"
    f.web([(4, 2.6), (9, 2)], [(6, 8), (9, 7.4), (11.6, 5)], 3, red, tip)
    f.web([(5, -2.6), (9, -2)], [(7, -7), (10.6, -5.6)], 3, red, tip)
    f.web([(-4, -3.6)], [(-1, -6.6)], 2.4, red, tip)
    f.web([(11, 1), (11, .3), (11, -.3), (11, -1)], [(18.6, 6.6), (17, 3), (17, -3), (18.6, -6.6)], 3, red, tip, True)
    f.paddles(-2, -9, 5, 2, red, tip)
    f.eye(.4, -13.6, 3.6, "#ffe25a")
    return f


def sum_():
    f = Fish(8)
    f.hull([(-17, -3, 2, 4), (-16, -4, 3, 6), (-13, -5, 5, 6), (-7, -5, 5, 6), (-2, -4, 4, 5), (3, -3, 3, 3), (6, -3, 2, 2)], 9,
           [(1, "#5a7fa0"), (-2, "#7fa8c4"), (-9, "#fff0d4")], "#34506e", "#fff0d4", soft=2)
    f.hull([(9, -2, 2, 2), (13, -2, 2, 1)], 20, [(0, "#5a7fa0"), (-9, "#7fa8c4")], "#34506e", part=f.tail)
    for y, z, big in ((2, -9.6, 2), (.6, -5, 2.6), (2.4, -1.4, 1.6), (.4, 2, 1.8), (0, 5.6, 1.4)):
        f.mark(y, z, y + big * .8, z + big, "#34506e")
    fin, tip = ("#46688a", "#54789c"), "#a8d4e8"
    f.web([(9, -1.6), (12, -1.6), (15, -1.6), (18, -1.4)], [(10.6, -5.6), (14, -5.6), (17.4, -5), (20.4, -3.6)], 3.6, fin, tip, True)
    f.web([(18, 1.2), (19, 0)], [(22.4, 2.6), (22.6, -1)], 3, fin, tip, True)
    f.web([(-6, 4.6), (-4.6, 4.6)], [(-4.6, 8), (-2.6, 7.4)], 2.2, fin, tip)
    f.paddles(-2, -8, 7, 2.4, fin, tip, out=.8)
    whisker = "#ffcf9a"
    f.ray((4, -1, -16), (7, -1, -20), .8, whisker, .8, mirror=True)  # two long whiskers
    f.ray((7, -1, -20), (9.4, -4, -21.6), .7, whisker, .7, mirror=True)
    f.ray((9.4, -4, -21.6), (10, -7.4, -20), .6, whisker, .6, mirror=True)
    for x, z in ((1, -16), (3, -15)):  # and four short ones
        f.ray((x, -3.4, z), (x + .6, -7, z - 1.4), .7, whisker, .7, mirror=True)
    f.card((-4.2, -1.8, -17.2), (4.2, -1.1, -15), "#7a3f4a", ("north", "east", "west"), mirror=False)  # a wide mouth
    f.eye(.4, -14.6, 3.4, "#ffe07a")
    return f


def krab():
    f = Fish(-4)
    red, dark, light, pale = "#ff5a3a", "#d9382a", "#ff8f5c", "#ffe4c0"
    for y, wide, z1, z2, tone in ((-1, 8, -5, 5, pale), (0, 10, -6, 6, dark), (1, 10, -5, 6, red), (2, 8, -5, 5, red), (3, 5, -3, 3, light)):
        f.put(-wide, y, z1, wide - 1, y, z2 - 1, tone)
    f.put(-8, 0, -7, 7, 1, -6, red)
    for x, y, z in ((5.6, 3, -3), (6, 3, 1.4), (2.4, 4, -.6), (0, 4, 1)):
        f.card((x, y, z), (x + 1.4, y + .1, z + 1.4), "#ffd08a", ("up",))
    for x in (2, 2.1):  # its smile
        f.card((0, -.4 if x == 2 else .1, -7.1), (x if x == 2 else 3, .1 if x == 2 else .7, -7), "#8a1f1f", ("north",))
    f.card((4.4, .2, -7.1), (6, 1.4, -7), "#ffb0a0", ("north",))
    f.ray((3.4, 2, -5), (3.8, 5, -6), 1.2, red, 1.2, mirror=True)
    f.bulb(2.4, 4.4, -7.6, 3)
    for z, back in ((-2, -2.4), (.4, 0), (2.8, 2.4), (4.6, 5)):  # four legs on each side
        f.ray((8, .6, z), (13, 1.6, z + back * .6), 1.5, dark, 1.5, mirror=True)
        f.ray((12.6, 1.8, z + back * .6), (14.4, -4, z + back), 1.1, light, 1.1, mirror=True)
    f.ray((7, .6, -4), (10.6, .8, -9), 2.2, dark, 2.2, tail=True, mirror=True)
    f.card((6.6, -1.4, -13), (11.4, 2.8, -8), red, SIDES, True)  # claws, open and friendly
    f.card((6.4, -1.7, -12.8), (11.6, -.6, -7.8), pale, SIDES, True)
    f.ray((10.4, .8, -12), (9.4, .8, -18), 3, red, 2.4, tail=True, mirror=True)
    f.ray((7.4, .6, -12), (7, .6, -16.4), 2.2, light, 1.6, tail=True, mirror=True)
    return f


def meduza():
    f = Fish(0)
    sky, light, white, pink = "#7fb8ff", "#b4dcff", "#eaf6ff", "#ff8fd0"
    f.disc(0, .6, 0, 9, .7, "#5f94f0")
    for y, r, half, tone in ((2.4, 8.4, 1.3, sky), (4.6, 7.2, 1.1, light), (6.2, 5, .8, white)):
        f.disc(0, y, 0, r, half, tone, ends=1)
    for x, z in ((2.1, 0), (0, 2.1), (-2.1, 0), (0, -2.1)):  # the four-leaved clover in its bell
        f.disc(x, 7, z, 1.5, .25, pink, ends=1)
    f.eye(1, -3.2, 3.4, "#ffffff", x=8.4)
    f.card((8, 1.4, .8), (8.6, 2.4, 2.4), "#ff9ed0", ("east", "north", "up"))
    for i in range(8):  # the fringe
        a = (i + .5) * math.pi / 4
        x, z, long = 7.4 * math.cos(a), 7.4 * math.sin(a), 6 + i % 3 * 1.6
        f.ray((x, 0, z), (x * 1.06, -long, z * 1.06), 1.1, "#8fc0ff", 1.1, True)
    for sx in (-1, 1):  # four frilly arms
        for sz in (-1, 1):
            f.ray((sx * 2.2, 0, sz * 2.2), (sx * 3.4, -5.4, sz * 2.2), 2.2, pink, 1.2, True)
            f.ray((sx * 3.4, -5, sz * 2.2), (sx * 2.2, -10.6, sz * 3.6), 1.7, "#ffc4ea", 1, True)
    return f


def konik():
    f = Fish(1)
    gold, deep, pale = ("#ffc53a", "#ffd257"), "#e0821a", "#fff2b8"
    f.snake([(1.4, 9.6, 3.6, 3.6), (1.8, 5.4, 5, 4), (.8, 1.4, 6.4, 4.8), (.8, -2.4, 5.4, 4.2), (1.2, -5, 4, 3.4)], gold, None, tail=False)
    f.snake([(1.2, -4.6, 3.8, 3.2), (.6, -8, 3, 2.6), (-1.4, -10.2, 2.6, 2.4), (-4, -10, 2.3, 2.1), (-5.4, -8, 2, 2), (-4, -6.4, 1.8, 1.8)], gold, None, tail=True)
    for y, z, h in ((5, -1, 3), (1.6, -2.4, 3.4), (-1.8, -1.8, 3)):  # its pale tummy in rings
        f.card((-2 if h < 3.2 else -2.4, y - 1.4, z - .3), (2 if h < 3.2 else 2.4, y + 1.4, z + 1.6), pale, SIDES, mirror=False)
    f.hull([(-4, 7, 11, 2), (-2, 7, 12, 3), (2, 8, 12, 2)], 4, [(-9, "#ffc53a")], "#ffe07a")
    f.ray((-3.4, 8.6), (-10, 7.2), 2, "#ffd257", 2)
    f.card((-1.4, 5.8, -11), (1.4, 8.6, -9.4), deep, SIDES, mirror=False)
    f.web([(-1, 11.6), (1, 11.6), (3, 11)], [(-1.8, 14.6), (1, 15.4), (4.4, 14)], 1.8, (deep, "#ff9a3a"), pale)  # the little crown
    f.web([(3.4, 4), (3.6, 2), (3.2, 0)], [(8, 6), (9, 2.2), (7.6, -1.4)], 3, ("#ff8a4a", "#ffa060"), "#ffd9a0")
    for y, z in ((8.6, 4), (5.6, 4.6), (-1.4, 3.6), (-4, 3)):  # knobs down its back
        f.card((-1, y, z - .6), (1, y + 1.4, z + .8), deep, SIDES, mirror=False)
    f.eye(8, -3, 3.4, "#ffffff")
    return f


def rekin():
    f = Fish(11)
    f.hull([(-20, 0, 2, 2), (-18, -2, 3, 3), (-14, -4, 4, 4), (-9, -5, 5, 5), (0, -4, 4, 4), (5, -3, 3, 3), (9, -2, 2, 2)], 12,
           [(1, "#6f9fd0"), (0, "#a8d0f0"), (-9, "#ffffff")], "#41689a", "#ffffff", soft=2)
    for z in (-8, -6.4, -4.8):  # gills
        f.mark(-1, z, 1.8, z + .7, "#2f4a78")
    fin, tip = ("#5485ba", "#6394c8"), "#a8d0f0"
    f.web([(-4, 4.4), (1, 4)], [(.4, 12), (2.4, 9.6), (4, 6.8)], 3.4, fin, tip)
    f.web([(6, 2.6)], [(9, 5)], 2.2, fin, tip)
    f.web([(4, -3.4)], [(7, -5.6)], 2.2, fin, tip)
    f.web([(11, 1), (11, .4), (11, -.6)], [(20, 9.6), (17, 4), (16, -5)], [3, 3, 2.6], fin, tip, True)  # its upper half is the long one
    f.paddles(-2, -6, 8, 2.8, fin, tip, out=.9, drop=.4)
    f.card((-3.2, -2.2, -17.4), (3.2, -1.2, -13.4), "#8a2f4a", ("north", "east", "west"), mirror=False)  # a cheeky grin
    f.mark(-1.5, -13.6, -.7, -10.6, "#8a2f4a", -14)
    for z in (-17, -15.4):
        f.card((3, -1.9, z), (3.4, -1.1, z + .9), "#ffffff", ("east", "north"))
    f.eye(.4, -13.4, 3.2, "#ffffff")
    return f


def osmiornica():
    f = Fish(-1)
    red, light, pale = "#ff5f4a", "#ff8068", "#ffd9c8"
    f.hull([(-4, -1, 3, 4), (-3, -2, 6, 5), (0, -1, 9, 5), (3, 1, 12, 6), (8, 4, 13, 5), (10, 6, 12, 4)], 12, [(-9, red)], light, soft=2)
    for y, z, big in ((8, 4, 2), (5, 6.6, 1.6), (10, 7.4, 1.6), (6, 1.8, 1.2)):
        f.mark(y, z, y + big, z + big, "#ffa07a")
    f.put(-4, -3, -3, 3, -1, 3, red)
    for x, z, s in ((3, -2, -1), (4, 1, 0), (3.6, 3.6, 1), (1.4, 4.6, 2)):  # eight arms that roll up, pale where the suckers are
        if s == 2:
            line = [(x, z, -2, 2.6, 2.6), (x + .6, z + 2, -7, 2.4, 2.4), (x + 1, z + 6, -9, 2, 2.2), (x + 1.4, z + 8, -7, 1.6, 1.8)]
        else:
            line = [(x, z, -2, 2.6, 2.6), (x + 2, z + s * 2 - .8, -7, 2.4, 2.4), (x + 6, z + s * 4 - 2, -9, 2, 2.2), (x + 8, z + s * 5 - 2.4, -6.4, 1.6, 1.8)]
        f.snake([line[0], line[1], line[2]], (red, light), None, tail=True, mirror=True, first=False)
        f.snake([line[2], line[3]], pale, None, tail=True, mirror=True)
    f.ray((1.4, -2, -3), (2, -8, -6), 2.2, light, 2.2, True, True)
    f.ray((2, -8, -5.4), (2.4, -8.6, -10), 2, pale, 1.8, True, True)
    f.eye(.8, -4.6, 4, "#ffe07a")
    f.card((-1, -1, -4.8), (1, .4, -4), "#a82f3a", SIDES, mirror=False)
    f.card((5, -.8, -2.6), (5.1, .4, -.8), "#ffb0a0", ("east",))
    return f


def latarnik():
    f = Fish(7)
    skin, back, light, glow = "#6a55c8", "#43358f", "#a894f4", "#7dfff0*11"
    f.hull([(-9, -6, -3, 4), (-8, -7, -3, 6)], -3, [(-9, skin)], "#ff7fa0", light, soft=2)  # a big jaw
    f.hull([(-7, 1, 5, 5), (-5, 1, 7, 6)], -3, [(-9, skin)], back, soft=2)
    f.hull([(-3, -7, 7, 6), (3, -5, 6, 5), (5, -3, 4, 3)], 8, [(4, back), (-3, skin), (-9, light)], back, soft=2)
    f.put(-4, -3, -5, 3, 0, -4, "#7a1f4a")
    for x, z in ((5, -7.4), (5, -5), (2.6, -8.6), (0, -8.8)):  # long teeth, and a smile all the same
        f.card((x - .4, -3.4, z), (x + .6, -.8 - (z > -6) * .6, z + 1), "#fff8e4", SIDES)
    for x, z in ((4.4, -6.2), (1.6, -7)):
        f.card((x - .4, -.8, z), (x + .6, 1.2, z + 1), "#fff8e4", SIDES)
    for z in (-1, 2, 4.6):
        f.mark(-.6, z, .6, z + 1.2, glow)
    f.ray((-2, 6), (-5, 10.6), 1.2, light, 1.2)  # the rod
    f.ray((-5, 10.4), (-9.6, 11), 1.1, light, 1.1)
    f.card((-1.6, 6.6, -12), (1.6, 10, -8.8), "#ffe45a*15", SIDES, mirror=False)  # and its lantern
    f.card((-2, 9.8, -12.4), (2, 10.8, -8.4), back, SIDES, mirror=False)
    f.card((-2, 5.8, -12.4), (2, 6.7, -8.4), back, SIDES, mirror=False)
    fin, tip = ("#5a48b4", "#6f5ccc"), glow
    f.web([(-1, 6), (4, 5)], [(.4, 10.6), (3.4, 10), (6.4, 8)], 2.6, fin, "#b8a4ff")
    f.web([(1, -6), (5, -3.6)], [(3, -9.4), (7, -7)], 2.6, fin, "#b8a4ff")
    f.web([(7, 1.4), (7, 0), (7, -1.4)], [(13, 5.6), (13.4, 0), (13, -5.6)], 4, fin, tip, True)
    f.paddles(-2.4, 0, 5.6, 2.2, fin, tip, out=.8)
    f.eye(1.8, -6.6, 4, "#7dfff0")
    return f


def skarbnik():
    f = Fish(-4)
    red, dark, gold = "#ff5a3a", "#d9382a", "#ffd23c"
    wood = lambda x, y, z: gold if z in (0, 7) else "#7a4a24" if y in (-3, 3) else "#b8783c"
    f.put(-5, -3, -3, 4, 3, 9, wood)
    f.card((-5.2, 3.4, 8.2), (5.2, 10.4, 10.2), "#b8783c", SIDES, mirror=False, turn=14)  # the lid stands open behind the gold
    f.card((-5.4, 9.6, 8), (5.4, 11, 10.4), gold, SIDES, mirror=False, turn=14)
    f.card((-1, 3.4, 8), (1, 10.4, 10.4), gold, ("north", "south"), mirror=False, turn=14)
    f.put(-4, 4, -2, 3, 4, 7, gold)  # a heap of coins and gems
    f.put(-3, 5, 0, 2, 5, 6, "#ffe06a")
    f.put(-1, 6, 2, 1, 6, 5, gold)
    for x, y, z, turn in ((2.4, 5, -1, 20), (-3.6, 5.8, 3.4, -20), (.6, 7, 3.6, 30), (-2, 5, -1.6, 0)):
        f.disc(x, y + .3, z, 1.2, .3, "#fff6b0", ends=1, turn=turn)
    f.card((-3.6, 5, .4), (-1.6, 7, 2.4), "#5ff0dc*9", SIDES, mirror=False, turn=30)
    f.card((1.2, 5.8, 1), (3, 7.6, 2.8), "#ff6fb8*9", SIDES, mirror=False, turn=-25)
    f.card((-1.2, -.4, -3.6), (1.2, 2.4, -3), gold, SIDES, mirror=False)  # the lock
    f.put(-4, -3, -8, 3, 0, -4, lambda x, y, z: "#ffe4c0" if y == -3 else red)
    f.card((0, -1.6, -8.1), (1.6, -1.1, -8), "#8a1f1f", ("north",))
    f.ray((1.8, 0, -6), (2, 2, -6.6), 1, red, 1, mirror=True)
    f.bulb(.8, 1.4, -8.2, 2.6)
    for z in (-1, 3, 7):  # legs under the chest
        f.ray((4, -2.4, z), (8, -1.4, z), 1.4, dark, 1.4, mirror=True)
        f.ray((7.7, -1, z), (8.8, -5.6, z), 1.1, "#ff8f5c", 1.1, mirror=True)
    f.ray((3, -1.4, -6), (5, -1.4, -11), 2, dark, 2, True, True)
    f.card((2.6, -3.2, -14), (6.8, .6, -10), red, SIDES, True)
    f.ray((5.8, -1.2, -13), (5, -1.2, -18.4), 2.6, red, 2.2, True, True)
    f.ray((3.3, -1.4, -13), (2.8, -1.4, -17), 2, "#ff8f5c", 1.4, True, True)
    return f


MORE = {"makrela": makrela, "dorsz": dorsz, "leszcz": leszcz, "fladra": fladra, "ciernik": ciernik,
        "krewetka": krewetka, "wegorz": wegorz, "szczupak": szczupak, "sum": sum_, "krab": krab, "meduza": meduza,
        "konik": konik, "rekin": rekin, "osmiornica": osmiornica, "latarnik": latarnik, "skarbnik": skarbnik}
