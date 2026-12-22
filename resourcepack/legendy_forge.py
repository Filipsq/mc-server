"""The enemies of the Magma Forge, with elbows and knees: smiths' imps with horns and tails, a knight of obsidian, a
brute of cooling lava, living flames and a hound from the vents. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_foes import grow
from legendy_gear import at


def horns(b, x, y, z, mat="r_obsid", tall=0.):
    b.pair(x, y, z, 1.7, 1.5, 1.6, mat)
    b.pair(x + 1.2, y + .8, z + .1, 1.3, 2.2 + tall, 1.4, mat)
    b.pair(x + .9, y + 2.8 + tall, z + .3, 1, 1.5, 1, mat)


def imp(b, vest="r_leather", tail=True):
    """Small, wiry and hot: hooves, a leather apron, a tail with an arrow for a tip."""
    gear.legs(b, 1.6, 6.4, 2.2, "r_imp", "r_imp_d", "r_claw", 3)
    b.part("body")
    b.box(-2.7, 5.4, -1.9, 5.4, 3, 3.8, "r_imp_d")
    b.box(-3.1, 7.8, -2.1, 6.2, 4.2, 4.4, "r_imp")
    b.box(-2.5, 4, 1.9, 5, 7.4, .6, vest)
    b.box(-2.9, 7, -2.2, 5.8, .9, 4.8, "r_iron_d")
    b.box(-.8, 6.8, 2.4, 1.6, 1.4, .5, "r_magma")
    b.pair(1.6, 11, 1.9, 1, 1.6, .7, vest)
    if tail:
        b.box(-.5, 5.6, -4.4, 1, 1, 2.8, "r_imp_d")
        b.box(-.4, 4.4, -6.2, .8, 1.9, 2, "r_imp_d")
        b.box(-1, 5.8, -7, 2, 1.6, .9, "r_magma")
    hand = gear.arms(b, 3.9, 11.4, 4.4, 1.9, "r_imp", "r_imp", "r_imp_d", "r_iron_d")
    b.part("head", (0, 12, .3))
    b.box(-2.7, 12, -2.2, 5.4, 4.4, 4.8, "r_imp")
    b.box(-2.2, 11.6, .6, 4.4, 1.4, 2.4, "r_imp_d")
    b.box(-2.5, 14.8, 2.3, 5, .9, .9, "r_imp_d")
    b.pair(.6, 13.8, 2.6, 1.5, 1, .3, "r_eye")
    b.box(-.6, 13, 2.6, 1.2, 1.2, .9, "r_imp_d")
    b.box(-1.7, 12.2, 2.9, 3.4, .7, .3, "r_magma")
    b.pair(1, 12.6, 3, .5, .9, .4, "r_bone")
    b.pair(2.6, 13.4, -.4, 1.9, 1.8, .8, "r_imp")
    b.pair(4.3, 14, -.4, 1.2, 1, .6, "r_imp_d")
    horns(b, 1.4, 16, -.2)
    return hand


def knight(b):
    """The bulwark: a walking suit of obsidian with a furnace burning behind the visor."""
    gear.legs(b, 2.2, 7.4, 3, "r_basalt_d", "r_obsid", "r_basalt_d", 4.4, cuff="r_magma")
    b.part("body")
    b.box(-3.4, 6.4, -2.4, 6.8, 3, 4.8, "r_basalt_d")
    b.box(-4.4, 9, -2.8, 8.8, 5.6, 6, "r_obsid")
    b.box(-1.8, 9.6, 3.1, 3.6, 3.2, .5, "r_magma")
    for x in (-1.5, -.3, .9):
        b.box(x, 9.4, 3.4, .6, 3.6, .5, "r_iron_d")
    b.box(-3.8, 7.6, -2.7, 7.6, 1, 5.6, "r_gold")
    b.pair(2.2, 4.4, -2.5, 2, 3.4, 5, "r_obsid")
    hand = gear.arms(b, 5.8, 13.8, 4.4, 2.8, "r_basalt_d", "r_obsid", "r_basalt_d", "r_gold")
    b.part("arm")
    b.pair(4.2, 13, -2.2, 4, 2, 4.8, "r_obsid")
    b.pair(6.4, 14.6, -.8, 1.4, 2.6, 1.4, "r_obsid")
    b.part("head", (0, 14.6, .4))
    b.box(-2.7, 14.6, -2.4, 5.4, 5, 5.2, "r_obsid")
    b.box(-2.3, 16.4, 2.6, 4.6, 1, .5, "r_magma")
    b.box(-.5, 14.8, 2.7, 1, 4.4, .7, "r_basalt_d")
    b.box(-3, 18.6, -2.7, 6, 1, 5.8, "r_gold")
    horns(b, 2.2, 18.2, -.2, "r_obsid", .8)
    gear.shield(b, hand, "r_basalt", "r_iron_d", "r_magma", 8.4, 11.4, "r_obsid")
    gear.sword(b, hand, "r_leather", "r_gold", "r_magma", 7.4)


def archer(b):
    hand = imp(b)
    b.part("head")
    b.box(-3, 15.6, -2.5, 6, 1, 5.4, "r_iron_d")
    gear.quiver(b, "r_iron_d", "r_basalt_d", "r_magma")
    gear.bow(b, hand, "r_basalt_d", "r_obsid", "r_magma")


def flame(b, crown, core):
    """A fire that keeps the shape of a body: no legs, tongues that rise from the shoulders and the head."""
    b.part("body")
    for i, (r, y) in enumerate(((.8, 1.6), (1.5, 3.4), (2.2, 5.4), (2.7, 7.4))):
        b.box(-r + (i % 2) * .4, y, -r * .8, r * 2, 2.2, r * 1.6, ("r_magma", "r_fire")[i % 2])
    b.box(-3.2, 9.2, -2, 6.4, 4, 4.2, "r_magma")
    b.box(-1.5, 9.6, 2, 3, 2.8, .6, core)
    b.box(-3.5, 8.6, -2.3, 7, .9, 4.8, "r_iron_d")
    for i, (x, h) in enumerate(((-3.4, 3), (-1.9, 4.2), (.9, 4.6), (2.5, 2.8))):
        b.box(x, 11.6, -2.9, 1.2, h, 1.1, ("r_fire", "r_magma")[i % 2])
    hand = gear.arms(b, 4.2, 12.4, 5, 1.9, "r_magma", "r_basalt", "r_fire", "r_iron_d")
    b.part("head", (0, 13.2, .2))
    b.box(-2.3, 13.2, -2, 4.6, 4.2, 4.2, "r_fire")
    b.pair(.6, 14.8, 2.2, 1.2, 1.5, .3, "r_black")
    b.box(-.9, 13.7, 2.2, 1.8, .7, .3, "r_black")
    for i, (x, z, h) in enumerate(((-2.4, -1, 3), (-1.4, .4, 4.6), (-.6, -1.2, 6.4), (.6, .2, 5), (1.4, -1, 3.4))):
        b.box(x, 17 - (i % 2) * .4, z, 1.3, h, 1.3, ("r_magma", "r_fire")[i % 2])
        b.box(x + .3, 17 + h, z + .3, .7, 1.2, .7, "r_eye")
    if crown:
        b.box(-2.6, 16.6, -2.3, 5.2, 1, 4.9, crown)
    return hand


def healer(b):
    """The healer: a flame in a priest's collar, its staff a censer of embers."""
    hand = flame(b, "r_gold", "r_eye")
    b.part("body")
    b.box(-3.6, 12.4, -2.4, 7.2, 1, 5, "r_gold")
    gear.pole(b, hand, "r_basalt_d")
    at(b, hand, "r_gold", -1.6, -9.8, -1.6, 3.2, .8, 3.2)
    at(b, hand, "r_fire", -1.1, -12, -1.1, 2.2, 2.3, 2.2)
    at(b, hand, "r_gold", -1.4, -12.8, -1.4, 2.8, .8, 2.8)


def seer(b):
    """The enchanter: a flame under a helmet of iron, reading a book that does not burn."""
    hand = flame(b, "r_iron_d", "r_ruby")
    b.part("head")
    b.pair(2.2, 14, -1.8, .8, 3.2, 4, "r_iron_d")
    b.pair(2.8, 16.2, -.6, 1.6, 1.2, 1.2, "r_obsid")
    b.pair(3.8, 17, -.6, 1, 2.6, 1.2, "r_obsid")
    gear.wand(b, hand, "r_obsid", "r_eye")
    gear.book(b, hand, "r_obsid", "r_basalt_d", "r_magma")


def stalker(b):
    """The assassin: wrapped in soot, only the eyes and the edges of its blades glow."""
    hand = imp(b, "r_coal")
    b.part("head")
    b.box(-2.9, 11.8, -2.4, 5.8, 2, 5.6, "r_coal")
    b.box(-2.9, 14.9, -2.4, 5.8, 1.7, 5.3, "r_coal")
    b.box(-.5, 12, -5.4, 1, 3.4, 3, "r_coal")
    b.part("body")
    b.box(-3.3, 10, -2.3, 6.6, 1.4, 4.8, "r_coal")
    gear.knives(b, hand, "r_leather", "r_obsid", "r_magma", 4.2)


def sapper(b):
    """The bomber: a keg on his back, goggles and a ball of lava in an iron net."""
    hand = imp(b, tail=False)
    b.part("head")
    b.box(-2.9, 13.8, -2.3, 5.8, .7, 5, "r_leather")
    b.pair(.3, 13.2, 2.7, 2.1, 2, .9, "r_iron")
    b.pair(.7, 13.6, 3.4, 1.3, 1.2, .4, "r_fire")
    b.part("body")
    b.box(-3, 4.8, -6.4, 6, 7.4, 4, "r_wood")
    b.box(-3.2, 5.8, -6.6, 6.4, .8, 4.4, "r_iron_d")
    b.box(-3.2, 10, -6.6, 6.4, .8, 4.4, "r_iron_d")
    b.box(-.3, 12, -4.6, .6, 2, .6, "r_fur_l")
    b.box(-.5, 13.8, -4.8, 1, 1.2, 1, "r_fire")
    gear.bomb(b, hand, "r_basalt", "r_iron_d", "r_magma", 4.8)


def brute(b):
    """The berserker: a hill of crust with a river of fire down its back and fists like anvils."""
    gear.legs(b, 3, 6.4, 3.8, "r_basalt", "r_basalt_d", "r_basalt_d", 5, "r_obsid")
    b.part("body")
    b.box(-4.4, 5.4, -3, 8.8, 4, 6.2, "r_basalt_d")
    b.box(-6, 8.8, -3.8, 12, 6.4, 8, "r_basalt")
    b.box(-3, 7, 3, 6, 4.4, 1, "r_magma")
    b.box(-3.4, 8.4, 3.4, 6.8, .9, 1, "r_basalt_d")
    b.box(-1.6, 10, -4.6, 3.2, 6, 1.4, "r_magma")
    for x, y, z, h in ((-4.6, 14.6, -3.4, 3), (-2.6, 15, -3.6, 4.6), (1.2, 15, -3.6, 4), (3.2, 14.6, -3.2, 2.8)):
        b.box(x, y, z, 1.6, h, 1.8, "r_obsid")
    hand = gear.arms(b, 7.8, 13.6, 2.2, 3.6, "r_basalt", "r_magma", "r_basalt_d")
    b.part("arm")
    b.pair(5.8, 13.4, -2.8, 4.4, 2.2, 5.6, "r_basalt_d")
    b.part("fore")
    b.pair(5.3, 1.6, -2.8, 5, 5, 5.6, "r_basalt")
    b.pair(5.1, 3.4, -3, 5.4, 1, 6, "r_iron_d")
    for x in (5.6, 7.1, 8.6):
        b.pair(x, 1.2, 2.2, 1.2, 1.8, 1.4, "r_obsid")
    b.part("head", (0, 13.6, 3.4))
    b.box(-2.9, 12.6, 2.6, 5.8, 5, 4.6, "r_basalt")
    b.box(-3.2, 16.2, 2.8, 6.4, 1.5, 5, "r_basalt_d")
    b.pair(.7, 15.2, 7.1, 1.6, .9, .4, "r_eye")
    b.box(-2.3, 13.2, 7, 4.6, 1.2, .4, "r_magma")
    b.pair(1.3, 13.4, 7.2, .8, 1.9, .7, "r_bone")
    b.box(-2.6, 11.8, 4, 5.2, 1.4, 3.6, "r_basalt_d")
    horns(b, 2.4, 16, 3.6, "r_obsid", .6)


def trader(b):
    """The treasurer: gold coming molten out of a strongbox."""
    hand = imp(b, "r_cloth_d", tail=False)
    gear.chest(b, "r_iron_d", "r_gold", "r_magma")
    b.part("head")
    b.box(-3, 16.2, -2.4, 6, .9, 5.2, "r_gold")
    for x in (-2.8, -.7, 1.4):
        b.box(x, 17, 1.6, 1.3, 1.6, 1, "r_gold")
    b.part("body")
    b.box(-3.3, 11, -2.3, 6.6, 1.2, 4.8, "r_fur")
    gear.purse(b, hand, "r_leather", "r_gold")


def hound(b):
    """The tracker: a hound whose back has cracked open; smoke-black with fire in the seams."""
    y = gear.beast(b, "r_basalt", "r_basalt_d", "r_obsid", "r_eye", 1.05, 3.4, .6, tail=False)
    b.box(-1.6, y - .1, 7.4, 3.2, .7, 3.6, "r_magma")
    b.pair(1.3, y + 4.2, 5, 1.3, 2.6, 1.2, "r_obsid")
    b.pair(2.4, y + 3.4, 4.2, 1.6, 1.4, 1.2, "r_obsid")
    b.part("body")
    b.box(-.9, 10.2, -6.6, 1.8, 1.4, 10.6, "r_magma")
    for i, (z, h) in enumerate(((-5.8, 2), (-3.6, 3.2), (-1.4, 4.2), (.8, 4.8), (2.8, 3.6))):
        b.box(-.7, 11, z, 1.4, h, 1.2, ("r_fire", "r_magma")[i % 2])
    b.box(-.8, 8.8, -9.4, 1.6, 1.4, 3, "r_basalt_d")
    b.box(-1, 9, -12, 2, 2, 2.8, "r_magma")
    b.box(-.6, 10, -13.8, 1.2, 2.2, 2, "r_fire")
    grow(b, 1.2)


def warden(b):
    """Keeper of the forge: the knight's bigger brother, a fur collar of flames and a glaive fresh from the fire."""
    gear.legs(b, 2.4, 8, 3.2, "r_basalt_d", "r_iron_d", "r_basalt_d", 4.6, cuff="r_gold")
    b.part("body")
    b.box(-3.6, 7, -2.4, 7.2, 3, 5, "r_leather")
    b.box(-1.8, 2.6, 2.4, 3.6, 5.6, .6, "r_cloth_d")
    b.box(-4.8, 9.6, -3, 9.6, 6, 6.4, "r_iron_d")
    b.box(-3.4, 10.4, 3.2, 6.8, 4, .8, "r_basalt")
    b.box(-1.1, 11.2, 3.9, 2.2, 2.2, .5, "r_eye")
    b.box(-5.2, 14.4, -3.4, 10.4, 1.4, 7.2, "r_gold")
    b.box(-4, 3, -3.9, 8, 12.6, .9, "r_cloth_d")
    for i in range(6):
        b.box(-4.8 + i * 1.7, 15.4, -3.4 + (i % 2) * .6, 1.2, 2 + (i * 3) % 4 * .5, 1.2, ("r_fire", "r_magma")[i % 2])
    hand = gear.arms(b, 6.2, 14.8, 4.8, 3, "r_iron_d", "r_basalt", "r_iron_d", "r_gold")
    b.part("head", (0, 15.6, .5))
    b.box(-2.7, 15.6, -2, 5.4, 4.6, 5, "r_basalt")
    b.box(-2.9, 18.4, -2.3, 5.8, 2, 5.6, "r_iron_d")
    b.pair(.6, 17.2, 3, 1.5, .9, .3, "r_eye")
    b.box(-2.4, 13.4, 2.4, 4.8, 3.2, 1.2, "r_fire")
    b.box(-1.5, 12, 2.6, 3, 1.6, 1, "r_magma")
    horns(b, 2.4, 18.6, 0, "r_bone", 1.2)
    gear.glaive(b, hand, "r_iron_d", "r_gold", "r_magma")


ROLES = {0: knight, 1: archer, 2: healer, 3: stalker, 4: sapper, 5: brute, 6: trader, 7: seer, 8: hound, 9: warden}


def draw(b, region, role):
    ROLES[role](b)
