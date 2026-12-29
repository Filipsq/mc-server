"""The set of the glacier: blue steel under hoar-frost, white fur and shards of ice that grow out of everything."""

import math

import numpy as np

import wings3d_kit
from gear3d_kit import MATERIALS, Piece, mix, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, EYE, drape, pelt, shard, snowflake

MATERIALS.update({
    "frost": (("#0b1a3a", "#153260", "#235290", "#3a7cbe", "#6cb0e0", "#dcf2ff"), "frosted", 0.26, 1.0),
    "ice": (("#1c50b8", "#2f78e4", "#50a0f8", "#80c4ff", "#b4e0ff", "#f0faff"), "facet", 0.12, 0.35),
    "mail": (("#070d20", "#0e1a38", "#182c56", "#254478", "#3a659c", "#6c9cca"), "scales", 0.2, 0.7),
    "hide": (("#060c1e", "#0d1a3a", "#162b58", "#22407c", "#345ca0", "#5f8cc8"), "lacquer", 0.22, 0.8),
    "rime": (("#22365c", "#46689a", "#7ca6d6", "#b0d8f8", "#d8f2ff", "#ffffff"), "metal", 0.26, 1.0),
    "glare": (("#1890ff", "#34acff", "#5cc4ff", "#8cdcff", "#c0f0ff", "#ffffff"), "plain", 0.0, 0.2),
    "hair": (("#7e9cc4", "#a6c0de", "#cadef0", "#e4f0fa", "#f6fbff", "#ffffff"), "fur", 0.2, 0.2),
})
DARK = "#071636"
FUR = ("#6a88b4", "#a4c0e0", "#dceaf8", "#ffffff")
ICE = (
    ("#1f4cc0", "#3a7ee8", "#6cb4ff", "#a8d8ff"),
    ("#2a66d8", "#4c9cf6", "#84c8ff", "#bce4ff"),
    ("#3f8ae8", "#62b4ff", "#a0d8ff", "#d4eeff"),
)


def around(angle, r, y, middle=(0, 0, 0)):
    """A place at `angle` around the head or the trunk, 0 in front and 90 at the right hand, and the way out from there."""
    a = math.radians(angle)
    out = np.array((math.sin(a), 0, -math.cos(a)))
    return np.array(middle, float) + out * r + (0, y, 0), out


def glacier_helm():
    """A closed helmet of a frozen king: two eyes glow in its dark visor, a crown of shards stands around it, and icicles
    have grown on it like a beard."""
    p = Piece(101, DARK)
    # the skull, its edges cut off, with a silver comb along its middle
    p.box("frost", (0, 9.3, 0.6), (5.2, 1.4, 7.6))
    p.box("frost", (3.8, 8.5, 0.6), (3.6, 1.2, 7.8), (0, 0, -38), True)
    p.box("frost", (0, 8.4, 4.7), (6.8, 1.2, 3.0), (42, 0, 0))
    p.box("frost", (0, 8.6, -4.0), (6.4, 1.2, 3.0), (-38, 0, 0))
    p.box("frost", (0, 4.6, 5.1), (7.4, 7.4, 1.0), rim=("rime", "d", 1))
    p.box("frost", (4.45, 4.6, 4.45), (1.9, 7.4, 1.0), (0, 45, 0), True, rim=("rime", "d", 1))
    p.box("frost", (5.05, 4.9, 1.0), (1.0, 6.8, 6.2), (0, 0, 0), True, rim=("rime", "d", 1))
    p.box("rime", (0, 9.9, 0.4), (1.1, 1.2, 8.2))
    p.box("rime", (0, 8.8, 5.3), (1.1, 1.2, 3.2), (48, 0, 0))
    # the brow band that carries the crown
    p.box("rime", (0, 7.35, -4.95), (6.2, 1.5, 1.1), (-4, 0, 0))
    p.box("rime", (3.95, 7.35, -4.25), (2.9, 1.5, 1.1), (0, -45, 0), True)
    p.box("rime", (5.4, 7.35, 0.6), (0.9, 1.5, 8.4), (0, 0, 0), True)
    p.box("rime", (0, 7.35, 5.45), (8.0, 1.5, 0.9))
    p.gem((0, 7.4, -5.7), 2.7, (0, 0, 0), "sapphire", "rime", light=15)
    # the visor: black behind it, slanting eyes, a ridge like a nose, plates that meet at the chin
    p.box("black", (0, 4.9, -4.3), (8.0, 3.2, 0.5))
    p.box("glare", (2.0, 5.05, -4.62), (2.4, 0.85, 0.3), (0, 0, 12), True, light=15)
    p.box("frost", (0, 5.0, -5.15), (1.5, 4.8, 1.3), (-4, 0, 0), edge=0.8)
    p.box("rime", (0, 3.6, -5.75), (0.7, 5.4, 0.6), (-4, 0, 0))
    p.box("frost", (2.35, 6.3, -4.95), (3.8, 1.0, 1.2), (0, -8, 14), True)
    p.box("frost", (2.5, 2.3, -5.0), (4.4, 4.0, 1.1), (6, -16, 0), True, rim=("rime", "ud", 1))
    p.box("frost", (4.75, 3.2, -3.4), (1.0, 5.4, 3.2), (0, 10, 0), True, rim=("rime", "dw", 1))
    # the beard of ice
    for x, long, wide, tone in ((0, 4.6, 1.7, 2), (1.35, 3.9, 1.5, 1), (2.6, 3.2, 1.4, 2), (3.7, 2.5, 1.2, 1)):
        shard(p, (x, 1.5, -5.2 + x * 0.22), (x * 0.05, -1, -0.12), long, wide, ICE[tone], (0, 0, -1), pair=x > 0, core=x == 0)
    # the crown: great shards that lean back, small ones between them
    for g, long, wide, tone, lean, back in ((0, 9.6, 2.6, 1, 0.16, 0.32), (31, 8.0, 2.4, 0, 0.3, 0.34), (62, 9.4, 2.5, 1, 0.42, 0.4), (96, 7.8, 2.4, 0, 0.44, 0.42),
                                            (130, 7.0, 2.3, 1, 0.42, 0.36)):
        at, out = around(g, 5.4, 7.3, (0, 0, 0.3))
        shard(p, at, out * lean + (0, 1, back), long, wide, ICE[tone], out, pair=g > 0)
    for g, long, wide, tone, lean, back in ((15.5, 4.6, 1.7, 2, 0.3, 0.2), (47, 4.8, 1.7, 2, 0.5, 0.24), (79, 4.6, 1.7, 2, 0.6, 0.3), (113, 4.2, 1.6, 2, 0.6, 0.3),
                                            (148, 5.4, 1.9, 2, 0.4, 0.4)):
        at, out = around(g, 5.9, 7.1, (0, 0, 0.3))
        shard(p, at, out * lean + (0, 1, back), long, wide, ICE[tone], out, pair=True, core=False)
    shard(p, (0, 7.2, 5.8), (0, 1, 0.75), 6.4, 2.3, ICE[1], (0, 0, 1))
    # fur over the neck
    spots = [around(g, 5.0, 1.7, (0, 0, 0.4)) for g in range(100, 261, 23)]
    pelt(p, spots, 2.8, 3.4, FUR, 0.72)
    light = wings3d_kit.sparkle("#ffffff", "#8ce8ff")
    for i, spot in enumerate(((5.6, 15.4, 2.4), (-7.6, 11.6, 0.6), (1.4, 17.8, -0.4), (-4.4, 14.6, 5.0))):
        p.picture(light[i * 2 % 8 :] + light[: i * 2 % 8], spot, (2.0, 2.0, 0.0), (0, 40 * i, 0), sides="ns", light=15)
    return p


def star_of_ice(p, at, size, turn, light=12, arms="rime"):
    """A snowflake of metal bars with a cut stone in its middle; it looks along -z of its turn."""
    m = turned(*turn) if isinstance(turn, tuple) else turn
    at = np.array(at, float)
    for i in range(6):
        k = m @ turned(0, 0, 60 * i)
        p.box(arms, at + k @ (0, size * 0.52, 0.02 * i), (0.55, size * 0.96, 0.5), k, sides="newud", edge=0.6)
        for s in (-1, 1):
            p.box(arms, at + k @ (s * size * 0.15, size * 0.72, 0.03), (0.45, size * 0.36, 0.4), k @ turned(0, 0, -s * 55), sides="newud", edge=0.6)
    p.gem(at - m @ (0, 0, 0.35), size * 0.82, m, "sapphire", arms, 1.2, light=light)


def glacier_armour():
    """Blue steel with a snowflake over the heart, a mantle of white fur, ice that breaks out of the shoulders and icicles
    under the belt."""
    p = Piece(103, DARK)
    p.box("mail", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("frost", (2.25, 20.6, -3.5), (4.7, 5.6, 1.4), (8, -16, 0), True, rim=("rime", "d", 1))
    p.box("rime", (0, 20.4, -4.35), (0.9, 6.0, 1.0), (6, 0, 0))
    for y, wide, out in ((16.7, 4.2, -3.5), (15.1, 4.0, -3.4), (13.7, 3.8, -3.25)):
        p.box("frost", (wide / 2 - 0.15, y, out), (wide, 1.9, 1.0), (9, -9, 14), True, rim=("rime", "d", 1))
    star_of_ice(p, (0, 20.0, -5.0), 3.1, (6, 0, 0))
    # the mantle: a ring of fur around the neck, longer over the shoulders and on the back
    p.box("hair", (3.9, 24.7, 0), (2.6, 1.7, 6.6), (0, 0, -20), True)
    p.box("hair", (0, 24.4, 2.4), (7.4, 1.8, 1.7))
    p.box("hair", (1.9, 24.0, -2.9), (4.4, 1.6, 1.6), (0, -12, 16), True)
    pelt(p, [(np.array((x, 24.0 - abs(x - 1) * 0.02, -3.3 + x * 0.12)), (x * 0.1, 0.1, -1)) for x in (0.9, 2.9)], 2.5, 2.9, FUR, 0.62, pair=True)
    pelt(p, [(np.array((4.9 + (z == 0) * 0.3, 24.9, z)), (1, 0, z * 0.08)) for z in (-2.6, 0, 2.6)], 3.2, 3.6, FUR, 0.42, pair=True)
    pelt(p, [(np.array((x, 24.3, 2.9)), (x * 0.06, 0, 1)) for x in (-3.4, -1.1, 1.1, 3.4)], 2.8, 3.0, FUR, 0.75)
    # shoulders: steel with silver lips
    arms = len(p.boxes)
    for at, size, z in (((6.9, 24.7, 0), (4.4, 1.2, 6.8), -30), ((8.5, 22.9, 0), (4.0, 1.2, 7.6), -55)):
        m = turned(0, 0, z)
        p.box("frost", at, size, (0, 0, z), True)
        p.box("rime", np.array(at) + m @ (size[0] / 2 - 0.1, 0.12, 0), (0.8, 1.5, size[2] + 0.5), (0, 0, z), True)
        for s in (-1, 1):
            p.box("rime", np.array(at) + m @ (0, 0.1, s * size[2] / 2), (size[0], 1.4, 0.5), (0, 0, z), True)
    p.box("frost", (9.5, 20.8, 0), (0.9, 2.6, 6.2), (0, 0, 4), True, rim=("rime", "d", 1))
    # the ice that broke through them
    for at, way, long, wide, tone in (((7.2, 25.0, 0.3), (0.5, 1, 0.1), 9.6, 2.6, 0), ((8.4, 24.2, 1.4), (0.95, 1, 0.35), 7.6, 2.3, 1), ((8.2, 24.4, -1.3), (0.9, 1, -0.35), 6.6, 2.1, 1),
                                      ((9.4, 23.2, 0.2), (1, 0.42, 0.05), 5.8, 2.0, 2), ((6.4, 25.4, -1.6), (0.25, 1, -0.4), 5.0, 1.8, 2), ((6.6, 25.4, 2.0), (0.2, 1, 0.5), 5.6, 1.9, 1)):
        shard(p, at, way, long, wide, ICE[tone], np.cross(way, np.array(at) - EYE), pair=True)  # edgewise to the wearer's eyes
    p.shoulders(arms)
    # belt, plates and icicles on the hips
    p.box("hide", (0, 12.7, 0), (9.6, 1.6, 6.2))
    p.box("rime", (0, 13.4, 0), (9.9, 0.5, 6.5))
    p.box("rime", (0, 12.0, 0), (9.9, 0.5, 6.5))
    p.gem((0, 12.7, -3.7), 3.0, (0, 0, 0), "sapphire", "rime", 1.2)
    p.box("frost", (5.3, 10.0, 0), (0.9, 4.0, 5.6), (0, 0, 12), True, rim=("rime", "d", 1))
    p.box("frost", (2.9, 10.4, -3.6), (3.4, 3.2, 0.9), (-10, -8, 4), True, rim=("rime", "d", 1))
    p.box("frost", (2.9, 10.4, 3.5), (3.4, 3.2, 0.9), (10, 8, 4), True, rim=("rime", "d", 1))
    for z, long in ((-2.0, 3.0), (0, 4.0), (2.0, 3.0)):
        shard(p, (5.6, 8.8, z), (0.16, -1, z * 0.04), long, 1.7, ICE[1 + (z == 0)], (1, 0, 0), pair=True, core=False)
    for x, long in ((1.9, 2.4), (3.7, 2.9)):
        shard(p, (x, 9.6, -3.9), (0.04, -1, -0.1), long, 1.5, ICE[2 - (x > 3)], (0, 0, -1), pair=True, core=False)
    shard(p, (0, 11.8, -3.7), (0, -1, -0.06), 5.8, 2.0, ICE[1], (0, 0, -1))
    # the back lies flat, so that a cape and wings fit over it
    p.box("mail", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("frost", (2.2, 19.6, 2.62), (3.7, 6.6, 0.6), (0, 0, 0), True, rim=("rime", "udew", 1))
    p.box("rime", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    return p


def glacier_gauntlet():
    """A gauntlet of blue steel with a cuff of fur; shards stand along the forearm and on the knuckles, the fingers end in
    claws of ice. It lies closely over the painted glove."""
    p = Piece(107, DARK)
    p.box("mail", (1.3, -6.8, 0), (5.8, 4.4, 6.5))
    p.box("frost", (1.5, -6.4, -3.4), (4.4, 3.8, 0.8), rim=("rime", "ud", 1))
    p.box("frost", (1.5, -6.4, 3.4), (4.4, 3.8, 0.8), rim=("rime", "ud", 1))
    p.box("frost", (4.45, -6.4, 0), (0.9, 3.9, 6.4), (0, 0, 3), rim=("rime", "ud", 1))
    p.box("ice", (4.9, -6.5, 0), (0.8, 2.4, 2.4), (45, 0, 0), light=12)
    # the cuff
    p.box("hair", (1.35, -3.9, 0), (6.7, 1.9, 7.4))
    ring = [((4.7, -3.6, z), (1, 0.25, z * 0.1)) for z in (-2.4, 0, 2.4)] + [((x, -3.6, s * 3.6), (x * 0.05, 0.25, s)) for s in (-1, 1) for x in (0.2, 2.8)]
    pelt(p, ring, 2.7, 2.6, FUR, 0.5)
    # ice along the forearm
    for y, z, long, wide, tone, lean in ((-4.6, 0.0, 6.0, 2.0, 0, 0.8), (-6.2, -1.7, 4.4, 1.7, 1, 0.7), (-6.4, 1.8, 4.6, 1.7, 1, 0.7), (-8.0, 0.1, 3.8, 1.6, 2, 0.6)):
        shard(p, (4.6, y, z), (1, lean, z * 0.14), long, wide, ICE[tone], (0, 0, 1), core=long > 4.5)
    # the wrist and the hand
    p.box("rime", (1.3, -8.85, 0), (6.2, 0.8, 6.9))
    p.box("hide", (1.25, -10.2, 0), (5.7, 2.4, 6.4))
    p.box("frost", (4.25, -10.1, 0), (0.8, 2.3, 5.8), (0, 0, 3), rim=("rime", "d", 1))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.horn("ice", ((4.3, -10.0, z), (5.0, -9.7, z), (6.1, -8.9, z)), 1.05, 0.35, 2, light=8)
        p.box("rime", (3.8, -11.5, z), (0.9, 1.2, 1.2), (0, 0, 8))
        p.horn(["ice", "ice"], ((3.3, -11.8, z), (3.8, -12.9, z), (3.0, -14.0, z)), 0.9, 0.3, 3, light=8)
    p.horn(["ice", "ice"], ((0.4, -10.9, -3.3), (0.4, -12.2, -3.9), (0.5, -12.9, -3.2)), 0.95, 0.35, 3, light=8)
    return p


def glacier_boot():
    """A boot of dark hide and blue steel on a sole of ice: shards stand around its collar and grow out of the toes, a
    snowflake shines on its outer side."""
    p = Piece(109, DARK)
    p.box("ice", (0.7, 0.55, -0.9), (5.5, 1.1, 8.3), light=9)
    p.box("hide", (0.65, 2.4, 0.1), (5.3, 2.7, 6.5))
    p.box("frost", (0.65, 2.2, -3.6), (5.2, 2.2, 3.0), (-8, 0, 0), rim=("rime", "d", 1))
    p.box("frost", (0.65, 3.5, -2.9), (4.6, 1.0, 3.6), (-24, 0, 0))
    p.box("rime", (0.65, 1.4, -5.0), (5.3, 0.8, 0.6))
    for x in (-1.1, 0.65, 2.4):
        p.horn(["ice", "ice", "glare"], ((x, 1.9, -4.6), (x, 2.5, -6.2), (x, 0.4, -7.2)), 1.25, 0.35, 4, light=8)
    # the shaft
    p.box("hide", (0.6, 6.0, 0), (5.2, 5.0, 6.4))
    p.box("frost", (0.65, 6.0, -3.45), (4.2, 4.6, 0.9), (-4, 0, 0), rim=("rime", "udew", 1))
    p.gem((0.65, 6.2, -4.05), 2.2, (-4, 0, 0), "sapphire", "rime")
    p.box("frost", (3.35, 5.4, 0.2), (0.7, 3.8, 5.2), (0, 0, 0), rim=("rime", "udew", 1))
    p.picture(snowflake(15), (3.78, 5.5, 0.2), (3.5, 3.5, 0.0), (0, 90, 0), sides="s", light=15)
    p.box("rime", (0.65, 3.9, 0.3), (5.45, 0.6, 6.4))
    # the collar: fur, and ice around it
    p.box("hair", (0.7, 8.6, 0), (5.7, 1.7, 7.2))
    ring = [((3.4, 8.6, z), (1, 0.1, z * 0.1)) for z in (-2.4, 0, 2.4)] + [((x, 8.6, s * 3.4), ((x - 0.7) * 0.06, 0.1, s)) for s in (-1, 1) for x in (-0.7, 2.1)]
    pelt(p, ring, 2.7, 2.2, FUR, 0.62)
    for at, way, long, wide, tone in (((3.6, 8.7, -1.9), (0.5, 1, -0.3), 4.2, 1.8, 1), ((3.8, 8.7, 0.3), (0.55, 1, 0), 5.6, 2.1, 0), ((3.6, 8.7, 2.3), (0.45, 1, 0.35), 4.4, 1.8, 1),
                                      ((1.4, 8.7, 3.6), (0.1, 1, 0.45), 3.8, 1.7, 2)):
        shard(p, at, way, long, wide, ICE[tone], unit((way[0], 0, way[2])), core=long > 4)
    p.box("frost", (0.65, 6.0, 3.45), (4.2, 4.6, 0.8), (4, 0, 0), rim=("rime", "udew", 1))
    p.box("frost", (0.65, 1.9, 3.5), (4.6, 2.0, 0.8), rim=("rime", "u", 1))
    p.horn(["ice", "ice", "glare"], ((0.65, 2.4, 3.4), (0.65, 2.9, 5.4), (0.65, 5.2, 6.2)), 1.6, 0.4, 4, light=8)
    return p


def frozen_cloth(rnd, w, h):
    """Dark blue cloth that freezes towards its hem, with frost flowers and a silver border."""
    from PIL import Image

    image = Image.new("RGBA", (w, h))
    px = image.load()
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    flakes = {(rnd.randrange(5, w - 5), rnd.randrange(3, h)) for _ in range(60)}
    frost = {(x // 3, y // 4): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#0d1f4c", "#123072", "#1c50a8", "#3c8ae0", "#7cc0fc"), t * 0.95)
            f = 1 + 0.09 * grain[x // 2, y // 3]
            cold = t + 0.13 * frost[x // 3, y // 4] + 0.05 * math.sin(x * 0.7)
            if cold > 0.74:  # frost flowers grow up from the hem
                c = mix(c, "#cfeaff", 0.35 if cold < 0.84 else 0.62 if cold < 0.95 else 0.85)
            d = min(x, w - 1 - x)
            if d in (1, 2):
                c, f = ramp(("#ffffff", "#c4d8ec", "#84a4c8"), 0.35 * (d - 1) + 0.4 * t + 0.1 * grain[x // 2, y // 3]), 1
            elif d in (0, 3):
                c, f = rgb("#3c5478" if d == 0 else "#0a1838"), 1
            elif (x, y) in flakes:
                c, f = rgb("#d8f4ff"), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def glacier_cape():
    """Blue cloth that freezes into icicles, a great snowflake of shards on it, a collar of fur with silver clasps."""
    p = Piece(113, DARK)
    rnd = p.rnd
    place, at = drape(p, frozen_cloth(rnd, 60, 80))
    for i in range(11):
        u = 0.045 + 0.91 * i / 10
        spot, out = place(u, 0.965, 0.1 + 0.5 * (i % 2))
        side = u * 2 - 1
        long = (3.4, 5.4, 4.2, 6.2, 4.6, 6.8, 4.4, 6.0, 4.0, 5.6, 3.2)[i] * rnd.uniform(0.95, 1.05)
        shard(p, spot, (side * 0.16, -1, 0.1), long, 1.7, ICE[(1, 2, 0)[i % 3]], (0, 0.1, 1), core=i % 2 == 1)
    # the snowflake
    middle, out = at(0, 9.6, 0.9)
    lie = turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0)
    for i in range(6):
        k = lie @ turned(0, 0, 60 * i)
        way = k @ (0, 1, 0)
        shard(p, middle + way * 0.6, way, 6.0, 1.5, ICE[2], out, light=11, core=False, thick=0.7)
        for s in (-1, 1):
            b = k @ turned(0, 0, -52 * s) @ (0, 1, 0)
            shard(p, middle + way * 2.7, b, 2.7, 1.0, ICE[1 + (i % 2)], out, light=9, core=False)
            shard(p, middle + way * 4.2, b, 1.8, 0.8, ICE[2], out, light=9, core=False)
    p.gem(middle + out * 0.4, 2.6, lie @ turned(0, 180, 0), "sapphire", "rime", 1.2, light=15)
    light = wings3d_kit.sparkle("#ffffff", "#8ce8ff")
    for i, (x, y) in enumerate(((-4.0, 4.4), (4.6, 7.0), (-5.0, 13.6), (3.4, 15.6), (0.8, 17.6), (-2.2, 16.0))):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], at(x, y, 1.3)[0], (1.7, 1.7, 0.0), (0, 0, 0), sides="ns", light=15)
    # the collar
    p.horn("hair", ((-5.4, 0.3, 0.9), (-2.6, -0.8, 1.9), (2.6, -0.8, 1.9), (5.4, 0.3, 0.9)), 2.3, 2.3, 7, tip=False)
    pelt(p, [((x, 0.2 - 0.9 * math.cos(x * 0.29), 2.3 - abs(x) * 0.16), (x * 0.05, 0, 1)) for x in (-5.0, -3.0, -1.0, 1.0, 3.0, 5.0)], 2.6, 3.4, FUR, 0.8)
    p.round("rime", (4.7, 0.4, 2.0), 1.7, 1.0, (90, 0, 0), True)
    p.gem((4.7, 0.4, 2.6), 1.9, (0, 180, 0), "sapphire", "rime", pair=True)
    return p


def glacier_coat(coat):
    """Under the plates: blue mail on the arms with a silver band, trousers of dark hide with steel knees."""
    top, low = coat(5), coat(6)
    top.sleeve("mail", 7, "frost", tone=0.04, trim="rime")
    low.all("chest", 0, 12, "hide").all("leg", 0, 12, "hide", tone=0.04)
    low.put("leg", "front", 0.5, 2, 3, 4, "frost", rim=("rime", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "frost", rim=("rime", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_lodowca": (glacier_helm, "head"),
    "zbroja_lodowca": (glacier_armour, "body"),
    "rekawice_lodowe": (glacier_gauntlet, "arm"),
    "buty_lodowe": (glacier_boot, "leg"),
    "peleryna_lodowego_straznika": (glacier_cape, "cape"),
}
JOINTS = {"peleryna_lodowego_straznika": CAPE_JOINTS}
COATS = {"zbroja_lodowca": glacier_coat}
