"""The enemies of the Frozen Fjord, with elbows and knees: three hulking yetis, the small hunters of the fjord in their
fur parkas, a shaman under a caribou skull, a seer of the northern lights and an ice wolf.

Things held follow the forearm, as in legendy_goblins.py. Coordinates as in legendy_creatures.py.
"""
import legendy_foes
from legendy_dunes import at

# ---- yetis

YETI = (6.4, 3, .8)


def yeti(b):
    """A mountain of fur leaning forward: a low head between huge shoulders, arms that nearly reach the floor."""
    b.part("leg", (2.3, 6.2, -.4))
    b.pair(.5, 2.8, -2.2, 3.7, 4, 4, "r_snow")
    b.part("shin", (2.3, 3.2, -.3))
    b.pair(.8, .9, -1.9, 3.1, 2.8, 3.4, "r_snow_d")
    b.pair(.5, 0, -2, 3.7, 1.4, 5.4, "r_skin_id")
    for x in (.6, 1.9, 3.2):
        b.pair(x, 0, 3.2, .9, .9, 1, "r_claw")
    b.part("body")
    b.box(-3.8, 5.4, -2.7, 7.6, 3.6, 5.4, "r_snow_d")
    b.box(-4.2, 8, -2.8, 8.4, 3.4, 6, "r_snow")
    b.box(-2.6, 7, 2.8, 5.2, 4, .8, "r_skin_i")
    b.box(-5.4, 10.6, -3.2, 10.8, 5.2, 7.2, "r_snow")
    b.pair(.3, 11.2, 3.8, 3.6, 3, .8, "r_skin_i")
    b.box(-4.6, 15.4, -3, 9.2, 1.6, 5.4, "r_snow")
    for i in range(5):
        b.box(-4.8 + i * 2, 9.4 - (i * 3) % 2, 3.7, 1.7, 1.8, .6, ("r_snow", "r_snow_d")[i % 2])
        b.box(-4.8 + i * 2, 8.6 - (i * 2) % 3 * .6, -3.8, 1.8, 6.4, .8, ("r_snow_d", "r_snow")[i % 2])
    for x, z, h in ((-3, -3.2, 2.6), (-.7, -3.6, 3.6), (1.8, -3.2, 2.2)):
        b.box(x, 15.8, z, 1.4, h, 1.4, "r_ice")
    b.part("arm", (6.2, 14.4, .4))
    b.pair(4.8, 8.6, -1.6, 3.2, 6.4, 4, "r_snow")
    b.pair(4.6, 13, -2.2, 3.9, 3, 5, "r_snow_d")
    b.part("fore", (6.4, 8.8, .4))
    b.pair(4.6, 4.4, -1.8, 3.6, 5, 4.4, "r_snow")
    b.pair(4.5, 4, -1.9, 3.8, 1.2, 4.6, "r_snow_d")
    b.pair(4.7, 1.8, -1.6, 3.4, 2.8, 4.4, "r_skin_id")
    for x in (4.8, 6, 7.2):
        b.pair(x, 1, 1.4, .9, 1.4, 1.5, "r_claw")
    b.part("head", (0, 14.4, 3))
    b.box(-2.9, 13.6, 2, 5.8, 5.2, 4.6, "r_snow")
    b.box(-2.3, 13.6, 6, 4.6, 4, 1.1, "r_skin_i")
    b.box(-2.6, 16.4, 6, 5.2, 1.2, 1.5, "r_skin_id")
    b.pair(.6, 15.5, 7, 1.2, .9, .3, "r_glow_i")
    b.box(-.7, 14.8, 7, 1.4, 1, .6, "r_skin_id")
    b.box(-1.9, 13.4, 6.6, 3.8, .9, .7, "r_mouth")
    b.box(-2.3, 12.4, 4, 4.6, 1.2, 3, "r_skin_i")
    b.pair(1.2, 13.2, 7, .8, 1.7, .6, "r_bone")
    b.box(-2.3, 18.6, 2.2, 4.6, .9, 3.8, "r_snow_d")
    # ram's horns
    b.pair(2.6, 16.6, 2.8, 2, 2, 2, "r_bone")
    b.pair(4.2, 15.8, 2.6, 1.5, 2.6, 2, "r_bone")
    b.pair(4.6, 14.4, 3.6, 1.2, 1.8, 2, "r_bone")
    b.pair(4.7, 14.2, 5.4, .9, 1.1, 1.4, "r_claw")


def bulwark(b):
    yeti(b)
    b.part("body")
    b.box(-4.4, 7.6, -3, 8.8, 1.1, 6.4, "r_leather")
    b.box(-1.2, 7.2, 3.2, 2.4, 1.8, .7, "r_iron")
    b.part("fore")
    # A door of ice frozen over a wooden frame.
    x, y, z = -YETI[0], YETI[1] - 2.2, YETI[2]
    b.box(x - 4, y, z - 5.4, 8, 1.1, 10.4, "r_ice")
    b.box(x - 3.2, y + .1, z + 5, 6.4, .9, 1.6, "r_ice")
    b.box(x - 4.4, y + .4, z - 3, 8.8, .9, 1.4, "r_wood")
    b.box(x - 4.4, y + .4, z + 2, 8.8, .9, 1.4, "r_wood")
    for dx, dz, h in ((-2.6, -3.4, 1.6), (.4, -1.2, 2.4), (-1.4, 1.8, 1.8), (1.8, 3, 1.4)):
        b.box(x + dx, y - h, z + dz, 1.4, h + .2, 1.4, "r_ice")
    b.box(x - .6, y - 1.6, z - .8, 1.2, 1.6, 1.2, "r_glow_i")
    # The club: a tree trunk with ice in it.
    at(b, YETI, "r_wood", -.8, -.8, -3, 1.6, 1.6, 6)
    at(b, YETI, "r_wood", -1.3, -1.3, 3, 2.6, 2.6, 6)
    at(b, YETI, "r_iron", -1.5, -1.5, 5.4, 3, 3, 1)
    for dx, dy, dz in ((-.6, -2.8, 4), (.9, -.6, 7.2), (-2.4, -.6, 7), (-.6, -2.8, 7.4)):
        at(b, YETI, "r_ice", dx, dy, dz, 1.3, 1.6, 1.3)


def berserker(b):
    yeti(b)
    b.part("head")
    b.box(-3.2, 17.6, 1.7, 6.4, 1.6, 5.2, "r_iron_d")
    b.box(-.6, 15.6, 7, 1.2, 3, .6, "r_iron")
    b.box(-3, 15.9, 7.05, 6, .45, .25, "r_cloth")
    b.part("body")
    b.box(-5.6, 12.4, -3.4, 11.2, 1, 7.8, "r_leather")
    b.box(-1.4, 11.8, 4.2, 2.8, 2.4, .8, "r_iron")
    b.box(-4.4, 7.4, -3, 8.8, 1.2, 6.4, "r_cloth")
    b.box(-1.8, 3.8, 2.9, 3.6, 4, .6, "r_cloth_d")
    b.part("fore")
    for s in (1, -1):
        x, y, z = s * YETI[0], YETI[1], YETI[2]
        b.box(x - .5, y - .5, z - 3, 1, 1, 12.6, "r_wood")
        b.box(x - .9, y - 1, z + 6.2, 1.8, 1.8, 2.6, "r_iron_d")
        b.box(x - .4, y - 3.4, z + 5.8, .8, 2.8, 3.6, "r_ice")
        b.box(x - .35, y - 4.8, z + 4.6, .7, 1.8, 6, "r_ice")
        b.box(x - .4, y + .6, z + 6.6, .8, 1.8, 1.6, "r_ice")


def warden(b):
    """Guard of the glacier: ice has grown over its back and shoulders; a crescent of ice on a mast."""
    yeti(b)
    b.part("body")
    for x, y, z, h in ((-4.4, 14, -4.4, 4.4), (3, 14, -4.4, 4), (-1.9, 13, -4.8, 6.4), (.6, 13, -4.8, 7.4)):
        b.box(x, y, z, 1.7, h, 1.7, "r_ice")
    b.box(-4.6, 11.2, 4, 9.2, 1.4, .9, "r_iron")
    b.box(-1, 10.8, 4.4, 2, 2.2, .8, "r_glow_i")
    b.part("arm")
    b.pair(5, 15.6, -1.4, 1.7, 3.4, 1.7, "r_ice")
    b.pair(7, 14.8, -.2, 1.5, 3, 1.5, "r_ice")
    b.pair(4.5, 12.6, -2.3, 4.1, .9, 5.2, "r_iron")
    b.part("head")
    b.box(-3.2, 17.4, 1.8, 6.4, 1.2, 5.2, "r_iron")
    for x, h in ((-2.6, 2), (-.7, 3.4), (1.3, 2)):
        b.box(x, 18.4, 5.4, 1.3, h, 1.2, "r_ice")
    b.part("fore")
    at(b, YETI, "r_wood", -.6, -12, -.6, 1.2, 22, 1.2)
    at(b, YETI, "r_iron", -.9, -11, -.9, 1.8, 1.6, 1.8)
    at(b, YETI, "r_ice", -.4, -16, .4, .8, 6.4, 3)
    at(b, YETI, "r_ice", -.4, -17, 3.2, .8, 7.6, 1.6)
    at(b, YETI, "r_ice", -.4, -13.6, -2.6, .8, 2, 2.2)
    at(b, YETI, "r_glow_i", -.7, -13.4, -.7, 1.4, 1.8, 1.4)


# ---- the hunters of the fjord

HUNTER = (3.9, 4, .2)


def hunter(b, coat="r_parka", hood=True):
    """Small and round in a parka with fur trim; only two eyes glow under the hood."""
    b.part("leg", (1.7, 5.4, 0))
    b.pair(.4, 2.6, -1.5, 2.6, 3, 3, "r_fur")
    b.part("shin", (1.7, 2.8, 0))
    b.pair(.55, .9, -1.4, 2.3, 2.2, 2.7, "r_fur")
    b.pair(.4, 2.2, -1.6, 2.6, .9, 3.1, "r_snow")
    b.pair(.45, 0, -1.5, 2.5, 1.2, 4.2, "r_leather")
    b.part("body")
    b.box(-3.5, 3.8, -2.3, 7, 4.4, 4.8, coat)
    b.box(-3.8, 3.2, -2.6, 7.6, 1.3, 5.4, "r_snow")
    b.box(-3.6, 7, -2.4, 7.2, 1, 5, "r_leather")
    b.box(-.8, 6.8, 2.5, 1.6, 1.4, .4, "r_bone")
    b.box(-3.2, 8, -2.1, 6.4, 3.6, 4.4, coat)
    b.box(-.6, 4.4, 2.35, 1.2, 7, .4, "r_snow")
    b.part("arm", (3.8, 10.8, 0))
    b.pair(2.9, 7.4, -1.2, 2.1, 4, 2.4, coat)
    b.part("fore", (3.9, 7.6, 0))
    b.pair(2.9, 5, -1.2, 2.1, 2.8, 2.5, coat)
    b.pair(2.7, 4.7, -1.5, 2.5, 1, 3, "r_snow")
    b.pair(2.9, 3, -1.1, 2, 2, 2.4, "r_leather")
    b.part("head", (0, 11.4, .3))
    if hood:
        b.box(-3.3, 11.2, -2.8, 6.6, 5.8, 5, coat)
        b.box(-2.7, 16.8, -2.4, 5.4, 1, 4.2, coat)
        b.box(-3.6, 16, 1.6, 7.2, 1.6, 1.8, "r_snow")
        b.box(-3.6, 10.8, 1.6, 7.2, 1.6, 1.8, "r_snow")
        b.pair(2.6, 11.8, 1.6, 1.2, 5, 1.8, "r_snow")
    b.box(-2.6, 12.2, 1.4, 5.2, 4, .9, "r_skin_id")
    b.box(-2.4, 14, 2.2, 4.8, 1.2, .3, "r_black")
    b.pair(.6, 14.2, 2.4, 1.2, .8, .3, "r_glow_i")
    b.box(-1.9, 12.2, 2.1, 3.8, 1.6, .8, "r_leather")


def archer(b):
    hunter(b)
    b.part("body")
    b.box(-2.6, 5.4, -4.6, 2.4, 6.4, 2, "r_fur")
    for i in range(3):
        b.box(-2.4 + i * .7, 11.6, -4.2 + (i % 2) * .7, .4, 2.4, .4, "r_wood")
        b.box(-2.6 + i * .7, 13.2, -4.4 + (i % 2) * .7, .8, 1.2, .8, "r_snow")
    b.part("fore")
    # A bow of antler.
    for i, (dy, d) in enumerate(((1, 1.4), (-.3, 2), (-1.4, 2.2), (-1.5, 2.4), (-1.4, 2.2), (-.3, 2), (1, 1.4))):
        at(b, HUNTER, "r_bone", -.5, dy - .5, -6.9 + i * 2, 1, 1.1, d)
    at(b, HUNTER, "r_bone", -.45, .2, -8, .9, 2, 1)
    at(b, HUNTER, "r_bone", -.45, .2, 6.9, .9, 2, 1)
    at(b, HUNTER, "r_ice", -.1, 1.1, -6.6, .2, .2, 13.2)
    at(b, HUNTER, "r_leather", -.65, -2.2, -1.1, 1.3, 1.4, 2.2)


def stalker(b):
    """The assassin: white as the snow it hides in, a mask of bone and two knives of ice."""
    hunter(b, "r_snow_d")
    b.part("head")
    b.box(-2.3, 12.2, 2.3, 4.6, 3.8, .8, "r_bone")
    b.pair(.5, 14.2, 3, 1.3, .8, .3, "r_glow_i")
    b.box(-.4, 12.2, 3, .8, 1.6, .4, "r_black")
    b.pair(1.6, 17, -.8, 1.4, 2.6, 1.2, "r_snow")
    b.part("body")
    b.box(-3.7, 3.4, -3.2, 7.4, 8, .8, "r_snow")
    b.part("fore")
    for s in (1, -1):
        x = s * HUNTER[0]
        b.box(x - .4, 2.2, -.3, .8, 1.4, .9, "r_leather")
        b.box(x - .9, 1.7, -.5, 1.8, .6, 1.3, "r_bone")
        b.box(x - .4, -2, -.3, .8, 3.8, 1, "r_ice")
        b.box(x - .25, -3.8, -.1, .5, 2, .6, "r_ice")


def thrower(b):
    """The bomber: goggles, a sledge of powder on his back and a frozen bomb."""
    hunter(b, "r_parka_d")
    b.part("head")
    b.pair(.3, 13.6, 2.5, 2.2, 2, .9, "r_iron")
    b.pair(.7, 14, 3.2, 1.4, 1.2, .4, "r_fire")
    b.part("body")
    b.box(-3.2, 5, -5.6, 6.4, 6.4, 3, "r_wood")
    b.box(-3.4, 6, -5.8, 6.8, .8, 3.4, "r_iron")
    b.box(-3.4, 9.4, -5.8, 6.8, .8, 3.4, "r_iron")
    b.pair(1, 11.4, -4.8, 1.2, 1.6, 1.2, "r_ice")
    b.part("fore")
    at(b, HUNTER, "r_ice", -2.2, -4.4, -1.9, 4.4, 4, 4.4)
    at(b, HUNTER, "r_ice", -1.6, -5, -1.3, 3.2, 5.2, 3.2)
    at(b, HUNTER, "r_iron", -2.35, -2.8, -.3, 4.7, .9, 1)
    at(b, HUNTER, "r_fire", -.9, -5.4, -.6, 1.8, .7, 1.8)
    at(b, HUNTER, "r_fur_l", -.3, -6.6, 0, .6, 1.4, .6)
    at(b, HUNTER, "r_fire", -.6, -7.6, -.3, 1.2, 1.2, 1.2)


def trader(b):
    hunter(b, "r_parka_d")
    b.part("head")
    b.box(-3, 17.4, -2.6, 6, 1, 5, "r_gold")
    for x in (-2.8, -.7, 1.5):
        b.box(x, 18.3, 1, 1.3, 1.4, 1, "r_gold")
    b.part("body")
    b.box(-4.6, 4.4, -7, 9.2, 5.6, 4.4, "r_leather")
    for i, mat in enumerate(("r_snow", "r_fur_l", "r_fur")):
        b.box(-5 + i * .4, 10 + i * 1.7, -6.8 + i * .3, 10 - i * .8, 1.8, 4 - i * .4, mat)
    b.pair(2.8, 4, -7.4, .9, 11.4, .6, "r_gold")
    b.box(-1.4, 6, -7.6, 2.8, 2.4, .7, "r_gold")
    b.part("fore")
    at(b, HUNTER, "r_gold", -1.3, -2.4, -1, 2.6, 2.2, 2.6)
    at(b, HUNTER, "r_glow_i", -.7, -3.2, -.4, 1.4, 1, 1.4)


def shaman(b):
    """The healer: a caribou skull with wide antlers, a cloak of feathers, a staff with a caught aurora."""
    hunter(b, "r_scale_d")
    b.part("head")
    b.box(-2.4, 14.4, .6, 4.8, 3.2, 3.6, "r_bone")
    b.box(-1.7, 12.2, 3, 3.4, 3.4, 2.4, "r_bone")
    b.box(-1.2, 11.2, 3.8, 2.4, 1.6, 2, "r_bone")
    b.pair(1.3, 15, 4, 1.1, 1.2, .4, "r_glow_i")
    b.pair(1.8, 17, 0, 1.2, 3.4, 1.2, "r_bone")
    b.pair(2.8, 19.4, 0, 2.8, 1.2, 1.2, "r_bone")
    b.pair(5, 20, 0, 1.1, 3.6, 1.1, "r_bone")
    b.pair(3.2, 20.4, .1, 1, 2.6, 1, "r_bone")
    b.pair(6, 20.8, .1, 1.6, .9, .9, "r_bone")
    b.part("body")
    for i in range(5):
        b.box(-4 + i * 1.6, 2.4 + (i % 2) * .8, -3.2, 1.5, 8.6, .7, ("r_web_d", "r_snow")[i % 2])
    b.box(-3.7, 10.2, -2.6, 7.4, 1.6, 5.4, "r_snow")
    b.box(-1.8, 9, 2.7, 3.6, .8, .5, "r_bone")
    b.part("fore")
    at(b, HUNTER, "r_wood", -.45, -8, -.45, .9, 17, .9)
    at(b, HUNTER, "r_bone", -2, -9, -.5, 4, 1, 1)
    at(b, HUNTER, "r_bone", -2.4, -12, -.5, 1, 3.4, 1)
    at(b, HUNTER, "r_bone", 1.4, -12, -.5, 1, 3.4, 1)
    at(b, HUNTER, "r_glow_i", -1.1, -12, -1.1, 2.2, 2.4, 2.2)
    at(b, HUNTER, "r_web_d", -.2, -7.6, .5, .4, 2.6, .7)


def seer(b):
    """The enchanter of the northern lights: a tall hat, a long beard of ice and a book with a glowing page."""
    hunter(b, "r_plum", hood=False)
    b.part("head")
    b.box(-2.8, 11.6, -2.4, 5.6, 4.8, 4.2, "r_skin_id")
    b.box(-3, 11, -2.7, 6, 5, .9, "r_snow")
    b.box(-2.2, 8.6, 1.8, 4.4, 4.8, 1.2, "r_ice")
    b.box(-1.3, 7, 2, 2.6, 2, .9, "r_ice")
    b.box(-4.7, 16, -4, 9.4, .9, 8.6, "r_plum")
    b.box(-3.3, 16.7, -2.7, 6.6, 1.8, 5.8, "r_snow")
    b.box(-2.7, 18.3, -2.2, 5.4, 2.2, 4.6, "r_plum")
    b.box(-1.9, 20.4, -2.2, 3.8, 2, 3.4, "r_plum")
    b.box(-1.1, 22.2, -2.8, 2.2, 1.6, 2.6, "r_plum")
    b.box(-.8, 21.8, -4.2, 1.6, 1.6, 1.6, "r_glow_i")
    b.part("fore")
    at(b, HUNTER, "r_bone", -.35, -5.4, -.3, .7, 6, .7)
    at(b, HUNTER, "r_glow_i", -.8, -7, -.8, 1.6, 1.8, 1.6)
    x, y, z = -HUNTER[0], HUNTER[1] - 1.4, HUNTER[2] + 1.6
    b.box(x - 2.9, y - 2.2, z, 5.8, 4.4, .5, "r_scale_d")
    b.box(x - 2.6, y - 1.9, z + .5, 2.4, 3.8, .6, "r_bone")
    b.box(x + .2, y - 1.9, z + .5, 2.4, 3.8, .6, "r_bone")
    b.box(x + .7, y - 1, z + 1.05, 1.4, 1.8, .2, "r_glow_i")


# ---- the wolf (the four-legged build: arms are the front legs, legs the hind legs)

def wolf(b):
    b.part("body")
    b.box(-2.3, 6.2, -6.8, 4.6, 4.4, 5.6, "r_snow_d")
    b.box(-2.8, 5.8, -1.8, 5.6, 5.4, 6, "r_snow")
    b.box(-3.2, 7, 1, 6.4, 5, 3.4, "r_snow")
    b.box(-2.4, 5, 0, 4.8, 1.4, 4, "r_snow_d")
    for i, (x, z, h) in enumerate(((-.7, -5.8, 2), (-.8, -3.6, 2.8), (-.9, -1.2, 3.6), (-.8, 1.4, 3))):
        b.box(x, 10.4 + (i > 0) * .5 + (i == 3) * .6, z, 1.6, h, 1.6, "r_ice")
    for x, z, h in ((1.4, -2.2, 2), (1.8, .6, 2.4)):
        b.pair(x, 10.8, z, 1.1, h, 1.2, "r_ice")
    b.box(-1.1, 8.6, -9.4, 2.2, 2, 3, "r_snow")                 # tail
    b.box(-1.4, 8, -12.4, 2.8, 2.6, 3.4, "r_snow_d")
    b.box(-.9, 8.4, -14.2, 1.8, 1.8, 2, "r_ice")
    b.part("head", (0, 10.4, 4))
    b.box(-3, 8.6, 3.6, 6, 5, 2, "r_snow_d")
    b.box(-2.4, 9.2, 5, 4.8, 4.2, 3.6, "r_snow")
    b.box(-1.4, 9.3, 8.4, 2.8, 2, 3.2, "r_snow_d")
    b.box(-1.2, 8.6, 8.2, 2.4, .8, 2.8, "r_skin_id")
    b.box(-.7, 10.6, 11.3, 1.4, 1, .6, "r_black")
    b.pair(.8, 8.7, 10.6, .5, 1.1, .5, "r_bone")
    b.pair(1.1, 11.4, 8.4, 1.1, .8, .4, "r_glow_i")
    b.pair(1, 12, 7.6, 1.5, .8, 1.3, "r_snow_d")
    b.pair(1.2, 13.2, 5.2, 1.3, 2.4, 1.1, "r_snow")
    b.pair(1.4, 13.4, 6.1, .8, 1.6, .3, "r_skin_i")
    b.box(-.6, 13.2, 5, 1.2, 2, 1.4, "r_ice")
    b.part("arm", (2, 7.6, 2.6))
    b.pair(1.1, 3.6, 1.2, 2.2, 4.8, 2.8, "r_snow")
    b.pair(1.3, .8, 1.8, 1.8, 3.2, 1.9, "r_snow_d")
    b.pair(1.1, 0, 1.6, 2.2, 1.1, 3, "r_ice")
    b.part("leg", (1.8, 8, -4.6))
    b.pair(1, 4, -6.4, 2.2, 5, 3.6, "r_snow_d")
    b.pair(1.2, 1, -6.6, 1.7, 3.6, 1.8, "r_snow_d")
    b.pair(1, 0, -6.6, 2.2, 1.1, 3, "r_ice")
    legendy_foes._grow(b, 1.2)


ROLES = {0: bulwark, 1: archer, 2: shaman, 3: stalker, 4: thrower, 5: berserker, 6: trader, 7: seer, 8: wolf,
         9: warden}


def draw(b, region, role):
    ROLES[role](b)
