"""Wielkie Łowisko: the seven first boats, from the raft to the ghost ship. How they are made: lowisko_boats.py."""
import math

import lowisko_boats_kit as kit
import lowisko_smooth as smooth
from lowisko import noise
from lowisko_boats import (CREAM, DARK, GOLD, GOLD_DARK, IRON, IRON_DARK, IRON_LIGHT, OAK, PINE, ROPE, ROPE_DARK, WARM, WHITE, Ship, barrel, coat,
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


def frigate(name, look):
    """Two masts, a castle at the stern with lit windows and a figure under the bowsprit."""
    s = Ship(name, 11 / 46, 46, 17)
    hull, trim, wood, cloths, mark, light, rope, ghost = (look[k] for k in ("hull", "trim", "wood", "sail", "mark", "light", "rope", "ghost"))
    h = s.part("kadlub", (0, 13, -1))
    stations = [(-22.4, .4, 11, 2), (-18.6, 3.5, 9.8, 3), (-13, 6.3, 8.6, 4), (-6, 7.8, 7.7, 4), (3, 8.2, 7.2, 4), (12, 8, 7.4, 4), (22, 6.7, 8.6, 3.4)]
    g = kit.lines(stations, [(-1, .45, -2), (0, .86, 0), (.45, .97, .6), (1, 1, 1.4)])
    kit.skin(h, g, [hull[0], hull[2], hull[3], hull[1]])
    kit.strake(h, g, 2, .5, .7, trim[1], sides=("up", "east"))
    kit.strake(h, g, 3, 1.2, .8, trim[1], lift=.3)
    kit.stem(h, g, 1, 1.2, trim[0])
    # the castle: higher sides at the stern with a rail of their own
    c = kit.lines([(9.6, 8.1, 11.6, 0), (15.6, 7.7, 11.9, 0), (22, 6.8, 12.8, 0)], [(.62, 1, 0), (1, .93, 0)])
    kit.skin(h, c, [hull[2], hull[1]])
    kit.strake(h, c, 1, 1.2, .8, trim[1], lift=.3)
    h.bar(c[0][0], (c[0][1][0], c[0][1][1] + .6, c[0][1][2]), 1.2, 1.1, trim[1], sides=("north", "east", "west", "up"), mirror=True)
    kit.transom(h, g, [hull[0], hull[2], hull[2]])
    kit.transom(h, c, [hull[3]], post=trim[0])
    h.slat((-6.7, 12.9, 21.8), (6.7, 13.7, 22.7), trim[1])
    h.slat((-7, 7.6, 21.8), (7, 8.3, 22.7), trim[0])
    for x in (-4.6, 0, 4.6):
        kit.window(h, -2, 22.4, (x - 1.2, 9.2), (x + 1.2, 11.8), light, trim[0])
    kit.deck(h, g, 4, -18, 10, wood, wood[0])
    kit.deck(h, g, 6.6, -21, -15, wood[::-1], wood[0])  # a step up at the bow
    h.slat((-5.6, 4, -15.4), (5.6, 6.6, -15), hull[2], sides=("south",))
    kit.deck(h, c, 9, 9.7, 21.8, wood, wood[0])
    h.slat((-7.7, 4, 9.6), (7.7, 9, 10), hull[2], sides=("north",))  # the wall of the castle: a door between two windows
    h.slat((-7.7, 8.5, 9.2), (7.7, 9.1, 10), trim[1], sides=("north", "up", "south"))
    kit.window(h, 2, 9.6, (-1.3, 4.1), (1.3, 7.6), DARK[1] if not ghost else light, trim[0])
    for x in (-4.6, 4.6):
        kit.window(h, 2, 9.6, (x - 1.2, 5.2), (x + 1.2, 7.3), light, trim[0])
    for k in range(3):  # stairs to the captain
        h.slat((4.4, 4, 6.4 + k), (7.2, 5.2 + k * 1.3, 7.4 + k), wood[2], sides=("up", "north", "west"))
    for z in (-10.4, -5, .4, 5.8):  # guns behind their ports
        x = kit.beam(g, z, 5.2)
        h.slat((x - .3, 4.2, z - 1), (x + .22, 6.4, z + 1), trim[0], sides=("east", "up", "north", "south"), mirror=True)
        h.slat((x - .3, 4.55, z - .65), (x + 1.3, 5.85, z + .65), {"east": "#0c0e12", "": "#2a2f38"}, sides=("east", "up", "north", "south"), mirror=True)
    # the captain: a wheel that is low enough to look over it, and the bench
    h.bar((2.9, 9, 12), (2.9, 11.2, 12), .8, .8, DARK[1], sides=kit.AROUND)
    for turn in (0, 45, 90, 135):
        h.slat((1.4, 11, 12.5), (4.4, 11.45, 12.9), trim[1] if turn % 90 else trim[0], (0, 0, turn), sides=("north", "south", "up", "down"))
    for x in (-3.8, 2.9):
        h.slat((x - 2, 9, 17), (x + 2, 10, 20.4), look["seat"], sides=("up", "north", "east", "west"))
        h.slat((x - 2, 9, 20.4), (x + 2, 12.6, 21), look["seat"], (8, 0, 0), sides=("up", "north", "east", "west"))
    for x in (-1, 1):  # the crew sits on chests, a hatch between them
        h.slat((x * 4.4 - 1.3, 4, -13), (x * 4.4 + 1.3, 5, -9.6), wood[0], sides=kit.OPEN)
    h.slat((-2.8, 4, -4.8), (2.8, 4.7, .4), wood[0], sides=kit.OPEN)
    for k in range(3):
        h.slat((-2.3, 4, -4.4 + k * 1.6), (2.3, 4.8, -3.3 + k * 1.6), hull[0], sides=("up",))
    for z, high in ((-9, 33), (6, 36.4)):  # ropes from the rail to the masts, with steps to climb
        x, y = kit.beam(g, z, 99), 7.6
        for dz in (.8, 3.6):
            h.bar((x, y, z + dz), (.4, high, z + .4), .28, .28, rope, sides=kit.AROUND, mirror=True)
        for t in (.14, .28, .42):
            at = x + (.4 - x) * t, y + (high - y) * t
            h.bar((*at, z + .8 - .4 * t), (*at, z + 3.6 - 3.2 * t), .22, .22, rope, sides=("up", "east", "west"), mirror=True)
    b = s.part("dziob", (0, 12, -28))
    b.bar((0, 9.6, -19), (0, 15.4, -35), 1.5, 1.5, wood[1], sides=("up", "down", "east", "west", "north"))
    b.bar((0, 14.9, -33.4), (0, 15.6, -35.4), 1.8, 1.8, trim[1])
    figure(b, g, trim)
    masts = (("fok", -9, 36.5, 10, 7), ("grot", 6, 40, 11, 8))
    for part, z, tall, wide, top in masts:
        m = s.part(part, (0, 24, z), "SAIL")
        kit.mast(m, 0, z, 4, tall, 1.8, wood[0] if ghost else DARK[2])
        m.slat((-1.7, 26.2, z - 1.7), (1.7, 27, z + 1.7), wood[1], sides=smooth.SIDES)  # the crow's nest
        for low, high, below, above, belly, sign in ((16, 25.6, wide, wide, 3, True), (28, tall - 2.4, top, top, 2.2, False)):
            m.bar((-above - 1.4, high, z - 1.5), (above + 1.4, high, z - 1.5), 1.1, 1.2, wood[0] if ghost else DARK[3], sides=smooth.SIDES)
            torn = look["torn"].get((part, sign), ())
            tone = (lambda r, c: cloths[1 if c == 1 else 0]) if not ghost else (lambda r, c: cloths[(r + c) % 2])
            spot = kit.cloth(m, lambda t: (-below + (below - above) * t, below - (below - above) * t), (low, high - .2), belly, z - 1.5, tone,
                             rows=3 if sign else 2, back=cloths[2], holes=torn)
            if sign:
                anchor(m, spot, mark, ghost)
        m.bar((0, tall, z), (0, tall + 3.6, z), .5, .5, trim[1], sides=kit.OPEN)
        m.slat((-.12, tall + .4, z + .2), (.12, tall + 3.2, z + 3.4), mark, sides=("east", "west", "up", "down"))
        m.slat((-.1, tall + 1, z + 3.3), (.1, tall + 2.6, z + 6), mark, sides=("east", "west", "up", "down", "south"))
    s.seats = [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12)]
    outfit(s, naped=(0, 9, 22), ladownia=(0, 4.8, -2), latarnia=(-5.6, 12.4, 21), echosonda=(5, 9, 12), wyciagarka=(-4, 4, 3.4))
    return s


def figure(b, g, trim):
    """Under the bowsprit: a golden figure whose wings lie against the bow."""
    b.bar((0, 4.4, -22.8), (0, 11.2, -25.6), 1.7, 1.6, trim[0], sides=("north", "east", "west"))
    b.slat((-1.05, 10.2, -27.2), (1.05, 12.2, -25), trim[1], (18, 0, 0))
    for k, (y, z, far) in enumerate(((9.2, -21.8, 5.4), (7.9, -21.4, 4), (6.6, -21, 2.8))):
        to = z + far
        b.bar((kit.beam(g, z, y) + .3, y - .7, z), (kit.beam(g, to, y + .6) + .35, y + .5, to), .5, .9, trim[1 - k % 2], sides=("east", "up", "down", "south"), mirror=True)


def anchor(m, spot, mark, ghost):
    """The sign on a sail: a shank with a ring, a stock and two arms."""
    def line(x1, y1, x2, y2, wide):
        (_, _, a), (_, _, b) = spot(x1, y1), spot(x2, y2)
        m.bar((x1, y1, a - .3), (x2, y2, b - .3), *((wide, .3) if abs(y2 - y1) > abs(x2 - x1) else (.3, wide)), mark, sides=("north",))
    line(0, 18.2, 0, 23, 1.1)
    line(-2, 22, 2, 22, .9)
    for x in (-1, 1):
        line(0, 18.2, x * 2.6, 19.2, 1.1)
        line(x * 2.6, 19, x * 3.8, 21, 1)
        line(x * .1, 24.7, x * .95, 23.75, .5)
        line(x * .1, 22.8, x * .95, 23.75, .5)


def fregata():
    s = frigate("fregata", {
        "hull": [coat(0, .5), coat(0, .68), coat(0, .84), coat(0, 1)], "trim": coat(1, .74, 1), "wood": PINE, "sail": coat(2, .96, 1, .9),
        "mark": "#c8372b", "light": WARM, "rope": "#7d6a4c", "seat": "#a8322a", "torn": {}, "ghost": False})
    s.coats = ["#34507e", GOLD, "#fffaee"]
    return s


def widmo():
    """The ghost ship: rotten planks with green light behind them and sails in rags."""
    glow = lit("#5dffb0")
    return galleon("widmo", ["#14201f", "#1b2c2b", "#233837", "#2c4644"], "#3f6f5f", (lit("#4fe3a4"), lit("#3cc78f")), lit("#c9ffe6"),
                   glow, True)


SHIPS = (tratwa, lodz, zaglowka, kuter, parowiec, fregata, widmo)
