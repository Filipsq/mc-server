"""The alchemist of the Colosseum (Fiq 2026-12-23: "nowy NPC-tka alchemika trzeba dać"): a lean old man in a violet coat and
a crooked hat who stands by the road from the gate, opposite the armourer, and brews what his shop sells. Sculpted with the
tools of the armour sets (legendy_armor_kit.py: measures are pixels, the figure looks towards -z, its right hand is at +x).

Head and arms move by themselves (Alchemist.java), so every part is drawn around the point it turns about, in the pose it
has at rest, and all of them are equally large: one pixel is one unit of the model, whatever its size.

    cialo     0,0,0 is the ground under him; drawn around BODY
    glowa     0,0,0 is the neck, NECK above the ground
    prawa     0,0,0 is the joint of the right arm, RIGHT on the figure: the arm with the long spoon
    lewa      the same on the other side, LEFT: the arm that holds the flask
    kolba_N   the same place: the flask, with the N-th potion in it
    kociol    0,0,0 is the ground: the kettle in front of him (KETTLE), over a small fire
    wywar_N   the same place: what is in the kettle, in the colour of the N-th potion of the shop
    polka     0,0,0 is the ground: the stand beside him with the four potions and the four talismans

Built together with the armour (legendy_armor.py), whose glowing pictures it shares:

    cd resourcepack && python3 -c "import generator, legendy_armor; legendy_armor.build(generator)"
"""

import math

import numpy as np

import legendy_armor as armor
import legendy_armor_kit as kit
from legendy_armor_kit import Piece, along

BODY, NECK = (0, 18, 0), (0, 26, -.6)
RIGHT, LEFT = (6, 23.6, 0), (-6, 23.6, 0)
KETTLE = (0, 0, -18)


def _brew(colors, n=16, size=16):
    """A thick liquid that turns over slowly, with bright spots where it boils."""
    a, b = kit._noise(size, size, 13, 4), kit._noise(size, size, 21, 8)
    out = []
    for f in range(n):
        v = np.roll(a, f * size // n, 1) * .55 + np.roll(np.roll(b, f * size // n, 0), -f * size // n, 1) * .6
        out.append(kit._palette(np.clip((v - .28) * 1.45, 0, .999), colors))
    return out


# The four potions in the order of the shop (Ware.java): strength, power, luck, wealth.
BREWS = ["brew_r", "brew_v", "brew_g", "brew_y"]
kit.MOVING.update({
    "brew_r": (_brew(("8c1220", "b81c2c", "dc2e36", "f64a44", "ff7a62", "ffb090")), 3),
    "brew_v": (_brew(("4a1c9c", "6a2ccc", "8a44ee", "aa66ff", "c890ff", "ecd0ff")), 3),
    "brew_g": (_brew(("0c7a3c", "16a04c", "26c85c", "48e876", "8affa0", "d8ffd0")), 3),
    "brew_y": (_brew(("b06a06", "d88c0c", "f4ae16", "ffca30", "ffe066", "fff6b8")), 3),
})
kit.GLOWING.update(BREWS)
kit.STILL.update({
    "coat": (kit._weave("5e3cae", "3a2278", "8c68e0", 6), .26),
    "coat_d": (kit._weave("422880", "2a1758", "6442b4", 6), .26),
    "tunic": (kit._weave("2c8a72", "1a5c4e", "58c4a4", 5), .24),
    "tunic_d": (kit._weave("1e6656", "124439", "3a947c", 5), .24),
    "skin_a": (kit._forged("e8b48c", "c88e68", "ffd4b0"), .20),
    "skin_ar": (kit._forged("e08a70", "c06a54", "ffb49a"), .20),
    "hair_a": (kit._weave("dfe3f0", "a4aac4", "ffffff", 4), .24),
    "hair_ad": (kit._weave("b4bad0", "8086a4", "dfe3f0", 4), .24),
    "glove": (kit._forged("7c4c2c", "56331d", "a8744a"), .24),
    "oak": (kit._forged("8a5c34", "5e3c20", "b88650"), .28),
    "oak_d": (kit._forged("5e3c22", "3e2614", "845a36"), .28),
    "pot": (kit._forged("4c5064", "303342", "7c829c"), .30),
    "pot_d": (kit._forged("363a4a", "222532", "565c74"), .28),
    "glass": (kit._forged("c8f0f4", "94ccd8", "ffffff"), .12),
    "cork": (kit._forged("c89a62", "9a7040", "e8c490"), .24),
})
kit.SOFT.update(("coat", "coat_d", "tunic", "tunic_d", "skin_a", "skin_ar", "hair_a", "hair_ad"))


def rod(p, mat, a, b, wide, deep=None, more=0.):
    """A box from a to b."""
    a, b = np.array(a, float), np.array(b, float)
    return p.box(mat, (a + b) / 2, (wide, float(np.linalg.norm(b - a)) + more, deep or wide), along(b - a))


def bottle(brew, r=1.8, h=3.2, tall=False):
    """A corked bottle that stands on 0,0,0."""
    p = Piece()
    if tall:
        p.round("glass", (0, .25, 0), r, .5).round(brew, (0, h / 2 + .4, 0), r * .94, h)
        p.round("glass", (0, h + .6, 0), r * .9, .8)
    else:
        p.round(brew, (0, h * .28, 0), r * .78, h * .5).round(brew, (0, h * .55, 0), r, h * .5).round("glass", (0, h * .86, 0), r * .8, h * .3)
    p.box("glass", (0, h + 1, 0), (r * .8, 2.4, r * .8)).box("glass", (0, h + 2.1, 0), (r * 1.15, .6, r * 1.15))
    return p.box("cork", (0, h + 2.9, 0), (r * .72, 1.4, r * .72))


def sleeve(p, elbow, hand):
    """An arm from its joint at 0,0,0: a full sleeve with a golden hem, a glove."""
    elbow, hand = np.array(elbow, float), np.array(hand, float)
    way = kit.unit(hand - elbow)
    p.round("coat", (0, -.1, 0), 3.4, 5, (0, 0, 0)).round("brass", (0, 2.2, 0), 3.5, .8).round("coat_d", (0, 2.9, 0), 2.7, .9)
    rod(p, "coat", (0, 0, 0), elbow, 4.6, 4.9, 2.4)
    rod(p, "coat", elbow - way * .6, elbow + (hand - elbow) * .5, 5, 5, 1)
    m = along(-way)
    p.flare("coat", elbow + (hand - elbow) * .36, (5, 5), (7.4, 7.4), 3.9, .8, lining="coat_d", hem=("brass", 1), turn=m)
    rod(p, "tunic", elbow + (hand - elbow) * .5, hand - way * 1.6, 3.4)
    rod(p, "brass", hand - way * 2.6, hand - way * 1.8, 4.1)
    return m


def glove(p, hand, m, thumb=1):
    """A closed hand around something that runs along the y of `m`."""
    hand = np.array(hand, float)
    p.box("glove", hand, (3.6, 3.4, 3.4), m)
    for y in (-1.25, -.05, 1.15):
        p.box("glove", hand + m @ (0, y, -1.9), (3.4, 1, 1.2), m)
    return p.box("glove", hand + m @ (1.7 * thumb, 1.2, -.6), (1.3, 2.4, 2), m)


SPOON = np.array((-5.4, -16.4, -18.2))          # where the spoon ends, seen from the joint of the right arm


def prawa():
    """The right arm stirs: the spoon stands in the kettle."""
    p, elbow, hand = Piece(), (2.6, -6.4, -1.6), np.array((-1.8, -7.6, -9.4))
    sleeve(p, elbow, hand)
    way = kit.unit(hand - SPOON)
    glove(p, hand, along(way), 1)
    rod(p, "oak", SPOON, hand + way * 6, 1.2)
    p.round("brass", hand + way * 6.3, 1.1, 1.2, along(way)).round("oak_d", SPOON + way * .6, 1.9, 1.8, along(way))
    return p


def lewa():
    """The left arm holds a flask up to the light."""
    p = Piece()
    sleeve(p, (-3.6, -5.4, -2.2), HAND)
    return glove(p, HAND, np.eye(3), -1)


HAND = np.array((-4.2, -1.2, -9.2))             # of the left arm


def kolba(brew):
    """The flask in the hand of the left arm. Its liquid is the potion that goes into the kettle next."""
    p = Piece()
    p.round("glass", (0, 0, 0), 1.6, .8).round(brew, (0, .9, 0), 2.7, 1.2).round(brew, (0, 2.3, 0), 3.5, 2).round("glass", (0, 4, 0), 3.2, 1.5)
    p.round("glass", (0, 5.1, 0), 2.4, .9).box("glass", (0, 6.3, 0), (1.7, 2.2, 1.7)).round("glass", (0, 7.4, 0), 1.35, .7)
    p.box("bright", (2.1, 3.3, -2.5), (.8, 1.8, .5), (0, -40, 0), whole=True)
    return p.moved(HAND + (0, 2.1, -.2))


def glowa():
    p = Piece()
    p.box("skin_a", (0, 1, .4), (3.6, 4, 3.6))
    p.box("skin_a", (0, 5, 0), (7.2, 7, 7)).box("skin_a", (0, 1.9, -.5), (5.2, 2, 5.4))
    # a long nose, cheeks, ears
    p.box("skin_a", (0, 4.9, -4.1), (1.4, 2.6, 1.6)).box("skin_a", (0, 3.8, -5), (1.7, 1.8, 2.8), (20, 0, 0)).box("skin_ar", (0, 3.2, -6.3), (1.9, 1.7, 1.5), (20, 0, 0))
    p.box("skin_ar", (2.4, 3.5, -3.3), (1.8, 1.3, .8), pair=True).box("skin_a", (3.9, 4.8, .3), (1.1, 2.6, 1.9), (0, 0, -8), True)
    # round glasses that shine green; bushy brows over them
    for s in (-1, 1):
        lens = (90, 0, 0)
        p.round("brass", (2.05 * s, 5.9, -4), 2.15, .9, lens).round("brew_g", (2.05 * s, 5.9, -4.5), 1.6, .5, lens)
        p.box("bright", (2.05 * s + .6, 6.6, -4.85), (.8, .8, .2), whole=True)
        p.box("brass", (3.8 * s, 6.1, -1.6), (.6, .7, 4.6))
        p.horn(["hair_a"], ((.8 * s, 8, -4.7), (2.6 * s, 8.9, -5), (5 * s, 8.6, -4.2)), 1.5, .7, 4, flat=.8)
    p.box("brass", (0, 6.2, -4.6), (1, .7, .8))
    # the moustache hangs down and curls up again, a thin beard between
    for s in (-1, 1):
        p.horn(["hair_a", "hair_a", "hair_ad"], ((.5 * s, 2.5, -5), (3.4 * s, 2.9, -6.2), (5.4 * s, -.6, -6), (7.4 * s, -2, -5.4), (7.2 * s, .6, -5.2)), 1.9, .8, 9)
    p.horn(["hair_ad", "hair_a", "hair_a"], ((0, 1.6, -3.8), (0, -1.6, -5.4), (.2, -5, -5.4), (1, -7.4, -6.6)), 3.4, 1, 7, rings={4: "brass"})
    p.box("hair_ad", (1.9, .7, -3.4), (2.2, 2.6, 1.6), (0, 0, 14), True)
    # white hair stands out under the hat on both sides and behind
    p.tufts("hair_a", [(3.9, y, z) for y, z in ((7.2, 2.6), (5.2, 3), (3.2, 2.8), (7.4, .2), (6.6, -1.8))], (2.2, 2.6, 2.6), 3, True)
    p.tufts("hair_a", [(x, y, 3.9) for x in (-2.6, 0, 2.6) for y in (6.6, 4.2, 2)], (3, 3, 2), 6)
    p.tufts("hair_ad", [(4.9, 6.2, 1.6), (5.1, 4.4, 2.6), (4.8, 7.4, 3)], (2.4, 1.6, 1.8), 8, True)
    p.extend(hat())
    return p


def hat():
    """Wide brim, a tall cone that has given way, a golden band with a buckle, a vial and a feather."""
    p = Piece()
    p.round("coat_d", (0, 0, 0), 8.6, .9).round("coat", (0, .55, 0), 7.9, .5)
    for i in range(8):                                                  # the brim bends down here and there
        a = math.radians(45 * i + 22.5)
        p.box("coat", (8.5 * math.sin(a), -.5 - .5 * (i % 3), -8.5 * math.cos(a)), (5.6, .8, 2.4),
              kit._axis("y", -math.degrees(a)) @ kit._axis("x", -24 - 8 * (i % 3)))
    p.horn(["coat", "coat", "coat", "coat_d"], ((0, .2, 0), (0, 8, -.4), (.4, 12.5, 1), (4.6, 14.4, 5.4), (8.4, 11, 7.6)), 10, 1.8, 10, ribs=True)
    p.round("brass", (0, 1.5, 0), 5.8, .7).round("tunic", (0, 2.6, 0), 5.7, 1.8).round("brass", (0, 3.7, 0), 5.6, .6)
    p.box("brass", (0, 2.6, -5.7), (3.4, 3.4, .9)).box("tunic_d", (0, 2.6, -6), (1.8, 1.8, .6)).box("brass", (.4, 2.6, -6.3), (1.8, .6, .4))
    p.extend(bottle("brew_r", 1.05, 2, True).moved((-4.5, 2, -3.8), kit._axis("z", 12)))
    p.horn(["feather", "feather", "brew_v"], ((4.8, 2.6, -2.4), (6.6, 7, -2), (8.6, 10, -.4), (11, 10.6, 1.6)), 1.7, .9, 7, flat=.4, side=(1, 0, 1))
    # a star and a moon of gold on the cone
    p.box("brass", (-2, 6.6, -4.2), (1.7, 1.7, .5), (12, 18, 45)).box("brass", (-2, 6.6, -4.25), (1.6, 1.6, .5), (12, 18, 0))
    p.box("brass", (2.1, 9, -3.5), (1.1, 1.1, .5), (12, -18, 45))
    return p.moved((0, 9.3, .4), kit._axis("z", -5) @ kit._axis("x", -7))


def cialo():
    p = Piece()
    # shoes with curled toes under the hem
    p.box("glove", (2.9, .9, -4.6), (3.6, 1.8, 6), (0, -8, 0), True).horn(["glove"], ((3.3, 1, -7.2), (3.6, .9, -9.4), (3.7, 2.8, -9.8)), 2.4, 1, 4, True)
    p.box("brass", (3, 1.9, -5.4), (3.8, .7, 1.4), (0, -8, 0), True)
    # the tunic, and over it a coat that is open in front
    p.flare("tunic", (0, 15.4, 0), (8, 6.4), (12, 11), 14.6, 1, hem=("tunic_d", 1.4), folds=3)
    p.box("tunic_d", (0, 8, 0), (8.6, 14, 7.4))
    p.flare("coat", (0, 15.8, .4), (9.8, 7.6), (16.4, 14.6), 14.6, 1, lining="coat_d", hem=("brass", .9), sides="sew", folds=4)
    for s in (-1, 1):
        rod(p, "coat", (3.9 * s, 15.6, -3.9), (6.2 * s, 1.4, -7), 3.4, 1)
        rod(p, "brass", (2.3 * s, 15.6, -4.15), (4.4 * s, 1.2, -7.45), .8, 1)
    # trunk
    p.box("coat", (0, 19.6, 0), (10.4, 9, 6.6)).box("tunic", (0, 19.4, -3.2), (4.4, 9.2, 1.2)).box("coat_d", (0, 19.6, 3.6), (7, 8.4, .8))
    p.box("coat", (3.7, 19.6, -3.4), (3.2, 8.8, 1.1), (0, 4, 0), True).box("brass", (2.1, 19.6, -3.7), (.7, 8.9, 1), pair=True)
    for y in (22, 19.8, 17.6):
        p.box("brass", (0, y, -3.95), (1.1, 1.1, .5), (0, 0, 45))
    p.box("coat_d", (0, 23.9, .2), (9, 1.6, 6.8))
    # a high collar, open at the chin
    p.flare("coat", (0, 28.4, .6), (10.4, 9), (7, 6), 4.4, .8, lining="tunic", sides="sew")
    p.box("brass", (0, 28.5, 5.1), (10.8, .7, .9)).box("brass", (5.2, 28.5, .6), (.9, .7, 9.4), pair=True)
    p.box("coat", (3.6, 26, -3.1), (2.8, 4.2, .9), (-14, -28, 0), True)
    # belt with a buckle and what he needs at hand
    p.box("glove", (0, 15.2, .1), (11, 2, 8)).box("brass", (0, 15.2, -4.1), (3.2, 2.8, .9)).box("brew_g", (0, 15.2, -4.5), (1.5, 1.4, .5), (0, 0, 45), whole=True)
    for x, brew, turn in ((-5.6, "brew_r", 8), (-3.4, "brew_y", 2), (3.6, "brew_v", -3)):
        p.box("glove", (x, 13.6, -5), (.8, 2.2, .7)).extend(bottle(brew, 1.35, 2.6).moved((x, 8.9, -5.7), kit._axis("z", turn)))
    p.box("glove", (6.3, 12.4, -2.6), (3.2, 4.4, 4), (0, 0, 6)).box("oak_d", (6.5, 13.8, -2.6), (3.5, 1.9, 4.3), (0, 0, 6)).box("brass", (6.8, 12.8, -4.8), (1, 1.2, .5), (0, 0, 6))
    # a strap with small tubes across the breast, a rolled recipe on the back
    rod(p, "glove", (4.6, 24, -3.9), (-4.9, 16.2, -4.2), 1.7, .7)
    for t, brew in ((.24, "brew_y"), (.44, "brew_g"), (.64, "brew_r"), (.84, "brew_v")):
        at = np.array((4.6, 24, -4.6)) * (1 - t) + np.array((-4.9, 16.2, -4.9)) * t
        p.box(brew, at + (0, -.3, 0), (1, 1.9, 1)).box("glass", at + (0, .9, 0), (1.1, .6, 1.1)).box("cork", at + (0, 1.5, 0), (.8, .8, .8))
    rod(p, "petal", (-4.6, 14.6, 5.4), (4.2, 22.4, 5.4), 2.8)
    rod(p, "tunic", (-.9, 17.9, 5.4), (.5, 19.1, 5.4), 3.1)
    return p


def kociol():
    """A round iron kettle on three legs, logs burning under it."""
    p = Piece()
    for i in range(4):
        a = 45 + 90 * i
        rod(p, "oak_d", kit._axis("y", a) @ (0, .8, -7.4), kit._axis("y", a) @ (0, 1.7, -.6), 1.7)
        p.box("ember", tuple(kit._axis("y", a) @ (0, 1.7, -1.8)), (1.9, 1.5, 2.4), kit._axis("y", a), whole=True)
    for i in range(5):
        a, k = 72 * i + 10, (i * 37 % 10) / 10
        x, _, z = kit._axis("y", a) @ (0, 0, -2.6)
        p.horn(["lava", "ember"], ((x, 1.4, z), (x * 1.5, 3 + k, z * 1.5), (x * 1.2, 4.6 + 1.4 * k, z * 1.2)), 1.9, .7, 3)
    for i in range(3):
        a = kit._axis("y", 60 + 120 * i)
        rod(p, "pot_d", a @ (0, 6, -6), a @ (0, 0, -8.2), 1.7)
    p.round("pot_d", (0, 4.2, 0), 5.6, 1.6).round("pot", (0, 5.6, 0), 7, 2).round("pot", (0, 7.9, 0), 7.8, 3.4)
    p.extend(ring("pot", 10.3, 7.3, 1.6, 2.2)).extend(ring("pot_d", 11.6, 7.9, 1.9, 1.3)).extend(ring("brass", 8, 7.95, .9, .9))
    for s in (-1, 1):
        rod(p, "pot_d", (7.4 * s, 10.4, 0), (10 * s, 10.4, 0), 1.4)
        p.box("brass", (10.2 * s, 9, 0), (1, 3.6, 3.4)).box("pot_d", (10.2 * s, 9.2, 0), (1.2, 1.6, 1.4))
    # a skull rune on the front
    p.box("brew_g", (0, 7.9, -7.9), (2.2, 2.2, .5), (0, 0, 45), whole=True).box("brass", (0, 7.9, -7.75), (3.2, 3.2, .4), (0, 0, 45))
    return p


def ring(mat, y, r, thick, high):
    """A ring of eight straight pieces around 0,0."""
    p = Piece()
    wide = 2 * r * math.tan(math.pi / 8) + thick * .42
    for i in range(8):
        a = kit._axis("y", 45 * i)
        p.box(mat, tuple(a @ (0, y, -r)), (wide, high - .02 * (i % 2), thick), a, soft=True)
    return p


def wywar(brew):
    """The liquid with a few bubbles, a hand's breadth under the rim."""
    p = Piece()
    p.round(brew, (0, 10.4, 0), 7, .8)
    for x, z, r in ((-3.4, -2.6, 1.5), (3.8, -1, 1.1), (-1, 3.8, 1.3), (2.4, 3.6, .8), (-4.6, 1.6, .8), (.6, -4.6, .9)):
        p.box(brew, (x, 10.7, z), (r, r, r), kit.CORNER, whole=True)
    p.box("bright", (-3.7, 11.5, -2.9), (.5, .4, .5), whole=True)
    return p


def talisman(brew):
    """A medal of gold with a stone, on a cord; it hangs from 0,0,0."""
    p, lie = Piece(), (90, 0, 0)
    p.box("glove", (-.9, -1.3, 0), (.5, 3, .5), (0, 0, 22)).box("glove", (.9, -1.3, 0), (.5, 3, .5), (0, 0, -22))
    p.box("brass", (0, -2.8, 0), (1.2, 1, .9))
    p.round("brass", (0, -5.1, 0), 2.4, .9, lie).round("coat_d", (0, -5.1, -.2), 1.8, .8, lie)
    return p.box(brew, (0, -5.1, -.6), (1.7, 1.7, .9), (0, 0, 45), whole=True)


def polka():
    """The stand with his wares: the four potions on the board, the four talismans on hooks under it, a small roof."""
    p = Piece()
    for s in (-1, 1):
        p.box("oak_d", (11 * s, 11.5, 1.4), (1.8, 23, 1.8)).box("oak_d", (11 * s, .8, 0), (2.4, 1.6, 8))
        p.box("oak", (11 * s, 16.5, -1.4), (1.2, 1.2, 5), (-38, 0, 0))
        p.box("brass", (11 * s, 23.2, 1.4), (2.3, .8, 2.3))
    p.box("oak", (0, 13.6, -.8), (24, 1.4, 6.6)).box("brass", (0, 13.6, -4.2), (24.3, .8, .5))
    p.box("oak_d", (0, 18.2, 2), (21, 7.8, .8)).box("oak", (0, 12.1, .6), (20.6, 1.4, 1))
    for x in (-7, 0, 7):
        p.box("oak", (x, 18.2, 1.5), (.9, 7.8, .5))
    # the roof: cloth in two colours, with a wavy edge
    for i in range(8):
        mat, x = ("coat", "tunic")[i % 2], -10.5 + 3 * i
        p.box(mat, (x, 25, -1.6), (3, .8, 9.6), (-20, 0, 0)).box(mat, (x, 22.3, -6.05), (3, 2.4, .7)).box("brass", (x, 21, -6.05), (2.2, .6, .8))
    p.box("oak_d", (0, 26.7, 2.6), (24.4, 1, 1)).box("brass", (0, 26.7, 3.2), (3, 2, .6))
    for i, brew in enumerate(BREWS):
        x = 7.8 - 5.2 * i           # from the left for whoever stands before it, as in the shop
        p.extend(bottle(brew, 2, 3.4, tall=i % 2 == 1).moved((x, 14.3, -1.8)))
        p.box("brass", (x, 12.6, -2.6), (.7, 1.4, .7)).extend(talisman(brew).moved((x, 12.2, -2.6)))
    # on the ground: a heap of books and a mushroom
    p.box("coat_d", (-6, 1, -.6), (6.6, 2, 5), (0, 14, 0)).box("petal", (-6, 1, -.75), (6.2, 1.3, 5), (0, 14, 0))
    p.box("tunic", (-5.7, 2.8, -.4), (5.6, 1.6, 4.4), (0, -10, 0)).box("petal", (-5.7, 2.8, -.55), (5.2, 1, 4.4), (0, -10, 0))
    p.box("stalk", (6, 1.6, -1), (1.6, 3.2, 1.6)).round("cap_r", (6, 3.6, -1), 3, 1.3).round("cap_r", (6, 4.6, -1), 2, 1)
    p.box("snow", (7, 5, -2), (1, .8, 1)).box("snow", (4.7, 4.3, -2.6), (1, .7, 1)).box("snow", (7.4, 4.3, .8), (1, .7, 1))
    return p


SHELF = (0, 13, 0)
PARTS = {"cialo": (cialo, BODY), "glowa": (glowa, (0, 8, 0)), "prawa": (prawa, (0, 0, 0)), "lewa": (lewa, (0, 0, 0)),
         "kociol": (kociol, (0, 8, 0)), "polka": (polka, SHELF),
         **{"wywar_%d" % i: (lambda brew=brew: wywar(brew), (0, 8, 0)) for i, brew in enumerate(BREWS)},
         **{"kolba_%d" % i: (lambda brew=brew: kolba(brew), (0, 0, 0)) for i, brew in enumerate(BREWS)}}

FOLDER = "item/legendy/alchemik/"


def build(g):
    """The models and items legendy/alchemik/<part>. Returns the names of the glowing pictures they use."""
    used = set()
    for name, (make, pivot) in PARTS.items():
        piece = make()
        quads, picture = kit.bake(piece, wide=64 if name[-1].isdigit() else 256)
        used |= {q[3] for q in quads if q[3]}
        ref = FOLDER + name
        g.save(picture, "textures", *(ref + ".png").split("/"))
        g.write_json(armor.model(name, piece, quads, "mchosting:" + ref, at=(np.array(pivot, float), 1)),
                     "models", *(ref + ".json").split("/"), compact=True)
        g.write_json({"model": armor.plain(ref)}, "items", *(ref[5:] + ".json").split("/"))
    return used
