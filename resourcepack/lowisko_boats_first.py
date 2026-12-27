"""Wielkie Łowisko: the seven first boats, from the raft to the ghost ship. How they are made: lowisko_boats.py."""
import math

from lowisko import noise
from lowisko_boats import (CREAM, DARK, GOLD, GOLD_DARK, IRON, IRON_DARK, IRON_LIGHT, OAK, PINE, ROPE, ROPE_DARK, WARM, WHITE, Ship, barrel,
                           lit, outfit, shade, tones)


def tratwa():
    """Barrels and planks tied together, with a sail out of an old blanket."""
    s = Ship("tratwa", 1 / 11, 44, 34)
    h = s.part("kadlub", (0, 9, 0))
    for side in (-1, 1):
        for k in (-1, 0, 1):
            barrel(h, 2, (side * 11, 0), k * 15 - 7, k * 15 + 6, 5, OAK if (k + side) % 2 else tones("#8e6236", .86, .94, 1))
    for i, x in enumerate(range(-17, 17, 4)):
        ends = (-22 + int(noise(i, 1, 1) * 4), 21 - int(noise(i, 2, 1) * 4))
        wood = (PINE, OAK, tones("#b58a5a", .9, .97, 1.04), tones("#8f6a44", .9, 1, 1.08))[int(noise(i, 5, 2) * 4)]
        cut = ends[0] + 12 + int(noise(i, 7, 7) * 18)
        h.put(x, 5, ends[0], x + 2, 6, cut, wood[0])
        h.put(x, 5, cut + 1, x + 2, 6, ends[1], wood[2])
        h.put(x + 3, 5, ends[0] + 1, x + 3, 5, ends[1] - 1, shade(wood[0], .72))
    for z in (-18, 15):  # beams across, tied with rope
        h.put(-18, 7, z, 17, 8, z + 1, DARK[2])
        for x in (-15, -7, 1, 9, 15):
            h.put(x, 6, z - 1, x, 9, z + 2, ROPE if x % 4 == 1 else ROPE_DARK)
    barrel(h, 1, (0, 8), 7, 12, 5)
    h.put(-4, 13, 4, 3, 13, 11, lambda x, y, z: "#b8463a" if x // 2 % 2 else "#d9695a")
    h.put(-16, 7, 3, -11, 8, 8, ROPE)
    h.cut(-14, 7, 5, -13, 8, 6)
    h.both(16, 9, 15, 17, 12, 16, DARK[1])
    m = s.part("zagiel", (-7, 29, -8), "SAIL")
    m.put(-8, 7, -9, -7, 47, -8, DARK[2])
    m.put(-19, 43, -11, 4, 44, -10, DARK[3])
    patch = {}
    for y in range(26, 43):
        belly = round(3 * math.sin(math.pi * (y - 25) / 18))
        for x in range(-18 + (y == 31), 3 - (y == 37)):
            c = CREAM if (x + 40) % 6 else "#dccda6"
            if 30 <= y <= 36 and -16 <= x <= -10:
                c = "#c8503a" if y not in (30, 36) and x not in (-16, -10) else "#8f3427"
            if 35 <= y <= 40 and -4 <= x <= 1:
                c = "#4a7fb5" if y not in (35, 40) and x not in (-4, 1) else "#31597f"
            if 27 <= y <= 30 and -5 <= x <= -1:
                c = "#e2b23e"
            patch[x, y, -11 - belly] = c
    m.cubes.update(patch)
    m.put(-18, 8, -12, -18, 26, -12, ROPE)
    m.put(2, 8, -12, 2, 26, -12, ROPE)
    m.put(-8, 48, -9, -7, 48, -8, GOLD)
    o = s.part("ster", (0, 13, 21), "RUDDER")
    o.put(-1, 12, 7, 0, 13, 35, PINE[1])
    o.put(-1, 9, 36, 0, 16, 44, OAK[2])
    s.seats = [(0, 14, 8)]
    outfit(s, naped=(11, 8, 19), ladownia=(12, 7, 3), latarnia=(14, 7, -19), echosonda=(7, 7, -12), wyciagarka=(-11, 7, 12))
    return s


def lodz():
    """A rowing boat, painted like those in every fishing village, with two oars that work."""
    s = Ship("lodz", 5.2 / 46, 46, 20)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= 0: return "#b23a2e" if y > -3 else "#8f2d24"
        if y <= 2: return WHITE
        return ("#2f9c95", "#2a8d87", "#35a8a0")[int(noise(0, y, z // 9) * 3)]
    h.hull(46, 10.5, lambda t: -5 + 3 * max(0, .25 - t) * 4, 1, lambda t: 7 + 5 * max(0, .4 - t) ** 1.5 * 4 + max(0, t - .8) * 6,
           side, lambda x, y, z: PINE[x // 3 % 4], stern=.72, rail=DARK[2])
    for z in (-13, -5, 9, 19):  # ribs
        for y in range(2, 7):
            xs = [x for (x, yy, zz) in h.cubes if yy == y and zz == z]
            if xs and max(xs) - min(xs) > 4:
                h.cubes[min(xs) + 1, y, z] = h.cubes[max(xs) - 1, y, z] = DARK[2]
    for z, w in ((-11, 8), (2, 9), (14, 8)):  # benches
        h.put(-w, 5, z, w - 1, 6, z + 4, lambda x, y, zz, z=z: PINE[(zz - z) % 3])
    h.both(10, 8, -1, 11, 9, 0, IRON_DARK)
    h.put(-3, 2, -19, 2, 3, -15, ROPE)
    h.cut(-1, 3, -17, 0, 3, -17)
    h.put(-1, 11, -22, 0, 12, -21, GOLD)
    for name, k in (("wioslo_prawe", 1), ("wioslo_lewe", -1)):
        o = s.part(name, (11 * k, 9, 0), "OAR_RIGHT" if k > 0 else "OAR_LEFT")
        def bar(x1, y1, z1, x2, y2, z2, colour):
            o.put(x1, y1, z1, x2, y2, z2, colour) if k > 0 else o.put(-1 - x2, y1, z1, -1 - x1, y2, z2, colour)
        bar(4, 9, 0, 27, 9, 0, PINE[2])
        bar(4, 9, 0, 6, 9, 0, DARK[2])
        bar(26, 9, -1, 33, 9, 1, WHITE)
        bar(30, 9, -1, 31, 9, 1, "#d8402f")
    s.seats = [(0, 7, 4), (0, 7, 16)]
    outfit(s, naped=(0, 9, 20), ladownia=(0, 2, -6), latarnia=(0, 9, -20), echosonda=(5, 7, -9), wyciagarka=(-5, 7, 11))
    return s


def zaglowka():
    """A slim white yacht with one tall sail."""
    s = Ship("zaglowka", 7.2 / 46, 46, 17)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= -1: return "#1f4f86"
        if y == 4: return "#1f6fb5"
        return WHITE if y != 0 else "#d8402f"
    teak = ("#c08a55", "#b57f4b")
    h.hull(46, 8.5, lambda t: -4 + 4 * max(0, .35 - t) * 2, 4, lambda t: 5 + 3 * max(0, .5 - t), side,
           lambda x, y, z: teak[x // 2 % 2], bow=.6, stern=.75, rail="#e9e4d4")
    h.put(-1, -9, -2, 0, -4, 8, "#1f4f86")
    h.put(-5, 5, -9, 4, 8, 3, WHITE)  # the cabin
    h.put(-6, 9, -10, 5, 9, 4, "#e9e4d4")
    h.both(4, 6, -7, 5, 7, 1, lambda x, y, z: "#2b4a66" if (z + 7) % 4 != 3 else WHITE)
    h.put(-4, 10, -5, 3, 10, 0, teak[0])
    h.cut(-6, 4, 7, 5, 9, 19)  # the cockpit with its benches
    h.put(-6, 3, 7, 5, 3, 19, teak[1])
    h.both(4, 4, 7, 6, 6, 19, WHITE)
    h.both(4, 6, 7, 5, 6, 19, "#1f6fb5")
    h.put(-3, 4, 12, 2, 7, 16, WHITE)
    h.put(-3, 7, 12, 2, 7, 16, "#1f6fb5")
    h.put(-1, 4, 7, 0, 7, 7, IRON)  # the wheel, low: the captain looks over it
    h.put(-3, 6, 8, 2, 6, 8, GOLD)
    h.put(-3, 10, 8, 2, 10, 8, GOLD)
    h.both(2, 6, 8, 2, 10, 8, GOLD)
    h.put(-1, 7, 8, 0, 9, 8, GOLD_DARK)
    h.both(6, 6, -14, 6, 8, -14, IRON_LIGHT)
    h.put(-1, 7, -22, 0, 9, -22, IRON_LIGHT)
    m = s.part("zagiel", (0, 33, -7), "SAIL")
    m.put(-1, 10, -8, 0, 55, -7, "#d9dde2")
    m.put(-1, 18, -6, 0, 19, 15, "#d9dde2")
    for y in range(20, 54, 2):
        long = round(20 * (1 - (y - 20) / 36) ** .85)
        for z in range(0, long):
            belly = round(2.6 * math.sin(math.pi * (z + 1) / (long + 2)) * math.sin(math.pi * min(1, (y - 17) / 30)))
            c = "#f7f4ea"
            if 28 <= y <= 31: c = "#ff8a3c"
            if 32 <= y <= 33: c = "#ffc93c"
            m.put(belly, y, z - 6, belly, y + 1, z - 6, c)
    m.put(-1, 56, -12, 0, 56, -8, "#d8402f")
    j = s.part("fok", (0, 25, -15))
    for y in range(10, 48, 2):
        t = (y - 10) / 38
        front, back = round(-22 + 14 * t), round(-10 + 2 * t)
        for z in range(front, back):
            j.put(-1, y, z, -1, y + 1, z, "#ffffff" if y % 12 else "#dfe9f0")
    s.seats = [(0, 8, 14), (0, 7, 20)]
    h.put(-4, 4, 18, 3, 6, 21, WHITE)
    h.put(-4, 6, 18, 3, 6, 21, "#1f6fb5")
    outfit(s, naped=(0, 7, 22), ladownia=(0, 5, -14), latarnia=(-5, 7, 19), echosonda=(4, 10, 2), wyciagarka=(0, 10, -3))
    return s


def kuter():
    """A red fishing cutter: the wheelhouse behind, a steel bow for the ice."""
    s = Ship("kuter", 8.2 / 46, 46, 20)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if t < .3 and y <= 3: return (IRON, IRON_LIGHT)[(z // 4 + y // 3) % 2]  # plates against the ice
        if y <= -1: return "#22262e"
        if y == 0: return WHITE
        return ("#c8372b", "#bd3227", "#d24033")[int(noise(0, y // 2, z // 11) * 3)]
    h.hull(46, 10, lambda t: -5 + 5 * max(0, .3 - t) * 3, 3, lambda t: 6 + 14 * max(0, .42 - t) ** 1.4 + max(0, t - .85) * 6,
           side, lambda x, y, z: PINE[x // 3 % 3], bow=.45, stern=.85, rail=WHITE)
    h.put(-6, 4, 8, 5, 13, 18, WHITE)  # the wheelhouse
    h.put(-7, 14, 6, 6, 14, 19, "#c8372b")
    h.put(-6, 15, 7, 5, 15, 18, "#a82c22")
    glass = "#8fd0ea"
    h.put(-5, 9, 7, -2, 12, 7, glass)
    h.put(1, 9, 7, 4, 12, 7, glass)
    h.both(6, 9, 10, 6, 12, 12, glass)
    h.both(6, 9, 14, 6, 12, 16, glass)
    h.put(-1, 4, 7, 0, 10, 7, DARK[2])
    h.both(6, 5, 11, 7, 8, 14, lambda x, y, z: "#ff7a3c" if (y + z) % 3 else WHITE)
    h.put(2, 16, 14, 4, 21, 16, "#22262e")  # the funnel
    h.put(2, 19, 14, 4, 20, 16, "#ffc93c")
    h.put(-4, 16, 12, -3, 26, 13, IRON_LIGHT)  # the mast with its boom over the deck
    h.put(-4, 23, -8, -3, 24, 11, "#ffc93c")
    h.put(-4, 18, -8, -4, 22, -8, ROPE)
    h.put(-6, 16, 0, -2, 22, 4, lambda x, y, z: "#3f7f6a" if (x + y + z) % 2 else "#57a088")
    h.put(-4, 24, 12, -3, 29, 13, IRON_LIGHT)
    h.put(-7, 27, 13, 0, 28, 13, WHITE)
    h.put(-3, 4, 2, 2, 5, 6, DARK[2])  # the captain's bench
    h.put(-3, 6, 2, 2, 6, 6, "#ffc93c")
    h.both(5, 4, -6, 8, 5, -3, OAK[1])
    h.both(5, 6, -6, 8, 6, -3, "#3f86c6")
    h.put(-2, 4, -15, 1, 6, -13, IRON)
    h.put(-3, 5, -15, 2, 5, -13, ROPE)
    h.both(7, 7, -12, 8, 9, -11, lit("#ff9a3c") if False else "#ff7a3c")
    h.put(-1, 12, -22, 0, 13, -21, "#ffc93c")
    s.seats = [(0, 7, 4), (7, 7, -5), (-7, 7, -5)]
    s.places["smoke"] = (3, 22, 15)
    outfit(s, naped=(0, 7, 20), ladownia=(0, 4, -8), latarnia=(0, 16, 9), echosonda=(5, 4, 4), wyciagarka=(-6, 4, 3))
    return s


def parowiec():
    """An iron steamer with two paddle wheels and a tall funnel."""
    s = Ship("parowiec", 9.2 / 46, 46, 26)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= -1: return "#7d2b22"
        if y == 4: return GOLD
        return "#39424f" if (z % 6 or y % 2) else "#5b6777"
    h.hull(46, 8.6, lambda t: -4 + 3 * max(0, .3 - t) * 3, 3, lambda t: 6 + 6 * max(0, .4 - t) + max(0, t - .85) * 4,
           side, lambda x, y, z: OAK[x // 3 % 4], bow=.45, stern=.8, rail=GOLD_DARK)
    for k in (1, -1):  # the boxes over the wheels
        for z in range(-8, 9):
            for y in range(3, 14):
                away = math.hypot(z + .5, y - 3)
                if 8.2 <= away <= 9.6:
                    for x in range(9, 13):
                        h.cubes[x if k > 0 else -1 - x, y, z + 2] = "#c8372b" if x < 12 else GOLD
    h.put(-6, 4, -4, 5, 6, 4, "#e9e4d4")  # the bridge
    h.put(-7, 7, -5, 6, 7, 5, OAK[2])
    h.both(5, 5, -3, 6, 5, -2, WARM)
    h.both(5, 5, 1, 6, 5, 2, WARM)
    h.both(6, 8, -5, 6, 10, -5, GOLD_DARK)
    h.both(6, 8, 5, 6, 10, 5, GOLD_DARK)
    h.both(6, 10, -5, 6, 10, 5, GOLD)
    h.put(-2, 8, 1, 1, 9, 4, "#7d2b22")
    h.put(-1, 8, -4, 0, 10, -4, DARK[2])
    h.put(-2, 11, -4, 1, 11, -4, GOLD)
    h.put(-4, 4, 9, 3, 9, 16, lambda x, y, z: "#4a5563" if y % 3 else GOLD_DARK)  # the boiler
    h.tube(1, (0, 12.5), 10, 28, 2.6, lambda a, o, y: "#c8372b" if 22 <= y <= 24 else "#1d2129" if y < 27 else IRON)
    h.both(5, 4, -13, 7, 5, -10, "#7d2b22")
    h.put(-1, 8, -22, 0, 10, -21, GOLD)
    w = s.part("kola", (0, 3, 2), "WHEEL")
    for k in (1, -1):
        for x in (10,):
            for a in range(8):
                for r in range(1, 9):
                    y, z = round(math.sin(a * math.pi / 4) * r), round(math.cos(a * math.pi / 4) * r)
                    w.cubes[x if k > 0 else -1 - x, 3 + y, 2 + z] = "#e2b23e" if r < 7 else "#b5483a"
        for a in range(8):
            y, z = round(math.sin(a * math.pi / 4) * 7.4), round(math.cos(a * math.pi / 4) * 7.4)
            for x in range(9, 12):
                w.cubes[x if k > 0 else -1 - x, 3 + y, 2 + z] = "#d8654f"
    s.seats = [(0, 10, 3), (6, 6, -11), (-6, 6, -11)]
    s.places["smoke"] = (0, 30, 12)
    outfit(s, naped=(0, 7, 20), ladownia=(0, 4, -13), latarnia=(0, 9, -19), echosonda=(4, 8, -3), wyciagarka=(-4, 4, -8))
    return s


ANCHOR = ("....##....", "...#..#...", "....##....", "..######..", "#...##...#", "##..##..##", ".##.##.##.", "...####...")


def galleon(name, hull, trim, cloth, mark, light, ghost=False):
    """Two masts, a castle at the stern and a figure under the bowsprit."""
    s = Ship(name, 11 / 46, 46, 17)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if ghost and noise(x, y // 2, z // 2, 3) < .12: return light
        if y <= -1: return hull[0]
        if y in (3, 6): return trim
        return hull[1 + int(noise(0, y, z // 7) * 3)]
    h.hull(46, 8, lambda t: -4 + 4 * max(0, .3 - t) * 3, 3,
           lambda t: 5 + 9 * max(0, .4 - t) + (5 if t > .72 else 0), side,
           lambda x, y, z: hull[3] if ghost else PINE[x // 2 % 3], bow=.42, stern=.86, rail=trim)
    h.put(-6, 4, 10, 5, 7, 21, hull[2])  # the castle, its deck and its lit windows
    h.put(-6, 8, 10, 5, 8, 21, hull[3] if ghost else OAK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 5, 9, x, 6, 9, light)
    h.put(-1, 4, 9, 0, 7, 9, DARK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 4, 22, x, 6, 22, light)
    for z in (-10, -5, 0, 5):  # guns
        h.both(7, 4, z, 8, 4, z + 1, "#15181d")
    h.both(1, 9, 17, 5, 9, 20, "#7d2b22" if not ghost else hull[3])
    h.put(2, 9, 12, 3, 9, 12, DARK[2])  # the wheel, low: the captain looks over it
    h.put(1, 9, 13, 4, 9, 13, trim)
    h.put(1, 11, 13, 4, 11, 13, trim)
    h.put(1, 10, 13, 1, 10, 13, trim)
    h.put(4, 10, 13, 4, 10, 13, trim)
    h.both(3, 4, -14, 5, 4, -11, hull[2])
    b = s.part("dziob", (0, 12, -28))
    b.put(-1, 11, -34, 0, 12, -19, hull[3])
    b.put(-1, 6, -26, 0, 10, -22, trim)
    b.put(-1, 11, -26, 0, 13, -24, trim)
    b.put(0, 13, -34, 0, 16, -34, hull[3])
    b.put(0, 14, -33, 0, 16, -30, mark)
    for part, z, tall, wide in (("fok", -9, 36, 10), ("grot", 6, 40, 11)):
        m = s.part(part, (0, 24, z), "SAIL")
        m.put(-1, 4, z - 1, 0, tall, z, hull[3] if ghost else DARK[2])
        m.put(-1, tall + 1, z, -1, tall + 3, z + 4, mark)
        for low, high, half in ((16, 25, wide), (28, tall - 2, wide - 3)):
            m.put(-half - 1, high + 1, z - 2, half, high + 1, z - 2, hull[3] if ghost else DARK[3])
            for y in range(low, high + 1):
                belly = round(2.4 * math.sin(math.pi * (y - low + 1) / (high - low + 3)))
                for x in range(-half, half):
                    if ghost and (noise(x // 2, y // 2, z, 4) < .17 or y < low + 4 * noise(x // 2, 0, z, 5)):
                        continue
                    c = cloth[0] if x // 4 % 2 else cloth[1]
                    if low == 16 and 17 <= y <= 24 and -5 <= x < 5 and ANCHOR[24 - y][x + 5] == "#":
                        c = mark
                    m.cubes[x, y, z - 3 - belly] = c
    s.seats = [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12)]
    outfit(s, naped=(0, 9, 21), ladownia=(0, 4, -4), latarnia=(-5, 11, 21), echosonda=(5, 9, 12), wyciagarka=(-4, 4, -1))
    return s


def fregata():
    return galleon("fregata", ["#1f2a3a", "#2c3a50", "#33435b", "#3b4d68"], GOLD, ("#f4efe0", "#e8e0c8"), "#c8372b", WARM)


def widmo():
    """The ghost ship: rotten planks with green light behind them and sails in rags."""
    glow = lit("#5dffb0")
    return galleon("widmo", ["#14201f", "#1b2c2b", "#233837", "#2c4644"], "#3f6f5f", (lit("#4fe3a4"), lit("#3cc78f")), lit("#c9ffe6"),
                   glow, True)


SHIPS = (tratwa, lodz, zaglowka, kuter, parowiec, fregata, widmo)
