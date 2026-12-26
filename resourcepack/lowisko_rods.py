"""Wielkie Łowisko: the rods in the hand (Java: lowisko/Tackle.java).

A rod is sculpted straight, with its grip at the left end and its tip at the right one, out of cubes half as big as a pixel of an
item. Then the whole model is turned by 45 degrees, so that it lies along the same slanted line as the rod of the game: the
client draws the fishing line from where the tip of that rod is. All rods share one picture of 16 by 16 colours.

Every rod has two models: at rest the line hangs from the tip with a small float, while it is cast only the tip is left.

Run it alone (python3 resourcepack/lowisko_rods.py) to make only these files again.
"""
import math
import os
import sys

FOLDER = "lowisko"
# In cubes along the rod: the end of the grip, the reel, the tip. The tip is where the one of the game is.
GRIP, REEL, TIP = 0, 11, 38
CUBE = .5
# The middle of the grip's end in the model, in pixels; from here it goes up to the right.
START = (1.6, 1.6)
LINE = "#e8eef2"


def noise(a, b, c, seed=0):
    n = (a * 73856093) ^ (b * 19349663) ^ (c * 83492791) ^ (seed * 2654435761)
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536


class Rod:
    """x along the rod, y up from it, z to the sides; the shaft is around y = z = 0."""

    def __init__(self):
        self.cubes, self.hanging = {}, {}

    def put(self, x1, y1, z1, x2, y2, z2, colour):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.cubes[x, y, z] = colour(x, y, z) if callable(colour) else colour

    def shaft(self, colour, grip="#6b4426", end="#3f2817", thick=11, tip=TIP):
        """Two cubes thick, one from the middle on; the grip is wrapped and thicker."""
        self.put(GRIP, -1, -1, thick + 14, 0, 0, colour)
        self.put(thick + 15, -1, -1, tip, -1, -1, colour)
        self.put(GRIP, -2, -2, 8, 1, 1, lambda x, y, z: end if x in (0, 8) else grip)
        for x in range(GRIP, 9):
            for y, z in ((-2, -2), (-2, 1), (1, -2), (1, 1)):
                self.cubes.pop((x, y, z), None)

    def reel(self, body, handle="#2b2f36", x=REEL):
        """Hangs under the rod, with a crank on the side."""
        self.put(x, -3, -1, x + 1, -2, 0, handle)
        self.put(x - 1, -7, -2, x + 2, -4, 1, body)
        for y, xx in ((-7, x - 1), (-7, x + 2), (-4, x - 1), (-4, x + 2)):
            for z in range(-2, 2):
                self.cubes.pop((xx, y, z), None)
        self.put(x, -6, 2, x + 1, -5, 2, handle)
        self.put(x + 1, -8, 2, x + 1, -5, 2, handle)
        self.put(x + 1, -8, 3, x + 1, -8, 4, "#d8b26a")

    def rings(self, colour, places=(17, 25, 32)):
        for x in places:
            self.put(x, -2, -1, x, -2, -1 if x > 24 else 0, colour)
            self.put(x, -3, -1, x, -3, -1, colour)

    def hang(self, bob="#e8412c", top="#ffffff", long=9):
        """The line at rest: it hangs straight down from the tip, with a small float at its end."""
        self.hanging = {"bob": bob, "top": top, "long": long * CUBE * .9, "x": TIP}


def ball(r, x, y, z, size, colour):
    for a in range(math.floor(x - size), math.ceil(x + size) + 1):
        for b in range(math.floor(y - size), math.ceil(y + size) + 1):
            for c in range(math.floor(z - size), math.ceil(z + size) + 1):
                if (a - x) ** 2 + (b - y) ** 2 + (c - z) ** 2 <= size * size:
                    r.cubes[a, b, c] = colour(a, b, c) if callable(colour) else colour


def patyk():
    r = Rod()
    bark = lambda x, y, z: "#5b3d22" if noise(x // 3, y, z, 1) < .4 else "#74502e"
    r.put(0, -1, -1, 20, 0, 0, bark)
    r.put(20, 0, -1, 30, 0, 0, bark)
    r.put(30, 0, -1, TIP, 0, -1, bark)
    for x, y, long in ((9, 1, 4), (17, 1, 3), (26, 1, 3)):
        for i in range(long):
            r.put(x + i, y + i, -1, x + i, y + i, -1, "#5b3d22")
    r.put(20, 4, -2, 22, 5, 0, "#5fa83c")
    r.put(28, 4, -2, 30, 4, 0, "#7cc24d")
    r.put(TIP - 2, -1, -2, TIP - 1, 1, 0, "#d9cba0")
    r.put(3, -2, -2, 6, 1, 1, lambda x, y, z: "#d9cba0" if x % 2 else "#b9a878")
    r.hang("#b07a43", "#d9cba0", 8)
    return r


def bambusowa():
    r = Rod()
    c = lambda x, y, z: "#7d9a35" if x % 8 == 0 else "#b9cf57" if noise(x // 4, 0, 0, 2) < .5 else "#a4bd48"
    r.shaft(c, "#d9b36c", "#8f6a34")
    for x in (8, 16, 24):
        r.put(x, -2, -2, x, 1, 1, "#6f8a2e")
    for x, y, z in ((16, 2, 0), (24, 1, -1), (32, 0, -1)):
        for i in range(5):
            r.put(x + i, y + i // 2, z - (i % 2), x + i, y + i // 2, z + 1, "#4f9a3a" if i % 2 else "#69bb4a")
        for i in range(4):
            r.put(x - i, y + 1 + i // 2, z, x - i, y + 1 + i // 2, z, "#4f9a3a")
    r.reel("#c98d45")
    r.hang("#e8412c")
    return r


def portowa():
    r = Rod()
    r.shaft(lambda x, y, z: "#ffffff" if x // 4 % 2 else "#2f62b0", "#f0ead8", "#274e8c")
    r.reel("#e0e6ea", "#8a2f2f")
    r.rings("#d8b26a")
    # A small red buoy with its white band.
    for a in range(-4, 5):
        for b in range(-4, 5):
            if 6 <= a * a + b * b <= 17:
                r.put(15 + a, 6 + b, -1, 15 + a, 6 + b, 0, "#ffffff" if abs(a) == abs(b) or a * b == 0 and False else "#e0402c")
    r.put(15, 1, -1, 15, 1, 0, "#d9cba0")
    r.hang("#e8412c")
    return r


def latarnika():
    r = Rod()
    r.shaft(lambda x, y, z: "#d63a2c" if x // 5 % 2 else "#f5f2ea", "#36424f", "#1f2730")
    r.reel("#f2c14a", "#36424f")
    r.rings("#36424f", (20, 32))
    # A tiny lantern room of a lighthouse sits on the rod, its lamp glows.
    r.put(23, 1, -3, 29, 1, 2, "#36424f")
    r.put(24, 2, -2, 28, 5, 1, "#fff3a0")
    r.put(25, 2, -3, 27, 5, 2, "#ffd84a")
    for x in (23, 29):
        for z in (-3, 2):
            r.put(x, 2, z, x, 5, z, "#36424f")
    r.put(23, 6, -3, 29, 6, 2, "#d63a2c")
    r.put(24, 7, -2, 28, 7, 1, "#d63a2c")
    r.put(25, 8, -1, 27, 8, 0, "#a82a20")
    r.put(26, 9, -1, 26, 10, -1, "#f2c14a")
    r.hang("#ffd84a", "#fff3a0")
    return r


def szczesciarza():
    r = Rod()
    r.shaft(lambda x, y, z: "#3f9a3f" if x % 6 else "#ffd84a", "#2c6e34", "#ffd84a")
    r.reel("#ffd84a", "#2c6e34")
    r.rings("#ffd84a", (32,))
    # A four-leaf clover, four hearts around the middle.
    for dx, dy in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        for a in range(0, 6):
            for b in range(0, 6):
                if a + b < 9 and not (a == b == 5) and a + b > 0 and not (a > 3 and b > 3):
                    r.put(22 + dx * a, 8 + dy * b, -1, 22 + dx * a, 8 + dy * b, 0, "#8fe26a" if a == b else "#3fbf4a" if a + b > 3 else "#2f9a3c")
    r.put(22, 1, -1, 22, 8, 0, "#2c6e34")
    r.hang("#3fbf4a", "#ffd84a")
    return r


def koralowa():
    r = Rod()
    pink, light, dark = "#ff6f9c", "#ffa7c0", "#d9446f"
    c = lambda x, y, z: light if noise(x // 2, y, z, 3) < .25 else pink
    r.shaft(c, "#f0e2c8", dark)
    r.reel("#39c7c0", "#f0e2c8")
    # Branches grow from it on both sides and fork.
    for x, y, z, up, side in ((13, 1, 0, 6, 1), (19, 1, -1, 8, -1), (25, 1, 0, 6, 1), (30, 0, -1, 4, -1)):
        for i in range(up):
            xx, zz = x + i // 2, z + side * (i // 3)
            r.put(xx, y + i, zz - (i < 3), xx + (i < 4), y + i, zz, c)
        for i in range(up // 2 + 1):
            r.put(x + up // 4 - i, y + up // 2 + i, z + side, x + up // 4 - i, y + up // 2 + i, z + side, pink)
            r.put(x + up // 2 + 1 + i, y + up // 2 + i // 2, z - side, x + up // 2 + 1 + i, y + up // 2 + i // 2, z - side, dark)
        r.put(x + up // 2, y + up, z + side * (up // 3), x + up // 2, y + up, z + side * (up // 3), light)
    ball(r, 21.5, -4, -.5, 1.6, "#ffe27a")
    r.hang("#39c7c0", light)
    return r


def podwojna():
    r = Rod()
    c = lambda x, y, z: "#8b5cf0" if x % 5 else "#ffd84a"
    r.put(0, -1, -1, 18, 0, 0, c)
    r.put(0, -2, -2, 8, 1, 1, lambda x, y, z: "#ffd84a" if x in (0, 8) else "#4a2f8a")
    r.put(18, -2, -3, 20, 1, 2, "#ffd84a")
    # It splits into two tips, each with its own hook.
    for i in range(21, TIP + 1):
        up = min(3, (i - 20) // 3)
        r.put(i, -1, -1 - up, i, 0 if i < 28 else -1, -1 - up, "#ff6fb0" if i % 5 else "#ffd84a")
        r.put(i, 0 + (i - 20) // 4, up, i, (i - 20) // 4, up + (i < 28), "#5cc8ff" if i % 5 else "#ffd84a")
    r.reel("#ff6fb0", "#4a2f8a", 11)
    r.put(13, -7, -2, 14, -4, 1, "#5cc8ff")
    r.hang("#ff6fb0")
    return r


def perlowa():
    r = Rod()
    r.shaft(lambda x, y, z: "#f7e9f2" if x % 7 else "#e8a9cc", "#b98ac0", "#f7e9f2")
    r.reel("#f7f2fb", "#b98ac0")
    r.rings("#e8c26a")
    # An open shell with a pearl.
    for a in range(-6, 7):
        for b in range(0, 8):
            if a * a / 40 + (b - 1) ** 2 / 42 <= 1:
                stripe = "#e8a9cc" if (a * 2 + 40) % 5 < 2 else "#ffd6e8"
                r.put(20 + a, 2 + b, -3 - b // 4, 20 + a, 2 + b, -3 - b // 4, stripe)
                if b < 5:
                    r.put(20 + a, 1 + b // 3, -2 + b, 20 + a, 1 + b // 3, -2 + b, stripe)
    ball(r, 20, 4, 0, 2.3, lambda x, y, z: "#ffffff" if y > 4 or x < 19 else "#dfe6ff")
    r.hang("#ffffff", "#e8a9cc")
    return r


def lodowa():
    r = Rod()
    ice, light, deep = "#8fe4ff", "#e8fbff", "#3fa4e0"
    c = lambda x, y, z: light if noise(x // 2, y, z, 5) < .3 else ice
    r.shaft(c, "#dfeef7", deep)
    r.reel(deep, "#dfeef7")
    for x, long in ((14, 5), (18, 8), (22, 6), (26, 7), (30, 4), (34, 3)):
        for i in range(long):
            wide = 1 if i < long // 2 else 0
            r.put(x - i // 3, -2 - i, -1, x - i // 3 + wide, -2 - i, -1 + wide, light if i == long - 1 else ice)
    # A crystal of three spikes on top.
    for a, b, long in ((0, 0, 9), (-2, 1, 6), (3, -2, 6)):
        for i in range(long):
            wide = 1 if i < long - 3 else 0
            r.put(16 + a + (i * a) // 6, 1 + i, b - 1, 16 + a + (i * a) // 6 + wide, 1 + i, b - 1 + wide, light if (i + a) % 3 == 0 else ice)
    r.hang(deep, light)
    return r


def wielorybnika():
    r = Rod()
    wood = lambda x, y, z: "#7a5230" if noise(x // 4, y, z, 6) < .5 else "#8f623a"
    steel, dark = "#c9d3da", "#6b7882"
    r.put(0, -1, -1, 29, 0, 0, wood)
    r.put(0, -2, -2, 7, 1, 1, "#4f3521")
    r.put(28, -2, -2, 30, 1, 1, dark)
    # The head of the harpoon with two barbs, its point is the tip.
    r.put(31, -1, -1, TIP, -1 + 1, 0, steel)
    for i in range(6):
        r.put(TIP - 1 - i, 1 + i // 2, -1, TIP - 1 - i, 1 + i // 2, 0, steel)
        r.put(TIP - 1 - i, -2 - i // 2, -1, TIP - 1 - i, -2 - i // 2, 0, steel)
    r.put(TIP, -1, -1, TIP, -1, -1, "#ffffff")
    # A coil of rope around the shaft and one that hangs down.
    for x in range(10, 21):
        ring = "#e6cf9a" if x % 2 else "#c4a868"
        r.put(x, -2, -2, x, 1, 1, ring)
    for a in range(-5, 6):
        for b in range(-5, 6):
            if 13 <= a * a + b * b <= 27:
                r.put(15 + a, -6 + b, -1, 15 + a, -6 + b, 0, "#e6cf9a" if (a + b) % 2 else "#c4a868")
    r.hang(dark, steel, 6)
    return r


def magnetyczna():
    r = Rod()
    red, dark, steel = "#e23b34", "#a3201f", "#dfe5ea"
    r.shaft(lambda x, y, z: "#5a6672" if x % 9 else "#b9c4cc", "#2f3842", red)
    r.reel(red, "#2f3842")
    r.rings("#b9c4cc", (17,))
    # A horseshoe magnet on top, its poles forward; sparks between them.
    for x in range(21, 34):
        for y in range(1, 13):
            a, b = x - 26, y - 6.5
            curve = a <= 0 and 9 <= a * a + b * b <= 31 or a > 0 and 3 <= abs(b) <= 5.6
            if curve:
                r.put(x, y, -1, x, y, 0, steel if x > 30 else dark if abs(b) > 5 else red)
    for x, y in ((33, 6), (32, 7), (34, 7), (33, 8)):
        r.put(x, y, -1, x, y, -1, "#8fe9ff")
    r.hang(red, steel)
    return r


def magmowa():
    r = Rod()
    rock, hot, fire = "#33262a", "#ff8a1e", "#ffd24a"
    c = lambda x, y, z: fire if (x * 2 + y * 3 + z * 5) % 13 == 0 else hot if (x + y + z) % 6 == 0 else rock
    r.shaft(c, "#241a1d", hot)
    r.reel(hot, "#241a1d")
    # Lumps of rock with fire inside, and flames.
    ball(r, 18, 2, -.5, 3.4, lambda x, y, z: fire if noise(x, y, z, 8) < .18 else hot if noise(x, y, z, 9) < .3 else rock)
    ball(r, 27, 1, -.5, 2.4, lambda x, y, z: fire if noise(x, y, z, 8) < .2 else hot if noise(x, y, z, 9) < .3 else rock)
    for x, y, long in ((17, 6, 5), (19, 5, 4), (27, 4, 4), (16, 5, 3)):
        for i in range(long):
            r.put(x - i // 2, y + i, -1, x - i // 2 + (i < long - 2), y + i, 0 if i < long - 2 else -1, fire if i < long // 2 else hot)
    r.hang(hot, fire)
    return r


def obsydianowa():
    r = Rod()
    black, violet, glow = "#1b1428", "#3c2a63", "#b48cff"
    r.shaft(lambda x, y, z: violet if noise(x // 2, y, z, 10) < .3 else black, "#2c2140", glow)
    r.reel(violet, glow)
    # A long blade under the front half, with a notched edge that glows.
    for x in range(14, 37):
        deep = round(1 + 5 * math.sin(math.pi * ((x - 14) / 23) ** .7))
        notch = 1 if x % 5 == 0 else 0
        for y in range(1, max(2, deep - notch + 1)):
            edge = y >= deep - notch
            r.put(x, y, -1, x, y, -1 if edge else 0, glow if edge else violet if (x + y) % 6 == 0 else black)
    r.put(12, -3, -2, 13, 3, 1, glow)
    r.hang(violet, glow)
    return r


def burzowa():
    r = Rod()
    cloud, dark, bolt = "#dfe6f2", "#8d9bb8", "#ffe14a"
    r.shaft(lambda x, y, z: "#4a5a86" if x % 6 else bolt, "#2b3557", bolt)
    r.reel("#8d9bb8", bolt)
    # A thundercloud around the rod, and a bolt out of it.
    for x, y, size in ((18, 5, 3.2), (22, 6.5, 4), (27, 5.5, 3.2), (23, 4, 3.4)):
        ball(r, x, y, -.5, size, lambda a, b, c: dark if b < 4 else cloud)
    x, y = 22, 1
    for step in ((0, -1), (-1, -1), (-1, -1), (2, 0), (1, 0), (-1, -1), (-1, -1), (-1, -1), (-1, -1)):
        x, y = x + step[0], y + step[1]
        r.put(x, y, -1, x + 1, y, 0, bolt)
    r.put(x - 1, y - 1, -1, x, y - 1, -1, "#fff7c0")
    r.hang(bolt, cloud)
    return r


def widmowa():
    r = Rod()
    soul, light, bone = "#4fe0c0", "#d4fff4", "#dfe3d0"
    r.shaft(lambda x, y, z: bone if x % 5 else "#a9b09a", "#2f4a4a", soul)
    r.reel("#2f4a4a", soul)
    # A small skull with a ghost flame over it.
    r.put(20, 1, -3, 25, 5, 2, bone)
    r.put(26, 1, -2, 27, 3, 1, bone)
    for z in (-3, 2):
        r.put(24, 3, z, 25, 4, z, "#0f2a2a")
    r.put(26, 3, -2, 26, 4, 1, bone)
    r.put(27, 1, -1, 27, 1, 0, "#0f2a2a")
    for x, y, long in ((22, 6, 8), (20, 6, 5), (24, 6, 6), (19, 4, 4)):
        for i in range(long):
            wide = 1 if i < long - 3 else 0
            r.put(x - i // 2, y + i, -1 - wide, x - i // 2 + wide, y + i, wide - 1 + wide, light if i < long // 3 else soul)
    r.hang(soul, light)
    return r


def syrenia():
    r = Rod()
    gold, sea, foam = "#f0c24a", "#2fa8b8", "#c4fff0"
    r.shaft(lambda x, y, z: sea if x % 4 else "#57d0d4", gold, "#b98326")
    r.reel(gold, sea)
    # A harp: a bow with strings.
    for i in range(0, 19):
        t = i / 18
        x, y = 14 + i, 1 + round(9 * math.sin(math.pi * t * .82 + .25))
        r.put(x, y, -1, x, y + 1, 0, gold)
        if i % 3 == 1:
            r.put(x, 1, -1, x, y - 1, -1, foam)
    r.put(13, 1, -1, 14, 6, 0, gold)
    r.put(12, 7, -1, 14, 8, 0, "#b98326")
    # A tail of a siren at the end of the grip.
    for i in range(5):
        r.put(-1 - i, -1 - i, -1, -1 - i, 0 - i // 2, 0, sea)
        r.put(-1 - i, i // 2, -1, -1 - i, i, 0, "#57d0d4")
    r.hang(sea, foam)
    return r


def trojzab():
    r = Rod()
    gold, light, dark = "#e8b83a", "#ffe58a", "#a8761e"
    r.put(0, -1, -1, 29, 0, 0, lambda x, y, z: "#2f8f8a" if x % 7 else gold)
    r.put(0, -2, -2, 7, 1, 1, dark)
    r.put(-2, -1, -1, -1, 0, 0, light)
    r.put(26, -2, -2, 28, 1, 1, gold)
    # Three prongs; the middle one is the tip.
    r.put(28, -6, -1, 29, 5, 0, gold)
    for y in (-6, 5):
        r.put(30, y, -1, 36, y, 0, gold)
        r.put(37, y, -1, 37, y, -1, light)
        r.put(34, y - 1, -1, 35, y + 1, 0, gold)
    r.put(30, -1, -1, TIP, 0, 0, light)
    r.put(35, -2, -1, 36, 1, 0, light)
    ball(r, 27, -.5, -.5, 2.2, lambda x, y, z: "#5cf0e0")
    r.hang("#5cf0e0", light, 7)
    return r


def tytana():
    r = Rod()
    bone, light, dark = "#e6dcc0", "#fffaf0", "#a89a76"
    r.put(0, -1, -1, 24, 0, 0, bone)
    r.put(25, -1, -1, TIP, -1, -1, bone)
    # The spine of a giant: a vertebra every few cubes, with ribs that get shorter.
    for i, x in enumerate(range(10, 35, 4)):
        long = 7 - i
        r.put(x, -2, -2, x + 1, 1, 1, light)
        for side in (-1, 1):
            for j in range(long):
                z = side * (2 + round(2.2 * math.sin(j / max(1, long - 1) * 2.2))) - (side > 0)
                r.put(x - j // 3, 1 + j, z, x - j // 3, 1 + j, z, bone if j < long - 1 else dark)
        r.put(x, 2, -1, x, 3, 0, light)
    r.put(-3, -2, -3, 0, 1, -1, light)
    r.put(-3, -2, 0, 0, 1, 2, light)
    r.put(1, -2, -2, 7, 1, 1, lambda x, y, z: "#c23a3a" if x % 2 else "#8f2626")
    r.hang(dark, light)
    return r


def lewiatana():
    r = Rod()
    deep, scale, light, gold = "#0f4a5a", "#1b7f8c", "#5fe0c8", "#f0c24a"
    c = lambda x, y, z: light if (x + y) % 5 == 0 else scale if (x // 2 + z) % 2 else deep
    r.shaft(c, deep, gold)
    r.put(9, -2, -2, 26, 1, 1, c)
    for x in range(10, 34, 4):
        for i in range(5 - (x - 10) // 8):
            r.put(x - i, 2 + i, -1, x - i + 1, 2 + i, 0 if i < 2 else -1, gold)
    # The head of the dragon looks along the line: its open jaws hold the tip.
    r.put(27, -2, -3, 32, 2, 2, lambda x, y, z: scale if y > 0 else deep)
    r.put(33, 0, -2, 36, 1, 1, scale)
    r.put(33, -3, -2, 35, -3, 1, deep)
    for z in (-2, 1):
        r.put(35, -1, z, 35, -1, z, "#ffffff")
        r.put(34, -2, z, 34, -2, z, "#ffffff")
    for z in (-4, 2):
        r.put(30, 1, z, 31, 2, z, light)
        for i in range(5):
            r.put(28 - i, 3 + i // 2, z + (1 if z < 0 else 0), 28 - i, 3 + i // 2, z + (1 if z < 0 else 0), gold)
    r.reel(gold, deep)
    r.hang(light, gold)
    return r


def teczowa():
    r = Rod()
    bands = ("#ff4f5e", "#ff9a3c", "#ffe14a", "#57d95f", "#4fb4ff", "#8b6bff", "#ff7ad9")
    r.shaft(lambda x, y, z: bands[x // 3 % 7], "#ffffff", "#ffe14a")
    r.reel("#ffffff", "#ffe14a")
    # A rainbow from a cloud to a cloud over the rod.
    for a in range(-10, 11):
        for b in range(0, 12):
            away = math.hypot(a, b)
            if 4 <= away < 11:
                r.put(22 + a, 1 + b, -1, 22 + a, 1 + b, 0, bands[6 - int(away - 4)])
    for x in (14, 30):
        ball(r, x, 1.5, -.5, 2.4, "#ffffff")
        ball(r, x + 2, 1, -.5, 1.8, "#e8f2ff")
    r.hang("#ff4f5e", "#ffe14a")
    return r


RODS = {"patyk": patyk, "bambusowa": bambusowa, "portowa": portowa, "latarnika": latarnika, "szczesciarza": szczesciarza,
        "koralowa": koralowa, "podwojna": podwojna, "perlowa": perlowa, "lodowa": lodowa, "wielorybnika": wielorybnika,
        "magnetyczna": magnetyczna, "magmowa": magmowa, "obsydianowa": obsydianowa, "burzowa": burzowa, "widmowa": widmowa,
        "syrenia": syrenia, "trojzab": trojzab, "tytana": tytana, "lewiatana": lewiatana, "teczowa": teczowa}


def slanted(shape):
    """The straight model made small and laid along the slanted line."""
    turn = {"origin": [*START, 8], "axis": "z", "angle": 45}
    for box in shape["elements"]:
        for end in ("from", "to"):
            x, y, z = (v - 8 for v in box[end])
            box[end] = [round(START[0] + x * CUBE, 3), round(START[1] + y * CUBE, 3), round(8 + z * CUBE, 3)]
        box["rotation"] = turn
    return shape


def line(palette, hanging):
    """The boxes of the line and the float: they stand straight in the picture and are not turned."""
    along = (hanging["x"] - .5) * CUBE * math.sqrt(.5)
    x, y, low = START[0] + along + .2, START[1] + along, START[1] + along - hanging["long"]
    for x1, y1, x2, y2, wide, colour in ((x - .12, low, x + .12, y, .12, LINE), (x - .75, low - 1.5, x + .75, low - .7, .75, hanging["bob"]),
                                         (x - .75, low - .7, x + .75, low, .75, hanging["top"]), (x - .3, low, x + .3, low + .5, .3, hanging["bob"]),
                                         (x - .3, low - 2, x + .3, low - 1.5, .3, hanging["bob"])):
        face = {"texture": "#p", "uv": palette.uv(colour)}
        yield {"from": [round(x1, 3), round(y1, 3), round(7.75 - wide, 3)], "to": [round(x2, 3), round(y2, 3), round(7.75 + wide, 3)],
               "faces": {side: face for side in lowisko_sides()}}


def lowisko_sides():
    import lowisko

    return lowisko.SIDES


def build(g):
    from PIL import Image

    import lowisko
    from lowisko_map import turned

    palette = lowisko.Palette()
    for name, sculpt in RODS.items():
        rod = sculpt()
        faces, slot = [], None
        for own, rests in ((f"wedka_{name}", True), (f"wedka_{name}_rzut", False)):
            shape = slanted(lowisko.model(rod.cubes, palette))
            if rests:
                shape["elements"] += line(palette, rod.hanging)
            shape["textures"]["p"] = f"mchosting:item/{FOLDER}/paleta_wedki"
            # A slot cuts off what sticks out of it: the longest rods lie a little smaller there, cast or not.
            slot = slot or turned([shape], 0, 0, 16)
            if slot["scale"][0] < 1:
                shape["display"] = {"gui": slot}
            faces.append(sum(len(e["faces"]) for e in shape["elements"]))
            # The places in the hands are those of the rod of the game: the client draws the line from its tip.
            g.write_json({"parent": "minecraft:item/handheld_rod", **shape}, "models", "item", FOLDER, own + ".json", compact=True)
        look = lambda own: {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{own}"}
        g.write_json({"model": {"type": "minecraft:condition", "property": "minecraft:fishing_rod/cast",
                                "on_true": look(f"wedka_{name}_rzut"), "on_false": look(f"wedka_{name}")}},
                     "items", FOLDER, f"wedka_{name}.json", compact=True)
        print(f"{name:13} {faces[0]:4} faces")
    print(len(palette.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), (*lowisko.rgb(colour), 255))
    g.save(image, "textures", "item", FOLDER, "paleta_wedki.png")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
