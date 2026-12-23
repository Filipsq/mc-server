"""What the people among the companions wear on their backs (people.py picks the kind).

Fiq 2026-12-23: people who do not fly have no wings. So nothing here spreads out to the sides: a cloak hangs straight
down between the shoulders, and a quiver, a pack or a drum sits on the back. Everything grows with the form (s).
"""
from .skeleton import part

KINDS = ("leafage", "frostfur", "tatters", "regal", "tides", "toadstool", "sash", "quiver", "scroll", "drum",
         "caps", "basket", "crystals", "forge")


class Back:
    """One companion's back: the writer, its form, the sizes of its body and its colours."""

    def __init__(self, b, s, wide, neck, leg, skirt, spread, flare, floor, colors):
        self.b, self.s, self.wide, self.neck, self.leg, self.floor = b, s, wide, neck, leg, floor
        self.skirt, self.spread, self.flare = skirt, spread, flare
        self.cloth, self.dark, self.lite, self.gem, self.gold, self.ink, self.white, self.leather = colors

    # ------------------------------------------------------------------------------------------------ cloaks

    def hang(self, y):
        """How far back a cloak hangs at height y: clear of the belt, then of the skirt, which widens downwards."""
        down = max(0, min(1, (self.leg + .6 - y) / self.spread))
        return -2.42 - .52 * min(1, max(0, (self.neck - y) / (self.neck - self.leg))) - self.skirt * down

    def cloak(self, bottom, colors, trim, ragged=(0, .3, 0, .3, 0), narrow=.88):
        """Folds of cloth from the shoulders down to ``bottom``; ``ragged`` is how much longer each fold is."""
        n = 3 + self.s
        flare = narrow + (self.flare - narrow) * min(1, (self.leg + .5 - bottom) / self.leg)
        waist = self.leg + .5
        for j in range(n):
            u = (j - (n - 1) / 2) / n
            fold = -.24 * (j % 2)
            c = colors[j % len(colors)]
            top, w = self.neck - .15, self.wide * narrow
            self.b(c, u * w, (top + waist) / 2, self.hang(waist) + .22 + fold, w / n + .05, top - waist, .78)
            low, w = max(self.floor, bottom - ragged[j % len(ragged)]), self.wide * flare
            for k in range(2):
                # Two steps below the waist, so that the cloak widens with the skirt under it.
                y, h = low + (waist - low) * (.75 - .5 * k), (waist - low) / 2
                x = u * (self.wide * narrow + (w - self.wide * narrow) * (.45 + .55 * k))
                span = (self.wide * narrow + (w - self.wide * narrow) * (.45 + .55 * k)) / n
                self.b(c, x, y + .06, self.hang(y) + fold, span + .05, h + .12, .8)
            self.b(trim[j % len(trim)], u * w, low + .3, self.hang(low + .6) + fold - .03, w / n + .1, .74, .96)

    def length(self, short, middle, full):
        """The lower edge of a cloak, as a share of the leg, for the three forms."""
        return self.floor + (self.leg - self.floor) * (short, middle, full)[self.s]

    def collar(self, c, extra=.3):
        self.b(c, 0, self.neck + .1, -1.95, self.wide * .9 + extra, 1.15, 1.7)

    def sign(self, *boxes):
        """An emblem between the shoulders; boxes are colour, x, y, width, height and an optional turn."""
        if not self.s:
            return
        size = .82 + .24 * self.s
        y = self.neck - (self.neck - self.leg) * .47
        for k, (c, x, up, w, h, *turn) in enumerate(boxes):
            self.b(c, x * size, y + up * size, self.hang(self.leg + .5) - .42 - .07 * k, w * size, h * size, .42, *turn)

    def bolt(self, c):
        self.sign((c, -.5, 1.05, 1.0, 1.25), (c, 0, .22, 1.95, .7), (c, .5, -.72, .95, 1.35), (c, .85, -1.5, .5, .6))

    def leafage(self):
        """A cloak of leaves laid over each other like shingles."""
        rows = 3 + self.s
        bottom = self.length(.75, .4, .12)
        step = (self.neck - .3 - bottom) / rows
        n = 3 if self.wide < 5.6 else 4
        for r in range(rows):
            count = n + r % 2
            w = self.wide * (.84 + (self.flare - .84) * (r / (rows - 1)) ** 1.6)
            y = self.neck - .3 - (r + .5) * step
            for j in range(count):
                x = (j - (count - 1) / 2) * w / count
                z = self.hang(y) - .1 * ((j + r) % 2)
                self.b((self.cloth, self.dark)[(j + r) % 2], x, y - .1, z, w / count + .06, step * 1.12, .8)
                self.b((self.lite, self.gem)[(j + r) % 2] if r == rows - 1 or (j + r) % 3 == 0 else self.cloth,
                       x, y - step * .62, z - .1, w / count * .66, step * .42, .84)
        self.b(self.gem, 0, self.neck - .1, -2.75, 1.0, 1.0, .5)

    def frostfur(self):
        """A short thick cloak with a fur collar and icicles along its edge."""
        bottom = self.length(1.0, .72, .5)
        self.cloak(bottom, (self.cloth, self.dark), (self.white,), (0, .2, 0, .2, 0), .9)
        flare = .9 + (self.flare - .9) * min(1, (self.leg + .5 - bottom) / self.leg)
        n = 3 + self.s
        for j in range(n):
            x = (j - (n - 1) / 2) / n * self.wide * flare
            long = (1.0, 1.7, 1.25)[j % 3] * (.7 + .2 * self.s)
            z = self.hang(bottom) - .12
            self.b(self.lite, x, bottom - long / 2, z, .72, long, .6)
            self.b(self.gem, x, bottom - long - .22, z, .4, .6, .38)
        for d in (-1, 0, 1):
            self.b(self.white, d * self.wide * .33, self.neck + .1 - .16 * abs(d), -2.0, self.wide * .36, 1.35, 1.95)
        self.sign((self.lite, 0, 0, .5, 2.5), (self.lite, 0, 0, 2.5, .5),
                  (self.gem, 0, 0, .44, 1.9, ("z", 45)), (self.gem, 0, 0, .44, 1.9, ("z", -45)))

    def tatters(self, *sign):
        """A warrior's torn cloak: no two folds are equally long."""
        self.cloak(self.length(.86, .56, .4), (self.cloth, self.dark, self.dark), (self.lite, self.gem),
                   (.2, 1.3, .1, 1.7, .7), .84)
        self.sign(*sign) if sign else self.bolt(self.gem)

    def regal(self, *sign):
        """A ruler's long cloak with a stand-up collar and a sign on the back."""
        self.cloak(self.length(.7, .3, .06), (self.cloth, self.dark), (self.gold, self.lite))
        self.collar(self.lite if self.s else self.dark)
        if self.s == 2:
            for d in (-1, 1):
                self.b(self.gold, d * self.wide * .43, self.neck + .1, -2.05, .7, 1.5, 1.95)
        self.sign(*sign) if sign else self.bolt(self.gem)

    def tides(self):
        """The cloak of the lord of the tides: it ends in a line of foam and shows his trident."""
        self.cloak(self.length(.7, .34, .1), (self.cloth, self.dark), (self.white, self.lite), (0, .5, .1, .5, 0))
        self.collar(self.lite)
        c = self.gem
        self.sign((c, 0, -.35, .5, 3.1), (c, 0, .25, 2.2, .5), (c, -.95, .9, .5, 1.2), (c, .95, .9, .5, 1.2))

    def toadstool(self):
        """A cloak like the cap of a toadstool: white spots and a pale hem."""
        self.cloak(self.length(.72, .34, .1), (self.cloth,), (self.white,), (0, .22, 0, .22, 0))
        back = self.hang(self.leg + .5) - .3
        for k, (x, share, size) in enumerate(((-.27, .16, 1.0), (.2, .3, 1.3), (-.12, .56, 1.15), (.3, .68, .8),
                                              (-.32, .84, .9))[:2 + self.s + (self.s == 2)]):
            y = self.neck - .3 - share * (self.neck - self.leg)
            self.b(self.white, x * self.wide, y, back, size, size, .34)
        for k, x in enumerate((-.24, .16, .33)[:1 + self.s]):
            y = self.leg * (.62 - .16 * k)
            self.b(self.white, x * self.wide, y, self.hang(y) - .52, .95, .95, .3)
        self.collar(self.white)

    def sash(self):
        """A dancer's or swordsman's sash: a tight knot at the waist and two tails that hang down together."""
        y, z = self.leg + .75, -2.5
        self.b(self.gem, 0, y, z, self.wide * .94, 1.5, .8)
        for d in (-1, 1):
            self.b(self.cloth if d < 0 else self.dark, d * self.wide * .22, y + .3, z - .75, self.wide * .33, 1.9 + .3 * self.s, 1.05)
            self.b(self.lite, d * self.wide * .22, y + .3, z - 1.3, self.wide * .17, 1.05 + .2 * self.s, .22)
            end = min(y - 1.7, self.length(.62, .32, .1) + (.7 if d < 0 else 0))
            rows = 2 + self.s
            for r in range(rows):
                t = (r + .5) / rows
                at = y - .7 - t * (y - .7 - end)
                self.b((self.gem, self.cloth)[r % 2], d * (.62 + .22 * t), at, self.hang(at) - .55 - .12 * (r % 2),
                       1.18, (y - .7 - end) / rows + .06, .5)
            self.b(self.gold, d * .84, end - .1, self.hang(end) - .6, 1.3, .6, .62)
        self.b(self.gold, 0, y + .3, z - .95, .95, 1.25, 1.25)

    # ------------------------------------------------------------------------------------------- things carried

    def quiver(self):
        """A slanted quiver; the arrows look out over one shoulder, behind the head."""
        turn, z = ("z", 22.5), -2.95
        long = 4.1 + .75 * self.s
        x, y = .35, self.neck - 1.15 - long * .38
        self.b(self.leather, x, y, z, 1.9 + .2 * self.s, long, 1.75, turn)
        up = (-.383, .924)  # along the quiver, to its open end (turned round z by 22.5 degrees)
        for share, c in ((.44, self.gold), (-.1, self.dark), (-.47, self.gold))[:2 + (self.s > 0)]:
            self.b(c, x + up[0] * long * share, y + up[1] * long * share, z, 2.15 + .2 * self.s, .55, 2.0, turn)
        for k in range(2 + self.s + (self.s == 2)):
            side, out = ((-.35, 1.7), (.62, 1.1), (.15, 2.3), (-.85, 1.0), (.95, 1.75))[k]
            reach = long * .5 + out
            ax, ay = x + up[0] * reach + up[1] * side, y + up[1] * reach - up[0] * side
            az = z + (.32 if k % 2 else -.3)
            self.b(self.leather, ax, ay - .3, az, .3, 1.5, .3, turn)
            self.b((self.gem, self.lite, self.white)[k % 3], ax + up[0] * .55, ay + up[1] * .55, az, .72, 1.05, .34, turn)
        # The strap crosses the back to the other hip.
        self.b(self.leather, -.1, (self.neck + self.leg) / 2 + .2, -2.0, .62, self.neck - self.leg + 1.1, .5, ("z", -45))

    def scroll(self):
        """The great scroll of a monk, slung across the back; its end has come loose in the higher forms."""
        turn, z, paper = ("z", 22.5), -3.05, "f6e7c1"
        w, r, y = self.wide * .98 + .35 * self.s, 1.75 + .16 * self.s, (self.neck + self.leg) / 2 + .1
        along, across = (.924, .383), (-.383, .924)
        self.b(paper, 0, y, z, w, r, r, turn)
        for d in (-1, 1):
            for c, reach, thick, wide in ((self.gold, w / 2 + .12, r + .3, .42), (self.leather, w / 2 + .62, r * .5, .75)):
                self.b(c, d * reach * along[0], y + d * reach * along[1], z, wide, thick, thick, turn)
            self.b(self.cloth, d * w * .27 * along[0], y + d * w * .27 * along[1], z, .5, r + .14, r + .14, turn)
        self.b(self.gem, 0, y, z - r / 2 - .05, .95, .95, .3, turn)
        for k in range(self.s):
            low = y - 1.75 - 1.25 * k
            self.b(paper, -.35, low, self.hang(low) - .55 - .06 * k, 2.1, 1.3, .24)
            self.b(self.ink, -.35, low + .1, self.hang(low) - .7 - .06 * k, .32 + .9 * (k % 2), .75 - .4 * (k % 2), .12)

    def drum(self):
        """The thunder drum of a storm monk."""
        r = 1.9 + .3 * self.s
        y, z = self.neck - .55 - r * .72, -2.85
        for w, h in ((2 * r, 1.2 * r), (1.2 * r, 2 * r), (1.66 * r, 1.66 * r)):
            self.b(self.leather, 0, y, z, w, h, 1.7)
            self.b(self.gold, 0, y, z - .75, w + .3, h + .3, .5)
            self.b(self.white, 0, y, z - 1.02, w - .5, h - .5, .3)
        k = .52 + .1 * self.s
        for x, up, w, h in ((-.45, .95, .95, 1.2), (0, .15, 1.9, .65), (.45, -.8, .95, 1.4)):
            self.b(self.gem, x * k, y + up * k, z - 1.24, w * k, h * k, .22)
        for d in (-1, 1):
            self.b(self.leather, d * self.wide * .3, self.neck - .3, -2.05, .8, 1.9, .7)

    def toad(self, x, y, z, size):
        """One toadstool: stalk, cap and its spots."""
        self.b(self.white, x, y, z, .62 * size, 1.25 * size, .62 * size)
        self.b(self.cloth, x, y + .85 * size, z, 1.95 * size, .8 * size, 1.95 * size)
        self.b(self.cloth, x, y + 1.4 * size, z, 1.25 * size, .5 * size, 1.25 * size)
        self.b(self.white, x + .3 * size, y + 1.1 * size, z - .85 * size, .5 * size, .5 * size, .34 * size)
        self.b(self.white, x - .5 * size, y + .85 * size, z - .9 * size, .4 * size, .4 * size, .3 * size)

    def caps(self):
        """Moss and toadstools that grow on the back of the keeper of the mycelium."""
        for r in range(2 + self.s):
            y = self.neck - .6 - r * (self.neck - self.leg) / (2 + self.s)
            self.b((self.gem, self.dark)[r % 2], (.3, -.4)[r % 2], y, -2.2, self.wide * (.72 - .1 * (r % 2)), 1.0, .8)
        for x, share, size in ((-.24, .3, 1.25), (.27, .5, .95), (-.05, .78, .8), (.3, .06, .8), (-.36, .74, .62))[:3 + self.s]:
            self.toad(x * self.wide, self.neck - .5 - share * (self.neck - self.leg), -3.05, size * (.84 + .12 * self.s))

    def basket(self):
        """The wicker basket of the spore collector, full of toadstools."""
        w, h = 3.1 + .3 * self.s, 2.9 + .45 * self.s
        y, z = self.neck - .7 - h / 2, -3.25
        self.b(self.leather, 0, y, z, w, h, 2.1)
        for r in range(3):
            self.b("c9904d", 0, y + (r - 1) * h * .31, z, w + .22, h * .13, 2.32)
        for d in (-1, 0, 1):
            self.b("a86f3a", d * w * .32, y, z - 1.0, .34, h, .3)
        self.b("c9904d", 0, y + h / 2, z, w + .5, .5, 2.6)
        for x, dz, size in ((1.05, -.1, 1.0), (-1.0, .1, .86), (0, -.5, .8), (.3, .5, .6))[:2 + self.s]:
            self.toad(x, y + h / 2 + .25, z + dz, size)

    def crystals(self):
        """A gem cutter's pack with the best finds sticking out."""
        w, h = self.wide * .56, 2.7 + .35 * self.s
        y, z = self.neck - .9 - h / 2, -2.95
        self.b(self.leather, 0, y, z, w, h, 1.9)
        self.b(self.gold, 0, y + h * .12, z - .85, w * 1.04, .5, .5)
        self.b(self.gold, 0, y - h * .1, z - 1.0, .8, .9, .3)
        self.b("8a4a45", 0, y + h * .42, z, w + .3, .8, 2.2)
        for x, long, c, turn in ((0, 2.5, self.gem, None), (-.3, 1.9, self.lite, ("z", 22.5)), (.3, 2.0, self.lite, ("z", -22.5)),
                                 (.13, 1.5, self.gem, ("x", 22.5)))[:2 + self.s]:
            long *= .8 + .14 * self.s
            box = (c, x * w * 1.1, y + h / 2 + long * .4, z, .82, long, .82)
            self.b(*box, turn) if turn else self.b(*box)

    def forge(self):
        """The smith's little furnace: iron, embers behind a grate and a chimney at the shoulder."""
        w, h = self.wide * .5, 3.0 + .35 * self.s
        y, z = self.neck - .8 - h / 2, -2.95
        self.b(self.ink, 0, y, z, w, h, 2.0)
        self.b(self.dark, 0, y + h / 2, z, w + .4, .6, 2.4)
        self.b(self.dark, 0, y - h / 2, z, w + .4, .6, 2.4)
        self.b(self.lite, 0, y - .15, z - .95, w * .62, h * .5, .3)
        self.b(self.gem, 0, y - h * .13, z - 1.0, w * .5, h * .2, .32)
        for j in range(3):
            self.b(self.ink, (j - 1) * w * .2, y - .15, z - 1.18, .26, h * .56, .24)
        pipe = 1.6 + .6 * self.s
        self.b("55506b", w * .3, y + h / 2 + pipe / 2, z, .95, pipe, .95)
        self.b(self.gold, w * .3, y + h / 2 + pipe, z, 1.3, .42, 1.3)
        if self.s:
            self.b(self.lite, w * .3, y + h / 2 + pipe + .4, z, .7, .55, .7)
        for d in (-1, 1):
            self.b(self.leather, d * self.wide * .3, self.neck - .5, -2.05, .8, 2.1, .7)


def wear(b, kind, s, wide, neck, leg, skirt, spread, flare, floor, colors, sign=""):
    """Draws the thing named ``kind`` behind a body: shoulders ``wide``, from ``neck`` down to ``leg``, where the legs
    start. ``skirt`` is how far the lower body sticks out behind it, reached ``spread`` below the waist; ``flare`` is
    how wide a cloak gets down there (1: as the shoulders) and ``floor`` the lowest it may hang. ``sign``: what a cloak
    shows on the back instead of a bolt (see SIGNS)."""
    back = Back(b, s, wide, neck, leg, skirt, spread, flare, floor, colors)
    part(b, "cloak")
    if sign:
        getattr(back, kind)(*SIGNS[sign](back))
    else:
        getattr(back, kind)()


SIGNS = {
    # A golden sun disc with an eye of the gem's colour, for the guard of the pyramids.
    "disc": lambda k: ((k.gold, 0, 0, 2.5, 1.5), (k.gold, 0, 0, 1.5, 2.5), (k.gold, 0, 0, 2.05, 2.05), (k.gem, 0, 0, 1.15, 1.15),
                       (k.ink, 0, 0, .45, .8)),
    # A snowflake.
    "flake": lambda k: ((k.white, 0, 0, .5, 2.6), (k.white, 0, 0, 2.6, .5), (k.gem, 0, 0, .44, 2.1, ("z", 45)),
                        (k.gem, 0, 0, .44, 2.1, ("z", -45))),
    # A cut diamond.
    "diamond": lambda k: ((k.lite, 0, 0, 1.95, 1.95, ("z", 45)), (k.gem, 0, 0, 1.35, 1.35, ("z", 45)), (k.white, -.25, .3, .5, .5)),
    # A flame, wide below.
    "flame": lambda k: ((k.lite, 0, -.55, 1.9, 1.3), (k.lite, .15, .4, 1.15, 1.1), (k.lite, -.2, 1.2, .55, .8),
                        (k.gem, 0, -.6, 1.05, .85)),
    # A cloud with a drop of lightning under it.
    "cloud": lambda k: ((k.white, 0, .55, 2.5, .9), (k.white, -.35, 1.05, 1.2, .8), (k.white, .5, .95, .9, .55),
                        (k.gem, .2, -.35, .6, .9), (k.gem, -.15, -1.0, .6, .8)),
}
