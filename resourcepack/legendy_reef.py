"""The enemies of the Coral Reef, with elbows and knees: fishmen with a sail on their back, a turtle behind its own
shell, a shark, a drifting jellyfish, a puffer fish and a coral crab. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_gear import at


def fish(b, skin="r_reef", dark="r_reef_d", fin="r_fin", head=True, vest=None):
    """Hunched and wide-mouthed, eyes on the sides of the head, fins on the calves, the forearms and the back."""
    gear.legs(b, 1.8, 7, 2.4, skin, dark, dark, 5)
    b.pair(3, 1.4, -2, .5, 2.6, 2, fin)
    b.pair(.5, 0, 3.6, 2.8, .7, 1.4, fin)
    b.part("body")
    b.box(-3, 6, -2, 6, 3, 4, dark)
    b.box(-3.4, 8.4, -2.2, 6.8, 4.6, 4.8, vest or skin)
    b.box(-2.4, 6.4, 1.8, 4.8, 5.8, 1, "r_pearl")
    b.box(-3.2, 7.6, -2.3, 6.4, 1, 5, "r_leather")
    b.box(-.9, 7.4, 2.6, 1.8, 1.5, .6, "r_gold")
    b.box(-3, 12.4, -2, 6, 1.4, 4.2, dark)
    for i, h in enumerate((2.6, 3.6, 3)):
        b.box(-.35, 11.6 - i * 2.4, -3.8 + (i == 2) * .5, .7, h, 2, fin)
    hand = gear.arms(b, 4.3, 12.2, 4.4, 2, skin, skin, dark)
    b.pair(5.3, 6.4, -1.8, .5, 2.8, 1.8, fin)
    if head:
        b.part("head", (0, 13, .4))
        b.box(-3, 13, -2.4, 6, 5, 5, skin)
        b.box(-2.6, 13, 2.2, 5.2, 3.4, 1.8, skin)
        b.box(-2.7, 17.4, -2, 5.4, 1, 4, dark)
        b.box(-2.8, 13.6, 3.2, 5.6, .9, 1.1, "r_mouth")
        b.box(-2.9, 12.6, 1.6, 5.8, 1.1, 2.8, "r_pearl")
        for x in (-2, -.4, 1.2):
            b.box(x, 13.5, 4, .7, .8, .4, "r_bone")
        b.pair(2.7, 15, .4, 1.2, 2.4, 2.4, "r_pearl")
        b.pair(3.7, 15.4, .9, .4, 1.6, 1.5, "r_black")
        b.pair(3, 13.2, -1.8, .5, 2.6, 1.8, fin)
        b.pair(3.3, 13.8, -3.4, .4, 2, 1.8, fin)
        for i, (z, h) in enumerate(((1.4, 1.6), (-.4, 2.8), (-2.2, 3.4))):
            b.box(-.4, 18, z, .8, h, 1.6, fin)
    return hand


def turtle(b):
    """The bulwark: a sea turtle that carries half of a giant clam and hides behind it."""
    gear.legs(b, 2.4, 6.4, 3.4, "r_kelp", "r_reef_d", "r_reef_d", 4.4, "r_claw", "r_gold")
    b.part("body")
    b.box(-3.8, 5, -1.6, 7.6, 8.4, 4, "r_linen")
    b.box(-3.2, 6.6, 2.2, 6.4, .5, .4, "r_linen_d")
    b.box(-3.2, 9.4, 2.2, 6.4, .5, .4, "r_linen_d")
    b.box(-.3, 5.4, 2.2, .6, 7.4, .4, "r_linen_d")
    b.box(-4.8, 4.6, -3, 9.6, 9.4, 2, "r_shell_d")
    b.box(-4.2, 5.2, -4.8, 8.4, 8.4, 2, "r_shell")
    b.box(-3, 6.4, -6, 6, 6, 1.6, "r_shell")
    for x, y, h in ((-3.4, 12.6, 2.6), (1.8, 13, 3.4), (-.6, 12.4, 2)):
        b.box(x, y, -5, 1.3, h, 1.3, "r_coral")
    hand = gear.arms(b, 5.2, 12.6, 4.4, 2.8, "r_reef_d", "r_reef_d", "r_reef", "r_gold")
    b.part("head", (0, 13, 1.4))
    b.box(-2.3, 12.6, .4, 4.6, 4.2, 4.4, "r_reef_d")
    b.box(-1.8, 12.6, 4.6, 3.6, 2.8, 1.4, "r_reef")
    b.box(-1.2, 12.3, 5.6, 2.4, 1.6, .7, "r_beak")
    b.pair(1.1, 14.9, 4.6, 1.2, 1.1, .5, "r_aqua")
    b.box(-2.7, 16.2, 0, 5.4, 1.4, 5, "r_shell")
    b.box(-.8, 17.4, .6, 1.6, 1.8, 3.4, "r_shell_d")
    b.part("fore")
    x, y, z = -hand[0], hand[1] - 2.2, hand[2]
    for i, (w, d) in enumerate(((3, 3.2), (6.4, 3), (8.8, 3), (9.6, 3))):
        b.box(x - w / 2, y - (i in (1, 2)) * .5, z - 6 + i * 3, w, 1.3, d, ("r_pearl", "r_coral")[i % 2])
    b.box(x - 1.3, y - 1.3, z - 1.4, 2.6, 1.2, 2.6, "r_pearl")
    at(b, hand, "r_bone", -.7, -.7, -2, 1.4, 1.4, 7)
    at(b, hand, "r_coral", -1.6, -1.6, 4.6, 3.2, 3.2, 4.4)
    for dx, dy, dz in ((-2.4, -.5, 5.4), (1.4, -.5, 6.4), (-.5, -2.6, 6.6), (-.5, 1.4, 5.4)):
        at(b, hand, "r_bone", dx, dy, dz, 1, 1.2, 1)


def archer(b):
    hand = fish(b, "r_reef", vest="r_kelp")
    gear.quiver(b, "r_kelp", "r_wood", "r_fin", -3)
    gear.bow(b, hand, "r_coral", "r_pearl", "r_aqua")


def jelly(b):
    """The healer: a jellyfish as tall as a man, a lamp inside its bell, ribbons for legs."""
    b.part("body")
    b.box(-1.8, 7.6, -1.8, 3.6, 5, 3.6, "r_pearl")
    b.box(-2.4, 11.6, -2.2, 4.8, 2.2, 4.4, "r_coral")
    for i in range(5):
        for j in range(3):
            h = 5.4 + (i * 5 + j * 3) % 4 * 1.1
            if (i + j) % 2 == 0:
                b.box(-3 + i * 1.3, 8.6 - h, -1.8 + j * 1.4, .7, h, .6, ("r_fin", "r_coral", "r_aqua")[(i + j * 2) % 3])
    hand = gear.arms(b, 3.4, 12.4, 5, 1.4, "r_coral", "r_pearl", "r_coral")
    b.part("head", (0, 13.6, 0))
    b.box(-2.4, 13.2, -2.2, 4.8, 3, 4.4, "r_pearl")
    b.pair(.6, 14, 2.1, 1.2, 1.5, .3, "r_black")
    b.pair(.8, 14.6, 2.3, .5, .6, .2, "r_aqua")
    b.box(-5.2, 15.8, -5, 10.4, 1.2, 10, "r_fin")
    b.box(-4.8, 16.8, -4.6, 9.6, 2, 9.2, "r_coral")
    b.box(-3.8, 18.6, -3.6, 7.6, 1.6, 7.2, "r_coral")
    b.box(-2.2, 20, -2, 4.4, 1, 4, "r_pearl")
    for i in range(6):
        b.box(-5 + i * 1.8, 14.2 - (i % 2) * .8, 4.5, .8, 2.4, .5, "r_aqua")
        b.box(-5 + i * 1.8, 14.2 - (i % 2) * .8, -5, .8, 2.4, .5, "r_fin")
    gear.pole(b, hand, "r_bone")
    at(b, hand, "r_coral", -1.8, -10, -.6, 3.6, 1.2, 1.2)
    at(b, hand, "r_coral", -2, -12.6, -.5, 1, 3, 1)
    at(b, hand, "r_coral", 1, -12.6, -.5, 1, 3, 1)
    at(b, hand, "r_aqua", -.9, -12.4, -.9, 1.8, 2, 1.8)


def eel(b):
    """The assassin: a moray, narrow and dark, with a long jaw and two urchin spines."""
    hand = fish(b, "r_deep", "r_deep_d", "r_aqua", head=False)
    b.part("head", (0, 13, .4))
    b.box(-2, 13, -3, 4, 4.4, 5, "r_deep")
    b.box(-1.7, 14, 1.8, 3.4, 2.8, 4.2, "r_deep")
    b.box(-1.5, 12.4, 1.4, 3, 1, 4, "r_deep_d")
    b.box(-1.5, 13.4, 1.8, 3, .7, 3.9, "r_mouth")
    for z in (3, 4.2, 5.2):
        b.pair(1, 13.2, z, .5, 1, .5, "r_bone")
    b.pair(1.5, 15.4, 2.6, .5, 1, 1.4, "r_eye")
    for i in range(4):
        b.box(-.35, 16.8 - i * .5, 2 - i * 2, .7, 1.8, 1.8, "r_aqua")
    b.part("body")
    b.box(-1, 4, -5, 2, 2.4, 3.4, "r_deep")
    b.box(-.7, 2.8, -7.4, 1.4, 1.8, 3, "r_deep_d")
    gear.knives(b, hand, "r_leather", "r_coral", "r_obsid", 4.4)


def puffer(b):
    """The bomber: a puffer fish that has swallowed the charge itself."""
    gear.legs(b, 1.7, 4.6, 2, "r_beak", "r_beak", "r_fin", 4.4)
    b.part("body")
    gear.ball(b, 9.6, 5.6, "r_beak", "r_pearl")
    b.box(-3.6, 5, 4.4, 7.2, 4, 1.4, "r_pearl")
    b.part("head", (0, 9.6, 0))
    b.box(-1.6, 7.6, 5.5, 3.2, 1.8, .6, "r_coral")
    b.box(-1, 8, 5.9, 2, 1, .5, "r_mouth")
    b.pair(2.2, 10.2, 4.7, 2.4, 2.6, 1.3, "r_pearl")
    b.pair(2.8, 10.6, 5.8, 1.3, 1.7, .4, "r_black")
    b.part("body")
    for x, y, z in ((3.6, 13.4, 1.6), (4.4, 12, -3.4), (5.2, 6.4, 1), (5, 6.6, -3), (2, 14.4, -2)):
        b.pair(x, y, z, .8, 1.7, .8, "r_bone")
    b.box(-.4, 14.6, -1.6, .8, 2.6, 4, "r_fin")
    b.box(-.4, 7, -8, .8, 5, 2.6, "r_fin")
    hand = gear.arms(b, 6.6, 11, 5.4, 1.6, "r_beak", "r_beak", "r_fin")
    gear.bomb(b, hand, "r_deep_d", "r_gold", "r_fire", 4)


def shark(b):
    """The berserker: broad, bent forward, a row of teeth and the anchors of two ships."""
    gear.legs(b, 2.6, 7, 3.2, "r_shark", "r_shark", "r_deep_d", 4.6, "r_bone")
    b.part("body")
    b.box(-3.8, 6, -2.4, 7.6, 4, 5, "r_shark")
    b.box(-4.2, 5.4, -2.6, 8.4, 2, 5.4, "r_kelp")
    b.box(-1.3, 5.6, 2.6, 2.6, 2, .7, "r_gold")
    b.box(-5, 9.2, -2.8, 10, 5.6, 6.6, "r_shark")
    b.box(-3.4, 7, 2.4, 6.8, 6.8, 1.6, "r_pearl")
    b.box(-.6, 12.6, -5.6, 1.2, 5, 3.4, "r_deep_d")
    b.box(-.6, 16.4, -6.8, 1.2, 1.8, 2, "r_deep_d")
    for i in range(3):
        b.pair(4.9, 9.8 + i * 1.4, 1.4 - i * .2, .3, .6, 2, "r_mouth")
    hand = gear.arms(b, 6.5, 13.4, 3.4, 3.2, "r_shark", "r_shark", "r_deep_d", "r_iron")
    b.part("head", (0, 13.4, 3))
    b.box(-3, 13, 1.6, 6, 4.4, 4.4, "r_shark")
    b.box(-2.6, 14.6, 5.6, 5.2, 2.6, 2.8, "r_shark")
    b.box(-1.8, 15, 8.2, 3.6, 1.8, 1.4, "r_shark")
    b.box(-2.4, 13.4, 5.4, 4.8, 1.4, 2.8, "r_mouth")
    b.box(-2.6, 12.2, 3.4, 5.2, 1.3, 4.2, "r_pearl")
    for i in range(4):
        b.box(-2.2 + i * 1.3, 13.9, 7.9, .7, .9, .5, "r_bone")
        b.box(-1.9 + i * 1.2, 13.2, 7.1, .6, .9, .5, "r_bone")
    b.pair(2.4, 15.6, 5, .6, .9, 1.1, "r_ruby")
    b.part("fore")
    gear.both(b, hand, "r_iron", -.6, -.6, -3, 1.2, 1.2, 11.6)
    gear.both(b, hand, "r_iron_d", -.7, -4.4, 6.6, 1.4, 8.8, 1.6)
    gear.both(b, hand, "r_iron", -.6, -5.4, 4.4, 1.2, 2, 3)
    gear.both(b, hand, "r_iron", -.6, 3.4, 4.4, 1.2, 2, 3)
    gear.both(b, hand, "r_kelp", -.8, -1.8, 4, 1.6, 2.6, 1.4)


def trader(b):
    """The treasurer: a hermit crab's shell full of pearls on his back."""
    hand = fish(b, "r_coral", "r_shell_d", vest="r_lapis")
    b.part("body")
    b.box(-4.2, 5, -7.4, 8.4, 7.6, 5, "r_pearl")
    b.box(-3.4, 12.2, -6.8, 6, 2.4, 4.2, "r_shell")
    b.box(-2.2, 14.4, -6.2, 3.8, 2, 3.2, "r_pearl")
    b.box(-1.2, 16.2, -5.6, 2, 1.8, 2, "r_shell")
    b.pair(2.2, 7, -8.2, 1.6, 3.6, 1.2, "r_shell")
    b.box(-1.7, 6.4, -8.4, 3.4, 3, 1.4, "r_gold")
    b.part("head")
    b.box(-3.3, 18, -2.4, 6.6, 1, 5, "r_gold")
    b.box(-.9, 18.8, 1.4, 1.8, 1.8, 1.4, "r_pearl")
    gear.purse(b, hand, "r_kelp", "r_gold")


def seer(b):
    """The enchanter: an octopus in the robe of a scholar, eight arms for a beard."""
    b.part("leg", (1.6, 6.4, 0))
    b.pair(.3, 3, -1.4, 2.8, 4, 2.8, "r_plum")
    b.part("shin", (1.6, 3.2, 0))
    b.pair(.2, 0, -1.6, 3, 3.6, 3.4, "r_plum")
    b.part("body")
    b.box(-3.4, 4.4, -2.4, 6.8, 5, 4.8, "r_plum")
    b.box(-3.1, 9, -2.1, 6.2, 4, 4.4, "r_plum")
    b.box(-.8, 4.4, 2.3, 1.6, 8.4, .5, "r_gold")
    b.box(-3.6, 11.8, -2.4, 7.2, 1.6, 5, "r_gold")
    hand = gear.arms(b, 4.2, 12.4, 4.6, 2.2, "r_plum", "r_plum", "r_coral", "r_gold")
    b.part("head", (0, 13, .4))
    b.box(-3, 13.4, -2.4, 6, 4.6, 5, "r_coral")
    b.box(-3.6, 16.4, -3.6, 7.2, 5.4, 6.8, "r_coral")
    b.box(-2.8, 21.4, -3.2, 5.6, 1.2, 5.6, "r_pearl")
    b.pair(1.2, 15, 2.4, 1.8, 1.6, .5, "r_eye")
    b.pair(1.4, 15.6, 2.8, 1.4, .5, .3, "r_black")
    for i in range(5):
        h = (4.4, 6, 5, 6.4, 4)[i]
        b.box(-2.9 + i * 1.2, 13.8 - h, 2 + (i % 2) * .6, 1, h, 1, ("r_coral", "r_pearl")[i % 2])
        b.box(-2.9 + i * 1.2, 13.4 - h, 2.8 + (i % 2) * .6, 1, 1, 1.2, "r_coral")
    gear.wand(b, hand, "r_bone", "r_aqua")
    gear.book(b, hand, "r_deep", "r_pearl", "r_aqua")


def hunter(b):
    """The tracker: a swordfish with a long bill and a trident."""
    hand = fish(b, "r_deep", "r_deep_d", "r_fin", head=False)
    b.part("head", (0, 13, .4))
    b.box(-2.4, 13, -2.6, 4.8, 4.6, 5.4, "r_deep")
    b.box(-1.8, 13, 2.6, 3.6, 3, 2.4, "r_deep")
    b.box(-1.9, 12.7, 1, 3.8, 1, 3.6, "r_pearl")
    b.box(-.6, 14.4, 4.8, 1.2, 1.1, 4.4, "r_deep_d")
    b.box(-.4, 14.6, 9, .8, .7, 3.6, "r_bone")
    b.pair(2.2, 15, .8, .7, 1.8, 1.8, "r_pearl")
    b.pair(2.7, 15.3, 1.2, .4, 1.1, 1, "r_black")
    for i, h in enumerate((3, 5, 4, 2.6)):
        b.box(-.35, 17, 1 - i * 1.7, .7, h, 1.5, "r_fin")
    b.part("body")
    b.box(-3.8, 11.6, -2.6, 7.6, 1.6, 5.6, "r_iron")
    gear.trident(b, hand, "r_wood", "r_gold", "r_blade")


def crab(b):
    """The warden, built like the scorpion: its head is the pair of eyes, its arms are the claws."""
    b.part("body")
    b.box(-5.6, 3.6, -4.4, 11.2, 3, 8.8, "r_shell_d")
    b.box(-6.2, 5.6, -4.8, 12.4, 2.8, 9, "r_shell")
    b.box(-4.8, 8.2, -4, 9.6, 1.6, 7, "r_shell")
    b.box(-4.4, 3, -3.6, 8.8, 1, 7.6, "r_pearl")
    b.box(-2.4, 4, 4.2, 4.8, 1.8, .7, "r_mouth")
    b.pair(.4, 3.4, 4.6, 1.2, 2, .8, "r_pearl")
    for x, z, h in ((-4, -2.4, 4), (-1.2, -3.2, 5.6), (2, -2, 4.4), (3.6, .4, 2.6), (-2.8, .6, 2.4)):
        b.box(x, 9.4, z, 1.5, h, 1.5, "r_coral")
        b.box(x - .9, 9 + h * .6, z + .3, 1, 1.8, .9, "r_coral")
    for i in range(4):
        b.pair(.8 + i * 1.3, 7.6, 4 - i * .2, .8, .9, .7, "r_pearl")
    b.part("head", (0, 8, 3.4))
    b.pair(1.2, 7.8, 3.2, .9, 3.6, .9, "r_shell_d")
    b.pair(.8, 11, 2.8, 1.8, 1.8, 1.8, "r_pearl")
    b.pair(1.2, 11.4, 4.5, 1, 1.1, .3, "r_black")
    b.part("arm", (5.4, 6, 2.6))
    b.pair(4.8, 4.6, 2, 2.6, 2.6, 3.4, "r_shell_d")
    b.pair(5.2, 4, 4.8, 4.2, 4.4, 4, "r_shell")
    b.pair(5.4, 6.6, 8, 3.8, 1.9, 4.4, "r_shell")
    b.pair(5.8, 4, 8, 3, 1.5, 3.8, "r_shell_d")
    b.pair(6, 5.8, 9, 2.4, .8, 3, "r_bone")
    b.part("leg", (5, 5, -.6))
    for z in (-3.8, -1.2, 1.4):
        b.pair(5.2, 4.2, z, 3.4, 1.4, 1.4, "r_shell_d")
        b.pair(8, 1.6, z, 1.3, 3.6, 1.3, "r_shell")
        b.pair(8.4, 0, z + .2, .8, 1.8, .9, "r_bone")


ROLES = {0: turtle, 1: archer, 2: jelly, 3: eel, 4: puffer, 5: shark, 6: trader, 7: seer, 8: hunter, 9: crab}


def draw(b, region, role):
    ROLES[role](b)
