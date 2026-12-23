"""The hunters in the window of the classes (lowy_klasy_gui.py): one for each HunterClass, from the waist up, made of the same
boxes as the figures in npc/ and drawn as still pictures."""
import functools
import math

import numpy as np
from PIL import Image

import legendy_armor_kit as kit
import render3d
from legendy_armor_kit import Piece, turned
from npc.body import arm, ball, brim, buttons, feather, head, leaf, rod, spectacles, trunk, tube, v

LIGHT = np.array([-.38, .72, -.58])     # from the upper left of the picture, in the figure's space (it looks towards -z)
LIGHT = LIGHT / np.linalg.norm(LIGHT)


def drawn(piece, size, yaw=0., pitch=6., oversample=2):
    """A piece as a picture, seen from the front: yaw turns its right side to the viewer."""
    quads, sheet = kit.bake(piece, wide=256)
    render3d._textures["piece"] = np.asarray(sheet.convert("RGBA"))
    faces = []
    for corners, uv, _, mat, glow, (i, side) in quads:
        if mat and mat not in render3d._textures:
            frames = kit.MOVING.get(mat, (None, 0))[0]
            picture = kit.paint(mat, 16, 16, "north", 1, np.ones((2, 2))) if frames is None else frames[0]
            render3d._textures[mat] = np.asarray(Image.fromarray(picture).convert("RGBA"))
        normal = piece.boxes[i].m @ np.array(kit.SIDES[side][0], float)
        faces.append(((corners[0], corners[3], corners[1]), normal, mat or "piece",
                      [k * 16 for k in (*uv[0], *uv[2])], glow))
    return render3d.render(faces, size, 180 + yaw, pitch, .01, oversample, shade=lambda n: .66 + .5 * max(0., float(n @ LIGHT)))[0]


def crop(picture):
    return picture.crop(picture.getbbox())


# ---- the four hunters ------------------------------------------------------------------------------


def bogacz():
    """Dark glasses, a golden hat, a white fur and a chain with a coin as big as a plate."""
    p = Piece()
    trunk(p, "red_d", 11, 22.4, 12, 7.6, 1.6)
    p.box("white", (0, 18, -4.6), (4.6, 9, 1)).box("goldy", (0, 11.4, 0), (12.6, 1.8, 9.6))
    for s in (1, -1):       # the fur
        for i in range(6):
            p.box("wool", (s * (2.7 + .5 * i), 21.6 - 2 * i, -5.1 + .06 * i), (3.6, 3, 2.6), (6 * (i % 2), 0, s * (14 - 8 * (i % 3))))
    p.tufts("wool", [(x, 22.6, z) for x in (-5.4, -2.8, 0, 2.8, 5.4) for z in (2, 4)], (3.2, 3, 3), 3)
    p.tufts("wool", [(5.8, 21.6, -2.4), (-5.8, 21.6, -2.4), (6.6, 21.8, .6), (-6.6, 21.8, .6)], (3.2, 3.2, 3.4), 5)
    for i in range(9):      # the chain
        a = math.pi * (i / 8)
        p.box("goldy", (4.1 * math.cos(a), 20.8 - 5.2 * math.sin(a), -6.5 - .5 * math.sin(a)), (1.4, 1.4, .8), (0, 0, 45 + 30 * i))
    p.round("goldy", (0, 14.2, -7.3), 2.5, .8, (90, 0, 0)).round("goldy_d", (0, 14.2, -7.6), 1.8, .5, (90, 0, 0)).box("goldy", (0, 14.2, -7.9), (1.2, 1.9, .5))
    h = head("tanned", "i_brown", "h_black", smile=1.7, eye=(2.1, 4.9), size=(8.8, 8.4, 8.2), nose=(2, 2.1, 1.8), mouth=None)
    h.box("black", (2.15, 4.9, -4.5), (3.7, 2.7, .7), (0, 0, -5), True).box("goldy", (0, 5.9, -4.6), (8.4, .7, .7)).box("goldy", (4.4, 5.8, -2), (.6, .8, 5), pair=True)
    h.box("bright", (2.9, 5.5, -4.95), (1.1, .5, .2), (0, 0, 40), whole=True).box("bright", (-1.4, 5.5, -4.95), (1.1, .5, .2), (0, 0, 40), whole=True)
    h.box("bright", (.5, 1.7, -4.3), (3.4, 1, .4), (0, 0, 4)).box("goldy", (1.4, 1.75, -4.5), (.9, 1, .3), (0, 0, 4))
    h.box("h_black", (4.2, 4.6, .8), (1, 5.4, 4), pair=True).box("h_black", (0, 4, 4), (8.8, 7, 1.2))
    brim(h, "goldy", (0, 8.5, .1), 7.4, 1, (-5, 0, 0)).round("red", (0, 9.7, .2), 4.9, 1.5, (-5, 0, 0)).round("goldy", (0, 11.7, .4), 4.6, 3.4, (-5, 0, 0))
    h.box("goldy_d", (0, 13.5, .5), (5.4, .7, 2), (-5, 0, 0)).box("ruby", (0, 9.7, -4.8), (1.9, 1.9, .7), (0, 0, 45), whole=True)
    p.extend(h.moved((0, 23.6, -.6), turned(0, -6, 5)))
    at = v(10.2, 21.4, -9.4)        # a coin between his fingers
    p.extend(arm((6.9, 20.2, 0), (12, 14.6, -4), at, "wool", skin="tanned", grip=(-.2, 1, 0), w=5.4, cuff="goldy", k=1.1))
    p.round("goldy", at + (0, 5, 0), 3.3, 1, (90, 0, 0)).round("goldy_d", at + (0, 5, -.3), 2.5, .8, (90, 0, 0)).box("goldy", at + (0, 5, -.7), (1.2, 2.6, .6))
    p.extend(arm((-6.9, 20.2, 0), (-11.8, 14.6, -1), (-6.4, 11.8, -6), "wool", skin="tanned", grip=(1, 0, 0), w=5.4, cuff="goldy", left=True, k=1.1))
    return p


def strzelec():
    """A bow drawn, one eye closed."""
    p = Piece()
    trunk(p, "blue", 11, 22.4, 11, 6.8)
    p.box("hide", (0, 18, -3.9), (9, 7.6, 1)).box("hide_d", (0, 11.6, 0), (11.6, 1.8, 7.8)).box("ironly", (0, 11.6, -4.1), (2.4, 2.2, .7))
    rod(p, "hide_k", (5, 22.6, -4), (-5, 13, -4.5), 1.9, .8)
    p.box("goldy", (0, 17.8, -4.7), (2.2, 2.2, .6), (0, 0, 45))
    rod(p, "hide_d", (-3, 13, 5.4), (-7.4, 25, 5.4), 4.2, 3.4)
    for i, (x, y) in enumerate(((-6, 27.4), (-8, 28.6), (-9.6, 26.8))):      # arrows over his shoulder
        rod(p, "plank", (x + 1.4, y - 5, 5.2 + i * .4), (x, y, 5.2 + i * .4), .7)
        p.box(("red", "white", "ochre")[i], (x, y, 5.2 + i * .4), (2.4, 3, .5), (0, 0, 16)).box(("red_d", "white_d", "ochre_d")[i], (x, y, 5.2 + i * .4), (.5, 3, 2.2), (0, 0, 16))
    h = head("peach", "i_blue", "h_brown", smile=.7, eye=(2.1, 4.9), size=(8.4, 8.4, 8), nose=(1.8, 2, 1.7), angry=8)
    h.box("peach", (2.1, 4.9, -4.35), (2.8, 2.6, .5)).box("black", (2.1, 4.6, -4.7), (2.4, .6, .3), (0, 0, -7)).box("h_brown", (2.2, 6.4, -4.6), (3, .9, .8), (0, 0, 14))     # the closed eye
    h.box("h_brown", (0, 4.4, 3.9), (8.8, 8, 1.4)).box("h_brown", (4.2, 5, 1.4), (1, 5.6, 4.4), pair=True).box("h_brown", (0, 8.7, .4), (8.8, 1.6, 8.4))
    for x, a in ((-3, 16), (-.8, -10), (1.6, 14)):
        h.box("h_brown", (x, 8.3, -4), (2.6, 2.6, 1.4), (0, 0, a))
    h.box("blue_d", (0, 7.3, -.1), (8.9, 1.6, 8.8)).box("goldy", (0, 7.3, -4.6), (1.8, 1.8, .5), (0, 0, 45))
    rod(h, "blue_d", (-4, 7.2, 4), (-8, 4.4, 7), 1.6, .6)
    feather(h, ["teal", "teal", "white"], ((4.6, 7.4, 1), (6.6, 12.4, 2.6), (6.2, 15.4, 5.6)), 2.4, 6)
    p.extend(h.moved((0, 23.4, -.6), turned(0, 5, -6)))
    hand, back = v(-8.6, 21.4, -11), v(5.4, 22.6, -6.6)
    for s in (1, -1):       # the bow
        p.horn(["plank_d", "plank", "goldy"], (hand, hand + (-1.4, 5.6 * s, -.6), hand + (.4, 10.4 * s, 1.6), hand + (2.2, 12.6 * s, 3.4)), 1.7, .8, 8)
        tube(p, "white", hand + (2.2, 12.4 * s, 3.4), back + (-1, .2, -1), .22)
    rod(p, "plank", hand + (-3.4, -.6, -2.6), back, .7).shard("ironly", hand + (-3.2, -.6, -2.4), hand - back, 3.6, 2)
    p.extend(arm((-6.2, 20.6, 0), (-9.6, 18.4, -5.6), hand, "blue", "hide", "peach", grip=(0, 1, 0), w=4.4, cuff="goldy", hand="hide_d", left=True))
    p.extend(arm((6.2, 20.6, 0), (12.8, 21, -2.6), back, "blue", "hide", "peach", grip=(0, 1, 0), w=4.4, cuff="goldy", hand="hide_d"))
    return p


def clover(p, at, r, m=None):
    """Four leaves, each a square without its outer corner."""
    m, at = np.eye(3) if m is None else m, np.array(at, float)
    rod(p, "leafy_d", at, at + m @ v(.35 * r, -2 * r, 0), .26 * r)
    for a in (0, 90, 180, 270):
        t = m @ turned(0, 0, a)
        for w, h in ((.96, .68), (.68, .96)):
            p.box("leafy", at + t @ v(.07 * r + w * r / 2, .07 * r + h * r / 2, 0), (w * r, h * r, .5 + .06 * (w > h)), t, soft=True)
        p.box("leafy_d", at + t @ v(.36 * r, .36 * r, -.3), (.12 * r, .66 * r, .2), t @ turned(0, 0, -45), soft=True)
    return p


def szczesciarz():
    """A red beard, a wink and a clover he found himself."""
    p = Piece()
    trunk(p, "green", 11, 21.8, 11.6, 7.4, 1.4)
    p.box("ochre", (0, 17, -4.7), (6, 9.6, 1)).box("green_d", (3.6, 18.6, -4.9), (2.2, 8.6, 1), (0, 0, -10), True).box("hide_d", (0, 11.4, 0), (12.2, 1.9, 9.4)).box("goldy", (0, 11.4, -4.9), (3.2, 2.8, .7)).box("hide_d", (0, 11.4, -5.2), (1.7, 1.3, .5))
    buttons(p, "goldy", 0, (14.4, 16.4), -5.4, 1)
    h = head("peach", "i_green", "h_red", smile=1.7, eye=(2.2, 5.1), size=(8.8, 8.4, 8.2), nose=(2.4, 2.2, 2), mouth=None)
    h.box("peach", (-2.2, 5.1, -4.45), (2.9, 2.7, .5)).box("black", (-1.6, 5.2, -4.8), (1.6, .6, .3), (0, 0, 24)).box("black", (-2.8, 5.2, -4.8), (1.6, .6, .3), (0, 0, -24))        # the wink
    h.box("h_red", (0, .4, -4.1), (6.6, 3.6, 2)).box("h_red", (0, -1.8, -4.2), (4.2, 2.6, 1.8)).box("h_red_d", (0, -3.4, -4.1), (2, 1.8, 1.4)).box("h_red", (4.1, 2.4, -2), (1.4, 5.4, 5), pair=True)
    h.box("bright", (.2, 1.9, -4.7), (3.4, .9, .6)).horn(["h_red", "h_red", "h_red_d"], ((.3, 3.1, -5), (2.6, 3.1, -5.8), (4.6, 4.6, -5)), 1.8, .8, 5, True, bulge=.4)
    h.box("h_red", (0, 4, 4), (9, 7.4, 1.3))
    brim(h, "green_d", (0, 8.6, .1), 7, 1, (-4, 0, 0)).round("green", (0, 12.4, .4), 4.6, 6.8, (-4, 0, 0)).round("dark_d", (0, 9.9, .2), 4.8, 1.9, (-4, 0, 0)).round("green_d", (0, 16, .6), 4.8, .8, (-4, 0, 0))
    h.box("goldy", (0, 9.9, -4.9), (3, 2.7, .7)).box("dark_d", (0, 9.9, -5.2), (1.5, 1.2, .4))
    clover(h, (3.2, 13, -4.9), 1.7, turned(0, -10, -14))
    p.extend(h.moved((0, 23, -.6), turned(0, 4, 6)))
    at = v(-12, 19.4, -8.6)
    p.extend(arm((-6.6, 19.8, 0), (-13, 14, -3.4), at, "green", skin="peach", grip=(.1, 1, 0), w=4.8, cuff="goldy", left=True, k=1.05))
    clover(p, at + (-1.6, 8.4, 0), 4.2, turned(0, 0, 14))
    p.extend(arm((6.6, 19.8, 0), (12, 15, -.6), (6.8, 12, -5.6), "green", skin="peach", grip=(-1, 0, 0), w=4.8, cuff="goldy", k=1.05))
    return p


def kupiec():
    """A turban, a pack bigger than he is and a pair of scales."""
    p = Piece()
    trunk(p, "violet", 11, 22, 11.4, 7.2, 1)
    p.box("sand", (0, 17, -4.3), (4.4, 10.4, 1)).box("ochre", (3.4, 17.4, -4.5), (1.1, 9.6, .9), (0, 0, -8), True).box("ruby_c", (0, 11.8, 0), (12.2, 2.6, 8.8)).box("goldy", (0, 11.8, -4.7), (2.4, 2.4, .6), (0, 0, 45))
    p.box("hide", (0, 19.6, 8.4), (13.6, 14.6, 7)).box("hide_d", (0, 25.6, 8.2), (14.2, 3.2, 7.8)).box("hide_d", (4, 19, 4.8), (1.6, 14, .8), pair=True)
    tube(p, "teal", (-8.6, 29, 8.4), (8.6, 29, 8.4), 2.5)
    tube(p, "goldy_d", (-5.6, 29, 8.4), (-4.4, 29, 8.4), 2.8)
    tube(p, "goldy_d", (5.6, 29, 8.4), (4.4, 29, 8.4), 2.8)
    p.box("hide_d", (3.8, 21, -3.7), (1.7, 5, 1), (0, 0, -6), True).round("paper", (-8.6, 30, 7), 1.3, 9, (0, 0, 24)).round("paper", (-10.4, 28, 7.4), 1.2, 8, (0, 0, 36))
    h = head("umber", "i_gold", "h_black", smile=1.3, eye=(2.1, 5), size=(8.4, 8.4, 8), nose=(2, 2.3, 1.9), mouth=None)
    h.box("h_black", (0, .4, -4.1), (3, 3, 1.6)).box("h_black", (0, -1.4, -4), (1.6, 1.8, 1.2)).horn(["h_black"], ((.3, 3, -4.7), (2.4, 2.7, -5.4), (4, 4.4, -4.8)), 1.3, .5, 5, True)
    h.box("bright", (.1, 1.95, -4.35), (2.2, .6, .4))
    for i, (y, r, m, lean) in enumerate(((7.9, 5.6, "violet", 7), (9.6, 5.8, "ochre", -6), (11.3, 5.3, "violet", 7), (12.9, 4, "ochre", -5), (14.1, 2.4, "violet", 0))):
        h.round(m, (0, y, .3), r, 2.1, (-6, 0, lean))
    h.box("goldy", (0, 9.4, -5.9), (2.9, 2.9, .8), (0, 0, 45)).box("aqua", (0, 9.4, -6.3), (1.7, 1.7, .6), (0, 0, 45), whole=True)
    feather(h, ["teal", "teal", "goldy"], ((0, 10.6, -5.2), (.8, 15.6, -4), (3.4, 18.2, -2.4)), 2.2, 6)
    p.extend(h.moved((0, 23, -.6), turned(0, -5, -4)))
    at = v(9.8, 24.4, -8.8)     # the scales
    p.extend(arm((6.4, 20, 0), (12, 16, -3), at, "sand", skin="umber", grip=(-1, 0, 0), w=4.6, cuff="goldy", wide=2.4))
    rod(p, "goldy", at + (-.4, -2, -1), at + (-.4, 3, -1), .8)
    p.box("goldy", at + (-.4, -1.6, -1.6), (10.4, .9, .9), (0, 0, 9))
    for s, low, what in ((1, 6.6, "aqua"), (-1, 8.4, None)):
        end = at + (-.4 + 4.9 * s, -1.6 + .8 * s, -1.6)
        pan = end + (0, -low + 1, 0)
        for d in (-1.7, 1.7):
            tube(p, "goldy_d", end, pan + (d, 0, 0), .16)
        p.round("goldy", pan, 2.5, .8)
        if what:
            p.box(what, pan + (0, 1.3, 0), (1.9, 1.9, 1.9), (0, 30, 0), whole=True)
        else:
            p.round("goldy_d", pan + (0, .7, 0), 1.6, .7).round("goldy", pan + (.2, 1.4, 0), 1.6, .7).round("goldy_d", pan + (0, 2.1, 0), 1.6, .7)
    p.extend(arm((-6.4, 20, 0), (-11.6, 15, -2), (-6.2, 13.4, -7), "sand", skin="umber", flat=(0, .3, -1), w=4.6, cuff="goldy", wide=2.4, left=True))
    return p


PEOPLE = {"bogacz": (bogacz, 12), "strzelec": (strzelec, 14), "szczesciarz": (szczesciarz, -14), "kupiec": (kupiec, 12)}      # in the order of HunterClass


@functools.cache
def hunter(name, size=560):
    make, yaw = PEOPLE[name]
    return crop(drawn(make(), size, yaw))
