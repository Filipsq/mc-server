"""Groundbait (Groundbait.java), what it is thrown with (Thrower.java) and what fish are carried in (Bag.java) as small models.

They are put together from cubes like the baits of lowisko_lures.py and share one picture of 16 by 16 colours. The rocket and
the little boat fly and sail through the game with the end that points to -z here in front. lowisko_map.py makes the pictures
of the windows from all of them; the rings on the water are in lowisko_events.py.
"""
import math

from lowisko_lures import Lump, noise

PICTURE = "paleta_zaneta"
MOST = 1250  # faces of one model
INK = "#1a1420"


def tones(seed, *colours):
    """Every small lump of cubes has one of these colours, the first ones more often."""
    def paint(x, y, z):
        n = noise(x // 3, y // 3, z // 3, seed)
        return colours[min(len(colours) - 1, int(n * n * len(colours) * 1.15))]
    return paint


def fish(m, x, y, z, body, fin, up=1):
    """The tail of a fish that looks out of something."""
    m.put(x - 1, y, z - 1, x + 1, y + 3 * up, z + 1, body) if up > 0 else m.put(x - 1, y - 3, z - 1, x + 1, y, z + 1, body)
    for i in range(4):
        m.put(x - 1 - i, y + 4 + i, z, x - i, y + 4 + i, z + 1, fin)
        m.put(x + i, y + 4 + i, z, x + 1 + i, y + 4 + i, z + 1, fin)
    m.put(x - 1, y + 4, z, x + 1, y + 5, z + 1, fin)


# ---------------------------------------------------------------- groundbait


def okruszki():
    """A ball of crumbs on the checked cloth of a grandmother."""
    m = Lump()
    for x in range(-11, 11):
        for z in range(-11, 11):
            lift = max(0, max(abs(x + .5), abs(z + .5)) - 7.5)
            if abs(x + .5) + abs(z + .5) < 19:
                m.put(x, -8 + round(lift * .9), z, x, -8 + round(lift * .9), z, "#e2483d" if (x // 3 + z // 3) % 2 else "#fff4ea")
    m.ball(0, 0, 0, 7.6, tones(5, "#eccb93", "#f6e2b8", "#cf9450", "#a96a30"))
    for x, y, z, size in ((-6, 5, 3, 2), (6, 3, 4, 1.8), (-3, -3, 7, 2.1), (4, -5, 6, 1.7), (-8, -2, 1, 1.8), (8, -3, -1, 1.8)):
        m.ball(x, y, z, size, tones(9, "#f6e2b8", "#cf9450"))
    # A slice of bread with its crust.
    for x in range(-1, 9):
        for y in range(4, 14):
            edge = x in (-1, 8) or y in (4, 13) or y == 12 and x in (0, 7)
            if not (y == 13 and x in (-1, 0, 7, 8)):
                m.put(x, y, -1, x, y, 1, "#a96a30" if edge else "#fff1cf")
    # And a heart on it.
    for y, row in enumerate((".#..#.", "######", "######", ".####.", "..##..")):
        for x, letter in enumerate(row):
            if letter == "#":
                m.put(1 + x, 11 - y, 2, 1 + x, 11 - y, 2, "#ff5f73")
    return m


def konfetti():
    """Maize that shines, and confetti all over it."""
    m = Lump()

    def grain(x, y, z):
        row = (y + 20) // 3
        around = int((math.atan2(z, x) + math.pi) * 3.6 + row % 2 * .5)
        return ("#ffd21f", "#ffe873", "#ffb81c")[(around + row) % 3] if (y + 20) % 3 else "#e08e12"

    m.ball(0, 0, 0, 8.6, grain)
    party = ("#ff4f8b", "#36c5ff", "#5fe06b", "#a06bff", "#ffffff", "#ff7a2c")
    for i in range(46):
        height = 1 - 2 * (i + .5) / 46
        angle = i * 2.399963
        flat = math.sqrt(1 - height * height)
        x, y, z = (round(9 * v) for v in (flat * math.cos(angle), height, flat * math.sin(angle)))
        m.put(x, y, z, x + (i % 2), y + (i + 1) % 2, z, party[i % 6])
    for i, (x, y) in enumerate(((-10, 8), (-7, 12), (0, 13), (7, 11), (11, 6), (-12, 1), (12, -1), (3, 16), (-4, 17))):
        m.put(x, y, 2, x + 1, y + (i % 2), 2, party[(i + 2) % 6])
    # Two leaves of the cob.
    for side in (-1, 1):
        for i in range(8):
            m.put(side * (3 + i) - 1, -9 + i // 2, 3 - i // 3, side * (3 + i) + 1, -7 + i // 2, 4 - i // 3, "#3fae4e" if i % 3 else "#7bd46a")
    return m


def mgielka():
    """A pink cloud that looks at you like a shrimp."""
    m = Lump()
    puff = tones(11, "#ff9fb4", "#ffb9c8", "#ff86a2")
    for x, y, z, size in ((0, 0, 0, 7.2), (-8, -2, 0, 4.6), (8, -2, 0, 4.8), (-4, 5, -1, 4.6), (5, 5, -1, 4.4), (-3, -5, 2, 4.2), (4, -5, 2, 4.2), (12, -4, 0, 2.8), (-12, -4, 0, 2.6)):
        m.ball(x, y, z, size, lambda a, b, c: "#ffd9e2" if b > y + size * .45 else puff(a, b, c))
    for x in (-5, 3):
        m.put(x, 0, 7, x + 2, 4, 8, "#ffffff")
        m.put(x + 1, 0, 9, x + 2, 2, 9, INK)
        m.put(x + 1, 2, 9, x + 1, 2, 9, "#8fe9ff")
    m.put(-1, -3, 7, 1, -3, 8, "#a02f55")
    m.put(-7, -2, 6, -6, -2, 7, "#ff5f8a")
    m.put(6, -2, 6, 7, -2, 7, "#ff5f8a")
    # The long feelers of a shrimp.
    for side in (-1, 1):
        for i in range(12):
            x = side * (3 + round(i * .75))
            m.put(x, 8 + round(6 * math.sin(i * .2)), 1, x, 9 + round(6 * math.sin(i * .2)), 1, "#ff6f8c")
        m.put(side * 12 - 1, 11, 1, side * 12 + 1, 13, 1, "#ffd9e2")
    # Its tail looks out at the back.
    for i in range(5):
        m.put(13 + i, -2 + i, -1, 14 + i, 1 + i, 1, "#ff6f8c" if i % 2 else "#ffb9c8")
    m.put(17, 3, -3, 20, 6, 3, "#ff5f8a")
    return m


def kule():
    """Hard balls that only strong fish can bite: the biggest one shows what it can lift."""
    m = Lump()
    dough = tones(13, "#b06c36", "#9c5a2a", "#c07a40")
    m.ball(0, -5, 0, 7.6, dough)
    for side in (-1, 1):
        m.ball(side * 9, -3, 0, 3, dough)
        m.ball(side * 10, 2, 0, 2.5, dough)
        m.ball(side * 9, 7, 0, 2.7, "#c98648")
        # The weights.
        for x, size in ((13, 4.4), (15, 3.2)):
            for a in range(-5, 6):
                for b in range(-5, 6):
                    if a * a + b * b <= size * size:
                        m.put(side * x, 7 + a, b, side * (x + (x == 13)), 7 + a, b, "#2b3440" if a * a + b * b > (size - 1.4) ** 2 else "#5a6572")
    m.put(-15, 7, 0, 15, 7, 0, "#dfe8f2")
    for side in (-1, 1):
        m.put(side * 9 - 1, 6, 1, side * 9 + 1, 8, 2, "#c98648")
    # The band around its head.
    band = {}
    for x in range(-9, 10):
        for y in range(-2, 1):
            for z in range(-9, 10):
                if (x, y, z) not in m.cubes and any((x + a, y, z + b) in m.cubes for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) and abs(x) < 8:
                    band[x, y, z] = "#ffffff" if y == -1 else "#ff4a4a"
    m.cubes |= band
    for x in (-5, 2):
        m.put(x, -6, 6, x + 3, -4, 7, "#ffffff")
        m.put(x + (2 if x < 0 else 0), -6, 8, x + (3 if x < 0 else 1), -5, 8, INK)
        m.put(x, -3, 6, x + 3, -3, 8, "#4a2410")
    # A moustache like that of the strongest man at the fair.
    m.put(-4, -9, 6, 4, -8, 8, INK)
    m.put(-6, -8, 5, -5, -7, 7, INK)
    m.put(5, -8, 5, 6, -7, 7, INK)
    m.put(0, -8, 8, 0, -8, 8, "#9c5a2a")
    return m


def halibut():
    """So fat that it is nearly round. Both of its eyes are on the same side, as they should be."""
    m = Lump()
    for x in range(-11, 12):
        for y in range(-9, 10):
            for z in range(-5, 6):
                if (x / 11) ** 2 + (y / 9) ** 2 + (z / 5) ** 2 <= 1:
                    spot = noise(x // 3, y // 3, 1, 23) < .22
                    m.cubes[x, y, z] = "#c8fff0" if y < -4 else "#1f8f83" if spot and z > 1 else "#53d8c2" if y > 3 else "#36bca8"
    # The fins above and below.
    for x in range(-8, 9):
        high = round(math.sqrt(1 - (x / 11) ** 2) * 9)
        long = 2 + (x % 3 == 0) + (abs(x) < 5)
        m.put(x, high, 0, x, high + long, 0, "#1f8f83" if x % 3 else "#8ff2df")
        m.put(x, -high - long, 0, x, -high, 0, "#1f8f83" if x % 3 else "#8ff2df")
    # The tail.
    m.put(11, -2, -1, 13, 2, 1, "#2aa595")
    for i in range(5):
        m.put(13 + i, -3 - i, 0, 14 + i, 3 + i, 0, "#1f8f83" if i % 2 else "#53d8c2")
    for x, y in ((-7, 3), (-3, 5)):
        m.put(x, y, 4, x + 2, y + 2, 5, "#ffffff")
        m.put(x, y, 6, x + 1, y + 1, 6, INK)
    # The satisfied mouth, and a cheek.
    m.put(-11, -2, 1, -7, -2, 4, "#0f4f4a")
    m.put(-6, -1, 4, -6, -1, 5, "#0f4f4a")
    m.put(-5, -3, 4, -3, -2, 5, "#ff9fb4")
    # Oil drips from it: this is what the big ones smell from far away.
    for x, y in ((-12, 9), (6, 13), (14, 8), (-6, -14), (4, -14)):
        m.put(x, y, 1, x + 1, y + 1, 2, "#ffe14a")
        m.put(x, y + 2, 1, x, y + 2, 1, "#fff6b8")
    return m


def melisa():
    """A cup of herbs that has fallen asleep over itself: the one groundbait that calls nothing and calms everything."""
    m = Lump()
    glaze = tones(31, "#fff6e4", "#fffdf6", "#f2e2c6")
    for y in range(-11, 5):
        wide = 6.2 + 3.1 * min(1, ((y + 11) / 9) ** .6)
        for x in range(-10, 11):
            for z in range(-10, 11):
                if x * x + z * z <= wide * wide:
                    rim = y == 4 and x * x + z * z > (wide - 2) ** 2
                    m.cubes[x, y, z] = "#5aa83a" if y in (2, 3) or rim else glaze(x, y, z)
    # The tea, and the handle.
    for x in range(-7, 8):
        for z in range(-7, 8):
            if x * x + z * z <= 7.2 ** 2:
                m.cubes[x, 4, z] = "#c9d64a" if noise(x // 2, 1, z // 2, 33) < .7 else "#e6ee86"
    for x, y in ((10, 1), (11, 1), (12, 0), (13, -1), (13, -2), (13, -3), (13, -4), (12, -5), (11, -6), (10, -6)):
        m.put(x, y, -1, x + (x < 13), y, 1, "#f2e2c6")
    # Leaves with a light vein, and two small flowers.
    for x, y, z, side, long, leaf in ((-3, 5, 1, -1, 8, "#5fb83e"), (3, 5, 2, 1, 8, "#79cf4e"), (0, 5, -2, 1, 5, "#4a9c33"), (-1, 5, 3, -1, 5, "#8fdc62")):
        for i in range(long):
            half = round(2.6 * math.sin((i + 1) / (long + 1) * math.pi))
            up = y + round(i * .9)
            m.put(x + side * i - half // 2, up - half // 2, z, x + side * i + half // 2, up + half - half // 2, z, leaf)
            m.cubes[x + side * i, up, z + 1] = "#c4f29a"
    for x, y, z in ((-1, 10, 1), (7, 6, 4)):
        for a, b in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            m.put(x + a, y + b, z, x + a, y + b, z, "#ffffff")
        m.put(x, y, z, x, y, z + 1, "#ffd84a")
    # It sleeps: closed eyes, a small smile and red cheeks.
    for x in (-6, 3):
        m.put(x, -3, 8, x + 3, -3, 10, INK)
        m.put(x - 1, -2, 8, x - 1, -2, 9, INK)
        m.put(x + 4, -2, 8, x + 4, -2, 9, INK)
    m.put(-1, -6, 8, 1, -6, 9, INK)
    m.put(-7, -6, 7, -5, -5, 8, "#ff9fb4")
    m.put(5, -6, 7, 7, -5, 8, "#ff9fb4")
    # And it snores.
    for x, y, size, colour in ((9, 10, 5, "#8fe9ff"), (15, 16, 4, "#c4f4ff")):
        m.put(x, y + size, 3, x + size, y + size, 4, colour)
        m.put(x, y, 3, x + size, y, 4, colour)
        for i in range(size + 1):
            m.put(x + i, y + i, 3, min(x + size, x + i + 1), y + i, 4, colour)
    return m


# ---------------------------------------------------------------- what it is thrown with


def reka():
    """An open hand with a heap of crumbs, some of them already on their way."""
    m = Lump()
    skin, shade, light = "#f0b48c", "#d99468", "#ffd2b0"
    # The sleeve of a fisherman's jumper with its white cuff.
    m.put(-14, -6, -5, -8, 2, 5, lambda x, y, z: "#1d5f9e" if x % 3 == 0 else "#2f86cf")
    m.put(-7, -7, -6, -6, 3, 6, "#fff4ea")
    # The palm, then four fingers that keep the crumbs from falling, and the thumb.
    m.put(-5, -4, -6, 5, -1, 6, lambda x, y, z: shade if y < -3 else skin)
    for finger, (length, high) in enumerate(((10, 2), (12, 3), (12, 3), (10, 2))):
        z = -6 + finger * 3 + (finger > 1)
        m.put(6, -4, z, length, -1, z + 2, lambda x, y, z: shade if y < -3 else skin)
        m.put(length - 1, 0, z, length + 1, high, z + 2, skin)
        m.put(length - 1, high, z, length + 1, high, z + 2, light)
    m.put(-4, -3, 7, 2, 0, 9, lambda x, y, z: shade if y < -2 else skin)
    m.put(1, 1, 7, 3, 3, 9, light)
    crumbs = tones(5, "#eccb93", "#f6e2b8", "#cf9450", "#a96a30")
    for x, y, z, size in ((0, 0, 0, 5.4), (4, 1, -2, 3.2), (-3, 1, 2, 3)):
        m.ball(x, y, z, size, crumbs)
    for x in range(-5, 6):
        for y in range(-6, -4):
            for z in range(-6, 7):
                m.cubes.pop((x, y, z), None)
    for x, y, z, size in ((-3, 9, 1, 1.8), (4, 11, 0, 2.2), (9, 8, 2, 1.6), (0, 14, -1, 1.4), (11, 13, 1, 1.3)):
        m.ball(x, y, z, size, tones(9, "#f6e2b8", "#cf9450"))
    return m


def proca():
    m = Lump()
    wood = lambda x, y, z: "#a9713a" if (y + x // 2) % 5 else "#8a5626"
    m.put(-2, -13, -1, 1, 1, 2, wood)
    m.put(-2, -11, -2, 1, -5, 3, lambda x, y, z: "#4a7fd0" if y % 2 else "#2f5fb0")
    for i in range(12):
        away = round(1 + 6.4 * math.sin(min(1, i / 8) * math.pi / 2))
        for side in (-1, 1):
            m.put(side * away - 2, i, -1, side * away + 1, i + 1, 2, wood)
    for side in (-1, 1):
        x = side * 7
        m.put(x - 2, 11, -2, x + 1, 13, 3, "#e2483d")
        # The rubber, pulled down to the one who shoots.
        for i in range(13):
            m.put(round(x * (1 - i / 14)), 12 - i // 2, 3 + i // 2, round(x * (1 - i / 14)), 13 - i // 2, 3 + i // 2, "#ff6a5e")
    m.put(-4, 4, 8, 3, 8, 9, "#6b4022")
    m.ball(-.5, 6.5, 11, 3.4, tones(5, "#ffd84a", "#ffe99a", "#e0a01e"))
    return m


def rakieta():
    """The nose is at -z. It opens when it falls into the water."""
    m = Lump()
    for z in range(-15, 10):
        r = 4.4 if z > -7 else 4.4 * math.sqrt(max(0, (z + 16) / 10))
        for x in range(-5, 6):
            for y in range(-5, 6):
                if x * x + y * y <= r * r + .3:
                    m.cubes[x, y, z] = "#ff4a3d" if z < -7 else "#ffd84a" if z in (-7, 5) else "#e8edf2" if z < 5 else "#ff4a3d"
    # Through the holes one sees what is in it.
    for z in (-4, 0, 3):
        for x, y in ((-1, 4), (0, 4), (4, 0), (4, -1), (-4, 0), (-4, -1)):
            m.cubes[x, y, z] = "#e0a01e"
            m.cubes[x, y, z + 1] = "#ffd84a"
    # Four fins, wider at the end.
    for i in range(6):
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for r in range(4, 6 + i // 2 + 1):
                m.cubes[a * r, b * r, 4 + i] = "#2f7fe0" if r < 6 + i // 2 else "#7cc0ff"
    m.put(-2, -2, 10, 2, 2, 11, "#5a6572")
    m.put(-1, -1, 12, 1, 1, 13, "#ff9a1c*15")
    m.put(0, 0, 14, 0, 0, 16, "#ffe14a*15")
    return m


def lodka():
    """A small boat with a big heap of groundbait, an aerial and a light; the bow is at -z."""
    m = Lump()
    for z in range(-13, 12):
        wide = 6 if z > -5 else round(6 * math.sqrt(max(0, (z + 14) / 10)))
        for y in range(-1, 5):
            half = wide - (2 if y == -1 else 1 if y == 0 else 0)
            for x in range(-half, half + 1):
                edge = abs(x) == half or z == 11 or (x, y, z - 1) not in m.cubes and z < -5
                if y < 2 or edge or abs(x) >= half - 1 and z < -5:
                    m.cubes[x, y, z] = "#c22f2a" if y < 1 else "#ffffff" if y == 1 else "#ff5a3c" if y < 4 else "#ffd84a"
    m.put(-3, 2, -8, 3, 3, -6, "#8fd8ff")
    # The bin with groundbait.
    m.put(-5, 2, -4, 5, 6, 6, lambda x, y, z: "#2b3440" if y < 6 else "#465463")
    for x in range(-4, 5):
        for z in range(-3, 6):
            top = 6 + max(0, round(3.4 - .55 * math.hypot(x, z - 1.5)))
            m.put(x, 6, z, x, top, z, tones(5, "#eccb93", "#ffd84a", "#c98648"))
    # The aerial with its light, the motor and the screw.
    m.put(4, 5, 9, 4, 15, 9, "#dfe8f2")
    m.put(3, 16, 8, 5, 18, 10, "#ff3d3d*15")
    m.put(-4, 4, 7, 2, 6, 10, "#ffffff")
    m.put(-3, 7, 8, 0, 7, 9, "#36c5ff*12")
    m.put(-1, 0, 12, 1, 2, 13, "#2b3440")
    m.put(-3, 1, 14, 3, 1, 14, "#dfe8f2")
    m.put(0, -2, 14, 0, 4, 14, "#dfe8f2")
    # It looks where it goes.
    for side in (-1, 1):
        m.put(side * 3 - 1, 2, -12, side * 3 + 1, 4, -11, "#ffffff")
        m.put(side * 3, 2, -13, side * 3, 3, -13, INK)
    return m


# ---------------------------------------------------------------- what fish are carried in


def torba():
    """A bag on a belt."""
    m = Lump()
    for x in range(-15, 16):
        z = -4 - round(abs(x) * .18)
        m.put(x, 1, z, x, 4, z, "#5a3018" if x % 5 else "#ffc93c" if abs(x) > 11 else "#7a4425")
    for x in range(-10, 11):
        for y in range(-10, 6):
            for z in range(-4, 5):
                if (abs(x) / 10.4) ** 3 + (abs(y + 2) / 8.4) ** 4 + (max(0, z) / 7) ** 4 <= 1:
                    m.cubes[x, y, z] = "#b9764a" if y > -8 else "#8f522c"
    # The flap with its seam, and the buckle.
    for x in range(-9, 10):
        low = 0 - round(4.4 * math.sqrt(max(0, 1 - (x / 9.6) ** 2)))
        front = 5 if abs(x) < 8 else 4
        m.put(x, low, front, x, 5, front, "#e09a63")
        m.put(x, low - 1, front, x, low - 1, front, "#7a4425")
        m.put(x, 5, -3, x, 6, front - 1, "#e09a63")
        if x % 2 and abs(x) < 9:
            m.put(x, low + 1, front + 1, x, low + 1, front + 1, "#fff1cf")
    m.put(-2, -7, 5, 2, -1, 6, "#7a4425")
    m.put(-3, -6, 7, 3, -2, 7, "#ffc93c")
    m.put(-1, -5, 7, 1, -3, 7, "#7a4425")
    m.put(0, -4, 8, 1, -4, 8, "#ffe99a")
    # Two that did not quite fit in.
    fish(m, 5, 6, 0, "#5fc4ff", "#2f8fe0")
    m.ball(-4, 8, 0, 3.3, "#ff9a5a")
    m.put(-7, 8, 2, -6, 10, 3, "#ffffff")
    m.put(-2, 8, 2, -1, 10, 3, "#ffffff")
    m.put(-6, 8, 4, -6, 9, 4, INK)
    m.put(-2, 8, 4, -2, 9, 4, INK)
    return m


def round_wall(m, y, r, colour, thick=1.2):
    for x in range(-math.ceil(r), math.ceil(r) + 1):
        for z in range(-math.ceil(r), math.ceil(r) + 1):
            if r - thick <= math.hypot(x, z) <= r:
                m.cubes[x, y, z] = colour(x, y, z) if callable(colour) else colour


def wiadro():
    m = Lump()
    for y in range(-11, 4):
        r = 6.4 + (y + 11) // 3 * .6
        tin = "#7f8d9a" if y in (-11, 3) else "#eef4f9" if y in (-6, -1) else "#b9c6d2"
        round_wall(m, y, r, tin)
        if y == -11:
            m.put(-6, y, -6, 6, y, 6, lambda x, a, z: m.cubes.get((x, a, z), "#7f8d9a"))
            for p in [p for p in m.cubes if p[1] == y and math.hypot(p[0], p[2]) > r]:
                del m.cubes[p]
    for x in range(-8, 9):
        for z in range(-8, 9):
            if math.hypot(x, z) < 7.6:
                m.cubes[x, 1, z] = "#59c8f2" if (x + 2 * z) % 5 else "#b8f0ff"
    # The handle.
    for i in range(33):
        a = math.pi * i / 32
        x, y = round(9.4 * math.cos(a)), 3 + round(12 * math.sin(a))
        m.put(x, y, 0, x, y, 0, "#5a6572")
    m.put(-3, 14, -1, 3, 16, 1, "#c98a45")
    for side in (-1, 1):
        m.put(side * 9 - 1, 2, -1, side * 9, 4, 1, "#5a6572")
    fish(m, -3, 2, 1, "#ff8a3c", "#ffb45a")
    # And one that looks over the edge.
    m.ball(4, 4, 3, 3.2, "#5fe08a")
    m.put(2, 5, 6, 3, 6, 6, "#ffffff")
    m.put(5, 5, 6, 6, 6, 6, "#ffffff")
    m.put(3, 5, 7, 3, 5, 7, INK)
    m.put(5, 5, 7, 5, 5, 7, INK)
    m.put(3, 3, 6, 5, 3, 6, "#1f7a45")
    return m


def kosz():
    """The basket of a fisherman, with a lid."""
    m = Lump()

    def woven(x, y, z):
        turn = (x // 2 + z // 2 + (y + 20) // 2) % 2
        return "#d9a552" if turn else "#a9742c"

    for y in range(-9, 4):
        belly = 1 + .10 * math.sin((y + 9) / 13 * math.pi)
        for x in range(-12, 13):
            for z in range(-7, 8):
                if (abs(x) / (10.4 * belly)) ** 4 + (abs(z) / (6.4 * belly)) ** 4 <= 1:
                    m.cubes[x, y, z] = woven(x, y, z)
    for y, colour in ((-9, "#7d5220"), (4, "#7d5220"), (5, None), (6, None)):
        for x in range(-12, 13):
            for z in range(-7, 8):
                if (abs(x) / (11.4 if y < 6 else 9.6)) ** 4 + (abs(z) / (7 if y < 6 else 5.4)) ** 4 <= 1:
                    m.cubes[x, y, z] = colour or ("#f0c678" if (x // 2 + z // 2) % 2 else "#d9a552")
    # The hole in the lid with a fish in it, the straps and the clasp.
    m.put(2, 6, -2, 7, 6, 2, "#4a2a18")
    fish(m, 4, 6, 0, "#ff6f8c", "#ffa9bb")
    for x in (-8, -7):
        m.put(x, -8, 8, x, 7, 8, "#6b3f24")
        m.put(x, 7, -7, x, 7, 8, "#6b3f24")
    m.put(-1, 0, 8, 1, 5, 8, "#6b3f24")
    m.put(-1, 1, 9, 1, 3, 9, "#ffc93c")
    for i in range(25):
        a = math.pi * i / 24
        x, y = round(11.5 * math.cos(a)), 4 + round(11 * math.sin(a))
        m.put(x, y, -7, x, y, -6, "#8a5a34")
    return m


def siatka():
    """A long net with rings: it hangs in the water and the fish swim in it."""
    m = Lump()
    cords = [(round(6.6 * math.cos(a)), round(6.6 * math.sin(a))) for a in (math.radians(9 + 24 * i) for i in range(15))]
    for x, z in cords:
        m.put(x, -15, z, x, 10, z, "#3fbf86" if z > 0 else "#1f7a52")
    for y in range(-15, 11):
        if y in (-15, -7, 1, 9, 10):
            round_wall(m, y, 7.4, "#e6eef5" if y != 9 else "#a9b6c4")
        elif y in (-11, -3, 5):
            round_wall(m, y, 7.2, lambda x, a, z: "#3fbf86" if z > 0 else "#1f7a52", 1)
    m.put(-4, -15, -4, 4, -15, 4, "#1f7a52")
    for y, body, fin, way in ((-10, "#ff8a3c", "#ffd0a0", 1), (-2, "#5fc4ff", "#c4ecff", -1), (6, "#ffd84a", "#fff3b0", 1)):
        m.put(-3, y - 2, -1, 3, y + 1, 2, body)
        m.put(-way * 5 - (way < 0), y - 2, 0, -way * 5 + (way > 0), y + 2, 1, fin)
        m.put(way * 2, y - 1, 3, way * 2, y, 3, INK)
    # The stick with which it stands at the shore.
    m.put(-1, 10, -9, 1, 12, -7, "#5a6572")
    m.put(-1, 11, -10, 0, 18, -9, "#c98a45")
    return m


def ice(m, x1, x2, z1, z2, y, seed, high=2.4):
    middle = ((x1 + x2) / 2, (z1 + z2) / 2)
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            part = 1 - max(abs(x - middle[0]) / (x2 - x1 + 1), abs(z - middle[1]) / (z2 - z1 + 1)) * 2
            top = y + round(high * min(1, 2 * part) * (.55 + .6 * noise(x // 2, 0, z // 2, seed)))
            m.put(x, y, z, x, top, z, lambda a, b, c: ("#ffffff", "#d8f6ff", "#a9e4fb")[int(noise(a // 2, b, c // 2, seed) * 3)])


def skrzynka():
    """A box that keeps cold, its lid open, with ice and fish."""
    m = Lump()
    m.put(-11, -10, -6, 11, 1, 6, lambda x, y, z: "#1c5fb8" if y < -8 else "#2f86ea")
    m.put(-11, 0, -6, 11, 2, 6, "#ffffff")
    m.put(-9, 0, -4, 9, 2, 4, "#a9e4fb")
    ice(m, -9, 9, -4, 4, 2, 41)
    # A snow flake on its front.
    for x, y in ((0, 0), (1, 1), (2, 2), (3, 3), (-1, 1), (-2, 2), (-3, 3), (1, -1), (2, -2), (3, -3), (-1, -1), (-2, -2), (-3, -3), (0, 1), (0, 2), (0, 3), (0, 4),
                 (0, -1), (0, -2), (0, -3), (0, -4), (1, 0), (2, 0), (3, 0), (4, 0), (-1, 0), (-2, 0), (-3, 0), (-4, 0)):
        m.put(x, -4 + y, 7, x, -4 + y, 7, "#ffffff")
    # The lid stands behind it.
    for i in range(12):
        m.put(-11, 2 + i, -7 - i // 4, 11, 2 + i, -6 - i // 4, "#ffffff" if i in (0, 11) else "#e6f0fa")
    m.put(-9, 4, -6, 9, 11, -6, "#bfe6fa")
    for side in (-1, 1):
        m.put(side * 12 - (side < 0), -4, -2, side * 12 + (side > 0), -2, 2, "#dfe8f2")
    # Two that lie on the ice.
    m.ball(-5, 6, 0, 3, "#ff8a3c", .8)
    m.put(-8, 7, 2, -7, 8, 3, "#ffffff")
    m.put(-8, 7, 3, -8, 7, 3, INK)
    m.put(-2, 5, 0, 0, 7, 1, "#ffb45a")
    m.put(0, 4, 0, 1, 8, 1, "#ffd0a0")
    fish(m, 6, 4, 0, "#5fe0c8", "#1f8f83")
    return m


def skrzynia():
    """As big as in a real harbour: on wheels, full of ice and fish."""
    m = Lump()

    def planks(x, y, z):
        return "#7d5220" if (y + 10) % 4 == 3 else "#c98a45" if (x // 7 + y // 4) % 2 else "#b87a3a"

    m.put(-14, -8, -8, 14, 4, 8, planks)
    m.put(-12, 3, -6, 12, 4, 6, "#a9e4fb")
    for x in (-14, 13):
        for z in (-8, 7):
            m.put(x, -9, z, x + 1, 5, z + 1, "#46586a")
    m.put(-14, 5, -8, 14, 5, -7, "#5f7486")
    m.put(-14, 5, 7, 14, 5, 8, "#5f7486")
    m.put(-14, 5, -8, -13, 5, 8, "#5f7486")
    m.put(13, 5, -8, 14, 5, 8, "#5f7486")
    ice(m, -12, 12, -6, 6, 4, 43, 3.6)
    # The wheels.
    for x in (-9, 9):
        for a in range(-4, 5):
            for b in range(-4, 5):
                if math.hypot(a, b) <= 4.3:
                    m.put(x + a, -10 + b, 9, x + a, -10 + b, 10, "#2b3440" if math.hypot(a, b) > 2.6 else "#dfe8f2" if math.hypot(a, b) > 1 else "#ffc93c")
    # A golden anchor on the front.
    m.put(0, -5, 9, 0, 2, 9, "#ffc93c")
    m.put(-2, 0, 9, 2, 0, 9, "#ffc93c")
    m.put(-1, 3, 9, 1, 3, 9, "#ffe99a")
    m.put(-3, -5, 9, 3, -5, 9, "#ffc93c")
    m.put(-4, -4, 9, -4, -2, 9, "#ffc93c")
    m.put(4, -4, 9, 4, -2, 9, "#ffc93c")
    fish(m, -8, 6, 0, "#ff8a3c", "#ffd0a0")
    fish(m, 8, 6, 1, "#a06bff", "#d6bfff")
    fish(m, 1, 8, -3, "#5fc4ff", "#c4ecff")
    m.ball(-1, 8, 3, 3, "#ff6f8c", .9)
    m.put(-3, 9, 5, -2, 10, 6, "#ffffff")
    m.put(1, 9, 5, 2, 10, 6, "#ffffff")
    m.put(-2, 9, 7, -2, 9, 7, INK)
    m.put(1, 9, 7, 1, 9, 7, INK)
    # The bar to pull it with.
    m.put(15, 1, -1, 19, 2, 1, "#46586a")
    m.put(19, -1, -4, 20, 4, 4, "#e2483d")
    return m


GROUNDBAIT = {"okruszki": okruszki, "konfetti": konfetti, "mgielka": mgielka, "kule": kule, "halibut": halibut, "melisa": melisa}
THROWERS = {"proca": proca, "rakieta": rakieta, "lodka": lodka}
HANDS = {"reka": reka}
BAGS = {"torba": torba, "wiadro": wiadro, "kosz": kosz, "siatka": siatka, "skrzynka": skrzynka, "skrzynia": skrzynia}

# How each group is tilted and turned in a slot, and how it lies in the hand.
LOOKS = {"zaneta": (14, -22), "rzut": (22, -40), "plecak": (16, -26)}
TURNS = {"rzut_reka": (20, -28), "rzut_proca": (4, -24), "rzut_rakieta": (24, 126), "rzut_lodka": (26, 144)}
HAND = {"rotation": [8, -24, 0], "translation": [1.2, 3, .4], "scale": [.4] * 3}


def look(name):
    return TURNS.get(name, LOOKS[name.partition("_")[0]])


def models():
    return {f"{group}_{name}": sculpt for group, all_of_it in (("zaneta", GROUNDBAIT), ("rzut", THROWERS), ("plecak", BAGS), ("rzut", HANDS)) for name, sculpt in all_of_it.items()}


def build(g, turned):
    from PIL import Image

    import lowisko

    palette = lowisko.Palette()
    for name, sculpt in models().items():
        shape = {"gui_light": "front", **lowisko.model(sculpt().cubes, palette, PICTURE)}
        faces = sum(len(e["faces"]) for e in shape["elements"])
        print(f"{name:18} {faces:4} faces")
        assert faces <= MOST, f"{name} has {faces} faces"
        assert all(-16 <= v <= 32 for e in shape["elements"] for v in e["from"] + e["to"]), f"{name} is too big for a model"
        display = {"gui": turned([shape], *look(name), 16), "firstperson_righthand": HAND, "firstperson_lefthand": HAND,
                   "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 4, 1], "scale": [.42] * 3},
                   "ground": {"translation": [0, 3, 0], "scale": [.45] * 3}}
        g.write_json(shape | {"display": display}, "models", "item", "lowisko", name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{name}"}}, "items", "lowisko", name + ".json", compact=True)
    print(len(palette.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), (*lowisko.rgb(colour), 255))
    g.save(image, "textures", "item", "lowisko", PICTURE + ".png")
