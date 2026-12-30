"""Jak złowić Lewiatana: the rods in the hand (Java: lowisko/Tackle.java).

A rod is sculpted straight, with its grip at the left end and its tip at the right one, out of slats (lowisko_rods_kit.py, which
also says what a player sees of it). Then the whole model is turned by 45 degrees, so that it lies along the same slanted line as
the rod of the game: the client draws the fishing line from where the tip of that rod is. All rods share one picture of 16 by 16
colours, all of them solid: the squares of the double of a player (lowisko_twin.py) are painted with its white.

Every rod has two models: at rest the line hangs from the tip with a float, while it is cast only the tip is left. A rod is in the
hand of every player, so it has no more than MOST faces. What floats on the water then is the same float, splawik_<rod> (Bob.java); the
picture of the game's own float is empty (EMPTY). Under the float hangs the bait (lowisko_lures.py), here and there.

Run it alone (python3 resourcepack/lowisko_rods.py), then lowisko_twin.py (the rod that bends in a fight) and lowisko_map.py (the
rods in the windows).
"""
import itertools
import math
import os
import sys

import lowisko_smooth as smooth
from lowisko_rods_kit import CORK, DARK, GOLD, LINE, STEEL, WHITE, Rod, add, mix, tones

FOLDER = "lowisko"
CUBE = .5
# The middle of the grip's end in the model, in pixels; from here it goes up to the right.
START = (1.6, 1.6)
MOST = 360
# As big as the picture of the float in the game.
EMPTY = (8, 8)
# How big a bait is beside its float; it is sculpted as big as in the window.
BAIT = .72
# The places in the hands are those of the rod of the game. Only in the own hand it lies a little lower and more to the middle: the
# client draws the line from there, and it would begin in the air beside the tip.
HANDS = {f"firstperson_{hand}hand": {"rotation": [0, turn, 25], "translation": [-.4, .8, .8], "scale": [.68] * 3} for hand, turn in (("right", 90), ("left", -90))}


def turned_to(slat, move):
    from lowisko_rods_kit import turned

    return turned(slat, smooth.matrix((0, 0, 0)), (0, 0, 0), move)


def leaf(r, a, b, wide, tone, rib=None):
    """A flat leaf with a point; it looks up and a little to the eyes of the player."""
    tone = (tone[0], tone[1], tone[1])
    r.strip(a, b, wide, .16, tone, (-.2, 1, -.5), True, rims=False)
    if rib:
        r.strip(a, mix(a, b, 1.1), wide * .2, .26, rib, (-.2, 1, -.5), rims=False)


def patyk():
    r = Rod()
    bark, old = tones("#7d5832"), tones("#69472a")
    spots = [(0, 0, 0), (7, .35, .15), (14, -.35, -.25), (20, .5, .25), (26, -.2, -.3), (32, .3, .2), (39, 0, 0)]
    r.tube(spots, [1.3, 1.2, 1.08, .9, .76, .56, .36], [bark, old, bark, old, bark, old], 6, "b")
    r.tube([-.05, .3], [1.32] * 2, tones("#dcb988"), 6, "a", over=0)
    # A rag around the grip and the line, which is wound around the wood.
    for i in range(4):
        a = 2 + i * 1.35
        r.tube([(a, .1, .05), (a + 1.4, .17, .08)], [1.62 - i % 2 * .12] * 2, tones("#d2be94") if i % 2 else tones("#b5523f"), 6, ("ab", "b" if i == 3 else "")[i % 2], over=0)
    r.tube([(10.4, .1, 0), (11.2, 0, 0), (12.8, -.15, 0), (13.6, -.3, 0)], [1.25, 1.62, 1.62, 1.2], WHITE, 6)
    r.thread([(12.6, -1.6), (20, -.6), (26, -1.05), (32, -.35), (37.2, -.42)])
    r.tube([36.6, 37.7], [.58] * 2, WHITE, 6, "a", over=0)
    # Stubs of branches with the last leaves.
    leafy, young, rib = tones("#5ea63a"), tones("#86c94c"), tones("#b9e07a")
    for a, b, c, n in (((9, .8, .3), (10.6, 2.4, 1), None, 0), ((17, .6, -.3), (18.6, 2.2, -1.5), (20.2, 2.9, -2), 2), ((23.4, .5, .3), (25, 2, 1.4), (26.6, 2.6, 2), 3),
                       ((29, .4, -.2), (30.2, 1.3, -1.1), (31, 1.6, -1.6), 1)):
        with r.group(at=a[0]):
            r.tube([a, b] + ([c] if c else []), [.5, .36, .2][: 3 if c else 2], old, 4, "" if c else "b")
            side = 1 if c and c[2] > 0 else -1
            for k in range(n):
                root = b if k == 2 else c
                leaf(r, root, add(root, ((2.1, .7, side * .5), (.8, .8, side * 2.1), (-.3, 1.4, -side * 1.7))[k]), 1.75 - k * .1, leafy if k % 2 else young, rib)
    r.float(tones("#a8713c"), tones("#d8a868"), "ball", bark)
    return r


def bambusowa():
    r = Rod()
    r.blank([tones("#d0cd5c"), tones("#b7c24c")], (1.08, .95, .8, .62, .38))
    r.grip(None, tones("#8a5f30"), tones("#8a5f30"), tones("#a9b545"), tones("#c99a55"), [tones("#dcb878"), tones("#bd9150")] * 3 + [tones("#dcb878")], 1.45)
    for x, w in ((17, 1.02), (20, .95), (23, .88), (26, .8), (29, .72), (32, .63), (35.3, .5)):
        r.tube([x - .28, x + .28], [w + .2] * 2, tones("#8a9c38"), 6, "ab" if x < 30 else "", over=0)
    leaves, young, rib = tones("#4b9d3b"), tones("#74c24b"), tones("#b4e27c")
    for x, y, side, n in ((17.2, .9, 1, 2), (23.2, .8, -1, 3), (29.2, .6, 1, 3)):
        with r.group(at=x + .5):
            root = (x, y - .1, side * .3)
            for k in range(n):
                leaf(r, root, add(root, ((3.4, .8, side * 1.8), (.7, 1.2, side * 3.), (2.9, 1.2, -side * 1.7))[k], 1 - x / 110), 1.35, young if k == 1 else leaves, rib)
    r.reel(tones("#c08444"), tones("#8a5628"), tones("#8a5f30"), tones("#dcb878"), 2.4, tones("#8a5628"))
    r.thread([(12.4, -2.4), (14, -1.5), (20, -1.35), (26, -1.2), (32, -1.0), (38.4, -.3)])
    r.tube([38, 39], [.55] * 2, tones("#8a5f30"), 6, "b", over=0)
    r.float(tones("#e8452e"), WHITE, "ball", tones("#8a5f30"))
    return r


def portowa():
    r = Rod()
    navy, white, red = tones("#2c62b4"), WHITE, tones("#e0402c")
    r.blank([navy, white], bands=2)
    r.grip(CORK, navy, red, DARK, CORK)
    r.rings(GOLD)
    r.reel(white, tones("#2c62b4"), DARK, red, 2.6, red)
    # A life belt, tied to the rod with a rope.
    with r.group(28, about=(20, .8, 0), at=23):
        r.hoop((23, 4.1, 0), 2.7, 1.7, 1.3, [red, white], 8, 22.5)
    r.tube([22.5, 23.5], [1.05] * 2, tones("#d9c08a"), 6, "ab", over=0)
    # A little flag of the port.
    with r.group(22, about=(30, .5, 0), at=30):
        r.bar((30.6, .4, 0), (30.6, 4.6, 0), .34, .34, DARK, ends="b")
        for i, c in enumerate((white, navy, white)):
            r.slat((28., 4.2 - i * .66 - .66, -.09), (30.5, 4.2 - i * .66, .09), red if i == 1 else c, sides=("north", "south", "west") + (("up",) if i == 0 else ("down",) if i == 2 else ()))
    r.float(white, red, "ball")
    return r


def latarnika():
    r = Rod()
    red, white, iron, lamp = tones("#dc3a2b"), tones("#f6f1e6"), tones("#34424f"), ("#fff6c0*15", "#ffe27a*15", "#ffc93c*15")
    r.blank([white, red], bands=2)
    r.grip(iron, GOLD, GOLD, iron, iron)
    r.reel(GOLD, tones("#c98f22"), iron, red, 2.6, iron)
    r.rings(iron, (.86, .7, .54), (26.3, 32))
    # The rod runs through a lighthouse: the tower in its stripes, the gallery, the lamp and the roof.
    r.tube([14.5, 16.4, 18.3, 20.2], [2.8, 2.55, 2.3, 2.1], [white, red, white], 8, "a")
    with r.group(at=22):
        r.tube([19.9, 20.6], [3.2, 3.2], iron, 8, "ab", over=0)
        r.tube([20.6, 23.2], [2.05, 2.05], lamp, 8, over=0)
        for k in range(4):
            a = math.radians(45 + 90 * k)
            r.bar((20.6, 2.2 * math.cos(a), 2.2 * math.sin(a)), (23.2, 2.2 * math.cos(a), 2.2 * math.sin(a)), .4, .4, iron)
        r.tube([20.6, 21.2], [2.55, 2.55], GOLD, 8, "b", over=0)
        r.tube([23., 23.6], [3., 3.], iron, 8, "a", over=0)
        r.tube([23.6, 24.6, 25.7], [2.85, 2.1, 1.2], red, 8)
        r.tube([25.5, 26.4], [1.35, 1.35], GOLD, 6, "ab", over=0)
    r.float(lamp, red, "ball", iron)
    return r


def szczesciarza():
    r = Rod()
    green, fresh, light, deep = tones("#2f9340"), tones("#4cc552"), tones("#b4f07f"), tones("#1f6b34")
    r.blank([green, green, GOLD, green], bands=2)
    r.grip(deep, GOLD, GOLD, deep, deep)
    r.reel(GOLD, tones("#c98f22"), deep, fresh, 2.6, tones("#c98f22"))
    r.rings(GOLD)
    # A clover with four leaves: every leaf is a heart, with its point in the middle.
    with r.group(32, about=(22, .7, 0), at=23, size=1.25):
        r.tube([(20.9, .4, 0), (22., 2.6, 0), (23, 5.4, 0)], [.45, .4, .34], deep, 4)
        for k in range(4):
            tone = fresh if k % 2 else tones("#3bb04a")
            with r.group(turn=(0, 0, 90 * k + 45), about=(23, 5.5, 0)):
                with r.group(-12, about=(23, 5.5, 0)):
                    # A square on its corner, with a round end on each of its two upper sides.
                    t, q = .5 + k % 2 * .05, 1.95
                    with r.group(turn=(0, 0, 45), about=(23, 5.5, 0)):
                        r.slat((23.25, 5.75, -t / 2), (23.25 + q, 5.75 + q, t / 2), tone, sides=("north", "south"))
                        for at in ((23.25 + q, 5.75 + q * .52, 0), (23.25 + q * .52, 5.75 + q, 0)):
                            r.disc(at, q * .47, t / 2 - .06 - (at[1] > 7) * .02, tone, 6, rims=False)
                    r.slat((23 - .17, 6., -t / 2 - .12), (23 + .17, 8.3, t / 2 + .12), light, sides=("north", "south"))
        r.corner((23, 5.5, 0), 1.35, GOLD, (0, 0, 1))
    # Two small ones further on.
    for x in (29.3, 34.6):
        with r.group(at=x):
            for k in range(3):
                a = math.radians(20 + 120 * k)
                leaf(r, (x, .6, 0), (x + 1.3 * math.cos(a), 1.2, 1.3 * math.sin(a)), 1.25, light if k == 0 else fresh)
    r.float(GOLD, fresh, "ball", deep)
    return r


def koralowa():
    r = Rod()
    pink, rose, pale, sea = tones("#ff6f9c"), tones("#e64c7c"), tones("#ffb3c8"), tones("#2fc0bb")
    glow = ("#fff6c8*13", "#ffe08a*13", "#ffc070*13")
    r.blank([rose, pink], (1.05, .9, .74, .56, .3), bands=1)
    r.grip(tones("#f1dfc0"), rose, sea, rose, tones("#f1dfc0"))
    r.reel(sea, tones("#23888f"), tones("#f1dfc0"), pink, 2.6, tones("#f1dfc0"))
    r.rings(sea)
    # Branches that fork, on both sides; their tips shine.
    for x, y, z, size, first, second in ((17., 3.8, -2.6, .66, 1, 1), (22.6, 4.9, 1.3, .7, 1, 1), (27.9, 3.4, -1.8, .54, 1, 1), (34, 2.3, .9, .4, 0, 1)):
        with r.group(at=x):
            root, top = (x, .3, z * .1), (x + 2, y, z)
            knee = add(mix(root, top, .5), (-.5, .3, 0))
            tone = pink if x % 3 < 1.5 else rose
            r.tube([root, knee, top], [size * 1.15, size, size * .8], tone, 6 if size > .6 else 4)
            tips = [(top, size)]
            if first:
                end = add(knee, (-1.9, y * .42, z * .5))
                r.tube([knee, end], [size * .75, size * .6], tone, 4)
                tips.append((end, size * .8))
            if second:
                end = add(mix(knee, top, .55), (2.2, y * .16, -z * .45))
                r.tube([mix(knee, top, .55), end], [size * .7, size * .5], tone, 4, "b" if x < 34 else "")
                tips.append((end, size * .75))
            for i, (p, w) in enumerate(tips[:2] if x < 34 else tips):
                r.corner(p, w * 1.7, glow if i < 2 else pale)
    # A starfish that holds on to it.
    star = tones("#ffb43c")
    with r.group(turn=(-14, 0, 0), at=30.4):
        for k in range(5):
            a = math.radians(90 + 72 * k)
            r.strip((30.4, .82, 0), (30.4 + 1.5 * math.cos(a), .72, 1.5 * math.sin(a)), .85 - k * .01, .5 - k * .03, star, (0, 1, 0), True, rims=False)
    r.float(pale, sea, "ball", rose)
    return r


def podwojna():
    r = Rod()
    violet, pink, blue = tones("#6b45c9"), tones("#ff5fa6"), tones("#45b9ff")
    r.tube([14, 17.2], [1.05, .98], violet, 6)
    r.grip(tones("#4a3190"), GOLD, GOLD, violet, tones("#4a3190"))
    # It splits into two: the left half ends where every rod does.
    r.tube([16.9, 17.6, 19.4, 20.1], [1.2, 1.75, 1.75, 1.2], GOLD, 8, "ab", over=0)
    left = [(19.4, -.1, -.7), (26, -.5, -2.), (32, -.2, -1.4), (39, 0, 0)]
    right = [(19.4, .6, .7), (26, 2., 2.4), (32, 3.4, 3.), (38, 4.2, 2.8)]
    r.tube(left, [.75, .66, .52, .3], pink, 6, "b", over=.08)
    # The right one is far from the middle: where it bends its parts reach further into each other, or it would tear.
    width = [.75, .66, .52, .3]
    for i, (a, b) in enumerate(zip(right, right[1:])):
        way = smooth.one(smooth.less(b, a))
        r.tube([add(a, way, -.9 if i else 0), add(b, way, .9 if i < 2 else 0)], width[i:i + 2], blue, 6, "b" if i == 2 else "", over=0)
    for line in (left, right):
        for i, w in ((1, .66), (2, .52)):
            way = smooth.one(smooth.less(line[i + 1], line[i]))
            r.tube([add(line[i], way, -.5), add(line[i], way, 1.)], [w + .24] * 2, GOLD, 6, "a", over=0)
        way = smooth.one(smooth.less(line[3], line[2]))
        r.tube([add(line[3], way, -1), line[3]], [.52] * 2, GOLD, 6, "ab", over=0)
        for i in (0, 1, 2):
            a, b = (add(line[k], (0, -1. + k * .2, 0)) for k in (i, i + 1))
            r.bar(a, b, .16, .16, LINE, only=lambda out: abs(out[2]) > .5)
    r.thread([(12.4, -2.7), (14, -1.7), (19.6, -1.1)])
    r.reel(pink, blue, GOLD, blue, 2.6, GOLD)
    # The other half has a float of its own.
    r.float(pink, WHITE, "ball", GOLD)
    first = r.bobs
    r.float(blue, WHITE, "ball", GOLD)
    r.bobs, r.second = first, [turned_to(s, OTHER) for s in r.bobs]
    return r


# Where the second tip of the double rod is, seen from the first one, in the upright picture.
OTHER = (-3.4, 2.5, 2.8)


def perlowa():
    r = Rod()
    cream, rose, lilac = tones("#fbeef3"), tones("#f59fc4"), tones("#a577bd")
    pearl = ("#ffffff*8", "#f3ecff*8", "#cbbfee*8")
    r.blank([cream, tones("#f7cfe0")], bands=1)
    r.grip(lilac, GOLD, GOLD, lilac, lilac)
    r.reel(cream, rose, GOLD, cream, 2.6, rose)
    r.rings(GOLD)
    # An open shell: two fans of ribs, and the pearl lies in it.
    with r.group(12, about=(22.6, .7, 0), at=22.6, size=1.24):
        for lean, size, ribs in ((34, 2.9, (-62, -31, 0, 31, 62)), (-78, 2.4, (-50, 0, 50))):
            with r.group(lean, about=(22.6, 1.1, 1.5)):
                r.disc((22.6, 1.1 + size, 1.5), size, .2, rose, rims=True)
                for k, side in enumerate(ribs):
                    a = math.radians(90 + side)
                    long = 2 * size * math.sin(a) + .35
                    r.strip((22.6, 1.1, 1.5), (22.6 + long * math.cos(a), 1.1 + long * math.sin(a), 1.5), size * .3, .74 + k % 2 * .05, cream, ends="b", rims=size > 2.5)
        r.ball((22.6, 3.9, .3), 2., pearl, (20, 20, 0))
        r.slat((21.9, 5., -1.4), (22.6, 5.6, -1.), "#ffffff*15", (45, 0, 0), ("up", "north"))
        r.bar((21.2, 1., 1.5), (24, 1., 1.5), 1., 1., GOLD, ends="ab")
    # Small pearls on the rod.
    for x, w in ((16., .5), (17.2, .62), (18.5, .74), (29, .6), (30.4, .5), (35, .42)):
        r.corner((x, (.9 if x < 20 else .62 if x < 32 else .42) + w * .5, 0), w * 1.7, pearl)
    r.float(pearl, rose, "ball", GOLD)
    return r


def lodowa():
    r = Rod()
    ice, deep, frost = tones("#7fd8fb"), tones("#3b93dc"), tones("#e9f8ff")
    glow = ("#b5eeff*12", "#93e4ff*12", "#62c4f5*12")
    r.blank([ice, tones("#a9e6fd")], (1., .88, .72, .55, .3))
    r.grip(deep, frost, STEEL, deep, frost)
    r.reel(deep, tones("#2a6cb5"), frost, deep, 2.6, frost)
    r.rings(frost)
    # A crown of crystals; the biggest has a light in it.
    with r.group(24, about=(21, .5, 0), at=22.5):
        for b, size, t in (((23.6, 9.6, 0), 2.1, 0), ((19.4, 7.2, -.9), 1.6, 1), ((27.6, 7., .9), 1.6, 1), ((16.9, 4.2, .8), 1.25, 2), ((30., 4.2, -.9), 1.25, 2), ((22., 5.4, -2.7), 1.3, 1), ((25.4, 5., 2.4), 1.3, 1)):
            r.shard((22.6 + (b[0] - 22.6) * .3, .3, b[2] * .5), b, size, (glow, deep, ice)[t], (("#ffffff*12",) * 3, ice, frost)[t], (.12 * (b[0] - 23), 0, 1))
    for x, z, y, w in ((15.9, -1.4, 2., .9), (31.8, -1.3, 2., .8), (35., .8, 1.7, .66)):
        with r.group(at=x):
            r.shard((x, 0, z * .2), (x + 1.1, y + .7, z * 1.3), w, ice, frost, (0, .3, 1))
    # Icicles hang from it.
    for x, long, w in ((16.6, 2.6, .44), (18.2, 3.6, .54), (23.6, 3., .5), (29, 2.4, .42), (34.3, 1.6, .34)):
        r.spike((x, -.4, 0), (x - .2, -.6 - long, 0), w, frost if x in (18.2, 29) else ice, 4)
    r.float(glow, deep, "gem", frost)
    return r


def wielorybnika():
    r = Rod()
    wood, dark, rope, old = tones("#8f5f35"), tones("#5a3a22"), tones("#e4c88c"), tones("#c4a263")
    iron = tones("#5c6a76")
    r.tube([14, 20, 26, 30], [1.2, 1.12, 1.02, .95], [wood, tones("#7f522c"), wood], 6)
    r.grip(tones("#6e3f26"), iron, iron, wood, wood, [tones("#7a4629"), tones("#64381f")] * 2 + [tones("#7a4629")])
    # The harpoon: a socket, a shaft of steel and a broad blade with two barbs. Its point is the tip.
    r.tube([28.4, 29.2, 31, 32.2], [1.15, 1.45, 1.25, .75], iron, 8, "a", over=0)
    r.tube([32, 36], [.6, .55], STEEL, 6, over=.1)
    steel = ("#d6dee5", "#ccd5dd", "#ccd5dd")
    with r.group(turn=(40, 0, 0), at=35):
        r.strip((34.4, 0, 0), (35.7, 0, 0), 3.4, .5, steel)
        r.strip((35.6, 0, 0), (37.4, 0, 0), 1.9, .46, steel)
        for s in (-1, 1):
            r.strip((38.2, s * .4, 0), (33.6, s * 2.3, 0), 1.05, .62 + s * .03, ("#ffffff", "#f2f6f9", "#e2e9ee") if s > 0 else ("#e6ecf0", "#d6dfe6", "#cbd5dd"), tip=True)
    # A rope wound around it, a coil that hangs from it, and the end that runs to the head.
    for i in range(6):
        r.tube([15 + i * .82, 15.8 + i * .82], [1.62 - i % 2 * .14] * 2, rope if i % 2 else old, 6, ("ab", "b" if i == 5 else "")[i % 2], over=0)
    with r.group(24, about=(23, 0, 0), at=23):
        for i, (rad, x, t) in enumerate(((3., 23.4, rope), (2.6, 22.8, old))):
            r.hoop((x, 3.1 - i * .3, (i - .5) * .9), rad, .8, .8, t, 8, i * 22)
        r.tube([(22.3, 0, 0), (24.1, 0, 0)], [1.42] * 2, dark, 6, "ab", over=0)
    line = [(20, .9, -.9), (24, 1.1, -1.4), (28.8, 1.1, -1.1), (32.8, .5, -.5)]
    for a, b in zip(line, line[1:]):
        r.bar(a, b, .42, .42, rope, 45, over=.1, only=lambda out: out[1] > -.3)
    r.reel(wood, dark, iron, dark, 2.9, iron, "#dcbd80")
    r.float(iron, tones("#d9482c"), "slim", STEEL, 6.4)
    return r


def magnetyczna():
    r = Rod()
    red, dark, copper = tones("#e5392f"), tones("#39444f"), tones("#d9813c")
    spark = ("#ffffff*15", "#9ff0ff*15", "#4fc6ff*15")
    r.blank([dark, tones("#55626e")], bands=1)
    r.grip(dark, red, red, dark, dark)
    r.reel(red, tones("#a32020"), STEEL, dark, 2.6, STEEL)
    r.rings(STEEL)
    # A coil of copper at its foot, the horseshoe with its poles to the front, and the sparks between them.
    for i in range(5):
        r.tube([15.2 + i * .85, 16.05 + i * .85], [1.5 - i % 2 * .16] * 2, copper if i % 2 == 0 else tones("#a85a26"), 6, ("ab", "")[i % 2], over=0)
    with r.group(30, about=(23, .8, 0), at=24):
        c, rad = (23.4, 5., 0), 3.1
        spots = [(27.4, 5 + rad, 0)] + [(c[0] + rad * math.cos(a), c[1] + rad * math.sin(a), 0) for a in (math.radians(90 + 36 * k) for k in range(6))] + [(27.4, 5 - rad, 0)]
        r.tube(spots, [1.12] * 8, red, 6, over=.12)
        for s in (-1, 1):
            r.tube([(27.3, 5 + s * rad, 0), (29.4, 5 + s * rad, 0)], [1.2] * 2, STEEL, 6, "b", over=0)
        zig = [(29.7, 7.2, 0), (30.6, 6.1, .3), (29.4, 5.3, -.2), (30.5, 4.4, .2), (29.7, 2.9, 0)]
        for i, (a, b) in enumerate(zip(zig, zig[1:])):
            r.bar(a, b, .42 + i % 2 * .04, .42 + i % 2 * .04, spark, over=.12)
        for x, y, w in ((32, 6.5, .75), (32.2, 3.6, .6)):
            r.corner((x, y, 0), w, spark)
    r.float(red, STEEL, "ball", dark)
    return r


def rock(r, at, size, tone, turn, squash=1.):
    """A lump with six sides, not one like the other."""
    r.slat(add(at, (-size, -size * .8 * squash, -size * .85)), add(at, (size, size * .8 * squash, size * .85)), tone, turn)


def flame(r, a, b, c, wide, outer, inner, normal=(0, -.3, 1)):
    """A tongue of fire: broad to b, then thinner to its point c, with a brighter one inside."""
    r.strip(a, b, wide, .5, outer, normal, True)
    r.strip(mix(a, b, .75), c, wide * .62, .44, outer, normal, True)
    r.strip(mix(a, b, .1), mix(b, c, .3), wide * .5, .66, inner, normal, True, rims=False)


def magmowa():
    r = Rod()
    stone, coal = tones("#4a3a3d"), tones("#352a30")
    hot, fire, white = ("#ffb347*15", "#ff8a1e*15", "#f2600f*15"), ("#ffc93c*15", "#ffa726*15", "#ff861a*15"), ("#ffe27a*15", "#ffcf4d*15", "#ffb733*15")
    deep = ("#ff8a30*15", "#f0601a*15", "#d8440f*15")
    # The heart glows and the rock around it has burst.
    r.blank([hot], (.84, .74, .6, .46, .26), n=(4, 4, 4, 4))
    for i, (a, b, w) in enumerate(((14, 15.8, 1.2), (16.3, 17.7, 1.16), (18.2, 19.7, 1.1), (20.3, 22, 1.04), (22.5, 25.8, .96), (26.3, 28.7, .86), (29.2, 31.7, .76),
                                   (32.3, 35.2, .6), (35.7, 39, .48))):
        r.tube([a, b], [w, w], coal if i % 2 else stone, 6, "ab", roll=i * 17 % 60, over=0)
    r.grip(coal, hot, hot, coal, coal)
    r.reel(coal, tones("#ff8a1e"), stone, fire, 2.6, hot, "#ffb347")
    r.thread([(12.4, -2.7), (14, -1.6), (20, -1.5), (26, -1.2), (32, -.9), (38.6, -.4)], "#ffb347")
    # A piece of the volcano rides on it: lumps of rock around a fire.
    with r.group(22, about=(22, .7, 0), at=22.8, size=1.18):
        for i, (x, y, z, s) in enumerate(((20.4, 1.7, .3, 1.35), (24.8, 1.6, -.2, 1.35), (22.4, 1.2, -1.7, 1.2), (22.9, 1.2, 1.7, 1.2))):
            rock(r, (x, y, z), s, coal if i % 2 else stone, (20 + i * 47, 30 + i * 61, 15 + i * 33))
        flame(r, (22.7, 2., .1), (22.9, 6., .3), (22.2, 8.9, .5), 2.6, hot, white)
        flame(r, (21.4, 2., -.5), (20.3, 4.6, -.5), (20.6, 6.9, -.4), 1.9, deep, fire)
        flame(r, (24.2, 2., .6), (25.5, 4.8, .7), (25.2, 7.2, .8), 1.9, deep, fire)
        flame(r, (22.3, 2., -1.2), (22.2, 3.9, -1.4), (22.9, 5.5, -1.4), 1.5, fire, white, (0, .4, 1))
        for x, y, z, s in ((27.4, 7.8, -.3, .75),):
            r.corner((x, y, z), s, fire)
    r.float(fire, coal, "ball", stone)
    return r


def obsydianowa():
    r = Rod()
    black, violet, edge = tones("#30244a", .25), tones("#5d3fae"), tones("#8d6be0")
    glow = ("#f0dcff*15", "#c39aff*15", "#9560f0*15")
    r.blank([black, violet], (1., .88, .72, .55, .3))
    r.grip(tones("#352555"), glow, violet, black, black)
    r.reel(black, violet, violet, glow, 2.6, glow, "#b98aff")
    r.rings(violet, line="#d9c4ff")
    # Behind the guard of a sword grows a blade of black glass, broken out of one stone; light runs through its cracks.
    r.tube([14.5, 15.3], [1.5, 1.5], violet, 6, "ab", over=0)
    for s in (-1, 1):
        r.strip((14.9, .2, s * .8), (15.2, 1., s * 3.2), 1., .6, violet, (1, 0, 0), True)
    for i, (x, y, w) in enumerate(((16.8, 3.6, 1.7), (19., 5., 1.8), (21.4, 5.9, 1.9), (24., 5.4, 1.75), (26.5, 4.6, 1.6), (29.1, 3.6, 1.35), (31.8, 2.7, 1.1), (34.4, 1.8, .85))):
        s = 1 if i % 2 else -1
        with r.group(at=x):
            a, b = (x, .2, s * .15), (x + y * .55, .2 + y * .84, s * y * .3)
            r.strip(a, b, w, .62, black if i % 2 else violet, (0, -s * .3, 1), True, edge=violet if i % 2 else edge)
            r.strip(add(a, (.1, .5, 0)), mix(a, b, .97), w * .16, .81, glow, (0, -s * .3, 1), rims=False)
            if i < 6:
                a, b = (x + .8, .1, -s * .3), (x + .8 + y * .42, .1 + y * .5, -s * y * .5)
                r.strip(a, b, w * .8, .5, violet if i % 2 else black, (0, s * .6, 1), True, edge=edge if i % 2 else violet)
    r.float(glow, black, "gem", violet)
    return r


def burzowa():
    r = Rod()
    cloud, grey, navy = ("#ffffff", "#dde5f1", "#8796b8"), ("#d3dcea", "#a3b0cb", "#5f6e95"), tones("#3c4f86")
    bolt = ("#fffbd0*15", "#ffe64a*15", "#ffc01e*15")
    r.blank([navy, tones("#566ba6")], bands=1)
    r.grip(tones("#2b3560"), bolt, GOLD, navy, tones("#2b3560"))
    r.reel(tones("#8d9bb8"), navy, GOLD, bolt, 2.6, bolt)
    r.rings(GOLD)
    # A thundercloud around the rod.
    with r.group(20, about=(22, .7, 0), at=22, size=1.2):
        for x, y, z, s, t in ((21.9, 4., 0, 2.6, cloud), (18.7, 2.6, .4, 1.8, grey), (25.1, 3., -.3, 1.95, cloud), (22.3, 1.8, -1.5, 1.5, grey)):
            r.ball((x, y, z), s, t, (0, x * 40 % 60 - 30, 0))
    # Bolts: one jumps down from it, one runs along the rod to its tip.
    down = [(22.6, -.4, 0), (21.2, -2.8, 0), (22.8, -3.1, 0), (21.2, -6., 0)]
    with r.group(at=22):
        for i, (a, b) in enumerate(zip(down, down[1:])):
            r.bar(a, b, (1.2, .95, .8)[i], .5 + i % 2 * .06, bolt, over=.16, ends="b" if i == 2 else "")
    for zig in ([(26.3, .9, -.7), (28.2, 1.6, .8), (29.4, .9, -1.), (31.6, 1.4, .7)], [(32.2, .8, .6), (34, 1.1, -.8), (35.2, .6, .6), (37.4, .7, -.3)]):
        for i, (a, b) in enumerate(zip(zig, zig[1:])):
            r.bar(a, b, .5 + i % 2 * .05, .5 + i % 2 * .05, bolt, over=.16)
    r.float(cloud, bolt, "ball", GOLD)
    return r


def widmowa():
    r = Rod()
    bone, old, night = tones("#eceedd"), tones("#bcc2a8"), tones("#24474a")
    soul, light, deep = ("#b8fff0*15", "#5cf0d0*15", "#2fc4ac*15"), ("#ffffff*15", "#d8fff6*15", "#9ff5e2*15"), ("#4fd8bf*12", "#2fb39f*12", "#1f8a80*12")
    r.blank([old], (.9, .78, .64, .48, .28))
    for x, w in ((14.6, 1.), (17, .95), (20, .86), (23, .78), (26, .7), (29, .62), (32, .52), (35.4, .4)):  # the ends of the bones
        r.tube([x - .4, x + .4], [w + .24] * 2, bone, 6, "ab" if x < 30 else "", over=0)
    r.grip(night, bone, soul, night, night)
    r.reel(night, deep, bone, soul, 2.6, soul, "#8ff5e0")
    r.thread([(12.4, -2.7), (14, -1.8), (20, -1.5), (26, -1.3), (32, -1.1), (38.6, -.4)], "#8ff5e0")
    r.tube([38, 39], [.5] * 2, bone, 6, "b", over=0)
    # A skull that looks up at whoever holds the rod; the fire of its ghost blows to the tip.
    with r.group(turn=(-10, 0, 0), about=(23, .7, 0), at=23.6, size=1.25):
        r.tube([(23.6, 1., 0), (23.6, 2., 0), (23.6, 3.6, 0), (23.6, 4.2, 0)], [1.9, 2.45, 2.35, 1.7], [old, bone, bone], 8, "b")
        r.slat((20.3, 1.2, -1.35), (22.4, 3.9, 1.35), bone)                                     # the jaw
        for k in range(3):
            r.slat((20.4, 3.88, -.95 + k * .75), (21.5, 3.95, -.55 + k * .75), night, sides=("up",))
        for s in (-1, 1):
            with r.group(turn=(s * 24, 0, 0), about=(23.5, 4., s * 1.1)):                          # eyes with a light
                r.slat((22.8, 3.8, s * 1.1 - .72), (24.25, 4.42, s * 1.1 + .72), "#10282c", sides=("up", "south" if s > 0 else "north", "west"))
                r.slat((23.25, 4., s * 1.1 - .3), (23.85, 4.5, s * 1.1 + .3), soul, sides=("up", "south" if s > 0 else "north"))
        r.slat((22., 4., -.3), (22.6, 4.31, .3), "#10282c", (0, 45, 0), ("up",))
        # The same skull from the side, for the picture in the shop: an eye and teeth.
        r.slat((22.3, 2.2, 2.2), (24., 3.8, 2.5), "#10282c", sides=("south",))
        r.slat((22.8, 2.65, 2.3), (23.55, 3.4, 2.62), soul, sides=("south",))
        for k in range(3):
            r.slat((20.4, 1.45 + k * .75, 1.2), (21.5, 1.85 + k * .75, 1.42), night, sides=("south",))
        flame(r, (24.6, 3., 0), (27.6, 3.4, 0), (31., 4.4, 0), 2.6, soul, light, (0, 1, 0))
        for s in (-1, 1):
            flame(r, (24.4, 2., s * 1.6), (27., 2.2, s * 2.4), (30., 2.9, s * 2.), 1.9, deep, soul, (0, .75, s))
    for x, y, z, w in ((34.6, 2., -.7, .7),):
        with r.group(at=x):
            r.corner((x, y, z), w, soul)
    r.float(soul, bone, "drop", bone)
    return r


def syrenia():
    r = Rod()
    sea, teal, deep = tones("#35b5c0"), tones("#66dcd6"), tones("#1f7f96")
    song = ("#ffffff*12", "#d0fff4*12", "#8ff0e2*12")
    r.blank([sea, teal], bands=1)
    r.grip(None, deep, GOLD, deep, GOLD, [sea, teal, sea, teal, sea, teal, sea], 1.5)
    r.reel(GOLD, deep, GOLD, sea, 2.6, sea)
    r.rings(GOLD)
    # The fin of a siren behind the hand.
    with r.group(turn=(35, 0, 0)):
        for s in (-1, 1):
            r.strip((.4, s * .3, 0), (-3., s * 2.5, 0), 1.7, .5, teal, tip=True, edge=sea)
            r.strip((.3, s * .1, 0), (-2., s * .9, 0), 1.2, .6, sea, tip=True, edge=teal)
    # A harp: the pillar, the neck like a wave and strings that shine.
    with r.group(30, about=(23, .7, 0), at=23.4, size=1.18):
        r.tube([(18.8, .6, 0), (18.3, 3., 0), (17.7, 5.2, 0), (17.9, 7.3, 0), (19., 7.8, 0)], [.8, .62, .6, .7, .5], GOLD, 6, "b")
        r.tube([(18.3, 7.1, 0), (20.5, 7.4, 0), (22.4, 6.2, 0), (24.8, 5.5, 0), (27, 4., 0), (28.6, .7, 0)], [.6, .66, .6, .6, .66, .6], GOLD, 6)
        r.corner((18.3, 7.9, 0), 1.35, song)
        r.corner((24.8, 6.1, 0), 1.1, tones("#ff7aa8"))
        for x, y in ((19.9, 7.1), (21.4, 6.6), (22.9, 5.9), (24.4, 5.4), (25.9, 4.6), (27.2, 3.6)):
            r.bar((x, .6, 0), (x, y, 0), .24, .24, song, 45)
    r.float(song, sea, "drop", GOLD)
    return r


def trojzab():
    r = Rod()
    teal, deep, bright = tones("#1f8f94"), tones("#14606e"), ("#fff6d0", "#ffdf80", "#e0a83a")
    aqua = ("#b4fff2*15", "#58ecdf*15", "#25bcc0*15")
    r.tube([14, 20, 26, 28.4], [1.05, 1., .95, .92], [teal, deep, teal], 6)
    for x in (15, 18.4, 21.8):
        r.tube([x, x + .8], [1.28] * 2, GOLD, 6, "ab", over=0)
    r.grip(deep, GOLD, GOLD, teal, GOLD)
    r.corner((-.3, 0, 0), 1.6, aqua, (-1, 0, 0))
    r.reel(GOLD, teal, GOLD, aqua, 2.6, aqua)
    r.thread([(12.4, -2.7), (14, -1.7), (20, -1.6), (26, -1.5), (30, -1.2), (38.4, -.4)])
    # The head: a gem in a collar, waves of gold and three prongs with barbs. The middle one is the tip.
    r.tube([24.4, 25.2, 26.8, 27.6], [1.2, 1.75, 1.75, 1.2], GOLD, 8, "ab", over=0)
    with r.group(turn=(38, 0, 0), at=30):
        r.tube([27.4, 30, 32.2], [1.05, .8, .66], GOLD, 6)
        with r.group(at=35):  # its front bends with the tip
            r.tube([32, 36.4], [.62, .55], GOLD, 6)
        for s in (-1, 1):
            r.tube([(27.8, s * .5, 0), (27.9, s * 2.8, 0), (29.2, s * 4.7, 0), (31.6, s * 5., 0), (35.2, s * 4.4, 0)], [.95, .9, .82, .72, .58], GOLD, 6, over=.1)
            r.strip((28.8, s * 4.3, 0), (26.2, s * 5.7, 0), 1.05, .86, GOLD, tip=True)      # a wave that rolls back
        for y, x, w in ((0, 37.85, 2.5), (4.3, 36.6, 2.1), (-4.3, 36.6, 2.1)):  # the points
            lean = -y * .05
            with r.group(at=30 if y else 35):
                r.strip((x - 2.2, y - lean * 1.1, 0), (x, y + lean, 0), w * .62, .72, bright)
                r.strip((x - .4, y + lean * .8, 0), (x, y + lean, 0), w, .7, bright, tip=True)
        for z in (-1, 1):
            r.corner((29., 0, z * .7), 2.2, aqua, (0, 0, z))
    # Water that runs around the shaft.
    for i in range(6):
        a, b = (math.radians(200 + 62 * k) for k in (i, i + 1))
        p, q = (15.2 + i * 1.3, 1.7 * math.cos(a), 1.7 * math.sin(a)), (16.5 + i * 1.3, 1.7 * math.cos(b), 1.7 * math.sin(b))
        r.strip(p, q, .62, .3, aqua, (0, math.cos((a + b) / 2), math.sin((a + b) / 2)), tip=i == 5, rims=False)
    r.float(aqua, GOLD, "gem", GOLD, 7)
    return r


def tytana():
    r = Rod()
    bone, old = tones("#f4ead0"), tones("#d3c49c")
    ember, red = ("#fff0a0*15", "#ffb030*15", "#ff7a1a*15"), tones("#b13030")
    # The spine of a giant with a fire in its marrow: vertebrae, ribs that close around it and thorns.
    r.blank([ember], (.86, .76, .62, .48, .28), n=(6, 6, 4, 4))
    r.grip(None, bone, GOLD, tones("#7a2020"), bone, [red, tones("#8c2323"), red])
    r.corner((-.6, 0, 0), 2.3, bone, (-1, 0, 0))
    for i, (x, w) in enumerate(((14.3, 1.35), (17.1, 1.28), (20.2, 1.2), (23.2, 1.1), (26.3, .96), (29.6, .82), (32.9, .66))):
        long = 2. if i < 4 else 2.2
        r.tube([x, x + long], [w, w], bone if i % 2 == 0 else old, 6, "b" if i < 5 else "", over=0)
        if i > 3:
            r.strip((x + 1.1, w * .7, 0), (x + .2, w + 1.9 - i * .12, 0), 1.1 - i * .04, .5, bone, tip=True)
    # Ribs close around a heart that beats.
    for i, x in enumerate((15.6, 19.2, 22.8)):
        k = (1.05, 1.15, .9)[i]
        for s in (-1, 1):
            with r.group(at=x):
                p = [(x, .5, s * .7), (x + .3, 1.5 * k, s * 2.9 * k), (x + 1.2, 3.9 * k, s * 3.2 * k), (x + 2.9, 5.8 * k, s * 1.5 * k)]
                r.tube(p, [.62, .56, .48, .38], bone if i % 2 == 0 else tones("#e6d9b4"), 4, "b", over=.1)
    r.tube([38, 39], [.5] * 2, GOLD, 6, "ab", over=0)
    r.reel(old, red, GOLD, bone, 2.7, ember, "#ffcf70")
    r.thread([(12.4, -2.7), (14, -1.7), (20, -1.4), (26, -1.2), (32, -1.), (38.4, -.4)], "#ffcf70")
    with r.group(at=19.6):
        r.crystal((18.4, 2.3, 0), (22.4, 3., 0), 1.35, ember, ("#ffffff*15", "#fff0a0*15", "#ffb030*15"))
        r.corner((18.3, 2.3, 0), 1.6, ember, (-1, -.3, 0))
    r.float(bone, ember, "ball", GOLD)
    return r


def lewiatana():
    r = Rod()
    deep, scale, light, belly = tones("#14647a"), tones("#22a0a8"), tones("#5fe0c4"), tones("#d8f2cf")
    glow = ("#ffffff*15", "#b8fff0*15", "#5cf0d8*15")
    dark = tones("#2a3550")
    r.blank([dark], (.85, .75, .62, .5, .28))
    r.grip(dark, GOLD, GOLD, dark, dark)
    r.reel(GOLD, deep, GOLD, glow, 2.6, glow, "#8ff5e0")
    r.rings(GOLD, (.5,), (32,), "#8ff5e0")
    # A sea serpent winds around the rod; a crest stands on its back.
    steps, turns = 13, 2.
    spots, sizes = [], []
    for i in range(steps):
        t = i / (steps - 1)
        a = math.radians(-90 + 360 * turns * t)
        away = 1.8 + .6 * t
        spots.append((13.4 + 13.6 * t, away * math.cos(a), away * math.sin(a)))
        sizes.append(.45 + 1.3 * min(1, t * 1.6) ** .8)
    r.tube(spots, sizes, [scale, deep], 6, "a", over=.16)
    for i in range(4, steps - 1, 2):
        a, m, b = spots[i - 1], spots[i], spots[i + 1]
        out, way = smooth.one((0, m[1], m[2])), smooth.one(smooth.less(b, a))
        r.tube([add(m, out, sizes[i] * .7), add(add(m, out, sizes[i] + 1.3), way, -1.1)], [.5, .36], GOLD, 4, "b")
    # Its head looks along the line, the tip of the rod comes out of its jaws.
    with r.group(at=29.5, about=(29.4, .4, 0), size=1.36):
        with r.group(14, move=(28.6, 1.7, 0)):
            r.tube([(-2.6, .1, 0), (-1.2, .7, 0), (1., .75, 0), (2.2, .5, 0)], [1.6, 2.15, 2., 1.45], [deep, scale, scale], 6, "ab")
            r.slat((1.4, .0, -1.15), (5., 1.1, 1.15), scale, (0, 0, -5))                       # the upper jaw
            r.slat((4., .8, -.85), (4.8, 1.4, .85), light, (0, 0, -5), ("up", "north", "south", "east", "west"))
            r.slat((.6, -2.1, -1.), (4.3, -1.4, 1.), belly, (0, 0, -17))                       # the lower one
            for s in (-1, 1):
                for x, h in ((4.4, 1.2),):
                    r.bar((x, .1, s * .9), (x - .1, -h + .1, s * .9), .42, .36, WHITE, ends="b")
                with r.group(turn=(s * 42, 0, 0), about=(1.3, 1.9, s * 1.45)):                      # eyes that shine
                    r.slat((.6, 1.6, s * 1.45 - .75), (2.3, 2.4, s * 1.45 + .75), deep)
                    r.slat((.85, 1.7, s * 1.45 - .5), (2.05, 2.52, s * 1.45 + .5), glow, sides=("up",))
                    r.slat((1.3, 1.7, s * 1.45 - .5), (1.6, 2.6, s * 1.45 + .5), "#10131f", sides=("up",))
                r.tube([(-.2, 2., s * 1.), (-2.2, 3.5, s * 1.9), (-4.6, 3.8, s * 2.3)], [.6, .5, .36], GOLD, 4, "b")      # horns
                for y, z, x in ((.9, 3.6, -3.4),):                                                       # fins behind its cheeks
                    r.strip((-1., .7, s * 1.6), (x, y, s * z), 1.9, .24, light, (0, 1, s * .3), True, rims=False, edge=scale)
    r.float(glow, scale, "drop", GOLD)
    return r


def star(r, at, size, tone, normal=(0, .5, -1)):
    """A star with four points."""
    normal = smooth.one(normal)
    for k in range(2):  # two squares, one on its corner
        a = math.radians(45 * k)
        way = add(tuple(math.cos(a) * v for v in (1, 0, 0)), smooth.cross(normal, (1, 0, 0)), math.sin(a))
        r.strip(add(at, way, -size), add(at, way, size), size * 2, .4 + k * .08, tone, normal, ends="ab" if size > .7 else "", rims=size > .7)


def teczowa():
    r = Rod()
    bow = [tones(c, .22, .2) for c in ("#ff4d5e", "#ff9a3c", "#ffdd3c", "#4fd45c", "#3fa9ff", "#8a63f5")]
    lit = [tuple(c + "*13" for c in tones(c, .3, .1)) for c in ("#ff5566", "#ffa040", "#ffe04a", "#5cdc66", "#4fb4ff", "#9a75ff")]
    cloud, shine = ("#ffffff", "#f0f5fd", "#c3cfe8"), ("#ffe27a*15", "#ffcf4d*15", "#ffb733*15")
    r.blank(bow, bands=2)
    r.grip(WHITE, GOLD, GOLD, tones("#cfd8ea"), WHITE)
    r.reel(WHITE, bow[4], GOLD, shine, 2.6, bow[4])
    for k in range(2):  # its side shows the colours too
        r.disc((11.5, -4.1, 1.22 + k * .06), 2.2 - k * .5, .34, bow[(0, 2)[k]], ends=("south",), rims=False)
    r.rings(GOLD)
    # A rainbow from cloud to cloud.
    with r.group(30, about=(23, .8, 0), at=23):
        for k in range(6):
            r.hoop((23, 1.2, 0), 6.5 - k * .72, .74, 1.5 - k * .05, lit[k], 10, 18, ("north", "south") + (("up",) if k == 0 else ()), (-3, 2))
        for x, y, z, s in ((18.2, 1.4, 0, 1.75), (27.8, 1.4, 0, 1.75)):
            r.ball((x, y, z), s, cloud, (0, 20, 0))
    # Stars that shine before it.
    for x, y, z, w in ((33.6, 1.9, 0, .85), (30.4, 1.7, -1.5, .55)):
        with r.group(at=x):
            star(r, (x, y, z), w, shine)
    r.float(shine, bow[4], "gem", GOLD)
    return r


RODS = {"patyk": patyk, "bambusowa": bambusowa, "portowa": portowa, "latarnika": latarnika, "szczesciarza": szczesciarza,
        "koralowa": koralowa, "podwojna": podwojna, "perlowa": perlowa, "lodowa": lodowa, "wielorybnika": wielorybnika,
        "magnetyczna": magnetyczna, "magmowa": magmowa, "obsydianowa": obsydianowa, "burzowa": burzowa, "widmowa": widmowa,
        "syrenia": syrenia, "trojzab": trojzab, "tytana": tytana, "lewiatana": lewiatana, "teczowa": teczowa}


def written(palette, slats, k=CUBE, move=(8, 8, 8), spin=None, about=(0, 0, 0)):
    """The slats as boxes of a model file, turned as a whole by ``spin`` (rows of a matrix) before they are moved."""
    from lowisko_rods_kit import turned

    boxes = []
    for slat in slats:
        slat = turned(slat, spin, about) if spin else slat
        kinds = {}
        for side in slat.sides:  # one box has one light
            kinds.setdefault(slat.tone(side).partition("*")[2], []).append(side)
        for light, sides in kinds.items():
            box = smooth.element(slat, lambda colour: {"texture": "#p", "uv": palette.uv(colour)}, k, move)
            box["faces"] = {side: box["faces"][side] for side in sides}
            boxes.append(smooth.within(box) | ({"light_emission": int(light)} if light else {}))
    return boxes


def tied(rod):
    """Where the line ends in the model and the float begins."""
    along = 38.6 * CUBE * math.sqrt(.5)
    return START[0] + along, START[1] + along - rod.long * CUBE, 8


def hung(palette, rod):
    """The line and the float: they stand upright in the picture and are not turned with the rod."""
    x, low, _ = tied(rod)
    held = Rod()
    held.slat((-.13, 0, -.13), (.13, rod.long, .13), rod.line_colour, sides=("north", "south", "east", "west"))
    boxes = written(palette, held.slats + rod.bobs, CUBE, (x, low, 8))
    if hasattr(rod, "second"):
        held.slats[0] = turned_to(held.slats[0], OTHER)
        boxes += written(palette, held.slats + rod.second, CUBE, (x, low, 8))
    return boxes


def floats(rod):
    """What floats on the water: every float of a rod with how far it is away from the first one. They all lie equally deep."""
    second = [turned_to(slat, (0, -OTHER[1], 0)) for slat in getattr(rod, "second", [])]
    return [(rod.bobs, (0, 0, 0))] + ([(second, (OTHER[0], 0, OTHER[2]))] if second else [])


def baits(floats, tie, held):
    """The bait of the player below every float, as part of an item: how Tackle.java and Bob.java write its name into it.
    floats: like those of ``floats``; tie: where the first one is tied in the model; held: a rod is seen by its owner from behind."""
    from lowisko_lures import SMALL

    def deepest(slats):
        return min(slat.about[1] + smooth.dot(smooth.matrix(slat.turn)[1], smooth.less(corner, slat.about))
                   for slat in slats for corner in itertools.product(*zip(slat.low, slat.high)))

    parts = []
    for bobs, aside in floats:
        # Its line begins a little inside of the float.
        low = deepest(bobs) - aside[1] + .3
        place = add(tie, add(aside, (0, low, 0)), CUBE)
        # The game turns it and makes it smaller around the corner of the model, and it is tied in the middle.
        middle = (-.5 * BAIT, .5 * BAIT, -.5 * BAIT) if held else (.5 * BAIT,) * 3
        parts.append({"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
                      "transformation": {"translation": [round(v / 16 - m, 4) for v, m in zip(place, middle)],
                                         "left_rotation": [0, 1, 0, 0] if held else [0, 0, 0, 1],
                                         "scale": [BAIT] * 3, "right_rotation": [0, 0, 0, 1]},
                      "cases": [{"when": name, "model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/haczyk_maly_{name}"}} for name in SMALL],
                      "fallback": {"type": "minecraft:empty"}})
    return parts


_rods = {}


def rods():
    """All rods as they are written, (name, rod), without the sides that nobody sees and with the colours of the shared picture."""
    from lowisko_rods_kit import fewer, unseen

    if not _rods:
        counts = {"#ffffff": 1}
        parts = lambda rod: (rod.slats, rod.bobs, getattr(rod, "second", []))
        for name, sculpt in RODS.items():
            rod = _rods[name] = sculpt()
            rod.slats, rod.bobs = unseen(rod.slats), unseen(rod.bobs)
            if hasattr(rod, "second"):
                rod.second = unseen(rod.second)
            for colour in [slat.tone(side) for part in parts(rod) for slat in part for side in slat.sides] + [rod.line_colour]:
                plain = colour.partition("*")[0]
                counts[plain] = counts.get(plain, 0) + 1
        stands = fewer(counts, 250)
        change = lambda colour: stands[colour.partition("*")[0]] + "".join(colour.partition("*")[1:])
        for rod in _rods.values():
            rod.line_colour = change(rod.line_colour)
            for part in parts(rod):
                for slat in part:
                    slat.colour = {side: change(slat.tone(side)) for side in slat.sides}
    return _rods.items()


def build(g):
    from PIL import Image

    import lowisko
    from lowisko_map import turned

    palette = lowisko.Palette()
    palette.uv("#ffffff")
    slanted = smooth.matrix((0, 0, 45))
    for name, rod in rods():
        faces, slot = [], None
        boxes = written(palette, rod.slats, CUBE, (*START, 8), slanted)
        for own, rests in ((f"wedka_{name}", True), (f"wedka_{name}_rzut", False)):
            shape = {"textures": {"p": f"mchosting:item/{FOLDER}/paleta_wedki"}, "elements": boxes + (hung(palette, rod) if rests else [])}
            # A slot cuts off what sticks out of it: every rod lies in its middle there and never bigger than it, cast or not.
            slot = slot or turned([shape], 0, 0, 15.5, 1)
            shape["display"] = {"gui": slot, **HANDS}
            faces.append(sum(len(e["faces"]) for e in shape["elements"]))
            g.write_json({"parent": "minecraft:item/handheld_rod", **shape}, "models", "item", FOLDER, own + ".json", compact=True)
        look = lambda own: {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{own}"}
        hanging = [(rod.bobs, (0, 0, 0))] + ([(rod.second, OTHER)] if hasattr(rod, "second") else [])
        # In a slot the bait would be a few dots, and every rod lies there in a place of its own.
        bait = {"type": "minecraft:select", "property": "minecraft:display_context",
                "cases": [{"when": "gui", "model": {"type": "minecraft:empty"}}],
                "fallback": {"type": "minecraft:composite", "models": baits(hanging, tied(rod), True)}}
        rod_seen = {"type": "minecraft:condition", "property": "minecraft:fishing_rod/cast",
                    "on_true": look(f"wedka_{name}_rzut"),
                    "on_false": {"type": "minecraft:composite", "models": [look(f"wedka_{name}"), bait]}}
        g.write_json({"model": rod_seen}, "items", FOLDER, f"wedka_{name}.json", compact=True)
        # In a fight whoever holds it looks at their double from behind (TussleShow.hideHands): only everybody else sees this one.
        g.write_json({"model": {"type": "minecraft:select", "property": "minecraft:display_context",
                                "cases": [{"when": ["firstperson_righthand", "firstperson_lefthand"], "model": {"type": "minecraft:empty"}}],
                                "fallback": rod_seen}}, "items", FOLDER, f"wedka_{name}_hol.json", compact=True)
        bobs = written(palette, [slat for part, _ in floats(rod) for slat in part], CUBE)
        g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_wedki"}, "elements": bobs},
                     "models", "item", FOLDER, f"splawik_{name}.json", compact=True)
        g.write_json({"model": {"type": "minecraft:composite", "models": [look(f"splawik_{name}"), *baits(floats(rod), (8, 8, 8), False)]}},
                     "items", FOLDER, f"splawik_{name}.json", compact=True)
        print(f"{name:13} {faces[0]:4} faces, its float {sum(len(e['faces']) for e in bobs):3}" + ("  TOO MANY" if faces[0] > MOST else ""))
    print(len(palette.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), (*lowisko.rgb(colour), 255))
    g.save(image, "textures", "item", FOLDER, "paleta_wedki.png")
    # Instead of the float of the game, which looks the same on every line; the line itself is drawn as before.
    g.save(Image.new("RGBA", EMPTY, (0, 0, 0, 0)), "..", "minecraft", "textures", "entity", "fishing", "fishing_hook.png")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
