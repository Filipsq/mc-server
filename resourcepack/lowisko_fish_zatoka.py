"""Wielkie Łowisko: the 24 animals of Koralowa Zatoka, a warm reef: bright, round and funny."""
import math

from lowisko import EYE, SHINE, Fish, bump, noise
from lowisko_fish import both, ease, hump, loft, paint, rays, ridge, split, tube
from lowisko_fish_kit import ball, drum, fan, grain, lathe, look, poly, rod, spot, wing


def blazenek():
    f = Fish(7)
    def c(t, up, side, x, y, z):
        q = z + (abs(up) < .5)
        if q in (-4, -3, 2, 3): return "#ffffff"
        if q in (-5, -2, 1, 4): return "#3a1f2a"
        return "#ff7a1f" if up > .4 else "#ffb15c" if up < -.6 else "#ff8f33"
    f.torso(16, 12, 7, .42, c, .6, .34)
    poly(f, [(-5, 4), (-4, 9), (0, 8), (2, 6), (4, 9), (7, 6), (7, 1)], "#ff8f33", edge="#3a1f2a")
    poly(f, [(0, -3), (1, -9), (5, -8), (6, -1)], "#ff8f33", edge="#3a1f2a")
    fan(f, 7, 0, 7, 6, "#ff8f33", "#3a1f2a")
    wing(f, 3, 5, lambda s: (-2 - s, -3 + s, 2 + s), lambda i, z: "#3a1f2a" if i == 4 else "#ffb15c")
    f.eyes(1, -7, 2, "#ffe08a")
    spot(f, -3, -8, -3, -7, "#a8401a")
    return f


def pokolec():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        if z >= 5 and abs(y + .5) < (z - 4) * .9: return "#ffd83c"
        if (y == 4 or z == -4 and 1 <= y <= 4) and -4 <= z <= 6 or y in (1, 2, 3) and 3 <= z <= 6: return "#1b2350"
        return "#2459e0" if up > .6 else "#8fc4ff" if up < -.7 else "#2f7bff"
    f.torso(18, 15, 5, .42, c, .62, .2)
    dark = rays("#1f46c4", "#4f97ff")
    ridge(f, -6, [1, 2, 3, 3, 4, 4, 4, 4, 4, 3, 3, 2], dark)
    ridge(f, -3, [1, 2, 3, 3, 3, 3, 3, 3, 2], dark, True)
    f.side_fins(-1, -4, 5, "#ffd83c", 3)
    f.fork(6, 7, "#ffd83c", .4)
    f.eyes(1, -7, 2, "#dff1ff")
    return f


def chetonik():
    f = Fish(7)
    def c(x, y, z):
        eye = (y - 3.5) ** 2 + (z - 3.5) ** 2  # a painted eye at the wrong end: nobody knows where it will swim to
        if eye < 3: return "#2b2230"
        if eye < 7: return "#ffffff"
        if z in (-4, -3): return "#2b2230"
        if z >= 5: return "#ff9a2e"
        if (abs(y) + z) % 4 == 0 and z > -3: return "#ffb52e"
        return "#fff4b0" if y < -4 or z < -4 else "#ffe14a"
    ball(f, 0, 0, 0, 2.7, 8, 7.5, c)
    f.put(-1, -3, -13, 0, -2, -6, "#ffb52e")
    f.put(-1, -3, -14, 0, -2, -14, "#2b2230")
    poly(f, [(-5, 5), (-4, 10), (-2, 8), (-1, 11), (1, 9), (2, 11), (7, 9), (7, 2)], "#ffc93c", edge="#fff4b0")
    poly(f, [(-2, -6), (2, -11), (7, -8), (7, -2)], "#ffc93c", edge="#fff4b0")
    fan(f, 7, 0, 5, 4, "#ffe14a", "#2b2230")
    f.eyes(1, -4, 2, "#ffffff")
    f.side_fins(-2, -1, 3, "#fff4b0", 2)
    return f


def kosterka():
    f = Fish(7)
    def c(x, y, z):
        row = (y + 8) // 4
        if (y + 8) % 4 < 2 and (z + row * 2 + 8) % 4 < 2 and z > -5: return "#33263d"
        return "#fff3b8" if y < -4 else "#ffd92e"
    ball(f, 0, 0, 0, 6, 6.4, 7.4, c, power=7)
    f.put(-2, -3, -10, 1, -1, -8, "#ff9f7a")
    f.put(-1, -2, -10, 0, -2, -10, "#a8401a")
    for s in (1, -1):
        poly(f, [(1, 5 * s), (3, 10 * s), (6, 10 * s), (6, 5 * s)], "#ffed9c", edge="#ffb52e")
    f.put(-1, -1, 7, 0, 0, 9, "#ffd92e", f.tail)
    fan(f, 9, 0, 6, 4.5, "#ffed9c", "#ffb52e")
    wing(f, 6, 4, lambda s: (-1, -1, 2 + s), lambda i, z: "#ffed9c")
    f.eyes(1, -6, 3, "#ffffff")
    return f


def trabka():
    f = Fish(13)
    def c(t, up, side, x, y, z):
        if z in (-4, 9): return "#b8741a"
        return "#e8a020" if up > .4 else "#fff0a0" if up < -.4 else "#ffcf40"
    loft(f, -15, 13, lambda t: 0, lambda t: 2.7, lambda t: 2.4, c)
    for z, r, tone in ((-20, 6.3, "#fff0a0"), (-19, 5.6, "#ffcf40"), (-18, 4.5, "#ffcf40"), (-17, 3.7, "#e8a020"),
                       (-16, 3.1, "#e8a020")):
        drum(f, "z", 0, 0, z + .5, r, .5, tone, hole=r - 1.6 if z < -18 else 0)
    paint(f, lambda x, y, z: z == -18 and math.hypot(x + .5, y + .5) < 3.6, "#8a4b12")
    for i, z in enumerate((-2, 2, 6)):  # the three keys of a trumpet
        f.put(-1, 2, z, 0, 5 - i % 2, z + 1, "#fff6df")
        f.put(-1, 6 - i % 2, z, 0, 6 - i % 2, z + 1, "#ff5a5a")
    poly(f, [(7, -1), (9, -7), (12, -6), (13, -1)], "#ff8f33", edge="#ffcf40")
    fan(f, 13, 0, 7, 6, "#ff8f33", "#fff0a0")
    f.side_fins(-1, -8, 4, "#ff8f33", 2)
    f.eyes(0, -12, 2, "#ffffff")
    return f


def rozgwiazda():
    f = Fish(-5)
    for x in range(-17, 17):
        for z in range(-17, 17):
            r, a = math.hypot(x + .5, z + .5), math.atan2(x + .5, -z - .5)
            d = abs((a / (math.tau / 5) + .5) % 1 - .5) * math.tau / 5
            along, off = r * math.cos(d), r * math.sin(d)
            wide = 1.4 + 4.6 * max(0, 1 - along / 14)
            if along > 15 or off > wide:
                continue
            top = 1 + round(3.2 * (1 - off / wide) * (1 - along / 20))
            for y in range(-1, top + 1):
                f.body[x, y, z] = ("#ffd9a8" if y < 0 else "#ffe08a" if y == top and off < 1 and along > 4 and int(along) % 3 == 0
                                   else "#e8402f" if top < 2 else "#ff6f47")
    for x in (-5, 1):
        f.put(x, 3, -5, x + 3, 6, -2, "#ffffff")
        f.put(x + 1, 5, -6, x + 2, 7, -4, EYE)
        f.body[x + 1, 7, -5] = SHINE
    for p in [p for p in f.body if (abs(p[0] + .5), p[2]) in ((3.5, 1), (2.5, 2), (1.5, 3), (.5, 3)) and p[1] >= 2]:
        f.body[p] = "#8a1f1a"  # a smile
    for p in [p for p in f.body if p[2] < -5 and p[1] < 3]:  # the arm in front waves
        f.tail[p] = f.body.pop(p)
    return f


def jezowiec():
    f = Fish(0)
    ball(f, 0, -2, 0, 6.6, 6, 6.6, "#4a2a7a")
    for a in range(-5, 6, 2):
        for b in range(-5, 6, 2):
            r = math.hypot(a, b)
            if r > 5.6 or (a + b) % 4 or abs(a) == 5 and b == -1:
                continue
            out = round(6.4 * math.sqrt(1 - (r / 6.7) ** 2))
            tip = out + round(5.4 - r * .4)
            colour = "#d59bff" if (a + b) % 8 else "#8f5fd6"
            if not (b <= -1 and abs(a) <= 3):  # its eyes need room
                f.put(out, a - 2, b, tip, a - 2, b, colour)
                f.put(-1 - tip, a - 2, b, -1 - out, a - 2, b, colour)
            f.put(b, a - 2, out, b, a - 2, tip, colour)
            if abs(a) > 2:
                f.put(b, a - 2, -1 - tip, b, a - 2, -1 - out, colour)
            f.put(a, -3 - tip + 1, b, a, -3 - out + 1, b, colour)
    f.eyes(-2, -5, 3, "#ffffff")
    lathe(f, 0, 0, 4, 4, lambda t: 8.4, lambda x, y, z: "#ffe08a" if math.hypot(x + .5, z + .5) < 7 else "#e8b84a", f.tail)
    lathe(f, 0, 0, 5, 9, lambda t: 5 - .5 * t, lambda x, y, z: "#ff5a6e" if y in (5, 6) else "#ffe08a", f.tail)
    for dy, dz in ((0, 1), (0, -1), (1, 0), (-1, 0)):  # a flower on the hat
        both(f, [(5, 6 + dy, -2 + dz)], "#ffffff", f.tail)
    both(f, [(5, 6, -2)], "#ffb52e", f.tail)
    return f


def rogatnica():
    f = Fish(10)
    high = lambda t: 1.6 + 8.2 * (1 - abs(t - .46) / (.46 if t < .46 else .54)) ** .85
    wide = lambda t: 1.4 + 2.6 * (1 - abs(t - .42) / (.42 if t < .42 else .58)) ** .6
    def c(t, up, side, x, y, z):
        if z <= -10: return "#ff8a2e"
        if z in (-9, -8): return "#ffe98a"
        if y > 2 and -3 <= z <= 3: return "#ffc233" if (y + z) % 3 else "#e89a1f"
        if y < 0 and (y + 12) % 4 < 2 and (z + (y + 12) // 4 * 2 + 12) % 4 < 2: return "#f4fbff"
        return "#ffc233" if z == 8 else "#33508f" if up > .3 else "#22305c"
    loft(f, -12, 10, lambda t: 0, high, wide, c, power=1.9)
    poly(f, [(-6, 5), (-4, 14), (-3, 14), (0, 8)], "#ffe98a", edge="#e89a1f")
    for s in (1, -1):
        poly(f, [(2, 5 * s), (5, 11 * s), (7, 11 * s), (10, 3 * s), (9, 0)], rays("#5fb4ff", "#9fdcff"))
    fan(f, 10, 0, 7, 6, "#ffc233", "#33508f", notch=.25)
    f.eyes(3, -5, 2, "#ffe98a")
    f.side_fins(-1, -3, 3, "#ff8a2e", 2)
    return f


def ananasek():
    f = Fish(8)
    def c(x, y, z):
        if (y + z) % 5 == 0 or (y - z) % 5 == 0: return "#d1801c"
        return "#ffd23c" if y > -4 else "#ffe88a"
    ball(f, 0, 0, 0, 6.2, 6.8, 9, c, power=2.3)
    for i, (z, y) in enumerate(((13, 12), (18, 9), (21, 1), (18, -8), (13, -11))):  # its crown is its tail
        poly(f, [(8, 2.5), (z, y + (y > 0)), (z, y - (y < 0)), (8, -2.5), (10.5, y * .3)], "#2f9e44" if i % 2 else "#6fd44a", f.tail,
             at=(-1, 0) if i % 2 else (-2, 1))
    both(f, [(x, y, z) for x in range(1, 6) for y in (-1, 0) for z in range(8 + x, 11 + x)], "#2f9e44", f.tail)
    f.put(-3, -3, 8, 2, 2, 9, "#2f9e44", f.tail)
    poly(f, [(-2, 6), (1, 10), (4, 10), (3, 5)], "#6fd44a")
    wing(f, 5, 4, lambda s: (-2 - s, -2 + s, 2 + s), lambda i, z: "#6fd44a")
    f.eyes(1, -7, 2, "#ffffff")
    spot(f, -2, -7, -1, -6, "#ff9e7a")
    f.put(-2, -3, -9, 1, -3, -9, "#a8501a")
    return f


def papugoryba():
    f = Fish(11)
    def c(t, up, side, x, y, z):
        if z <= -8 and up < -.1: return "#ff8fb0"
        if t < .3 and y in (0, -1): return "#ffd23c"
        if up < -.55: return "#ff9f6a" if (z + y) % 3 else "#ffc08a"
        return "#17a598" if (y + z // 2) % 3 == 0 else "#2fd6c0" if up < .5 else "#1fbcae"
    f.torso(22, 14, 9, .38, c, .4, .3)
    f.put(-2, -3, -13, 1, -1, -11, "#fff6df")  # a beak, to bite off coral
    f.put(-1, -2, -13, 0, -2, -13, "#7a4a3a")
    for i, tone in enumerate(("#ff5a5a", "#ffd23c", "#ff5a5a")):  # and a crest, like a real parrot
        poly(f, [(-8 + i * 3, 5), (-5 + i * 3, 12 - i), (-3 + i * 3, 12 - i), (-5 + i * 3, 6)], tone)
    ridge(f, 1, [2, 2, 3, 2, 3, 2, 2, 1], rays("#ff8fb0", "#5f7fff"))
    ridge(f, 2, [2, 2, 3, 2, 2, 1], rays("#ff8fb0", "#5f7fff"), True)
    wing(f, 4, 5, lambda s: (-1 - s, -4 + s, 1 + 2 * s), lambda i, z: "#ffd23c" if i > 2 else "#ff5a5a")
    f.fork(8, 8, lambda z, y: "#ff8fb0" if abs(y + .5) > z - 8 else "#5f7fff", .5)
    f.eyes(2, -8, 2, "#ffe98a")
    return f


def zolwik():
    f = Fish(-8)
    def c(x, y, z):
        a = abs(x + .5)
        if y < 1: return "#c98a3f"
        if a in (3.5, 2.5) and a == 3.5 or (z + (2 if a > 3 else 0) + 10) % 5 == 0: return "#e9d98a"
        return "#3f9a4a" if (z + (2 if a > 3 else 0) + 10) // 5 % 2 else "#58b85c"
    ball(f, 0, 0, 1, 8.6, 6, 9.6, c, where=lambda x, y, z: y >= 0)
    ball(f, 0, 0, 1, 7.6, 2.6, 8.6, "#fff0b8", where=lambda x, y, z: y < 0)
    skin = lambda x, z: "#4fa858" if noise(x // 2, 0, z // 2, 5) < .3 else "#8fdc7a"
    poly(f, [(6, -6), (17, -13), (19, -10), (16, -5), (9, 0)], skin, at=(0, 1), axis="y", mirror=True)
    poly(f, [(4, 7), (11, 14), (10, 16), (4, 13), (1, 10)], skin, at=(0, 0), axis="y", mirror=True)
    f.put(-1, 0, 10, 0, 0, 14, "#8fdc7a")
    f.put(-2, 0, -11, 1, 2, -8, "#8fdc7a", f.tail)  # it looks around
    ball(f, 0, 2, -13, 3.6, 3.4, 4, "#8fdc7a", f.tail, power=2.6)
    look(f, 4, 2, -15, 2, None, f.tail)
    both(f, [(3, 1, -15), (3, 1, -14)], "#ff9eb0", f.tail)
    for x, z in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):  # a small starfish travels with it
        f.body[x + 3, 6 if abs(x) < 1 else 5, z + 3] = "#ff5a6e"
    return f


def langusta():
    f = Fish(4)
    def c(s, up, side, x, y, z):
        if up < -.5: return "#ffcf9a"
        if s > .45 and z % 4 == 0: return "#fff0b0"
        return "#b32440" if up > .5 else "#e23a4a"
    tube(f, [(-10, 1, 2.6, 2.4), (-5, 1.6, 3.8, 3.2), (1, 1.6, 3.6, 3.1), (6, 1.2, 3, 2.7), (11, 0, 2.5, 2.4), (15, -2.5, 2, 2)], c)
    for turn, tone in ((-1.1, "#e23a4a"), (-.55, "#5f6fe0"), (0, "#e23a4a"), (.55, "#5f6fe0"), (1.1, "#e23a4a")):  # its fan
        x, z = 6 * math.sin(turn), 6 * math.cos(turn)
        for i in range(7):
            f.put(math.floor(x * i / 6) - 1, -5 - i // 2, round(15 + z * i / 6), math.floor(x * i / 6) + 1, -4 - i // 2,
                  round(15 + z * i / 6), "#fff0b0" if i == 6 else tone)
    rod(f, [(2, 2, -10), (3, 6, -15), (5, 13, -23)], .5, "#ff9a5a", mirror=True)
    rod(f, [(1.5, 0, -11), (2.5, -2, -19)], .5, "#ff9a5a", mirror=True)
    both(f, [(1, 4, -11), (1, 5, -12), (1, 5, -13)], "#fff0b0")  # horns
    for i, z in enumerate((-7, -4, -1, 2)):
        rod(f, [(2, -1, z), (6, 0, z - 1 + i), (8, -6, z - 3 + i * 2)], .5, "#5f6fe0", mirror=True)
    f.eyes(3, -10, 2)
    split(f)
    return f


def osmiorniczka():
    f = Fish(0)
    def c(x, y, z):
        return "#ffd0e2" if y < -1 else "#ff7fb2" if noise(x // 3, y // 3, z // 3, 6) < .22 and y > 4 else "#ff9ec4"
    ball(f, 0, 3, 0, 7.4, 7.2, 7.4, c, power=2.2)
    drum(f, "x", 8, 8, 4, 5, 1, "#ff7fb2", mirror=True)
    drum(f, "x", 9.5, 8, 4, 3.4, .5, "#ffd0e2", mirror=True)
    lathe(f, 0, 0, -6, -4, lambda t: 8.6 - 2 * t, "#ff9ec4", f.tail)
    for i in range(8):
        a = (i + .5) * math.pi / 4
        x, z = math.floor(6.6 * math.cos(a)), math.floor(6.6 * math.sin(a))
        f.put(x - 1, -9, z - 1, x + 1, -7, z + 1, "#ffd0e2" if i % 2 else "#ff7fb2", f.tail)
    f.eyes(1, -6, 3, "#ffffff")
    spot(f, -1, -4, 0, -2, "#ff5a8f")
    f.put(-1, -1, -8, 0, 0, -8, "#c23a6e")
    return f


def wstaznik():
    f = Fish(5)
    dots = [(z, 5.2 * math.sin((z + 18) / 38 * math.tau * 1.35 + 2.4), 2.3 - 1.1 * ease((z + 4) / 24), 1.4) for z in range(-17, 21)]
    def c(s, up, side, x, y, z):
        if z < -14: return "#ffd23c"
        return "#8fc8ff" if up < -.4 else "#1f47e0" if z % 6 == 0 else "#2f6bff"
    tube(f, dots, c)
    tube(f, [(z, y, r + 2, 1) for z, y, r, w in dots[4:]],
         lambda s, up, side, x, y, z: None if up < .1 else "#ffd23c" if z % 2 else "#ffb01f", keep=True)
    y = round(dots[0][1])
    f.put(-2, y, -20, 1, y + 1, -17, "#ffd23c")  # an open mouth
    f.put(-2, y - 3, -19, 1, y - 3, -16, "#ffd23c")
    f.put(-1, y - 2, -17, 0, y - 1, -16, "#c23a4a")
    both(f, [(1, y + 2, -20), (1, y + 3, -21), (2, y + 4, -21), (1, y + 4, -22)], "#fff0a0")  # leaves on its nose
    f.eyes(y + 1, -15, 2, "#ffffff")
    split(f)
    return f


def ustnik():
    f = Fish(8)
    def c(x, y, z):
        if z <= -7: return "#eaf8ff"
        if z <= -4: return "#1b2347" if z < -4 or y > 2 else "#5fd0ff"
        if z == -3: return "#5fd0ff"
        return "#ffd93c" if (y * 3 - z + 60) % 9 < 4 else "#2f6fe8"
    ball(f, 0, 0, 0, 3.3, 9.4, 8.8, c)
    for s in (1, -1):  # fins like the ends of a scarf
        poly(f, [(-3, 7 * s), (1, 11 * s), (8, 13 * s), (19, 19 * s), (13, 11 * s), (9, 7 * s), (7, 1 * s), (0, 5 * s)],
             lambda z, y: "#2f6fe8" if (y * 3 - z + 60) % 9 < 5 else "#1f4bc0", edge="#ffb01f" if s > 0 else "#ff7a3c")
    f.put(-1, -1, -11, 0, 0, -9, "#ffb01f")
    fan(f, 8, 0, 7, 5, "#ffb01f", "#ffe98a")
    f.side_fins(-2, -2, 5, "#ffd93c", 3)
    f.eyes(2, -6, 2, "#ff9a2e")
    return f


def skrzydlica():
    f = Fish(8)
    stripes = ("#c4342a", "#c4342a", "#fff1e0", "#8a1f26", "#fff1e0")
    def c(t, up, side, x, y, z):
        return "#ffd9bd" if up < -.75 else stripes[(z + (abs(y) > 2) + 20) % 5]
    f.torso(18, 11, 6, .36, c, .6, .3)
    for i, (z, high) in enumerate(((-7, 9), (-5, 12), (-3, 13), (-1, 12), (1, 10), (3, 7))):  # poison spines
        f.put(-1, 3, z, 0, 3 + high, z, "#fff1e0" if i % 2 else "#e8553f")
        f.put(-1, 4 + high, z + 1, 0, 5 + high, z + 1, "#8a1f26")
    f.put(-1, 4, -6, 0, 7, 3, "#c4342a")
    for up in (1, -1):  # two fans on every side
        wing(f, 3, 9, lambda s: (up * 9 * s - 1, -3 + s * 4, 2 + s * 4 + 3 * (round(s * 8) % 2)),
             lambda i, z: ("#c4342a", "#fff1e0")[i % 2])
    poly(f, [(2, -4), (4, -10), (7, -9), (7, -2)], rays("#c4342a", "#fff1e0"))
    fan(f, 8, 0, 8, 6, rays("#fff1e0", "#e8553f"), "#8a1f26")
    both(f, [(2, 5, -7), (3, 6, -7), (3, 7, -8), (2, -4, -8), (2, -5, -9)], "#8a1f26")
    f.eyes(1, -7, 2, "#ffc93c")
    return f


def mandaryn():
    f = Fish(7)
    def wave(z, y):
        v = math.sin(z * .75 + 1.9 * math.sin(y * .75 + 1))
        return "#ff7a1f" if v > .45 else "#152a8f" if v > .1 else "#17c9a0" if v < -.7 else "#2f8fff"
    def c(t, up, side, x, y, z):
        return "#ffe14a" if t < .28 and up < -.2 else wave(z, y)
    f.torso(16, 13, 9, .4, c, .5, .34)
    poly(f, [(-4, 4), (-5, 13), (-3, 14), (0, 10), (3, 10), (7, 7), (7, 1)], lambda z, y: wave(y, z), edge="#ff7a1f")
    poly(f, [(1, -4), (1, -9), (5, -9), (7, -1)], "#2f8fff", edge="#ff7a1f")
    wing(f, 4, 6, lambda s: (-3 - 2 * s, -5 + s, 1 + 3 * s), lambda i, z: "#ff7a1f" if i == 5 or z == -4 else "#17c9a0")
    poly(f, [(-6, -4), (-7, -9), (-2, -10), (-1, -4)], "#17c9a0", at=(2, 2), edge="#ff7a1f", mirror=True)
    fan(f, 7, 0, 7, 6, lambda z, y: "#ff7a1f" if y % 3 == 0 else "#2f8fff", "#152a8f")
    f.eyes(3, -6, 2, "#ff5a3c")
    f.put(-2, -2, -9, 1, -2, -8, "#ff7a1f")
    return f


def lisciasty():
    f = Fish(7)
    def c(s, up, side, x, y, z):
        if up < -.3: return "#fff0a0"
        return "#c98a1f" if int(s * 40) % 4 == 0 else "#a8c93c" if up > .35 else "#e0d048"
    tube(f, [(-10, 8, 2, 1.8), (-7, 5, 1.9, 1.7), (-5, 1.5, 2.5, 2), (0, .5, 3.4, 2.6), (4, 0, 2.8, 2.2), (8, -1.5, 1.8, 1.5),
             (13, -3.5, 1.3, 1), (17, -7, 1.1, 1), (15, -10.5, 1, 1), (12.5, -9.5, 1, 1)], c)
    tube(f, [(-9, 8, 2.7, 2.4), (-13, 8.2, 2, 1.8), (-15, 8, 1.2, 1), (-21, 8, 1.2, 1), (-22, 8, 1.8, 1.2)],
         lambda s, up, side, x, y, z: "#c98a1f" if s > .9 else "#e0d048")
    leaf, vein = "#4fae4a", "#b7e05a"
    for shape in ([(-9, 10), (-11, 15), (-8, 19), (-6, 14), (-7, 10)], [(-5, 4), (-2, 11), (3, 14), (1, 8), (-3, 3)],
                  [(2, 3), (6, 9), (12, 10), (8, 5), (4, 1)], [(-6, 1), (-11, -3), (-13, -8), (-8, -7), (-4, -1)],
                  [(-1, -2), (-3, -8), (1, -14), (3, -8), (2, -2)], [(8, 0), (12, 4), (18, 4), (13, 0), (10, -2)],
                  [(8, -2), (6, -8), (9, -12), (11, -7), (10, -3)], [(16, -5), (21, -3), (23, -7), (18, -8)]):
        poly(f, shape, lambda z, y: vein if (z + y) % 4 == 0 else leaf, edge="#2f8a44")
    f.eyes(8, -11, 2, "#ffffff")
    split(f)
    return f


def bokser():
    f = Fish(-2)
    def c(x, y, z):
        if y < -1: return "#fff1df"
        return "#6e3a2a" if (z + abs(x) // 3) % 5 == 0 else "#ffb58a" if (z + abs(x) // 3) % 5 in (1, 2) else "#fff1df"
    ball(f, 0, 0, 4, 8, 4.6, 6.4, c, power=2.4)
    for x in (-5, 3):
        f.put(x, 4, -1, x + 1, 6, 0, "#ffb58a")
        f.put(x, 7, -2, x + 1, 8, 0, EYE)
        f.body[x + (x > 0), 8, -2] = SHINE
    for i, z in enumerate((2, 5, 8)):
        both(f, [(x, 1, z + i) for x in range(7, 11)] + [(x, 2, z + i) for x in range(7, 11)], "#ffb58a")
        both(f, [(x, y, z + i) for x in (11, 12) for y in range(-2, 3)], "#6e3a2a")
        both(f, [(12, y, z + i) for y in range(-6, -2)], "#ffb58a")
    for side, y, z in ((1, 7, -9), (-1, -1, -13)):  # one glove up, one in front: a boxer never lets go of them
        x = side * 6.5
        rod(f, [(x * .8, 0, -1), (side * 9, 0, -4), (x, y - 1, z + 5)], 1.3, "#ffb58a", f.tail)
        ball(f, x, y, z, 3.8, 4.2, 4.6, "#e8232f", f.tail, power=3)
        ball(f, x - side * 3.4, y + 1.4, z + 1, 1.6, 2, 2.4, "#c4141f", f.tail, power=4)
        f.put(math.floor(x) - 1, math.floor(y) + 4, z - 3, math.floor(x) + 1, math.floor(y) + 4, z - 2, "#ff9a9a", f.tail)
        drum(f, "z", x, y - .5, z + 4.8, 3, 1, "#ffffff", f.tail)
    return f


def perloplaw():
    f = Fish(-2)
    for y, r, tone in ((-7, 7, "#7a4fa8"), (-6, 9.6, "#b08ad8"), (-5, 11, "#7a4fa8"), (-4, 11.6, "#b08ad8")):  # a bowl
        lathe(f, 0, -1, y, y, lambda t: r, tone)
    lathe(f, 0, -1, -3, -3, lambda t: 11.6, lambda x, y, z: "#7a4fa8" if math.hypot(x + .5, z + 1.5) > 10 else "#ff9ec4")
    lathe(f, 0, -1, -2, -2, lambda t: 9, "#ffc4da")
    for z, wide, hole, tone in ((8, 11.6, 9.8, "#ff9ec4"), (9, 11, 8.6, "#7a4fa8"), (10, 10, 6.6, "#b08ad8"), (11, 8.4, 0, "#7a4fa8")):
        for x in range(-12, 12):  # the upper half stands open behind it
            for y in range(-3, 20):
                r, lean = math.hypot(x + .5, y + .5 - 7.4), max(0, y) // 4
                if hole <= r <= wide:
                    f.body[x, y, z + lean] = tone
                    if z == 11 or z == 10 and r < 8.6 or z == 9 and r < 9.8:
                        f.body.setdefault((x, y, z + lean - 1), "#eaf6ff" if r < 6 else "#ffd3e6")
    ball(f, 0, 3, -2, 5.2, 5.2, 5.2, lambda x, y, z: "#ffffff*9" if y > 1 else "#ffdfee*8", f.tail, power=2.3)
    look(f, 5, 3, -5, 2, None, f.tail)
    both(f, [(4, 1, -5), (4, 1, -4)], "#ff8fb8", f.tail)
    f.put(-1, 1, -8, 0, 1, -7, "#c23a6e", f.tail)
    return f


def samoglow():
    f = Fish(6)
    def c(x, y, z):
        if y > 3 and noise(x, y // 2, z // 2, 13) < .16: return "#eaf6ff"
        return "#4f7492" if y > 5 else "#7fa6c0" if y > -2 else "#b9d2e0" if y > -6 else "#eaf3f7"
    ball(f, 0, 0, -2, 4, 11, 11, c, power=2.2, where=lambda x, y, z: z < 6)
    for s in (1, -1):  # it swims with these two, it has no real tail
        poly(f, [(2, 7 * s), (6, 21 * s), (9, 22 * s), (10, 18 * s), (9, 5 * s), (6, 3 * s)], "#5f86a4", f.tail, edge="#3f6480")
    poly(f, [(6, 9), (9, 8), (8, 6), (10, 4), (9, 2), (11, 0), (9, -2), (10, -4), (8, -6), (9, -8), (6, -9)], "#7fa6c0", f.tail,
         at=(-2, 1), edge="#4f7492")
    f.put(-2, -2, -15, 1, 0, -13, "#b9d2e0")
    f.put(-1, -1, -15, 0, -1, -15, "#7a2f3f")
    f.side_fins(-1, -3, 5, "#4f7492", 4)
    f.eyes(2, -8, 2, "#ffffff")
    spot(f, 4, -9, 4, -6, "#3f6480")  # a sleepy eyelid
    both(f, [(4, -5, z) for z in range(-3, 2)] + [(4, -4, z) for z in (-2, -1, 0)], "#ffd23c")  # a small friend cleans it
    both(f, [(4, -4, 2), (4, -6, 2)], "#ff9a2e")
    both(f, [(5, -4, -2)], EYE)
    return f


def bojownik():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        if t < .24: return "#1b3f6e"
        return "#8ff5d8" if (y + z) % 4 == 0 else "#17a898" if up > .3 else "#1fcfb4" if up > -.5 else "#3f6fe0"
    f.torso(20, 9, 6, .4, c, .62, .32)
    def veil(z, y):
        r, a = math.hypot(z - 6, y), math.degrees(math.atan2(y, z - 6))
        k = abs((a / 27 + .5) % 1 - .5) * 27 * math.pi / 180 * r
        if 8 < r < 13.4:  # the eyes of a peacock
            d = math.hypot(k, r - 10.6)
            if d < 1.1: return "#1b2a8f"
            if d < 2.2: return "#3fb4ff"
            if d < 3: return "#ffc93c"
        if r > 15.4: return "#ffc93c"
        return "#0f8f86" if int(a / 9 + 40) % 2 else "#1fbf9f"
    rim = [(6 + 17 * math.cos(math.radians(a)), 17 * math.sin(math.radians(a))) for a in range(-78, 79, 13)]
    poly(f, [(8, 2), *reversed(rim), (8, -2)], veil, f.tail)
    poly(f, [(-3, 3), (-2, 10), (3, 14), (8, 13), (8, 2)], lambda z, y: "#3f6fe0" if z % 2 else "#1fbf9f", edge="#ffc93c")
    poly(f, [(-4, -3), (-4, -9), (1, -14), (8, -14), (8, -1)], lambda z, y: "#3f6fe0" if z % 2 else "#1fbf9f", edge="#ffc93c")
    rod(f, [(1.5, -3, -5), (2, -12, -3)], .5, "#ffc93c", mirror=True)
    f.side_fins(-1, -4, 5, "#ffc93c", 3)
    for i, z in enumerate((-7, -5, -3)):  # the little crown of a peacock
        f.put(-1, 3, z + 1, 0, 6 + i % 2, z + 1, "#17a898")
        f.put(-1, 7 + i % 2, z, 0, 8 + i % 2, z + 1, "#3fb4ff")
    f.eyes(1, -8, 2, "#ffe98a")
    return f


def rafogrzbiet():
    f = Fish(12)
    def c(t, up, side, x, y, z):
        if y > 3: return "#4fa06a"
        if y < -3: return "#ffe3b8"
        return "#5ff5e0*12" if y in (0, 1) and z % 5 in (0, 1) and z > -5 and side > .5 else "#96749f"
    size = lambda t: max(bump(round(t * 14) / 14, .38, .42), .3 if t > .38 else 0)
    loft(f, -14, 13, lambda t: 0, lambda t: 7.4 * size(t), lambda t: 5.9 * size(t), c, power=3)
    split(f)
    red, blue = "#ff4f5f", "#4fa8ff"
    for x, points in ((-3, [(-3, 6, -7), (-3, 12, -8)]), (-3, [(-3, 9, -7), (-5, 14, -4)]), (-3, [(-3, 10, -8), (-2, 15, -11)]),
                      (-3, [(-3, 12, -8), (-4, 17, -8)])):  # red coral
        rod(f, [(x + dx, y, z) for x, y, z in points for dx in (0,)], .5, red)
        rod(f, [(x + 1, y, z) for x, y, z in points], .5, red)
    ball(f, 3, 8, -3, 3.6, 3.4, 3.6, lambda x, y, z: "#ff9ed0" if x % 3 else "#d95fa0", power=3)  # brain coral
    for x, z, high, tone in ((-4, 2, 13, blue), (-1, 4, 16, "#7fc6ff"), (-4, 5, 10, "#7fc6ff")):  # sponges like chimneys
        f.put(x, 5, z, x + 2, high, z + 2, tone)
        f.body[x + 1, high, z + 1] = "#1b3f8f"
    f.put(2, 5, 6, 3, 10, 7, "#e89a2f")
    ball(f, 3, 11.5, 7, 4.6, .6, 4.6, "#ffc24a", power=3)  # table coral
    for i, (x, z) in enumerate(((1, -10), (2, -9), (0, -8), (3, -7), (1, -6), (3, -9))):  # an anemone, and who lives in it
        f.put(x, 5, z, x, 9 + i % 3, z, "#8ff06a" if i % 2 else "#ffb3e6")
    f.put(1, 13, -3, 2, 15, 1, lambda x, y, z: "#ffffff" if z in (-2, 1) else "#ff8f33")
    f.put(1, 13, 2, 2, 16, 2, "#ff8f33")
    both(f, [(x + 1, 15, -3) for x in (1,)], EYE)
    f.body[3, 14, -3] = f.body[0, 14, -3] = EYE
    fan(f, 12, 0, 9, 9, lambda z, y: "#d95fd0" if y % 3 else "#8f3fae", "#ffb3e6")
    poly(f, [(2, -5), (4, -12), (9, -11), (10, -2)], lambda z, y: "#d95fd0", edge="#ffb3e6")
    wing(f, 6, 6, lambda s: (-2 - 2 * s, -4 + s, 3 + 3 * s), lambda i, z: "#ffb3e6" if i == 5 else "#d95fd0")
    for i, z in enumerate((-12, -10, -8)):  # a beard of seaweed
        both(f, [(1 + i, y, z) for y in range(-10 + i, -4)], "#4fa06a")
    f.eyes(1, -11, 3, "#ffc93c")
    spot(f, 5, -12, 5, -8, "#4fa06a")
    f.put(-4, -3, -15, 3, -3, -13, "#5f4569")
    for dy, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        spot(f, -1 + dy, 3 + dz, -1 + dy, 3 + dz, "#ffb01f")
    return f


def perlowysmok():
    f = Fish(9)
    line = [(-14, 8, 2.6, 2.4), (-11, 5, 2.7, 2.5), (-8, 0, 3, 2.7), (-3, -4.5, 3.2, 2.9), (2, -4, 3.2, 2.8), (5, 0, 3, 2.6),
            (8, 4.5, 2.7, 2.4), (13, 6, 2.2, 2), (17, 3, 1.7, 1.6), (20, -1, 1.2, 1.1)]
    tube(f, line, lambda s, up, side, x, y, z: "#ffc9dc" if up < -.35 else "#ffffff", power=5)
    tube(f, [(z, y, r + 1.9, 1) for z, y, r, w in line], lambda s, up, side, x, y, z: "#ff7fb2" if up > .45 else None, keep=True)
    for z, y in ((-9, 7), (-6, 2), (-1, 1), (3, 3), (6, 9), (11, 11), (16, 9)):  # golden thorns along its back
        f.put(-1, y, z, 0, y + 1, z + 1, "#ffc93c", f.tail if z > 8 else None)
    ball(f, 0, 9, -16, 3.6, 3.6, 4.2, "#ffffff", power=5)  # its head
    f.put(-3, 7, -22, 2, 9, -19, "#ffffff")
    f.put(-3, 10, -23, 2, 10, -21, "#ffc9dc")
    f.put(-2, 5, -21, 1, 5, -17, "#ffc9dc")
    f.put(-2, 6, -21, 1, 6, -18, "#c23a5e")
    both(f, [(2, 6, -21), (2, 6, -19)], "#ffffff")
    for x in (-4, 3):  # antlers, and whiskers that hang from its nose
        f.put(x, 12, -14, x, 20, -13, "#ffc93c")
        f.put(x, 15, -17, x, 15, -15, "#ffc93c")
        f.put(x, 16, -17, x, 17, -17, "#ffc93c")
        f.put(x, 18, -12, x, 18, -10, "#ffc93c")
        f.put(x, 19, -10, x, 21, -10, "#ffc93c")
        f.put(x, 2, -23, x, 8, -23, "#ffb01f")
        f.put(x, 1, -22, x, 1, -19, "#ffb01f")
    poly(f, [(-14, 12), (-11, 17), (-10, 13), (-7, 14), (-9, 9), (-6, 8), (-11, 5), (-14, 7)], "#ff7fb2", at=(-3, 2), edge="#ffc93c")
    f.eyes(9, -17, 2, "#3fe0c0")
    ball(f, 0, -5, -14, 3.6, 3.6, 3.6, "#fff4fb*15", power=3)  # the pearl it guards
    for x in (-4, 3):
        f.put(x, -2, -13, x, -1, -8, "#ffc9dc")
        f.put(x, -4, -14, x, -2, -14, "#ffb01f")
        f.put(x, -4, -12, x, -3, -12, "#ffb01f")
        f.put(x, -10, 2, x, -6, 3, "#ffc9dc")
        f.put(x, -11, 0, x, -11, 3, "#ffb01f")
    split(f)
    for shape, tone in (([(18, 1), (23, 6), (23, 10), (17, 6)], "#ffc93c"), ([(19, 1), (23, -1), (23, 4), (19, 3)], "#ff7fb2"),
                        ([(18, 0), (22, -8), (23, -4), (21, 1)], "#ffc93c")):
        poly(f, shape, tone, f.tail, at=(-2, 1))
    return f


FISH = {"blazenek": blazenek, "pokolec": pokolec, "chetonik": chetonik, "kosterka": kosterka, "trabka": trabka,
        "rozgwiazda": rozgwiazda, "jezowiec": jezowiec, "rogatnica": rogatnica, "ananasek": ananasek,
        "papugoryba": papugoryba, "zolwik": zolwik, "langusta": langusta, "osmiorniczka": osmiorniczka,
        "wstaznik": wstaznik, "ustnik": ustnik, "skrzydlica": skrzydlica, "mandaryn": mandaryn, "lisciasty": lisciasty,
        "bokser": bokser, "perloplaw": perloplaw, "samoglow": samoglow, "bojownik": bojownik,
        "rafogrzbiet": rafogrzbiet, "perlowysmok": perlowysmok}
