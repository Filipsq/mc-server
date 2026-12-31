"""Jak złowić Lewiatana: the people who come to the settlement to look at the fish (Java: Tourist.java, TouristShow.java).

Every one is a skin of 64 by 64 pixels as a player has it; the game itself moves the arms and legs. They are files of their own under
textures/entity and take no room on the sheet of the items. Run it alone: python3 resourcepack/lowisko_tourists.py
"""
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "pack", "assets", "mchosting", "textures", "entity", "lowisko")

# Where the four sides of every part begin, and how wide they are: right, front, left, back. Then its top and its bottom.
PARTS = {
    "head": ((0, 8, 8), (8, 8, 8), (16, 8, 8), (24, 8, 8), (8, 0, 8, 8), (16, 0, 8, 8)),
    "body": ((16, 20, 4), (20, 20, 8), (28, 20, 4), (32, 20, 8), (20, 16, 8, 4), (28, 16, 8, 4)),
    "arm": ((40, 20, 4), (44, 20, 4), (48, 20, 4), (52, 20, 4), (44, 16, 4, 4), (48, 16, 4, 4)),
    "arm2": ((32, 52, 4), (36, 52, 4), (40, 52, 4), (44, 52, 4), (36, 48, 4, 4), (40, 48, 4, 4)),
    "leg": ((0, 20, 4), (4, 20, 4), (8, 20, 4), (12, 20, 4), (4, 16, 4, 4), (8, 16, 4, 4)),
    "leg2": ((16, 52, 4), (20, 52, 4), (24, 52, 4), (28, 52, 4), (20, 48, 4, 4), (24, 48, 4, 4)),
}
# How far the second layer of a part lies from the first one.
OVER = {"head": (32, 0), "body": (0, 16), "arm": (0, 16), "arm2": (16, 0), "leg": (0, 16), "leg2": (-16, 0)}
SIDES = {"right": 0, "front": 1, "left": 2, "back": 3}

PALE, FAIR, TAN, BROWN = (250, 211, 180), (240, 190, 152), (205, 147, 105), (134, 88, 60)
WHITE, INK = (246, 247, 250), (38, 34, 44)


def mix(a, b, part):
    return tuple(round(x + (y - x) * part) for x, y in zip(a, b))


def dark(colour, part=0.16):
    return mix(colour, (30, 26, 60), part)


def light(colour, part=0.2):
    return mix(colour, (255, 250, 230), part)


class Skin:
    """A person; places are pixels of one side of a part from its left upper corner, as somebody in front of that side sees it."""

    def __init__(self, name, tone, eyes=(70, 98, 140)):
        self.name, self.tone, self.eyes = name, tone, eyes
        self.dice = random.Random(name)
        self.image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        for part in PARTS:
            self.wrap(part, tone, 0, 12 if part != "head" else 8)
            self.end(part, tone)
        self.face()

    def dot(self, x, y, colour, rough):
        change = self.dice.randint(-rough, rough)
        self.image.putpixel((x, y), (*(max(0, min(255, c + change)) for c in colour), 255))

    def box(self, part, side, x, y, wide, high, colour, over=False, rough=4):
        u, v, _ = PARTS[part][SIDES[side]]
        du, dv = OVER[part] if over else (0, 0)
        for a in range(x, x + wide):
            for b in range(y, y + high):
                self.dot(u + du + a, v + dv + b, colour, rough)

    def put(self, part, side, colour, *places, over=False):
        for x, y in places:
            self.box(part, side, x, y, 1, 1, colour, over, 0)

    def wrap(self, part, colour, y, high, over=False, sides=SIDES):
        """A band around a part, a little darker behind and at its lower edge."""
        for side in sides:
            wide = PARTS[part][SIDES[side]][2]
            for row in range(high):
                shade = 0.1 * (side == "back") + 0.05 * (side in ("left", "right")) + 0.09 * (row == high - 1)
                self.box(part, side, 0, y + row, wide, 1, dark(colour, shade), over)

    def end(self, part, colour, top=True, over=False):
        """What one sees of a part from above, or from below."""
        x, y, wide, high = PARTS[part][4 if top else 5]
        du, dv = OVER[part] if over else (0, 0)
        for a in range(wide):
            for b in range(high):
                self.dot(x + du + a, y + dv + b, colour if top else dark(colour), 4)

    def face(self):
        cheek, shade = mix(self.tone, (236, 110, 104), 0.28), dark(self.tone, 0.14)
        self.end("head", self.tone, False)
        self.put("head", "front", WHITE, (1, 4), (6, 4))
        self.put("head", "front", self.eyes, (2, 4), (5, 4))
        self.put("head", "front", shade, (3, 5), (4, 5))
        self.put("head", "front", cheek, (1, 5), (6, 5))
        self.put("head", "front", dark(cheek, 0.35), (3, 6), (4, 6))

    def both(self, part, what, *arguments, **more):
        for one in (part, part + "2"):
            what(one, *arguments, **more)

    def hair(self, colour, low=2, back=6, sides=5):
        """Hair on top and around the face: so many rows in front, at the sides and behind."""
        self.end("head", light(colour, 0.08))
        self.box("head", "front", 0, 0, 8, low, colour)
        self.put("head", "front", colour, (0, low), (7, low))
        self.put("head", "front", light(colour), (2, 0), (3, 0), (5, 1))
        for side in ("right", "left"):
            self.box("head", side, 0, 0, 8, low + 1, colour)
        self.box("head", "right", 0, 0, 5, sides, colour)
        self.box("head", "left", 3, 0, 5, sides, colour)
        self.box("head", "back", 0, 0, 8, back, dark(colour, 0.08))

    def shirt(self, colour, sleeve=5, high=12, over=False):
        self.wrap("body", colour, 0, high, over)
        self.end("body", colour, over=over)
        if high == 12:
            self.end("body", colour, False, over)
        self.both("arm", self.wrap, colour, 0, sleeve, over)
        self.both("arm", self.end, light(colour, 0.08), over=over)

    def trousers(self, colour, high=9, belt=None):
        self.wrap("body", colour, 10, 2)
        self.end("body", colour, False)
        if belt:
            self.wrap("body", belt, 9, 1)
        self.both("leg", self.wrap, colour, 0, high)
        self.both("leg", self.end, colour)

    def shoes(self, colour, high=2, sock=None):
        if sock:
            self.both("leg", self.wrap, sock, 12 - high - 2, 2)
        self.both("leg", self.wrap, colour, 12 - high, high)
        self.both("leg", self.end, dark(colour), False)

    def dots(self, part, colours, high, thin=3, over=False):
        """Small flowers or spots all over the clothes."""
        for side in SIDES:
            for y in range(high):
                for x in range(PARTS[part][SIDES[side]][2]):
                    if (x * 3 + y * 5 + 7 * SIDES[side]) % (thin * 2 + 1) == 0:
                        self.put(part, side, colours[(x + y) % len(colours)], (x, y), over=over)

    def stripes(self, colour, high=12, sleeve=12, step=2):
        for y in range(1, high, step):
            self.wrap("body", colour, y, 1)
        for y in range(1, sleeve, step):
            self.both("arm", self.wrap, colour, y, 1)

    def glasses(self, frame, lens):
        """Dark ones before the eyes, on the second layer."""
        self.box("head", "front", 1, 4, 2, 1, lens, True, 0)
        self.box("head", "front", 5, 4, 2, 1, lens, True, 0)
        self.box("head", "front", 0, 3, 8, 1, frame, True, 0)
        self.put("head", "front", frame, (3, 4), (4, 4), (0, 4), (7, 4), over=True)
        for side, places in (("right", ((5, 3), (6, 3), (7, 3))), ("left", ((0, 3), (1, 3), (2, 3)))):
            self.put("head", side, frame, *places, over=True)

    def save(self):
        os.makedirs(OUT, exist_ok=True)
        self.image.save(os.path.join(OUT, f"turysta_{self.name}.png"), optimize=True)


def lady():
    """A lady in a red dress with white dots; the straw hat is a model of its own on her head."""
    one = Skin("dama", FAIR, (64, 120, 92))
    red = (222, 66, 74)
    one.hair((112, 62, 40), 2, 8, 7)
    one.shirt(red, 3)
    one.dots("body", [WHITE], 12)
    one.both("arm", one.dots, [WHITE], 3)
    one.wrap("body", (255, 214, 92), 7, 1)
    one.both("leg", one.wrap, red, 0, 6)
    one.both("leg", one.end, red)
    one.both("leg", one.dots, [WHITE], 5)
    one.shoes((250, 214, 120), 1)
    one.glasses((60, 40, 50), (92, 62, 96))
    one.put("head", "front", (214, 52, 72), (3, 6), (4, 6))
    return one


def dad():
    """A father in a shirt full of flowers, with white socks in his sandals."""
    one = Skin("tata", PALE)
    one.hair((92, 66, 48), 1, 5, 4)
    teal = (34, 160, 168)
    one.shirt(teal, 5)
    flowers = [(255, 226, 120), (255, 128, 128), WHITE]
    one.dots("body", flowers, 12)
    one.both("arm", one.dots, flowers, 5)
    one.box("body", "front", 3, 0, 2, 3, PALE)
    one.put("body", "front", dark(teal, 0.3), (3, 3), (4, 4), (4, 6), (4, 8))
    one.trousers((206, 180, 132), 6)
    one.shoes((122, 82, 52), 1, WHITE)
    one.box("head", "front", 2, 6, 4, 1, (92, 66, 48))
    one.put("head", "front", (196, 120, 110), (3, 7), (4, 7))
    return one


def granny():
    one = Skin("babcia", PALE, (86, 110, 150))
    grey = (214, 214, 224)
    one.hair(grey, 2, 6, 5)
    one.box("head", "back", 2, 1, 4, 4, light(grey), True)
    one.wrap("head", grey, 0, 1, True)
    one.end("head", light(grey), over=True)
    lilac = (176, 138, 206)
    one.shirt(lilac, 11)
    one.box("body", "front", 3, 0, 2, 12, WHITE)
    one.put("body", "front", (250, 206, 96), (3, 1), (4, 1), (3, 2), (4, 2))
    one.trousers((108, 88, 132), 9)
    one.shoes((88, 60, 60), 2)
    one.glasses((250, 214, 120), (196, 226, 240))
    return one


def grandpa():
    one = Skin("dziadek", FAIR, (84, 96, 110))
    beard = (240, 240, 244)
    one.hair(beard, 1, 6, 5)
    one.box("head", "front", 0, 5, 8, 3, beard)
    one.put("head", "front", (206, 120, 108), (3, 6), (4, 6))
    one.box("head", "right", 4, 5, 4, 3, beard)
    one.box("head", "left", 0, 5, 4, 3, beard)
    check = (196, 62, 58)
    one.shirt(check, 11)
    one.stripes(dark(check, 0.35), 10, 11, 3)
    for x in (1, 4, 7):
        one.box("body", "front", x, 0, 1, 10, dark(check, 0.3))
    one.trousers((66, 82, 122), 10)
    for side in ("front", "back"):
        one.box("body", side, 1, 0, 1, 10, (70, 52, 40), True, 0)
        one.box("body", side, 6, 0, 1, 10, (70, 52, 40), True, 0)
    one.shoes((92, 64, 44), 2)
    cap = (74, 96, 78)
    one.wrap("head", cap, 0, 2, True)
    one.end("head", cap, over=True)
    one.box("head", "front", 1, 2, 6, 1, dark(cap, 0.3), True)
    return one


def boy():
    """A boy who has not taken off his swimming ring."""
    one = Skin("chlopiec", TAN, (70, 56, 44))
    one.hair((60, 42, 34), 2, 5, 4)
    one.trousers((52, 118, 214), 5)
    one.both("leg", one.dots, [WHITE], 5)
    ring, beak = (255, 214, 64), (255, 146, 44)
    one.wrap("body", ring, 6, 4, True)
    for side in SIDES:
        one.box("body", side, 0, 7, PARTS["body"][SIDES[side]][2], 1, light(ring, 0.5), True)
    one.put("body", "front", INK, (2, 7), (5, 7), over=True)
    one.box("body", "front", 3, 8, 2, 1, beak, True, 0)
    one.both("arm", one.wrap, (255, 128, 60), 1, 3, True)
    cap = (226, 66, 66)
    one.wrap("head", cap, 0, 2, True)
    one.end("head", cap, over=True)
    one.box("head", "back", 1, 2, 6, 1, dark(cap, 0.25), True)
    return one


def girl():
    one = Skin("dziewczynka", PALE, (64, 132, 178))
    ginger = (226, 122, 48)
    one.hair(ginger, 2, 5, 4)
    for side, x in (("right", 1), ("left", 5)):
        one.box("head", side, x, 3, 2, 5, ginger, True)
        one.box("head", side, x, 3, 2, 1, (92, 196, 232), True, 0)
    one.put("head", "front", (222, 150, 118), (2, 5), (5, 5))
    yellow = (255, 218, 96)
    one.shirt(yellow, 4)
    one.box("body", "front", 2, 3, 4, 4, (232, 70, 78))
    one.box("body", "front", 3, 7, 2, 1, (232, 70, 78))
    one.box("body", "front", 2, 3, 4, 1, (92, 178, 84))
    one.trousers((96, 142, 214), 5)
    one.shoes(WHITE, 2, (250, 160, 180))
    return one


def diver():
    """Has come right out of the water: the mask sits on the forehead."""
    one = Skin("nurek", TAN, (52, 84, 60))
    suit = (44, 52, 70)
    one.hair((52, 40, 36), 2, 6, 5)
    one.shirt(suit, 11)
    one.trousers(suit, 12)
    for part in ("arm", "arm2", "leg", "leg2"):
        one.box(part, "front", 1, 0, 1, 12, (255, 176, 44))
        one.box(part, "back", 2, 0, 1, 12, (255, 176, 44))
    one.box("body", "front", 0, 3, 8, 1, (255, 176, 44))
    one.box("body", "front", 3, 0, 2, 12, dark(suit, 0.3))
    one.wrap("body", (36, 38, 46), 9, 1, True)
    one.box("body", "front", 3, 9, 2, 1, (214, 220, 230), True, 0)
    mask = (255, 176, 44)
    one.wrap("head", INK, 1, 1, True)
    one.box("head", "front", 1, 0, 6, 3, mask, True, 0)
    one.box("head", "front", 2, 1, 4, 1, (150, 226, 246), True, 0)
    one.box("head", "left", 1, 0, 1, 7, mask, True, 0)
    one.shoes(INK, 2)
    return one


def pirate():
    """A pirate on holiday."""
    one = Skin("pirat", TAN, (60, 44, 36))
    one.hair((50, 36, 32), 2, 8, 6)
    scarf = (206, 46, 56)
    one.wrap("head", scarf, 0, 2, True)
    one.end("head", scarf, over=True)
    one.dots("head", [WHITE], 2, 3, True)
    one.box("head", "back", 3, 2, 2, 4, scarf, True)
    one.box("head", "front", 5, 3, 2, 2, INK, True, 0)
    one.put("head", "front", INK, (0, 2), (1, 2), (2, 2), (3, 2), (4, 3), over=True)
    one.box("head", "front", 2, 6, 4, 2, (50, 36, 32))
    one.put("head", "front", (190, 104, 92), (3, 6), (4, 6))
    one.shirt(WHITE, 7)
    one.stripes((52, 92, 168), 10, 7)
    one.trousers((92, 178, 120), 5, (110, 74, 44))
    one.both("leg", one.dots, [(255, 226, 120), WHITE], 5)
    one.shoes((122, 82, 52), 1)
    return one


def hiker():
    """With a rucksack as large as the back."""
    one = Skin("plecak", BROWN, (52, 36, 28))
    one.hair((36, 28, 30), 2, 6, 5)
    knit = (255, 178, 66)
    one.wrap("head", knit, 0, 3, True)
    one.end("head", light(knit), over=True)
    one.wrap("head", WHITE, 2, 1, True)
    green = (88, 158, 92)
    one.shirt(green, 11)
    one.box("body", "front", 3, 0, 2, 12, dark(green, 0.4))
    for x in (1, 6):
        one.box("body", "front", x, 0, 1, 9, (150, 84, 48), True, 0)
    one.box("body", "back", 0, 0, 8, 11, (214, 106, 58), True)
    one.box("body", "back", 1, 6, 6, 4, dark((214, 106, 58), 0.25), True)
    one.box("body", "back", 0, 0, 8, 2, (96, 148, 206), True)
    one.trousers((120, 102, 84), 10)
    one.shoes((84, 58, 44), 3)
    return one


def gentleman():
    one = Skin("elegant", FAIR, (70, 90, 70))
    one.hair((46, 40, 44), 1, 5, 4)
    cream = (244, 236, 216)
    one.shirt(cream, 11)
    one.box("body", "front", 3, 0, 2, 9, (120, 186, 220))
    one.box("body", "front", 3, 0, 1, 6, (214, 74, 74))
    one.put("body", "front", dark(cream, 0.3), (2, 0), (2, 1), (2, 2), (5, 0), (5, 1), (5, 2))
    one.put("body", "front", (214, 74, 74), (6, 2))
    one.trousers(cream, 10, (120, 86, 58))
    one.shoes((120, 86, 58), 2)
    one.box("head", "front", 2, 6, 4, 1, (46, 40, 44))
    one.put("head", "front", (46, 40, 44), (1, 5), (6, 5))
    one.put("head", "front", (190, 110, 100), (3, 7), (4, 7))
    return one


def surfer():
    """With long fair hair and flowers around the neck."""
    one = Skin("surfer", TAN, (52, 128, 160))
    fair = (246, 212, 120)
    one.hair(fair, 2, 8, 8)
    one.box("head", "front", 0, 2, 1, 5, fair)
    one.box("head", "front", 7, 2, 1, 5, fair)
    flowers = [(255, 120, 160), (255, 226, 110), WHITE]
    for side in SIDES:
        wide = PARTS["body"][SIDES[side]][2]
        for x in range(wide):
            one.put("body", side, flowers[(x + SIDES[side]) % 3], (x, 0 if side != "front" else (0, 1, 2, 2)[min(x, 7 - x)]), over=True)
    one.trousers((238, 92, 74), 7)
    one.both("leg", one.dots, [(255, 214, 92)], 7)
    return one


def sailor():
    """A sailor on leave."""
    one = Skin("marynarz", FAIR, (62, 100, 150))
    one.hair((206, 150, 84), 1, 4, 3)
    navy = (46, 74, 132)
    one.shirt(WHITE, 11)
    one.wrap("body", navy, 0, 3, True, ("back",))
    one.box("body", "front", 0, 0, 3, 1, navy)
    one.box("body", "front", 5, 0, 3, 1, navy)
    one.put("body", "front", navy, (1, 1), (2, 1), (2, 2), (5, 1), (6, 1), (5, 2), (3, 3), (4, 3), (3, 4), (4, 5))
    one.both("arm", one.wrap, navy, 10, 1)
    one.trousers(navy, 12)
    one.shoes(INK, 2)
    one.wrap("head", WHITE, 0, 1, True)
    one.end("head", WHITE, over=True)
    one.wrap("head", navy, 1, 1, True)
    return one


PEOPLE = (lady, dad, granny, grandpa, boy, girl, diver, pirate, hiker, gentleman, surfer, sailor)


# What they wear on their heads and carry in their hands, as cubes; lowisko_home.py makes the files with the colours of the houses.

HAT = {"head": {"scale": [1.6] * 3}}
# In a hand that hangs down a thing would point ahead; this way its top is above.
HAND = {"rotation": [72, 0, 0]}


def ball(cubes, x, y, z, radius, colour, shine=None):
    """Its middle is the corner between eight cubes."""
    for a in range(-6, 6):
        for b in range(-6, 6):
            for c in range(-6, 6):
                if (a + .5) ** 2 + (b + .5) ** 2 + (c + .5) ** 2 <= radius ** 2:
                    gleams = shine and a < 0 and b > 0 and c < 0 and (a + 2.5) ** 2 + (b - 1.5) ** 2 < 2.6
                    cubes[x + a, y + b, z + c] = shine if gleams else colour


def hat(straw, shade, ribbon, brim):
    """One cube is one pixel of the head, whose middle is the middle of the model."""
    cubes = {}
    for x in range(-8, 8):
        for z in range(-8, 8):
            wide, away = max(abs(x + .5), abs(z + .5)), (x + .5) ** 2 + (z + .5) ** 2
            if away <= brim ** 2 and wide > 4:
                cubes[x, 2, z] = straw if (x + z) % 3 else shade
            if wide < 5 and away < 38:
                for y in range(3, 6):
                    if wide > 4 or y == 5:
                        cubes[x, y, z] = ribbon if y == 3 else straw if (x * 2 + z + y) % 4 else shade
            if wide < 4 and away < 22:
                cubes[x, 6, z] = straw
    return cubes


def ice():
    cubes = {}
    for y in range(-7, 1):
        reach = 1 + (y + 7) // 3
        for x in range(-reach, reach):
            for z in range(-reach, reach):
                cubes[x, y, z] = "#b97c3c" if (x + y) % 3 == 0 or (z - y) % 3 == 0 else "#dba45e"
    ball(cubes, 0, 3, 0, 3.4, "#ff9ec2", "#ffd3e2")
    ball(cubes, 0, 7, 0, 2.7, "#fff4dc")
    ball(cubes, 0, 10, 0, 1.2, "#e8412c")
    return cubes


def balloon():
    cubes = {(0, y, 0): "#f6f7fa" for y in range(-23, 10)}
    cubes |= {(0, 10, 0): "#c9302a", (-1, 10, 0): "#c9302a", (0, 10, -1): "#c9302a", (-1, 10, -1): "#c9302a"}
    ball(cubes, 0, 16, 0, 5.4, "#e8412c", "#ffb4a2")
    return cubes


def camera():
    cubes = {}
    for x in range(-5, 5):
        for y in range(-3, 4):
            for z in range(-2, 2):
                cubes[x, y, z] = "#aab2c0" if y > 1 else "#34303e"
    for x in range(-2, 2):
        for y in range(-2, 2):
            cubes[x, y, -3] = "#1c1a24"
            cubes[x, y, -4] = "#5fb7e8" if (x, y) != (-2, 1) else "#eaf8ff"
    for x in range(-1, 1):
        cubes[x, 4, 0] = "#34303e"
    cubes[3, 4, 0] = "#e8412c"
    return cubes


def shapes():
    """The name of a thing: its cubes and how it is worn or held."""
    return {"turysta_kapelusz": (hat("#ecca78", "#d6ae5a", "#de424a", 7.9), HAT),
            "turysta_panama": (hat("#f6eeda", "#e6dabe", "#34303e", 6.9), HAT),
            "turysta_lody": (ice(), {"thirdperson_righthand": HAND | {"translation": [0, 1.5, 2.5], "scale": [.5] * 3}}),
            "turysta_balon": (balloon(), {"thirdperson_righthand": HAND | {"translation": [0, 6.4, 17.7], "scale": [.9] * 3}}),
            "turysta_aparat": (camera(), {"thirdperson_righthand": HAND | {"translation": [0, 2, 0], "scale": [.5] * 3}})}


if __name__ == "__main__":
    for person in PEOPLE:
        person().save()
