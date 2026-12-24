"""The people of the tales that open a region of Legendy (Tale.java there): the wanderer who tells them, his runaway shadow, and
whoever the shadow gave its present to. These figures are acted once, from their first tick to their last (Figures.act), so their
clocks are the clock of the scene and nothing has to come back to where it began."""

import math

import numpy as np

import legendy_armor_kit as kit
from legendy_armor_kit import Piece, _axis, _blend, _hex, _weave, angles, unit

from .body import arm, boot, brim, feather, fist, head, mirrored, palm, rod, trunk, tube, v
from .las import lantern
from .rig import Figure


def _starry(base, dark, light, star, every):
    """Cloth of a night sky."""
    cloth = _weave(base, dark, light, 6)

    def paint(x, y, rng):
        n = (x * 7 + y * 13 + x * y) % every
        return _hex(star) if n == 0 else _blend(cloth(x, y, rng), _hex(star), .35) if n == 9 else cloth(x, y, rng)
    return paint


kit.STILL.update({
    "nightly": (_starry("2f438e", "1b2860", "5672c8", "ffe9a8", 61), .24), "nightly_d": (_weave("212e68", "131b44", "3d539e", 6), .24),
    "shade": (_weave("2a1f4e", "130c28", "523c94", 6), .30), "shade_d": (_weave("1a1332", "0b0718", "35265e", 6), .28),
})
kit.SOFT.update(("nightly", "nightly_d", "shade", "shade_d"))


# ---- arms that are told where their hand should be ------------------------------------------------------------------------


def _frame(a, b):
    a = unit(a)
    b = unit(b - (b @ a) * a)
    return np.stack([a, b, np.cross(a, b)], 1)


class Limb:
    """An arm of two parts: tell it where its hand should be and where the palm looks, the elbow follows."""

    def __init__(self, f, upper, lower, shoulder, elbow, hand, face):
        self.f, self.names = f, (upper, lower)
        self.s, self.e, self.h, self.face = (v(*x) for x in (shoulder, elbow, hand, face))
        self.last = [np.zeros(3), np.zeros(3)]

    def _bend(self, target, pole):
        """Where the elbow goes, and the turns of both parts' rest frames."""
        far, near = np.linalg.norm(self.e - self.s), np.linalg.norm(self.h - self.e)
        way = target - self.s
        d = min(np.linalg.norm(way), (far + near) * .999)
        way = unit(way)
        x = (d * d + far * far - near * near) / (2 * d)
        out = unit(pole - (pole @ way) * way)
        return self.s + way * x + out * math.sqrt(max(0, far * far - x * x)), np.cross(way, out), self.s + way * d

    def key(self, tick, hand, face, pole=(-.3, -1, .5), how="smooth"):
        hand, face, pole = v(*hand), v(*face), v(*pole)
        elbow, normal, hand = self._bend(hand, pole)
        rest, rest_normal, _ = self._bend(self.h, self.e - (self.s + self.h) / 2)
        first = _frame(elbow - self.s, normal) @ _frame(rest - self.s, rest_normal).T
        second = first.T @ _frame(hand - elbow, face) @ _frame(self.h - self.e, self.face).T
        for i, m in enumerate((first, second)):
            x, y, z = angles(m)
            same = [v(x, y, z), v(x + 180, 180 - y, z + 180)]       # the same turn in other words: take the nearest to the last
            best = min((a + 360 * np.round((self.last[i] - a) / 360) for a in same), key=lambda a: np.abs(a - self.last[i]).sum())
            self.last[i] = best
            self.f.move(self.names[i], (tick, tuple(best), how))
        return self


def _sleeve(shoulder, elbow, hand, face, cloth, cuff, skin, wide=3., w=4., k=.95, closed=None):
    """A right arm in two pieces, its open palm towards `face`."""
    s, e, h = v(*shoulder), v(*elbow), v(*hand)
    over, fore = unit(e - s), unit(h - e)
    upper, lower = Piece(), Piece()
    upper.box(cloth, s + over * .2, (w + .9, w * .95, w + 1), kit.along(over)).box(cloth, s - over * 1.7, (w * .82, w * .5, w * .86), kit.along(over))
    rod(upper, cloth, s, e, w, w + .1, 1.2)
    lower.box(cloth, e, (w * .98, w * .92, w * 1.02), kit.along(fore + over))
    wrist = h - fore * 1.4 * k
    for i, t in enumerate((.2, .5, .78)):
        lower.round(cloth, e + (wrist - e) * t, w * .52 + wide * .5 * t ** 1.4, float(np.linalg.norm(wrist - e)) * .36, kit.along(fore))
    lower.round(cuff, e + (wrist - e) * .94, w * .52 + wide * .5 + .15, .9, kit.along(fore)).round("dark_d", e + (wrist - e) * 1.02, w * .5 + wide * .5 - .7, .3, kit.along(fore))
    rod(lower, skin, e + (wrist - e) * .7, wrist, w - 1.7)
    lower.extend(palm(h, fore, face, skin, k=k) if closed is None else fist(h, fore, closed, skin, k=k))
    return upper, lower


# ---- the wanderer and what ran away from him ----------------------------------------------------------------------------------


class Look:
    """What the two of them are made of. They have the same outline: that is the secret of the tale."""

    def __init__(self, coat, dark, hem, lining, shirt, belt, metal, boots, scarf):
        self.coat, self.dark, self.hem, self.lining = coat, dark, hem, lining
        self.shirt, self.belt, self.metal, self.boots, self.scarf = shirt, belt, metal, boots, scarf


MAN = Look("nightly", "nightly_d", "goldy", "ochre_d", "sand", "hide", "goldy", "hide_d", "ochre")
SHADE = Look("shade", "shade_d", "fog", "shade_d", "shade_d", "shade", "curse", "shade_d", "shade")


def _hips(m):
    """The coat from the belt down, open in front."""
    p = Piece()
    p.flare(m.coat, (0, 15, .3), (9.8, 7), (16, 13.4), 11.6, .9, sides="ews", folds=5, lining=m.lining, hem=(m.hem, .9))
    p.flare(m.coat, (3.9, 15, .2), (3.4, 6.8), (6.4, 12.6), 11.4, .9, sides="n", folds=2, lining=m.lining, hem=(m.hem, .9), pair=True)
    p.flare(m.shirt, (0, 14.4, -.4), (6.4, 5.6), (7.6, 8), 6.4, .7, sides="n", folds=3)
    return p


def _chest(m):
    t = Piece()
    trunk(t, m.coat, 14.6, 25.4, 9.8, 6.4, .3)
    t.box(m.shirt, (0, 19.6, -3.5), (4.2, 10.4, 1)).box(m.dark, (2.6, 19.6, -3.8), (1.5, 11, 1.2), (0, 0, 3), True).box(m.metal, (1.75, 19.6, -4.1), (.5, 10.8, .8), (0, 0, 3), True)
    t.box(m.belt, (0, 14.8, 0), (10.8, 2.1, 7.8)).box(m.metal, (0, 14.8, -4.2), (3, 2.8, .7))
    # a cape over the shoulders
    t.flare(m.dark, (0, 26.2, .3), (9.6, 6.4), (17, 12.6), 7.4, .9, folds=5, sides="ews", hem=(m.hem, .8), lining=m.lining)
    t.flare(m.dark, (3.6, 26.2, .2), (3, 6.2), (6, 11.4), 7, .9, folds=2, sides="n", hem=(m.hem, .8), pair=True)
    t.box(m.dark, (0, 25.6, .2), (12.6, 1.8, 7.8))
    return t


def _hat(p, m):
    """A wide hat with a bent tip; 0,0,0 is the neck."""
    tilt = (7, 0, -4)
    brim(p, m.dark, (0, 9.1, 0), 9.2, .8, tilt, droop=1.2, n=14)
    p.round(m.coat, (0, 9.7, 0), 6.4, 1.2, tilt)
    for y, r, h, x, z, lean in ((11, 5.7, 2.6, .1, 0, -6), (13.1, 4.9, 2.6, .4, .3, -9), (15.2, 3.9, 2.5, .9, .7, -14)):
        p.round(m.coat, (x, y, z), r, h, (3, 20, lean))
    p.horn([m.coat, m.coat, m.dark], ((1.2, 16, .8), (2.2, 19.6, 1.4), (5.4, 21.8, 2.8), (8.6, 19.4, 4)), 5, 1.5, 7, bulge=.3)
    p.round(m.metal, (0, 10.6, -.1), 6.1, 1.3, (4, 0, -5))
    return p


TIP = (8.8, 18.6, 4.1)      # the end of the hat, seen from the neck
NECK = (0, 26.4, -.4)


def _stick(m, x, z, crook):
    """The staff: a branch that ends in a crook."""
    s = Piece()
    spots = [(x, .4, z), (x + .5, 9, z + .3), (x - .4, 18, z), (x + .3, 27, z - .2), (x, 35, z)]
    for a, b in zip(spots, spots[1:]):
        rod(s, "barky" if m is MAN else m.coat, a, b, 1.7, more=.5)
    s.horn(["barky", "barky", "barky_d"] if m is MAN else [m.coat], ((x, 34.6, z), (x + .4, 41.6, z), (x - 1, 46.4, z - 3.2), (crook[0], crook[1] - .4, crook[2] - 2.6), crook), 1.9, 1, 10, bulge=.3)
    if m is MAN:
        s.box("goldy", (x, .8, z), (2.3, 1.6, 2.3)).box("barky_d", (x + .8, 12, z), (1.4, 1.3, 1.5), (20, 30, 40)).box("barky_d", (x - .7, 29, z), (1.3, 1.3, 1.3), (20, 30, 40))
        s.box("hide", (x, 21, z), (2.1, 5.4, 2.1)).box("ochre", (x, 34.4, z), (2.4, 1.8, 2.4), (0, 0, 4)).box("ochre", (x + 1.4, 32.6, z + .6), (.6, 3.4, 1.6), (0, 0, 14))
    return s


# Ticks of the scene (Tale.java): when he starts to talk, when the picture leaves him, when it is back and when he goes.
TALKS, AWAY, BACK, GOES = 10, 72, 214, 262
LAST = 300


def wedrowiec():
    f = Figure("legendy/wedrowiec", "The wanderer who tells of every region's boss", LAST, 31, once=True)
    m = MAN
    n = _hips(m)
    # what a traveller carries at his belt
    tube(n, "paper", (6.2, 9.6, 1.4), (7.4, 17.4, 3.4), 1.25).round("red_d", (6.8, 13.4, 2.4), 1.45, .8, (-14, 0, -8))
    tube(n, "paper", (6.6, 9, 3.8), (7.2, 16, 5.6), 1.1).round("teal_d", (6.9, 12.4, 4.7), 1.3, .8, (-14, 0, -5))
    n.box("hide", (-6, 11.4, -3), (3.6, 4.2, 3), (0, 18, -8)).box("hide_d", (-6, 12.8, -3.2), (3.9, 1.9, 3.2), (0, 18, -8)).box("goldy", (-6.4, 11.9, -4.8), (.9, 1, .4), (0, 18, -8))
    f.part("biodra", n, (0, 14, 0))
    for s, name in ((1, "noga_p"), (-1, "noga_l")):
        g = Piece()
        boot(g, 2.7, mat=m.boots, high=6.4, w=4.2, cuff="hide", buckle="goldy")
        g.boxes = [b for b in g.boxes if b.at[0] * s > 0]
        rod(g, "grey_d", (2.7 * s, 6, .5), (2.6 * s, 13, .1), 4.2, 4.6)
        f.part(name, g, (2.6 * s, 13, 0), "biodra")
    t = _chest(m)
    t.box("hide", (0, 20, -4.4), (1.5, 14, .7), (0, 0, 38)).round("goldy", (1.9, 18, -4.9), 1.6, .8, (90, 0, 0)).round("glass_c", (1.9, 18, -5.2), 1.15, .5, (90, 0, 0)).box("ruby", (1.9, 18.4, -5.5), (.4, 1.1, .3), (0, 0, 30))      # a compass
    # a scarf wound twice around the neck
    t.round(m.scarf, (0, 25.6, -.4), 5.4, 2.1, (7, 0, 3)).round(m.scarf, (.1, 27.1, -.3), 4.8, 1.9, (4, 22, -4))
    f.part("tulow", t, (0, 15, 0), "biodra")
    a, b = Piece(), Piece()        # its loose end waves in the wind
    a.band(m.scarf, ((-3, 26, 3.4), (-4, 24.6, 6.4), (-4.4, 21, 7.6), (-4.6, 17.6, 8.2)), 3.6, .8, 6, side=(0, .4, 1))
    b.band(m.scarf, ((-4.6, 18.2, 8.1), (-4.8, 15, 8.8), (-5, 12.4, 9)), 3.7, .75, 4, side=(0, .3, 1)).box("ochre_d", (-5, 11.8, 9.1), (3.9, 1.1, 1), (-6, 0, 2))
    for i in range(4):
        b.box("ochre_d", (-6.4 + i * .95, 10.6, 9.2), (.6, 1.9, .6), (-6, 0, 3 - 2 * i))
    f.part("szal", a, (-3, 26, 3.4), "tulow").part("szal_koniec", b, (-4.6, 18, 8.1), "szal")

    h = head("tanned", "i_teal", None, size=(8.6, 8.2, 8.2), eye=(2.15, 5), big=1.08, nose=(2.1, 2.5, 2.7), smile=1.1, mouth=None)
    h.box("h_white", (4.4, 4.6, .9), (1, 5.6, 5), (0, 0, 2), True).box("h_white", (0, 4, 4.4), (8.8, 7, 1.4)).tufts("h_white", [(x, .6, 4.6) for x in (-3, -1, 1, 3)], (2.4, 3, 1.6), 5)
    _hat(h, m)
    h.box("goldy", (-2.6, 10.4, -5.7), (2.4, 2.4, .7), (0, 24, 45)).box("aqua", (-2.6, 10.4, -6.1), (1.2, 1.2, .5), (0, 24, 45), whole=True)
    feather(h, ["white", "white", "aqua"], ((-3.4, 10.6, -4.8), (-7.6, 15, -3.4), (-9.6, 19, .6), (-8, 21, 4.4)), 2.8, 7, side=(.5, .2, 1))
    f.part("glowa", h.moved(NECK), NECK, "tulow")
    for s, name in ((1, "brew_p"), (-1, "brew_l")):
        f.part(name, Piece().box("h_white", (2.4 * s, 7.2, -4.7), (3.5, 1.2, 1.3), (0, 0, -4 * s)).moved(NECK), v(*NECK) + (2.4 * s, 7.2, -4.4), "glowa")
    c = Piece()          # the beard goes with the mouth
    c.box("lips", (0, 1.7, -4.4), (2.2, .6, .5)).box("h_white", (0, .5, -4.2), (6.8, 2, 1.9)).box("h_white", (3.7, 2.4, -2.6), (1.7, 3.8, 3.6), (0, 0, 4), True)
    for x, long in ((0, 6.6), (1.9, 5.6), (3.4, 3.8)):
        for s in (1, -1) if x else (1,):
            c.horn(["h_white", "h_white", "h_white_d"], ((x * s, .8, -4.4), (x * s * 1.05, -long * .5, -6), (x * s * .5, -long, -4.8)), 2.7, 1, 5, bulge=.4)
    f.part("broda", c.moved(NECK), v(*NECK) + (0, 2.4, -1.6), "glowa")
    w = Piece().horn(["h_white"], ((.5, 2.6, -5), (2.6, 2.6, -6), (4.4, .9, -5.4), (5.2, -.6, -5)), 1.7, .8, 5, True)     # moustaches
    f.part("wasy", w.moved(NECK), v(*NECK) + (0, 2.6, -4.6), "glowa")
    q = Piece().box("tanned_d", (2.15, 5.05, -4.35), (2.75, 2.5, .35), pair=True).box("h_grey", (2.15, 3.95, -4.55), (2.8, .5, .3), pair=True)
    f.part("powieki", q.moved(NECK), NECK, "glowa")
    d = Piece()
    rod(d, "goldy_d", TIP, v(*TIP) - (0, 3, 0), .35)
    d.box("goldy", v(*TIP) - (0, 4.4, 0), (1.9, 1.9, .8), (0, 0, 45)).box("goldy", v(*TIP) - (0, 4.4, 0), (1.9, 1.9, .8)).box("bright", v(*TIP) - (0, 4.4, 0), (.8, .8, 1), (0, 0, 45), whole=True)
    f.part("gwiazdka", d.moved(NECK), v(*NECK) + TIP, "glowa")

    grip = v(10.4, 19.4, -6.6)
    r = arm((5.8, 23.6, 0), (10, 17.8, -.4), grip, m.coat, skin="tanned", grip=(0, 1, 0), wide=2.8, cuff=m.hem, w=4)
    f.part("reka_p", r, (5.8, 23.6, 0), "tulow")
    crook = (8.2, 42.4, -9.6)
    f.part("kostur", _stick(m, grip[0], grip[2], crook), grip, "reka_p")
    f.part("latarnia", lantern(Piece(), (crook[0], crook[1] - 1, crook[2])).round("ironly_d", (crook[0], crook[1] - .6, crook[2]), .7, 1.2), crook, "kostur")

    spots = (5.8, 23.6, 0), (8.4, 18, .8), (8.8, 13.8, -3.8)
    upper, lower = _sleeve(*spots, (-1, 0, .2), m.coat, m.hem, "tanned")
    flip = v(-1, 1, 1)
    f.part("ramie_l", mirrored(upper), v(*spots[0]) * flip, "tulow").part("dlon_l", mirrored(lower), v(*spots[1]) * flip, "ramie_l")
    left = Limb(f, "ramie_l", "dlon_l", *(v(*s) * flip for s in spots), (1, 0, .2))
    hang = ((-8.8, 13.8, -3.8), (1, 0, .2))

    # First he only listens to the forest; then he looks up from under his hat and talks.
    left.key(0, *hang).key(TALKS + 2, *hang).key(TALKS + 14, (-9.6, 19.4, -9.4), (.5, 1, -.2), how="out").key(TALKS + 24, (-10, 18.8, -9.4), (.5, 1, -.2))
    left.key(TALKS + 34, (-8.4, 11.2, -10.4), (0, -1, 0)).key(TALKS + 38, (-8.4, 9.8, -10.6), (0, -1, 0)).key(TALKS + 41, (-8.4, 10.8, -10.6), (0, -1, 0)).key(TALKS + 44, (-8.4, 9.8, -10.6), (0, -1, 0)).key(TALKS + 50, (-8.4, 10.4, -10.4), (0, -1, 0))      # that small
    left.key(AWAY - 2, (-16, 22, -7), (.3, 1, .2)).key(AWAY + 14, (-16, 22.6, -6), (.3, 1, .2)).key(AWAY + 34, *hang)
    left.key(BACK, *hang).key(BACK + 8, (-7, 26, -9), (0, 0, 1), pole=(-1, -.6, .2)).key(BACK + 13, (-4, 38, -8.6), (.3, -.3, 1), pole=(-1, 0, .2))                       # the crown: up there
    left.key(BACK + 17, (-3, 37.4, -8.4), (.3, -.3, 1), pole=(-1, 0, .2)).key(BACK + 21, (-14, 33, -8), (.2, .4, 1), pole=(-1, -.4, .2), how="hit").key(BACK + 27, (-14.6, 31, -7.6), (.2, .4, 1), pole=(-1, -.4, .2), how="out")      # and off with it
    left.key(BACK + 40, *hang).key(GOES - 6, *hang)

    f.move("glowa", (0, (-26, 0, 0)), (4, (-26, 0, 0)), (TALKS + 6, (2, 4, 0), "out"), (TALKS + 22, (0, 7, 3)), (TALKS + 36, (-5, 15, 5)), (TALKS + 50, (-3, 14, 4)), (AWAY - 6, (3, 34, 0)), (AWAY + 20, (6, 40, 0)), (AWAY + 44, (0, 0, 0)))
    f.move("glowa", (BACK, (-2, 0, 0)), (BACK + 8, (3, 0, -3)), (BACK + 14, (7, 3, -2)), (BACK + 20, (-5, 10, 3), "hit"), (BACK + 30, (0, 2, 0)), (GOES - 12, (-9, 0, 0)), (GOES - 5, (0, -6, 0)), (GOES + 4, (0, -30, 0)), (GOES + 14, (-4, 0, 0)))
    def brows(tick, up, frown):
        for s, name in ((1, "brew_p"), (-1, "brew_l")):
            f.move(name, (tick, (0, 0, frown * s), (0, up, 0)))
    for key in ((0, 0, 0), (TALKS + 4, 0, 0), (TALKS + 12, .9, -4), (TALKS + 28, 0, 0), (TALKS + 38, 1, -8), (AWAY - 10, .8, -6), (AWAY, 0, 0), (BACK, 0, 6), (BACK + 12, -.2, 14), (BACK + 24, -.2, 16), (BACK + 34, .7, -4), (GOES - 8, 0, 0)):
        brows(*key)
    f.move("tulow", (0, (-3, 0, 0)), (TALKS + 8, (1, 0, 0)), (TALKS + 26, (0, 2, 0)), (TALKS + 38, (-7, 5, 0)), (TALKS + 50, (-6, 5, 0)), (AWAY, (1, 14, 0)), (AWAY + 24, (1, 14, 0)), (AWAY + 44, (0, 0, 0)))
    f.move("tulow", (BACK, (-1, 0, 0)), (BACK + 13, (3, -3, 0)), (BACK + 21, (-3, 8, 0), "hit"), (BACK + 34, (0, 0, 0)), (GOES, (-3, -4, 0)))
    f.move("reka_p", (0, (3, 0, 0)), (TALKS + 8, (-1, 0, 0)), (TALKS + 38, (9, -4, 0)), (TALKS + 50, (8, -4, 0)), (AWAY, (-1, -12, 0)), (AWAY + 24, (-1, -12, 0)), (AWAY + 44, (0, 0, 0)), (BACK, (1, 0, 0)), (BACK + 13, (-3, 3, 0)), (BACK + 21, (3, -7, 0), "hit"), (BACK + 34, (0, 0, 0)), (GOES, (3, 4, 0)))
    f.move("kostur", (0, (0, 0, 0)), (TALKS + 38, (2, -1, 0)), (TALKS + 50, (2, -1, 0)), (AWAY, (0, -2, 0)), (AWAY + 44, (0, 0, 0)), (BACK + 21, (0, -1, 0)), (BACK + 34, (0, 0, 0)), (GOES, (0, 0, 0)))
    for t in range(0, LAST, 14):        # what hangs and what the wind takes
        a = 2 * math.pi * t / 56
        k = 2.2 if t > GOES else 1
        f.move("szal", (t, (-7 * k - 6 * math.sin(a), 0, 5 * math.sin(a * .5 + 1)))).move("szal_koniec", (t, (-9 * k - 11 * math.sin(a - 1.1), 0, 8 * math.sin(a * .5 - .2))))
        f.move("latarnia", (t, (5 * k * math.cos(a), 0, 6 * k * math.sin(a)))).move("gwiazdka", (t, (9 * k * math.sin(a + .6), 0, 11 * k * math.cos(a))))
    _talk(f, "broda", "wasy", [(TALKS, AWAY - 14), (BACK + 4, GOES - 22), (GOES - 18, GOES - 2)])
    _blink(f, "powieki", .8, [24, 47, 66, 90, 120, 150, 190, BACK + 11, BACK + 33, GOES - 10])
    _leave(f)
    return f


def _talk(f, jaw, lip, when):
    """The jaw opens and shuts in no steady beat."""
    shut, wide = [(0, (0, 0, 0))], (9, 5, 11, 4, 8, 10, 3, 7)
    n = 0
    for a, b in when:
        t = a
        shut.append((t, (0, 0, 0)))
        while t < b:
            t += 2
            shut.append((t, (-wide[n % 8], 0, 0), "out"))
            t += 2 + n % 3 // 2
            shut.append((t, (-1, 0, 0)))
            n += 1
        shut.append((t + 2, (0, 0, 0)))
    f.move(jaw, *shut).move(lip, *[(k[0], (k[1][0] * -.35, 0, 0)) for k in shut])


def _blink(f, lids, deep, ticks):
    """The lids hide inside the head and come out for a moment."""
    f.move(lids, (0, (0, 0, 0), (0, 0, deep)))
    for t in ticks:
        f.move(lids, (t, (0, 0, 0), (0, 0, deep)), (t + 1, (0, 0, 0), "lin"), (t + 3, (0, 0, 0)), (t + 4, (0, 0, 0), (0, 0, deep), "lin"))


def _leave(f):
    """He turns around and walks off, the staff with every second step."""
    f.move("biodra", (0, (0, 0, 0)), (GOES, (0, 0, 0)), (GOES + 11, (0, -178, 0), (0, .4, 2)))
    step, pace, side = 6, 9.6, 1
    for i in range(5):
        t = GOES + 11 + i * step
        z = 2 + pace * (i + 1)
        f.move("biodra", (t + step / 2, (0, -179, 0), (0, .9, z - pace / 2), "lin"), (t + step, (0, -180, 0), (0, 0, z), "lin"))
    for name, s in (("noga_p", 1), ("noga_l", -1)):
        f.move(name, (0, (0, 0, 0)), (GOES, (0, 0, 0)), (GOES + 3, (14 * max(0, s), 0, 0)), (GOES + 6, (14 * max(0, -s), 0, 0)), (GOES + 11, (18 * s, 0, 0)))
        for i in range(5):
            s = -s
            f.move(name, (GOES + 11 + (i + 1) * step, (24 * s, 0, 0), "smooth"))
    for i in range(5):
        t = GOES + 11 + (i + 1) * step
        up = i % 2 == 0
        f.move("reka_p", (t, (13 if up else -7, 0, 0))).move("kostur", (t, (-10 if up else 5, 0, 0)))
        f.move("ramie_l", (t, (-16 if up else 16, 0, 0))).move("tulow", (t, (-4, 4 if up else -4, 0)))


# ---- his shadow: it has his hat, his coat and even his feather, and it brings presents ------------------------------------------

# How the two stand in the scene (Tale.java): the size of the shadow and of the goblin, and how far behind him it rises, in blocks.
TALL, SMALL, APART = 1.5, .75, 1.7
RISES = 82          # the tick of the scene at which it begins to rise out of the ground


def _shadow_hands(tick):
    """Where the shadow holds its present: the middle between its hands, in pixels of its own figure, at a tick of the scene."""
    keys = ((0, 18.6, -10), (14, 19.4, -11), (20, 21, -13), (32, 17.6, -19), (36, 17.2, -19.4), (60, 17.2, -19.4))      # before its chest, so that its eyes are seen above it
    t = tick - RISES
    for (t0, y0, z0), (t1, y1, z1) in zip(keys, keys[1:]):
        if t <= t1:
            k = .5 - .5 * math.cos(math.pi * max(0, (t - t0) / (t1 - t0)))
            return v(0, y0 + (y1 - y0) * k, z0 + (z1 - z0) * k)
    return v(0, *keys[-1][1:])


def _risen(tick):
    """How far it is still in the ground, in pixels: it comes up like smoke and sinks back."""
    t = tick - RISES
    up = 1 - (1 - min(1, max(0, t / 18))) ** 2.4
    down = min(1, max(0, (t - 46) / 20)) ** 1.7
    return -58 * (1 - up) - 62 * down


def cien():
    f = Figure("legendy/cien", "The shadow that ran away from the wanderer", 70, 31, once=True)
    m = SHADE
    n = _hips(m)
    for i in range(16):          # it has no feet: the coat frays into smoke
        a = 2 * math.pi * i / 16
        r, x, z = 7.2 + (i % 3) * .5, math.sin(a), math.cos(a)
        n.horn(["shade", "shade_d", "shade_d", "curse"], ((x * r, 5, z * r * .85), (x * r * 1.12, 1.6, z * r * .95), (x * r * (1.3 + i % 4 * .12), -1.6 + i % 3 * .8, z * r * (1.1 + i % 4 * .1))), 3.2, .7, 5)
    f.part("biodra", n, (0, 14, 0))
    t = _chest(m)
    t.round(m.scarf, (0, 25.6, -.4), 5.4, 2.1, (7, 0, 3)).round(m.scarf, (.1, 27.1, -.3), 4.8, 1.9, (4, 22, -4))
    f.part("tulow", t, (0, 15, 0), "biodra")
    a, b = Piece(), Piece()
    a.band(m.scarf, ((-3, 26, 3.4), (-4, 24.6, 6.4), (-4.4, 21, 7.6), (-4.6, 17.6, 8.2)), 3.6, .8, 6, side=(0, .4, 1))
    b.band(m.scarf, ((-4.6, 18.2, 8.1), (-4.8, 14, 8.8), (-5, 10, 9)), 3.7, .75, 5, side=(0, .3, 1), narrow=1.2)
    f.part("szal", a, (-3, 26, 3.4), "tulow").part("szal_koniec", b, (-4.6, 18, 8.1), "szal")
    h = Piece()
    h.box("shade_d", (0, 4.6, 0), (8.6, 8.2, 8.2)).box("shade_d", (0, 4.4, -4.1), (6.8, 6.4, .6)).box("shade", (4.4, 4.2, 1), (1, 7, 6), pair=True).box("shade", (0, 4, 4.4), (8.8, 7.6, 1.4))
    for x, long in ((0, 6.6), (1.9, 5.6), (3.4, 3.8)):       # even the beard
        for s in (1, -1) if x else (1,):
            h.horn(["shade", "shade", "shade_d"], ((x * s, .8, -4.4), (x * s * 1.05, -long * .5, -6), (x * s * .5, -long, -4.8)), 2.7, 1, 5, bulge=.4)
    _hat(h, m)
    feather(h, ["shade", "shade", "shade_d"], ((-3.4, 10.6, -4.8), (-7.6, 15, -3.4), (-9.6, 19, .6), (-8, 21, 4.4)), 2.8, 7, side=(.5, .2, 1))
    f.part("glowa", h.moved(NECK), NECK, "tulow")
    e = Piece()          # eyes that open: until then they are inside the head
    e.box("curse", (2.2, 5.2, -4.55), (3, 1.2, .5), (0, 0, 14), True, whole=True).box("bright", (2, 5.15, -4.8), (1.4, .7, .4), (0, 0, 14), True, whole=True)
    f.part("oczy", e.moved(NECK), NECK, "glowa")

    spots = (5.8, 23.6, 0), (9.6, 19.4, -5.6), (4.6, 23, -11.6)
    upper, lower = _sleeve(*spots, (-1, .35, 0), m.coat, m.hem, "shade", k=1.05)
    limbs = []
    for s, up, low in ((1, "ramie_p", "dlon_p"), (-1, "ramie_l", "dlon_l")):
        flip = v(s, 1, 1)
        f.part(up, upper if s > 0 else mirrored(upper), v(*spots[0]) * flip, "tulow").part(low, lower if s > 0 else mirrored(lower), v(*spots[1]) * flip, up)
        limbs.append((s, Limb(f, up, low, *(v(*q) * flip for q in spots), (-s, .35, 0))))

    # It comes up behind the little one, bends over him and lets the present go.
    for t in range(0, 70, 2):
        f.move("biodra", (t, (0, 4 * math.sin(t * .13), 0), (0, _risen(RISES + t), 0), "lin"))
    f.move("tulow", (0, (6, 0, 0)), (18, (2, 0, 0)), (32, (-24, 0, 0)), (38, (-25, 0, 0)), (50, (-2, 0, 0)), (66, (4, 0, 0)))
    f.move("glowa", (0, (-20, 0, 0)), (12, (-14, 0, 0)), (20, (-2, 0, 0)), (32, (4, 0, 0)), (38, (8, 0, 3)), (50, (-8, 0, 6)), (66, (-14, 0, 4)))
    f.move("oczy", (0, (0, 0, 0), (0, 0, 1.4)), (12, (0, 0, 0), (0, 0, 1.4)), (14, (0, 0, 0), "out"), (62, (0, 0, 0)), (64, (0, 0, 0), (0, 0, 1.4)))
    for t in list(range(0, 38, 3)) + [38]:         # the hands carry the crown: what the trunk does is taken out again
        turn, shift = f.pose("tulow", t)
        rise = v(0, _risen(RISES + t), 0)
        spin = f.pose("biodra", t)[0]
        for s, limb in limbs:
            hold = spin @ (_shadow_hands(RISES + t) + (s * (6.4 if t < 36 else 8.6), 0, 0)) + rise
            limb.key(t, turn.T @ (hold - shift) + (0, 15, 0), (-s, .25, .1), pole=(s * 1.2, -.6, .2), how="lin")
    for s, limb in limbs:
        limb.key(48, (s * 12, 24, -9.6), (-s * .4, 1, -.3), pole=(s, -1, .3)).key(58, (s * 13, 26, -7), (-s * .4, 1, -.3), pole=(s, -1, .3)).key(68, (s * 11, 22, -7), (-s * .4, 1, -.3), pole=(s, -1, .3))
    for t in range(0, 70, 7):
        w = t * .32
        f.move("szal", (t, (-30 - 9 * math.sin(w), 0, 7 * math.sin(w * .5 + 1)))).move("szal_koniec", (t, (-14 - 14 * math.sin(w - 1.1), 0, 9 * math.sin(w * .5 - .2))))
    return f


# ---- the first present: a crown for the smallest goblin of the valley -----------------------------------------------------------

PLAYS, LANDS, GROWS, BURSTS = 64, 121, 134, 157      # ticks of the scene: he is there, the crown is on, he grows, he is the king


def goblinek():
    f = Figure("legendy/goblinek", "The smallest goblin of the valley, who was given a crown", BURSTS - PLAYS + 3, 13, once=True)
    t = Piece()
    t.box("gobl", (0, 7, 0), (5.4, 4.6, 4.2)).box("gobl_d", (0, 9, 0), (3.4, 1.6, 3.2))
    t.flare("sand_d", (0, 8.8, 0), (5.8, 4.6), (8, 6.8), 5.8, .7, folds=3, hem=("hide_d", .7), lining="hide_d")
    t.box("sand_d", (0, 8.2, 0), (6.2, 2, 5)).box("strawy", (0, 5.9, 0), (6.9, .9, 5.7)).box("strawy", (1.6, 4.6, -3.3), (.8, 2.4, .7), (-14, 0, 6)).box("strawy", (2.6, 4.8, -3.2), (.8, 2, .7), (-14, 0, -10))
    t.box("mossy", (-1.9, 5, -3.35), (2, 2, .5), (-13, 0, 12)).box("ochre_d", (2.6, 7.6, 2.6), (1.8, 1.8, .5), (13, 0, 20)).box("red_d", (3.7, 4.6, 1), (.5, 2, 2), (0, 0, 13))
    f.part("tulow", t, (0, 4, 0))
    for s, name in ((1, "noga_p"), (-1, "noga_l")):
        g = Piece()
        rod(g, "gobl", (1.9 * s, 1, .4), (1.8 * s, 4.6, .2), 1.9)
        g.box("gobl", (2.1 * s, .8, -.5), (2.8, 1.5, 3.8), (0, -10 * s, 0))
        for i in (-1, 0, 1):
            g.box("gobl", ((2.4 + i * .95) * s, .65, -2.7 + abs(i) * .15), (.8, 1.1, 1.3), (0, -10 * s, 0))
        f.part(name, g, (1.8 * s, 4.4, .2), "tulow")
    neck = (0, 9.4, -.2)
    h = head("gobl", "i_gold", None, size=(9.6, 7.6, 8.4), eye=(2.4, 4.2), big=1.42, smile=1.3, nose=(1.5, 1.4, 1.5), ears=False, blush=True, mouth=None, lashes=None)
    h.box("gobl", (0, 7.9, .2), (7.6, 1.4, 6.8)).box("pinky", (3.9, 1.9, -4.15), (1.3, .8, .35), pair=True)
    h.box("h_black", (2.5, 7, -4.4), (2.7, .7, .7), (0, 0, -9), True)
    for x, lean in ((-.9, 14), (.1, -4), (1, -18)):         # three hairs
        h.box("h_black", (x * 1.2, 9.6, .2), (.6, 2.8, .6), (8, 0, lean))
    f.part("glowa", h.moved(neck), neck, "tulow")
    k = Piece()          # a grin with one tooth
    k.box("black", (0, 1.15, -4.3), (3.6, .9, .4)).box("black", (2, 1.55, -4.28), (1.1, .8, .4), (0, 0, 34), True).box("tooth", (.9, 1.35, -4.5), (.9, .8, .3)).box("lips", (0, .9, -4.4), (1.8, .4, .3))
    f.part("usmiech", k.moved(neck), neck, "glowa")
    o = Piece().box("black", (0, 1.05, -4.35), (2.1, 2.2, .4)).box("lips", (0, .45, -4.5), (1.3, .8, .3)).box("tooth", (.5, 1.85, -4.5), (.8, .6, .3))
    f.part("zdumienie", o.moved(neck), neck, "glowa")
    q = Piece().box("gobl_d", (2.4, 4.25, -4.6), (3.6, 3.4, .35), pair=True).box("h_black", (2.4, 2.7, -4.75), (3.4, .5, .3), pair=True)
    f.part("powieki", q.moved(neck), neck, "glowa")
    for s, name in ((1, "ucho_p"), (-1, "ucho_l")):
        r = Piece()
        r.horn(["gobl"], ((4 * s, 3.8, .6), (7.6 * s, 5.8, .8), (12.4 * s, 6.6, 2.4)), 4, .8, 6, flat=.45, side=(0, 0, 1))
        r.box("pinky", (7 * s, 5, -.1), (3.6, 1.4, .5), (0, -8 * s, 20 * s))
        if s < 0:
            r.round("goldy", (-10.4, 4.7, 1.6), 1, .5, (90, 0, 0))
        f.part(name, r.moved(neck), v(*neck) + (4.2 * s, 4, .6), "glowa")
        g = Piece()
        shoulder, elbow, hand = v(2.9 * s, 8.4, 0), v(4.3 * s, 5.8, -.3), v(4.5 * s, 3.4, -1.9)
        rod(g, "sand_d", shoulder, shoulder + (elbow - shoulder) * .55, 2.5)
        rod(g, "gobl", shoulder, elbow, 1.8).box("gobl", elbow, (1.8, 1.8, 1.8), (20, 0, 20))
        rod(g, "gobl", elbow, hand, 1.7)
        g.box("gobl", hand, (2.2, 1.6, 2.2), (28, 0, 0))
        for i in (-1, 0, 1):
            g.box("gobl", hand + (i * .8, -.9, -1.2), (.7, 1.6, .7), (34, 0, 0))
        f.part("reka_p" if s > 0 else "reka_l", g, shoulder, "tulow")
    # the crown of the Goblin King, much too big for him
    c, top = Piece(), v(*neck) + (0, 7.4, 0)
    c.box("ironly_d", top + (0, .6, 0), (10.2, 1.9, 9.2)).box("goldy", top + (0, 1.9, 0), (10.8, .9, 9.8))
    for x, high, lean in ((-4.5, 3, 16), (-2.3, 4.2, 5), (0, 5.8, 0), (2.3, 3.8, -5), (4.4, 3.4, -16)):
        c.box("goldy", top + (x, 2.2 + high / 2, -4.2), (1.5, high, 1.3), (0, 0, lean)).box("goldy", top + (x - math.sin(math.radians(lean)) * (high / 2 + .4), 2.6 + high, -4.2), (1, 1, 1), (0, 0, 45 + lean))
    for z in (-1.4, 1.4, 4):
        c.box("goldy", top + (4.8, 3.6 + (z == 1.4) * .6, z), (1.3, 2.8 + (z == 1.4) * 1.2, 1.3), pair=True)
    c.box("goldy", top + (0, 3.6, 4.2), (5, 2.4, 1.2)).box("ruby", top + (0, .9, -4.9), (2.3, 2.3, .8), (0, 0, 45), whole=True).box("aqua", top + (3.2, .8, -4.75), (1.2, 1.2, .5), (0, 0, 45), True, whole=True)
    f.part("korona", c, top, "glowa")
    g, fly = Piece(), v(0, 16, -9)          # a glow-worm to run after
    g.box("black", fly + (0, 0, -.9), (.8, .8, 1)).box("fire", fly, (1.1, 1.1, 1.4), whole=True).box("bright", fly + (0, -.1, .7), (.8, .8, .7), whole=True)
    g.box("glass_c", fly + (.9, .7, 0), (1.4, .2, 1), (0, 20, 30), True)
    f.part("swietlik", g, fly)

    def at(tick):
        return tick - PLAYS
    # He hops after his glow-worm
    end = at(BURSTS)
    f.move("tulow", (0, (0, -30, 0)), (6, (-6, -24, 0), (-2, -.8, 0)), (10, (8, -6, 0), (-1, 5, -1), "out"), (14, (0, 10, 0), (1, -.6, -1.4), "hit"), (17, (-7, 16, 0), (1.6, -.9, -1.6)), (21, (9, 24, 0), (2.6, 5.6, -2), "out"), (25, (0, 20, 0), (2.4, -.6, -2), "hit"), (29, (0, 14, 0), (2, 0, -1.8)),
           (at(98), (0, 8, 0), (1.4, 0, -1.2)), (at(105), (6, 0, 0), (0, 0, 0)), (at(LANDS), (7, 0, 0)), (at(LANDS) + 2, (-7, 0, 0), (0, -1.3, 0), "lin"), (at(LANDS) + 6, (0, 0, 0), "out"), (at(GROWS) - 2, (3, 0, 0)))
    f.move("glowa", (0, (12, 20, 0)), (6, (8, 24, 0)), (10, (22, 0, 0)), (15, (10, -20, 0)), (21, (24, -26, 4)), (25, (4, -10, 0)), (30, (12, 30, 6)), (at(96), (0, 16, 10)), (at(103), (4, -8, -4)), (at(109), (32, 0, 0), "out"), (at(LANDS), (24, 0, 0)), (at(LANDS) + 2, (-15, 0, 0), "lin"),
           (at(LANDS) + 5, (-8, 4, 5), "out"), (at(GROWS) - 5, (-10, -3, -4)), (at(GROWS) - 1, (8, 0, 0), "out"))
    ears = ((0, 12), (6, -6), (10, 26), (14, -4), (21, 26), (25, -4), (30, 8), (at(94), -26), (at(104), -34), (at(109), 4), (at(LANDS), 10), (at(LANDS) + 2, -34), (at(LANDS) + 7, -18), (at(GROWS) - 2, 18))
    for name, s in (("ucho_p", 1), ("ucho_l", -1)):
        f.move(name, *[(t, (0, 0, a * s)) for t, a in ears])
    for name, s in (("reka_p", 1), ("reka_l", -1)):
        f.move(name, (0, (20, 0, 16 * s)), (6, (-30, 0, 24 * s)), (10, (40, 0, 128 * s), "out"), (14, (30, 0, 60 * s)), (17, (-20, 0, 28 * s)), (21, (50, 0, 132 * s), "out"), (25, (40, 0, 60 * s)), (31, (14, 0, 16 * s)), (at(96), (10, 0, 8 * s)), (at(103), (34, -14 * s, 4 * s)), (at(111), (76, 0, 62 * s)), (at(LANDS) - 1, (84, 0, 74 * s)),
               (at(LANDS) + 2, (30, 0, 56 * s), "out"), (at(LANDS) + 5, (60, 0, 34 * s)), (at(LANDS) + 8, (112, 0, 14 * s)), (at(GROWS) - 3, (132, 0, 20 * s), "out"), (at(GROWS) - 1, (120, 0, 40 * s)), (at(GROWS) + 3, (40, 0, 48 * s)))
    for name, s in (("noga_p", 1), ("noga_l", -1)):
        f.move(name, (0, (0, 0, 0)), (6, (12, 0, 0)), (10, (-26 * s, 0, 0)), (14, (6 * s, 0, 0)), (17, (12, 0, 0)), (21, (28 * s, 0, 0)), (25, (0, 0, 0)), (at(98), (0, 0, 0)), (at(101), (12 * s, 0, 0)), (at(105), (0, 0, 0)), (at(LANDS) + 2, (16, 0, 0)), (at(LANDS) + 6, (0, 0, 0)), (at(GROWS), (0, 0, 0)))
    # What he grows into is too much for him: he shakes harder and harder
    wild = np.random.default_rng(7)
    for t in range(at(GROWS) + 1, end - 3, 2):
        k = .3 + .9 * (t - at(GROWS)) / (BURSTS - GROWS)
        r = [wild.uniform(-1, 1, 3) * k for _ in range(6)]
        f.move("tulow", (t, tuple(r[0] * (5, 7, 6) + (-4 * k, 0, 0)), (0, -.6 * k, 0), "lin")).move("glowa", (t, tuple(r[1] * (9, 14, 12) + (-10 * k, 0, 0)), "lin"))
        for name, s, q in (("reka_p", 1, r[2]), ("reka_l", -1, r[3])):
            f.move(name, (t, tuple(q * (18, 8, 14) + (40, 0, 46 * s)), "lin"))
        for name, s, q in (("ucho_p", 1, r[4]), ("ucho_l", -1, r[5])):
            f.move(name, (t, tuple(q * (10, 10, 18) + (0, 0, -8 * s)), "lin"))
    f.move("tulow", (end - 2, (14, 0, 0), "lin")).move("glowa", (end - 2, (30, 0, 0), "lin"))
    for name, s in (("reka_p", 1), ("reka_l", -1)):
        f.move(name, (end - 2, (60, 0, 100 * s), "lin"))

    # the crown: in the hands of the shadow, then on his head and over his eyes
    f.move("usmiech", (0, (0, 0, 0)), (at(97), (0, 0, 0)), (at(98), (0, 0, 0), (0, 0, 1.2), "lin"), (at(LANDS) + 8, (0, 0, 0), (0, 0, 1.2)), (at(LANDS) + 9, (0, 0, 0), "lin"), (at(GROWS) + 2, (0, 0, 0)), (at(GROWS) + 3, (0, 0, 0), (0, 0, 1.2), "lin"))
    f.move("zdumienie", (0, (0, 0, 0), (0, 0, 1.2)), (at(97), (0, 0, 0), (0, 0, 1.2)), (at(98), (0, 0, 0), "lin"), (at(LANDS) + 8, (0, 0, 0)), (at(LANDS) + 9, (0, 0, 0), (0, 0, 1.2), "lin"), (at(GROWS) + 2, (0, 0, 0), (0, 0, 1.2)), (at(GROWS) + 3, (0, 0, 0), "lin"))
    _blink(f, "powieki", 1, [16, at(LANDS) - 1, at(GROWS) - 3])
    _crown(f, at, top)
    path = [(at(PLAYS) + i * 2, v(9 * math.cos(i * .8), 15 + 5 * math.sin(i * 1.1) + i * .25, -6 - 5 * math.sin(i * .8))) for i in range(13)]
    path += [(28, v(12, 24, -10)), (34, v(26, 34, -14)), (42, v(60, 52, -20)), (48, v(90, 30, -10)), (54, v(96, -30, 0))]
    f.move("swietlik", *[(t, (0, math.degrees(math.atan2(-q[0], -q[2])), 0), tuple(q - fly), "lin") for t, q in path])
    return f


def _crown(f, at, top):
    """The way of the crown, told as seen from his head, which takes it along."""
    neck, joint = f.parts["glowa"][1], f.parts["korona"][1]

    def key(tick, spot, turn, how="lin"):
        m, pos = f.pose("glowa", at(tick))
        shift = m.T @ (spot - pos) - (joint - neck)
        f.move("korona", (at(tick), tuple(angles(m.T @ turn)), tuple(shift), how))
    scale = TALL / SMALL
    release = RISES + 36
    for t in list(range(PLAYS, RISES, 6)) + list(range(RISES, release, 3)) + [release]:      # figure to figure: both look the same way
        hold = (_shadow_hands(t) + (0, _risen(t), 0)) * scale + (0, 0, APART * 16 / SMALL)
        key(t, hold, kit.turned(0, 10 * math.sin(t * .2), 0))
    _, pos = f.pose("glowa", at(LANDS))
    start = _shadow_hands(release) * scale + (0, 0, APART * 16 / SMALL)
    for t in range(release + 1, LANDS + 1):
        q = (t - release) / (LANDS - release)
        m, pos = f.pose("glowa", at(t))
        rest = m @ (joint - neck) + pos
        key(t, start * (1 - q) + rest * q + (0, (start - rest)[1] * (q - q * q), 0), kit.turned(0, 0, 0) @ m if q == 1 else np.eye(3))
    f.move("korona", (at(LANDS) + 2, (-9, 0, 7), (0, -3.9, -.7), "lin"), (at(LANDS) + 8, (-9, 0, 7), (0, -3.9, -.7)), (at(GROWS) - 3, (3, 0, -5), (0, .7, .2), "out"), (at(GROWS), (0, 0, -3), (0, 0, 0)), (f.beat, (0, 0, -3), (0, 0, 0)))


FIGURES = {"legendy/wedrowiec": wedrowiec, "legendy/cien": cien, "legendy/goblinek": goblinek}
