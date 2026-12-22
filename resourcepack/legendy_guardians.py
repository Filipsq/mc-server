"""The four champions on the bastions of the Colosseum, each about 25 blocks tall, with bones (see legendy_rigs.py):
the Stone Colossus, the Troll King, the Ice Titan and the Lord of Magma.

One unit is half a block here (scale 8). Hands are solved like feet (GuardianIdle.java says where they are), so a
planted sword stays where it stands while the chest breathes above it. The bone "heart" has a second model,
"heart_hot": swapping the two makes the energy pulse.
"""
import math

import legendy_rigs
from legendy_rigs import Rig

SCALE = 8


def skeleton(k, shoulder=12.5, chest=(0, 5, 0), neck=(0, 13.5, 1), stance=5.8):
    """Two legs, a chest, a head with a jaw, two arms and a cape of two links."""
    k.bone("hips", None, 0, 19, 0)
    k.bone("chest", "hips", *chest)
    k.bone("head", "chest", *neck)
    k.bone("jaw", "head", 0, 1.6, 2)
    k.bone("heart", "chest", 0, 5.6, 7)
    k.pair("upper", "chest", shoulder, 10, 0)
    k.pair("lower", "upper", 0, -9.5, 0)
    k.pair("paw", "lower", 0, -9, 0)
    k.pair("thigh", "hips", stance, -1, 0)
    k.pair("shin", "thigh", 0, -7.6, 0)
    k.pair("foot", "shin", 0, -7.2, 0)
    k.bone("cape", "chest", 0, 11, -7.4)
    k.bone("cape2", "cape", 0, -12.6, 0)
    k.bone("apron", "hips", 0, -1, 6)


def strand(k, bone, mat, x, y, z, length, w=1.4, d=.8):
    """Moss, icicles or fur that hang down and get thinner."""
    for i in range(3):
        s = 1 - i * .28
        k.b(bone, mat, x - w * s / 2, y - (i + 1) * length / 3, z - d / 2 + i * .03, w * s, length / 3, d)


def spike(k, bone, mat, tip, x, y, z, h, w, r=None):
    """A crystal or a horn: a shaft with a thinner point, leaning as a whole."""
    o = (r[0], r[1], (x, y, z)) if r else None
    k.b(bone, mat, x - w / 2, y, z - w / 2, w, h * .6, w, o)
    k.b(bone, mat, x - w * .36, y + h * .6, z - w * .36, w * .72, h * .25, w * .72, o)
    k.b(bone, tip, x - w * .2, y + h * .85, z - w * .2, w * .4, h * .15, w * .4, o)


def fist(k, bone, palm, finger):
    """A hand closed around a handle, which runs along the z axis 3.2 units below the wrist."""
    s = 1 if bone.endswith("_r") else -1
    k.b(bone, palm, -2.9, -5, -3, 5.8, 5.6, 6)
    for i in range(4):
        z = -3.2 + i * 1.62
        k.b(bone, finger, -3.2, -6.4, z, 6.4, 2.6, 1.46)
        k.b(bone, finger, s * 2.4 - 1.1, -5.6, z, 2.2, 3.4, 1.46)
    k.b(bone, finger, -s * 2.7 - 1.1, -4.8, .6, 2.2, 4.4, 2)


def flames(k, bone, tongues):
    """Tongues of fire that stand on the joint, so the plugin can make them grow."""
    for x, z, h in tongues:
        k.b(bone, "fire", x - 1.1, -.4, z - 1.1, 2.2, h, 2.2)
        k.b(bone, "eye", x - .55, h - .6, z - .55, 1.1, 1.6, 1.1)


def kolos(hot):
    """The Stone Colossus: a knight carved out of the rock of the arena, both hands on his sword. A blossoming tree and
    a nest grow on his left shoulder, and rune stones circle over his head."""
    k = Rig(SCALE)
    b, m, p = k.b, k.m, k.p
    skeleton(k)
    k.bone("weapon", None, 0, 0, 0)
    k.bones["heart"] = ("chest", (0, 7.4, 7))
    k.bone("orbit", "head", 0, 14, 0)
    k.bone("bird", "chest", 17, 20.6, 3)
    ray, glow = "foxfire", "bright" if hot else "foxfire"

    b("heart", "gold", -4, -4, -.6, 8, 8, 1, ("z", 45))
    b("heart", "gold", -4, -4, -.5, 8, 8, 1)
    b("heart", glow, -2.4, -2.4, .3, 4.8, 4.8, 1.1, ("z", 45))
    for x, y, h, a in ((4.6, -5, 6, 22.5), (6, .6, 5, -22.5), (7.4, -2, 3, 45)):
        m("heart", ray, x, y, -.3, .8, h, .7, ("z", a))
    b("heart", ray, -.4, -9, -.2, .8, 4, .8)

    b("hips", "marble_d", -9, -4, -5.4, 18, 7, 11)
    b("hips", "gold", -9.5, 1, -6, 19, 1.8, 12)
    b("hips", "marble", -2.6, -.4, 5.4, 5.2, 4.4, 1.4)
    m("hips", "marble", 6.2, -6, -5, 4, 6, 10, ("z", 22.5))
    m("hips", "marble_d", 7.4, -9.4, -4.4, 3.6, 4.4, 8.8, ("z", 22.5))
    b("chest", "marble_d", -8.6, -3, -5.6, 17.2, 7, 11.2)
    b("chest", "marble", -11, 1.6, -6.6, 22, 11, 13)
    m("chest", "marble", 1, 3, 6, 8.6, 7.6, 1.6)
    m("chest", "marble_d", 2, -1.6, 5.2, 6, 4, 1.3)
    b("chest", "marble_d", -7.4, 11.4, -5.6, 14.8, 2.6, 11.2)
    b("chest", "gold", -7.8, 12.2, -6, 15.6, .9, 12)
    # his right shoulder is cut stone, the left one a boulder with a garden
    b("chest", "marble", -21, 6.6, -6.4, 10.6, 8, 12.8)
    b("chest", "marble_d", -21.8, 12.6, -7, 12, 2.2, 14)
    b("chest", "gold", -22, 6, -6.8, 11.8, 1.2, 13.6)
    b("chest", "marble_d", -18.4, 14.6, -3.4, 5.4, 3, 6.8)
    b("chest", "foxfire", -22.1, 9, -.6, .5, 2.6, 2.6, ("x", 45))
    b("chest", "marble", 10.4, 5.4, -7.4, 12.4, 11.4, 14.8)
    b("chest", "marble_d", 12, 4, -6, 11.6, 4, 12)
    b("chest", "marble_d", 12, 15.6, -6, 9.6, 2.4, 12)
    b("chest", "moss", 10, 16.6, -7, 9, 1.6, 9.4)
    b("chest", "moss", 11.4, 17.6, -5, 9.4, 1.2, 10.4)
    b("chest", "moss", -10, 12.8, -6.2, 7, 1.3, 6)
    for x, y, z, l in ((13, 16.6, 7.6, 7), (16.4, 16, 7.8, 4.6), (22.9, 15, 3, 8), (22.9, 14.4, -2.6, 5.6), (-8.4, 13, 6.5, 5.4),
                       (-5.6, 13, 6.6, 3.4), (8.6, 2.4, 6.6, 5)):
        strand(k, "chest", "moss", x, y, z, l)
    b("chest", "bark", 13.4, 17.6, -5, 1.8, 6.4, 1.8)
    for x, y, z, w in ((11, 21, -8, 7), (12.6, 20, -4, 5.4), (9.8, 20.4, -6, 4)):
        b("chest", "coral", x, y, z, w, 2.4 if w > 6 else 3, w)
    b("chest", "pearl", 14.6, 22.6, -1.2, 1.2, 1.2, 1.2)
    b("chest", "pearl", 17.2, 21.6, -6.4, 1.2, 1.2, 1.2)

    # the nest and its bird, which looks around on its own
    b("bird", "straw", -3, -2.2, -3, 6, 1.6, 6)
    b("bird", "straw", -3.6, -1.6, -2.4, 7.2, 1, 4.8)
    b("bird", "silk", -1.4, -.8, -2, 2.8, 2.6, 4)
    b("bird", "silk", -1.1, 1.2, .4, 2.2, 2, 2.2)
    b("bird", "beak", -.4, 1.6, 2.4, .8, .7, 1.2)
    m("bird", "black", .85, 2, 1.4, .4, .6, .6)
    b("bird", "silk", -.8, .4, -4, 1.6, .8, 2.4)

    # head: a helmet with a T of darkness and a broken crest
    b("head", "marble", -4.6, -.4, -4.4, 9.2, 9.8, 9)
    b("head", "marble_d", -5.2, 6.4, -5, 10.4, 2, 10.2)
    b("head", "black", -3.4, 3.6, 4.3, 6.8, 2.4, .8)
    b("head", "black", -.9, .4, 4.3, 1.8, 4, .8)
    m("head", "foxfire", 1, 4.2, 4.7, 2, 1.2, .7)
    m("head", "marble", 1, -1, 4, 3.4, 4.4, 1.7)
    b("head", "gold", -5.4, 6, -5.2, 10.8, .9, 10.6)
    b("head", "marble_d", -1.2, 8.4, -6, 2.4, 4, 10)
    b("head", "marble_d", -1.1, 11.6, -5, 2.2, 1.8, 4.6)
    b("head", "moss", -4.8, 9.2, -4.6, 3.4, .9, 6)
    m("head", "marble_d", 4.4, 2, -2, 1.4, 4, 4)
    b("jaw", "marble_d", -2.6, -2.4, 0, 5.2, 1.4, 3)

    for i in range(4):
        a = i * math.pi / 2
        x, z = 9.4 * math.sin(a), 9.4 * math.cos(a)
        b("orbit", "marble_d", x - 1.4, -1.8, z - 1.4, 2.8, 3.8, 2.8, ("y", 45))
        b("orbit", "foxfire", x - .8, -.8, z - 1.7, 1.6, 1.6, 3.4, ("y", 45))

    p("upper", "marble_d", -3.2, -9.4, -3.2, 6.4, 11, 6.4)
    p("upper", "marble", -3.7, -5.4, -3.7, 7.4, 3, 7.4)
    p("lower", "marble", -3.8, -8.4, -3.8, 7.6, 8.8, 7.6)
    p("lower", "gold", -4.1, -7.6, -4.1, 8.2, 1.2, 8.2)
    p("lower", "marble_d", -2, -1, -5.4, 4, 3.6, 3)
    p("lower", "foxfire", 3.5, -5.4, -1, .5, 3.4, 2)
    fist(k, "paw_r", "lapis_d", "lapis")
    fist(k, "paw_l", "lapis_d", "lapis")

    p("thigh", "marble_d", -4, -7.4, -4, 8, 8.4, 8)
    p("thigh", "marble", -4.5, -6, -1, 9, 5.6, 5.6)
    p("shin", "marble_d", -3.7, -7, -3.7, 7.4, 8, 7.4)
    p("shin", "marble", -4.2, -1.6, -1.6, 8.4, 4, 6.6)
    p("shin", "gold", -4.1, -5.6, -4.1, 8.2, 1.1, 8.2)
    p("foot", "marble", -5, -4.2, -5, 10, 4.6, 12.4)
    p("foot", "marble_d", -4.4, -.2, -4, 8.8, 1.4, 7.4)
    p("foot", "moss", -5.1, -.2, 3.4, 5, 1, 4.2)

    b("apron", "lapis", -4, -9, -.2, 8, 9.6, 1)
    b("apron", "gold", -4.3, -10, -.3, 8.6, 1.4, 1.2)
    b("apron", "gold", -1.4, -6, .5, 2.8, 2.8, .7, ("z", 45))
    b("cape", "lapis", -9, -13, -1, 18, 14, 1.4)
    b("cape", "gold", -8, -.4, -1.3, 16, 1.4, 2)
    m("cape", "moss", 5, -7, -1.3, 3, 7, .5)
    for x, w, h in ((-9, 5.4, 9), (-3.6, 4.6, 12), (1, 4.2, 7.4), (5.2, 3.8, 11)):
        b("cape2", "lapis_d", x, -h, -.95, w, h + .6, 1.3)
        b("cape2", "gold", x, -h - .1, -1.1, w, 1, 1.6)

    # the sword: its point stands on the bastion
    b("weapon", "leather", -1.2, -1.8, -1.2, 2.4, 11.4, 2.4)
    b("weapon", "gold", -1.7, 9.2, -1.7, 3.4, 2, 3.4)
    b("weapon", "foxfire", -.8, 9.6, -2, 1.6, 1.2, 4)
    b("weapon", "gold", -7.6, -4, -1.8, 15.2, 2.4, 3.6)
    m("weapon", "gold", 6.6, -5, -1.5, 2, 4.4, 3)
    b("weapon", "marble", -3.2, -18, -.9, 6.4, 14.4, 1.8)
    b("weapon", "marble_d", -.9, -17.4, -1.3, 1.8, 13.6, 2.6)
    b("weapon", "marble", -2.1, -20, -.85, 4.2, 2.2, 1.7)
    for y in (-7, -10.6, -14.2):
        b("weapon", "foxfire", -.6, y, -1.5, 1.2, 1.8, 3)
    strand(k, "weapon", "moss", 2.4, -4.4, 1.2, 6)
    return k


def troll(hot):
    """The Troll King: bent and broad, a club of a whole tree, a war banner on his back, a fire bowl on one shoulder
    and a raven on the other."""
    k = Rig(8.4)
    b, m, p = k.b, k.m, k.p
    skeleton(k, 13, (0, 4, 1), (0, 9.4, 7))
    k.bone("weapon", None, 0, 0, 0)
    k.bone("pole", "chest", 5, 6, -8)
    k.bone("blaze", "chest", 15.4, 17.8, 0)
    k.bone("flag", "pole", 0, 20.6, 0)
    k.bone("raven", "chest", -15.4, 16.6, 0)
    ray, glow = "spore", "bright" if hot else "spore"

    b("heart", "leather", -7, 1.8, -1, 14, 1, 1.4)
    b("heart", "bone", -2.4, -3.4, -.6, 4.8, 5.4, 1.6)
    b("heart", glow, -1.1, -2.4, .7, 2.2, 3.4, .7)
    m("heart", ray, 1, -.2, .7, 1, 1, .7)
    for x, y in ((4, .4), (6.4, 1.2)):
        m("heart", "bone", x, y - 2, -.4, 1.4, 3, 1.2)

    b("hips", "skin", -9, -3, -6, 18, 7, 12.6)
    b("hips", "leather", -9.6, .6, -6.6, 19.2, 2.6, 14)
    b("hips", "iron", -3, -.4, 6.8, 6, 4.4, 1.6)
    b("hips", "gold", -1.8, .8, 8, 3.6, 2, .8)
    for i in range(6):
        b("hips", ("fur", "fur_l")[i % 2], -9.6 + i * 3.25, -7 - (i * 2) % 3, 5.8 - abs(i - 2.5) * .3, 3, 8, 1.4)
        b("hips", ("fur_l", "fur")[i % 2], -9.6 + i * 3.25, -8 + (i * 2) % 3, -7, 3, 9, 1.4)
    m("hips", "fur", 8.8, -7, -5, 1.4, 8, 10)
    # skulls on the belt
    for s in (1, -1):
        b("hips", "bone", s * 6 - 1.5, -1.6, 7, 3, 3, 2)
        for x in (-.95, .35):
            b("hips", "black", s * 6 + x, -.4, 8.85, .7, .9, .3)
    b("chest", "skin", -10.6, -3, -6.4, 21.2, 9, 13.8)
    b("chest", "belly", -7.4, -3.6, 6.6, 14.8, 7.4, 1.8)
    b("chest", "belly", -.6, -.4, 8.2, 1.2, 1.2, .4)
    b("chest", "skin", -11.6, 4, -7, 23.2, 8, 14)
    m("chest", "skin_d", .8, 4.4, 6.4, 8.4, 5, 1.8)
    b("chest", "fur", -13.4, 8.6, -8.4, 26.8, 4.6, 12)
    b("chest", "fur_l", -11, 12, -8, 22, 2.4, 9.6)
    for i in range(8):
        b("chest", ("fur", "fur_l")[i % 2], -13 + i * 3.3, 5.4 - (i * 5) % 4, 3.2 + (2 < i < 5), 3, 6, 1.4)
    # shoulder plates: the left carries a fire bowl
    for s in (1, -1):
        b("chest", "iron", s * 15.6 - 6, 8, -6.6, 12, 6, 13.2)
        b("chest", "iron_d", s * 15.6 - 6.6, 7, -7.2, 13.2, 1.8, 14.4)
        b("chest", "iron_d", s * 15.6 - 4, 13.6, -4.4, 8, 1.6, 8.8)
        for z in (-5, 0, 5):
            spike(k, "chest", "bone", "bone", s * 20.6, 10.4, z, 5, 2, ("z", -45 * s))
    b("chest", "iron_d", 11.4, 15, -3.8, 8.4, 2.6, 8)
    b("chest", "gold", 11, 17, -4.2, 9.2, 1, 8.8)
    flames(k, "blaze", ((-2.2, -2, 3), (.4, 0, 5), (2.6, 1.4, 3.8), (-1, 2.4, 4), (2, -2, 2.8)))
    # raven
    b("raven", "coal", -1.6, .6, -3, 3.2, 3, 5.4)
    b("raven", "coal", -1.3, 2.8, .8, 2.6, 2.8, 2.8)
    b("raven", "claw", -.5, 3.4, 3.4, 1, 1, 2)
    m("raven", "ruby", 1.05, 4.2, 2, .4, .7, .7)
    b("raven", "coal", -1, 1.2, -5.8, 2, 1, 3.4)
    m("raven", "coal", 1.4, 1, -3.4, .7, 2.4, 4.8)
    m("raven", "claw", .4, -1, -.4, .7, 1.8, .7)
    # a banner of the tribes
    b("pole", "wood", -.8, -8, -.8, 1.6, 31, 1.6)
    b("pole", "bone", -1.9, 21.6, -1.5, 3.8, 2.4, 3)
    b("flag", "wood", -8, -.4, -.7, 15.6, 1.2, 1.4)
    b("flag", "cloth", -7, -11, -.45, 14, 11, .9)
    b("flag", "bone", -2.2, -7.6, .3, 4.4, 3.8, .6)
    m("flag", "black", .5, -6.2, .7, 1.1, 1.2, .5)
    m("flag", "bone", 2.8, -8.8, .3, 1, 3, .6, ("z", -22.5))
    for x, h in ((-7, 4), (-3.4, 6), (0, 3.4), (3.6, 5.4)):
        b("flag", "cloth_d", x, -11 - h, -.4, 3.4, h + .2, .8)
    m("flag", "gold", 6.6, -4, -.3, .8, 4, .6)

    # head: low between the shoulders, tusks up to the eyes, an iron crown
    b("head", "skin", -6, -2, -5, 12, 9.4, 11)
    b("head", "skin_d", -6.6, 5.2, -4, 13.2, 2.4, 11.4)
    m("head", "black", 1.4, 3, 5.7, 3.4, 2.2, .6)
    m("head", "eye", 2, 3.3, 6, 2.2, 1.4, .5)
    m("head", "skin_d", .4, 4.6, 5.8, 5.4, 1.5, 1.8, ("z", 22.5))
    b("head", "skin", -1.9, .4, 5.8, 3.8, 4, 3)
    b("head", "skin_d", -2.4, -.2, 7, 4.8, 2, 2.2)
    b("head", "bone", -1.2, -1.2, 8.2, 2.4, .8, .8)
    m("head", "skin", 5.8, 1.6, -1, 6, 3.4, 1.8, ("z", 22.5))
    m("head", "skin_d", 10.8, 4.2, -.8, 3, 2, 1.4, ("z", 22.5))
    m("head", "gold", 9, .8, -.2, .9, 2.6, .9)
    b("head", "iron", -5.6, 7.2, -3.6, 11.2, 2.4, 9.4)
    for x, h in ((-5.6, 3), (-3.1, 4), (-1.1, 5.6), (1.1, 4), (3.6, 3)):
        b("head", "gold" if x == -1.1 else "iron", x, 9.4, 4.2, 2.2, h, 1.6)
        b("head", "iron", x, 9.4, -3.6, 2, h * .7, 1.4)
    b("head", "ruby", -.8, 8.4, 5.6, 1.8, 1.8, .7, ("z", 45))
    for i in range(4):
        b("head", "fur", -4.8 + i * 2.6, -4 - (i % 2), -6, 2.2, 10, 2)
    b("jaw", "skin", -5.2, -5, -5, 10.4, 3.6, 9)
    b("jaw", "mouth", -4.2, -1.6, -3, 8.4, .5, 6.6)
    m("jaw", "bone", 3, -3, 3.2, 1.9, 5, 1.8)
    m("jaw", "bone", 3.3, 2, 3, 1.3, 2.6, 1.4)
    m("jaw", "bone", .5, -1.8, 3.2, 1.1, 1.6, .9)
    for x, h in ((-3.4, 3.4), (-1.2, 5), (1.2, 4)):
        b("jaw", "fur", x, -4.6 - h, 1.6, 2.2, h, 2)

    p("upper", "skin", -3.8, -9.4, -3.8, 7.6, 11, 7.6)
    p("upper", "leather", -4.1, -6.6, -4.1, 8.2, 1.6, 8.2)
    p("lower", "skin", -4, -8.6, -4, 8, 9.4, 8)
    p("lower", "iron", -4.4, -7.8, -4.4, 8.8, 5, 8.8)
    p("lower", "iron_d", -4.7, -4.4, -4.7, 9.4, 1, 9.4)
    for y in (-7, -5.4):
        p("lower", "bone", 4.2, y, -.7, 1.8, 1.3, 1.4)
    fist(k, "paw_r", "skin_d", "skin")
    b("paw_l", "skin_d", -3.8, -5.8, -3.6, 7.6, 6.4, 7.4)
    for i in range(3):
        b("paw_l", "skin", -3.7 + i * 2.55, -6, 2.4, 2.3, 4.6, 2.4)
        b("paw_l", "claw", -3.2 + i * 2.55, -5.6, 4.6, 1.3, 1.4, .8)

    p("thigh", "skin", -4.6, -7.6, -4.6, 9.2, 9, 9.2)
    p("thigh", "fur", -4.9, -4.6, -4.9, 9.8, 5, 9.8)
    p("shin", "skin", -4, -7.2, -4, 8, 8, 8)
    p("shin", "leather", -4.4, -6.4, -4.4, 8.8, 4, 8.8)
    p("shin", "bone", -1.6, -3, 3.6, 3.2, 4.6, 1.6)
    p("foot", "skin_d", -5, -4.2, -4.6, 10, 4.8, 11.6)
    for i in range(3):
        p("foot", "claw", -4.6 + i * 3.3, -4.2, 6.4, 2.6, 2.4, 2.6)

    b("apron", "cloth", -3.4, -9.6, .6, 6.8, 9.6, 1)
    b("apron", "bone", -1.6, -6.4, 1.4, 3.2, 3, .6)
    for x, h in ((-3.4, 2), (-1, 3.2), (1.4, 1.6)):
        b("apron", "cloth_d", x, -9.6 - h, .65, 2, h + .2, .9)
    b("cape", "fur", -11, -13, -1.4, 22, 14, 2.2)
    b("cape", "fur_l", -9, -11, -1.9, 18, 9, .7)
    for i, h in enumerate((8, 11, 7, 10, 8.4)):
        b("cape2", ("fur", "fur_l")[i % 2], -11 + i * 4.4, -h, -1.3, 4.4, h + .8, 2)

    # the club: a trunk with its roots, iron bands and teeth of old enemies
    b("weapon", "wood", -1.3, -4, -1.3, 2.6, 12, 2.6)
    b("weapon", "leather", -1.6, -3, -1.6, 3.2, 9, 3.2)
    b("weapon", "bone", -2.1, 7, -2.1, 4.2, 2.2, 4.2)
    b("weapon", "wood", -2, -9, -2, 4, 5.4, 4)
    b("weapon", "bark", -4, -20.6, -4, 8, 12, 8)
    b("weapon", "bark", -4.8, -18.6, -3, 9.6, 8, 6)
    b("weapon", "bark", -3, -18.6, -4.8, 6, 8, 9.6)
    for y in (-12.4, -18):
        b("weapon", "iron", -5, y, -5, 10, 1.6, 10)
    for y, x, z in ((-15.4, 5, 0), (-15.4, -5, 1), (-15.4, 0, 5), (-15.4, 1, -5), (-11, 4, 4), (-11, -4, 4)):
        b("weapon", "bone", x - .9, y - .9, z - .9, 1.8, 1.8, 1.8, ("y", 45))
        b("weapon", "bone", x * 1.25 - .5, y - .5, z * 1.25 - .5, 1, 1, 1, ("y", 45))
    b("weapon", "moss", -4.2, -9.4, -4.2, 6, 1, 8.4)
    return k


def tytan(hot):
    """The Ice Titan: glacier in plates of frost, a wheel of ice behind his back, a hammer in one hand and over the
    other an orb in which the winter turns."""
    k = Rig(SCALE)
    b, m, p = k.b, k.m, k.p
    skeleton(k)
    k.bone("weapon", None, 0, 0, 0)
    k.bone("orb", "paw_l", 0, -2.8, 7.6)
    k.bone("orbit", "chest", 0, 11, -12)
    ray, glow = "glow_i", "bright" if hot else "glow_i"

    b("heart", "plate_i", -4.4, -4.4, -.5, 8.8, 8.8, 1, ("z", 45))
    b("heart", glow, -2.6, -2.6, .2, 5.2, 5.2, 1.2, ("z", 45))
    b("heart", ray, -.6, -5.4, .1, 1.2, 10.8, 1.2)
    b("heart", ray, -5.4, -.6, .1, 10.8, 1.2, 1.2)
    for x, y, h, a in ((5.4, -6.6, 6, -22.5), (7, 1.4, 4, 22.5)):
        m("heart", ray, x, y, -.4, .8, h, .7, ("z", a))

    b("hips", "scale_d", -9, -4, -5.4, 18, 7, 11)
    b("hips", "plate_i", -9.6, 1, -6, 19.2, 2, 12.2)
    b("hips", "ice", -2, 0, 5.6, 4, 4, 1.4, ("z", 45))
    m("hips", "scale", 6, -7, -5, 4.4, 7.4, 10, ("z", 22.5))
    m("hips", "plate_i", 7.2, -8.2, -5.2, 4.4, 1.6, 10.4, ("z", 22.5))
    b("chest", "scale_d", -8.6, -3, -5.6, 17.2, 7, 11.2)
    b("chest", "scale", -11, 1.6, -6.6, 22, 11, 13)
    m("chest", "plate_i", 1, 3.4, 6, 8.8, 7.4, 1.5)
    m("chest", "scale_d", 2, -1.4, 5.2, 6, 3.8, 1.3)
    b("chest", "snow", -8, 11.8, -7, 16, 3, 13.6)
    b("chest", "snow", -10.4, 11, -7.4, 20.8, 2, 11)
    for i in range(7):
        strand(k, "chest", "ice", -9.6 + i * 3.2, 11.6, 6.9, 2.4 + (i * 3) % 4, 1.6)
    for s in (1, -1):
        b("chest", "scale", s * 16 - 6, 6, -6.8, 12, 8.4, 13.6)
        b("chest", "plate_i", s * 16 - 6.6, 5.2, -7.4, 13.2, 1.8, 14.8)
        b("chest", "snow", s * 16 - 6.2, 13.8, -7, 12.4, 1.8, 14)
        for x, z, h, a in ((13, -3, 8, 0), (17, 1, 7.6, -22.5), (20.4, -2, 6, -45), (16, -5, 6, -22.5), (13.6, 4, 5, 0)):
            spike(k, "chest", "ice", "glow_i", s * x, 15, z, h, 3, ("z", a * s))
        for z in (-4, 0, 4):
            strand(k, "chest", "ice", s * 22.4, 6, z, 4 + abs(z) * .4, 1.4, 1.4)

    b("head", "scale", -4.6, -.6, -4.4, 9.2, 9, 9)
    b("head", "scale_d", -5.2, 5.4, -4.8, 10.4, 2, 10.2)
    m("head", "black", .8, 3, 4.4, 3.2, 2, .6)
    m("head", "glow_i", 1.2, 3.4, 4.7, 2.2, 1.2, .5)
    b("head", "plate_i", -.9, 1, 4.4, 1.8, 4.6, 1.4)
    b("head", "snow", -4.4, -1.4, 4.2, 8.8, 2.4, 1.8)
    m("head", "snow", 3.8, -2, -1, 1.6, 6, 5)
    b("head", "plate_i", -5.4, 7.2, -5, 10.8, 1.6, 10.6)
    for x, z, h, a in ((0, 4.4, 8, 0), (3, 4, 6, -22.5), (4.8, 0, 5.4, -22.5), (3.4, -4, 5, -22.5)):
        for s in ((1, -1) if x else (1,)):
            spike(k, "head", "ice", "glow_i", s * x, 8.4, z, h, 2.2, ("z", a * s))
    b("jaw", "snow", -4, -5, 0, 8, 4.4, 4)
    for x, l in ((-3.2, 5), (-1.1, 8.4), (1.1, 7), (3.2, 4.4)):
        strand(k, "jaw", "snow", x, -4.6, 2.4, l, 2.2, 2.2)
    b("jaw", "ice", -.6, -13.6, 1.9, 1.2, 2.4, 1.2)

    # the wheel of ice
    for i in range(8):
        a = i * 45
        x, y = 12.4 * math.cos(math.radians(a)), 12.4 * math.sin(math.radians(a))
        w, h = (10.6, 2.2) if i in (2, 6) else (2.2, 10.6)
        b("orbit", "ice", x - w / 2, y - h / 2, -1, w, h, 2, ("z", 45 if i % 4 == 1 else -45) if i % 2 else None)
        tx, ty = x * 1.42, y * 1.42
        b("orbit", "glow_i", tx - .9, ty - .9, -.8, 1.8, 1.8, 1.6, ("z", 45))
    for x, y, w, h in ((-8.6, -.7, 17.2, 1.4), (-.7, -8.6, 1.4, 17.2)):
        b("orbit", "plate_i", x, y, -.5, w, h, 1)
    b("orbit", "plate_i", -.65, -8.6, -.45, 1.3, 17.2, .9, ("z", 45))
    b("orbit", "plate_i", -.65, -8.6, -.45, 1.3, 17.2, .9, ("z", -45))

    p("upper", "scale_d", -3.3, -9.4, -3.3, 6.6, 11, 6.6)
    p("upper", "plate_i", -3.8, -6, -3.8, 7.6, 2.4, 7.6)
    p("lower", "scale", -3.9, -8.4, -3.9, 7.8, 8.8, 7.8)
    p("lower", "plate_i", -4.3, -7.8, -4.3, 8.6, 2, 8.6)
    p("lower", "snow", -4.2, -1.6, -4.2, 8.4, 1.6, 8.4)
    spike(k, "lower_r", "ice", "glow_i", 3.4, -4, 0, 5, 2, ("z", -45))
    spike(k, "lower_l", "ice", "glow_i", -3.4, -4, 0, 5, 2, ("z", 45))
    fist(k, "paw_r", "scale_d", "scale")
    b("paw_l", "scale_d", -3.2, -5.4, -3.2, 6.4, 6, 6.4)
    for i in range(3):
        b("paw_l", "scale", -3.1 + i * 2.15, -5.6, 2, 1.9, 4.4, 2.2)

    p("thigh", "scale_d", -4, -7.4, -4, 8, 8.4, 8)
    p("thigh", "plate_i", -4.5, -5.8, -.8, 9, 5.4, 5.4)
    p("shin", "scale", -3.7, -7, -3.7, 7.4, 8, 7.4)
    p("shin", "plate_i", -4.2, -1.4, -1.6, 8.4, 3.8, 6.6)
    p("shin", "snow", -4.1, -7, -4.1, 8.2, 1.8, 8.2)
    p("foot", "scale_d", -5, -4.2, -5, 10, 4.6, 12.4)
    p("foot", "snow", -5.2, -.6, -4.4, 10.4, 1.2, 8)
    for x in (-3.4, 0, 3.4):
        p("foot", "ice", x - 1, -4.2, 7, 2, 2.4, 2.4)

    b("apron", "web", -4, -9, 0, 8, 9.6, 1)
    b("apron", "plate_i", -4.3, -9.8, -.1, 8.6, 1.2, 1.2)
    b("apron", "ice", -1.4, -6, .7, 2.8, 2.8, .7, ("z", 45))
    for x, l in ((-3, 3), (0, 4.4), (3, 2.4)):
        strand(k, "apron", "ice", x, -9.4, .5, l)
    b("cape", "snow", -10.4, -4, -1.6, 20.8, 5, 2.4)
    b("cape", "web", -9.6, -13, -1, 19.2, 10, 1.3)
    for i, h in enumerate((9, 11.6, 8, 12, 9)):
        b("cape2", ("web", "web_d")[i % 2], -9.6 + i * 3.84, -h, -.95, 3.84, h + .6, 1.2)
        strand(k, "cape2", "ice", -7.7 + i * 3.84, -h + .4, -.4, 3, 2)

    b("orb", "glow_i", -2.4, -2.4, -2.4, 4.8, 4.8, 4.8)
    b("orb", "ice", -1.9, -3.4, -1.9, 3.8, 6.8, 3.8)
    b("orb", "ice", -3.4, -1.9, -1.9, 6.8, 3.8, 3.8)
    b("orb", "ice", -1.9, -1.9, -3.4, 3.8, 3.8, 6.8)
    for x, z in ((6, 0), (-6, 0), (0, 6), (0, -6)):
        b("orb", "glow_i", x - .8, -1.4, z - .8, 1.6, 2.8, 1.6, ("y", 45))

    # the hammer: a frozen anvil on a long shaft, its head on the floor
    b("weapon", "scale_d", -1.2, -10, -1.2, 2.4, 17, 2.4)
    b("weapon", "leather", -1.5, -3.4, -1.5, 3, 9, 3)
    b("weapon", "plate_i", -1.9, 6, -1.9, 3.8, 2, 3.8)
    spike(k, "weapon", "ice", "glow_i", 0, 8, 0, 4, 2)
    b("weapon", "scale", -4, -19.6, -7.6, 8, 9.6, 15.2)
    b("weapon", "ice", -4.8, -20.2, -9.6, 9.6, 10.8, 5)
    b("weapon", "ice", -4.8, -20.2, 4.6, 9.6, 10.8, 5)
    b("weapon", "plate_i", -4.6, -15.6, -4.6, 9.2, 2, 9.2)
    b("weapon", "glow_i", -4.75, -17, -1.4, 9.5, 4.6, 2.8)
    for z in (-7, 7):
        spike(k, "weapon", "ice", "glow_i", 0, -9.8, z, 5, 2.4, ("x", 22.5 if z > 0 else -22.5))
    return k


def magma(hot):
    """The Lord of Magma: plates of obsidian over running lava, a shield with a burning face, a sword of fire and a
    cape that is still melting."""
    k = Rig(SCALE)
    b, m, p = k.b, k.m, k.p
    skeleton(k)
    k.bone("weapon", None, 0, 0, 0)
    k.bone("shield", "paw_l", 0, -4, 5)
    k.bone("blaze", "head", 0, 8.6, 0)
    k.pair("blaze", "chest", 14.6, 15.6, 0)
    ray, glow = "magma", "bright" if hot else "magma"

    b("heart", "gold", -4.2, -4.2, -.6, 8.4, 8.4, 1, ("z", 45))
    b("heart", glow, -2.9, -2.9, .1, 5.8, 5.8, 1.2, ("z", 45))
    b("heart", "eye", -1.3, -1.3, 1, 2.6, 2.6, .7, ("z", 45))
    for x, y, h, a in ((4.4, -6.6, 6, -22.5), (6.4, .8, 5, 22.5), (8.6, -3, 4, 45)):
        m("heart", ray, x, y, -.4, 1, h, .8, ("z", a))
    b("heart", ray, -.5, -9.4, -.3, 1, 4.6, .9)

    b("hips", "basalt_d", -9, -4, -5.4, 18, 7, 11)
    b("hips", "obsid", -9.6, 1, -6, 19.2, 2, 12.2)
    b("hips", "gold", -2.6, -.6, 5.8, 5.2, 4.6, 1.4)
    b("hips", "fire", -1.2, .4, 7, 2.4, 2.4, .5, ("z", 45))
    m("hips", "obsid", 6, -7.4, -5, 4.4, 8, 10, ("z", 22.5))
    m("hips", "magma", 7.4, -7.8, -5.1, 4, .9, 10.2, ("z", 22.5))
    # chains with hooks
    for s in (1, -1):
        for i in range(4):
            b("hips", "iron_d", s * (4.4 + i * 1.2) - .6, -1 - i * 1.7, 6.6, 1.2, 2, .9, ("z", 22.5 * s))
        b("hips", "iron", s * 8.6 - .7, -9.4, 6.4, 1.4, 2.6, 1.2)
    b("chest", "magma", -8.4, -3, -5.4, 16.8, 7, 10.8)
    for y in (-2.6, .2):
        b("chest", "basalt", -9, y, -5.9, 18, 2.2, 11.8)
    b("chest", "basalt", -11, 1.6, -6.6, 22, 11, 13)
    m("chest", "obsid", 1.2, 3, 6, 8.8, 8, 1.6)
    b("chest", "obsid", -8, 11.6, -6, 16, 2.6, 12)
    b("chest", "magma", -11.2, 6.4, -6.8, 22.4, .8, 13)
    for x, h in ((-6.4, 4), (-2.4, 5.4), (1.6, 5.4), (5.6, 4)):
        b("chest", "obsid", x - .9, 13.6, -6.6, 2.6, h, 2)
    for s in (1, -1):
        b("chest", "obsid", s * 16 - 6, 6.4, -7, 12, 7.6, 14)
        b("chest", "magma", s * 16 - 6.3, 5.4, -7.3, 12.6, 1.3, 14.6)
        b("chest", "basalt", s * 16 - 6.8, 12.8, -7.8, 13.6, 2.2, 15.6)
        b("chest", "gold", s * 16 - 7, 14.8, -8, 14, .8, 16)
        for z, h in ((-5, 7), (0, 9), (5, 7)):
            spike(k, "chest", "obsid", "fire", s * 19.4, 14.6, z, h, 2.8, ("z", -22.5 * s))
        b("chest", "eye", s * 16 - 1.4, 9, 7, 2.8, 2.8, .6, ("z", 45))

    b("head", "obsid", -4.6, -.6, -4.4, 9.2, 9, 9)
    b("head", "basalt", -5.2, 5.6, -4.9, 10.4, 2.6, 10.4)
    b("head", "black", -3.8, 2.6, 4.3, 7.6, 2.6, .7)
    m("head", "eye", .9, 3.2, 4.7, 2.6, 1.4, .5, ("z", 22.5))
    b("head", "basalt", -1, .4, 4.4, 2, 5, 1.6)
    for x in (-3.4, -1.9, 1, 2.5):
        b("head", "magma", x, -.2, 4.4, .9, 2.4, .5)
    b("head", "gold", -5.4, 7.6, -5.1, 10.8, 1, 10.8)
    # horns: out, up and in again, the points glow
    m("head", "claw", 4.6, 4.6, -1.8, 5, 3.6, 3.6)
    m("head", "claw", 8.4, 5.4, -1.6, 3.2, 6, 3.2)
    m("head", "claw", 8, 10.4, -1.4, 2.7, 5, 2.7, ("z", 22.5))
    m("head", "magma", 6.4, 14.2, -1, 1.9, 4, 1.9, ("z", 22.5))
    m("head", "gold", 8, 7.2, -1.9, 4, 1.2, 3.8)
    flames(k, "blaze", ((0, 0, 7), (-2.6, -1.6, 5), (2.4, -1, 5.4), (0, -3.6, 5), (.4, 2.8, 4.4)))
    for side in ("_r", "_l"):
        flames(k, "blaze" + side, ((-1.6, -4, 3.4), (1.4, -1.8, 4.6), (-1, .6, 5.6), (1.8, 3, 4), (-1.4, 5, 3)))
    b("jaw", "basalt", -3.8, -3.6, -1, 7.6, 2.4, 3.8)
    b("jaw", "magma", -3, -1.3, -.4, 6, .5, 3)
    m("jaw", "bone", 2, -1.6, 2.4, 1.1, 2, .8)

    # chimneys on his back, lava to the brim
    for x, h, w in ((7.4, 19, 4.6), (2.8, 14, 3.8)):
        m("chest", "basalt", x - w / 2, 4, -11.4, w, h, w)
        m("chest", "obsid", x - w / 2 - .5, 3 + h, -11.9, w + 1, 1.6, w + 1)
        m("chest", "fire", x - w / 2 + .6, 3.2 + h, -10.8, w - 1.2, 1.8, w - 1.2)
        m("chest", "magma", x - .4, 6, -11.6, .8, h - 4, .5)

    p("upper", "magma", -2.8, -9.4, -2.8, 5.6, 11, 5.6)
    p("upper", "basalt", -3.6, -5, -3.6, 7.2, 5, 7.2)
    p("lower", "obsid", -3.9, -8.2, -3.9, 7.8, 8.6, 7.8)
    p("lower", "magma", -4.05, -5, -4.05, 8.1, .9, 8.1)
    p("lower", "gold", -4.3, -1.4, -4.3, 8.6, 1.2, 8.6)
    p("lower", "obsid", 3, -4, -1.2, 3.4, 2.4, 2.4, ("z", 22.5))
    fist(k, "paw_r", "basalt", "obsid")
    for i in range(4):
        b("paw_r", "fire", -2.6, -7, -2.9 + i * 1.62, 5.2, 1.4, .9)
        b("paw_r", "magma", 2.9, -5.2, -2.9 + i * 1.62, 1.1, 2.8, .9)
    b("paw_l", "basalt", -3.2, -5.4, -3.2, 6.4, 6, 6.4)
    for i in range(3):
        b("paw_l", "obsid", -3.1 + i * 2.15, -5.6, 2, 1.9, 4.4, 2.2)
        b("paw_l", "magma", -2.7 + i * 2.15, -1.4, 3.2, 1.1, .7, 1.1)

    p("thigh", "magma", -3.6, -7.4, -3.6, 7.2, 8.4, 7.2)
    p("thigh", "basalt", -4.3, -5.8, -4.3, 8.6, 6, 8.6)
    p("shin", "basalt", -3.7, -7, -3.7, 7.4, 7.4, 7.4)
    p("shin", "obsid", -4.2, -1.8, -1.8, 8.4, 4.6, 7)
    p("shin", "magma", 1.4, -6.4, 3.4, .9, 4.6, .6)
    p("foot", "obsid", -5, -4.2, -5, 10, 4.6, 12.4)
    p("foot", "magma", -5.1, -1.4, -4.8, 10.2, .8, 11.4)
    for x in (-3.4, 0, 3.4):
        p("foot", "claw", x - 1.1, -4.2, 7, 2.2, 2.6, 2.6)

    b("apron", "coal", -4, -9, 0, 8, 9.6, 1)
    b("apron", "magma", -4.2, -10, -.1, 8.4, 1.4, 1.2)
    b("apron", "gold", -1.5, -6, .7, 3, 3, .7, ("z", 45))
    b("cape", "coal", -9.6, -13, -1, 19.2, 14, 1.4)
    for x, y, h in ((-7, -11, 7), (-2.6, -13, 9), (2, -10, 6), (6, -13, 8)):
        b("cape", "magma", x, y, -1.3, 1, h, .6)
    for i, h in enumerate((8.4, 11.4, 7.6, 12, 9)):
        x = -9.6 + i * 3.84
        b("cape2", "coal", x, -h, -.95, 3.84, h + .6, 1.3)
        b("cape2", "magma", x, -h - 1, -1, 3.84, 1.8, 1.4)
        b("cape2", "fire", x + 1.2, -h - 3, -.8, 1.4, 2.2, 1)

    # a sword of fire in a guard of obsidian
    b("weapon", "leather", -1.3, -2, -1.3, 2.6, 9, 2.6)
    b("weapon", "gold", -1.9, 6.6, -1.9, 3.8, 2.2, 3.8)
    b("weapon", "obsid", -7.6, -4.4, -1.9, 15.2, 2.6, 3.8)
    m("weapon", "obsid", 6.2, -7, -1.5, 2.2, 4.4, 3)
    b("weapon", "eye", -1.2, -4.3, -2.2, 2.4, 2.4, 4.4, ("z", 45))
    b("weapon", "obsid", -1.3, -20.4, -1.2, 2.6, 16, 2.4)
    b("weapon", "magma", -3.3, -18.6, -.8, 6.6, 14.2, 1.6)
    b("weapon", "fire", -2.2, -21.2, -.7, 4.4, 2.8, 1.4)
    for i in range(5):
        m("weapon", "fire", 3, -17.6 + i * 2.8, -.6, 1.6 + (i % 2) * .8, 1.8, 1.2, ("z", -22.5))
        b("weapon", "eye", -.5, -17.4 + i * 2.6, -1.5, 1, 1.4, 3)

    # the shield: as tall as a gate, a face burns in it
    b("shield", "obsid", -7.4, -14, -1, 14.8, 22, 2.2)
    b("shield", "obsid", -5.4, -17.4, -.9, 10.8, 3.6, 2)
    b("shield", "basalt", -6, -12.4, 1, 12, 18.8, 1.2)
    b("shield", "gold", -7.9, 7, -1.3, 15.8, 1.6, 3)
    m("shield", "gold", 6.8, -14, -1.2, 1.3, 21.4, 2.8)
    b("shield", "gold", -5.8, -18, -1.1, 11.6, 1.3, 2.6)
    m("shield", "eye", 1.4, -1.6, 2, 3.4, 2.2, .7, ("z", 22.5))
    b("shield", "magma", -.7, -4.6, 2, 1.4, 3, .8)
    b("shield", "magma", -4, -9, 2, 8, 1.6, .7)
    for x in (-4, -1.6, .8, 3.2):
        b("shield", "fire", x, -8, 2, 1.2, 2.2 + (abs(x) > 3) * 1, .7)
        b("shield", "fire", x + .6, -10.4, 2, 1, 1.8, .7)
    m("shield", "claw", 4.8, 7.6, -.8, 2.2, 4.4, 1.8, ("z", -22.5))
    return k


GUARDIANS = {"kolos": kolos, "troll": troll, "tytan": tytan, "magma": magma}


def build(g=None):
    legendy_rigs.textures()
    for name, draw in GUARDIANS.items():
        draw(False).write("champion_" + name)
        heart = draw(True)
        heart.boxes = {"heart_hot": heart.boxes["heart"]}
        heart.write("champion_" + name, table=False)
