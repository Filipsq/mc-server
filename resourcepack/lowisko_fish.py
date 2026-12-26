"""Wielkie Łowisko: the other sixteen animals of Port Latarnia. The tools and the first eight are in lowisko.py.

Not every animal has a tail fin, but each has a part that the game wags around the joint: the claws of a crab, the arms
of an octopus, the curl of a seahorse.
"""
import math

from lowisko import EYE, SHINE, Fish, bump, noise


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
    def c(t, up, side, x, y, z):
        if up > .12: return "#143a46" if (z + y // 2) % 3 == 0 and t > .2 else "#2a8f8a"
        if up > -.2: return "#9fded0"
        return "#f6fafa" if up < -.55 else "#d5e2e6"
    f.torso(22, 8, 5, .36, c, .8)
    dark = rays("#1f5a66", "#2f7480")
    ridge(f, -5, [3, 3, 2, 1], dark)
    ridge(f, 2, [2, 2, 1], dark)
    ridge(f, 3, [2, 2, 1], "#d5e2e6", True)
    for z in (6, 8):  # the small fins before its tail
        ridge(f, z, [1], "#1f5a66")
        ridge(f, z, [1], "#1f5a66", True)
    f.side_fins(-1, -5, 4, "#2f7480", 2)
    f.fork(8, 6, rays("#1f5a66", "#2f7480", 1), .82)
    f.eyes(0, -8, 2, "#9fded0")
    return f


def dorsz():
    f = Fish(11)
    def c(t, up, side, x, y, z):
        if up < -.5: return "#f4eedb"
        if y == 1 and t > .18: return "#efe3b4"
        if up > -.3 and noise(x // 2, y // 2, z // 2, 21) < .3: return "#5c5530"
        return "#8c8450" if up > .45 else "#a89f66"
    f.torso(24, 11, 7, .3, c, .5, .24)
    olive = rays("#77703f", "#b8ae74")
    hump(f, -6, -3, 3, olive, front=.4)
    hump(f, -1, 4, 3, olive, front=.35)
    hump(f, 6, 9, 2, olive, front=.35)
    hump(f, 0, 4, 3, olive, True, .35)
    hump(f, 6, 9, 2, olive, True, .35)
    f.side_fins(-2, -5, 4, "#a89f66", 3)
    ridge(f, -10, [2], "#5c5530", True)  # the whisker on its chin
    paint(f, lambda x, y, z: y == -2 and z <= -10, "#5c5530")
    fin(f, lambda z, y: 0 <= z - 11 <= 6 and abs(y + .5) <= 1.5 + 3.4 * ((z - 10.5) / 7) ** .7,
        rays("#5c5530", "#77703f", 1), f.tail)  # the tail of a cod is cut straight
    f.eyes(1, -9, 2, "#e3d48c")
    return f


def leszcz():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        if up > .62: return "#5f6b5a"
        if up < -.7: return "#f2ecd6"
        scale = (y + z) % 3 == 0
        if up > .25: return "#9c9068" if scale else "#b3a77c"
        if up > -.3: return "#b3a77c" if scale else "#cfc69e"
        return "#cfc69e" if scale and up > -.55 else "#ddd6b6"
    f.torso(18, 16, 4, .42, c, .72)
    dark = rays("#4c5449", "#5f6b5a")
    ridge(f, -1, [2, 5, 6, 4, 3, 2, 1], dark)
    ridge(f, 0, [2, 4, 4, 3, 3, 2, 2, 1], dark, True)
    ridge(f, -4, [2, 2], "#8a7f66", True)
    f.side_fins(-3, -4, 3, "#8a7f66", 2)
    f.fork(8, 7, rays("#4c5449", "#5f6b5a", 1), .62)
    f.eyes(2, -7, 2, "#ecd98e")
    return f


def fladra():
    f = Fish(8)
    spots = {(-5, -5), (3, -7), (-2, -1), (4, 0), (-5, 3), (1, 4), (3, -3)}
    for x in range(-11, 11):
        for z in range(-13, 8):
            body = math.hypot((x + .5) / 6.6, (z + 2.5) / 10.2)
            fins = math.hypot((x + .5) / 9.6, (z + 1.5) / 8.4)
            if body <= 1:
                spot = (x, z) in spots or (x - 1, z) in spots
                top = "#f0843c" if spot else "#8f6f44" if noise(x // 2, 0, z // 2, 61) < .4 else "#b08d5a"
                f.body[x, 0, z] = top
                if body < .86:
                    f.body[x, 1, z] = top
                    f.body[x, 0, z] = "#f6eeda"
                if body < .55:
                    f.body[x, -1, z] = "#f6eeda"
            elif fins <= 1 and -9 <= z <= 5:
                f.body[x, 0, z] = "#d1b07a" if z % 2 else "#b08d5a"
    for x in (-4, 1):  # both eyes are on its upper side
        f.put(x, 2, -10, x + 1, 2, -9, EYE)
        f.body[x, 2, -10] = SHINE
        f.put(x, 1, -10, x + 1, 1, -8, "#8f6f44")
    for z in range(8, 15):
        wide = round(1.6 + (z - 8) * .62)
        for x in range(-wide, wide):
            f.tail[x, 0, z] = "#d1b07a" if x % 2 else "#b08d5a"
    return f


def ciernik():
    f = Fish(6)
    def c(t, up, side, x, y, z):
        if up > .4: return "#3f7f86"
        if up < -.2: return "#e5492f" if t < .52 else "#f1f5f2"
        return "#a9bcae" if z % 2 == 0 else "#cfd9cc"
    f.torso(14, 8, 4, .38, c, .65)
    for z, high in ((-3, 3), (0, 3), (3, 2)):  # the three spines on its back
        base = crest(f.body, z)
        for k in range(1, high + 1):
            f.put(-1, base + k, z + k // 3, 0, base + k, z + k // 3, "#24454a")
    ridge(f, 4, [2, 1], "#7fb0a8")
    ridge(f, -1, [2], "#24454a", True)
    ridge(f, 2, [2, 2, 1], "#7fb0a8", True)
    f.side_fins(-1, -3, 3, "#cfd9cc", 2)
    f.fork(5, 3, rays("#7fb0a8", "#3f7f86", 1), .3)
    f.eyes(0, -6, 2, "#58cfe8")
    return f


def krewetka():
    f = Fish(7)
    def c(s, up, side, x, y, z):
        if up < -.45: return "#ffd9c4"
        if s > .42 and int(s * 24) % 3 == 0: return "#e0603f"
        return "#ff8a66" if s < .42 else "#ffa585"
    tube(f, [(-8, 0, 2.1, 1.8), (-4, 1.5, 2.9, 2.2), (0, 2.6, 2.7, 2.1), (4, 2.2, 2.3, 1.8), (7, .2, 1.8, 1.5),
             (8.6, -2.8, 1.4, 1.2)], c)
    for z, y in ((7, -5), (8, -5), (9, -5), (6, -6), (7, -6), (8, -6), (9, -6), (10, -6), (5, -7), (6, -7), (8, -7),
                 (10, -7), (11, -7), (8, -4), (9, -4)):  # the fan of its tail
        f.put(-1, y, z, 0, y, z, "#e0603f" if (z + y) % 2 else "#ff8a66")
    f.put(-1, 2, -13, 0, 2, -9, "#e0603f")  # the spike between its eyes
    f.put(-1, 3, -11, 0, 3, -11, "#e0603f")
    for i in range(9):  # feelers
        both(f, [(1, round(i * .55), -10 - i)], "#c8452f")
    for i in range(5):
        both(f, [(2, -1 - round(i * .5), -10 - i)], "#c8452f")
    for z in (-6, -4, -2, 0):  # legs
        base = crest(f.body, z, True)
        both(f, [(1, base - 1, z), (1, base - 2, z), (1, base - 3, z - 1)], "#e0603f")
    for z in (2, 4, 6):
        base = crest(f.body, z, True)
        both(f, [(0, base - 1, z), (0, base - 2, z + 1)], "#ffd9c4")
    f.eyes(1, -9, 2)
    split(f, lambda x, y, z: y <= -3 and z >= 5)
    return f


def wegorz():
    f = Fish(6)
    def line(more=0, slim=1):
        dots = []
        for z in range(-18, 20):
            s = (z + 18) / 37
            y = (.5 + 2.6 * s) * math.sin(s * 2 * math.pi * 1.25 + .5)
            thick = (1.5 + 1.1 * ease(s / .1)) * (1 - .55 * ease((s - .35) / .65))
            dots.append((z, y, thick + more, slim * (1 if s > .55 else 2.1 - 1.1 * ease((s - .3) / .25))))
        return dots
    def c(s, up, side, x, y, z):
        if up < -.3: return "#f3ecb4" if s < .1 else "#e9d97a"
        if up < .2: return "#7d8a3c"
        return "#54662f" if noise(x, y, z // 2, 71) < .3 else "#46562a"
    tube(f, line(), c)
    def edge(s, up, side, x, y, z):
        if s < .3 or (up < 0 and s < .52): return None
        return "#7d8a3c" if z % 2 else "#54662f"
    tube(f, [(z, y, r, .9) for z, y, r, w in line(1.5)], edge, keep=True)
    head = round(line()[3][1])
    f.side_fins(head - 1, -11, 3, "#54662f", 2)
    paint(f, lambda x, y, z: y == head - 1 and z <= -16, "#33401f")
    f.eyes(head, -15, 2)
    for side in (-1, 1):  # a thin yellow ring, an eel has small eyes
        x = skin(f, head - 1, -15, side)
        f.put(x, head - 1, -15, x, head - 1, -14, "#f2dc6e")
    split(f)
    return f


def szczupak():
    f = Fish(11)
    high = lambda t: 1.3 + 3.4 * ease(t / .3) if t < .7 else 4.7 - 3.5 * ease((t - .7) / .3)
    wide = lambda t: 2.1 + 1.4 * ease(t / .3) if t < .7 else 3.5 - 2.6 * ease((t - .7) / .3)
    def c(t, up, side, x, y, z):
        if up < -.45: return "#f4f0d2"
        if t > .2 and noise(x, y, z // 2, 31) < .27: return "#d9dd8e"
        return "#3d5a2b" if up > .5 else "#6a8738"
    loft(f, -20, 11, lambda t: 0, high, wide, c)
    f.put(-2, -2, -21, 1, -1, -21, "#6a8738")  # the lower jaw is the longer one
    paint(f, lambda x, y, z: y == -1 and z <= -14 and z > -21, "#2f4420")
    red = rays("#8a3f24", "#c7673a")
    ridge(f, 4, [2, 4, 4, 4, 3, 2], red)
    ridge(f, 4, [2, 4, 4, 3, 2, 1], red, True)
    ridge(f, -4, [2, 2, 1], "#c7673a", True)
    f.side_fins(-3, -11, 3, "#c7673a", 2)
    f.fork(8, 6, rays("#8a3f24", "#c7673a", 1), .5)
    f.eyes(2, -13, 2, "#f2dc6e")
    return f


def sum_():
    f = Fish(8)
    high = lambda t: 3 + 2.6 * ease(t / .25) if t < .3 else 5.6 - 3.4 * ease((t - .3) / .7)
    wide = lambda t: 4.6 + 1.2 * ease(t / .15) if t < .3 else 5.8 - 4.8 * ease((t - .3) / .7)
    def c(t, up, side, x, y, z):
        if up < -.15: return "#efe6c6"
        dark = noise(x // 3, y // 3, z // 3, 41)
        if up > .2: return "#2f3a2b" if dark < .45 else "#47553a"
        return "#47553a" if dark < .3 else "#6f7d4c"
    loft(f, -16, 8, lambda t: 0, high, wide, c, power=2.6)
    loft(f, 8, 20, lambda t: 0, lambda t: 2.2 - .9 * t, lambda t: 1,
         lambda t, up, side, x, y, z: "#2f3a2b" if up > 0 else "#6f7d4c", f.tail)
    hump(f, 8, 21, 3, rays("#2f3a2b", "#47553a"), True, .3, f.tail)
    fin(f, lambda z, y: 20 <= z <= 22 and abs(y + .5) <= 2.6 - abs(z - 20.5) * .6, "#47553a", f.tail)
    ridge(f, -6, [2, 1], "#2f3a2b")
    for i in range(8):  # two long whiskers
        both(f, [(4 + round(i * .4), -round(i * .5), -17 - round(i * .8))], "#2f3a2b")
    for x, z in ((1, -13), (3, -12)):  # and four short ones
        base = crest(f.body, z, True)
        both(f, [(x, base - 1, z), (x, base - 2, z - 1), (x, base - 3, z - 1)], "#47553a")
    paint(f, lambda x, y, z: y == -1 and z <= -14, "#1c221a")
    f.side_fins(-2, -9, 4, "#47553a", 3)
    for side in (-1, 1):
        x = skin(f, 2, -13, side)
        f.put(x, 1, -14, x, 3, -12, "#d9c46a")
        f.body[x + side, 2, -13] = EYE
    return f


def krab():
    f = Fish(-4)
    for x in range(-10, 10):
        for z in range(-7, 7):
            d = math.hypot((x + .5) / 9.6, (z + .5) / 6.3)
            if d > 1:
                continue
            top = 3 if d < .5 else 2 if d < .82 else 1
            for y in range(-1, top + 1):
                f.body[x, y, z] = ("#f6dfb8" if y < 0 else "#b93c1f" if d > .82 else
                                   "#ff9460" if y == top and noise(x // 2, 0, z // 2, 81) < .22 else "#e2572b")
    for x in (-5, 3):
        f.put(x, 2, -7, x + 1, 3, -7, "#e2572b")
        f.put(x, 4, -7, x + 1, 5, -7, EYE)
        f.body[x + (x > 0), 5, -7] = SHINE
    for i, z in enumerate((-2, 1, 3, 5)):  # four legs on each side
        out = round(9.6 * math.sqrt(max(0, 1 - ((z + .5) / 6.3) ** 2)))
        back = i - 1 if i > 1 else 0
        both(f, [(out, 1, z), (out + 1, 1, z + back), (out + 2, 1, z + back)], "#d14a24")
        both(f, [(out + 3, 0, z + back), (out + 3, -1, z + back)], "#ff9460")
        both(f, [(out + 4, -2, z + back), (out + 4, -3, z + back)], "#8f2a14")
    arm = [(5 + i // 2, y, -2 - i) for i in range(8) for y in (0, 1)]  # it begins inside the shell
    both(f, arm + [(6 + i // 2, y, -2 - i) for i in range(8) for y in (0, 1)], "#d14a24", f.tail)
    both(f, [(x, y, z) for x in range(7, 11) for y in range(-1, 3) for z in range(-13, -9)], "#ef6a35", f.tail)
    both(f, [(x, -1, z) for x in range(7, 11) for z in range(-13, -9)], "#f6dfb8", f.tail)
    both(f, [(x, y, z) for x in (9, 10) for y in (0, 1) for z in (-16, -15, -14)], "#ef6a35", f.tail)
    both(f, [(7, y, z) for y in (0, 1) for z in (-15, -14)], "#ef6a35", f.tail)
    both(f, [(9, y, -17) for y in (0, 1)] + [(7, y, -16) for y in (0, 1)], "#8f2a14", f.tail)
    return f


def meduza():
    f = Fish(0)
    for y in range(0, 7):
        r = 8.3 * (1 - (y / 6.7) ** 2.2) ** .5
        for x in range(-9, 9):
            for z in range(-9, 9):
                a, b = abs(x + .5), abs(z + .5)
                if math.hypot(a, b) > r:
                    continue
                ring = math.hypot(a - 3.2, b - 3.2)
                if y == 0: tone = "#8fb8ea"
                elif y >= 4 and 1 <= ring <= 2.1: tone = "#f29ad0"
                elif y == 1: tone = "#b7d4f5"
                else: tone = "#dcecff"
                f.body[x, y, z] = tone
    for i in range(16):  # the fringe
        a = i * math.pi / 8 + .2
        x, z = math.floor(7.3 * math.cos(a)), math.floor(7.3 * math.sin(a))
        f.put(x, -2 - i % 3, z, x, -1, z, "#8fb8ea", f.tail)
    for sx in (-1, 1):  # four frilly arms
        for sz in (-1, 1):
            x, z = (2 if sx > 0 else -3), (2 if sz > 0 else -3)
            pieces = ((-4, -1, 0, 0, "#f6c1e3"), (-7, -5, sx, 0, "#e58ac4"), (-10, -8, sx, sz, "#f6c1e3"))
            for y1, y2, dx, dz, tone in pieces:
                f.put(x + dx, y1, z + dz, x + dx + (y1 > -8), y2, z + dz, tone, f.tail)
    return f


def konik():
    f = Fish(1)
    def c(s, up, side, x, y, z):
        if up < -.25: return "#ffe9a0"
        if int(s * 34) % 3 == 0: return "#b86f14"
        return "#e8a020" if up > .3 else "#f7c443"
    tube(f, [(.5, 8.5, 1.9, 1.5), (2, 5.5, 2.1, 1.7), (.5, 1.5, 3.5, 2.5), (1, -2.5, 2.7, 2.1), (1.5, -5.5, 1.9, 1.5),
             (.5, -8.5, 1.4, 1), (-2, -10.2, 1.2, 1), (-4.6, -9.2, 1.1, 1), (-5.2, -7, 1, 1), (-3.6, -5.8, .9, 1)], c)
    head = lambda s, up, side, x, y, z: "#b86f14" if s > .82 else "#e8a020" if up > .3 else "#f7c443"
    tube(f, [(2, 9.6, 2.2, 1.9), (-2.5, 9.6, 2.2, 1.9), (-4.5, 9, 1.3, 1), (-8.5, 7.6, 1.1, 1), (-9.5, 7.4, 1.5, 1)],
         head)
    for z, y in ((-1, 12), (0, 12), (0, 13), (1, 12), (2, 12), (2, 13), (1, 14)):  # the little crown
        f.put(-1, y, z, 0, y, z, "#b86f14" if y < 13 else "#ffe9a0")
    fin(f, lambda z, y: 3 <= z <= 7 and -1 <= y <= 5 and abs(y - 2) <= 5.5 - (z - 3) * 1.1 and z - 3 <= 4,
        rays("#ff9a5c", "#ffc08a", 1))
    for y in (6, 3, 0, -3):  # knobs down its back
        z = max(zz for (x, yy, zz) in f.body if yy == y and x == 0 and f.body[x, yy, zz] not in ("#ff9a5c", "#ffc08a"))
        f.put(-1, y, z + 1, 0, y, z + 1, "#b86f14")
    f.eyes(9, -3, 2, "#fff6df")
    split(f, lambda x, y, z: y <= -5)
    return f


def rekin():
    f = Fish(11)
    size = lambda t: max(bump(t, .36, .62), .25 if t > .36 else 0)
    def c(t, up, side, x, y, z):
        if up < -.08: return "#f1f5f2"
        if z in (-10, -8, -6) and up < .45 and side > .5: return "#333f4c"
        if up < .6 and t > .3 and noise(x, y, z // 2, 51) < .09: return "#dfe8ee"
        return "#4b5a6b" if up > .55 else "#5b6c7e"
    loft(f, -19, 11, lambda t: .8 * (1 - ease(t / .3)), lambda t: 5 * size(t), lambda t: 3.7 * size(t), c)
    paint(f, lambda x, y, z: y == -2 and -17 <= z <= -13, "#333f4c")
    ridge(f, -4, [2], "#dfe8ee")  # a spine before each fin on its back
    ridge(f, -3, [2, 3, 5, 6, 7, 6, 3], rays("#4b5a6b", "#3f4d5c"))
    ridge(f, 5, [1], "#dfe8ee")
    ridge(f, 6, [2, 3, 2], "#4b5a6b")
    ridge(f, 2, [1, 2, 2], "#5b6c7e", True)
    f.side_fins(-2, -7, 5, "#4b5a6b", 5)
    for i in range(10):  # the upper half of its tail is the long one
        y = round(i * .8)
        f.put(-1, y - 1, 11 + i, 0, y + (2 if i < 8 else 1), 11 + i, "#3f4d5c" if i % 2 else "#4b5a6b", f.tail)
    for i in range(1, 5):
        f.put(-1, -i - 1, 11 + i, 0, -1, 11 + i, "#3f4d5c" if i % 2 else "#4b5a6b", f.tail)
    f.eyes(1, -14, 2)
    return f


def osmiornica():
    f = Fish(-1)
    def c(s, up, side, x, y, z):
        return "#b53a2e" if up > -.2 and noise(x // 3, y // 3, z // 3, 91) < .16 else "#d9523b"
    tube(f, [(-3, 0, 3.4, 3.6), (0, 1.5, 4, 4), (5, 5.5, 5.3, 4.8), (8.5, 7.5, 4.2, 3.8), (10.5, 8.2, 2.8, 2.6)], c)
    arms = (([(-3, -1), (-3, -5), (-5, -7), (-8, -7), (-10, -5)], 1.5), ([(-1, -1), (-1, -6), (-3, -9), (-6, -9)], 4.5),
            ([(2, -1), (2, -6), (4, -9), (7, -9)], 4.5), ([(4, -1), (4, -5), (6, -7), (9, -7), (11, -5)], 1.5))
    for dots, at in arms:  # eight arms, pale where the suckers are
        inner = 1 if dots[-1][0] < 0 else -1
        tone = lambda s, up, side, x, y, z: "#ffd3bd" if up * inner > .2 else "#d9523b"
        for side in (-1, 1):
            line = [(z, y, 1.15 if i < len(dots) - 1 else .8, 1) for i, (z, y) in enumerate(dots)]
            tube(f, line, tone, f.tail, at * side)
    f.eyes(2, -4, 2, "#ffe08a")
    return f


def latarnik():
    f = Fish(7)
    def c(t, up, side, x, y, z):
        if z <= -3 and abs(y + 1.5) <= (-2.5 - z) * .5: return "#b02a55"
        if side > .55 and t > .35 and ((y == 0 and z % 3 == 0) or (y == -3 and z % 4 == 1)): return "#7df0e0"
        if up < -.5: return "#5a4ea3"
        return "#2b2552" if up > .3 else "#40357c"
    f.torso(16, 14, 9, .42, c, .45, .2)
    for z in range(-8, -3):  # long teeth in an open mouth
        for side in (-1, 1):
            ys = [y for y in range(-8, 8)
                  if skin(f, y, z, side) is not None and f.body[skin(f, y, z, side), y, z] == "#b02a55"]
            if len(ys) < 2:
                continue
            y = max(ys) if z % 2 == 0 else min(ys)
            f.body[skin(f, y, z, side) + side, y, z] = "#fff6df"
            if len(ys) > 3:
                y2 = y - 1 if z % 2 == 0 else y + 1
                f.body[skin(f, y2, z, side) + side, y2, z] = "#fff6df"
    for x in (-2, 1):
        f.put(x, -3, -9, x, -2, -9, "#fff6df")
    for z, y in ((-3, 7), (-4, 8), (-5, 9), (-6, 10), (-7, 10), (-8, 10), (-9, 10), (-10, 10)):  # the rod
        f.put(-1, y, z, 0, y, z, "#6a5fb0")
    f.put(-1, 5, -11, 0, 7, -9, "#ffe66b")  # and its lantern
    f.put(-1, 6, -10, 0, 6, -10, "#fffbd0")
    f.put(-1, 8, -11, 0, 8, -9, "#2b2552")
    f.put(-1, 9, -10, 0, 9, -10, "#2b2552")
    f.put(-1, 4, -11, 0, 4, -9, "#2b2552")
    ridge(f, 0, [3, 1, 3, 1, 2, 1], "#5a4ea3")
    ridge(f, 1, [2, 1, 2, 1], "#5a4ea3", True)
    f.side_fins(-2, -1, 4, "#5a4ea3", 3)
    f.fork(6, 5, rays("#40357c", "#5a4ea3", 1), .35)
    f.eyes(3, -5, 2, "#7df0e0")
    return f


def skarbnik():
    f = Fish(-4)
    def wood(x, y, z):
        if z in (-1, 0, 6, 7): return "#f2c230"
        return "#6b4423" if y in (0, 3) or z in (-3, 10) and abs(x + .5) > 4 else "#8f5e30"
    f.put(-5, -3, -3, 4, 3, 8, wood)
    f.put(-5, -3, 9, 4, 9, 10, wood)  # the lid stands open behind the gold
    f.put(-4, 10, 9, 3, 10, 10, wood)
    f.put(-4, 4, 8, 3, 9, 8, "#6b4423")
    for x in range(-4, 4):  # a heap of coins and two gems
        for z in range(-2, 8):
            high = 1 + (abs(x + .5) < 3 and 0 <= z <= 6) + (abs(x + .5) < 2 and 2 <= z <= 5)
            for y in range(4, 4 + high):
                f.body[x, y, z] = "#fffbd0" if (x * 3 + z * 5 + y) % 7 == 0 else "#ffd23c"
    f.put(-3, 5, 0, -2, 5, 1, "#5fe0d0")
    f.put(1, 6, 4, 2, 6, 5, "#5fe0d0")
    f.put(-1, 1, -4, 0, 2, -4, "#ffd23c")  # the lock
    f.put(-3, -3, -8, 2, 0, -4, lambda x, y, z: "#f6dfb8" if y == -3 else "#e2572b")
    f.put(-2, -2, -9, 1, -1, -9, "#ff9460")
    for x in (-3, 2):
        f.put(x, 1, -7, x, 2, -7, "#e2572b")
        f.put(x, 3, -7, x, 4, -7, EYE)
        f.body[x, 4, -8] = SHINE
    for z in (-2, 2, 6):  # legs under the chest
        both(f, [(5, -3, z), (6, -3, z)], "#d14a24")
        both(f, [(6, -4, z), (6, -5, z - 1)], "#8f2a14")
    both(f, [(1 + i // 2, y, -5 - i) for i in range(6) for y in (-2, -1)], "#d14a24", f.tail)
    both(f, [(x, y, z) for x in (3, 4, 5) for y in range(-3, 1) for z in range(-14, -10)], "#ef6a35", f.tail)
    both(f, [(x, y, z) for x in (3, 4, 5) for y in (0, 1) for z in (-17, -16, -15, -14)], "#ef6a35", f.tail)
    both(f, [(x, -3, z) for x in (3, 4, 5) for z in (-16, -15)], "#ef6a35", f.tail)
    both(f, [(x, 0, -18) for x in (3, 4, 5)] + [(x, -3, -17) for x in (3, 4, 5)], "#8f2a14", f.tail)
    return f


MORE = {"makrela": makrela, "dorsz": dorsz, "leszcz": leszcz, "fladra": fladra, "ciernik": ciernik,
        "krewetka": krewetka, "wegorz": wegorz, "szczupak": szczupak, "sum": sum_, "krab": krab, "meduza": meduza,
        "konik": konik, "rekin": rekin, "osmiornica": osmiornica, "latarnik": latarnik, "skarbnik": skarbnik}
