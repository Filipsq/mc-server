"""The enemies of the Bamboo Grove, with elbows and knees: frogs of a village watch in straw and silk, a tortoise sage,
two pandas and a tiger with jade in its stripes. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_foes import grow
from legendy_gear import at


def straw_hat(b, y, r, mat="r_straw", band="r_cloth", z=0.):
    for i in range(4):
        s = r * (1 - .25 * i)
        b.box(-s, y + i * .85, -s + z, s * 2, .95, s * 2, mat)
    b.box(-r * .55, y + 1.6, -r * .55 + z, r * 1.1, .5, r * 1.1, band)


def frog(b, robe="r_silk", sash="r_cloth", skin="r_frog", head=True):
    """Bow-legged in a wrapped jacket, a mouth as wide as the head and eyes that stand above it."""
    gear.legs(b, 2.2, 5.6, 2.4, skin, "r_frog_d", skin, 5.2)
    b.part("shin")
    for x in (.8, 2, 3.2):
        b.pair(x, 0, 3.8, .9, .7, 1.4, "r_frog_d")
    b.part("body")
    b.box(-3.4, 4.4, -2.4, 6.8, 3, 4.8, robe)
    b.box(-3.2, 7, -2.2, 6.4, 4.8, 4.6, robe)
    b.box(-1.5, 8.4, 2.3, 3, 3.4, .5, "r_belly")
    b.pair(.6, 7.6, 2.4, 1.2, 4.2, .6, sash)
    b.box(-3.5, 6.4, -2.5, 7, 1.5, 5.2, sash)
    b.box(-3, 3.4, 2.3, 1.4, 4, .5, sash)
    hand = gear.arms(b, 4.1, 11, 4.2, 2, robe, skin, "r_frog_d", "r_linen")
    if head:
        b.part("head", (0, 11.8, .3))
        b.box(-3.6, 12, -2.8, 7.2, 3.6, 6, skin)
        b.box(-3.2, 11.4, -2, 6.4, 1.2, 5, "r_belly")
        b.box(-3.7, 13.2, 1, 7.4, .5, 2.4, "r_mouth")
        b.box(-3, 15.4, -2.4, 6, .8, 4.8, "r_frog_d")
        b.pair(1.3, 15, -.4, 2.5, 2.6, 2.8, skin)
        b.pair(1.6, 15.6, 2.2, 1.9, 1.7, .4, "r_eye")
        b.pair(2.2, 15.7, 2.5, .7, 1.5, .3, "r_black")
        b.pair(.4, 14.4, 3.1, .4, .4, .2, "r_frog_d")
    return hand


def bulwark(b):
    """The bulwark: a frog samurai in lacquered plates behind a door of bamboo."""
    hand = frog(b, "r_leather", "r_gold")
    b.part("body")
    for i in range(3):
        b.box(-3.7, 8 + i * 1.3, -2.6, 7.4, .9, 5.4, "r_cloth")
    b.pair(1, 2.8, -2.7, 2.7, 3.6, 5.5, "r_cloth_d")
    b.part("arm")
    for i in range(3):
        b.pair(2.9, 11 - i * 1.3, -1.7 - i * .1, 3 + i * .2, 1, 3.6, ("r_cloth", "r_gold")[i % 2])
    b.part("head")
    b.box(-4, 15.7, -3.2, 8, 1.3, 5.2, "r_iron_d")
    b.box(-4.6, 13.4, -3.6, 9.2, 2.6, 1.2, "r_cloth_d")
    b.pair(.6, 17, .6, 1, 3, 1, "r_gold")
    b.pair(1.5, 19, .6, 1, 2.6, 1, "r_gold")
    b.part("fore")
    x, y, z = -hand[0], hand[1] - 1.8, hand[2] + .6
    for i in range(5):
        b.box(x - 4.5 + i * 1.8, y - (i % 2) * .3, z - 6 - (i % 3) * .5, 1.7, 1.5, 12 + (i % 3), ("r_bamboo", "r_bamboo_d")[i % 2])
    for dz in (-4, 3):
        b.box(x - 4.8, y - .5, z + dz, 9.6, 2, 1.1, "r_cloth")
    b.box(x - 1.4, y - 1.2, z - 1.6, 2.8, 1.1, 2.8, "r_jade")
    gear.sword(b, hand, "r_cloth_d", "r_gold", "r_blade", 7.6)


def archer(b):
    hand = frog(b, "r_bamboo_d", "r_leather")
    b.part("head")
    straw_hat(b, 16.6, 5.2, z=-.4)
    gear.quiver(b, "r_bamboo", "r_wood", "r_cream", -2.8)
    gear.bow(b, hand, "r_bamboo", "r_jade", "r_linen", "r_cloth")


def tortoise(b):
    """The healer: a very old tortoise under a very big hat, a gourd hanging from his staff."""
    gear.legs(b, 2, 4.8, 2.6, "r_jade_d", "r_jade_d", "r_frog_d", 4)
    b.part("body")
    b.box(-3.4, 3.8, -1.6, 6.8, 7.6, 3.8, "r_belly")
    b.box(-3.6, 3, 1.4, 7.2, 5, 1.2, "r_silk")
    b.box(-1, 2.6, 2.4, 2, 6, .5, "r_gold")
    b.box(-4.6, 3.6, -3.2, 9.2, 8.6, 2, "r_jade_d")
    b.box(-3.8, 4.4, -4.8, 7.6, 7.2, 1.8, "r_jade")
    b.box(-2.4, 5.8, -5.9, 4.8, 4.6, 1.4, "r_jade_d")
    b.box(-3.2, 10.8, -1.8, 6.4, 1.2, 4.2, "r_silk")
    hand = gear.arms(b, 4.2, 10.6, 4, 2.2, "r_silk", "r_silk", "r_jade_d", "r_gold")
    b.part("head", (0, 11.4, 1))
    b.box(-1.5, 11, -.4, 3, 3, 2.6, "r_jade_d")
    b.box(-2.2, 12.6, .4, 4.4, 3.6, 4.2, "r_jade_d")
    b.box(-1.6, 12.8, 4.4, 3.2, 2, 1, "r_jade_d")
    b.pair(1, 14.6, 4.5, .9, .5, .3, "r_black")
    b.pair(.9, 15.2, 4.5, 1.6, .6, .7, "r_snow")
    b.box(-1.4, 9, 3.8, 2.8, 4, 1.2, "r_snow")
    b.box(-.8, 7.4, 4, 1.6, 1.8, .9, "r_snow")
    straw_hat(b, 16.4, 4.8, band="r_jade", z=1)
    gear.pole(b, hand, "r_bamboo", 10, 8, 1)
    at(b, hand, "r_wood", -.5, -10.6, -.5, 1, 1.2, 3.6)
    at(b, hand, "r_jade", -1.1, -13, 1.6, 2.2, 2.6, 2.2)
    at(b, hand, "r_foxfire", -.8, -14.2, 1.9, 1.6, 1.4, 1.6)


def ninja(b):
    hand = frog(b, "r_coal", "r_cloth", "r_frog_d")
    b.part("head")
    b.box(-3.8, 11.2, -3, 7.6, 2, 6.4, "r_coal")
    b.box(-3.8, 14, -3, 7.6, 1.6, 6.4, "r_coal")
    b.box(-.7, 12, -5.6, 1.4, 1.2, 2.8, "r_cloth")
    b.box(-.6, 9.4, -7, 1.2, 3.4, 1.4, "r_cloth")
    b.part("body")
    b.box(-3.4, 9, -4.2, 1, 1, 1.4, "r_iron_d")
    b.box(-1, 5.6, -3.6, 1, 8.6, 1, "r_wood")
    b.box(-1.2, 14, -3.8, 1.4, 2.4, 1.4, "r_cloth")
    gear.knives(b, hand, "r_cloth", "r_iron_d", "r_blade", 4.4)


def sapper(b):
    """The bomber: a bundle of rockets on his back, the biggest of them in his arms."""
    hand = frog(b, "r_dune", "r_cloth_d")
    b.part("head")
    b.box(-3.8, 14.2, -3, 7.6, 1.1, 6.3, "r_cloth")
    b.box(-.9, 13.9, 3.2, 1.8, 1.6, .4, "r_gold")
    b.part("body")
    for i in range(4):
        x, h = -3.2 + i * 1.7, (8, 10, 9, 7)[i]
        b.box(x, 4.6, -4.8 + (i % 2) * .6, 1.4, h, 1.4, ("r_cloth", "r_gold")[i % 2])
        b.box(x + .2, 4.6 + h, -4.6 + (i % 2) * .6, 1, 1.4, 1, "r_linen")
        b.box(x + .5, 6 + h, -4.3 + (i % 2) * .6, .4, .8, .4, "r_fire")
    b.box(-3.5, 7, -5, 7, .8, 2.6, "r_leather")
    gear.bomb(b, hand, "r_cloth", "r_gold", "r_fire", 4.4)


def panda(b, belt="r_cloth", big=1):
    """Round and heavy: black limbs, a white belly, small ears."""
    gear.legs(b, 2.7, 6, 3.6, "r_jackal", "r_jackal", "r_jackal", 4.8, "r_claw")
    b.part("body")
    b.box(-4.6, 4.8, -3.2, 9.2, 6, 7, "r_snow")
    b.box(-3.8, 5.6, 3.6, 7.6, 5, .9, "r_snow")
    b.box(-4.9, 10, -3.2, 9.8, 4, 6.6, "r_jackal")
    b.box(-4.8, 5, -3.4, 9.6, 1.7, 7.6, belt)
    b.box(-1.2, 2.2, 4, 1.2, 3.6, .5, belt)
    b.box(.4, 2.8, 4, 1.2, 3, .5, belt)
    hand = gear.arms(b, 6.2, 13, 3.4, 3.2, "r_jackal", "r_jackal", "r_jackal", "r_linen")
    b.part("head", (0, 13.8, .8))
    b.box(-3.7, 13.6, -2.4, 7.4, 5.8, 6.4, "r_snow")
    b.pair(3.3, 13.9, -1.4, .9, 3, 4.2, "r_snow")
    b.box(-1.7, 13.8, 3.9, 3.4, 2.2, 1.4, "r_snow")
    b.box(-.8, 15.4, 5.1, 1.6, .9, .5, "r_black")
    b.pair(.9, 15.6, 3.9, 2, 2, .3, "r_jackal")
    b.pair(1.4, 16.2, 4.1, .8, .8, .3, "r_foxfire")
    b.pair(2.2, 18.8, -1, 2.2, 2, 1.6, "r_jackal")
    return hand


def berserker(b):
    hand = panda(b)
    b.part("head")
    b.box(-3.9, 17.6, -2.6, 7.8, 1.1, 6.8, "r_cloth")
    b.box(-.7, 15, -5.4, 1.4, 3.6, 3, "r_cloth")
    b.box(-2.6, 14, 5, .6, 1.4, .3, "r_mouth")
    b.part("body")
    b.box(-5.1, 11.6, -3.4, 10.2, .9, 7, "r_leather")
    for i in range(6):
        b.box(-4.2 + i * 1.5, 10.6 - abs(i - 2.5) * -.3, 3.3, 1, 1.2, 1, "r_wood")
    gear.axes(b, hand, "r_bamboo_d", "r_iron_d", "r_blade")


def trader(b):
    """The treasurer: teas, silks and coins on a carrying frame."""
    hand = frog(b, "r_plum", "r_gold")
    b.part("head")
    b.box(-3, 16, -2.6, 6, 1.6, 3.4, "r_plum")
    b.box(-.7, 17.4, -1.6, 1.4, 1.4, 1.4, "r_gold")
    b.part("body")
    b.pair(3.2, 3, -6.6, .8, 14.6, .8, "r_bamboo")
    b.box(-3.6, 3.4, -7.4, 7.2, 4.2, 4.8, "r_wood")
    b.box(-3.4, 7.8, -7.2, 6.8, 2.8, 4.4, "r_cloth")
    b.box(-3.2, 10.8, -7, 6.4, 2.6, 4, "r_silk")
    b.box(-3, 13.6, -6.8, 6, 2.2, 3.6, "r_gold")
    b.box(-4.8, 16.6, -8, 9.6, .8, 6, "r_straw")
    b.box(-1, 4.4, -7.8, 2, 2, .6, "r_gold")
    gear.purse(b, hand, "r_cloth", "r_gold")


def scribe(b):
    """The enchanter: a court scribe who fights with a brush."""
    hand = frog(b, "r_snow", "r_plum")
    b.part("head")
    b.box(-2.4, 16, -2, 4.8, 2.4, 3.6, "r_coal")
    b.box(-1.6, 18.2, -2.4, 3.2, 2.2, 1.6, "r_coal")
    b.pair(2.2, 16.8, -1.4, 3.4, .7, 1.2, "r_coal")
    b.pair(1.2, 10, 2.8, .5, 2.6, .5, "r_coal")
    b.part("body")
    b.box(-3.6, 1.6, -2.5, 7.2, 3.4, 5, "r_snow")
    b.pair(4.4, 5, -1.6, 1, 4, 3.4, "r_snow")
    gear.wand(b, hand, "r_bamboo", "r_foxfire", 6)
    at(b, hand, "r_cloth", -.6, -6, -.55, 1.2, .8, 1.2)
    gear.book(b, hand, "r_jade_d", "r_linen", "r_foxfire")


def tiger(b):
    """The tracker: a tiger striped with jade."""
    y = gear.beast(b, "r_cream_d", "r_dune", "r_cream", "r_foxfire", 1.05, 2, .3, tail=False)
    b.box(-1.9, y, 8, 3.8, 1.8, 1.8, "r_cream")
    b.pair(2.4, y - .4, 4.4, 1.2, 3.2, 2.4, "r_cream")
    b.pair(1.4, y + 4, 5.2, 1.7, 1.7, 1, "r_dune")
    for i in range(3):
        b.box(-1.2 + i * .1, y + 4.3, 5.4 + i * 1.1, 2.4 - i * .2, .5, .6, "r_jade_d")
    b.part("body")
    for i in range(5):
        z = -6.2 + i * 2.1
        w = (5, 5, 5.9, 6.7, 6.7)[i]
        b.box(-w / 2, 7.2 + (i % 2) * .8, z, w, 4.1 + min(i, 3) * .3, .8, "r_jade_d")
    b.box(-3.4, 6.2, 3.8, 6.8, 5.2, 1, "r_cream")
    b.box(-.9, 9, -9.6, 1.8, 1.6, 3.4, "r_cream_d")
    b.box(-.9, 9.6, -12.2, 1.8, 1.6, 3, "r_jade_d")
    b.box(-.9, 11, -13.6, 1.8, 3, 1.8, "r_cream_d")
    b.box(-1, 13.6, -13.4, 2, 1.8, 2, "r_foxfire")
    grow(b, 1.2)


def warden(b):
    """The master of the grove: a panda monk with prayer beads and a glaive of jade."""
    hand = panda(b, "r_silk")
    b.part("body")
    b.box(-4.9, 9.6, -3.5, 9.8, 1.2, 7.4, "r_gold")
    b.box(-5.1, 12.8, -3.5, 5.4, 1.6, 7.3, "r_silk")
    for i in range(7):
        b.box(-3.9 + i * 1.15, 11.4 - (3 - abs(i - 3)) * .9, 3.4, 1.1, 1.1, 1, ("r_jade", "r_wood")[i % 2])
    b.part("head")
    straw_hat(b, 19, 6.4, band="r_silk", z=.6)
    b.box(-1.2, 11.6, 4.2, 2.4, 2.6, 1, "r_snow")
    gear.glaive(b, hand, "r_bamboo", "r_gold", "r_jade")


ROLES = {0: bulwark, 1: archer, 2: tortoise, 3: ninja, 4: sapper, 5: berserker, 6: trader, 7: scribe, 8: tiger,
         9: warden}


def draw(b, region, role):
    ROLES[role](b)
