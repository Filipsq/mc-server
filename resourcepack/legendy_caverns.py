"""The enemies of the Crystal Caves, with elbows and knees: moles who mine here, knights grown over with crystal, a
prism that heals, a spider of amethyst, a golem and a wolf. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_foes import grow
from legendy_gear import at


def cluster(b, x, y, z, k=1., mats=("r_ame", "r_ame_d", "r_prism"), mirrored=False):
    """A handful of crystals growing upwards."""
    put = b.pair if mirrored else b.box
    for i, (dx, dz, h, w) in enumerate(((0, 0, 4.4, 1.5), (1.3, .5, 2.8, 1.2), (-1.1, -.3, 3.2, 1.2), (.3, -1.2, 2.2, 1.1))):
        put(x + dx * k, y, z + dz * k, w * k, h * k, w * k, mats[i % len(mats)])
        put(x + (dx + w * .22) * k, y + h * k, z + (dz + w * .22) * k, w * .56 * k, .8 * k, w * .56 * k, "r_glow_a" if i == 0 else "r_prism")


def mole(b, vest="r_leather", lamp=True):
    """Short and wide, a pink snout, hands like shovels."""
    gear.legs(b, 1.9, 4.6, 2.6, "r_parka", "r_parka", "r_leather", 4)
    b.part("body")
    b.box(-3.6, 3.8, -2.6, 7.2, 4, 5.2, "r_parka")
    b.box(-3.4, 7.2, -2.4, 6.8, 4, 4.9, "r_mole")
    b.pair(1.2, 7, -2.6, 1.2, 4.4, 5.4, vest)
    b.box(-3.8, 6.4, -2.8, 7.6, 1.1, 5.6, "r_leather")
    b.box(-1, 6.2, 2.7, 2, 1.5, .5, "r_gold")
    hand = gear.arms(b, 4.4, 10.6, 3.8, 2.2, "r_mole", "r_mole", "r_coral")
    b.part("fore")
    for x in (3.2, 4.1, 5):
        b.pair(x, 2.9, .4, .6, 1.2, 1, "r_bone")
    b.part("head", (0, 11, .6))
    b.box(-3, 11, -2.4, 6, 4.6, 5, "r_mole")
    b.box(-2, 11, 2.4, 4, 2.8, 1.6, "r_mole")
    b.box(-1.2, 11.6, 3.8, 2.4, 1.9, 1.6, "r_coral")
    b.box(-.7, 12, 5.2, 1.4, 1.1, .7, "r_mouth")
    b.pair(1.5, 13.6, 2.5, .9, .8, .3, "r_black")
    b.pair(1.5, 11.4, 3.4, 1.8, .3, .3, "r_snow")
    b.box(-.6, 10.6, 3.2, 1.2, .8, .5, "r_bone")
    if lamp:
        b.box(-3.3, 14.8, -2.7, 6.6, 1.6, 5.8, "r_gold")
        b.box(-2.5, 16.2, -2.2, 5, 1.2, 4.6, "r_gold")
        b.box(-4, 14.6, -3.2, 8, .7, 7, "r_gold")
        b.box(-1.1, 15.4, 2.9, 2.2, 1.9, 1, "r_iron")
        b.box(-.7, 15.7, 3.8, 1.4, 1.3, .4, "r_eye")
    return hand


def knight(b):
    """Dark plate; crystals have broken through at the shoulders and the helmet."""
    gear.legs(b, 2, 8, 2.6, "r_rock_d", "r_iron", "r_iron_d", 4.2, cuff="r_ame")
    b.part("body")
    b.box(-3, 7.2, -2, 6, 3, 4.2, "r_rock_d")
    b.box(-3.9, 9.6, -2.6, 7.8, 5.2, 5.4, "r_iron")
    b.box(-1.3, 10.6, 2.6, 2.6, 2.6, .8, "r_glow_a")
    b.box(-3.4, 8.8, -2.3, 6.8, 1, 4.8, "r_ame_d")
    b.pair(1.6, 5.4, -2.2, 1.9, 3.2, 4.6, "r_iron")
    b.box(-1.2, 3.6, 2, 2.4, 5, .5, "r_plum")
    hand = gear.arms(b, 5.2, 14, 4.8, 2.4, "r_rock_d", "r_iron", "r_iron_d", "r_ame")
    b.part("arm")
    b.pair(3.8, 13.4, -1.9, 3.4, 1.8, 4, "r_iron")
    cluster(b, 5.2, 15, -.4, .72, mirrored=True)
    b.part("head", (0, 14.8, .3))
    b.box(-2.4, 14.8, -2.2, 4.8, 4.8, 4.8, "r_iron")
    b.box(-2.1, 16.6, 2.4, 4.2, .9, .5, "r_glow_a")
    b.box(-.5, 14.8, 2.6, 1, 1.8, .5, "r_iron_d")
    b.box(-.4, 17.6, 2.4, .8, 2.4, .8, "r_iron_d")
    for i, h in enumerate((2, 3.6, 4.6, 3.4)):
        b.box(-.6, 19.2, 1.4 - i * 1.3, 1.2, h, 1.2, ("r_ame", "r_prism")[i % 2])
    return hand


def bulwark(b):
    hand = knight(b)
    gear.sword(b, hand, "r_leather", "r_iron_d", "r_prism", 7)
    b.part("fore")
    # A slab broken out of a geode: stone at the rim, crystal inside.
    x, y, z = -hand[0], hand[1] - 1.8, hand[2] + .4
    b.box(x - 4.4, y, z - 5, 8.8, 1.2, 10, "r_rock")
    b.box(x - 3.2, y, z - 6.4, 6.4, 1.2, 12.8, "r_rock")
    b.box(x - 3.2, y - .6, z - 4.4, 6.4, .8, 8.8, "r_ame")
    for dx, dz, h in ((-1.8, -2.6, 1.6), (.4, -.8, 2.6), (-1.4, 1.4, 2), (1, 2.6, 1.4), (1.2, -3.6, 1.2)):
        b.box(x + dx, y - .5 - h, z + dz, 1.3, h, 1.3, ("r_ame_d", "r_prism")[int(h * 5) % 2])
    b.box(x - .6, y - 2, z - 1.4, 1.2, 1.5, 1.2, "r_glow_a")


def archer(b):
    hand = mole(b, "r_kelp")
    gear.quiver(b, "r_leather", "r_wood", "r_prism", -2.8)
    gear.bow(b, hand, "r_ame_d", "r_prism", "r_glow_a")


def prism(b):
    """The healer: a floating crystal with a face cut into it; shards circle it like a collar."""
    b.part("body")
    for r, y, h, m in ((.8, 1.4, 1.8, "r_glow_a"), (1.5, 3, 2.2, "r_prism"), (2.3, 5, 2.6, "r_ame"), (3, 7.4, 4.4, "r_ame")):
        b.box(-r, y, -r, r * 2, h, r * 2, m)
    b.box(-3.2, 9, -2.2, 6.4, 1, 4.4, "r_gold")
    b.box(-1.1, 7.8, 2.9, 2.2, 3, .5, "r_glow_a")
    b.pair(4, 9.4, -1, 1, 2.6, 1.4, "r_prism")
    b.pair(3.6, 5.4, 1.6, .8, 2, .8, "r_prism")
    b.box(-.6, 9, -5, 1.2, 3.4, 1.2, "r_prism")
    hand = gear.arms(b, 4.8, 12.6, 5.4, 1.4, "r_ame_d", "r_prism", "r_ame")
    b.part("head", (0, 12.6, 0))
    b.box(-2.6, 12.4, -2.4, 5.2, 4.6, 4.8, "r_prism")
    b.box(-2, 16.8, -1.8, 4, 2.4, 3.6, "r_ame")
    b.box(-1.2, 19, -1.1, 2.4, 2, 2.2, "r_prism")
    b.pair(.6, 14.2, 2.3, 1.2, 1.2, .3, "r_glow_a")
    b.box(-3, 12, -2.8, 6, 1, 5.6, "r_gold")
    b.pair(2.8, 15.4, -.7, 1, 3.4, 1.4, "r_ame")
    gear.pole(b, hand, "r_gold")
    at(b, hand, "r_gold", -1.6, -9.6, -.5, 3.2, .9, 1)
    at(b, hand, "r_prism", -1, -13, -1, 2, 3.6, 2)
    at(b, hand, "r_glow_a", -.6, -14.2, -.6, 1.2, 1.4, 1.2)


def spider(b):
    """The assassin, built like the scorpion: the head carries the fangs, the arms are the front pair of legs."""
    b.part("body")
    b.box(-2.6, 3.6, -1.4, 5.2, 3, 5, "r_rock_d")
    b.box(-3.6, 3.8, -8, 7.2, 4.6, 6.8, "r_rock_d")
    b.box(-2.8, 8.2, -7.2, 5.6, 1.2, 5.2, "r_rock")
    b.box(-1.6, 4.4, -9, 3.2, 3, 1.4, "r_rock")
    for x, z, k in ((-2.2, -5.6, .9), (1, -6.4, 1.1), (-.4, -3.4, .7)):
        cluster(b, x, 8.6, z, k)
    b.part("head", (0, 5.4, 3.4))
    b.box(-2, 4, 3.2, 4, 2.8, 2.6, "r_rock")
    b.pair(.3, 5.4, 5.7, .8, .8, .3, "r_glow_a")
    b.pair(1.3, 5.7, 5.7, .6, .6, .3, "r_glow_a")
    b.pair(.8, 6.3, 5.6, .5, .4, .3, "r_glow_a")
    b.pair(.5, 2.4, 5, 1, 2, 1, "r_prism")
    b.part("arm", (2.4, 5.4, 2.6))
    b.pair(2, 5.4, 2.6, 1.4, 1.4, 5.4, "r_rock_d")
    b.pair(2.1, 7, 6.6, 1.2, 1.2, 3.4, "r_ame_d")
    b.pair(2.2, 1, 9.2, 1, 6.6, 1.2, "r_ame")
    b.pair(2.4, 0, 9.5, .6, 1.2, .7, "r_prism")
    b.part("leg", (2.6, 5, -.4))
    for z, k in ((-3.4, 1), (-1, 1.1), (1.2, .95)):
        b.pair(2.4, 5, z, 4 * k, 1.3, 1.2, "r_rock_d")
        b.pair(2.4 + 3.4 * k, 6, z + .1, 2.6, 1.3, 1, "r_ame_d")
        b.pair(4.6 + 3.4 * k, .8, z + .1, 1, 6, 1, "r_ame")
        b.pair(4.8 + 3.4 * k, 0, z + .3, .6, 1, .6, "r_prism")


def sapper(b):
    hand = mole(b, "r_cloth")
    b.part("body")
    for i in range(3):
        b.box(-3 + i * 2.1, 4.6, -4.6, 1.8, 6, 1.8, "r_cloth")
        b.box(-2.4 + i * 2.1, 10.4, -4, .6, 1.4, .6, "r_fur_l")
    b.box(-3.4, 6.8, -4.9, 6.8, .9, 2.4, "r_leather")
    b.part("head")
    b.pair(.5, 13, 2.7, 2, 1.8, .8, "r_iron")
    b.pair(.9, 13.4, 3.3, 1.2, 1, .4, "r_glow_a")
    gear.bomb(b, hand, "r_rock", "r_iron_d", "r_glow_a", 4.6)


def golem(b):
    """The berserker: a boulder split open, crystals for a heart, a mane and knuckles."""
    gear.legs(b, 2.9, 5.8, 3.8, "r_rock", "r_rock_d", "r_rock", 5)
    b.part("body")
    b.box(-3.4, 4.8, -2.6, 6.8, 4, 5.4, "r_rock_d")
    b.box(-6, 8.2, -3.8, 12, 6.6, 7.6, "r_rock")
    b.box(-2.6, 9, 3.4, 5.2, 4.8, .8, "r_ame_d")
    for x, y, h in ((-2.2, 9.4, 2.4), (-.7, 9.8, 3.6), (1, 9.2, 2.6)):
        b.box(x, y, 3.8, 1.2, h, 1.2, "r_glow_a" if x == -.7 else "r_ame")
    cluster(b, -3.6, 14.4, -2, 1.1)
    cluster(b, 2.2, 14.4, -2.4, 1.3)
    hand = gear.arms(b, 7.8, 13.4, 2.4, 3.6, "r_rock", "r_rock_d", "r_rock")
    b.part("arm")
    b.pair(5.9, 13, -2.6, 4.2, 2.4, 5.2, "r_rock_d")
    b.part("fore")
    b.pair(5.6, 1.6, -2.4, 4.6, 4.6, 5, "r_rock")
    for x, y, h in ((5.8, 1.4, 2.4), (7.3, .8, 3.4), (8.8, 1.6, 2.2)):
        b.pair(x, y, 2.4, 1.2, 2.4, h, "r_ame")
    b.pair(9.6, 4, -1, 1.4, 1.4, 2, "r_prism")
    b.part("head", (0, 14, 1.8))
    b.box(-2.6, 13.4, .6, 5.2, 4.4, 4.6, "r_rock_d")
    b.box(-3, 16.4, .8, 6, 1.5, 5, "r_rock")
    b.box(-2.1, 15.2, 5.1, 4.2, .9, .3, "r_glow_a")
    b.box(-1.8, 12.8, 4.2, 3.6, 1.6, 1.4, "r_rock")
    cluster(b, -.8, 17.6, 2, .8)


def trader(b):
    hand = mole(b, "r_gold")
    gear.chest(b, "r_wood", "r_iron", "r_ame", y=4)
    b.part("body")
    b.box(-3, 10.4, -6, 1.4, 2.6, 1.4, "r_prism")
    b.box(.6, 10.4, -5.4, 1.6, 3.4, 1.6, "r_ame")
    b.box(-3.6, 10.4, -2.7, 7.2, 1.2, 5.4, "r_plum")
    gear.purse(b, hand, "r_leather", "r_gold")


def geomancer(b):
    """The enchanter: a mole in a robe with a crown of raw crystal."""
    hand = mole(b, "r_plum", lamp=False)
    b.part("body")
    b.box(-3.8, 1.6, -2.8, 7.6, 5, 5.6, "r_plum")
    b.box(-.7, 1.6, 2.7, 1.4, 5, .4, "r_gold")
    b.box(-3.7, 10, -2.7, 7.4, 1.6, 5.5, "r_plum")
    b.part("head")
    b.box(-3.2, 15, -2.6, 6.4, 1.2, 5.4, "r_gold")
    for i, (x, z, h) in enumerate(((-2.8, 1.4, 2.6), (-.7, 1.6, 4.2), (1.5, 1.4, 2.8), (-2.6, -2, 3), (1.4, -2, 3.4), (-.6, -2.2, 5))):
        b.box(x, 16, z, 1.4, h, 1.3, ("r_ame", "r_prism")[i % 2])
    b.pair(.5, 13.2, 2.7, 2, 1.7, .5, "r_gold")
    b.pair(.9, 13.5, 3, 1.2, 1.1, .4, "r_prism")
    b.box(-1.6, 8.4, 3.4, 3.2, 2.8, 1, "r_snow_d")
    gear.wand(b, hand, "r_gold", "r_glow_a")
    gear.book(b, hand, "r_rock_d", "r_linen", "r_glow_a")


def wolf(b):
    """The tracker: a wolf of the deep; its mane is glass."""
    y = gear.beast(b, "r_rock", "r_rock_d", "r_ame_d", "r_glow_a", 1, 3.4, .4, "r_prism", tail=False)
    b.pair(1.3, y + 4.2, 5, 1.4, 3, 1.1, "r_ame")
    b.box(-.6, y + 4.2, 5.8, 1.2, 1.8, 1.4, "r_prism")
    b.part("body")
    for i, (z, k) in enumerate(((-5, .6), (-2.2, .9), (.8, 1.15))):
        cluster(b, -.7, 10.4 + (i > 0) * .8 + (i > 1) * .4, z, k)
    b.pair(2.4, 9.6, .8, 1.4, 3, 1.4, "r_ame")
    b.box(-.9, 8.8, -9.6, 1.8, 1.6, 3.4, "r_rock_d")
    b.box(-1.1, 8.8, -12.6, 2.2, 2.2, 3.4, "r_ame")
    b.box(-.6, 9.4, -14.6, 1.2, 1.2, 2.2, "r_prism")
    grow(b, 1.2)


def warden(b):
    hand = knight(b)
    b.part("body")
    b.box(-3.6, 2.4, -3.4, 7.2, 12.4, .8, "r_plum")
    b.box(-4.2, 13.8, -3, 8.4, 1.2, 6.2, "r_gold")
    b.part("head")
    b.pair(2.2, 17, -1, 1, 1.4, 1.6, "r_ame")
    b.pair(3, 17.8, -1, 1, 3.6, 1.4, "r_ame")
    b.pair(3.2, 21.2, -.8, .7, 1.4, 1, "r_glow_a")
    gear.glaive(b, hand, "r_iron_d", "r_ame", "r_prism", 11)


ROLES = {0: bulwark, 1: archer, 2: prism, 3: spider, 4: sapper, 5: golem, 6: trader, 7: geomancer, 8: wolf, 9: warden}


def draw(b, region, role):
    ROLES[role](b)
