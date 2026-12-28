"""Jak złowić Lewiatana: the six fish that hardly anybody has ever seen (Rarity.PRADAWNA and Rarity.SEKRETNA).

They are larger than all others and have one picture with their colours together. There are no mutations of them.
"""
import math

from lowisko import EYE, SHINE, SIDES, Fish

BONE, BONE2, BONE3, BONE4 = "#d8ab6c", "#b98548", "#8f6232", "#664222"
IVORY = "#fff3d4"
GOLD, GOLD2, GOLD3 = "#ffc93c", "#d9921f", "#8a5210"


def paszcza():
    """Dunkleosteus: a head like a helmet, with blades instead of teeth."""
    f = Fish(8)
    skin, skin2, pale = "#3f6a80", "#2b4a5e", "#dfe6cc"
    f.hull([(-20, 1, 6, 4), (-18, -1, 8, 6), (-14, -1, 10, 8), (-8, -1, 11, 8)], -2, [(7, BONE), (3, BONE2), (-2, BONE3)], BONE, BONE4, soft=2)
    f.hull([(-17, -9, -6, 4), (-15, -10, -5, 6), (-10, -10, -1, 7)], -2, [(-4, BONE3), (-11, BONE2)], None, BONE4, soft=1)
    f.put(-5, -5, -17, 4, -2, -10, "#5c1a28")  # its throat
    f.card((1, -2.2, -21), (4.8, 1.4, -18.4), IVORY, SIDES)  # the blades: each ends in a point
    f.card((1.7, -4.4, -20.8), (4.1, -2.1, -18.6), IVORY, SIDES)
    f.card((2.3, -6.2, -20.6), (3.5, -4.3, -18.8), "#ffffff", SIDES)
    f.card((5, -3.4, -18.6), (6.4, -.6, -11), IVORY, SIDES)
    f.card((4.6, -7, -18.8), (6.2, -4.2, -16.4), "#f0dcae", SIDES)
    f.card((4.9, -4.3, -18.5), (5.9, -2.4, -16.7), IVORY, SIDES)
    f.card((5.2, -5.4, -16.4), (6.6, -3.4, -10.4), "#f0dcae", SIDES)
    f.hull([(-2, -9, 9, 8), (3, -8, 8, 7), (7, -6, 6, 5)], 10, [(4, skin), (-2, "#4f8296"), (-6, "#9cbcb2"), (-10, pale)], skin2, pale, soft=2)
    for z, high, low, tone in ((-3.4, 11.6, -7, BONE2), (.4, 10.4, -4, BONE3)):  # the collar of its armour
        f.card((-8.8, low, z), (8.8, high, z + 3.4), tone, SIDES, mirror=False)
    for y, z, h, w in ((3.4, -13.4, .7, 10), (-.6, -6, 4, .7), (5, -7, 4.6, .7)):  # its seams
        f.mark(y, z, y + h, z + w, BONE4)
    for y, z in ((8.4, -11), (8.4, -5), (.6, -4), (-3, -8), (-7.6, -12.6)):
        f.mark(y, z, y + 1.2, z + 1.2, IVORY)
    x = f.side(3, -16, 6, -12)
    f.disc(x + .1, 3.8, -14.6, 3.5, .7, BONE4, "x", 1, mirror=True)
    f.eye(1.9, -16.5, 3.9, "#ffb52e*11", x=x + .7, pupil="#3a0d12")
    f.card((x + .4, 5.2, -17.4), (x + 2, 6.8, -11.4), BONE, SIDES, turn=14)  # it is always angry
    f.web([(-1, 9.6), (3, 9.4), (7, 7)], [(4, 18.6), (8.6, 17), (12, 12)], 5, (skin, "#4f8296"), "#ff9a4a", thick=1.4)
    f.web([(2, -7.6), (6, -6)], [(8, -13), (11, -10)], 3.6, (skin, "#4f8296"), "#ff9a4a", thick=1.2)
    f.paddles(-5, 1, 11, 3.8, (skin, "#4f8296"), "#ff9a4a", out=.95, drop=.45, rays=3)
    f.hull([(8, -5, 5, 4), (12, -3, 4, 3)], 16, [(1, skin), (-2, "#4f8296"), (-6, "#9cbcb2")], skin2, pale, f.tail, soft=1)
    f.web([(14, 3), (15, 1.4), (15, -.4), (14, -2)], [(21.8, 15.4), (20.6, 7.6), (19.6, -4), (19.8, -11.4)], [5, 5, 4.6, 4.8], (skin, "#4f8296"), "#ff9a4a", True, thick=1.4)
    return f


def plezjozaur():
    """Its long neck is what moves; the four flippers and the back stay."""
    f = Fish(-3)
    back, side, light, belly = "#1f7f86", "#2fa79c", "#66d1b4", "#eef9d6"
    f.hull([(-6, -4, 3, 4), (-4, -6, 5, 6), (-1, -8, 7, 8), (8, -7, 6, 7), (12, -5, 4, 5), (15, -3, 3, 3)], 17,
           [(3, side), (-2, light), (-9, belly)], back, belly, soft=2)
    f.snake([(16, 0, 5.4, 5), (19.4, .6, 3.6, 3.4), (22.8, 2.2, 1.8, 1.8)], side, belly, tail=False)
    for z, y, high in ((-3.4, 5, 2.6), (0, 7, 3.4), (3.6, 7, 3.8), (7.2, 7, 3), (10.6, 5.4, 2.4)):  # a comb on its back
        f.ray((z, y - .4), (z + 2, y + high), 2.6, "#ffb84a", 1.4)
    for y, z, big in ((2.6, .4, 2.4), (3, 5, 1.8), (.2, 3, 1.6), (.6, 8.4, 2.2), (2.6, 9.4, 1.2), (.4, -2.4, 1.4)):
        f.mark(y, z, y + big, z + big, "#17616b")
    for y, z, long, wide, drop in ((-4, -2, 15, 4.8, .34), (-4, 9, 12, 4.2, .3)):
        f.paddles(y, z, long, wide, (side, "#38b5a6"), light, out=.95, drop=drop, rays=3)
    neck = [(-3.4, 0, 8, 8), (-7, 3, 6.4, 6), (-10, 7.4, 5.4, 5), (-11.6, 12, 4.8, 4.6), (-13.4, 16, 4.6, 4.6)]
    f.snake(neck, side, belly, ("#ffb84a", 1.6), tail=True)
    f.card((-3.4, 14.4, -18.6), (3.4, 20.4, -11.4), side, SIDES, True, False)  # its small head
    f.card((-2.8, 20.2, -17.6), (2.8, 21.4, -12), back, SIDES, True, False)
    f.card((-2.8, 15.6, -23.4), (2.8, 18.6, -18.4), side, SIDES, True, False)
    f.card((-2.6, 14, -22.8), (2.6, 15.7, -16), belly, SIDES, True, False)
    f.card((.8, 17.6, -23.6), (1.7, 18.4, -23.3), "#0f4d57", ("north",), True)
    for z in (-22.6, -20.6):
        f.card((2.7, 14.8, z), (3, 15.9, z + .9), "#ffffff", ("east", "north", "south", "down"), True)
    f.eye(16.4, -17.4, 3.4, "#ffe27a", x=3.4, tail=True)
    f.card((3.3, 14.8, -14.6), (3.6, 16, -12.8), "#ff9aa8", ("east",), True)
    return f


def trylobit():
    """Seen from above: a shield of ice, a back of plates and spikes all around."""
    f = Fish(5)
    deep, ice, light, white = "#2f6fc4", "#58b4f0", "#a4e4ff", "#eafaff"
    f.disc(0, 0, -9, 12.6, 1.9, (ice, "#66bdf4"), "y", 1)
    f.disc(0, 2.2, -9.6, 9.2, 1.2, (light, "#b4eaff"), "y", 1)
    f.disc(0, 4, -11, 5.4, 1.4, white, "y", 1)
    f.card((-13, -1.4, -9), (13, 1.4, -2), ice, SIDES, mirror=False)
    f.disc(6.9, 4.6, -9, 3, 2, deep, "y", 1, mirror=True)  # eyes that see everything
    f.disc(6.9, 6.8, -9, 2.3, .4, "#ffd257*15", "y", 1, mirror=True)
    f.card((6.3, 7.1, -11), (7.5, 7.5, -7), EYE, ("up", "east", "west", "north", "south"))
    f.ray((12, 0, -6), (15.4, -.4, 5), 3.4, deep, 1.6, mirror=True)  # the long spikes of its cheeks
    f.ray((15.4, -.4, 5), (16.6, -.8, 14), 2, light, 1.2, mirror=True)
    for i in range(7):
        z, tail = -3.4 + i * 2.9, i > 2
        half, tone = 11.6 - i * .95, (ice, "#66bdf4")[i % 2]
        f.card((-3.6 + i * .2, -1.2, z), (3.6 - i * .2, 4.4 - i * .3, z + 2.6), (light, "#b4eaff")[i % 2], SIDES, tail, False)
        f.card((-.7, 4.2 - i * .3, z + .5), (.7, 5.2 - i * .3, z + 1.9), "#ffffff*14", SIDES, tail, False)
        f.ray((3, 1.9 - i * .1, z + 1.2), (half, .2, z + 2.2), 2.7, tone, 2.2, tail, True)
        f.ray((half - .3, .2, z + 2.2), (half + 3.4, -.6, z + 5), 1.8, white, 1.3, tail, True)
    f.disc(0, .2, 17.2, 4.8, 1.4, (ice, "#66bdf4"), "y", 1, True)
    f.disc(0, 1.9, 16.8, 2.8, .7, light, "y", 1, True)
    f.ray((0, .4, 20), (0, .2, 23.6), 2.2, white, 1.3, True)
    f.ray((3, .4, 19.4), (4.6, 0, 23), 1.7, white, 1.1, True, True)
    f.ray((3.4, .8, -20.6), (7.6, 3, -23.8), .9, white, .9, mirror=True)  # feelers
    return f


def ichtiozaur():
    """It lives in the hot springs of the volcano, and its skin has cracks with fire below them."""
    f = Fish(9)
    coal, coal2, dark, glow, hot = "#5a3040", "#43222f", "#2c1722", "#ff8a1f*14", "#ffd23c*15"
    f.hull([(-13, -4, 3, 3), (-11, -6, 5, 5), (-7, -8, 7, 7), (1, -7, 7, 6), (5, -5, 6, 5), (8, -4, 4, 4)], 11,
           [(3, coal2), (-2, coal), (-5, "#c2563a"), (-9, "#ff9a5a")], dark, "#ffb87a", soft=2)
    f.card((-2.2, -1.4, -23.6), (2.2, 1, -12.4), coal, SIDES, mirror=False)  # a long narrow snout
    f.card((-1.7, .8, -21.6), (1.7, 1.8, -12.4), coal2, SIDES, mirror=False)
    f.card((-1.9, -4, -22.4), (1.9, -2, -12.4), "#ff9a5a", SIDES, mirror=False)
    for i in range(5):
        f.card((1.6, -2.2, -22.2 + i * 2), (2.1, -1, -21.2 + i * 2), "#ffffff", SIDES)
    for y1, z1, y2, z2, turn in ((1.6, -4, 2.4, 1, 24), (-.6, -.6, .2, 3.6, -20), (2.6, 2, 3.3, 6, 16), (-1.8, -5, -1.1, -1.4, -14), (4.6, -6.6, 5.2, -3, -12), (.2, 6, .8, 9, 10)):
        f.mark(y1, z1, y2, z2, glow, turn, .14)
    f.disc(f.side(-1, -11, 4, -7) + .1, 1.1, -8.7, 3.6, .5, dark, "x", 1, mirror=True)
    f.eye(-1.3, -11.1, 4.8, "#ffd257*11", x=f.side(-1, -11, 4, -7) + .5, pupil="#4a0f14")
    f.web([(-3, 6), (0, 6.4), (3, 6.4)], [(3, 17.6), (6.4, 15), (8.4, 10.6)], 4.4, (coal2, coal), glow, thick=1.5, tip=.24)
    f.paddles(-4, -5, 14, 4.4, (coal, coal2), glow, out=.85, drop=.6, rays=3)
    f.paddles(-3.4, 4, 7, 3, (coal, coal2), glow, out=.8, drop=.6)
    for z, y in ((-6, 7), (6, 6.2)):  # little flames on its back
        f.ray((z, y - .4), (z + 2.4, y + 3), 1.8, "#ff8a1f*14", 1.6)
        f.ray((z + .4, y - .2), (z + 1.6, y + 1.6), 1.2, hot, 1.8)
    f.hull([(9, -3, 3, 3), (13, -2, 2, 2)], 16, [(1, coal2), (-4, coal)], dark, "#c2563a", f.tail, soft=1)
    f.web([(14, 1.4), (15, .4), (15, -.4), (14, -1.4)], [(21.8, 14), (19, 5), (19, -5), (21.8, -14)], [5, 4.6, 4.6, 5], (coal2, coal), glow, True, thick=1.5, tip=.22)
    return f


def amonit():
    """The king of the sunken city in his house of nacre; his face and his arms move."""
    f = Fish(-4)
    pearl, violet, violet2, rose = "#f0e2ff", "#8a63d8", "#6a44b4", "#ffc2dc"
    y, z = 3, 6.4
    f.disc(0, y, z, 15.6, 3.6, (violet, violet2), "x", 2)  # whorl by whorl
    f.disc(0, y + .4, z - .4, 12, 4.6, (pearl, "#dcc8f8"), "x", 2)
    f.disc(0, y + .8, z - .8, 8.6, 5.5, (violet, violet2), "x", 2)
    f.disc(0, y + 1.1, z - 1.1, 5.4, 6.3, (rose, "#ffd6e8"), "x", 2)
    f.disc(0, y + 1.3, z - 1.3, 2.4, 7, "#ffd23c*13", "x", 2)
    for i in range(16):  # golden ribs over the back of the shell
        a = math.radians(i * 22.5 + 11)
        if -2.9 < math.atan2(math.sin(a), math.cos(a)) < -1.75:
            continue  # the way out
        c, s = math.cos(a), math.sin(a)
        f.ray((z + c * 11.6, y + s * 11.6), (z + c * 16.4, y + s * 16.4), 1.9, GOLD if i % 2 else GOLD2, 8.2)
    f.card((-5.6, -11.6, -11.4), (5.6, .6, -4), GOLD2, SIDES, mirror=False)  # the gate of his house
    f.card((-6.2, -12.2, -12.4), (6.2, 1.2, -10.8), GOLD, SIDES, mirror=False)
    f.card((-5, 17.6, 1.6), (5, 20.4, 11.6), GOLD, SIDES, mirror=False)  # his crown
    f.card((-4, 20.2, 2.6), (4, 21, 10.6), "#c4304a", SIDES, mirror=False)
    for at in (2.4, 6.6, 10.8):
        f.ray((4.4, 20, at), (5, 23.6, at), 2, GOLD, 1.4, mirror=True)
        f.card((4.8, 18.4, at - .7), (5.4, 19.7, at + .7), "#ff4f7a*14", ("east", "up", "down", "north", "south"))
    skin, skin2, light = "#ff9d8a", "#f07a72", "#ffd9c4"
    f.card((-4.8, -10.6, -16.6), (4.8, -.6, -8), skin, SIDES, True, False)
    f.card((-4, -.8, -15.6), (4, .4, -9), skin2, SIDES, True, False)
    f.eye(-6.4, -15.8, 4.6, "#fff0a0", x=4.8, tail=True)
    for i, (x, low, bend, long) in enumerate(((1.2, -2.4, 1.8, 6.6), (3.4, -4, 2.8, 6), (1.4, -6.4, -1, 6.8), (3.6, -8, -2.4, 6.4), (1.2, -9.6, -4, 5.4))):
        f.snake([(-15.6, low, 2, 1.9), (-19, low + bend * .3, 1.7, 1.6), (-16.4 - long, low + bend, 1.2, 1.1)], (skin, skin2)[i % 2], light, tail=True, x=x, mirror=True)
    return f


def kaczka():
    """Nobody knows how it got here."""
    f = Fish(-5)
    yellow, deep, light, beak = "#ffd62e", "#f5b41a", "#fff08a", "#ff8a1f"
    f.hull([(-9, -9, -1, 5), (-7, -11, 1, 7), (-3, -12, 2, 9), (7, -11, 2, 8), (11, -9, 4, 6), (14, -6, 6, 4)], 16,
           [(-1, yellow), (-7, "#ffcf26"), (-13, deep)], light, "#e59c12", soft=2)
    f.card((-3, 3, 13), (3, 8.6, 18.4), yellow, SIDES, mirror=False, turn=-24)  # its tail points up
    f.card((-1.8, 7.6, 15.4), (1.8, 10, 19.4), light, SIDES, mirror=False, turn=-24)
    f.card((8.4, -7.4, -2), (10.6, .4, 8), deep, SIDES, turn=-10)  # its wings
    f.card((8.6, -5.4, 7), (10.4, 1.4, 11.4), "#ffcf26", SIDES, turn=-10)
    f.mark(-5.4, -1.4, -4, 2.6, light, -10, 2.1)
    f.hull([(-14, 4, 13, 5), (-13, 2, 15, 7), (-10, 1, 17, 8), (-4, 1, 17, 8), (0, 3, 15, 6)], 2,
           [(11, light), (3, yellow), (0, deep)], light, deep, f.tail, soft=2)
    f.card((-4.6, 6, -20.4), (4.6, 8.2, -13), beak, SIDES, True, False)
    f.card((-3.6, 8, -17.4), (3.6, 9.4, -13), "#ffa03c", SIDES, True, False)
    f.card((-3.8, 4, -18.6), (3.8, 6.1, -13), "#e0641a", SIDES, True, False)
    f.eye(8, -12.2, 4.6, "#ffffff", x=8, tail=True, pupil="#1a1c2c")
    f.card((7.9, 5, -11), (8.3, 6.6, -8.4), "#ff9a6a", ("east",), True)
    f.card((2, 16.9, -8.6), (5, 17.2, -4), SHINE, ("up", "east", "west", "north", "south"), True, False)  # it is so new that it shines
    return f


FISH = {"paszcza": paszcza, "plezjozaur": plezjozaur, "trylobit": trylobit, "ichtiozaur": ichtiozaur, "amonit": amonit, "kaczka": kaczka}
