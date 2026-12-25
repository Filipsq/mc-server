"""Painted art of the Legends combat HUD: gold-ringed medallions for the attacks of the weapon, left button on the left
of the hotbar and right button on the right, like on the mouse.

Every weapon has its own three pictures: the motif shows what the skill does, the enamel has the colour of the
weapon's element. The ring around a picture is its clock: it fills with gold while the skill cools down, and with
violet while the ultimate charges. Same look as the side panel (``sidebar_art``): drawn at 4x, shown at a quarter
of the size, font ``mchosting:legendy_hud``. The Java side is ``LegendsHud`` and ``HudFace``.

Build only these files:  python3 -c "import generator, legends_hud; legends_hud.build(generator)"
Preview without the game: python3 legends_hud.py <picture.png>
"""
import math

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

S = 4                 # texture pixels per GUI pixel
SS = 3                # extra detail while drawing, averaged away
SMALL, BIG = 32, 40   # GUI size of the skill medallions and of the ultimate's
RIBBON_H = 11
STEPS = 24            # steps of the clock ring; HudFace.RING_STEPS
GLOW = 48             # GUI size of the halo behind a ready ultimate

# Characters; LegendsHud has the same numbers.
SKILL = 0xE000        # + weapon * 8 + (0..2 PPM: ready, dry, cooling; 3..5 Shift+PPM; 6 F waiting, 7 F ready)
RING, RING_BIG = 0xE200, 0xE220
SECONDS, RIBBON, FLASH, HALO = 0xE240, 0xE280, 0xE284, 0xE286
SWING = 0xE100        # + weapon * 2 + (0 LPM, 1 Shift+LPM); these two cost nothing and are always ready
SWING_RIBBON = 0xE128
SWING_LOCKED = 0xE130  # + weapon: Shift+LPM of a weapon that has not learned it yet
LOCK = 0xE288         # + (0 Shift+LPM, 1 PPM, 2 Shift+PPM, 3 F): the padlock with the level that opens the move
# The show of a move a weapon has just learned, written as a title: its characters are four times as big there.
LEARN = 0xE300        # + weapon * 4 + move, in the order of LOCK
LEARN_OTHER = 0xE350  # + number in LEARN_MEDALS
LEARN_RIBBON = 0xE354  # + number in LEARNED
LEARN_HALO = 0xE358   # + turn
LEARN_H, LEARN_HALO_H = 14, 20

#: The party's shield over the hearts: + points (0: broken), then its flash. As wide as the row of hearts.
GUARD, GUARD_FLASH, GUARD_MAX = 0xE290, 0xE2B4, 35
GUARD_W, GUARD_H = 81, 13
#: Its texture pixels per GUI pixel: at S it would be wider than the 256 pixels the game allows a picture.
GUARD_S = 3

GOLD_DARK, GOLD, GOLD_LIGHT = (122, 70, 16), (238, 178, 58), (255, 238, 160)
OUTLINE, CREAM = (34, 18, 30), (255, 251, 236)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

#: weapon: (enamel light, enamel dark, PPM, Shift+PPM, F). Order = HudFace.WEAPONS.
WEAPONS = {
    "kazen": ("#8df0d2", "#127a72", "crescent", "dash", "tornado"),
    "ignar": ("#ffb84a", "#c02d12", "firewave", "dash", "phoenix"),
    "hyora": ("#a9ecff", "#1f6fc4", "crescent", "spikes", "snowflake"),
    "raigen": ("#c4b0ff", "#5a35c8", "bolt", "dash", "storm"),
    "noctis": ("#c08bff", "#3a1670", "vortex", "scythe", "rift"),
    "terron": ("#e8b670", "#7a4217", "fissure", "rock", "quake"),
    "umbra": ("#a99bff", "#2d2170", "blink", "clones", "daggers"),
    "solaris": ("#ffe67a", "#e08a08", "lance", "shield", "spears"),
    "astra": ("#9fc4ff", "#3b2fa8", "arrows", "arrowrain", "star"),
    "arcanum": ("#e5a0ff", "#7426b8", "runes", "beam", "pillar"),
    "draven": ("#ff9a5c", "#8f1420", "breath", "leap", "dragon"),
    "hanami": ("#ffc4de", "#c93c7e", "petals", "shield", "blossom"),
    "nereus": ("#8fe6ff", "#0f5fae", "trident", "tide", "tsunami"),
    "feral": ("#ffbe55", "#c25a08", "dash", "roar", "claws"),
    "grimor": ("#8ff0a8", "#176048", "chains", "page", "seals"),
    "vortex": ("#9fe8e0", "#3a5670", "arrows", "grenade", "rockets"),
    "crimson": ("#ff8a96", "#8a0a26", "crescent", "drop", "vortex"),
    "chronos": ("#8ff0e2", "#14707e", "clock", "blink", "hourglass"),
    "nebula": ("#ff9be0", "#3a1f96", "comet", "orbit", "blackhole"),
    "eternum": ("#ffe9f4", "#b05aa8", "crescent", "judgement", "gate"),
}

#: weapon: (LPM, Shift+LPM).
SWINGS = {
    "kazen": ("slash", "vortex"), "ignar": ("slash", "burst"), "hyora": ("slash", "fissure"),
    "raigen": ("slash", "judgement"), "noctis": ("slash", "crescent"), "terron": ("hammer", "burst"),
    "umbra": ("slash", "claws"), "solaris": ("thrust", "dash"), "astra": ("bow", "comet"),
    "arcanum": ("orb", "burst"), "draven": ("slash", "vortex"), "hanami": ("slash", "tornado"),
    "nereus": ("thrust", "pillar"), "feral": ("fist", "quake"), "grimor": ("orb", "runes"),
    "vortex": ("bow", "burst"), "crimson": ("slash", "heart"), "chronos": ("slash", "vortex"),
    "nebula": ("slash", "star"), "eternum": ("slash", "fissure"),
}


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


# ---- motifs --------------------------------------------------------------------------------------

class Motif:
    """Two stencils (cream and accent) on a 100 x 100 board."""

    def __init__(self, size):
        self.k = size / 100
        self.main, self.accent = Image.new("L", (size, size)), Image.new("L", (size, size))
        self.dm, self.da = ImageDraw.Draw(self.main), ImageDraw.Draw(self.accent)

    def d(self, accent):
        return self.da if accent else self.dm

    def p(self, points):
        return [(x * self.k, y * self.k) for x, y in points]

    def poly(self, points, accent=False, fill=255):
        self.d(accent).polygon(self.p(points), fill=fill)

    def line(self, points, width, accent=False, fill=255):
        d, w = self.d(accent), width * self.k
        d.line(self.p(points), fill=fill, width=round(w), joint="curve")
        for x, y in self.p((points[0], points[-1])):
            d.ellipse((x - w / 2, y - w / 2, x + w / 2, y + w / 2), fill=fill)

    def disc(self, x, y, r, accent=False, fill=255):
        k = self.k
        self.d(accent).ellipse(((x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k), fill=fill)

    def ring(self, x, y, r, width, accent=False, start=0, end=360):
        k = self.k
        self.d(accent).arc(((x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k), start, end, fill=255,
                           width=round(width * k))

    def star(self, x, y, r, inner, points, accent=False, turn=-90.0, fill=255):
        self.poly([polar(x, y, r if i % 2 == 0 else inner, turn + 180 * i / points) for i in range(points * 2)],
                  accent, fill)

    def blade(self, x, y, angle, length, width, accent=False):
        """A sword with its point at (x, y), lying back along ``angle``."""
        a = math.radians(angle)
        ux, uy, vx, vy = math.cos(a), math.sin(a), -math.sin(a), math.cos(a)

        def at(along, side):
            return x - ux * along + vx * side, y - uy * along + vy * side

        w = width / 2
        self.poly([at(0, 0), at(width * .9, w), at(length * .72, w), at(length * .72, -w), at(width * .9, -w)], accent)
        self.line([at(length * .74, width * 1.05), at(length * .74, -width * 1.05)], width * .55, True)
        self.line([at(length * .78, 0), at(length, 0)], width * .5, True)

    def arrow(self, x, y, angle, length, width):
        a = math.radians(angle)
        ux, uy, vx, vy = math.cos(a), math.sin(a), -math.sin(a), math.cos(a)

        def at(along, side):
            return x - ux * along + vx * side, y - uy * along + vy * side

        self.line([at(width, 0), at(length, 0)], width * .42)
        self.poly([at(0, 0), at(width * 1.7, width), at(width * 1.2, 0), at(width * 1.7, -width)])
        for side in (1, -1):
            self.line([at(length * .82, 0), at(length, side * width * .8)], width * .4, True)


def polar(x, y, r, degrees):
    a = math.radians(degrees)
    return x + r * math.cos(a), y + r * math.sin(a)


def crescent(m):
    m.disc(42, 50, 42)
    m.disc(26, 50, 38, fill=0)
    for y, x in ((28, 10), (50, 4), (72, 10)):
        m.line([(x, y), (x + 26, y)], 7, True)


def firewave(m):
    m.poly([(50, 2), (70, 28), (84, 24), (90, 58), (78, 86), (50, 98), (22, 86), (10, 60), (22, 34), (32, 46)])
    m.poly([(52, 42), (68, 64), (64, 84), (50, 90), (36, 84), (32, 66), (44, 60)], True)


def dash(m):
    m.blade(94, 8, -45, 104, 17)
    m.line([(6, 42), (32, 16)], 7, True)
    m.line([(58, 94), (84, 68)], 7, True)


def tornado(m):
    for y, w, shift in ((12, 42, 0), (31, 33, 4), (49, 24, -3), (66, 16, 3), (82, 9, -1)):
        m.line([(50 + shift - w, y), (50 + shift + w, y)], 12, y in (31, 66))
    m.poly([(43, 88), (57, 88), (49, 100)])


def phoenix(m):
    for s in (-1, 1):
        m.poly([(50 + s * x, y) for x, y in ((3, 40), (18, 20), (50, 0), (45, 20), (49, 24), (41, 36), (44, 41), (31, 52),
                                             (32, 57), (6, 68))])
        m.poly([(50 + s * x, y) for x, y in ((0, 66), (10, 70), (26, 88), (22, 98), (9, 86), (0, 100))], True)
    m.poly([(40, 40), (42, 16), (52, 8), (68, 16), (57, 22), (60, 40), (54, 72), (46, 72)])
    m.disc(51, 17, 3.5, True)


def spikes(m):
    for x, top, w, accent in ((20, 44, 14, True), (80, 40, 14, True), (36, 20, 15, False), (66, 26, 15, False),
                              (50, 2, 17, False)):
        m.poly([(x, top), (x + w, 80), (x + w * .6, 96), (x - w * .6, 96), (x - w, 80)], accent)


def snowflake(m):
    for i in range(6):
        a = 60 * i - 90
        m.line([(50, 50), polar(50, 50, 44, a)], 10)
        x, y = polar(50, 50, 27, a)
        for s in (-52, 52):
            m.line([(x, y), polar(x, y, 17, a + s)], 8)
    m.star(50, 50, 16, 9, 6, True)


BOLT = ((58, 0), (20, 56), (44, 56), (32, 100), (80, 38), (54, 38), (72, 0))


def bolt(m):
    m.poly(BOLT)
    for x, y in ((14, 24), (88, 72)):
        m.star(x, y, 13, 4, 4, True)


def storm(m):
    for x, y, r in ((28, 34, 21), (52, 24, 24), (75, 36, 20)):
        m.disc(x, y, r)
    m.poly([(24, 34), (78, 34), (78, 56), (24, 56)])
    for dx in (-24, 4):
        m.poly([(dx + 28 + x * .5, 52 + y * .48) for x, y in BOLT], True)


def spiral(m, turns, width, cx=50, cy=50, radius=44, accent=False, phase=0):
    points = [polar(cx, cy, 5 + (radius - 5) * t / 60, phase + 360 * turns * t / 60) for t in range(61)]
    for i in range(60):
        m.line(points[i:i + 2], width * (.35 + .65 * i / 60), accent)


def vortex(m):
    for i in range(3):
        spiral(m, .62, 17, phase=120 * i, accent=i == 1)
    m.disc(50, 50, 10)


def scythe(m):
    m.line([(24, 96), (66, 14)], 9, True)
    m.poly([(68, 6), (40, 6), (16, 20), (4, 46), (22, 34), (42, 28), (62, 28)])


def rift(m):
    m.poly([(56, 0), (72, 30), (66, 44), (76, 60), (46, 100), (32, 66), (38, 52), (26, 34)])
    m.poly([(54, 22), (60, 34), (54, 46), (60, 60), (48, 78), (43, 64), (48, 52), (40, 36)], True)
    for x, y in ((10, 20), (90, 82), (12, 82), (90, 16)):
        m.star(x, y, 10, 3, 4)


def fissure(m):
    m.poly([(4, 62), (26, 50), (40, 58), (54, 44), (72, 54), (96, 42), (96, 58), (74, 72), (56, 62), (42, 78), (26, 68),
            (4, 80)], True)
    for x, y, r in ((22, 28, 13), (50, 18, 15), (79, 24, 12)):
        m.poly([polar(x, y, r, a) for a in (-100, -30, 35, 110, 190)])
    m.line([(10, 94), (90, 94)], 8)


def rock(m):
    m.poly([(40, 10), (72, 14), (92, 40), (86, 74), (56, 92), (24, 82), (10, 52), (18, 26)])
    m.poly([(40, 10), (50, 40), (18, 26)], True)
    m.poly([(50, 40), (86, 74), (56, 92)], True)


def quake(m):
    m.poly([(36, 2), (64, 2), (64, 40), (84, 40), (50, 74), (16, 40), (36, 40)])
    m.ring(50, 58, 42, 9, True, 20, 160)
    m.line([(6, 72), (18, 84)], 8, True)
    m.line([(94, 72), (82, 84)], 8, True)


def blink(m):
    m.blade(96, 14, -50, 78, 15)
    m.blade(56, 30, -50, 74, 13, True)
    m.star(16, 18, 14, 4, 4)
    m.star(86, 84, 12, 4, 4)


def clones(m):
    for x, scale, accent in ((22, .78, True), (78, .78, True), (50, 1, False)):
        m.disc(x, 50 - 26 * scale, 17 * scale, accent)
        m.poly([(x - 22 * scale, 94), (x - 18 * scale, 50 + 2 * scale), (x, 46), (x + 18 * scale, 50 + 2 * scale),
                (x + 22 * scale, 94)], accent)


def daggers(m):
    m.blade(92, 8, -45, 112, 15)
    m.blade(8, 8, -135, 112, 15)
    m.star(50, 50, 15, 5, 4, True)


def lance(m):
    m.line([(6, 94), (66, 34)], 8, True)
    m.poly([(98, 2), (80, 48), (68, 44), (56, 32), (52, 20)])
    m.star(20, 26, 14, 4, 4)


def shield(m):
    m.poly([(50, 2), (90, 16), (88, 54), (74, 80), (50, 98), (26, 80), (12, 54), (10, 16)])
    m.poly([(50, 18), (75, 27), (74, 52), (64, 70), (50, 81), (36, 70), (26, 52), (25, 27)], True)
    m.star(50, 48, 22, 8, 4, True, fill=0)


def spears(m):
    for x, y in ((20, 70), (80, 70), (50, 98)):
        m.line([(x, y - 66), (x, y - 24)], 8, True)
        m.poly([(x, y), (x + 13, y - 32), (x, y - 42), (x - 13, y - 32)])


def arrows(m):
    for x, y in ((74, 4), (96, 26)):
        m.arrow(x, y, -45, 78, 13)


def arrowrain(m):
    for x, y in ((22, 72), (78, 72), (50, 98)):
        m.arrow(x, y, 90, 66, 12)


def star(m):
    m.star(50, 53, 50, 21, 5)
    m.star(50, 53, 25, 10, 5, True)


def runes(m):
    m.ring(50, 50, 48, 9)
    m.poly([(50, 10), (84, 70), (16, 70)], True)
    m.poly([(50, 30), (67, 60), (33, 60)], True, 0)
    m.disc(50, 52, 6, True)


def beam(m):
    m.poly([(4, 40), (38, 44), (38, 56), (4, 60)], True)
    m.poly([(40, 24), (62, 50), (40, 76), (24, 50)])
    for y, w in ((12, 9), (50, 11), (88, 9)):
        m.line([(62, 50), (95, y)], w, y == 50)


def pillar(m):
    m.poly([(34, 0), (66, 0), (62, 76), (38, 76)])
    m.poly([(45, 0), (55, 0), (54, 76), (46, 76)], True)
    m.d(True).ellipse(tuple(v * m.k for v in (6, 66, 94, 98)), fill=255)
    m.d(False).ellipse(tuple(v * m.k for v in (24, 72, 76, 92)), fill=255)
    for x in (14, 86):
        m.star(x, 34, 13, 4, 4)


def breath(m):
    m.poly([(2, 50), (30, 28), (52, 32), (72, 10), (74, 32), (98, 24), (84, 48), (98, 66), (76, 66), (78, 90), (54, 70),
            (30, 72)])
    m.poly([(20, 50), (40, 40), (66, 42), (74, 50), (62, 58), (40, 62)], True)


def leap(m):
    m.ring(50, 74, 46, 12, False, 190, 320)
    m.poly([(76, 62), (98, 32), (100, 72)])
    m.star(24, 78, 24, 9, 8, True)


def dragon(m):
    for s in (-1, 1):
        m.poly([(50 + s * x, y) for x, y in ((8, 34), (22, 24), (30, 0), (42, 22), (30, 42))], True)
        m.poly([(50 + s * x, y) for x, y in ((24, 46), (48, 40), (34, 62))], True)
    m.poly([(50, 14), (66, 26), (78, 46), (68, 62), (66, 84), (56, 98), (44, 98), (34, 84), (32, 62), (22, 46), (34, 26)])
    for s in (-1, 1):
        m.poly([(50 + s * x, y) for x, y in ((6, 56), (22, 44), (18, 58))], True)
        m.disc(50 + s * 7, 86, 3.5, True)


def flower(m, x, y, r, heart=True):
    for i in range(5):
        a = 72 * i - 90
        px, py = polar(x, y, r * .56, a)
        m.disc(px, py, r * .42)
    if heart:
        m.disc(x, y, r * .27, True)


def petals(m):
    flower(m, 34, 36, 36)
    flower(m, 76, 74, 25)
    for y in (16, 34):
        m.line([(72, y), (94, y - 6)], 7, True)


def blossom(m):
    flower(m, 50, 52, 52)
    m.star(50, 52, 24, 8, 5, True)
    m.disc(50, 52, 5, True, 0)


def trident(m):
    m.line([(50, 40), (50, 96)], 9, True)
    m.ring(50, 26, 32, 10, False, 0, 180)
    for x, top in ((23, 6), (77, 6), (50, 0)):
        m.poly([(x, top), (x + 11, top + 24), (x + 4, 50 if x == 50 else 34), (x - 4, 50 if x == 50 else 34),
                (x - 11, top + 24)])


def tide(m):
    for y, accent in ((26, False), (54, True), (82, False)):
        m.line([(4 + i * 2, y + 9 * math.sin(i * 2 * math.pi / 23)) for i in range(47)], 13, accent)


def tsunami(m):
    m.poly([(0, 94), (6, 56), (24, 22), (56, 6), (86, 20), (94, 46), (78, 34), (62, 38), (58, 54), (70, 72), (100, 82),
            (100, 94)])
    m.poly([(16, 88), (22, 58), (40, 32), (52, 28), (44, 48), (50, 72), (70, 88)], True)
    m.disc(90, 62, 5)


def roar(m):
    m.poly([(2, 30), (18, 10), (82, 10), (98, 30), (88, 40), (78, 34), (70, 62), (60, 34), (40, 34), (30, 62), (22, 34),
            (12, 40)])
    m.poly([(14, 62), (24, 74), (32, 72), (39, 52), (47, 74), (53, 74), (61, 52), (68, 72), (76, 74), (86, 62), (78, 88),
            (50, 98), (22, 88)], True)


def claws(m):
    for x in (0, 26, 52):
        m.poly([(x + 44, 2), (x + 34, 44), (x, 98), (x + 16, 46)], x == 26)


def chains(m):
    for x, y in ((24, 76), (50, 50), (76, 24)):
        box = Image.new("L", m.main.size)
        ImageDraw.Draw(box).rounded_rectangle([v * m.k for v in (50 - 23, 50 - 13, 50 + 23, 50 + 13)],
                                              radius=13 * m.k, outline=255, width=round(9 * m.k))
        box = ImageChops.offset(box.rotate(45, Image.BICUBIC), round((x - 50) * m.k), round((y - 50) * m.k))
        target = m.accent if x == 50 else m.main
        target.paste(255, (0, 0), box)


def page(m):
    m.poly([(4, 18), (30, 10), (50, 20), (70, 10), (96, 18), (96, 84), (70, 78), (50, 90), (30, 78), (4, 84)])
    m.line([(50, 24), (50, 84)], 5, True)
    for y in (32, 47, 62):
        m.line([(16, y), (38, y)], 6, True)
        m.line([(62, y), (84, y)], 6, True)


def seals(m):
    m.disc(50, 50, 15)
    for i in range(6):
        x, y = polar(50, 50, 37, 60 * i - 90)
        m.disc(x, y, 12, i % 2 == 1)


def grenade(m):
    m.disc(46, 60, 36)
    m.poly([(36, 14), (58, 14), (58, 30), (36, 30)])
    m.line([(58, 18), (76, 22), (82, 42)], 7, True)
    m.poly([(26 + x * .42, 38 + y * .44) for x, y in BOLT], True)


def rockets(m):
    for x, y in ((66, 4), (96, 34)):
        a = [(0, 0), (14, 17), (14, 44), (-14, 44), (-14, 17)]
        c = math.cos(math.radians(45))
        m.poly([(x + (px - py) * c, y + (px + py) * c) for px, py in a])
        m.poly([(x + (px - py) * c, y + (px + py) * c) for px, py in ((10, 48), (0, 80), (-10, 48))], True)


def drop(m):
    m.poly([(50, 0), (64, 26), (80, 48), (20, 48), (36, 26)])
    m.disc(50, 64, 34)
    m.line([(50, 48), (50, 82)], 11, True)
    m.line([(33, 65), (67, 65)], 11, True)


def clock(m):
    m.disc(50, 50, 47)
    m.disc(50, 50, 36, True)
    m.line([(50, 50), (50, 25)], 9, True, 0)
    m.line([(50, 50), (69, 61)], 9, True, 0)


def hourglass(m):
    m.poly([(18, 12), (82, 12), (78, 30), (56, 50), (78, 70), (82, 88), (18, 88), (22, 70), (44, 50), (22, 30)])
    m.poly([(32, 26), (68, 26), (50, 44)], True)
    m.poly([(30, 82), (70, 82), (50, 60)], True)
    for y in (7, 93):
        m.line([(14, y), (86, y)], 11)


def comet(m):
    for a, b, w in (((8, 20), (52, 52), 9), ((30, 6), (62, 40), 9), ((6, 48), (40, 66), 8)):
        m.line([a, b], w, True)
    m.disc(66, 66, 31)
    m.star(66, 66, 18, 7, 4, True)


def orbit(m):
    m.disc(50, 50, 20)
    loop = Image.new("L", m.main.size)
    ImageDraw.Draw(loop).ellipse([v * m.k for v in (2, 30, 98, 70)], outline=255, width=round(8 * m.k))
    m.accent.paste(255, (0, 0), loop.rotate(28, Image.BICUBIC))
    m.disc(88, 26, 11)
    m.disc(14, 76, 9)


def blackhole(m):
    for i in range(2):
        spiral(m, .7, 18, radius=48, phase=180 * i + 20)
    m.disc(50, 50, 24, True)
    m.disc(50, 50, 24, fill=0)


def judgement(m):
    m.blade(50, 98, 90, 98, 18)
    for s in (-1, 1):
        for y, r in ((40, 38), (62, 30)):
            m.line([(50 + s * 20, y + 8), (50 + s * (10 + r), y - 8)], 8, y == 62)


def gate(m):
    m.disc(50, 42, 42)
    m.poly([(8, 42), (92, 42), (92, 96), (8, 96)])
    m.disc(50, 46, 28, True)
    m.poly([(22, 46), (78, 46), (78, 96), (22, 96)], True)
    m.star(50, 58, 27, 8, 4, True, fill=0)


def slash(m):
    m.ring(42, 58, 52, 11, True, -88, 28)
    m.blade(84, 16, -45, 104, 18)


def thrust(m):
    m.line([(4, 96), (60, 40)], 9, True)
    m.poly([(98, 2), (82, 44), (66, 50), (50, 34), (56, 18)])
    for x, y in ((14, 58), (42, 86)):
        m.line([(x, y), (x + 20, y - 20)], 6, True)


def hammer(m):
    m.line([(12, 96), (58, 42)], 12, True)
    m.poly([(34, 22), (56, 0), (98, 40), (76, 64)])


def fist(m):
    for i in range(4):
        m.poly([(12 + 20 * i, 24), (18 + 20 * i, 16), (27 + 20 * i, 16), (30 + 20 * i, 24), (30 + 20 * i, 52), (12 + 20 * i, 52)])
    m.poly([(12, 57), (92, 57), (88, 80), (74, 96), (28, 96), (14, 80)])
    m.line([(20, 66), (58, 66)], 9, True)


def bow(m):
    m.ring(38, 50, 46, 11, True, -72, 72)
    m.line([(52, 8), (52, 92)], 4, True)
    m.arrow(100, 50, 0, 96, 13)


def orb(m):
    m.disc(60, 42, 30)
    m.star(60, 42, 19, 6, 4, True)
    for x, y, r in ((24, 72, 10), (8, 90, 6), (40, 90, 6)):
        m.disc(x, y, r)


def burst(m):
    m.star(50, 50, 50, 25, 9)
    m.star(50, 50, 27, 13, 9, True)


def tick(m):
    m.line([(14, 54), (40, 80), (88, 24)], 24)
    m.line([(24, 58), (40, 72), (78, 30)], 7, True)


def heart(m):
    m.disc(30, 36, 24)
    m.disc(70, 36, 24)
    m.poly([(8, 46), (92, 46), (50, 94)])
    m.poly([(16, 42), (50, 20), (84, 42), (50, 70)])
    m.blade(92, 8, -45, 116, 13, True)


# ---- pictures ------------------------------------------------------------------------------------

def shrink(image):
    return image.resize((image.width // SS, image.height // SS), Image.LANCZOS)


def circle(size, radius, blur=0):
    mask = Image.new("L", (size, size))
    c = size / 2
    ImageDraw.Draw(mask).ellipse((c - radius, c - radius, c + radius - 1, c + radius - 1), fill=255)
    return mask.filter(ImageFilter.GaussianBlur(blur)) if blur else mask


def gradient(size, top, bottom):
    strip = Image.new("RGB", (1, 64))
    for y in range(64):
        strip.putpixel((0, y), mix(top, bottom, y / 63))
    return strip.resize((size, size), Image.BICUBIC)


def grow(mask, radius):
    """A stencil widened by ``radius`` pixels with round corners."""
    return mask.filter(ImageFilter.GaussianBlur(radius * .75)).point(lambda v: min(255, max(0, (v - 14) * 9)))


def picture(name, size, light, dark, tone):
    """The motif in the middle of a square, with an outline in the dark shade of the element."""
    u = S * SS
    board = round(size * .56 * u)
    motif = Motif(board)
    globals()[name](motif)
    place = ((size * u - board) // 2,) * 2
    main, accent = Image.new("L", (size * u,) * 2), Image.new("L", (size * u,) * 2)
    main.paste(motif.main, place)
    accent.paste(motif.accent, place)
    both = ImageChops.lighter(main, accent)
    image = Image.new("RGBA", main.size)
    edge = mix(dark, (12, 6, 20), .62)
    around = grow(both, 1.25 * u)
    image.paste(edge + (255,), (0, 0), around)
    tint = mix(light, dark, .12)
    layers = [(accent, mix(tint, CREAM, .1), mix(tint, dark, .25)), (main, CREAM, mix(CREAM, light, .55))]
    if name in ("firewave", "phoenix", "shield", "star", "rift", "runes", "pillar", "breath", "dragon", "petals", "blossom",
                "tsunami", "page", "drop", "clock", "hourglass", "comet", "rock", "storm", "daggers", "grenade", "gate",
                "orbit", "orb", "burst", "heart", "fist", "tick"):
        layers.reverse()  # the accent is a detail on top of the cream shape
    for mask, top, bottom in layers:
        if layers[1][0] is mask:
            image.paste(edge + (255,), (0, 0), ImageChops.darker(grow(mask, .55 * u), around))
        if tone == "dry":
            top, bottom = (178, 182, 196), (138, 142, 160)
        elif tone == "cooling":
            top, bottom = mix(dark, (110, 104, 130), .7), mix(dark, (80, 74, 100), .7)
        image.paste(gradient(size * u, top, bottom), (0, 0), mask)
    return image


def medallion(name, size, light, dark, tone):
    """The enamel disc with its motif in a gold ring. ``tone``: ready, dry, cooling or waiting (uncharged)."""
    u = S * SS
    px = size * u
    outer = px / 2 - 1.5 * u
    ring = (3 if size == SMALL else 3.6) * u
    idle = tone in ("cooling", "waiting")
    image = Image.new("RGBA", (px, px))
    shadow = ImageChops.offset(circle(px, outer, .8 * u), 0, round(.8 * u))
    image.paste((10, 5, 16, 255), (0, 0), shadow.point(lambda v: v * 3 // 5))
    image.paste(OUTLINE + (255,), (0, 0), circle(px, outer))
    # The ring: gold, or a dark groove that the clock fills.
    metal = gradient(px, (74, 62, 92), (46, 38, 62)) if idle else gradient(px, GOLD_LIGHT, mix(GOLD, GOLD_DARK, .45))
    if tone == "dry":
        metal = gradient(px, (206, 206, 216), (110, 112, 130))
    image.paste(metal, (0, 0), circle(px, outer - u))
    inner = outer - ring
    image.paste(OUTLINE + (255,), (0, 0), circle(px, inner + .1 * u))
    # The enamel, lit from above, darker at the rim.
    face = inner - .9 * u
    if tone == "ready":
        hi, low = light, dark
    elif tone == "waiting":
        hi, low = mix(dark, (60, 50, 90), .45), mix(dark, (18, 12, 32), .62)
    elif tone == "dry":
        hi, low = (116, 120, 138), (66, 70, 88)
    else:
        hi, low = mix(dark, (40, 34, 58), .7), mix(dark, (20, 15, 32), .78)
    disc = Image.new("RGBA", (px, px), mix(low, (10, 5, 20), .3) + (255,))
    glow = ImageChops.offset(circle(px, face * .74, face * .3), 0, round(-face * .1))
    disc.paste(hi if tone != "ready" else mix(low, hi, .82), (0, 0), glow)
    image.paste(disc, (0, 0), circle(px, face))
    drawn = picture(name, size, light, dark, "cooling" if tone == "waiting" else tone)
    image.alpha_composite(drawn)
    if tone in ("ready", "dry"):
        # A glassy shine over the upper edge and four beads on the ring.
        shine = ImageChops.subtract(circle(px, face - .5 * u), ImageChops.offset(circle(px, face * 1.1), 0,
                                                                                 round(face * .34)))
        image.paste((255, 255, 255), (0, 0), shine.point(lambda v: v * 2 // 7))
        d = ImageDraw.Draw(image)
        middle = outer - u - (ring - u) / 2
        for i in range(4):
            x, y = polar(px / 2, px / 2, middle, 90 * i + (45 if size == SMALL else 0))
            r = 1.7 * u
            gem = mix(light, (255, 255, 255), .25) if tone == "ready" else (150, 154, 172)
            d.ellipse((x - r, y - r, x + r, y + r), fill=OUTLINE)
            r = 1.05 * u
            d.ellipse((x - r, y - r, x + r, y + r), fill=gem)
            d.ellipse((x - r * .7, y - r * .8, x + r * .1, y), fill=(255, 255, 255))
    return shrink(image)


def ring(step, size, color):
    """The clock: ``step`` of STEPS of the ring lit, clockwise from the top."""
    u = S * SS
    px = size * u
    width = (3 if size == SMALL else 3.6) * u
    outer, inner = px / 2 - 2.5 * u, px / 2 - 1.5 * u - width
    wedge = Image.new("L", (px, px))
    if step:
        ImageDraw.Draw(wedge).pieslice((0, 0, px, px), -90, -90 + 360 * step / STEPS, fill=255)
    band = ImageChops.darker(wedge, ImageChops.subtract(circle(px, outer), circle(px, inner)))
    image = Image.new("RGBA", (px, px))
    image.paste(gradient(px, mix(color, (255, 255, 255), .55), color), (0, 0), band)
    if 0 < step < STEPS:
        x, y = polar(px / 2, px / 2, (outer + inner) / 2, -90 + 360 * step / STEPS)
        r = 1.5 * u
        ImageDraw.Draw(image).ellipse((x - r, y - r, x + r, y + r), fill=(255, 255, 255))
    return shrink(image)


def seconds(value):
    """Seconds left, big and white, in the middle of a skill medallion."""
    u = S * SS
    image = Image.new("RGBA", (SMALL * u, SMALL * u))
    font = ImageFont.truetype(FONT, round((14.5 if value < 10 else 12.5) * u))
    ImageDraw.Draw(image).text((SMALL * u / 2, SMALL * u / 2), str(value), font=font, anchor="mm",
                               fill=(255, 255, 255), stroke_width=round(1.4 * u), stroke_fill=(24, 12, 34))
    return shrink(image)


def ribbon(label):
    """The key on a violet ribbon with a gold hem."""
    u = S * SS
    font = ImageFont.truetype(FONT, round(6.2 * u))
    width = math.ceil(font.getlength(label) / u) + 7
    w, h = width * u, RIBBON_H * u
    image = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=4 * u, fill=OUTLINE)
    d.rounded_rectangle((.8 * u, .8 * u, w - .8 * u, h - .8 * u), radius=3.4 * u, fill=GOLD)
    d.rounded_rectangle((1.8 * u, 1.8 * u, w - 1.8 * u, h - 1.8 * u), radius=2.6 * u, fill=(66, 34, 116))
    d.rounded_rectangle((1.8 * u, 1.8 * u, w - 1.8 * u, h * .5), radius=2.6 * u, fill=(92, 52, 152))
    d.text((w / 2, h / 2), label, font=font, anchor="mm", fill=(255, 246, 214), stroke_width=round(.5 * u),
           stroke_fill=(36, 16, 66))
    return shrink(image)


def flash(size):
    """A burst of light for the moment a skill is ready again."""
    u = S * SS
    px = size * u
    image = Image.new("RGBA", (px, px))
    image.paste((255, 250, 214), (0, 0), circle(px, px / 2 - 4 * u, 1.6 * u).point(lambda v: v * 3 // 5))
    band = ImageChops.subtract(circle(px, px / 2 - .5 * u, .6 * u), circle(px, px / 2 - 4 * u, .6 * u))
    image.paste((255, 255, 255), (0, 0), band)
    return shrink(image)


def halo(turn):
    """Rays and sparks behind a charged ultimate; two frames that take turns."""
    u = S * SS
    px = GLOW * u
    rays = Image.new("L", (px, px))
    d = ImageDraw.Draw(rays)
    for i in range(12):
        a, long = 30 * i + turn * 15, (.5 if i % 2 == turn else .45) * px
        d.polygon([polar(px / 2, px / 2, long, a), polar(px / 2, px / 2, .36 * px, a + 9),
                   polar(px / 2, px / 2, .36 * px, a - 9)], fill=255)
    image = Image.new("RGBA", (px, px))
    image.paste((255, 190, 70), (0, 0), circle(px, .44 * px, 1.3 * u).point(lambda v: v * 3 // 4))
    image.paste((255, 240, 170), (0, 0), rays.filter(ImageFilter.GaussianBlur(.25 * u)))
    return shrink(image)


def guard(value):
    """What is left of the party's shield, over the hearts: an emblem, a bar and the number. 0: it just broke."""
    u = S * SS
    w, h = GUARD_W * u, GUARD_H * u
    image = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(image)

    def bar(inset, right, fill):
        d.rounded_rectangle((5 * u + inset * u, (2 + inset) * u, right - inset * u - 1, h - (2 + inset) * u - 1),
                            radius=(4.5 - inset) * u, fill=fill)

    broken = value == 0
    bar(0, w, OUTLINE)
    bar(.8, w, (170, 60, 60) if broken else GOLD)
    bar(1.8, w, (30, 26, 58))
    if value:
        # The fill is cut from a full bar, so its left end keeps the round shape at any length.
        full = Image.new("L", (w, h))
        ImageDraw.Draw(full).rounded_rectangle((6.8 * u, 3.8 * u, w - 1.8 * u - 1, h - 3.8 * u - 1), radius=2.7 * u,
                                               fill=255)
        full.paste(0, (round((13 + (GUARD_W - 14.8) * value / GUARD_MAX) * u), 0, w, h))
        image.paste(gradient(h, (176, 236, 255), (52, 124, 226)).resize((w, h)), (0, 0), full)
    crest = Image.new("L", (h, h))
    k = h / 100
    outline = ((50, 2), (92, 15), (90, 54), (76, 80), (50, 98), (24, 80), (10, 54), (8, 15))
    ImageDraw.Draw(crest).polygon([(x * k, y * k) for x, y in outline], fill=255)
    inner = crest.filter(ImageFilter.MinFilter(2 * round(.8 * u) + 1))
    core = crest.filter(ImageFilter.MinFilter(2 * round(1.8 * u) + 1))
    image.paste(OUTLINE + (255,), (0, 0), crest)
    image.paste(gradient(h, GOLD_LIGHT, mix(GOLD, GOLD_DARK, .4)), (0, 0), inner)
    colours = ((150, 140, 160), (84, 74, 100)) if broken else ((150, 226, 255), (38, 100, 206))
    image.paste(gradient(h, *colours), (0, 0), core)
    if broken:
        d.line([(x * k, y * k) for x, y in ((58, 4), (42, 34), (60, 52), (40, 74), (50, 96))], fill=OUTLINE,
               width=round(1.3 * u), joint="curve")
    else:
        d.polygon([polar(h / 2, h * .47, h * (.24 if i % 2 == 0 else .09), 45 * i - 90) for i in range(8)], fill=CREAM)
        font = ImageFont.truetype(FONT, round(7.6 * u))
        d.text(((GUARD_W + 13) / 2 * u, h / 2), str(value), font=font, anchor="mm", fill=(255, 255, 255),
               stroke_width=round(1.1 * u), stroke_fill=(20, 16, 48))
    return image.resize((GUARD_W * GUARD_S, GUARD_H * GUARD_S), Image.LANCZOS)


def guard_flash():
    """Light over the shield bar for the moment it changes."""
    u = S * SS
    w, h = GUARD_W * u, GUARD_H * u
    mask = Image.new("L", (w, h))
    ImageDraw.Draw(mask).rounded_rectangle((2 * u, 2 * u, w - u, h - 2 * u), radius=4 * u, fill=150)
    image = Image.new("RGBA", (w, h))
    image.paste((226, 248, 255), (0, 0), mask.filter(ImageFilter.GaussianBlur(.6 * u)))
    return image.resize((GUARD_W * GUARD_S, GUARD_H * GUARD_S), Image.LANCZOS)


def states(index, weapon):
    """The eight pictures of a weapon in the order of the characters."""
    light, dark = rgb(weapon[0]), rgb(weapon[1])
    return ([medallion(weapon[2 + skill], SMALL, light, dark, tone) for skill in (0, 1)
             for tone in ("ready", "dry", "cooling")]
            + [medallion(weapon[4], BIG, light, dark, tone) for tone in ("waiting", "ready")])


def padlock(level, size):
    """A closed padlock and the level of the weapon that opens it."""
    u = S * SS
    px = size * u
    image = Image.new("RGBA", (px, px))
    d = ImageDraw.Draw(image)
    # The ribbon with the key covers the lower edge of the medallion.
    c, top = px / 2, px / 2 - (13.4 if size == SMALL else 12.5) * u
    text = top + (20.4 if size == SMALL else 21.6) * u
    if size == SMALL:
        u *= .88
    # The shackle, then the body with its keyhole.
    for width, color in ((5.2, OUTLINE), (2.8, (222, 226, 240))):
        r = 4.6 * u + width * u / 2 - 1.4 * u
        d.arc((c - r, top + 4.6 * u - r, c + r, top + 4.6 * u + r), 180, 360, fill=color, width=round(width * u))
        for side in (-1, 1):
            x = c + side * (r - width * u / 2)
            d.rectangle((x - width * u / 2, top + 4.6 * u, x + width * u / 2, top + 8 * u), fill=color)
    box = (c - 8 * u, top + 6.4 * u, c + 8 * u, top + 16.6 * u)
    d.rounded_rectangle(box, radius=2.6 * u, fill=OUTLINE)
    body = Image.new("L", (px, px))
    ImageDraw.Draw(body).rounded_rectangle([v + (1.2 * u if i < 2 else -1.2 * u) for i, v in enumerate(box)],
                                           radius=1.6 * u, fill=255)
    metal = Image.new("RGB", (1, px))
    for y in range(px):
        t = min(1, max(0, (y - box[1]) / (box[3] - box[1])))
        metal.putpixel((0, y), mix(GOLD_LIGHT, mix(GOLD, GOLD_DARK, .35), t))
    image.paste(metal.resize((px, px)), (0, 0), body)
    d.ellipse((c - 1.7 * u, top + 8.7 * u, c + 1.7 * u, top + 12.1 * u), fill=OUTLINE)
    d.polygon([(c - .9 * u, top + 11 * u), (c + .9 * u, top + 11 * u), (c + 1.5 * u, top + 14.4 * u),
               (c - 1.5 * u, top + 14.4 * u)], fill=OUTLINE)
    font = ImageFont.truetype(FONT, round(7.4 * S * SS))
    d.text((c, text), f"poz.{level}", font=font, anchor="mm", fill=(255, 246, 214),
           stroke_width=round(1.1 * S * SS), stroke_fill=(24, 12, 34))
    return shrink(image)


def lifted(image, height, part):
    """The picture at the top of an empty one: it is ``part`` GUI pixels high, all of it ``height``."""
    canvas = Image.new("RGBA", (image.width, round(image.height * height / part)))
    canvas.paste(image, (0, 0))
    return canvas


CHARGE = (196, 96, 255)
LABELS = ("PPM", "SHIFT+PPM", "F")
SWING_LABELS = ("LPM", "SHIFT+LPM")
#: Level that opens Shift+LPM, PPM, Shift+PPM and F; combat.Perk has the same numbers.
OPENS = (2, 4, 8, 12)
#: Medallions of the show that belong to no weapon: the motif and its enamel.
LEARN_MEDALS = {"hourglass": ("#ffe67a", "#be6e0a"), "star": ("#ffe67a", "#be6e0a"), "tick": ("#9cf08a", "#1f7a34")}
LEARNED = ("NOWY RUCH", "MISTRZOSTWO", "MISTRZ BRONI", "BRAWO!")


def build(g):
    providers = []

    def provider(name, height, ascent, first):
        providers.append({"type": "bitmap", "file": f"mchosting:font/legendy_hud/{name}.png", "height": height,
                          "ascent": ascent, "chars": [chr(first)]})

    def sprite(name, image, first, bottom, scale=S):
        """``bottom``: how far above the lower edge of the screen the picture ends, in GUI pixels."""
        for x in (0, image.width - 1):  # the game measures a picture up to its last painted column
            if image.getpixel((x, 0))[3] == 0:
                image.putpixel((x, 0), (0, 0, 0, 1))
        g.save(image, "textures", "font", "legendy_hud", name + ".png")
        height = image.height // scale
        provider(name, height, height + bottom - 63, first)

    small, big = RIBBON_H - 4, RIBBON_H - 4
    for index, (key, weapon) in enumerate(WEAPONS.items()):
        for state, image in enumerate(states(index, weapon)):
            sprite(f"{key}_{state}", image, SKILL + index * 8 + state, small if state < 6 else big)
        for button, motif in enumerate(SWINGS[key]):
            image = medallion(motif, SMALL, rgb(weapon[0]), rgb(weapon[1]), "ready")
            sprite(f"{key}_swing_{button}", image, SWING + index * 2 + button, small)
        shut = medallion(SWINGS[key][1], SMALL, rgb(weapon[0]), rgb(weapon[1]), "cooling")
        sprite(f"{key}_swing_shut", shut, SWING_LOCKED + index, small)
        for move, state in enumerate(("swing_1", "0", "3", "7")):
            provider(f"{key}_{state}", LEARN_H, LEARN_H, LEARN + index * 4 + move)
    for step in range(STEPS + 1):
        sprite(f"ring_{step}", ring(step, SMALL, GOLD), RING + step, small)
        sprite(f"charge_{step}", ring(step, BIG, CHARGE), RING_BIG + step, big)
    for value in range(1, 61):
        sprite(f"seconds_{value}", seconds(value), SECONDS + value - 1, small)
    for index, label in enumerate(LABELS):
        sprite(f"ribbon_{index}", ribbon(label), RIBBON + index, 1)
    for index, label in enumerate(SWING_LABELS):
        sprite(f"ribbon_swing_{index}", ribbon(label), SWING_RIBBON + index, 1)
    for move, level in enumerate(OPENS):
        sprite(f"lock_{move}", padlock(level, SMALL if move < 3 else BIG), LOCK + move, small)
    for index, (motif, colours) in enumerate(LEARN_MEDALS.items()):
        name = f"learn_{motif}"
        g.save(medallion(motif, BIG, *map(rgb, colours), "ready"), "textures", "font", "legendy_hud", name + ".png")
        provider(name, LEARN_H, LEARN_H, LEARN_OTHER + index)
    for index, label in enumerate(LEARNED):
        name = f"learn_ribbon_{index}"
        g.save(lifted(ribbon(label), LEARN_HALO_H, 4), "textures", "font", "legendy_hud", name + ".png")
        provider(name, LEARN_HALO_H, LEARN_HALO_H, LEARN_RIBBON + index)
    for turn in range(2):
        provider(f"halo_{turn}", LEARN_HALO_H, LEARN_H + (LEARN_HALO_H - LEARN_H) // 2, LEARN_HALO + turn)
    sprite("flash_0", flash(SMALL), FLASH, small)
    sprite("flash_1", flash(BIG), FLASH + 1, big)
    for turn in range(2):
        sprite(f"halo_{turn}", halo(turn), HALO + turn, big - (GLOW - BIG) // 2)
    for value in range(GUARD_MAX + 1):
        sprite(f"guard_{value}", guard(value), GUARD + value, 41, GUARD_S)
    sprite("guard_flash", guard_flash(), GUARD_FLASH, 41, GUARD_S)
    advances = {chr(base + bit): sign * (1 << bit) for base, sign in ((0xF801, -1), (0xF811, 1)) for bit in range(9)}
    providers.append({"type": "space", "advances": advances})
    g.write_json({"providers": providers}, "font", "legendy_hud.json")


# ---- preview -------------------------------------------------------------------------------------

def hud(weapon, looks=("ready", "ready", 1.0), left=(0, 0), total=(8, 10), turn=0, level=20):
    """The whole HUD as the game puts it together, at 4x. Same places as LegendsHud."""
    if level < OPENS[3]:
        looks = (*looks[:2], 0)
    looks = tuple("cooling" if skill < 2 and level < OPENS[1 + skill] else look for skill, look in enumerate(looks))
    canvas = Image.new("RGBA", (124 * S, 54 * S))
    data = WEAPONS[weapon]
    light, dark = rgb(data[0]), rgb(data[1])
    floor = 54

    def put(image, center, bottom):
        canvas.alpha_composite(image, (round(center * S - image.width / 2), (floor - bottom) * S - image.height))

    b = RIBBON_H - 4
    if looks[2] >= 1:
        put(halo(turn), 100, b - (GLOW - BIG) // 2)
    for skill, center in ((0, 17), (1, 56)):
        put(medallion(data[2 + skill], SMALL, light, dark, looks[skill]), center, b)
        if level < OPENS[1 + skill]:
            put(padlock(OPENS[1 + skill], SMALL), center, b)
        elif looks[skill] == "cooling":
            put(ring(int(STEPS * (1 - left[skill] / total[skill])), SMALL, GOLD), center, b)
            put(seconds(left[skill]), center, b)
    put(medallion(data[4], BIG, light, dark, "ready" if looks[2] >= 1 else "waiting"), 100, b)
    if level < OPENS[3]:
        put(padlock(OPENS[3], BIG), 100, b)
    elif looks[2] < 1:
        put(ring(int(STEPS * looks[2]), BIG, CHARGE), 100, b)
    for index, center in enumerate((17, 56, 100)):
        put(ribbon(LABELS[index]), center, 1)
    return canvas


def swings(weapon, level=20):
    """The two pictures left of the hotbar, at 4x."""
    canvas = Image.new("RGBA", (82 * S, 54 * S))
    for index, center in ((1, 25), (0, 64)):
        shut = index == 1 and level < OPENS[0]
        image = medallion(SWINGS[weapon][index], SMALL, rgb(WEAPONS[weapon][0]), rgb(WEAPONS[weapon][1]),
                          "cooling" if shut else "ready")
        if shut:
            image.alpha_composite(padlock(OPENS[0], SMALL))
        canvas.alpha_composite(image, ((center - SMALL // 2) * S, (54 - RIBBON_H + 4 - SMALL) * S))
        label = ribbon(SWING_LABELS[index])
        canvas.alpha_composite(label, (round(center * S - label.width / 2), (54 - 1 - RIBBON_H) * S))
    return canvas


def sheet():
    """All weapons ready, on grass."""
    cell_w, cell_h = 216 * S, 58 * S
    image = Image.new("RGBA", (cell_w * 2, cell_h * 10), (70, 98, 50, 255))
    for index, key in enumerate(WEAPONS):
        x, y = index % 2 * cell_w + 12, index // 2 * cell_h + 8
        image.alpha_composite(swings(key), (x, y))
        image.alpha_composite(hud(key, turn=index % 2), (x + 86 * S, y))
    return image


if __name__ == "__main__":
    import sys

    sheet().save(sys.argv[1])
