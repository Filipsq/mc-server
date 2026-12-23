"""The armourer of the Colosseum (Fiq 2026-12-23: "odzielnie zbrojowego npc"): a broad smith in plate who stands by the
road from the gate and keeps the armour. Sculpted with the tools of the armour sets (legendy_armor_kit.py: measures are
pixels, the figure looks towards -z, its right hand is at +x).

Head and right arm move by themselves (Armourer.java), so every part is drawn around the point it turns about, and all of them
are equally large: one pixel is one unit of the model, whatever its size.

    cialo   0,0,0 is the ground under him; drawn around BODY
    glowa   0,0,0 is the neck, NECK above the ground
    bark    0,0,0 is the joint of the right arm, SHOULDER on the figure: the plates over it
    ramie   the same place: the arm with the hammer
    stol    0,0,0 is the ground: the stump he works at, a glowing breastplate on top

Built together with the armour (legendy_armor.py), whose glowing pictures it shares:

    cd resourcepack && python3 -c "import generator, legendy_armor; legendy_armor.build(generator)"
"""

import numpy as np

import legendy_armor as armor
import legendy_armor_kit as kit
from legendy_armor_kit import Piece, along, turned

BODY, NECK, SHOULDER, TABLE = (0, 16, 0), (0, 23.4, -.8), (8.2, 19.6, 0), (0, 8, 0)

kit.STILL.update({
    "beard": (kit._weave("b4581f", "7a3512", "e08a40", 4), .26),
    "beard_d": (kit._weave("8c3f16", "5c270d", "b4581f", 4), .26),
    "face": (kit._forged("d79a72", "b87450", "f0bd98"), .20),
    "apron": (kit._forged("7a4a2e", "553020", "9c6a44"), .24),
    "apron_d": (kit._forged("543120", "3a2015", "7a4a2e"), .24),
    "plate": (kit._forged("8d98a8", "667082", "d6deea"), .28),
    "plate_d": (kit._forged("5b6474", "434a59", "8d98a8"), .28),
})
kit.SOFT.update(("beard", "beard_d", "face"))


def rivets(p, spots, turn=(0, 0, 0), pair=False, size=.8):
    for at in spots:
        p.box("brass", at, (size, size, size), turn, pair)


def pauldron(p):
    """A shoulder of four plates that overlap from the neck down over the arm."""
    tilt = (0, 0, -16)
    p.box("plate_d", (2, .3, 0), (7, 7.4, 8.2), tilt)
    p.box("plate", (1.5, 4, 0), (6.2, 1.8, 7.8), tilt)
    p.box("plate", (2.4, 2.4, 0), (8, 2.6, 9.6), tilt)
    p.box("plate", (2.5, .1, 0), (8.6, 2.6, 10.4), tilt)
    p.box("plate_d", (2.1, -2.2, 0), (7.8, 2.6, 9.4), tilt)
    p.box("brass", (2.3, 1.1, 0), (8.3, .8, 9.9), tilt)
    p.box("brass", (2.35, -1.25, 0), (8.8, .8, 10.7), tilt)
    p.box("brass", (1.75, -3.5, 0), (8, .8, 9.7), tilt).box("black", (1.65, -3.7, 0), (7, .8, 8.7), tilt)
    p.round("brass", (1.8, 5, 0), 2.3, .8, tilt).round("plate_d", (1.95, 5.4, 0), 1.4, .8, tilt)
    rivets(p, [(5.2, 1.9, z) for z in (-4.9, 4.9)] + [(-.4, 3.5, z) for z in (-4.9, 4.9)], tilt)
    rivets(p, [(6.95, 0, z) for z in (-3.4, 0, 3.4)], tilt)


ELBOW, BEND = np.array((1, -5.8, 0)), 48
HAND = kit._axis("x", BEND) @ (np.array((.9, -14.3, 0)) - ELBOW) + ELBOW       # of an arm that hangs down


def forearm(p, bend):
    """The sleeve, and from the elbow on a bracer; the whole lower arm is bent forward. Returns the turn of the hand."""
    p.box("linen", (1, -3, 0), (5, 5, 5.2))
    q = Piece()
    q.box("linen_d", (1, -5.9, 0), (5.9, 2.4, 6.1)).box("linen", (1, -4.7, 0), (5.2, 2.4, 5.4))
    q.box("face", (1, -7.8, 0), (4.6, 3, 4.8))
    q.box("leather", (1, -10.4, 0), (5.6, 4.4, 5.8))
    q.box("plate", (1.5, -10.3, 0), (5.7, 3.2, 4.2)).box("plate", (1, -10.3, -.5), (4, 3.2, 5.8))
    q.box("brass", (1, -8.4, 0), (6, .8, 6.2)).box("brass", (1, -12.3, 0), (6, .8, 6.2))
    m = kit._axis("x", bend)
    p.extend(q.moved(m=m, about=ELBOW))
    return m


def fist():
    """A closed glove around a handle that points forward."""
    p = Piece()
    p.box("apron_d", (1, -14.1, .1), (5, 3.4, 5))
    for z in (-1.75, -.6, .55, 1.7):
        p.box("apron", (-.4, -15.1, z), (2.6, 3, 1), (0, 0, 6))
        p.box("plate_d", (2.9, -13.9, z), (1.5, 2.2, .95), (0, 0, 6))
    p.box("apron", (-.5, -13.4, -2.3), (2, 1.8, 2.6), (0, 20, 0))
    return p


def hammer():
    """The hammer by itself: 0,0,0 is where it is held, the handle runs to -z, the head strikes to -y."""
    p = Piece()
    p.box("wood", (0, 0, -2.4), (1.7, 1.7, 16))
    p.box("leather", (0, 0, .4), (2.1, 2.1, 5.4))
    for z in (-2, 2.8):
        p.box("brass", (0, 0, z), (2.4, 2.4, .8))
    p.box("brass", (0, 0, 5.8), (2.5, 2.5, 1.3)).box("plate_d", (0, 0, 6.6), (1.6, 1.6, 1.2), (0, 0, 45))
    at = -9.6
    p.box("plate_d", (0, 0, at), (4.6, 6, 4.8))
    p.box("plate", (0, -3.7, at), (5.6, 2.6, 5.8)).box("plate", (0, 3.7, at), (5.6, 2.6, 5.8))
    p.box("plate", (0, -5.3, at), (4.8, .9, 5)).box("plate", (0, 5.3, at), (4.8, .9, 5))
    p.box("brass", (0, -2.3, at), (5.2, .7, 5.4)).box("brass", (0, 2.3, at), (5.2, .7, 5.4))
    p.box("aqua", (2.45, 0, at), (.4, 2.6, 1.5), (45, 0, 0), True)
    p.box("brass", (0, 0, at - 2.6), (2.2, 2.2, .8), (0, 0, 45))
    return p


STRIKE = 30     # degrees: with the arm at this height the hammer comes down flat


def ramie():
    p = Piece()
    m = forearm(p, BEND)
    p.extend(fist().moved(m=m, about=ELBOW))
    return p.extend(hammer().moved(HAND, kit._axis("x", -STRIKE)))


def bark():
    p = Piece()
    pauldron(p)
    return p


def glowa():
    p = Piece()
    p.box("face", (0, 4.6, 0), (8.8, 8.4, 8.4))
    # nose, eyes under bushy brows, cheeks
    p.box("face", (0, 4.5, -4.9), (2.5, 2.6, 2.2), (14, 0, 0)).box("rage_b", (0, 3.7, -5.7), (2.2, 1.6, 1.4), (14, 0, 0))
    p.box("bright", (2.35, 5.55, -4.25), (2.1, 1.5, .4), whole=True, pair=True).box("black", (2.05, 5.5, -4.45), (1, 1.3, .3), pair=True)
    p.box("beard", (2.5, 7, -4.8), (3.8, 1.2, 1.7), (-6, 0, 11), True)
    p.box("face", (3.1, 3.7, -4.3), (2, 1.3, .8), (0, 0, -8), True)
    p.box("face", (4.8, 4.6, .4), (1.2, 2.6, 2), pair=True)
    # the beard: whiskers, a broad front that narrows, one thick braid and two thin ones, all with brass rings
    p.box("beard_d", (4.3, 1.9, -1.8), (1.9, 5.4, 5.6), (0, 0, 3), True)
    p.box("beard_d", (0, .4, -3.9), (9.4, 4.2, 3.2))
    p.box("beard", (0, -.2, -5.1), (8.4, 4.4, 2.2), (-6, 0, 0))
    p.box("beard", (2.7, -2.9, -5.4), (4, 4.4, 2.6), (-8, 0, -10), True)
    p.box("beard_d", (0, -3.4, -5), (6.4, 4, 2.6), (-8, 0, 0))
    p.horn(["beard", "beard", "beard_d"], ((0, -2.8, -6), (0, -6.6, -7.2), (0, -10.2, -6.6)), 3.5, 2, 5, rings={2: "brass", 4: "brass"})
    p.box("beard", (0, -11.6, -6.5), (1.8, 2.2, 1.6), (10, 0, 0))
    p.horn(["beard", "beard_d"], ((3.5, -3.2, -5.4), (4.4, -5.6, -6.2), (4.3, -8, -5.9)), 1.9, 1.1, 4, True, rings={2: "brass"})
    p.horn(["beard"], ((.5, 2.7, -5.6), (3.6, 2.9, -7.2), (6.3, .7, -6.3), (7.2, 2.2, -5.3)), 2, .8, 7, True)
    # the helmet: a cap of plates with a brass comb, flaps over the ears, a tail of plates over the neck
    p.box("plate", (0, 9, .3), (10.2, 2.8, 10.4)).box("plate", (0, 11, .3), (8.4, 1.8, 8.6)).box("plate_d", (0, 12.2, .3), (5.6, 1.2, 5.8))
    p.box("brass", (0, 7.7, .2), (10.6, 1.2, 10.8))
    p.box("brass", (0, 11.7, .5), (1.5, 3.2, 9.6)).box("brass", (0, 9.4, 5.6), (1.5, 4.4, 1.2)).box("brass", (0, 12.8, .5), (1.2, 1.4, 6.4))
    p.box("plate", (5.1, 4.9, 1), (1, 5.2, 5.2), (0, 0, 3), True).box("brass", (5.35, 2.5, 1), (1, .8, 5.5), (0, 0, 3), True)
    p.box("plate_d", (0, 5.6, 5.1), (9.8, 3.6, 1.2), (-6, 0, 0)).box("plate", (0, 3.4, 5.7), (10.2, 2.2, 1.2), (-16, 0, 0))
    p.box("plate_d", (0, 1.7, 6.3), (10.4, 2, 1.2), (-24, 0, 0))
    rivets(p, [(4.4, 9.2, -5), (5.2, 9.2, -2.6), (5.2, 9.2, 3), (4.4, 9.2, 5.5)], pair=True, size=.7)
    # goggles pushed up on the cap; their glass glows like the other lights of the square
    p.box("leather", (0, 9.4, .3), (10.7, 1.5, 10.9))
    for s in (-1, 1):
        tilt = (78, 0, 0)
        p.round("brass", (2.5 * s, 9.9, -5.9), 2.4, 1.7, tilt)
        p.round("black", (2.5 * s, 10.02, -6.55), 1.85, .7, tilt)
        p.round("aqua", (2.5 * s, 10.06, -6.75), 1.5, .6, tilt)
    p.box("brass", (0, 9.9, -6), (1.4, 1, 1.4), (-12, 0, 0))
    return p


def cialo():
    p = Piece()
    # boots and shins
    p.box("black", (3.6, .4, -1), (5.4, .8, 8.2), (0, -6, 0), True)
    p.box("plate_d", (3.6, 2, -.6), (5, 2.8, 6.8), (0, -6, 0), True)
    p.box("plate", (3.85, 1.9, -4.2), (5.2, 2.6, 2.2), (0, -6, 0), True).box("brass", (3.7, 3.4, -3.3), (5.3, .8, 1.4), (0, -6, 0), True)
    p.box("leather", (3.5, 4.6, .1), (4.6, 4, 4.8), pair=True)
    p.box("plate", (3.55, 5.4, -2.2), (4, 4.8, 1.3), (5, -6, 0), True).box("brass", (3.5, 8, -2.4), (4.4, .8, 1.5), (5, -6, 0), True)
    p.tufts("fur", [(3.5 + dx, 3.7, dz) for dx in (-1.6, 0, 1.6) for dz in (-1.8, 2.6)] + [(5.7, 3.7, z) for z in (-1, .8)], (2, 1.6, 2), 4, True)
    # thighs under a skirt of plates
    p.box("leather", (3.3, 8.4, 0), (5.2, 5, 6), pair=True)
    for y, w in ((11, 13.2), (9, 14)):
        p.box("plate" if y > 10 else "plate_d", (w / 2, y - .6, .3), (1, 3, 7), (0, 0, 12), True)
        p.box("brass", (w / 2 + .32, y - 2, .3), (1.05, .7, 7.3), (0, 0, 12), True)
        p.box("plate_d", (0, y - .4, 4.3), (w - 1.4, 3, 1), (-10, 0, 0))
    # belt and trunk
    p.box("apron_d", (0, 11.6, 0), (12, 3, 8))
    p.box("plate_d", (0, 17, .2), (12.6, 9.4, 7.8))
    p.box("plate", (3.3, 17.8, -4.1), (7, 8, 1.9), (-3, 13, 0), True)               # the breast has an edge in the middle
    p.box("plate", (3.1, 14, -4.1), (6.4, 2.6, 1.8), (8, 11, 0), True)
    p.box("brass", (0, 18, -5), (1.2, 7.4, 1.2), (-3, 45, 0))
    p.box("brass", (3.3, 21.9, -4), (6.9, .9, 2.2), (-3, 13, 0), True)
    p.box("plate", (0, 17.4, 4.5), (12, 8.8, 1.4)).box("plate_d", (0, 17.4, 5.3), (6.6, 6.8, .8))
    p.box("plate_d", (6.3, 16, 0), (1, 6.4, 5), pair=True)
    p.flare("plate", (0, 24.6, .1), (8.6, 7.4), (11.6, 9), 2.9, .9, hem=None)
    p.flare("brass", (0, 25, .1), (8.8, 7.6), (9.2, 8), .9, 1.1)
    p.tufts("fur", [(x, 22.4, 3.6) for x in (-4.8, -2.4, 0, 2.4, 4.8)] + [(x, 21, 5) for x in (-3.4, -1, 1.4, 3.6)], (3.2, 2.6, 3), 9)
    # the apron: over the belly down to the knees, burnt at its edge, held by two straps
    p.box("apron", (0, 14.2, -5.9), (8.6, 4.4, .8), (4, 0, 0))
    p.box("apron", (0, 9, -5.8), (10.2, 6.6, .8), (3, 0, 0))
    for x, n, m in ((-3.7, 4.6, "apron"), (-1.2, 5.4, "apron"), (1.3, 4.8, "apron"), (3.8, 5.6, "apron")):
        p.box(m, (x, 6.2 - n / 2, -6.3), (2.6, n, .8), (5, 0, x * .8))
        p.box("apron_d", (x, 6.5 - n, -6.55), (2.65, .8, .95), (5, 0, x * .8))
    p.box("apron_d", (0, 16.2, -6.05), (8.9, .9, 1), (4, 0, 0))
    p.box("leather", (3.9, 18.4, -5.35), (1.5, 5.6, .7), (-3, 13, 12), True)
    rivets(p, [(3.6, 15.8, -6.5)], pair=True, size=1.1)
    # belt over the apron
    p.box("leather", (0, 11.8, -.6), (13, 2, 12)).box("brass", (0, 11.8, -6.8), (3.8, 3, .9)).box("apron_d", (0, 11.8, -7.1), (2, 1.4, .7))
    p.box("brass", (0, 11.8, -7.3), (.7, 2, .5))
    # tools: pliers and a small hammer on the right, a pouch on the left
    p.box("plate", (4.4, 8.4, -7), (.8, 6, .8), (0, 0, 9)).box("plate", (5.2, 8.4, -7.3), (.8, 6, .8), (0, 0, -9))
    p.box("brass", (4.8, 9.4, -7.5), (1.1, 1.1, .8)).box("plate_d", (4.5, 11.8, -7), (2, 1.8, .9))
    p.box("leather", (-5, 9.3, -6.9), (4, 4.2, 2), (0, 0, -3)).box("apron_d", (-5, 10.6, -7.3), (4.3, 1.9, 1.9), (0, 0, -3))
    p.box("brass", (-5, 9.6, -8.3), (1, 1, .5))
    # the left arm holds the work in a pair of tongs
    left, shoulder = Piece(), Piece()
    forearm(left, BEND)
    left.extend(fist().moved(m=kit._axis("x", BEND), about=ELBOW))
    left = left.moved(m=kit._axis("y", LEFT[1]) @ kit._axis("x", LEFT[0]))
    pauldron(shoulder)
    left.extend(shoulder.moved(m=kit._axis("x", LEFT[0] * .45)))
    arm = Piece()
    arm.boxes = [b.mirrored() for b in left.boxes]
    p.extend(arm.moved((-SHOULDER[0], SHOULDER[1], SHOULDER[2])))
    p.extend(tongs(np.array(SHOULDER) * (-1, 1, 1) + (kit._axis("y", LEFT[1]) @ kit._axis("x", LEFT[0]) @ HAND) * (-1, 1, 1),
                   np.array(WORK) + (-5.2, 6.4, .8)))
    return p


def tongs(hand, end):
    """A pair of tongs from the hand to what they hold."""
    way = kit.unit(end - hand)
    side = kit.unit(np.cross(way, (0, 1, 0)))
    m = np.stack([side, np.cross(-way, side), -way], 1)         # -z of the tongs runs to the end
    long, p = float(np.linalg.norm(end - hand)), Piece()
    for s in (-1, 1):
        p.box("steel_d", (.9 * s, 0, 1.5), (.9, 1, 9), (0, 5 * s, 0))
        p.box("steel_d", (.55 * s, 0, -long / 2 - 1.2), (.9, 1, long - 3), (0, -4 * s, 0))
        p.box("steel_d", (0, .7 * s, -long + .3), (2.6, .7, 2.6))
    return p.box("brass", (0, .1, -3.2), (1.7, 1.5, 1.5)).moved(hand, m)


LEFT = (26, 20)                 # how high the left arm is and how far it reaches inwards
WORK = (4.6, 0, -19.5)          # where the stump stands before him, for the hammer to hit the middle of the plate
INWARDS = 13                    # degrees the right arm is turned towards the stump


def stol():
    """A stump with iron bands. On a stake over it lies the breastplate he works at, still glowing where he hits it."""
    p = Piece()
    p.round("bark", (0, 2.2, 0), 5.4, 4.4).round("stalk_d", (0, 4.6, 0), 4.8, .4)
    p.round("plate_d", (0, 3.6, 0), 5.8, .9).round("plate_d", (0, .9, 0), 5.9, .9)
    p.box("steel_d", (0, 5.2, 0), (5, .9, 4)).box("steel_d", (0, 5.9, 0), (2.4, 1, 6))
    q = Piece()         # its neck is at -z
    q.box("plate", (0, 6.9, .6), (5, 1, 7.4))
    q.box("plate", (3.9, 6.2, -.8), (4, 1, 5.4), (0, 0, -28), True).box("plate", (3.4, 6.35, 3.4), (3, 1, 3.4), (0, 0, -28), True)
    q.box("plate_d", (5.8, 4.8, -.6), (1, 2.4, 4.6), (0, 0, -8), True)
    q.box("plate", (2.6, 6.6, -4.6), (2, .9, 3.4), (-10, 0, 0), True)
    q.box("brass", (0, 7, 4.7), (5.2, 1.2, .9)).box("brass", (3.4, 6.35, 5.2), (3.1, 1.2, .9), (0, 0, -28), True)
    q.box("brass", (0, 7, -3.1), (3.4, 1.2, .8)).box("brass", (0, 7.35, 3.2), (.9, .7, 2.4))
    q.box("lava", (0, 7.1, -.3), (3.6, 1, 4), whole=True)
    return p.extend(q.moved(m=kit._axis("y", 164)))


PARTS = {"cialo": (cialo, BODY), "glowa": (glowa, (0, 0, 0)), "bark": (bark, (0, 0, 0)), "ramie": (ramie, (0, 0, 0)), "stol": (stol, TABLE)}


FOLDER = "item/legendy/zbrojmistrz/"


def build(g):
    """The models and items legendy/zbrojmistrz/<part>. Returns the names of the glowing pictures they use."""
    used = set()
    for name, (make, pivot) in PARTS.items():
        piece = make()
        quads, picture = kit.bake(piece, wide=256)
        used |= {q[3] for q in quads if q[3]}
        ref = FOLDER + name
        g.save(picture, "textures", *(ref + ".png").split("/"))
        g.write_json(armor.model(name, piece, quads, "mchosting:" + ref, at=(np.array(pivot, float), 1)),
                     "models", *(ref + ".json").split("/"), compact=True)
        g.write_json({"model": armor.plain(ref)}, "items", *(ref[5:] + ".json").split("/"))
    return used


def standing(lift=STRIKE, look=(0., 0.)):
    """The figure at work in one piece, for previews: how high the arm is and where he looks, in degrees."""
    p = Piece()
    p.extend(cialo())
    p.extend(glowa().moved(NECK, turned(look[1], look[0], 0)))
    p.extend(bark().moved(SHOULDER, kit._axis("y", INWARDS) @ kit._axis("x", lift * .45)))
    p.extend(ramie().moved(SHOULDER, kit._axis("y", INWARDS) @ kit._axis("x", lift)))
    return p.extend(stol().moved(WORK))
