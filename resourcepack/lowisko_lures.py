"""The six baits (Lure.java) as small models: a ball of bread, a worm, a smelly cheese, a disco shrimp, the sausage of a captain
and the doughnut of Neptune, each on the same hook. lowisko_map.py turns them into the pictures of the window.

They are put together from cubes like the fish and share one picture of 16 by 16 colours.

Below the float every player drags the bait along, on the rod and in the water (lowisko_rods.py). There it is as big as a thumbnail and
drawn for everybody around, so SMALL has each of them once more out of slats, with no more than MOST faces.
"""
import math

HOOK, HOOK_DARK = "#c9d4de", "#8b99a8"


class Lump:
    """x to the right, y up, z towards the one who looks."""

    def __init__(self):
        self.cubes = {}

    def put(self, x1, y1, z1, x2, y2, z2, colour):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.cubes[x, y, z] = colour(x, y, z) if callable(colour) else colour

    def ball(self, x, y, z, size, colour, flat=1.):
        reach = math.ceil(size)
        for a in range(math.floor(x) - reach, math.ceil(x) + reach + 1):
            for b in range(math.floor(y) - reach, math.ceil(y) + reach + 1):
                for c in range(math.floor(z) - reach, math.ceil(z) + reach + 1):
                    if (a - x) ** 2 + (b - y) ** 2 + ((c - z) / flat) ** 2 <= size * size:
                        self.cubes[a, b, c] = colour(a, b, c) if callable(colour) else colour

    def hook(self, x, top, low, z=0):
        """An eye on top, the shaft, and the bend with its barb to the right."""
        for y in range(low, top + 1):
            self.cubes[x, y, z] = HOOK
        for a, b in ((-1, top + 1), (1, top + 1), (-1, top + 2), (1, top + 2), (0, top + 3)):
            self.cubes[x + a, b, z] = HOOK
        for a, b in ((1, low - 1), (2, low - 2), (3, low - 2), (4, low - 2), (5, low - 1), (6, low), (6, low + 1), (6, low + 2), (5, low + 2)):
            self.cubes[x + a, b, z] = HOOK_DARK if a > 4 else HOOK

    def eye(self, x, y, z, look=0):
        """Two by three, white, with a dark pupil and a spark."""
        self.put(x, y, z, x + 1, y + 2, z, "#ffffff")
        self.put(x + look, y, z, x + look, y + 1, z, "#1a1420")


def noise(a, b, c, seed=0):
    n = (a * 73856093) ^ (b * 19349663) ^ (c * 83492791) ^ (seed * 2654435761)
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536


def chleb():
    m = Lump()
    m.hook(0, 9, -7)
    m.ball(0, 0, 0, 6.6, lambda x, y, z: "#c98a45" if y < -3 else "#fbe3b0" if noise(x // 2, y // 2, z // 2, 3) < .2 else "#e8b873" if y < 2 else "#f0c98a")
    # A bite of crumb shows on one side.
    m.ball(4, 3, 5, 2.6, "#fff1cf")
    for x, y, z in ((-8, -5, 3), (7, -7, 2), (-5, -8, 4)):
        m.put(x, y, z, x + 1, y + 1, z + 1, "#e8b873")
    return m


def robak():
    m = Lump()
    m.hook(2, 12, -9)
    # Along a wave from the tail at the left to the head that looks out on top.
    way = [(-11 + t * 20, -5 + 5 * math.sin(t * 5.2 + .4) + 9 * t ** 3) for t in (i / 44 for i in range(45))]
    for i, (x, y) in enumerate(way):
        ring = i // 4 % 2
        m.ball(x, y, 1, 1.4 + 1.9 * min(1, i / 16), "#ff9db0" if ring else "#f27d96")
    x, y = way[-1]
    m.ball(x, y + 1.5, 1.5, 4.4, lambda a, b, c: "#ffb3c1" if b > y + 2 else "#ff9db0")
    x, y = round(x), round(y)
    m.eye(x - 3, y + 1, 6, 1)
    m.eye(x + 1, y + 1, 6, 0)
    m.put(x - 1, y - 1, 5, x + 1, y - 1, 6, "#8a2f48")
    m.put(x - 4, y - 1, 5, x - 3, y, 5, "#ff6f8c")
    m.put(x + 3, y - 1, 5, x + 4, y, 5, "#ff6f8c")
    # Zbyszek wears a small green cap.
    m.ball(x, y + 6, 1, 3.2, lambda a, b, c: "#4fae5a" if b >= y + 5 else "#ffb3c1")
    m.put(x - 3, y + 5, 3, x + 3, y + 5, 6, "#2f8a45")
    return m


def ser():
    m = Lump()
    m.hook(0, 12, -8)
    holes = [(-1, -2, 4, 2.2), (5, 2, 4, 2.4), (-6, -4, 4, 1.3), (4, -4, 4, 1.3), (8, -2, 4, 1.4), (3, 4, 1, 1.8)]

    def paint(x, y, z):
        return "#f7a52c" if y == -6 or y + 1 > -4 + (x + 10) * .62 or x == 9 else "#ffd84a"

    for x in range(-10, 10):
        slope = -4 + (x + 10) * .62
        for y in range(-6, math.floor(slope) + 1):
            for z in range(-4, 5):
                if not any((x - a) ** 2 + (y - b) ** 2 + (z - c) ** 2 <= r * r for a, b, c, r in holes):
                    m.cubes[x, y, z] = paint(x, y, z)
    for a, b, c, r in holes:
        # The bottom of a hole is darker.
        m.ball(a, b, c - 1.5, r * .8, "#d98a1c")
    # The smell.
    for left, top in ((-9, 0), (-4, 5), (4, 11)):
        for i in range(8):
            m.put(left + round(1.4 * math.sin(i * .9)), top + i, 0, left + round(1.4 * math.sin(i * .9)) + 1, top + i, 0, "#9be36a" if i % 3 else "#6fc24a")
    return m


def krewetka():
    m = Lump()
    m.hook(0, 13, -4)
    for i in range(60):
        t = i / 59
        angle = 2.6 - 4.4 * t
        away = 8.2
        size = 4.6 - 2.9 * t
        x, y = math.cos(angle) * away, math.sin(angle) * away - 1
        m.ball(x, y, 0, size, "#ff9adf" if i // 12 % 2 else "#ff5fc4")
    x, y = -7, 3
    # Dark glasses, because it shines so much.
    m.put(x - 5, y + 1, 4, x + 3, y + 3, 5, "#161226")
    m.put(x - 1, y + 1, 4, x - 1, y + 1, 5, "#ff9adf")
    m.put(x - 4, y + 3, 5, x - 4, y + 3, 5, "#8fe9ff")
    m.put(x + 1, y + 3, 5, x + 1, y + 3, 5, "#8fe9ff")
    m.put(x - 3, y - 2, 4, x, y - 2, 4, "#7a1f5c")
    for i in range(6):
        m.put(x - 3 - i // 2, y + 4 + i, 1, x - 3 - i // 2, y + 4 + i, 1, "#ffd0f2")
        m.put(x + 1 + i // 3, y + 5 + i, -1, x + 1 + i // 3, y + 5 + i, -1, "#ffd0f2")
    for i in range(3):
        a = 1.3 - i * 1.1
        m.put(round(math.cos(a) * 4.2), round(math.sin(a) * 4.2) - 1, 1, round(math.cos(a) * 4.2), round(math.sin(a) * 4.2), 2, "#ffd0f2")
    # The fan of the tail, and a disco ball between the legs.
    m.put(-5, -11, -2, -2, -9, 2, "#c93a9a")
    m.put(-7, -12, -3, -5, -10, 3, "#ff5fc4")
    m.ball(0, -1, 1, 3, lambda a, b, c: ("#ffffff", "#8fe9ff", "#ffe14a", "#b48cff")[(a // 2 + 2 * (b // 2) + c // 2) % 4])
    for a, b in ((11, 9), (12, -9)):
        m.put(a - 1, b, 0, a + 1, b, 0, "#fff6b8")
        m.put(a, b - 1, 0, a, b + 1, 0, "#fff6b8")
    return m


def kielbasa():
    m = Lump()
    m.hook(0, 13, -9)
    for i in range(50):
        t = i / 49
        angle = math.pi * (1.08 + .84 * t)
        x, y = math.cos(angle) * 11, math.sin(angle) * 9 + 5
        grill = i % 8 < 2 and 4 < i < 46
        m.ball(x, y, 0, 3.6 if 3 < i < 46 else 3, lambda a, b, c: "#6e2a18" if grill and c > 0 else "#e0683a" if b > y + 1 else "#c24a26")
    for side in (-1, 1):
        x, y = side * 11, 5
        m.put(x - 1, y, -1, x + 1, y + 1, 1, "#f2dcae")
        m.put(x, y + 2, 0, x + side, y + 4, 0, "#f2dcae")
        m.put(x + side, y + 4, 0, x + 2 * side, y + 5, 0, "#d9b878")
    # The cap of the captain lies on it.
    m.ball(0, 2, 0, 4.6, lambda a, b, c: "#ffffff" if b > 1 else "#dfe8f2", 1)
    m.put(-4, 0, -4, 4, 1, 4, "#22386a")
    m.put(-3, -1, 4, 3, 0, 7, "#14224a")
    m.put(-1, 2, 4, 1, 4, 5, "#ffc93c")
    m.eye(-4, -5, 4, 1)
    m.eye(3, -5, 4, 0)
    return m


def paczek():
    m = Lump()
    m.hook(8, 14, 2)
    for x in range(-12, 13):
        for y in range(-12, 13):
            for z in range(-5, 6):
                ring = math.hypot(math.hypot(x, y) - 7, z * 1.02)
                if ring > 4 or math.hypot(x + 10, y - 8) < 4.6:
                    continue
                wavy = 1 + .9 * math.sin(math.atan2(y, x) * 5)
                m.cubes[x, y, z] = ("#b6f5ff" if 6 < math.hypot(x, y) < 8 and y > 0 else "#7de8ff") if z >= wavy else "#e0a04e" if z > -3 else "#c07f34"
    inside = {p for p in m.cubes if math.hypot(p[0] + 10, p[1] - 8) < 5.8}
    for p in inside:
        m.cubes[p] = "#ffe9b8"
    for i in range(13):
        a = i * 2.399
        away = 5.6 + (i * 7 % 5) * .9
        x, y = round(math.cos(a) * away), round(math.sin(a) * away)
        top = max((c for (p, q, c) in m.cubes if p == x and q == y), default=None)
        if top and (x, y, top) not in inside:
            long = i % 2
            m.put(x, y, top + 1, x + long, y + 1 - long, top + 1, ("#ff5f8a", "#ffe14a", "#ffffff", "#8b6bff")[i % 4])
    # The small golden trident of the king of the seas.
    m.put(0, -3, 0, 0, 13, 0, "#ffc93c")
    m.put(-3, 9, 0, 3, 9, 0, "#ffc93c")
    for x in (-3, 0, 3):
        m.put(x, 9, 0, x, 14 if x else 16, 0, "#ffe99a")
    return m


LURES = {"chleb": chleb, "robak": robak, "ser": ser, "krewetka": krewetka, "kielbasa": kielbasa, "paczek": paczek}


# ---- the small ones below the float: y = 0 is where they hang, the front is +z, numbers are the cubes of lowisko_rods_kit.py

MOST = 120
STEEL = ("#e6edf3", HOOK, HOOK_DARK)


def small_hook():
    """A bit of line, the shaft and the bend with its barb to the right."""
    from lowisko_rods_kit import Rod

    r = Rod()
    r.slat((-.1, -1.2, -.1), (.1, 0, .1), "#ffffff", sides=("north", "south", "east", "west"))
    r.bar((0, -1.1, 0), (0, -5.9, 0), .44, .44, STEEL, ends="a")
    r.tube([(0, -5.8, 0), (.5, -6.9, 0), (1.6, -7.3, 0), (2.6, -6.6, 0), (2.8, -5.3, 0)], [.24] * 5, STEEL, 4, roll=45)
    r.bar((2.85, -5.2, 0), (2., -5.9, 0), .3, .3, HOOK_DARK, ends="b")
    return r


def small_chleb():
    r = small_hook()
    crust = [("#fff1cf", "#fbe3b0", "#f0c98a"), ("#fbe3b0", "#f0c98a", "#e8b873"), ("#f0c98a", "#e8b873", "#c98a45"), ("#e8b873", "#c98a45", "#c98a45")]
    r.tube([(0, -1.6, 0), (0, -2.5, 0), (0, -3.8, 0), (0, -5.1, 0), (0, -6.1, 0)], [1.3, 2.2, 2.5, 2.1, 1.1], crust, 8, "ab", over=.03)
    for x, y, z in ((-1.2, -3., 1.9), (1.1, -4.3, 2.1), (1.5, -2.9, -1.6), (-1.9, -4.5, -1.2)):
        r.slat((x - .42, y - .36, z - .3), (x + .42, y + .36, z + .3), ("#ffffff", "#fff1cf", "#fbe3b0"), (12, 30 if x > 0 else -30, 20))
    return r


def small_robak():
    r = small_hook()
    skin = [("#ffb3c1", "#ff9db0", "#f27d96"), ("#ff9db0", "#f27d96", "#c95f78")]
    r.tube([(-4.4, -5.2, .2), (-3.1, -4., .3), (-1.7, -4.9, .3), (-.3, -4.2, .3), (.7, -2.9, .3)], [.5, .8, .95, 1.05, 1.1], skin, 6, "a", over=.1)
    r.ball((1.1, -1.9, .3), 1.45, skin[0])
    for x in (.35, 1.45):
        r.slat((x, -2., 1.6), (x + .62, -1.1, 1.8), "#ffffff", sides=("south", "up"))
        r.slat((x + .2, -2., 1.7), (x + .5, -1.5, 1.86), "#1a1420", sides=("south",))
    r.tube([(1.1, -1., .3), (1.1, -.2, .3)], [1.2, .85], ("#6bc777", "#4fae5a", "#2f8a45"), 6, "b", over=0)
    r.slat((.4, -1.05, 1.1), (1.8, -.8, 2.2), "#2f8a45", sides=("south", "up", "east", "west"))
    return r


def small_ser():
    r = small_hook()
    gold, rind, hole = ("#ffd84a", "#ffd84a", "#f7a52c"), "#f7a52c", "#d98a1c"
    left, low, steps = -3.6, -6.2, 6
    for i in range(steps):
        x, top = left + i * 1.2, low + .9 + i * .62
        tone = {"up": rind, "down": rind, "east": rind, "": "#ffd84a"}
        r.slat((x, low, -1.5), (x + 1.2, top, 1.5), tone, sides=("north", "south", "up", "down", "west") + (("east",) if i == steps - 1 else ()))
    for x, y, size in ((1.5, -4.6, .62), (-.6, -5.4, .5), (2.8, -3.3, .42), (.2, -4.1, .3)):
        for z, side in ((1.52, "south"), (-1.52, "north")):
            r.slat((x - size, y - size, z - .02), (x + size, y + size, z + .02), hole, (0, 0, 20), (side,))
    for x, y in ((-3., -4.4), (-1.6, -3.2)):  # the smell
        r.bar((x, y, 0), (x - .4, y + 1., 0), .3, .3, "#9be36a", ends="ab")
        r.bar((x - .4, y + .95, 0), (x + .1, y + 1.9, 0), .3, .3, "#6fc24a", ends="b")
    return r


def small_krewetka():
    r = small_hook()
    skin = [("#ffd0f2", "#ff9adf", "#ff5fc4"), ("#ff9adf", "#ff5fc4", "#c93a9a")]
    spots = [(math.cos(a) * 2.5 - .1, math.sin(a) * 2.5 - 4.1, .2) for a in (2.5 - 4.3 * i / 6 for i in range(7))]
    r.tube(spots, [1.35, 1.3, 1.15, 1., .85, .65, .45], skin, 6, "a", over=.12)
    x, y, z = spots[0]
    r.slat((x - 1.35, y + .1, 1.1), (x + .95, y + .75, 1.75), "#161226", (0, 0, -24), ("south", "up", "west", "east"))
    for k in (-.85, .3):
        r.slat((x + k, y + .4, 1.7), (x + k + .32, y + .68, 1.8), "#8fe9ff", (0, 0, -24), ("south",), (x - .2, y + .4, 1.4))
    for k in (0, 1):
        r.bar((x - .7, y + 1., .3 - k * .6), (x - 1.5 + k * .9, y + 3.2, .5 - k), .2, .2, "#ffd0f2", ends="b")
    x, y, z = spots[-1]
    for k in (-1, 1):
        r.strip((x, y, z), (x - 1.3, y - .4 + k * .75, z), .9, .3, skin[0], (0, 0, 1), rims=False, ends="b")
    r.corner((.1, -4., .5), 1.5, {"up": "#ffffff", "down": "#b48cff", "north": "#8fe9ff", "south": "#ffe14a", "east": "#ffffff", "west": "#8fe9ff"})
    return r


def small_kielbasa():
    r = small_hook()
    skin, grill = ("#f08a5a", "#e0683a", "#c24a26"), ("#8f3c22", "#6e2a18", "#4f1c10")
    spots = [(math.cos(a) * 3.3, math.sin(a) * 2.7 - 2.6, .1) for a in (math.pi * (1.06 + .88 * i / 7) for i in range(8))]
    r.tube(spots, [1.05, 1.3, 1.3, 1.3, 1.3, 1.3, 1.3, 1.05], [skin, grill], 6, "ab", over=.1)
    for spot, k in ((spots[0], -1), (spots[-1], 1)):
        r.bar(spot, (spot[0] + k * .3, spot[1] + 1.5, .1), .5, .5, "#f2dcae", ends="b")
    # The cap of the captain.
    r.tube([(0, -4.1, .1), (0, -3.5, .1)], [1.5, 1.6], ("#2f4d8f", "#22386a", "#14224a"), 6, over=0)
    r.tube([(0, -3.5, .1), (0, -2.8, .1)], [1.9, 1.5], ("#ffffff", "#ffffff", "#dfe8f2"), 6, "b", over=0)
    r.slat((-.9, -4.2, 1.4), (.9, -3.95, 2.5), "#14224a", (14, 0, 0), ("up", "down", "south", "east", "west"))
    r.slat((-.35, -3.9, 1.45), (.35, -3.3, 1.75), "#ffc93c", sides=("south", "up"))
    return r


def small_paczek():
    r = small_hook()
    middle = (-.4, -4.1, 0)
    dough, glaze = ("#e9b468", "#e0a04e", "#c07f34"), ("#b6f5ff", "#7de8ff", "#4fc4e0")
    r.hoop((middle[0], middle[1], -.35), 2.15, 1.9, 1.3, dough, 8, 22.5, ("north", "up", "down"))
    r.hoop((middle[0], middle[1], .6), 2.15, 1.8, .9, glaze, 8, 22.5, ("south", "up", "down"))
    for i, colour in enumerate(("#ff5f8a", "#ffe14a", "#ffffff", "#8b6bff", "#ff5f8a", "#ffe14a", "#8b6bff")):
        a = i * 2 * math.pi / 7 + .3
        x, y = middle[0] + math.cos(a) * 2.15, middle[1] + math.sin(a) * 2.15
        r.slat((x - .5, y - .17, 1.), (x + .5, y + .17, 1.2), colour, (0, 0, 47 * i), ("south",))
    # The golden trident of the king of the seas.
    gold = ("#ffe99a", "#ffc93c", "#d99a1e")
    r.bar((middle[0], -6.4, .1), (middle[0], -1.4, .1), .5, .5, gold)
    r.bar((middle[0] - 1.1, -2.4, .1), (middle[0] + 1.1, -2.4, .1), .4, .4, gold, ends="ab")
    for k in (-1, 0, 1):
        r.bar((middle[0] + k * 1., -2.4, .1), (middle[0] + k * 1., -.9 + (.5 if k == 0 else 0), .1), .4, .4, gold, ends="b")
    return r


SMALL = {"chleb": small_chleb, "robak": small_robak, "ser": small_ser, "krewetka": small_krewetka, "kielbasa": small_kielbasa, "paczek": small_paczek}


def build(g):
    from PIL import Image

    import lowisko
    from lowisko_rods import CUBE, HANDS, written
    from lowisko_rods_kit import unseen

    palette = lowisko.Palette()
    for name, sculpt in LURES.items():
        shape = lowisko.model(sculpt().cubes, palette, "paleta_przynety")
        print(f"{name:10} {sum(len(e['faces']) for e in shape['elements']):4} faces")
        g.write_json({"gui_light": "front", **shape}, "models", "item", "lowisko", f"haczyk_{name}.json", compact=True)
    for name, sculpt in SMALL.items():
        boxes = written(palette, unseen(sculpt().slats), CUBE)
        faces = sum(len(box["faces"]) for box in boxes)
        assert faces <= MOST, f"{name}: {faces} faces"
        print(f"{name:10} {faces:4} faces below the float")
        # In the hand it moves with the rod it hangs from, so it is seen there the same way.
        g.write_json({"parent": "minecraft:item/handheld_rod", "textures": {"p": "mchosting:item/lowisko/paleta_przynety"}, "elements": boxes,
                      "display": HANDS}, "models", "item", "lowisko", f"haczyk_maly_{name}.json", compact=True)
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), (*lowisko.rgb(colour), 255))
    g.save(image, "textures", "item", "lowisko", "paleta_przynety.png")
