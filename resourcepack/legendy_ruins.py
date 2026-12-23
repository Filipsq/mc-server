"""The enemies of the Astral Ruins: hooded wraiths without legs, knights of the void, a reaper, a dying star and a
panther with a night sky for a coat. Coordinates as in legendy_creatures.py.
"""
import legendy_gear as gear
from legendy_foes import grow
from legendy_gear import at


def wraith(b, robe="r_void", trim="r_glow_v", hood=True, eye="r_star"):
    """An empty robe that remembers its owner: it thins out below the belt; only eyes under the hood."""
    b.part("body")
    for i, (r, y) in enumerate(((.7, .4), (1.3, 1.8), (2, 3.4), (2.6, 5.2))):
        b.box(-r, y, -r * .8 - (4 - i) * .35, r * 2, 2.2, r * 1.6, ("r_void_d", robe)[i % 2])
    for i in range(5):
        h = 1.6 + (i * 3) % 4
        b.box(-3 + i * 1.3, 6.4 - h, 1.8 - (i % 2) * .5, 1, h, .6, (robe, "r_void_d")[i % 2])
        b.box(-3 + i * 1.3, 6.4 - h, -2.6 + (i % 2) * .4, 1, h, .6, ("r_void_d", robe)[i % 2])
    b.box(-3.1, 6.2, -2.2, 6.2, 3, 4.6, robe)
    b.box(-3.3, 8.8, -2.3, 6.6, 4.2, 4.8, robe)
    b.box(-1, 6.4, 2.35, 2, 6.4, .4, "r_void_d")
    b.box(-3.5, 8, -2.5, 7, .9, 5.2, "r_moon")
    b.box(-.9, 7.7, 2.7, 1.8, 1.5, .5, trim)
    b.box(-3.8, 12, -2.7, 7.6, 1.6, 5.4, "r_void_d")
    hand = gear.arms(b, 4.2, 12.6, 5, 2.2, robe, robe, "r_black", trim)
    b.part("fore")
    b.pair(2.9, 5.6, -2.9, 2.6, 3, 2, robe)
    if hood:
        b.part("head", (0, 13.2, .2))
        b.box(-2.6, 13.2, -2.2, 5.2, 4.8, 4.4, "r_black")
        b.pair(.6, 15, 2.1, 1.3, 1, .3, eye)
        b.pair(2.2, 13, -2.6, 1, 5, 5.4, robe)
        b.box(-3.2, 17.4, -2.8, 6.4, 1.4, 5.8, robe)
        b.box(-3, 13, -3, 6, 5, .9, robe)
        b.box(-2.1, 18.6, -3.2, 4.2, 1.2, 4.6, robe)
        b.box(-1.2, 18.4, -5, 2.4, 1.4, 2.6, "r_void_d")
        b.box(-3.3, 17, 2.5, 6.6, .6, .7, trim)
    return hand


def knight(b, big=1):
    """Armour of night sky around nothing at all."""
    gear.legs(b, 2.2, 7.8, 3, "r_void_d", "r_night", "r_night_d", 4.4, cuff="r_glow_v")
    b.part("body")
    b.box(-3.4, 7, -2.3, 6.8, 3, 4.6, "r_void_d")
    b.box(-4.4, 9.4, -2.9, 8.8, 5.4, 6, "r_night")
    b.pair(.5, 10.8, 3, 3.2, 3, .6, "r_night_d")
    b.box(-1, 10.4, 3.2, 2, 3.2, .7, "r_star")
    b.box(-3.9, 8.4, -2.7, 7.8, 1, 5.6, "r_moon")
    b.box(-1.4, 3, 2.2, 2.8, 5.6, .5, "r_void")
    b.pair(2, 5, -2.6, 2, 3.4, 5.2, "r_night")
    b.box(-3.8, 3.4, -3.8, 7.6, 11.2, .8, "r_void")
    hand = gear.arms(b, 5.8, 14, 4.6, 2.8, "r_void_d", "r_night", "r_night_d", "r_moon")
    b.part("arm")
    b.pair(4.2, 13.2, -2.2, 4, 2, 4.6, "r_night")
    b.pair(4.6, 15, -1.6, 2.9, 1, 3.4, "r_moon")
    b.pair(7, 15, -.8, 1.2, 3, 1.4, "r_glow_v")
    b.part("head", (0, 14.8, .4))
    b.box(-2.6, 14.8, -2.3, 5.2, 5, 5, "r_night_d")
    b.box(-2.2, 16.8, 2.5, 4.4, 1, .4, "r_star")
    b.box(-.5, 14.8, 2.6, 1, 2.4, .5, "r_star")
    b.box(-2.9, 18.8, -2.5, 5.8, 1, 5.4, "r_moon")
    b.pair(2.3, 17.6, -1.2, 1.1, 2.8, 2, "r_night")
    b.pair(3, 19.8, -1, 1, 2.6, 1.6, "r_night")
    b.pair(2.5, 22, -.8, .9, 1.4, 1.2, "r_glow_v")
    return hand


def bulwark(b):
    """Behind a door that leads nowhere."""
    hand = knight(b)
    gear.shield(b, hand, "r_void_d", "r_moon", "r_star", 8.4, 12)
    x, y, z = -hand[0], hand[1] - 2, hand[2]
    for r in (3.4, 2.3):
        b.box(x - r, y - .2, z - r - .4, r * 2, .5, .8, "r_glow_v")
        b.box(x - r, y - .2, z + r - .4, r * 2, .5, .8, "r_glow_v")
        b.box(x - r - .4, y - .2, z - r, .8, .5, r * 2, "r_glow_v")
        b.box(x + r - .4, y - .2, z - r, .8, .5, r * 2, "r_glow_v")
    gear.sword(b, hand, "r_void", "r_moon", "r_glow_v", 7.6)


def archer(b):
    hand = wraith(b, "r_night_d", "r_star")
    gear.quiver(b, "r_void", "r_moon", "r_star", -2.8)
    gear.bow(b, hand, "r_moon", "r_glow_v", "r_star", "r_void")


def moon(b, x, y, z, mat):
    """A crescent standing upright."""
    b.box(x - 1.6, y, z, 3.2, 1.2, .9, mat)
    b.box(x - 2.6, y + .8, z, 1.4, 4, .9, mat)
    b.box(x + 1.4, y + .8, z, 1.2, 2.4, .9, mat)
    b.box(x - 1.9, y + 4.2, z, 1.8, 1.1, .9, mat)


def priest(b):
    """The healer: a priestess of the moon in a pale robe."""
    hand = wraith(b, "r_moon", "r_star")
    b.part("head")
    moon(b, .2, 19.6, -.4, "r_star")
    b.part("body")
    b.box(-1.4, 9.8, 2.6, 2.8, 2.4, .5, "r_star")
    b.pair(1.6, 3.6, 2.4, 1, 8.6, .4, "r_glow_v")
    gear.pole(b, hand, "r_night")
    at(b, hand, "r_moon", -1.6, -10, -.5, 3.2, 1.2, 1)
    at(b, hand, "r_moon", -2.6, -13.6, -.5, 1.3, 4.4, 1)
    at(b, hand, "r_moon", 1.5, -12.6, -.5, 1.1, 3.4, 1)
    at(b, hand, "r_star", -.9, -12.8, -.9, 1.8, 2, 1.8)


def reaper(b):
    """The assassin: a skull under the hood, ribs of moonlight, two sickles."""
    gear.legs(b, 1.4, 6.6, 1.4, "r_void_d", "r_bone", "r_bone", 3)
    b.part("body")
    b.box(-2.4, 6, -1.9, 4.8, 3, 3.8, "r_void_d")
    b.box(-2.8, 8.6, -2, 5.6, 5, 4.2, "r_void_d")
    for i in range(3):
        b.pair(.5, 9 + i * 1.4, 2, 1.9, .7, .6, "r_bone")
    b.box(-.4, 8.6, 2.1, .8, 4.6, .5, "r_bone")
    b.box(-3, 7.6, -2.2, 6, .9, 4.6, "r_leather")
    for i in range(5):
        h = 7 + (i * 5) % 4
        b.box(-3.4 + i * 1.4, 13.4 - h, -3.2, 1.3, h, .8, ("r_void", "r_void_d")[i % 2])
    hand = gear.arms(b, 3.9, 13, 5.2, 1.7, "r_void", "r_void", "r_bone", "r_moon")
    b.part("head", (0, 13.8, .3))
    b.box(-2.2, 14.2, -2, 4.4, 4, 4.2, "r_bone")
    b.box(-1.5, 13.4, .8, 3, 1.4, 1.5, "r_bone")
    b.pair(.5, 15.6, 2, 1.3, 1.3, .4, "r_black")
    b.pair(.8, 15.9, 2.3, .7, .7, .2, "r_ruby")
    b.box(-.3, 14.6, 2.1, .6, .8, .3, "r_black")
    b.pair(2.1, 13.6, -2.5, .9, 5, 5, "r_void")
    b.box(-3, 18, -2.6, 6, 1.4, 5.4, "r_void")
    b.box(-2.8, 13.6, -2.9, 5.6, 5, .8, "r_void")
    b.box(-1.6, 19.2, -3, 3.2, 1.4, 3.6, "r_void")
    b.box(-.8, 20.4, -4, 1.6, 1.4, 2.4, "r_void")
    b.part("fore")
    gear.both(b, hand, "r_wood", -.4, -5, -.4, .8, 7, .8)
    gear.both(b, hand, "r_moon", -.5, -5.8, -.6, 1, 1.2, 1.4)
    gear.both(b, hand, "r_glow_v", -.3, -6.4, .4, .6, 1.5, 3)
    gear.both(b, hand, "r_glow_v", -.3, -5.6, 3, .6, 1.4, 2)
    gear.both(b, hand, "r_moon", -.25, -4.6, 4.6, .5, 2, 1)


def star(b):
    """The bomber: a star at the end of its life, cracked and far too bright."""
    b.part("body")
    gear.ball(b, 9.6, 4.6, "r_night_d", "r_void_d")
    b.part("head", (0, 9.6, 0))
    b.box(-3, 6.8, 3.8, 6, 5.6, 1, "r_glow_v")
    b.pair(.8, 9.8, 4.6, 1.5, 1.5, .5, "r_black")
    b.box(-1.4, 7.6, 4.6, 2.8, 1, .5, "r_black")
    b.part("body")
    for x, y, w, h in ((3.8, 7, .5, 5), (4.55, 9, .3, 2)):
        b.pair(x + .5, y, -2.4, w, h, 1, "r_star")
        b.pair(x + .5, y + 1, .8, w, h - 1, 1, "r_star")
    b.box(-.9, 13.4, -.9, 1.8, 4.6, 1.8, "r_glow_v")
    b.box(-.5, 17.6, -.5, 1, 1.6, 1, "r_star")
    b.box(-.9, 1.4, -.9, 1.8, 4, 1.8, "r_glow_v")
    b.box(-.5, .2, -.5, 1, 1.4, 1, "r_star")
    b.pair(2.8, 12.6, -.8, 1.6, 2.6, 1.6, "r_glow_v")
    b.pair(2.8, 4.4, -.8, 1.6, 2.4, 1.6, "r_glow_v")
    b.box(-.9, 8.8, -8, 1.8, 1.8, 3.8, "r_glow_v")
    b.box(-6.4, 9, -1, 12.8, .8, 2, "r_moon")
    hand = gear.arms(b, 6, 11, 5.4, 1.5, "r_glow_v", "r_night", "r_glow_v", "r_moon")
    gear.bomb(b, hand, "r_void_d", "r_moon", "r_star", 4)


def berserker(b):
    """The berserker: more void than armour; the pieces no longer close around him."""
    gear.legs(b, 2.8, 6.8, 3.6, "r_void_d", "r_night_d", "r_night", 5, "r_glow_v")
    b.part("body")
    b.box(-3.8, 5.8, -2.6, 7.6, 4, 5.4, "r_void_d")
    b.box(-5.4, 9, -3.2, 10.8, 6, 6.8, "r_void_d")
    b.box(-2, 9.4, 3.2, 4, 4.4, .8, "r_glow_v")
    b.pair(2.4, 8.6, 2.6, 3.4, 5.6, 1.6, "r_night")
    b.box(-4.2, 5.4, -2.9, 8.4, 1.4, 6, "r_moon")
    b.box(-1.2, 9.2, -5, 2.4, 6.8, 2, "r_night")
    for i in range(3):
        b.pair(1 + i * 1.7, 14.4, -3.4, 1.2, 4 - i, 1.6, ("r_glow_v", "r_night")[i % 2])
    hand = gear.arms(b, 7, 13.6, 3.2, 3.4, "r_void_d", "r_night", "r_night_d", "r_glow_v")
    b.part("arm")
    b.pair(5.4, 13.2, -2.6, 4.4, 2.2, 5.4, "r_night")
    b.pair(8.4, 14.6, -1, 1.5, 3.4, 1.6, "r_moon")
    b.part("head", (0, 14.4, 2))
    b.box(-2.8, 13.8, .2, 5.6, 4.6, 5, "r_night_d")
    b.pair(.6, 15.8, 5.2, 1.7, 1, .3, "r_star")
    b.box(-1.8, 14.2, 5.1, 3.6, 1, .3, "r_glow_v")
    b.box(-3.1, 17, .4, 6.2, 1.6, 5.4, "r_night")
    b.pair(2.4, 17, 1, 2, 1.6, 1.8, "r_moon")
    b.pair(3.8, 17.6, 1.2, 1.2, 3.6, 1.4, "r_moon")
    b.pair(3.2, 20.8, 1.4, 1, 1.6, 1, "r_moon")
    gear.axes(b, hand, "r_night_d", "r_moon", "r_glow_v")


def trader(b):
    """The treasurer collects what falls from the sky."""
    hand = wraith(b, "r_plum", "r_gold", eye="r_eye")
    gear.chest(b, "r_night_d", "r_gold", "r_star", y=6)
    b.part("head")
    b.box(-3.4, 18.6, -2.4, 6.8, 1, 5, "r_gold")
    for x in (-3, -.7, 1.7):
        b.box(x, 19.4, 1.4, 1.4, 1.6, 1, "r_gold")
    gear.purse(b, hand, "r_void", "r_gold")


def seer(b):
    """The enchanter: rings of a little planet turn around a hat full of stars."""
    hand = wraith(b, "r_void", "r_star")
    b.part("head")
    b.box(-5, 18.2, -4.8, 10, .9, 9.8, "r_void_d")
    b.box(-3, 19, -2.8, 6, 2.2, 5.6, "r_void")
    b.box(-2.1, 21, -2.4, 4.2, 2.2, 4, "r_void")
    b.box(-1.2, 23, -2.4, 2.4, 2, 2.6, "r_void")
    b.box(-.7, 24.6, -3.2, 1.4, 1.4, 1.6, "r_star")
    b.box(-3.2, 19.2, -3, 6.4, .8, 6, "r_moon")
    for x, y in ((-1.6, 21.6), (1, 19.9), (.4, 23.6)):
        b.box(x, y, 2.85 if y < 20 else 1.7 if y < 23 else .3, .7, .7, .3, "r_star")
    b.part("body")
    b.box(-1.3, 2.8, 2.6, 2.6, 9, .3, "r_night")
    gear.wand(b, hand, "r_moon", "r_star")
    gear.book(b, hand, "r_night", "r_moon", "r_glow_v")


def panther(b):
    """The tracker: constellations move over its flanks."""
    y = gear.beast(b, "r_night_d", "r_void_d", "r_night", "r_star", .92, 2, 0, "r_glow_v", tail=False)
    b.pair(1.4, y + 4, 5, 1.5, 2, 1, "r_night_d")
    b.pair(1.7, y + 4.2, 5.9, .9, 1.2, .3, "r_glow_v")
    b.box(-.5, y + 3.4, 8.7, 1, 1, .3, "r_star")
    b.part("body")
    for x, py, z in ((2.5, 9.6, -.8), (2.5, 7, 1.4), (2.6, 10.6, 2.6), (2.1, 9.4, -5.6), (2.1, 7.4, -3.8)):
        b.pair(x + .1, py, z, .5, .8, .8, "r_star")
    b.pair(2.55, 8.4, -.4, .2, .3, 3, "r_moon")
    b.pair(2.05, 8.4, -5.2, .3, .3, 2.6, "r_moon")
    for i in range(4):
        b.box(-.6, 10.6 + min(i, 2) * .5, -5.6 + i * 2.4, 1.2, 1.4 + i * .4, 1.6, ("r_glow_v", "r_night")[i % 2])
    b.box(-.7, 9, -9.8, 1.4, 1.3, 3.6, "r_void_d")
    b.box(-.7, 9.4, -12.8, 1.4, 1.3, 3.4, "r_night_d")
    b.box(-.8, 10.4, -14.6, 1.6, 3, 1.8, "r_glow_v")
    grow(b, 1.2)


def warden(b):
    hand = knight(b)
    b.part("head")
    moon(b, .4, 20, -.4, "r_star")
    b.part("body")
    b.box(-5, 14.2, -3.4, 10, 1.2, 7, "r_moon")
    gear.glaive(b, hand, "r_night_d", "r_moon", "r_star", 11)


ROLES = {0: bulwark, 1: archer, 2: priest, 3: reaper, 4: star, 5: berserker, 6: trader, 7: seer, 8: panther, 9: warden}


def draw(b, region, role):
    ROLES[role](b)
