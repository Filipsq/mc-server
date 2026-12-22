"""The enemies of the Storm Isles, with elbows and knees: harpies whose sleeves are wings, the thunder guard in bronze,
an owl, two clouds that came alive and a griffin. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_foes import grow
from legendy_gear import at


def feathers(b, x, y, z, mats, n=3, long=4., step=1.3):
    """A fan of feathers on both sides, hanging down behind (z) from height y."""
    for i in range(n):
        h = long - i * .8
        b.pair(x, y - h, z - i * step, .5, h, step + .15, mats[i % len(mats)])


def talons(b, x, hip, thigh="r_feather"):
    """Feathered thighs, thin scaly shins, three toes in front and one behind."""
    b.part("leg", (x, hip, 0))
    b.pair(x - 1.5, hip / 2, -1.6, 3, hip / 2 + .8, 3.2, thigh)
    b.part("shin", (x, hip / 2 + .4, 0))
    b.pair(x - .6, .6, -.6, 1.2, hip / 2 + .2, 1.2, "r_beak")
    for dx in (-1.4, -.4, .6):
        b.pair(x + dx, 0, -.4, .8, .8, 3.2, "r_beak")
        b.pair(x + dx + .15, 0, 2.7, .5, .6, .9, "r_claw")
    b.pair(x - .4, 0, -2, .8, .8, 1.8, "r_beak")


def harpy(b, sash="r_aqua", head=True, coat="r_feather", dark="r_feather_d"):
    talons(b, 1.7, 7.4, coat)
    b.part("body")
    b.box(-2.6, 6.4, -1.9, 5.2, 3, 3.8, dark)
    b.box(-3, 8.8, -2.2, 6, 4.6, 4.6, coat)
    b.box(-2.2, 8, 2, 4.4, 5, .9, "r_snow")
    b.box(-2.9, 7.8, -2.3, 5.8, 1, 4.9, "r_leather")
    b.box(-.9, 7.6, 2.6, 1.8, 1.5, .5, "r_gold")
    for i in range(3):                                          # tail
        b.box(-1.9 + i * 1.3, 4.6 - (i == 1) * .8, -5.4, 1.2, 1, 4, (dark, coat)[i % 2])
        b.box(-1.9 + i * 1.3, 4 - (i == 1) * .8, -6.8, 1.2, 1, 1.6, sash)
    hand = gear.arms(b, 4, 12.8, 5.4, 1.8, coat, dark, "r_beak", sash)
    b.part("arm")
    feathers(b, 4.8, 13.4, -1.3, (coat, dark, sash), 3, 4.6)
    b.part("fore")
    feathers(b, 4.9, 9.6, -1.2, (dark, coat, sash, "r_snow"), 4, 5.4)
    if head:
        b.part("head", (0, 13.4, .3))
        b.box(-2.4, 13.4, -2.2, 4.8, 4.6, 4.6, coat)
        b.box(-2, 13.6, 2.2, 4, 3, .5, "r_snow")
        b.box(-1, 14, 2.6, 2, 1.6, 1.6, "r_beak")
        b.box(-.7, 13.4, 3.6, 1.4, 1.5, 1.4, "r_beak")
        b.pair(.7, 15.6, 2.4, 1.4, 1.3, .3, "r_eye")
        b.pair(.9, 15.7, 2.6, .6, 1.1, .2, "r_black")
        b.pair(.5, 16.9, 1.8, 2.1, .7, 1.2, dark)
        for i, h in enumerate((2.4, 3.4, 2.8)):
            b.box(-.5, 17.6 - i * .4, .6 - i * 1.5, 1, h, 1.3, (sash, coat)[i % 2])
    return hand


def archer(b):
    hand = harpy(b)
    b.part("head")
    b.box(-2.6, 16.6, -2.4, 5.2, .9, 4.9, "r_leather")
    gear.quiver(b, "r_leather", "r_wood", "r_bolt", -2.6)
    gear.bow(b, hand, "r_iron_d", "r_gold", "r_bolt")


def swift(b):
    """The assassin: a swallow, black and quick, a forked tail and two crooked blades."""
    hand = harpy(b, "r_ruby", True, "r_gale", "r_gale_d")
    b.part("head")
    b.box(-2.6, 13, -2.4, 5.2, 1.2, 5, "r_cloth_d")
    b.box(-2.5, 15.2, 2.3, 5, .5, .5, "r_bolt")
    b.part("body")
    b.pair(1, 2.4, -7.6, .9, .9, 4, "r_gale")
    gear.knives(b, hand, "r_leather", "r_gold", "r_bolt", 3.8)


def trader(b):
    """The treasurer: a magpie; whatever glitters is on its back."""
    hand = harpy(b, "r_gold", True, "r_jackal", "r_snow_d")
    gear.chest(b, "r_wood", "r_gold", "r_gold", y=6)
    b.part("head")
    b.box(-2.8, 17.2, -2.4, 5.6, .9, 4.9, "r_gold")
    b.box(-.6, 17.8, 1.6, 1.2, 1.8, .8, "r_ruby")
    b.part("body")
    b.box(-1.4, 9.6, 2.8, 2.8, 2, .5, "r_aqua")
    gear.purse(b, hand, "r_cloth", "r_gold")


def guard(b, plume="r_bolt"):
    """The thunder guard: an eagle's head over a breastplate of bronze, wings for a cape."""
    gear.legs(b, 2.2, 8, 3, "r_feather_d", "r_gold", "r_leather", 4.4, "r_claw", "r_snow")
    b.part("body")
    for i in range(5):
        b.box(-3.6 + i * 1.5, 4.8 - (i % 2) * .5, -2.4, 1.3, 3.8, 5, ("r_leather", "r_lapis")[i % 2])
    b.box(-3.6, 7.8, -2.4, 7.2, 1.4, 5, "r_gold")
    b.box(-4.2, 8.8, -2.8, 8.4, 6, 6, "r_gold")
    b.pair(.3, 11.4, 3, 3.4, 2.6, .8, "r_gold")
    b.box(-.6, 9.2, 3.1, 1.2, 5, .9, "r_bolt")
    b.box(-4.6, 14, -3, 9.2, 1.4, 6.2, "r_snow")
    b.pair(.6, 3.6, -4.2, 3.6, 11.4, 1.4, "r_feather")
    b.pair(3.4, 5.6, -5, 1.6, 9, 1.4, "r_feather_d")
    hand = gear.arms(b, 5.8, 14, 4.6, 2.8, "r_feather", "r_feather_d", "r_beak", "r_gold")
    b.part("arm")
    b.pair(4, 13.6, -2.2, 4, 1.8, 4.6, "r_gold")
    b.pair(5, 15.2, -1.4, 2.4, .9, 3, "r_bolt")
    b.part("head", (0, 15, .6))
    b.box(-2.6, 15, -2, 5.2, 4.8, 5, "r_snow")
    b.box(-1.2, 15.6, 2.8, 2.4, 2, 2.4, "r_beak")
    b.box(-.8, 14.6, 4.6, 1.6, 2, 1.4, "r_beak")
    b.pair(.8, 17.6, 2.9, 1.6, .9, .3, "r_bolt")
    b.pair(.5, 18.3, 2.4, 2.3, .8, 1.3, "r_gold")
    b.box(-2.9, 18.8, -2.3, 5.8, 1.4, 5.4, "r_gold")
    b.pair(2.3, 15.4, -1.8, .7, 3.6, 3, "r_gold")
    for i, h in enumerate((2, 2.8, 2.6, 2)):
        b.box(-.6, 20 - (i == 3) * 1.4, 1.6 - i * 1.6, 1.2, h, 1.5, (plume, "r_lapis")[i % 2])
    return hand


def bulwark(b):
    hand = guard(b)
    gear.spear(b, hand, "r_wood", "r_gold", "r_bolt", 9)
    gear.shield(b, hand, "r_lapis", "r_gold", "r_bolt", 8, 11)
    x, y, z = -hand[0], hand[1] - 2, hand[2]
    for dx, dz, w, d in ((-1, -4.6, 1.4, 3.4), (.2, -1.6, 1.4, 3), (-1, 1.2, 1.4, 3.4)):
        b.box(x + dx, y - .3, z + dz, w, .6, d, "r_bolt")


def cloud(b, dark, y=10.):
    """A cloud with a face; rain falls where its feet would be."""
    b.part("body")
    gear.ball(b, y, 4.4, dark, "r_cloud_d")
    b.pair(2.6, y - 2.4, -2.6, 3.4, 3.6, 4.6, "r_cloud")
    b.box(-2.2, y + 2.6, -3.8, 4.8, 2.6, 4.4, "r_cloud")
    b.box(-3.8, y - 3.4, -4.6, 7, 3.6, 3, "r_cloud")
    for i in range(6):
        h = 2 + (i * 5) % 4
        b.box(-3.6 + i * 1.3, y - 4.4 - h, -1.6 + (i % 3) * 1.4, .5, h, .5, ("r_aqua", "r_lapis")[i % 2])


def healer(b):
    """The healer: a white cloud with a rainbow for a halo."""
    cloud(b, "r_snow", 10)
    hand = gear.arms(b, 5.6, 11.4, 5.4, 1.8, "r_snow", "r_cloud", "r_snow", "r_gold")
    b.part("head", (0, 11.6, .6))
    b.box(-2.8, 11.6, -1.8, 5.6, 4.8, 5.4, "r_snow")
    b.box(-2.2, 16, -1.4, 4.4, 1.2, 4, "r_snow")
    b.pair(.8, 13.4, 3.6, 1.1, 1.6, .3, "r_black")
    b.pair(1.7, 12.4, 3.6, .9, .6, .2, "r_coral")
    for i, m in enumerate(("r_ruby", "r_gold", "r_moss", "r_lapis")):
        r = 5.6 - i * .8
        b.box(-r, 19 + r * .5, -2.2, r * 2, .8, .9, m)
        b.pair(r - .8, 14.6, -2.2, .8, 4.6 + r * .5, .9, m)
    gear.pole(b, hand, "r_gold")
    at(b, hand, "r_snow", -1.8, -11.4, -1.4, 3.6, 2.2, 2.8)
    at(b, hand, "r_aqua", -.7, -13, -.7, 1.4, 1.8, 1.4)


def thunderhead(b):
    """The bomber: a storm cloud about to burst; lightning already sticks out of it."""
    cloud(b, "r_cloud_d", 10)
    b.part("head", (0, 10, 0))
    b.pair(1, 10.4, 4.4, 2, 1.3, .4, "r_bolt")
    b.pair(.8, 11.6, 4.2, 2.4, .7, .7, "r_gale")
    b.box(-1.8, 7.6, 4.4, 3.6, 1.2, .3, "r_black")
    for x in (-1.4, -.2, 1):
        b.box(x, 8.2, 4.5, .6, .6, .3, "r_bolt")
    b.part("body")
    for x, y, z in ((3, 13.4, .4), (4.6, 10.4, -3), (1.4, 14.6, -2.6)):
        b.pair(x, y, z, 1, 2, 1, "r_bolt")
        b.pair(x + .7, y + 1.6, z, 1, 2, .9, "r_bolt")
    b.box(-.9, 2.6, -.5, 1.4, 3.4, 1.2, "r_bolt")
    b.box(-.1, .4, -.5, 1.2, 2.6, 1.1, "r_bolt")
    hand = gear.arms(b, 6, 11.4, 5.4, 1.8, "r_cloud_d", "r_cloud", "r_cloud_d")
    gear.bomb(b, hand, "r_gale", "r_gold", "r_bolt", 4.2)


def berserker(b):
    """The berserker: a guard who has torn off his armour; charged fur and two hammers."""
    gear.legs(b, 2.6, 7, 3.4, "r_feather_d", "r_leather", "r_beak", 5, "r_claw", "r_fur_l")
    b.part("body")
    b.box(-3.8, 6, -2.6, 7.6, 4, 5.4, "r_feather_d")
    b.box(-4, 5.6, -2.8, 8, 1.8, 5.8, "r_leather")
    b.box(-1.4, 5.2, 2.8, 2.8, 2.6, .6, "r_gold")
    b.box(-5.2, 9.2, -3, 10.4, 6, 6.6, "r_feather")
    b.pair(.4, 10.6, 3.3, 3.8, 3.4, .7, "r_snow")
    b.box(-5.2, 12, 3.6, 10.4, .9, .6, "r_leather")
    b.box(-4.8, 14.6, -3.4, 9.6, 1.8, 6.4, "r_fur_l")
    b.pair(1.4, 14, -5.6, 1.5, 4, 2.8, "r_feather_d")
    hand = gear.arms(b, 6.8, 13.8, 3.6, 3.2, "r_feather", "r_feather_d", "r_beak", "r_bolt")
    b.part("arm")
    feathers(b, 8.3, 14, .4, ("r_feather_d", "r_feather"), 3, 5)
    b.part("head", (0, 14.8, 1.6))
    b.box(-2.7, 14.6, -.8, 5.4, 4.6, 5, "r_snow")
    b.box(-1.3, 15, 4, 2.6, 2.2, 2.6, "r_beak")
    b.box(-.9, 13.8, 6, 1.8, 2.4, 1.5, "r_beak")
    b.pair(.8, 17, 4.1, 1.7, 1, .3, "r_ruby")
    b.pair(.4, 17.8, 3.4, 2.7, .9, 1.6, "r_feather_d")
    for i, (x, h) in enumerate(((-2.6, 2.6), (-1.2, 4), (.2, 4.6), (1.5, 3))):
        b.box(x, 18.8, -1 + (i % 2) * 1.2, 1.1, h, 1.2, ("r_feather", "r_bolt")[i % 2])
    gear.hammers(b, hand, "r_wood", "r_iron_d", "r_gold", "r_bolt")


def owl(b):
    """The enchanter: an owl in a star-gazer's robe, eyes like two moons."""
    b.part("leg", (1.6, 5.6, 0))
    b.pair(.3, 2.6, -1.6, 2.8, 4, 3.2, "r_lapis_d")
    b.part("shin", (1.6, 2.8, 0))
    b.pair(.4, .5, -1.4, 2.6, 2.6, 3, "r_lapis_d")
    b.pair(.6, 0, 0, 2.2, .8, 3, "r_beak")
    b.part("body")
    b.box(-3.6, 4, -2.6, 7.2, 5, 5.4, "r_lapis_d")
    b.box(-3.4, 8.4, -2.4, 6.8, 4, 5, "r_lapis_d")
    b.box(-2, 5, 2.6, 4, 7, .6, "r_snow_d")
    for i in range(3):
        b.box(-1.6, 6 + i * 1.8, 3.1, 3.2, .6, .3, "r_fur_l")
    b.box(-3.8, 4, -2.8, 7.6, .8, 5.8, "r_gold")
    b.pair(2.4, 9, 2.6, .8, .8, .4, "r_bolt")
    hand = gear.arms(b, 4.3, 11.8, 4.6, 2.2, "r_lapis_d", "r_lapis_d", "r_beak", "r_gold")
    b.part("arm")
    feathers(b, 5.3, 12.4, -1.2, ("r_fur_l", "r_fur"), 3, 4.6)
    b.part("head", (0, 12.4, .3))
    b.box(-3.6, 12.4, -2.8, 7.2, 5.4, 5.8, "r_fur")
    b.pair(.2, 13.2, 2.9, 3.2, 3.6, .7, "r_fur_l")
    b.pair(.6, 13.8, 3.5, 2.3, 2.3, .3, "r_bolt")
    b.pair(1.2, 14.3, 3.7, 1.1, 1.3, .3, "r_black")
    b.box(-.6, 12.8, 3.4, 1.2, 1.9, 1, "r_beak")
    b.pair(2, 17.2, 0, 1.6, 2.6, 1.6, "r_fur")
    b.box(-2.7, 17.6, -2.2, 5.4, 1, 4.6, "r_gold")
    b.box(-2.1, 18.4, -1.7, 4.2, 2.2, 3.6, "r_lapis_d")
    b.box(-1.2, 20.4, -1.4, 2.4, 2, 2.4, "r_lapis_d")
    b.box(-.6, 22.2, -.8, 1.2, 1.2, 1.2, "r_bolt")
    gear.wand(b, hand, "r_gold", "r_bolt")
    gear.book(b, hand, "r_lapis", "r_linen", "r_bolt")


def griffin(b):
    """The tracker: the head and the wings of an eagle, the hindquarters of a lion."""
    y = gear.beast(b, "r_feather", "r_fur_l", "r_beak", "r_bolt", 1.05, .2, .8, tail=False)
    b.box(-2.7, y, 5.2, 5.4, 4.8, 3.8, "r_snow")
    b.box(-1.3, y + .6, 8.6, 2.6, 2.2, 2.8, "r_beak")
    b.box(-.9, y - .6, 10.6, 1.8, 2.4, 1.4, "r_beak")
    b.pair(1.1, y + 2.8, 8.9, 1.4, 1, .4, "r_bolt")
    b.pair(.8, y + 3.8, 8, 2.1, .8, 1.5, "r_feather_d")
    b.pair(1.6, y + 4.6, 5.4, 1.1, 2.8, 1.2, "r_feather_d")
    b.box(-3.2, y - .4, 3.3, 6.4, 5.8, 2.4, "r_snow")
    b.part("body")
    # wings folded along the flanks, tips crossing over the back
    b.pair(2.9, 9.4, -.4, 1.1, 3.4, 4.8, "r_feather_d")
    for i in range(4):
        b.pair(3 + (i % 2) * .3, 9 + i * .7, -3 - i * 2.2, 1, 3 - i * .3, 3.4, ("r_feather", "r_feather_d")[i % 2])
    b.pair(2.8, 12.6, -10.6, .9, 1.4, 3, "r_bolt")
    b.box(-.7, 9, -9.6, 1.4, 1.2, 3.4, "r_fur_l")
    b.box(-.6, 9, -12.4, 1.2, 1.1, 3, "r_fur_l")
    b.box(-1.1, 8.6, -14.6, 2.2, 2, 2.4, "r_fur")
    grow(b, 1.2)


def warden(b):
    hand = guard(b, "r_ruby")
    b.part("head")
    b.pair(2.8, 18, -1.4, .9, 4.4, 2.4, "r_snow")
    b.pair(3.4, 20, -2.6, .9, 4, 2.2, "r_gold")
    b.part("body")
    b.box(-1.6, 9.8, 3.6, 3.2, 3.2, .8, "r_aqua")
    gear.glaive(b, hand, "r_lapis_d", "r_gold", "r_bolt")


ROLES = {0: bulwark, 1: archer, 2: healer, 3: swift, 4: thunderhead, 5: berserker, 6: trader, 7: owl, 8: griffin,
         9: warden}


def draw(b, region, role):
    ROLES[role](b)
