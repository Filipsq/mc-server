"""Wielkie Łowisko: the 24 animals of Zamarznięty Fiord: ice, snow, fur and warm lights under the ice."""
import math

from lowisko import EYE, SHINE, bump, noise
from lowisko_fish import both, ease, fin, rays
from lowisko_fish_kit import cap, hang, look
from lowisko_fish_soft import Soft as Fish
from lowisko_fish_soft import ball, drum, fan, hump, lathe, loft, poly, ridge, rod, soft, split, spot, strip, tube, wing

ICE, SNOW = "#bfe9ff~120", "#ffffff"
AURORA = ("#5ff5a0*12", "#46e0d0*12", "#5fb0ff*12", "#9a86ff*12", "#ff86dc*12")


def karmazyn():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        if up < -.55: return "#ffc2a8"
        return "#b81f2a" if up > .25 and (z + 20) % 6 < 2 else "#ee4a3c" if up > -.1 else "#ff7a62"
    f.torso(19, 13, 8, .36, c, .5, .28)
    for i, high in enumerate((4, 6, 7, 6, 6, 5, 4)):  # a comb of spines
        z = -5 + i * 2
        f.put(-1, 3, z, 0, 5 + high, z, "#ffd9c4")
        f.put(-1, 3, z + 1, 0, 3 + high, z + 1, "#ee4a3c")
    poly(f, [(2, -4), (4, -9), (7, -8), (8, -2)], rays("#ee4a3c", "#ffd9c4"))
    wing(f, 4, 5, lambda s: (-2 - 2 * s, -3 + s, 2 + 2 * s), lambda i, z: "#ffd9c4" if i == 4 else "#ee4a3c")
    fan(f, 9, 0, 7, 6, "#ee4a3c", "#ffd9c4")
    f.eyes(1, -7, 3, "#ffd25e")
    f.put(-2, -3, -10, 1, -2, -8, "#ff7a62")
    return f


def tasza():
    f = Fish(7)
    ball(f, 0, 0, 0, 6.6, 7.2, 8, lambda x, y, z: "#ffb58a" if y < -4 else "#4fb3a6" if y < 3 else "#3a978f", power=2.4)
    for y, tone in ((4, "#ffd36e"), (0, "#a9efe0"), (-4, "#ffd36e")):  # rows of knobs
        for z in (-3, 0, 3, 6):
            xs = [x for (x, b, c) in f.body if b == y and c == z]
            if xs:
                both(f, [(max(xs) + 1, y, z)], tone)
    for z in (-4, -1, 2, 5):
        f.put(-1, 6, z, 0, 8 if z > -4 else 7, z, "#ffd36e")
    f.put(-3, -9, -5, 2, -8, 0, "#ff8f7a")  # with this it holds on to a stone
    f.put(-2, -3, -10, 1, -1, -8, "#ff8f7a")
    f.put(-1, -2, -10, 0, -2, -10, "#8a2f3a")
    f.put(-1, -2, 7, 0, 1, 8, "#4fb3a6", f.tail)
    fan(f, 8, 0, 5, 4.5, "#4fb3a6", "#a9efe0")
    f.side_fins(-1, -2, 4, "#a9efe0", 3)
    f.eyes(1, -6, 3, SNOW)
    return f


def igla():
    f = Fish(13)
    def c(t, up, side, x, y, z):
        return "#eafaff" if up < -.3 else "#2f7fc0" if up > .35 else "#8fd4f7" if z % 4 else "#ffffff"
    loft(f, -9, 13, lambda t: 0, lambda t: 2.6 - 1.4 * ease((t - .5) * 2), lambda t: 2.4 - 1.2 * ease((t - .5) * 2), c)
    f.put(-2, -1, -14, 1, 1, -10, "#8fd4f7")
    f.put(-1, 0, -23, 0, 0, -15, ICE)
    f.put(-1, -1, -19, 0, -1, -15, "#eafaff")
    for z in (2, 5, 8, 11):  # ice has grown on it
        f.put(-1, 2, z, 0, 5 - z // 4, z, ICE)
        f.put(-1, -5 + z // 4, z, 0, -2, z, ICE)
    f.side_fins(0, -6, 4, "#2f7fc0", 3)
    f.fork(8, 6, rays("#2f7fc0", "#8fd4f7", 1), .7)
    f.eyes(0, -9, 2, "#ffd25e")
    return f


def szprotka():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        return "#2f5f9a" if up > .45 else "#ffffff" if up < -.5 else "#a9c8e6" if (y + z) % 3 else "#d9ebf9"
    f.torso(18, 9, 6, .4, c, .62, .24)
    ball(f, 0, -.5, -2.5, 4.4, 5.6, 1.6, lambda x, y, z: "#ffffff" if (abs(x) + y + 20) % 4 == 0 else "#e8323c", power=2.4)
    end = [(3.4, 4.4, -2), (3.8, 6.8, 1), (3.4, 8.6, 4), (3.6, 9.2, 7), (3.2, 8.6, 10), (3.4, 7.4, 12.4), (3.2, 7, 14.4)]  # it flies behind it
    for i, (a, b) in enumerate(zip(end, end[1:])):
        strip(f, f.body, a, b, 3.4 - i * .1, 1.5 - i % 2 * .1, "#ffffff" if i % 2 else "#e8323c")
    poly(f, [(1, -3), (3, -7), (6, -6), (7, -2)], "#5f8fc4")
    f.fork(7, 6, rays("#2f5f9a", "#5f8fc4", 1), .6)
    f.eyes(0, -7, 2, "#ffe08a")
    f.put(-1, -2, -10, 0, -2, -9, "#ff9eb0")
    return f


def kostka():
    f = Fish(7)
    def c(t, up, side, x, y, z):
        return "#ffd9a0" if up < -.4 else "#ff8a2e" if z % 5 else "#ffffff"
    f.torso(16, 9, 6, .42, c, .62, .3)
    f.eyes(0, -6, 2, "#ffffff")
    poly(f, [(-3, 3), (0, 6), (4, 5), (5, 2)], "#ff6a1f")
    f.put(-1, -1, 7, 0, 0, 8, "#ff8a2e", f.tail)
    fan(f, 8, 0, 7, 6, "#ff8a2e", "#ff6a1f")
    for x in range(-8, 8):  # the ice around it, with rime on the edges
        for y in range(-8, 8):
            for z in range(-10, 7):
                rim = (x in (-8, 7)) + (y in (-8, 7)) + (z in (-10, 6))
                if rim and (x, y, z) not in f.body and not (z == 6 and -4 <= y <= 3 and -2 <= x <= 1):
                    f.body[x, y, z] = "#f4fcff" if rim > 1 else "#bfe9ff~48"
    for x, y, z in ((-9, 3, -2), (8, -4, 1), (8, 4, -6)):
        f.put(x, y, z, x, y, z + 2, "#f4fcff")
    return f


def golec():
    f = Fish(10)
    def c(t, up, side, x, y, z):
        if 2 <= z <= 8: return "#ffffff" if y % 4 < 2 else "#2f7fe0"  # it wears trunks, it is a Golec after all
        return "#ffd9c4" if up < -.5 else "#ff9a86" if up < .4 else "#e87a72"
    f.torso(22, 11, 7, .36, c, .5, .32)
    f.put(-4, 1, 1, 3, 3, 1, "#ffd23c")
    f.put(-4, -3, 1, 3, 0, 1, "#ffd23c")
    hump(f, -6, 0, 4, "#c95a5f")
    for z in (3, 4, 5, 6, 7):
        both(f, [(3, -6, z), (3, -5, z), (2, -5, z), (2, -6, z)], "#2f7fe0" if z % 2 else "#ffffff")
    wing(f, 3, 5, lambda s: (-1 - s, -5 + s, -1 + s), lambda i, z: "#e87a72")
    f.fork(7, 7, rays("#c95a5f", "#ff9a86", 1), .5)
    f.eyes(1, -9, 2, "#ffffff")
    spot(f, -2, -8, -2, -7, "#ff5a6e")
    f.put(-1, -2, -12, 0, -2, -10, "#8a2f3a")
    return f


def soplowka():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        return "#dff4ff" if up < -.4 else "#1f4f8f" if up > .3 else "#2f77b8" if (z + y) % 4 else "#5fb4e8"
    f.torso(20, 11, 8, .4, c, .5, .28)
    hang(f, lambda x, z: x in (-3, -1, 1, 2) and z % 2 and z < 8, lambda x, z: 3 + 6 * noise(x, 0, z, 3) - abs(z) / 4, ICE)
    cap(f, lambda x, z: -7 <= z <= 7 and abs(x + .5) < 4, SNOW)
    for x, z, high in ((-1, -5, 4), (0, -2, 6), (-1, 1, 5), (0, 4, 4)):
        f.put(x - 1, 5, z, x, 5 + high, z, ICE)
    f.side_fins(-1, -5, 4, "#5fb4e8", 4)
    fan(f, 9, 0, 8, 6, "#5fb4e8", "#dff4ff", notch=.2)
    f.eyes(1, -8, 2, "#ffe08a")
    f.put(-2, -2, -11, 1, -2, -9, "#173a6b")
    return f


def szklana():
    f = Fish(8)
    bone = "#ffffff"
    f.put(-1, 0, -6, 0, 0, 8, bone)  # one can see its bones, and its heart
    for z in (-3, -1, 1, 3, 5):
        high = 5 - abs(z) // 2
        f.put(-1, -high, z, 0, high, z, bone)
    f.put(-1, -4, -4, 0, -2, -4, "#ff3f5a*13")
    f.put(-1, -3, -5, 0, -2, -5, "#ff3f5a*13")
    ball(f, 0, 0, 0, 3.6, 8, 9.4, "#4fc4ff~62", keep=True)
    ball(f, 0, 0, -7, 3, 4, 3, "#dff9ff", power=2.4)
    for s in (1, -1):
        poly(f, [(-2, 7 * s), (3, 12 * s), (9, 11 * s), (8, 3 * s)], "#a5ecff~175", edge="#dff9ff")
    f.put(-1, -1, 8, 0, 0, 9, bone, f.tail)
    fan(f, 9, 0, 8, 7, "#a5ecff~175", "#dff9ff")
    f.eyes(0, -8, 2, "#ffffff")
    return f


def lyzwiarka():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        return "#ffe3f4" if up < -.45 else "#b98aff" if up > .35 else "#cfa8ff"
    f.torso(18, 11, 7, .4, c, .55, .28)
    drum(f, "z", 0, 0, 1.5, 7.4, 1, lambda x, y, z: "#ffffff" if (x + y) % 4 == 0 else "#ff7fc0")  # a skirt for the show
    drum(f, "z", 0, 0, 3, 6.4, .5, "#ffc2e6")
    for z in (-6, 3):  # ice skates
        f.put(-2, -8, z, 1, -5, z + 2, "#ffffff")
        f.put(-2, -8, z - 2, 1, -7, z - 1, "#ffffff")
        f.put(-1, -9, z - 1, 0, -9, z + 2, "#8fa6bd")
        f.put(-1, -10, z - 4, 0, -10, z + 4, "#dfeaf4")
        f.put(-2, -6, z - 1, 1, -6, z - 1, "#ff7fc0")
    poly(f, [(-5, 4), (-4, 8), (-1, 9), (0, 4)], "#b98aff", edge="#ffe3f4")
    fan(f, 8, 0, 8, 7, "#cfa8ff", "#ffe3f4", notch=.3)
    f.eyes(1, -7, 2, "#ffffff")
    for z in (-7.6, -6, -4.4):  # eyelashes
        strip(f, f.body, (3, 3.8, z * .6 - 2.4), (4.4, 6, z), .8, .6, "#5f3a9a", (-1, 1, 0), mirror=True)
    spot(f, -1, -7, -1, -6, "#ff7fc0")
    return f


def lodowka():
    f = Fish(7)
    def c(x, y, z):
        if y in (3,) or z == 5 and x in (-7, 6): return "#9fb6c8"  # two doors
        return "#f7fbff" if y > -8 else "#c3d3e0"
    ball(f, 0, 0, 0, 6.6, 10.4, 7.4, c, power=9)
    for x in (-8, 7):
        f.put(x, -3, 3, x, 1, 3, "#5f7488")  # handles
        f.put(x, 5, 3, x, 8, 3, "#5f7488")
        f.put(x, -7, -5, x, -6, -4, "#ff4f5f")  # and magnets
        f.put(x, -4, 0, x, -3, 1, "#ffc93c")
        f.put(x, -7, 1, x, -5, 1, "#3fae5f")
        f.put(x, -6, 0, x, -6, 2, "#3fae5f")
    f.eyes(-1, -6, 3, "#cfe4f2")
    f.put(-3, -5, -9, 2, -4, -8, "#ff9eb0")
    cap(f, lambda x, z: noise(x // 3, 0, z // 3, 8) < .75, SNOW)
    hang(f, lambda x, z: abs(x + .5) == 5.5 and z in (-5, 5), lambda x, z: 2, "#5f7488")
    f.put(-1, -2, 7, 0, 1, 9, "#8fd4f7", f.tail)
    fan(f, 9, 0, 8, 7, "#5fb4e8", "#dff4ff", notch=.2)
    poly(f, [(-2, 9), (0, 15), (4, 14), (4, 9)], "#5fb4e8", edge="#dff4ff")
    wing(f, 7, 4, lambda s: (-2 - s, -2 + s, 1 + s), lambda i, z: "#5fb4e8")
    return f


def zebacz():
    f = Fish(7)
    high = lambda t: 5.6 + 1.2 * ease(t / .2) if t < .25 else 6.8 - 5 * ease((t - .25) / .75)
    wide = lambda t: 4.6 if t < .3 else 4.6 - 3.2 * ease((t - .3) / .7)
    def c(t, up, side, x, y, z):
        if y in (-3, -2) and z < -9: return "#5a1f2f"
        if up < -.5: return "#cfdfe8"
        return "#2f4a66" if (z + 40) % 6 < 2 and z > -8 else "#6f93b0"
    loft(f, -16, 20, lambda t: 0, high, wide, c, power=2.6)
    for z in range(-16, -9, 2):  # what a smile
        for side in (-1, 1):
            xs = [x for (x, y, b) in f.body if y == -2 and b == z and (x >= 0) == (side > 0)]
            x = max(xs) if side > 0 else min(xs)
            f.put(x, -2, z, x + side * (side > 0), -2, z, SNOW) if side > 0 else f.put(x - 1, -2, z, x, -2, z, SNOW)
            f.body[x, -3, z + 1] = SNOW
    for x in (-3, -1, 0, 2):
        f.put(x, -4 + (x % 2), -18, x, -1, -17, SNOW)
    f.put(-4, -4, -17, 3, -2, -15, "#5a1f2f")
    ridge(f, -8, [2, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2], rays("#4a6d8c", "#8fb0c8"))
    ridge(f, 2, [2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2], rays("#4a6d8c", "#8fb0c8"), True)
    wing(f, 4, 5, lambda s: (-3 - s, -8 + s, -4 + 2 * s), lambda i, z: "#8fb0c8")
    f.eyes(2, -13, 2, "#ffe08a")
    spot(f, 5, -14, 5, -11, "#2f4a66")
    split(f)
    fin(f, lambda z, y: 20 <= z <= 22 and abs(y + .5) < 3.5 - abs(z - 21), "#8fb0c8", f.tail)
    return f


def krabsniezny():
    f = Fish(-5)
    ball(f, 0, 6, 1, 6.6, 3.6, 5.6, lambda x, y, z: "#ffe3cf" if y < 5 else "#ff8a4f", power=2.6)
    cap(f, lambda x, z: math.hypot(x + .5, z - .5) < 5 and noise(x // 2, 0, z // 2, 4) < .8, SNOW)
    for root, knee, foot in ((-3, -7, -13), (0, -2, -4), (3, 4, 6), (5, 9, 16)):  # very long legs
        way = [(5, 6.6, root + 1), (10, 11, knee + 1)] + [(10 + 2.4 * u, 11 - 24 * u, knee + 1 + (foot - knee) * u) for u in (.45, .72, 1)]
        for i, (a, b) in enumerate(zip(way, way[1:])):
            rod(f, [a, b], (1.05, 1, .95, .8)[i], ("#ff8a4f", "#ff9d66", "#ffffff", "#d95f33")[i], mirror=True)
    for x in (-4, 2):
        f.put(x, 7, -7, x + 1, 9, -5, "#ff8a4f")
        f.put(x, 10, -8, x + 1, 11, -6, EYE)
        f.body[x + (x > 0), 11, -8] = SHINE
    f.put(-2, 4, -6, 1, 4, -5, "#8a2f1f")
    rod(f, [(4, 5, -4), (7, 2, -8), (5, -2, -12)], 1, "#ff8a4f", f.tail, mirror=True)
    both(f, [(x, y, z) for x in (3, 4, 5, 6) for y in (-5, -4, -3) for z in range(-16, -11)], "#ff8a4f", f.tail)
    both(f, [(x, y, z) for x in (3, 6) for y in (-5, -4, -3) for z in range(-19, -16)], "#ffffff", f.tail)
    return f


def kalmar():
    f = Fish(5)
    def c(t, up, side, x, y, z):
        return "#ffffff" if up < -.5 else "#9a8fe8" if up > .35 else "#c3bcff"
    loft(f, -19, 2, lambda t: 0, lambda t: 1 + 4.4 * ease(t * 1.5), lambda t: 1 + 4 * ease(t * 1.5), c)
    for y, z in ((1, -13), (-2, -10), (2, -8), (0, -5), (-2, -3), (2, -2)):  # it glows in the dark
        spot(f, y, z, y, z, "#7ffcff*13")
    for s in (1, -1):  # an arrow
        poly(f, [(-20, 0), (-13, 10 * s), (-8, 9 * s), (-9, 3 * s)], "#9a8fe8", edge="#ffffff")
    ball(f, 0, 0, 3.4, 4.2, 4, 3, "#c3bcff", power=2.6)
    f.eyes(-1, -.6, 3, "#ffe08a")
    for x, y, long in ((-3, 2, 11), (-1, 3, 13), (1, 2, 11), (-3, -1, 12), (2, -1, 14), (-2, -3, 12), (0, -3, 10)):
        f.put(x, y, 5, x + 1, y + 1, 5 + long, "#c3bcff" if x % 2 else "#9a8fe8", f.tail)
        f.put(x, y + (1 if y > 0 else -1), 5 + long, x + 1, y + (2 if y > 0 else 0), 7 + long, "#ffffff", f.tail)
    for x, s in ((-4, -1), (3, 1)):  # two long ones with clubs
        f.put(x, 0, 5, x, 0, 19, "#ffffff", f.tail)
        f.put(x + min(0, s), -1, 19, x + max(0, s), 1, 22, "#7ffcff*13", f.tail)
    return f


def futrzak():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        return "#8a5a34" if up > .5 else "#b98252" if (z + 30) % 4 < 2 else "#d1a070"
    f.torso(20, 13, 10, .42, c, .45, .3)
    hang(f, lambda x, z: -7 <= z <= 7 and abs(x + .5) > 1, lambda x, z: 2 + 5 * noise(x // 2, 1, z // 2, 12), lambda x, y, z: "#e8c79a" if z % 4 < 2 else "#d1a070")
    for i, z in enumerate(range(-6, 8, 2)):  # tufts on its back
        f.put(-3 + i % 2 * 2, 5, z, i % 2 * 2, 8 + (i * 5) % 3, z + 1, "#8a5a34" if i % 2 else "#d1a070")
    ball(f, 0, 0, -8, 4.4, 4.4, 4, "#ffe8cc", power=2.6)
    f.put(-2, 0, -13, 1, 1, -12, "#ff7f8f")
    f.put(-3, 4, -11, 2, 5, -7, "#8a5a34")  # a fringe over its eyes
    both(f, [(3, 3, z) for z in (-11, -10, -9)], "#8a5a34")
    wing(f, 5, 4, lambda s: (-2 - s, -4 + s, 0 + s), lambda i, z: "#8a5a34")
    fan(f, 9, 0, 9, 8, lambda z, y: "#b98252" if y % 3 else "#8a5a34", "#ffe8cc")
    f.eyes(0, -10, 2, None)
    spot(f, -2, -9, -2, -8, "#ff9eb0")
    return f


def balwanek():
    f = Fish(9)
    snow = "#ffffff"
    ball(f, 0, -1, 4, 7, 7, 6.4, snow, power=2.3)
    ball(f, 0, 0, -4.5, 5.6, 5.6, 5, snow, power=2.3)
    ball(f, 0, 1, -11.5, 4.6, 4.6, 4.2, snow, power=2.3)
    f.put(-1, 0, -20, 0, 1, -16, "#ff8a2e")  # a carrot
    f.put(-1, 0, -22, 0, 0, -21, "#ff8a2e")
    f.eyes(2, -13, 2, None)
    both(f, [(4, -2, -13), (4, -3, -12), (4, -3, -11)], EYE)
    lathe(f, 0, -11, 5, 5, lambda t: 5.6, "#23283a")  # and a hat
    lathe(f, 0, -11, 6, 11, lambda t: 3.7, lambda x, y, z: "#e8323c" if y < 8 else "#23283a")
    drum(f, "z", 0, 0, -8, 5.8, .9, lambda x, y, z: "#e8323c" if (x + y) % 4 else "#ffffff")
    f.put(3, -8, -8, 4, -4, -7, "#e8323c")
    for z in (-5, -2, 3, 6):
        spot(f, 1, z, 1, z, "#23283a")
    for s in (1, -1):  # arms made of sticks
        x = 6 if s > 0 else -7
        f.put(x, 2, -2, x, 5, -1, "#7a5a3a")
        f.put(x + s, 6, -2, x + s, 11, -1, "#7a5a3a")
        f.put(x + s, 9, -5, x + s, 9, -3, "#7a5a3a")
        f.put(x + s, 10, 0, x + s, 12, 0, "#7a5a3a")
    f.put(-2, -2, 9, 1, 1, 10, "#8fd4f7", f.tail)
    fan(f, 11, -.5, 8, 7, "#8fd4f7", "#f4fcff", notch=.3)
    return f


def aniolek():
    f = Fish(0)
    core = lambda x, y, z: "#ff5a3c*15" if y > 0 else "#ffb03a*15"
    ball(f, 0, 0, 0, 1.6, 6, 1.8, core)
    lathe(f, 0, 0, -5, 7, lambda t: 1.6 + 3.4 * math.sin(math.pi * min(1, t * .85 + .1)), "#cdf3ff~95", keep=True)
    lathe(f, 0, 0, -15, -6, lambda t: .8 + 2.6 * t, "#cdf3ff~95", f.tail)
    f.put(-1, -13, -1, 0, -6, 0, "#ffb03a*15", f.tail)
    ball(f, 0, 10, -.5, 4.2, 3.6, 4.2, "#e6fbff", power=2.4)
    strip(f, f.body, (1.5, 12.8, -2), (3.6, 18, -4), 1, 1, "#ff8a5a", mirror=True)
    f.eyes(9, -3, 3, None)
    spot(f, 7, -2, 7, -1, "#ff9eb0")
    f.put(-1, 7, -5, 0, 7, -5, "#ff5a6e")
    for i, (x, y, z) in enumerate(((8.6, 16, 11), (10.6, 11.4, 13.6), (10.8, 6.4, 14.8), (9, 1.8, 14))):  # wings with feathers
        strip(f, f.body, (1.6, 5.2 - i * 1.4, 1 + i * .2), (x, y, z), 4, 1.5 - i * .16, "#8fdcff" if i % 2 else "#d3f5ff", (1, -.1, -.6), True, tip="#ffffff")
    drum(f, "y", 0, 20.5, 0, 4.6, .5, "#ffe36e*15", hole=3)  # a halo, of course
    return f


def renifer():
    f = Fish(11)
    def c(t, up, side, x, y, z):
        if up < -.45: return "#ffe9dc"
        return "#9a6a4a" if up > .4 else "#e88a7a" if up < 0 else "#c98464"
    f.torso(24, 11, 7, .34, c, .45, .28)
    horn = "#e8c79a"
    for x in (-5, 4):  # antlers
        f.put(x, 4, -8, x, 12, -7, horn)
        f.put(x, 9, -12, x, 9, -9, horn)
        f.put(x, 10, -12, x, 13, -12, horn)
        f.put(x, 12, -6, x, 12, -2, horn)
        f.put(x, 13, -3, x, 17, -2, horn)
        f.put(x, 13, -8, x, 17, -8, horn)
        f.put(x, 8, -6, x, 8, -4, horn)
    both(f, [(3, 4, -8), (3, 4, -7)], horn)
    ball(f, 0, 1, -13, 1.8, 1.8, 1.8, "#ff2a35*15", power=3)  # the famous nose
    drum(f, "z", 0, 0, -3, 6, .9, "#e8323c")
    drum(f, "z", 0, 0, -1.6, 6.2, .5, "#ffffff")
    for y, x in ((-7, 0), (-5, 4), (0, 6)):  # with bells
        both(f, [(x, y, z) for z in (-4, -3)], "#ffd23c")
    hump(f, 2, 7, 4, "#9a6a4a", front=.3)
    hump(f, 3, 8, 3, "#c98464", True)
    f.side_fins(-2, 0, 4, "#9a6a4a", 3)
    f.fork(8, 7, rays("#9a6a4a", "#c98464", 1), .45)
    f.eyes(1, -9, 2, "#ffffff")
    return f


def pingwin():
    f = Fish(0)
    def c(x, y, z):
        return "#ffffff" if z < -1 and abs(x + .5) < 5 - (y > 4) else "#26304d"
    ball(f, 0, -4, 0, 6.4, 9, 6.2, c, power=2.4)
    for z in (-7, -6, -5, -4, -3, -2):
        both(f, [(x, -13, z) for x in range(1, 5)], "#ff9a2e")
    f.put(-2, -12, 5, 1, -10, 9, "#26304d")
    wing(f, 6, 5, lambda s: (2 - 9 * s, -3 + 2 * s, 2 + s), lambda i, z: "#26304d")
    head = f.tail  # it looks to both sides, somebody might want to see its ticket
    ball(f, 0, 8, -.5, 5.4, 5, 5.4, lambda x, y, z: "#ffffff" if z < -2 and y < 10 and abs(x + .5) > 1 else "#26304d", head, power=2.5)
    f.put(-2, 6, -9, 1, 7, -6, "#ff9a2e", head)
    f.put(-7, 5, -10, 5, 7, -8, "#7fc6e8", head)  # a stolen fish
    f.put(6, 4, -10, 7, 8, -8, "#4f9ac8", head)
    f.put(-6, 6, -11, -6, 6, -7, EYE, head)
    look(f, 5, 8, -4, 2, None, head)
    both(f, [(4, 6, -4), (4, 6, -3)], "#ff9eb0", head)
    lathe(f, 0, 0, 12, 13, lambda t: 5.6, "#ffffff", head)
    lathe(f, 0, 0, 14, 17, lambda t: 5 - 3 * t, lambda x, y, z: "#e8323c" if y % 2 else "#ff6a6a", head)
    ball(f, 0, 19, 0, 1.8, 1.8, 1.8, "#ffffff", head, power=3)
    return f


def sniezynka():
    f = Fish(0)
    for i in range(6):
        a = i * math.pi / 3
        dx, dz = math.sin(a), -math.cos(a)
        rod(f, [(0, 0, 0), (dx * 17, 0, dz * 17)], 1.3, lambda s, x, y, z: "#ffffff" if s > .9 else "#8fdcff" if y else "#d9f6ff")
        for r, long in ((8, 5), (12.5, 4)):
            for turn in (1, -1):
                b = a + turn * math.pi / 3
                rod(f, [(dx * r, .5, dz * r), (dx * r + math.sin(b) * long, .5, dz * r - math.cos(b) * long)], .5, "#ffffff")
    lathe(f, 0, 0, -1, 1, lambda t: 5.6, "#8fdcff")
    lathe(f, 0, 0, 2, 2, lambda t: 5, "#ffffff", f.tail)  # its face turns
    for i in range(6):
        a = (i + .5) * math.pi / 3
        rod(f, [(math.sin(a) * 4, 2.5, -math.cos(a) * 4), (math.sin(a) * 8, 2.5, -math.cos(a) * 8)], .5, "#5fb4ff*10", f.tail)
    lathe(f, 0, 0, 3, 3, lambda t: 4, "#ffffff", f.tail)
    both(f, [(x, y, z) for x in (1, 2) for y in (4,) for z in (-2, -1)], EYE, f.tail)
    both(f, [(2, 4, -2)], SHINE, f.tail)
    f.put(-2, 4, 1, 1, 4, 1, "#ff7f9f", f.tail)
    both(f, [(2, 4, 0)], "#ff7f9f", f.tail)
    return f


def mamut():
    f = Fish(12)
    fur = "#8a5636"
    ball(f, 0, 0, 2, 8, 9, 11, fur, power=4)
    ball(f, 0, 5, -10, 6.4, 7, 6, fur, power=4)
    for i, z in enumerate(range(-8, 11, 3)):  # long fur down its sides
        for x, out in ((-9, 0), (8, 0)):
            f.put(x, -9 - (i * 5) % 4, z, x, 3 + (i * 3) % 4, z + 2, "#a56c46" if i % 2 else "#c08a5c")
        f.put(-6, -13 + (i * 3) % 3, z, 5, -8, z + 2, "#a56c46" if i % 2 else "#c08a5c")
    f.put(-3, 11, -12, 2, 14, -7, "#5f3a24")
    f.put(-4, 12, -14, 3, 12, -10, "#5f3a24")
    rod(f, [(0, 3, -15), (0, -3, -18), (0, -8, -18), (0, -10, -21), (0, -8, -22.4)], 1.7, "#a56c46")
    for x in (-6, 5):  # tusks
        f.put(x - (x > 0), -2, -16, x + (x < 0), 0, -13, "#fff6df")
        f.put(x - (x > 0), -7, -18, x + (x < 0), -2, -17, "#fff6df")
        f.put(x - (x > 0), -8, -22, x + (x < 0), -7, -18, "#fff6df")
        f.put(x - (x > 0), -7, -23, x + (x < 0), -3, -22, "#dff4ff")
    poly(f, [(-9, 8), (-4, 9), (-3, 3), (-6, 0), (-9, 3)], "#8a5636", at=(6, 7), mirror=True, edge="#c08a5c", keep=False)
    cap(f, lambda x, z: 0 < z < 9 and abs(x + .5) < 6, SNOW)
    ice = "#5fc4f5"
    poly(f, [(0, 9), (3, 17), (9, 16), (10, 6)], lambda z, y: ice if z % 3 else "#bff0ff")
    wing(f, 7, 6, lambda s: (-3 - 2 * s, -3 + s, 3 + 3 * s), lambda i, z: "#bff0ff" if i == 5 else ice)
    f.put(-2, -2, 12, 1, 3, 14, "#8a5636", f.tail)
    fan(f, 14, .5, 9, 10, lambda z, y: ice if y % 3 else "#bff0ff", "#ffffff", notch=.25)
    f.eyes(5, -13, 2, "#ffe8cc")
    return f


def lampion():
    f = Fish(0)
    iron = "#3a4a6b"
    for y, r in ((-6, 7), (7, 7)):
        lathe(f, 0, 0, y, y + 1, lambda t: r, iron)
    for x in range(-7, 7):
        for z in range(-7, 7):
            r = math.hypot(x + .5, z + .5)
            if 5.4 < r <= 6.6:
                post = abs(x + .5) in (4.5,) and abs(z + .5) in (4.5,) or x in (-1, 0) and z > 0
                for y in range(-4, 7):
                    f.body[x, y, z] = iron if post else "#ffd98a~110*12"
    lathe(f, 0, 0, -4, 0, lambda t: 2.4, "#fff6df*10")  # a candle that does not go out under water
    lathe(f, 0, 0, 1, 5, lambda t: 2.3 - 1.9 * t, lambda x, y, z: "#ff8a2e*15" if y < 3 else "#ffe36e*15")
    for y, r in ((9, 8.4), (10, 6.6), (11, 4.8), (12, 3)):
        lathe(f, 0, 0, y, y, lambda t: r, "#ffffff" if y != 9 else "#cfe9fa")
    f.put(-1, 13, -1, 0, 14, 0, "#ffc93c")
    f.put(-1, 15, -3, 0, 15, 2, "#ffc93c")
    f.put(-1, 16, -4, 0, 18, -3, "#ffc93c")
    f.put(-1, 16, 2, 0, 18, 3, "#ffc93c")
    f.put(-1, 19, -3, 0, 19, 2, "#ffc93c")
    look(f, 6, -1, -5, 3, None)
    f.put(-1, -3, -8, 0, -3, -8, "#c23a4a")
    bulbs = ("#ff5a5a*15", "#ffe36e*15", "#5ff5a0*15", "#5fb4ff*15", "#ff86dc*15")
    for i in range(6):  # chains of lights
        a = (i + .5) * math.pi / 3
        x, z = math.floor(5 * math.cos(a)), math.floor(5 * math.sin(a))
        long = 9 + (i * 5) % 6
        f.put(x, -7 - long, z, x, -7, z, "#7f93b8", f.tail)
        for k in range(3, long + 2, 4):
            f.put(x - (k // 4 % 2), -7 - k, z, x + 1 - (k // 4 % 2), -7 - k + 1, z + 1, bulbs[(i + k // 4) % 5], f.tail)
    return f


def lodolamacz():
    f = Fish(13)
    size = lambda t: max(bump(round(t * 15) / 15, .38, .5), .27 if t > .38 else 0)
    def c(t, up, side, x, y, z):
        if z < -14 and y > -2: return "#b9cddd"
        return "#e0353f" if y < -2 else "#ffffff" if y == -2 else "#22406f"
    loft(f, -20, 13, lambda t: 1 - ease(t * 2), lambda t: 7 * size(t), lambda t: 5.6 * size(t), c, power=2.8)
    f.put(-4, 6, -5, 3, 9, 3, lambda x, y, z: "#8fe9ff*10" if y == 8 and z % 3 else "#ffffff")  # a bridge like on a ship
    f.put(-5, 10, -6, 4, 10, 4, "#ff8a2e")
    f.put(-3, 11, -3, 2, 12, 1, lambda x, y, z: "#ffffff" if z % 3 == 0 or y == 12 else "#8fe9ff*10")
    f.put(-2, 7, 5, 1, 13, 8, "#e0353f")
    f.put(-2, 14, 5, 1, 15, 8, "#23283a")
    f.put(-1, 13, -2, 0, 18, -2, "#c3d3e0")
    f.put(-1, 16, -4, 0, 16, 0, "#c3d3e0")
    for z in range(-17, -8, 2):  # teeth for the ice
        for s in (-1, 1):
            xs = [x for (x, y, b) in f.body if y == -4 and b == z and (x >= 0) == (s > 0)]
            if xs:
                x = max(xs) if s > 0 else min(xs)
                f.put(min(x, x + s), -5, z, max(x, x + s), -3, z, SNOW)
    for x, y, z, r in ((-4, -5, -22, 3), (2, -7, -21, 2), (1, 0, -23, 1), (-6, -9, -18, 2)):
        f.put(x, y, z, x + r, y + r, min(z + r, z + 3), ICE)
    f.put(-5, 1, -13, -5, 3, -12, "#c3d3e0")
    wing(f, 5, 6, lambda s: (-2 - 2 * s, -6 + 3 * s, 1 + 2 * s), lambda i, z: "#22406f" if i < 5 else "#ffffff")
    poly(f, [(12, 1), (19, 13), (22, 13), (18, 1), (21, -8), (18, -8), (13, -2)], "#22406f", f.tail, edge="#e0353f", at=(-1, 0))
    f.eyes(3, -13, 2, "#ffe08a")
    return f


def krolowasniegu():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        if up < -.45: return "#ffffff"
        return "#c3efff" if up < .4 else "#6fc0f0"
    f.torso(22, 10, 7, .38, c, .55, .26)
    veil, frost = ("#8fd4ff~165", "#b9e6ff~165"), "#ffffff"
    for s in (1, -1):  # veils, and her long train
        for i, (root, tip, wide) in enumerate((((-1, 3), (0, 11), 4.6), ((2, 3), (5, 15), 5.6), ((5, 2), (11, 17.5), 6.2))):
            strip(f, f.body, (0, root[1] * s, root[0]), (0, tip[1] * s, tip[0]), wide, 1.2 - i * .15, veil[i % 2], tip=frost)
        for i, (tip, wide) in enumerate((((16.5, 16), 6.2), ((20, 11), 6), ((21.6, 5.6), 5.8))):
            strip(f, f.tail, (0, .8 * s, 9), (0, tip[1] * s, tip[0]), wide, 1.3 - i * .15, veil[1 - i % 2], tip=frost)
    strip(f, f.tail, (0, 0, 8.5), (0, 0, 22), 3, 1.5, frost)
    drum(f, "z", 0, 0, -3, 5.6, 1.4, "#ffffff")  # a collar of fur
    for i, (z, high) in enumerate(((-10, 3), (-8, 5), (-6, 8), (-4, 5))):  # her crown of ice
        f.put(-1, 4, z, 0, 4 + high, z + 1, "#9ff0ff*13")
    f.put(-1, 8, -6, 0, 9, -5, "#ff6fb8*15")
    wing(f, 3, 7, lambda s: (-2 - s, -4 + 2 * s, 2 + 6 * s), lambda i, z: frost if i == 6 else "#b9e6ff")
    f.eyes(0, -9, 2, "#ffffff")
    for z in (-9.4, -7.8, -6.2):  # eyelashes
        strip(f, f.body, (2.4, 2.7, z * .6 - 3.1), (3.8, 4.7, z), .8, .6, "#5f4fb8", (-1, 1, 0), mirror=True)
    spot(f, -2, -8, -2, -7, "#ff9ed0")
    f.put(-1, -2, -12, 0, -2, -11, "#ff5a8f")
    return f


def rumak():
    f = Fish(9)
    def c(s, up, side, x, y, z):
        if s > .5: return "#7fd4ff" if (z + y) % 4 == 0 else "#ffffff" if up < -.3 else "#b3e6ff"
        return "#dff4ff" if up < -.2 else "#ffffff"
    tube(f, [(-9, 9, 3, 2.4), (-7, 4, 3.8, 2.8), (-3, -1, 4.8, 3.6), (3, -2.5, 4.3, 3.2), (8, 0, 3.2, 2.5), (12, 3.5, 2.3, 2), (16, 5, 1.7, 1.5),
             (19, 3.5, 1.2, 1.1)], c, power=3)
    ball(f, 0, 12, -11, 2.8, 3.4, 4, "#ffffff", power=3)  # the head of a horse
    ball(f, 0, 10, -16, 2.2, 2.4, 3.2, "#ffffff", power=3)
    f.put(-2, 8, -20, 1, 10, -18, "#cfe4ff")
    both(f, [(1, 10, -20)], "#5f7fb8")
    both(f, [(1, 15, -9), (1, 16, -9), (1, 17, -9), (2, 15, -9), (2, 16, -9)], "#cfe4ff")
    for i in range(4):  # a horn of light
        f.put(-1, 15 + i * 2, -13 - i, 0, 16 + i * 2, -12 - i, "#fff6b0*15" if i % 2 else "#9ff5ff*15")
    for i, (z, y) in enumerate(((-12, 14.4), (-9.6, 13.4), (-8, 11), (-6.6, 8.4), (-5, 6), (-3, 4.2), (0, 2.6))):  # its mane has all colours of the northern lights
        strip(f, f.body, (0, y, z), (0, y + 4.6 - i * .5, z + 6.4 - i * .3), 3.4, 3.4 - i % 3 * .3, AURORA[4 - i % 5])
    for s, joints in ((1, ((-5, -2), (-12, 0), (-13, -6))), (-1, ((-5, -4), (-11, -5), (-14, -10)))):  # it gallops
        x = 3 if s > 0 else -4
        (z1, y1), (z2, y2), (z3, y3) = joints
        rod(f, [(x + .5, y1, z1), (x + .5, y2, z2), (x + .5, y3, z3)], 1.05, "#dff4ff")
        f.put(x - 1, y3 - 2, z3 - 1, x + 1, y3 - 1, z3 + 1, "#7ff0ff*13")
    split(f)
    for i, (z, y) in enumerate(((21.6, 18), (23, 12.6), (23.4, 6), (23, -.6), (21.6, -7), (19.4, -11.6))):
        strip(f, f.tail, (0, 4.6 - i * .3, 17), (0, y, z), 3.6, 3 - i % 3 * .3, AURORA[i % 5])
    f.eyes(12, -13, 2, "#8ff5ff")
    return f


FISH = soft({"karmazyn": karmazyn, "tasza": tasza, "igla": igla, "szprotka": szprotka, "kostka": kostka, "golec": golec,
        "soplowka": soplowka, "szklana": szklana, "lyzwiarka": lyzwiarka, "lodowka": lodowka, "zebacz": zebacz,
        "krabsniezny": krabsniezny, "kalmar": kalmar, "futrzak": futrzak, "balwanek": balwanek, "aniolek": aniolek,
        "renifer": renifer, "pingwin": pingwin, "sniezynka": sniezynka, "mamut": mamut, "lampion": lampion,
        "lodolamacz": lodolamacz, "krolowasniegu": krolowasniegu, "rumak": rumak})
