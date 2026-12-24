"""The mini bosses of Legends with bones (see legendy_rigs.py): in every region a gate guardian behind a door he
carries as his shield, a headsman with a weapon for two hands and a champion with a pair of blades.

A figure is put together from three things: the kind (skeleton, armour and how it fights, 1 to 3), the people of the
region (skin, head, tail or wings) and the weapon. Weapons and shields are bones of the chest ("main" and "off");
their handle runs along z through the joint, the head of the weapon is at +z and its edge looks down (-y). The plugin
closes the fists around the handles (rig.Rig), so nothing is ever held beside the hand.

    python3 legendy_minis.py           draws the models and the bone tables of all thirty
"""
from legendy_rigs import Rig

GUARD, HEADSMAN, CHAMPION = 1, 2, 3


class Kind:
    def __init__(self, scale, hip, leg, stance, shoulder, arm, half, depth):
        self.scale, self.hip, self.leg, self.stance = scale, hip, leg, stance
        self.shoulder, self.arm, self.half, self.depth = shoulder, arm, half, depth


KINDS = {
    GUARD: Kind(1.45, 13.4, 5.9, 4.6, 10.6, 6.8, 8.2, 5.4),
    HEADSMAN: Kind(1.5, 17, 7.7, 3.7, 8.6, 8, 6.4, 4.2),
    CHAMPION: Kind(1.5, 16.2, 7.3, 4, 9, 7.4, 7, 4.6),
}

# What each people is made of. iron is the metal of a weapon, edge its blade, haft the handle.
PEOPLE = [
    dict(skin="skin", skin_d="skin_d", soft="belly", plate="iron", plate_d="iron_d", trim="gold", cloth="cloth",
         cloth_d="cloth_d", strap="leather", glow="eye", iron="iron_d", edge="blade", haft="wood", claw="claw"),
    dict(skin="jackal", skin_d="jackal", soft="tan", plate="marble", plate_d="marble_d", trim="gold", cloth="lapis",
         cloth_d="lapis_d", strap="linen_d", glow="aqua", iron="gold", edge="blade", haft="lapis_d", claw="gold"),
    dict(skin="snow", skin_d="snow_d", soft="skin_i", plate="plate_i", plate_d="skin_id", trim="glow_i",
         cloth="parka", cloth_d="parka", strap="parka_d", glow="glow_i", iron="iron_d", edge="ice", haft="bark",
         claw="skin_id"),
    dict(skin="shark", skin_d="deep_d", soft="pearl", plate="shell", plate_d="shell_d", trim="gold", cloth="reef",
         cloth_d="reef_d", strap="leather", glow="aqua", iron="iron", edge="coral", haft="wood", claw="pearl"),
    dict(skin="stalk", skin_d="stalk_d", soft="gill", plate="bark", plate_d="bark", trim="moss", cloth="moss_d",
         cloth_d="moss_d", strap="leather", glow="spore", iron="bark", edge="bone", haft="bark", claw="stalk_d"),
    dict(skin="imp", skin_d="imp_d", soft="magma", plate="basalt", plate_d="basalt_d", trim="gold", cloth="coal",
         cloth_d="black", strap="leather", glow="magma", iron="basalt_d", edge="fire", haft="iron_d", claw="black"),
    dict(skin="cream", skin_d="coal", soft="cream_d", plate="jade", plate_d="jade_d", trim="gold", cloth="silk",
         cloth_d="silk", strap="straw", glow="foxfire", iron="jade_d", edge="blade", haft="bamboo_d", claw="black"),
    dict(skin="rock", skin_d="rock_d", soft="ame_d", plate="ame_d", plate_d="rock_d", trim="prism", cloth="plum",
         cloth_d="plum", strap="iron_d", glow="glow_a", iron="rock_d", edge="ame", haft="iron_d", claw="prism"),
    dict(skin="feather", skin_d="feather_d", soft="cloud", plate="iron", plate_d="iron_d", trim="gold",
         cloth="storm", cloth_d="storm_d", strap="leather", glow="bolt", iron="iron_d", edge="blade", haft="wood",
         claw="beak"),
    dict(skin="void_d", skin_d="black", soft="void", plate="night", plate_d="night_d", trim="moon", cloth="void",
         cloth_d="void_d", strap="night_d", glow="glow_v", iron="night_d", edge="glow_v", haft="night_d",
         claw="moon"),
]
GOBLINS, DUNES, FROST, REEF, SPORES, FORGE, GROVE, CAVERNS, GALES, RUINS = range(10)


# ---------------------------------------------------------------- the body

def skeleton(k, d, kind):
    k.bone("hips", None, 0, d.hip, 0)
    k.bone("chest", "hips", 0, 3, 0)
    k.bone("head", "chest", 0, 11, 1)
    k.pair("upper", "chest", d.shoulder, 8.4, 0)
    k.pair("lower", "upper", 0, -d.arm, 0)
    k.pair("paw", "lower", 0, -d.arm, 0)
    k.pair("thigh", "hips", d.stance, -.4, 0)
    k.pair("shin", "thigh", 0, -d.leg, 0)
    k.pair("foot", "shin", 0, -d.leg, 0)
    k.bone("apron", "hips", 0, 0, d.depth - .6)
    k.bone("cape", "chest", 0, 9.6, -d.depth - .4)
    k.bone("cape2", "cape", 0, -9.4, 0)
    k.bone("main", "chest", 0, 0, 0)
    if kind != HEADSMAN:
        k.bone("off", "chest", 0, 0, 0)


def fist(k, c):
    """Hands closed around a handle, which runs along z, 2.2 units under the wrist (Rig.PALM)."""
    for side, s in (("_r", 1), ("_l", -1)):
        bone = "paw" + side
        k.b(bone, c["skin_d"], -2, -3, -2.1, 4, 4, 4.2)
        for i in range(4):
            z = -2.3 + i * 1.18
            k.b(bone, c["skin"], -2.2, -4.2, z, 4.4, 1.7, 1.06)
            k.b(bone, c["skin"], s * 1.8 - .8, -3.8, z, 1.6, 2.6, 1.06)
        k.b(bone, c["skin"], -s * 1.9 - .7, -3.2, .4, 1.4, 3, 1.5)


def limbs(k, c, d, kind):
    p = k.p
    a, l = d.arm, d.leg
    w = {GUARD: 5.4, HEADSMAN: 4.6, CHAMPION: 4.8}[kind]
    p("upper", c["skin"], -w / 2, -a - .4, -w / 2, w, a + 2.4, w)
    p("lower", c["skin_d"], -w / 2 + .2, -a + .4, -w / 2 + .2, w - .4, a + .4, w - .4)
    p("thigh", c["skin_d"], -w / 2 - .2, -l - .3, -w / 2 - .2, w + .4, l + 1.8, w + .4)
    p("shin", c["skin"], -w / 2 + .1, -l + .2, -w / 2 + .1, w - .2, l + .4, w - .2)
    p("foot", c["skin_d"], -w / 2 - .1, -2.2, -w / 2 - .4, w + .2, 3, w + 2.6)
    for i in range(3):
        p("foot", c["claw"], -w / 2 + .1 + i * (w - 1.4) / 2, -2.2, w / 2 + 1.8, 1.2, 1.3, 1.7)
    fist(k, c)
    if kind == HEADSMAN:
        # bare arms, bound wrists, wrapped shins
        for i in range(3):
            p("lower", c["strap"], -w / 2 - .1, -a + .8 + i * 1.7, -w / 2 - .1, w + .2, 1.1, w + .2)
        p("lower", c["trim"], -w / 2 - .4, -a + .2, -w / 2 - .4, w + .8, .8, w + .8)
        p("upper", c["strap"], -w / 2 - .3, -4.4, -w / 2 - .3, w + .6, 1.2, w + .6)
        p("thigh", c["cloth_d"], -w / 2 - .6, -l * .75, -w / 2 - .6, w + 1.2, l * .75 + 2, w + 1.2)
        for i in range(3):
            p("shin", c["strap"], -w / 2 - .2, -l + 1.2 + i * 2, -w / 2 - .2, w + .4, 1.2, w + .4)
        return
    # armour: bracers, knees, greaves and boots
    p("lower", c["plate"], -w / 2 - .4, -a + .8, -w / 2 - .4, w + .8, a * .6, w + .8)
    p("lower", c["trim"], -w / 2 - .7, -a + .6, -w / 2 - .7, w + 1.4, .9, w + 1.4)
    p("lower", c["plate_d"], w / 2 - .2, -a + 1.8, -1.2, 1.4, a * .5, 2.4)
    p("thigh", c["plate_d"], -w / 2 - .5, -l * .8, -w / 2 - .5, w + 1, l * .6, w + 1)
    p("shin", c["plate"], -w / 2 - .4, -l + .6, -w / 2 - .3, w + .8, l * .72, w + 1)
    p("shin", c["plate_d"], -w / 2 - .1, -1.7, w / 2 - .5, w + .2, 3.4, 1.8)
    p("shin", c["trim"], -1, -.9, w / 2 + 1.2, 2, 1.9, .6)
    p("foot", c["plate_d"], -w / 2 - .5, -.6, -w / 2 - .7, w + 1, 1.8, w + 1.8)


def guard_armour(k, c, d):
    """A barrel of a man in a cuirass like a gate: a portcullis over a glowing yard, keys at the belt."""
    b, m, p = k.b, k.m, k.p
    h, t = d.half, d.depth
    b("hips", c["skin_d"], -h + 1, -2.4, -t + .8, 2 * h - 2, 5.4, 2 * t - 1.6)
    b("hips", c["strap"], -h + .4, .6, -t + .2, 2 * h - .8, 2, 2 * t - .4)
    b("hips", c["trim"], -2, .1, t - .4, 4, 3, 1)
    b("hips", c["glow"], -.9, .9, t + .4, 1.8, 1.4, .5)
    m("hips", c["plate"], h - 4.8, -4.4, -t + .4, 4.8, 5.2, 2 * t - .8)
    m("hips", c["plate_d"], h - 4.4, -5.6, -t + .8, 4.6, 1.6, 2 * t - 1.6)
    # keys on a ring
    b("hips", c["trim"], -h + .4, -2, t - .2, 2.6, .6, .6)
    b("hips", c["trim"], -h + .4, -3.8, t - .2, .6, 2, .6)
    b("hips", c["trim"], -h + 2.4, -3.8, t - .2, .6, 2, .6)
    b("hips", c["trim"], -h + .2, -6.4, t, .7, 2.8, .5)
    b("hips", c["trim"], -h - .4, -6.4, t, .8, .6, .5)
    b("hips", c["plate_d"], -h + 2.2, -7, t, .7, 3.4, .5)
    b("chest", c["skin_d"], -h + .6, -1.6, -t + .8, 2 * h - 1.2, 4, 2 * t - 1.2)
    b("chest", c["plate"], -h, 1, -t, 2 * h, 9.6, 2 * t)
    b("chest", c["plate_d"], -h + 1.4, 10, -t + .8, 2 * h - 2.8, 1.6, 2 * t - 1.6)
    b("chest", c["trim"], -h - .3, .6, -t - .3, 2 * h + .6, 1, 2 * t + .6)
    b("chest", c["glow"], -4, 2.4, t - .2, 8, 6.8, .6)
    for i in range(4):
        b("chest", c["plate_d"], -4.2 + i * 2.5, 2, t + .1, .9, 7.6, .9)
    for i in range(2):
        b("chest", c["plate_d"], -4.6, 3.8 + i * 2.8, t + .3, 9.2, .9, .9)
    b("chest", c["trim"], -5.2, 9, t - .2, 10.4, 1.1, 1.4)
    m("chest", c["trim"], 4.4, 2, t - .2, 1, 7.4, 1.4)
    m("chest", c["plate_d"], h - .8, 2.4, -t + 1.4, 1.4, 6, 2 * t - 2.8)
    # shoulders like the merlons of a wall
    p("upper", c["plate"], -3.6, -1.6, -4.2, 7.4, 4.8, 8.4)
    p("upper", c["plate_d"], -3.2, -3.4, -3.7, 7.4, 2.2, 7.4)
    p("upper", c["trim"], -3.8, -.4, -4.4, 7.8, .9, 8.8)
    for z in (-3.9, -.9, 2.1):
        p("upper", c["plate"], -2.8, 3, z, 5.8, 1.7, 1.8)
    b("apron", c["cloth"], -3, -8, -.4, 6, 8.4, .9)
    b("apron", c["trim"], -3.2, -8.6, -.5, 6.4, .9, 1.1)
    b("apron", c["trim"], -.9, -5.6, .3, 1.8, 2.8, .5)
    b("cape", c["cloth"], -h + 1, -9.6, -.8, 2 * h - 2, 10.2, .9)
    b("cape", c["trim"], -h + .6, -.4, -1, 2 * h - 1.2, 1.2, 1.4)
    tatters(k, c, h - 1, (3, 2, 3.4, 2.4, 2.8))


def tatters(k, c, half, lengths):
    b = k.b
    b("cape2", c["cloth"], -half, -4, -.8, 2 * half, 4.5, .85)
    w = 2 * half / len(lengths)
    for i, h in enumerate(lengths):
        b("cape2", c[("cloth_d", "cloth")[i % 2]], -half + i * w, -4 - h, -.8, w, h + .2, .8)


def headsman_armour(k, c, d):
    """Bare arms, a long leather apron, straps over the chest and trophies on a chain."""
    b, m, p = k.b, k.m, k.p
    h, t = d.half, d.depth
    b("hips", c["cloth_d"], -h + .6, -2.4, -t + .4, 2 * h - 1.2, 5.4, 2 * t - .8)
    b("hips", c["strap"], -h, .8, -t - .2, 2 * h, 2, 2 * t + .4)
    b("hips", c["trim"], -1.8, .4, t - .2, 3.6, 2.8, .9)
    m("hips", c["plate"], h - 2.6, -5.6, -t + .8, 3.2, 6.6, 2 * t - 1.6, ("z", 22.5))
    b("chest", c["skin"], -h + 1, -1.6, -t + .6, 2 * h - 2, 5, 2 * t - 1.2)
    b("chest", c["skin"], -h, 2.6, -t, 2 * h, 8, 2 * t)
    m("chest", c["soft"], .5, 5, t - .3, 5, 4.4, .8)
    m("chest", c["skin_d"], .6, 2.6, t - .4, 3.4, 1.8, .7)
    b("chest", c["skin_d"], -h + 1.4, 10.2, -t + .8, 2 * h - 2.8, 1.8, 2 * t - 1.6)
    b("chest", c["strap"], -1.1, -1.4, t - .1, 2.2, 14.4, 1.1, ("z", 45, (0, 6, t)))
    b("chest", c["strap"], -1.1, -1.4, -t - .7, 2.2, 14.4, .9, ("z", 45, (0, 6, -t)))
    b("chest", c["trim"], -1.5, 4.4, t + .5, 3, 3, .9, ("z", 45))
    b("chest", c["glow"], -.8, 5.1, t + 1.1, 1.6, 1.6, .6, ("z", 45))
    # one shoulder in iron with spikes, the other with a chain and skulls
    b("upper_r", c["plate"], -3, -2.2, -3.4, 6.4, 4.8, 6.8)
    b("upper_r", c["plate_d"], -2.4, -4, -3, 6.4, 2.2, 6)
    b("upper_r", c["trim"], -3.2, -.8, -3.6, 6.8, .9, 7.2)
    for z in (-2.4, 1):
        b("upper_r", c["claw"], 0, 2, z, 1.5, 3, 1.5, ("z", -22.5, (0, 2, z)))
        b("upper_r", "bone", 1.4, 4.4, z + .3, .9, 2, .9, ("z", -22.5, (0, 2, z)))
    b("upper_l", c["strap"], -3, -1.8, -2.9, 5.8, 3.6, 5.8)
    b("upper_l", "bone", -3.8, -.6, .6, 2.8, 2.8, 2.8)
    b("upper_l", "black", -4, .4, 1.9, .4, 1, 1)
    b("upper_l", "black", -3.4, .5, 3.2, .8, .9, .4)
    b("upper_l", "black", -2.1, .5, 3.2, .8, .9, .4)
    for i in range(4):
        b("chest", c["trim"], -h - .2 + i * .9, 8.6 - i * 1.7, t - .1 + (i % 2) * .3, 1.4, 1.4, .8)
    b("apron", c["strap"], -3.8, -11, -.4, 7.6, 11.4, 1)
    b("apron", c["cloth"], -2.6, -9.6, .4, 5.2, 9, .5)
    b("apron", c["trim"], -4, -11.6, -.5, 8, .9, 1.2)
    m("apron", c["trim"], 1.2, -7, .7, .8, 3.4, .5, ("z", 45))
    b("cape", c["cloth_d"], -h + .4, -9.6, -.8, 2 * h - .8, 10.2, .9)
    b("cape", c["strap"], -h, -.6, -1, 2 * h, 1.4, 1.4)
    tatters(k, c, h - .4, (4.4, 2, 5, 2.8, 4))


def champion_armour(k, c, d):
    """The best of his people: a fitted cuirass with a burning heart, winged shoulders and a long cape."""
    b, m, p = k.b, k.m, k.p
    h, t = d.half, d.depth
    b("hips", c["plate_d"], -h + 1.4, -2.2, -t + .6, 2 * h - 2.8, 5.4, 2 * t - 1.2)
    b("hips", c["trim"], -h + .6, .8, -t, 2 * h - 1.2, 1.7, 2 * t)
    b("hips", c["glow"], -1.2, .4, t - .3, 2.4, 2.4, .9, ("z", 45))
    for i in range(3):
        m("hips", c[("plate", "plate_d")[i % 2]], h - 3 + i * .2, -1.6 - i * 1.8, -t + .5, 3.4, 2.4, 2 * t - 1,
          ("z", 22.5))
    b("chest", c["skin_d"], -h + 1.4, -1.4, -t + .8, 2 * h - 2.8, 4, 2 * t - 1.6)
    b("chest", c["plate"], -h, 3, -t, 2 * h, 7.6, 2 * t)
    b("chest", c["plate"], -h + 1.2, 1, -t + .4, 2 * h - 2.4, 2.4, 2 * t - .8)
    m("chest", c["plate_d"], .5, 5.4, t - .2, h - 1.4, 4, 1.1)
    m("chest", c["plate_d"], .6, 1.8, t - .3, 3.6, 2.6, .8)
    b("chest", c["trim"], -h + .6, 10, -t + .2, 2 * h - 1.2, 1.4, 2 * t - .4)
    b("chest", c["trim"], -2.1, 4.7, t + .5, 4.2, 4.2, .9, ("z", 45))
    b("chest", c["glow"], -1.4, 5.4, t + 1, 2.8, 2.8, .9, ("z", 45))
    m("chest", c["trim"], 2.4, 7.6, t + .7, 3.8, .9, .6, ("z", 22.5))
    m("chest", c["trim"], h - 1, 3.4, -t - .2, 1.2, 6.8, 2 * t + .4)
    # shoulders of three plates rising like wings
    p("upper", c["plate"], -3, -2, -3.7, 6.4, 4.4, 7.4)
    p("upper", c["plate_d"], -2.6, -3.8, -3.2, 6.2, 2.2, 6.4)
    p("upper", c["trim"], -3.2, -.6, -3.9, 6.8, .9, 7.8)
    p("upper", c["plate"], .6, .6, -3, 4.4, 3.2, 6, ("z", 22.5))
    p("upper", c["trim"], 3, 1.6, -2.4, 1.3, 4.6, 4.8, ("z", -22.5))
    p("upper", c["glow"], 4, 4.6, -1.6, 1, 2.8, 3.2, ("z", -22.5))
    b("apron", c["cloth"], -2.6, -9.6, -.4, 5.2, 10, .9)
    b("apron", c["trim"], -2.8, -10.2, -.5, 5.6, .9, 1.1)
    m("apron", c["trim"], 1.9, -9.4, .2, .8, 9, .5)
    b("apron", c["glow"], -.7, -6.4, .3, 1.4, 1.4, .5, ("z", 45))
    b("cape", c["cloth"], -h, -9.6, -.8, 2 * h, 10.2, .9)
    m("cape", c["trim"], h - .8, -9.6, -1, 1, 10.2, 1.3)
    b("cape", c["trim"], -h - .2, -.4, -1.1, 2 * h + .4, 1.3, 1.6)
    b("cape", c["trim"], -1.8, -6, -1.1, 3.6, 3.6, .5, ("z", 45))
    b("cape2", c["cloth"], -h, -7, -.8, 2 * h, 7.5, .85)
    m("cape2", c["trim"], h - .8, -7, -1, 1, 7.5, 1.3)
    b("cape2", c["trim"], -h, -7.8, -1, 2 * h, 1, 1.3)


# ---------------------------------------------------------------- heads

def helmet(k, c, w=8.8, top=8.4, z=-4, d=8.8):
    """The gate guardian's: a broad brim, a nose guard, a ridge like the wall of a castle."""
    b, m = k.b, k.m
    b("head", c["plate"], -w / 2, top - 2.2, z, w, 3.2, d)
    b("head", c["trim"], -w / 2 - .6, top - 2.6, z - .6, w + 1.2, 1, d + 1.2)
    b("head", c["plate_d"], -w / 2 + 1, top + .8, z + 1, w - 2, 1.4, d - 2)
    for i in range(3):
        b("head", c["plate"], -1, top + 1.8, z + .8 + i * 2.6, 2, 1.8, 1.7)
    b("head", c["trim"], -.7, top - 4.8, z + d + .1, 1.4, 3.6, .7)
    m("head", c["plate_d"], w / 2 - .7, top - 6.4, z + 1.4, 1.2, 4.6, d - 2.6)


def hood(k, c, w=9, top=8.6, z=-4.4, d=8.6):
    """The headsman's: a deep hood with a point falling to the back; it leaves the face in shadow."""
    b, m = k.b, k.m
    b("head", c["cloth_d"], -w / 2, -.6, z, w, top, 1.4)
    m("head", c["cloth_d"], w / 2 - 1.1, -.8, z, 1.4, top + .4, d)
    b("head", c["cloth_d"], -w / 2 - .3, top - .8, z, w + .6, 1.7, d + .9)
    b("head", c["cloth_d"], -w / 2 + 1, top + .6, z - .4, w - 2, 1.4, d - 1.4)
    b("head", c["cloth_d"], -w / 2 + 2, top + .4, z - 2.6, w - 4, 2, 3)
    b("head", c["cloth_d"], -1.4, top - 1, z - 4, 2.8, 2, 2.4)
    m("head", c["trim"], w / 2 - 1.4, -.4, z + d - .1, 1.8, top - .6, .5)
    b("head", c["trim"], -w / 2 - .4, top - 1.4, z + d + .5, w + .8, .9, .6)


def crown(k, c, w=8.8, top=8, z=-4, d=8.8, plume=True):
    """The champion's: a circlet with a burning stone and a comb of plumes."""
    b, m = k.b, k.m
    b("head", c["trim"], -w / 2 - .2, top - 1.4, z - .2, w + .4, 1.5, d + .4)
    b("head", c["glow"], -1, top - 1.7, z + d, 2, 2, .8, ("z", 45))
    m("head", c["trim"], w / 2 - .4, top - 1, z + 2, 1.1, 5.4, 2.6, ("x", -22.5))
    m("head", c["glow"], w / 2 - .2, top + 3.8, z + .4, .8, 2, 1.6, ("x", -22.5))
    if plume:
        for i, h in enumerate((3.4, 4.8, 5.4, 4.6, 3)):
            b("head", c[("cloth", "trim")[i % 2]], -.9, top - .2, z + 7 - i * 2, 1.8, h, 1.9)


HAT = {GUARD: helmet, HEADSMAN: hood, CHAMPION: crown}


def eyes(k, glow, x=1.2, y=4.2, z=4.6, w=2, h=1.2):
    k.m("head", "black", x - .3, y - .3, z - .1, w + .6, h + .7, .35)
    k.m("head", glow, x, y, z + .1, w, h, .5)


def goblin(k, c, kind):
    b, m = k.b, k.m
    b("head", "skin", -4, 0, -3.6, 8, 8, 8)
    b("head", "skin_d", -3.4, 4.9, 4, 6.8, 1.3, 1.2)
    eyes(k, "eye", 1.1, 3.4)
    b("head", "skin", -1.1, 1.8, 4.2, 2.2, 2.8, 2.8)
    b("head", "skin_d", -.8, 1.4, 6.2, 1.6, 1.4, 1.2)
    b("head", "skin_d", -3.8, -1.2, .4, 7.6, 2.4, 5)
    b("head", "black", -2.8, .8, 5.1, 5.6, .7, .5)
    m("head", "bone", 1.8, .6, 5, 1, 2.4, 1)
    m("head", "skin", 3.8, 3.4, -1.4, 4.4, 2.6, 1.2, ("z", 22.5))
    m("head", "skin_d", 7, 5, -1.2, 2.8, 1.5, .8, ("z", 22.5))
    m("head", "gold", 5.4, 2.8, -1, .8, 1.6, .8)
    HAT[kind](k, c)


def jackal(k, c, kind):
    b, m = k.b, k.m
    b("head", "jackal", -3.6, 0, -3.6, 7.2, 7.8, 7.6)
    b("head", "jackal", -2, .6, 3.8, 4, 3.2, 5.4)
    b("head", "jackal", -1.7, -.7, 3.4, 3.4, 1.2, 4.8)
    b("head", "black", -1.1, 2.8, 8.9, 2.2, 1.4, .8)
    m("head", "bone", 1.1, -.2, 7.4, .6, 1.2, .6)
    m("head", "gold", 1.9, 3.4, 3.7, 1.9, .5, .6)
    eyes(k, "aqua", 1.3, 4.3, 4)
    m("head", "jackal", 1.8, 7.4, -1.8, 2.4, 6.6, 1.6)
    m("head", "tan", 2.3, 7.8, -.4, 1.4, 5, .5)
    m("head", "jackal", 2.2, 13.8, -1.6, 1.4, 1.8, 1.2)
    m("head", "gold", 1.6, 10.4, -2, 2.8, .7, 2)
    # the striped cloth of a pharaoh
    for i in range(4):
        m("head", ("lapis", "gold")[i % 2], 3.4, 5.4 - i * 2.2, -3.4, 1.7 + i * .3, 2.2, 5)
    b("head", "lapis", -4.4, -2, -4.6, 8.8, 9.6, 1.4)
    if kind == HEADSMAN:
        b("head", "gold", -4.6, 6.8, -3.8, 9.2, 1.2, 8.2)
        b("head", "black", -3.8, 6, 3.6, 7.6, 1.1, 1)
        m("head", "gold", .7, 8, 2.6, 1.2, 3.4, 1, ("z", -22.5))
        b("head", "aqua", -.9, 7.6, 4, 1.8, 1.8, .7, ("z", 45))
        return
    helmet(k, c, 8, 8) if kind == GUARD else crown(k, c, 8.2, 8, plume=False)
    if kind == CHAMPION:
        # the disc of the sun between the ears
        b("head", "sun", -2.6, 9.6, -1.4, 5.2, 5.2, 1)
        b("head", "gold", -3, 10.6, -1.6, 6, 3.2, 1.4)
        b("head", "gold", -1.6, 9.2, -1.6, 3.2, 6, 1.4)
        b("head", "sun", -1.6, 10.6, -.4, 3.2, 3.2, .8, ("z", 45))


def yeti(k, c, kind):
    b, m = k.b, k.m
    b("head", "snow", -4.6, -.6, -4, 9.2, 9, 8)
    b("head", "skin_i", -3, 1.8, 3.6, 6, 4.2, 1.2)
    eyes(k, "glow_i", 1, 4, 4.6, 1.8, 1.1)
    b("head", "skin_id", -1, 2.4, 4.6, 2, 1.4, .7)
    b("head", "snow_d", -3.8, -2.4, 1.6, 7.6, 3.4, 3.8)
    b("head", "snow", -2.6, -4.4, 2, 5.2, 2.6, 2.8)
    m("head", "bone", 1.5, 1, 5, .9, 2, .9)
    m("head", "snow_d", 4, .4, -2, 1.6, 5, 4)
    # horns of ice, longer the higher he stands
    for i, (x, y, w) in enumerate(((4.2, 6.6, 2.6), (6.2, 7.4, 2.2), (7.4, 9.2, 1.8), (7.8, 11.2 + (kind == CHAMPION), 1.2))):
        m("head", ("skin_id", "ice", "ice", "glow_i")[i], x, y, -1.2, w, 2.6 if i else 2.2, 2.2 - i * .3)
    HAT[kind](k, c, 9.4)


def shark(k, c, kind):
    b, m = k.b, k.m
    b("head", "shark", -4, .6, -4, 8, 7, 8.4)
    b("head", "shark", -3, 2.6, 4.2, 6, 4, 3.6)
    b("head", "shark", -2, 3.6, 7.4, 4, 2.4, 1.8)
    b("head", "pearl", -3.6, -.8, -3, 7.2, 1.8, 7.4)
    b("head", "mouth", -2.9, 1, 4, 5.8, 1.7, 2.6)
    b("head", "pearl", -3, -.4, 4, 6, 1.2, 3)
    for i in range(4):
        b("head", "bone", -2.6 + i * 1.45, 1.6, 6.2, .8, 1.2, .6)
        b("head", "bone", -2.2 + i * 1.3, .7, 6.4, .7, 1, .6)
    m("head", "black", 2.9, 4.4, 4.4, .6, 1.5, 1.5)
    m("head", "aqua", 3.1, 4.8, 4.7, .6, .8, 1)
    for i in range(3):
        m("head", "deep_d", 3.8, 1.8, -2.8 + i * 1.6, .5, 2.8, .7)
    if kind == GUARD:
        helmet(k, c, 8.8, 8)
    elif kind == HEADSMAN:
        hood(k, c, 9, 8)
        # the light of an angler fish
        b("head", "deep_d", -.4, 9, 2.6, .8, 4, .8)
        b("head", "deep_d", -.4, 12.4, 2.6, .8, .8, 4.4)
        b("head", "aqua", -1, 10.6, 6.2, 2, 2, 2)
    else:
        crown(k, c, 8.6, 8, plume=False)
        for i, (y, h) in enumerate(((7.4, 3), (7.4, 5.2), (7.4, 6.6))):
            b("head", ("fin", "shark", "shark")[i], -.7, y, 1.6 - i * 2.2, 1.4, h, 2.3)
        for x, h in ((3.4, 3.4), (1.7, 2.4)):
            m("head", "coral", x, 8, 2.8, 1, h, 1)


def sporeling(k, c, kind):
    b, m = k.b, k.m
    b("head", "stalk", -3.6, -.4, -3.4, 7.2, 7, 7)
    eyes(k, "spore", 1, 3, 3.6, 1.8, 1.6)
    b("head", "black", -1.6, .8, 3.5, 3.2, 1, .4)
    for i in range(5):
        b("head", "moss", -3.2 + i * 1.3, -1.4 - (i % 2) * .8 - (i == 2), 2.8, 1.2, 2.4 + (i % 2) * .8, 1)
    cap, r = {GUARD: ("cap", 7.6), HEADSMAN: ("cap_v", 6), CHAMPION: ("cap", 6.6)}[kind]
    b("head", "gill", -r + .8, 5.8, -r + .8, 2 * r - 1.6, 1.2, 2 * r - 1.6)
    b("head", cap, -r, 6.6, -r + 1, 2 * r, 2.6, 2 * r - 2)
    b("head", cap, -r + 1, 6.6, -r, 2 * r - 2, 2.6, 2 * r)
    b("head", cap, -r + 1.6, 9, -r + 1.6, 2 * r - 3.2, 2, 2 * r - 3.2)
    if kind == GUARD:
        b("head", c["plate"], -r - .3, 6.8, -1.6, 2 * r + .6, 1.4, 3.2)
        b("head", "moss", -4, 10.8, -4, 6, 1, 5)
        b("head", "iron", -1, 9.4, -r, 2, 2.4, 2 * r)
    elif kind == HEADSMAN:
        # a tall bent cap with a point, like a hood
        b("head", cap, -3.4, 10.8, -4.2, 6.8, 2.8, 6)
        b("head", cap, -2.2, 13, -5.6, 4.4, 2.4, 4.6)
        b("head", cap, -1.2, 14, -7.8, 2.4, 2, 3)
        b("head", "spore", -.6, 13.2, -8.8, 1.2, 1.2, 1.2)
        for x, l in ((-4.6, 3), (4, 4.2)):
            b("head", "moss_d", x, 5.8 - l, 3.6, .8, l, .8)
    else:
        b("head", cap, -3, 10.8, -3, 6, 1.8, 6)
        b("head", "gold", -r - .3, 6.2, -r + .8, 2 * r + .6, .9, 2 * r - 1.6)
        for x, z, h in ((-3, 2.4, 3), (0, 3.4, 4.4), (3, 2.4, 3), (4, -1.6, 2.6), (-4, -1.6, 2.6)):
            b("head", "spore", x - .6, 10.4, z - .6, 1.2, h, 1.2)
            b("head", "cap_v", x - 1.1, 10 + h, z - 1.1, 2.2, 1.2, 2.2)


def fiend(k, c, kind):
    b, m = k.b, k.m
    b("head", "imp", -4, 0, -3.6, 8, 7.8, 7.8)
    b("head", "imp_d", -3.6, 5, 3.8, 7.2, 1.4, 1.2)
    eyes(k, "fire", 1, 3.6, 4.3)
    b("head", "imp_d", -.8, 2.4, 4.2, 1.6, 1.6, 1.2)
    b("head", "basalt_d", -4.2, -1.6, .6, 8.4, 2.8, 5)
    b("head", "magma", -2.8, .8, 4.4, 5.6, .9, .8)
    for i in range(3):
        b("head", "bone", -2.4 + i * 1.9, 1, 5, 1, 1.4, .8)
    m("head", "imp_d", 3.8, 2.8, -1, 3, 1.8, 1, ("z", 22.5))
    # horns of a ram for the guard, straight ones for the headsman, a crown of fire for the champion
    if kind == GUARD:
        for x, y, z, w, h, d in ((4, 5.6, -2, 3, 2.8, 3), (6, 4.2, -.6, 2.4, 3.4, 2.8), (6, 2.4, 1.6, 2, 2.4, 2.8),
                                 (5.8, 2.6, 4, 1.4, 1.6, 2)):
            m("head", "black", x, y, z, w, h, d)
        helmet(k, c, 8.6, 8)
    else:
        for i, (x, y, w, h) in enumerate(((3, 7, 2.4, 3), (3.9, 9.4, 1.9, 3), (4.4, 11.8, 1.3, 2.6))):
            m("head", ("black", "black", "magma")[i], x, y, -.6 + i * .3, w, h, w)
        if kind == HEADSMAN:
            hood(k, c, 8.8, 7.8)
        else:
            crown(k, c, 8.6, 8, plume=False)
            for x, z, h in ((-2, 2, 3), (0, 2.4, 4.6), (2, 2, 3), (-1.4, -1, 5.4), (1.4, -1, 5), (0, -3, 4)):
                b("head", "fire", x - .8, 7.6, z - .8, 1.6, h, 1.6)
                b("head", "eye", x - .4, 7.4 + h, z - .4, .8, 1.2, .8)


def grove(k, c, kind):
    b, m = k.b, k.m
    if kind == GUARD:
        # a panda
        b("head", "cream", -4.8, -.4, -3.8, 9.6, 8, 8)
        b("head", "cream", -2.2, 0, 4, 4.4, 3, 2.2)
        b("head", "black", -1, 1.9, 5.8, 2, 1.2, .8)
        b("head", "black", -.8, .6, 6, 1.6, .5, .4)
        m("head", "coal", 1.2, 2.8, 4, 2.7, 2.9, .5)
        m("head", "foxfire", 1.7, 3.7, 4.4, 1.2, 1.2, .4)
        m("head", "coal", 3.4, 6.4, -1.6, 3.2, 3.2, 2)
        helmet(k, c, 7.4, 8.4, -3.4, 7.6)
        return
    if kind == HEADSMAN:
        # a frog under a wide straw hat
        b("head", "frog", -4.8, -.4, -3.6, 9.6, 5.4, 8)
        b("head", "belly", -4.4, -1.2, -3, 8.8, 1.8, 7.8)
        b("head", "mouth", -4, .6, 4.3, 8, .6, .4)
        m("head", "frog", 2, 4.4, 1, 2.8, 2.8, 3)
        m("head", "eye", 2.3, 4.9, 3.8, 2.2, 1.6, .5)
        m("head", "black", 3.1, 5, 4.2, .6, 1.4, .4)
        for i, r in enumerate((7.6, 6, 4.4, 2.6)):
            b("head", "straw", -r, 7 + i * 1.3, -r - .4, 2 * r, 1.4, 2 * r)
        b("head", "cloth", -4.6, 8.4, -5, 9.2, .8, 9.2)
        for x in (-6.6, 6):
            b("head", "foxfire", x, 4.4, 3, .8, 2.6, .8)
        return
    # a fox in the helmet of a samurai
    b("head", "cream_d", -3.8, 0, -3.4, 7.6, 7.4, 7.4)
    b("head", "cream", -3.4, -.4, 2, 6.8, 3.4, 2.4)
    b("head", "cream", -1.6, .4, 4.2, 3.2, 2.4, 3.8)
    b("head", "black", -.8, 2, 7.8, 1.6, 1.1, .7)
    eyes(k, "foxfire", 1.3, 3.8, 4, 1.9, 1)
    m("head", "cream_d", 2, 7, -2.4, 2.8, 4.4, 1.6)
    m("head", "coal", 2.4, 10.8, -2.2, 1.8, 2, 1.2)
    b("head", "jade_d", -4.2, 5.8, -4, 8.4, 2.4, 8.4)
    b("head", "gold", -4.6, 5.4, -4.4, 9.2, .8, 9.2)
    b("head", "jade", -3, 8, -3, 6, 1.4, 6.4)
    for i in range(3):
        m("head", ("jade", "jade_d")[i % 2], 3.8 + i * .5, 4 - i * 2, -4.2, 1.2, 2.2, 6.4)
    b("head", "jade_d", -4.6, -1.4, -5, 9.2, 7, 1.2)
    for i, (x, y) in enumerate(((.6, 8), (2, 9.4), (3.2, 11.2), (3.8, 13))):
        m("head", "gold", x, y, 3.8, 1.8 - i * .2, 2.2, .8)
    b("head", "foxfire", -1, 7.4, 4.2, 2, 2, .8, ("z", 45))


def golem(k, c, kind):
    b, m = k.b, k.m
    b("head", "rock", -4.2, 0, -3.8, 8.4, 7.4, 8)
    b("head", "rock_d", -4.8, 4.8, -3.4, 9.6, 2, 8.2)
    b("head", "rock_d", -3.6, -1.2, .4, 7.2, 2.6, 4.6)
    eyes(k, "glow_a", .9, 3, 4.2, 2.3, 1.3)
    b("head", "prism", -.6, 1.2, 4.1, 1.2, 2.2, .8)
    m("head", "ame_d", 3.8, 1, -2, 1.4, 3.4, 3.4)
    n = {GUARD: ((-2.6, 0, 3), (0, -1, 4.4), (2.6, .4, 3)),
         HEADSMAN: ((0, 1.6, 3), (0, -1, 5), (0, -3.4, 3.4)),
         CHAMPION: ((-3.6, 1, 4), (-1.8, 2, 6), (0, 2.4, 8), (1.8, 2, 6), (3.6, 1, 4))}[kind]
    for x, z, h in n:
        b("head", "ame", x - 1.1, 6.6, z - 1.1, 2.2, h, 2.2, ("z", 0 if abs(x) < 2 else -22.5 if x > 0 else 22.5))
        if abs(x) < 2:
            b("head", "glow_a", x - .6, 6.4 + h, z - .6, 1.2, 1.4, 1.2)
    if kind == GUARD:
        b("head", "iron_d", -5, 5.4, -4.2, 10, 1.4, 9.2)
        b("head", "prism", -.7, 2.6, 4.6, 1.4, 3.4, .9)
    elif kind == HEADSMAN:
        b("head", c["cloth"], -4.8, -.6, -4.6, 9.6, 8.6, 1.4)
        m("head", c["cloth"], 3.9, -.8, -4.6, 1.3, 9, 8.2)
        b("head", c["cloth"], -4.9, 7, -4.6, 9.8, 1.4, 9.6)
        b("head", "prism", -5, 6.4, 4.6, 10, .8, .6)
    else:
        b("head", "prism", -4.6, 6, -4.2, 9.2, 1.3, 8.8)


def eagle(k, c, kind):
    b, m = k.b, k.m
    white = {GUARD: "cloud", HEADSMAN: "feather_d", CHAMPION: "snow"}[kind]
    b("head", white, -3.8, 0, -3.8, 7.6, 7.6, 7.8)
    b("head", white, -4.4, -2, -4.2, 8.8, 3, 8)
    for i in range(4):
        b("head", white, -4.2 + i * 2.2, -3.4 - i % 2, 3, 1.8, 2.6, .9)
    b("head", "beak", -1.6, 1.8, 3.8, 3.2, 2.8, 3)
    b("head", "beak", -1.2, 1.4, 6.6, 2.4, 2.8, 1.4)
    b("head", "beak", -.8, .2, 7.2, 1.6, 1.8, .9)
    b("head", "beak", -1.3, .6, 3.8, 2.6, 1, 2.2)
    m("head", "feather_d", 1.2, 5, 3.4, 3, 1, 1.4, ("z", 22.5))
    eyes(k, "bolt", 1.6, 3.6, 4, 1.6, 1.3)
    if kind == GUARD:
        helmet(k, c, 8.4, 7.8)
        for i in range(3):
            m("head", "feather", 4, 5 + i * 1.6, -2.4 - i, .9, 1.5, 4 + i * 1.2)
    elif kind == HEADSMAN:
        # an owl's tufts through the hood
        hood(k, c, 8.8, 7.6)
        m("head", "feather", 2.4, 8.6, 1.6, 2, 3.8, 1.4, ("z", -22.5))
    else:
        crown(k, c, 8.2, 7.8, plume=False)
        for i in range(5):
            b("head", ("feather", "bolt")[i % 2], -.8, 7.4 + i * .3, 1.4 - i * 1.9, 1.6, 3 + (i < 3) * i * .9, 2, ("x", -22.5))


def voidling(k, c, kind):
    b, m = k.b, k.m
    b("head", "black", -3.6, 0, -3.4, 7.2, 7.4, 7.2)
    eyes(k, "star", .9, 3.6, 3.8, 2.3, 1.1)
    if kind == HEADSMAN:
        b("head", "bone", -3, .2, 3.2, 6, 6.2, 1.2)
        m("head", "black", .6, 2.8, 4.2, 2, 2.2, .5)
        m("head", "star", 1, 3.4, 4.5, 1.1, 1.1, .5)
        b("head", "black", -.5, 1.8, 4.2, 1, 1, .4)
        for i in range(4):
            b("head", "black", -2.2 + i * 1.3, .2, 4.2, .4, 1.2, .4)
        hood(k, c)
        return
    b("head", "night_d", -4, -.6, -3.8, 8, 3.6, 8.2)
    b("head", "night", -4.2, 5.4, -4, 8.4, 3, 8.4)
    b("head", "star", -.5, .4, 4.3, 1, 2.8, .5)
    m("head", "night", 3.4, -.8, -3.6, 1.2, 7, 7.6)
    if kind == GUARD:
        helmet(k, c, 8.8, 8.2)
        m("head", "moon", 4.4, 6, -1.4, 2.6, 2, 2)
        m("head", "moon", 6, 7.4, -1.2, 1.6, 3.6, 1.6)
        return
    b("head", "moon", -4.4, 5, -4.2, 8.8, 1, 8.8)
    # a crescent over the brow and a ring of stars behind the head
    for i, (x, y) in enumerate(((0, 8), (2, 8.8), (3.6, 10.4), (4.4, 12.6), (4.2, 14.8))):
        m("head", "moon" if i < 4 else "star", x, y, 1.6, 2.2 - i * .2, 2.4, 1.2)
    b("head", "star", -1.2, 11.6, 1.6, 2.4, 2.4, 1.2, ("z", 45))
    for x, y in ((6.4, 4), (7.4, 8), (6.6, 12)):
        m("head", "glow_v", x, y, -3.6, 1.5, 1.5, .8, ("z", 45))


HEAD = [goblin, jackal, yeti, shark, sporeling, fiend, grove, golem, eagle, voidling]


# ---------------------------------------------------------------- tails, wings and what grows on them

def tail(k, segments, d):
    """A tail of two links; each segment is (link, material, x, y, z, w, h, d)."""
    k.bone("tail", "hips", 0, 0, -d.depth + .6)
    k.bone("tail2", "tail", 0, 0, -6.6)
    for s in segments:
        k.b(*s)


def extras(k, c, d, zone, kind):
    b, m, p = k.b, k.m, k.p
    h, t = d.half, d.depth
    if zone == GOBLINS and kind != HEADSMAN:
        b("chest", "fur", -h - .6, 9.4, -t - .6, 2 * h + 1.2, 2.2, 2 * t - 1)
        m("chest", "fur_l", h - 3, 8.2, -t - .8, 3.4, 1.6, 2 * t - 2)
    elif zone == DUNES:
        tail(k, [("tail", "jackal", -1.1, -1.1, -7, 2.2, 2.2, 7.4), ("tail2", "jackal", -1.4, -1.4, -6, 2.8, 2.8, 6.4),
                 ("tail2", "gold", -1.6, -1.6, -1, 3.2, 3.2, 1.1), ("tail2", "jackal", -.8, -.8, -8, 1.6, 1.6, 2.2)], d)
        b("chest", "gold", -h - .2, 8.6, t - 1.2, 2 * h + .4, 1.6, 2)
        for i in range(5):
            b("chest", ("lapis", "aqua")[i % 2], -5.6 + i * 2.4, 8.9, t + .6, 1.6, 1.1, .5)
    elif zone == FROST:
        b("chest", "snow", -h - .8, 8.8, -t - .8, 2 * h + 1.6, 3, 2 * t + .6)
        for i in range(6):
            b("chest", ("snow_d", "snow")[i % 2], -h + i * h / 3, 7.2 - i % 2, t - .2, h / 3 - .2, 2.4 + i % 2, 1.2)
        for x, z, l in ((3.6, 2.4, 3), (3.6, -1.4, 4.2), (3.6, -3.4, 2.2)):
            p("upper", "ice", x - .8, -1.6 - l, z, 1.2, l, 1.2)
        p("lower", "snow", -3, -2.4, -3, 6, 3.2, 6)
    elif zone == REEF:
        tail(k, [("tail", "shark", -2.2, -2, -7, 4.4, 4, 7.4), ("tail2", "shark", -1.4, -1.4, -5, 2.8, 2.8, 5.4),
                 ("tail2", "shark", -.6, .4, -8, 1.2, 6, 3.4), ("tail2", "deep_d", -.6, -4.4, -7.4, 1.2, 5, 2.8)], d)
        p("lower", "fin", 2.4, -5.6, -3.4, .9, 5, 3)
        b("cape", "fin", -.6, -5, -4.4, 1.2, 5.4, 4)
        for x, y, l in ((-3, 10, 3), (3.4, 9.6, 4.4)):
            b("chest", "coral", x, y, -t - .6, 1.4, l, 1.4)
            b("chest", "coral", x + 1, y + l - 1.6, -t - .4, 1.8, 1, 1)
    elif zone == SPORES:
        for x, y, z, r in ((-6, 11, -3, 2.4), (5.6, 10.8, -3.4, 1.9), (3.4, 10.8, -4.4, 1.3)):
            b("chest", "stalk", x - .7, y - .6, z - .7, 1.4, 2.4, 1.4)
            b("chest", "cap", x - r, y + 1.4, z - r, 2 * r, 1.5, 2 * r)
            b("chest", "cap", x - r + .7, y + 2.6, z - r + .7, 2 * r - 1.4, .9, 2 * r - 1.4)
        p("shin", "moss", -2.9, -3.4, -2.9, 5.8, 1.6, 5.9)
        p("upper", "moss", -3.2, 2, -3.6, 5, 1.3, 6)
        for x, l in ((-4, 3), (3, 4.4), (5.4, 2.6)):
            b("chest", "moss", x, 2.6 - l, t, 1.2, l, .9)
    elif zone == FORGE:
        tail(k, [("tail", "imp_d", -1, -1, -7, 2, 2, 7.4), ("tail2", "imp_d", -.8, -.8, -5, 1.6, 1.6, 5.4),
                 ("tail2", "black", -1.8, -.6, -6.6, 3.6, 1.2, 2.2), ("tail2", "magma", -1, -.5, -8, 2, 1, 1.6)], d)
        for x, h2 in ((3.4, 4.4), (5.6, 3)):
            m("chest", "basalt_d", x - 1.1, 9.6, -t - 1.4, 2.4, h2, 2.4)
            m("chest", "magma", x - .6, 9.4 + h2, -t - .9, 1.4, .6, 1.4)
    elif zone == GROVE:
        p("upper", ("jade_d", "straw", "jade")[kind - 1], 3.2, -5.4, -3.2, .9, 6, 6.4)
        if kind == CHAMPION:
            tail(k, [("tail", "cream_d", -1.5, -1.5, -7, 3, 3, 7.4), ("tail2", "cream_d", -2.4, -2.4, -5.6, 4.8, 4.8, 6),
                     ("tail2", "cream", -1.7, -1.7, -9, 3.4, 3.4, 3.6)], d)
        elif kind == GUARD:
            for x in (-4.4, -1.4, 2):
                b("cape", "bamboo", x, -9, -2.6, 2, 13 + (x == -1.4) * 2, 2)
            b("cape", "straw", -5, -3, -2.8, 9.6, 1.2, 2.4)
    elif zone == CAVERNS:
        for x, y, h2, w, a in ((h - 2, 8, 6, 2.4, -22.5), (h - 5, 8.6, 5, 2, -22.5)):
            m("chest", "ame", x, y, -t - .4, w, h2, w, ("z", a))
            m("chest", "glow_a", x + w * .25, y + h2 - .4, -t - .4 + w * .25, w / 2, 1.6, w / 2, ("z", a, (x + w / 2, y + h2 / 2, -t)))
        p("lower", "ame", 1.8, -5, -1, 2, 4, 2, ("z", -22.5))
        p("upper", "ame_d", 1, 2.4, -1.6, 2, 2.8, 2, ("z", -22.5))
    elif zone == GALES:
        k.pair("wing", "chest", 3.4, 8, -t - .4)
        k.pair("tip", "wing", 9.4, 1.4, 0)
        p("wing", "feather_d", -.6, -1.4, -1.2, 10.4, 2.8, 1.8)
        for i in range(5):
            p("wing", ("feather", "feather_d")[i % 2], .2 + i * 2, -7.4 - i * .7, -.7 - (i % 2) * .3, 2.1, 7 + i * .7, .8)
        p("wing", "cloud", -.2, -3.6, -.2, 9.6, 2.6, .7)
        p("tip", "feather_d", -.6, -1.2, -1, 7, 2.2, 1.5)
        for i in range(4):
            p("tip", ("feather_d", "feather")[i % 2], .1 + i * 1.7, -11 + i * 1.8, -.7 - (i % 2) * .3, 1.8, 11 - i * 1.8, .7)
        p("tip", c["glow"], 5.4, -.6, -1.2, 1.4, 1, 1.9)
    elif zone == RUINS:
        for i in range(4):
            m("chest", ("glow_v", "star")[i % 2], h - .4 + i * .5, 1.6 + i * 2.4, -t - 1.4, 1, 1, 1, ("z", 45))
        p("lower", "glow_v", -2.9, -3.2, -2.9, 5.8, .6, 5.8)
        p("shin", "glow_v", -2.9, -4.4, -2.8, 5.8, .6, 5.9)


# ---------------------------------------------------------------- weapons

def haft(k, bone, mat, start, end, wrap=None, w=1.3):
    k.b(bone, mat, -w / 2, -w / 2, start, w, w, end - start)
    if wrap:
        for z in (start, -.6, end - 3):
            k.b(bone, wrap, -w / 2 - .25, -w / 2 - .25, z, w + .5, w + .5, 1.1)


def maul(k, c, face, side, band, z=9, w=6, h=9, d=6.4):
    """A hammer: the head lies across the haft; it strikes with the end at -y."""
    b = k.b
    b("main", side, -w / 2, -h / 2, z, w, h, d)
    b("main", band, -w / 2 - .4, -h / 2 + 1.6, z - .4, w + .8, 1.2, d + .8)
    b("main", band, -w / 2 - .4, h / 2 - 2.8, z - .4, w + .8, 1.2, d + .8)
    b("main", face, -w / 2 + .7, -h / 2 - .9, z + .7, w - 1.4, 1.2, d - 1.4)
    b("main", face, -w / 2 + .7, h / 2 - .3, z + .7, w - 1.4, 1.2, d - 1.4)
    b("main", band, -1.2, -1.2, z + d - .2, 2.4, 2.4, 1.4)


def axe(k, edge, body, z, size=1., back=True, glow=None):
    """A bearded axe: the blade grows wider towards its edge; ``back`` gives it a second one."""
    b = k.b
    for s in (-1, 1) if back else (-1,):
        def part(mat, y0, y1, z0, z1, w):
            y0, y1 = y0 * size, y1 * size
            b("main", mat, -w / 2, min(s * y0, s * y1), z + z0 * size, w, abs(y1 - y0), (z1 - z0) * size)
        part(body, .4, 3.4, -2, 2.4, 1.6)
        part(edge, 3, 5.8, -3.4, 3.4, 1.1)
        part(edge, 5.4, 7.6, -5, 4.8, .9)
        part(edge, 7.4, 8.6, -4, 3.8, .6)
        if glow:
            part(glow, 1.6, 4.4, -.8, 1, 1.9)
    b("main", body, -1.3, -1.3, z - 2.6 * size, 2.6, 2.6, 5.4 * size)


def sword(k, bone, edge, core, guard, length, w=3, start=2.4, tip=True, grip="leather"):
    """A straight blade in three widths; ``core`` runs down its middle."""
    b = k.b
    b(bone, grip, -.65, -.65, -3, 1.3, 1.3, 5.6)
    b(bone, guard, -.9, -.9, -4.2, 1.8, 1.8, 1.4)
    b(bone, guard, -1, -w / 2 - 1.4, start, 2, w + 2.8, 1.3)
    b(bone, edge, -.45, -w / 2, start + 1, .9, w, length * .7)
    b(bone, edge, -.42, -w / 2 + .3, start + 1 + length * .7, .84, w - .7, length * .2)
    if tip:
        b(bone, edge, -.38, -w / 2 + .4, start + 1 + length * .9, .76, w / 2, length * .12)
    if core:
        b(bone, core, -.6, -w * .16, start + 1.2, 1.2, w * .32, length * .62)


def both(draw):
    draw("main")
    draw("off")


def scythe(k, edge, body, z, glow=None):
    b = k.b
    b("main", body, -1.2, -1.4, z - 1.6, 2.4, 3, 3.4)
    for i, (y, h, dz, d) in enumerate(((-4.4, 4, 0, 3), (-8, 4, -.8, 2.8), (-11.2, 3.6, -2.2, 2.6), (-13.8, 3, -4, 2.2),
                                       (-15.4, 2.2, -5.6, 1.6))):
        b("main", edge, -.45, y, z + dz - 1, .9, h, d)
        if glow and i < 4:
            b("main", glow, -.6, y + .2, z + dz + d - 1.6, 1.2, h - .4, .7)
    b("main", body, -.6, 1.4, z - .6, 1.2, 3.2, 1.4)


def weapon(k, c, zone, kind):
    b = k.b
    if kind == GUARD:
        haft(k, "main", c["haft"], -5, 13, c["trim"])
        if zone == GOBLINS:
            b("main", "wood", -2, -2, 6, 4, 4, 9)
            b("main", "wood", -2.6, -2.6, 9, 5.2, 5.2, 5.6)
            b("main", "iron", -2.8, -2.8, 8.4, 5.6, 5.6, 1)
            b("main", "iron", -2.8, -2.8, 13.4, 5.6, 5.6, 1)
            for z in (10.4, 12):
                for s in (-1, 1):
                    b("main", "bone", s * 3.2 - 1.2, -.6, z, 2.4, 1.2, 1)
                    b("main", "bone", -.6, s * 3.2 - 1.2, z - .4, 1.2, 2.4, 1)
        elif zone == DUNES:
            b("main", "gold", -2, -2, 9, 4, 4, 4)
            for a in (0, 45):
                b("main", "gold", -.8, -5, 9.8, 1.6, 10, 2.4, ("z", a))
                b("main", "gold", -5, -.8, 9.8, 10, 1.6, 2.4, ("z", a))
            b("main", "sun", -2.6, -2.6, 10.2, 5.2, 5.2, 4)
        elif zone == FROST:
            maul(k, c, "glow_i", "ice", "iron_d", 8, 6.4, 10, 6.6)
            for y in (-3, 1.4):
                b("main", "ice", -1, y, 14, 2, 1.8, 3)
        elif zone == REEF:
            # an anchor
            b("main", "iron", -1, -1, 6, 2, 2, 11)
            b("main", "iron", -.9, -6.4, 15, 1.8, 12.8, 2.4)
            for s in (-1, 1):
                b("main", "iron", -.9, s * 6 - 1.2, 11.6, 1.8, 2.4, 4.4)
                b("main", "iron_d", -1.6, s * 6.4 - 1.4, 9.8, 3.2, 2.8, 2.4)
            b("main", "gold", -.8, -3, 5.4, 1.6, 6, 1.5)
            b("main", "reef", -1.2, 2.4, 14.6, 2.4, 2, 3)
            b("main", "coral", .6, -3, 14.4, 1.4, 1.6, 1.8)
        elif zone == SPORES:
            b("main", "stalk", -1.8, -1.8, 5, 3.6, 3.6, 6)
            b("main", "gill", -4.6, -4.6, 9.8, 9.2, 9.2, .9)
            b("main", "cap", -5.4, -4.4, 10.4, 10.8, 8.8, 2.8)
            b("main", "cap", -4.4, -5.4, 10.4, 8.8, 10.8, 2.8)
            b("main", "cap", -3.8, -3.8, 13, 7.6, 7.6, 2)
            b("main", "spore", -1, -1, 14.6, 2, 2, 1.2)
        elif zone == FORGE:
            maul(k, c, "magma", "basalt", "iron_d", 8, 6.6, 10, 6.6)
            b("main", "magma", -3.5, -1, 10, 7, 2, 2.6)
        elif zone == GROVE:
            b("main", "jade_d", -2.2, -2.2, 5, 4.4, 4.4, 11)
            for i in range(3):
                b("main", "gold", -2.5, -2.5, 5.4 + i * 3.8, 5, 5, .9)
                for s in (-1, 1):
                    b("main", "jade", s * 2.5 - .8, -.8, 7.2 + i * 3.4, 1.6, 1.6, 1.4)
                    b("main", "jade", -.8, s * 2.5 - .8, 7.2 + i * 3.4, 1.6, 1.6, 1.4)
            b("main", "foxfire", -1.2, -1.2, 15.6, 2.4, 2.4, 1.2)
        elif zone == CAVERNS:
            b("main", "rock", -3.8, -4.6, 8, 7.6, 9.2, 7)
            b("main", "rock_d", -4.2, -3.4, 9, 8.4, 6.8, 5)
            b("main", "ame", -2.6, -6, 9.2, 5.2, 1.8, 4.6)
            for x, z in ((-1.8, 9.4), (.4, 11), (-.8, 12.4)):
                b("main", "glow_a", x, -7.4, z, 1.4, 2.2, 1.4)
            b("main", "ame", -1.6, 4.2, 10, 3.2, 2.8, 3)
        elif zone == GALES:
            maul(k, c, "bolt", "iron", "gold", 8, 6, 11, 6)
            b("main", "bolt", -3.2, -.7, 9.2, 6.4, 1.4, 3.6, ("x", 45))
        else:
            b("main", "night", -2.8, -2.8, 9, 5.6, 5.6, 5.6)
            b("main", "star", -2.2, -2.2, 9.6, 4.4, 4.4, 4.4, ("z", 45))
            for s in (-1, 1):
                b("main", "moon", s * 4 - 1.4, -.7, 11, 2.8, 1.4, 1.5)
                b("main", "moon", -.7, s * 4 - 1.4, 11, 1.4, 2.8, 1.5)
            b("main", "moon", -.7, -.7, 14.2, 1.4, 1.4, 3)
        return
    if kind == HEADSMAN:
        haft(k, "main", c["haft"], -11, 15, c["trim"], 1.4)
        b("main", c["trim"], -1, -1, -12.4, 2, 2, 1.8)
        if zone == GOBLINS:
            axe(k, "blade", "iron_d", 13, 1.05, False)
            b("main", "iron", -.8, 1, 12, 1.6, 3.6, 2.2)
            b("main", "bone", -1.4, -1.4, 17, 2.8, 2.8, 2.4)
            b("main", "cloth", -1, -1, 8.6, 2, 2, 1.6)
        elif zone == DUNES:
            axe(k, "gold", "lapis_d", 13, 1, False, "aqua")
            b("main", "gold", -.8, 1, 11.4, 1.6, 4, 3)
            b("main", "sun", -1.2, -1.2, 16.6, 2.4, 2.4, 2.4, ("x", 45))
        elif zone == FROST:
            axe(k, "ice", "iron_d", 13, 1, True, "glow_i")
            b("main", "ice", -.8, -.8, 15.6, 1.6, 1.6, 5)
        elif zone == REEF:
            # a sawfish for a sword
            b("main", "shark", -1.6, -1.6, 3.6, 3.2, 3.2, 3)
            b("main", "pearl", -.8, -2.2, 6, 1.6, 4.4, 14)
            b("main", "pearl", -.7, -1.5, 19.8, 1.4, 3, 2)
            for i in range(6):
                for s in (-1, 1):
                    b("main", "bone", -.4, s * 2.9 - .9, 7 + i * 2.2, .8, 1.8, 1)
        elif zone == SPORES:
            scythe(k, "bone", "bark", 14, "spore")
            b("main", "cap_v", -1.8, .4, 14.6, 3.6, 3, 2)
            for z in (3, 8):
                b("main", "moss", -1, -2.6, z, 2, 2.4, 1.4)
        elif zone == FORGE:
            # a slab of a cleaver
            b("main", "basalt_d", -.9, -5.4, 5, 1.8, 7, 15.6)
            b("main", "magma", -.6, -6.6, 5.6, 1.2, 1.5, 14.4)
            b("main", "magma", -1.05, -2.6, 7, 2.1, 1.2, 10)
            b("main", "basalt", -1.2, 1.2, 4.6, 2.4, 1.4, 15)
            b("main", "basalt_d", -.8, -3.6, 20.4, 1.6, 5, 2)
        elif zone == GROVE:
            # a curved sword on a long handle
            b("main", "gold", -1.6, -1.8, 4.6, 3.2, 3.6, .9)
            for i, y in enumerate((-1.2, -1.2, -.9, -.4, .3)):
                b("main", "blade", -.45, y, 5.4 + i * 3.4, .9, 2.4 if i < 4 else 1.7, 3.5)
                b("main", "foxfire", -.3, y - .5, 5.4 + i * 3.4, .6, .8, 3.5)
        elif zone == CAVERNS:
            axe(k, "ame", "rock_d", 13, 1.05, True, "glow_a")
            b("main", "prism", -.9, -.9, 15.6, 1.8, 1.8, 4.6)
        elif zone == GALES:
            axe(k, "blade", "gold", 13, .95, False, "bolt")
            b("main", "bolt", -.6, -1, 15.4, 1.2, 2, 6)
            for i in range(3):
                b("main", ("feather", "cloud")[i % 2], -.4, 1 + i * .5, 7 + i * 1.8, .8, 3 + i, 1.8)
        else:
            scythe(k, "moon", "night", 14, "glow_v")
            b("main", "star", -1, -1, 15.6, 2, 2, 2, ("x", 45))
        return

    def pair(bone):
        if zone == GOBLINS:
            sword(k, bone, "blade", None, "gold", 11, 4.4, tip=False)
            b(bone, "iron", -.6, 1, 3.6, 1.2, 1.6, 9)
            b(bone, "cloth", -.8, -.8, -6.4, 1.6, 1.6, 2.4)
        elif zone == DUNES:
            sword(k, bone, "blade", "aqua", "gold", 6, 2, tip=False, grip="lapis_d")
            for y, z, h, d in ((-2.4, 8, 2.4, 3), (-3.4, 10, 2.2, 4), (-2.8, 13.4, 2.4, 2.6), (-1.4, 15.4, 2.2, 2)):
                b(bone, "gold", -.5, y, z, 1, h, d)
        elif zone == FROST:
            haft(k, bone, "bark", -4, 11, "iron_d", 1.2)
            for y0, h, z, d, mat in ((-3.4, 3, 7, 3.6, "iron_d"), (-5.6, 2.6, 5.6, 6.2, "ice"), (-7, 1.6, 4.6, 7.8, "glow_i")):
                b(bone, mat, -.5, y0, z, 1, h, d)
            b(bone, "ice", -.6, .6, 7.8, 1.2, 3.4, 1.8)
        elif zone == REEF:
            sword(k, bone, "coral", "aqua", "gold", 13, 2.8)
            for z in (6, 9, 12):
                b(bone, "coral", -.4, -2.6, z, .8, 1.4, 1.2)
                b(bone, "coral", -.4, 1.2, z + 1.2, .8, 1.4, 1.1)
        elif zone == SPORES:
            sword(k, bone, "bone", "spore", "bark", 13, 2.8, grip="moss_d")
            for z in (5, 8.4, 11.6):
                b(bone, "bark", -.5, 1, z, 1, 1.8, 1)
            b(bone, "cap_v", -1.6, -1.6, -6, 3.2, 3.2, 1.8)
        elif zone == FORGE:
            sword(k, bone, "fire", "basalt_d", "gold", 14, 3.4, grip="iron_d")
            for z in (4.6, 8, 11.6):
                b(bone, "magma", -.5, -2.6, z, 1, 1.6, 2)
        elif zone == GROVE:
            b(bone, "silk", -.7, -.7, -4, 1.4, 1.4, 6.4)
            b(bone, "gold", -1.4, -1.6, 2.2, 2.8, 3.2, .8)
            for i, y in enumerate((-1, -1, -.8, -.4, .1)):
                b(bone, "blade", -.4, y, 3 + i * 2.8, .8, 2 if i < 4 else 1.3, 2.9)
                b(bone, "foxfire", -.25, y - .4, 3 + i * 2.8, .5, .7, 2.9)
        elif zone == CAVERNS:
            sword(k, bone, "ame", "glow_a", "prism", 13, 3.2, grip="iron_d")
            for s in (-1, 1):
                b(bone, "ame", -.6, s * 2.2 - .7, 4, 1.2, 1.4, 3)
        elif zone == GALES:
            sword(k, bone, "blade", "bolt", "gold", 13.5, 2.6)
            for i in range(3):
                b(bone, ("cloud", "feather")[i % 2], -.4, 1.2 + i * .5, 1.4 + i * .8, .8, 2, 3 - i * .4)
                b(bone, ("cloud", "feather")[i % 2], -.4, -3.2 - i * .5, 1.4 + i * .8, .8, 2, 3 - i * .4)
        else:
            sword(k, bone, "glow_v", "star", "moon", 14, 2.8, grip="night_d")
            b(bone, "moon", -.6, -4, 3.6, 1.2, 1.4, 2.8)
            b(bone, "moon", -.6, 2.6, 3.6, 1.2, 1.4, 2.8)

    both(pair)


def shield(k, c, zone):
    """The gate he guards, taken off its hinges. In the hand: up is +z, the front is -y."""
    b = k.b

    def s(mat, x, z, w, h, out=0., thick=1.2, r=None):
        """A piece on the front of the shield, ``out`` units before its boards."""
        b("off", mat, x, -3.2 - out, z, w, thick, h, r)

    b("off", c["strap"], -.7, -.7, -4, 1.4, 1.4, 8)
    for z in (-4.4, 3.4):
        b("off", c["plate_d"], -1, -2.4, z, 2, 3, 1.4)
    board = ("wood", "marble_d", "bark", "deep", "bark", "basalt_d", "bamboo", "rock", "iron", "night_d")[zone]
    dark = ("bark", "marble", "parka_d", "deep_d", "stalk_d", "iron_d", "bamboo_d", "rock_d", "iron_d", "void_d")[zone]
    for i in range(5):
        x = -7.5 + i * 3
        s(board if i % 2 else dark, x, -12, 3, 21 + (2, 4, 5, 4, 2)[i], 0, 1.6)
    frame = c["trim"] if zone not in (FROST, SPORES) else ("iron_d", "moss")[zone == SPORES]
    for x in (-8.3, 7):
        s(frame, x, -12.4, 1.4, 22.4, .5, 2.4)
    s(frame, -8.3, -13, 16.6, 1.5, .5, 2.4)
    for x, z in ((-7.8, 9.6), (4.8, 9.6)):
        s(frame, x, z, 3, 1.6, .5, 2.4)
    for x, z in ((-5, 11.4), (2, 11.4)):
        s(frame, x, z, 3, 1.6, .5, 2.4)
    s(frame, -2.2, 12.6, 4.4, 1.6, .5, 2.4)
    for z in (-8.6, 4.6):
        s(c["plate_d"], -7, z, 14, 1.8, .4, 1)
        for x in (-6, -2, 1, 5):
            s(c["trim"], x, z + .3, 1.2, 1.2, 1, 1)
    if zone == GOBLINS:
        s("bone", -3.4, -3.4, 6.8, 5.4, 1.4, 1.6)
        s("bone", -2.2, -5.4, 4.4, 2.4, 1.2, 1.4)
        for x in (-2.6, .8):
            s("fire", x, -1.6, 1.8, 1.8, 1.7, 1.2)
        for x in (-5.6, 4.2):
            s("bone", x, 0, 1.6, 4, 1.2, 1.6)
    elif zone == DUNES:
        for a in (0, 45):
            s("gold", -5, -2.9, 10, 1.8, 1, 1, ("y", a, (0, -3, -2)))
            s("gold", -.9, -7, 1.8, 10, 1, 1, ("y", a, (0, -3, -2)))
        s("sun", -2.6, -4.6, 5.2, 5.2, 1.6, 1.6)
        s("gold", -1.2, -3.2, 2.4, 2.4, 2.2, 1.4, ("y", 45))
    elif zone == FROST:
        for a in (0, 45, -45):
            s("glow_i", -.8, -7.4, 1.6, 10.8, 1.1, 1, ("y", a, (0, -3, -2)))
        s("glow_i", -5.4, -2.8, 10.8, 1.6, 1.1, 1)
        s("ice", -1.8, -3.8, 3.6, 3.6, 1.7, 1.6, ("y", 45))
        for x, l in ((-6.4, 3), (-3.4, 4.6), (1, 3.4), (4.6, 5)):
            s("ice", x, 4.8 - l, 1.6, l, .9, 1.4)
    elif zone == REEF:
        for i in range(5):
            s(("shell", "pearl")[i % 2], -5 + i * 2, -5, 2, 6.4 + (0, 2, 3, 2, 0)[i], 1 + (0, .4, .7, .4, 0)[i], 1.6)
        s("shell_d", -2.4, -6.6, 4.8, 2, 1.4, 1.6)
        s("aqua", -1.2, -3, 2.4, 2.4, 2.4, 1.2, ("y", 45))
        s("coral", -6.8, 6.8, 2, 4.4, .8, 1.6)
        s("coral", 4.6, -11, 2, 4, .8, 1.6)
    elif zone == SPORES:
        s("cap", -5, -2.6, 10, 5, 1, 2)
        s("cap", -3.6, 2, 7.2, 1.8, 1, 1.8)
        s("gill", -4, -3.4, 8, 1, 1, 1.6)
        s("stalk", -1.6, -7, 3.2, 4, 1, 1.6)
        for x, z in ((-2.8, -5.4), (1.8, -6.2)):
            s("spore", x, z, 1.2, 1.2, 1.4, 1)
        for x, l in ((-6.8, 5), (-2, 3), (3, 4), (5.6, 6)):
            s("moss", x, 11 - l, 1.5, l, .9, 1.2)
    elif zone == FORGE:
        s("magma", -5.4, -6.4, 10.8, 10.6, .5, .8)
        for i in range(4):
            s("iron_d", -5.2 + i * 3.1, -6.8, 1.3, 11.6, 1.2, 1.2)
        for z in (-4, .6):
            s("iron_d", -5.8, z, 11.6, 1.2, 1.5, 1.2)
    elif zone == GROVE:
        s("gold", -4.8, -6.6, 9.6, 9.6, .9, 1.1)
        s("jade", -4, -5.8, 8, 8, 1.3, 1.3)
        s("jade_d", -4, -5.8, 4, 8, 1.6, 1.2)
        s("foxfire", -2.8, -.6, 1.5, 1.5, 2, 1.2)
        s("jade_d", 1.3, -4.2, 1.5, 1.5, 1.7, 1.2)
    elif zone == CAVERNS:
        for x, z, h, a in ((-1.6, -7, 11, 0), (-4.6, -6, 7.6, 22.5), (1.6, -6, 7.6, -22.5)):
            s("ame", x, z, 3.2, h, 1, 2.2, ("y", a, (0, -3, -7)))
        s("glow_a", -.8, 0, 1.6, 4, 2.4, 1.4)
        s("rock_d", -4.4, -8, 8.8, 2.8, 1.2, 2.4)
    elif zone == GALES:
        for i in range(4):
            for side in (0, 1):
                w = 5.6 - i * .9
                s(("cloud", "feather")[i % 2], .8 if side else -.8 - w, 1.6 - i * 2.2, w, 2, 1 + i * .15, 1.2)
        for x, z, w, h in ((-.4, .6, 2.6, 4), (-1.8, -2.4, 3.2, 3.2), (-1.8, -7.4, 2, 5.2)):
            s("bolt", x, z, w, h, 1.9, 1.3)
    else:
        for r in (5.2, 3.6):
            mat = "glow_v" if r > 4 else "star"
            s(mat, -r, -2 - r, 2 * r, .9, 1, 1)
            s(mat, -r, -2.9 + r, 2 * r, .9, 1, 1)
            s(mat, -r, -2 - r, .9, 2 * r, 1, 1)
            s(mat, r - .9, -2 - r, .9, 2 * r, 1, 1)
        s("star", -1.4, -3.4, 2.8, 2.8, 1.4, 1.2, ("y", 45))


ARMOUR = {GUARD: guard_armour, HEADSMAN: headsman_armour, CHAMPION: champion_armour}


def draw(zone, kind):
    c = dict(PEOPLE[zone])
    if zone == FORGE and kind == HEADSMAN:
        c["cloth_d"] = "coal"
    if zone == GROVE:
        c.update({GUARD: {}, HEADSMAN: dict(skin="frog", skin_d="frog_d", soft="belly", cloth="silk", cloth_d="silk"),
                  CHAMPION: dict(skin="cream_d", skin_d="coal", soft="cream")}[kind])
    if zone == RUINS and kind == HEADSMAN:
        c["claw"] = "bone"
    d = KINDS[kind]
    k = Rig(d.scale)
    skeleton(k, d, kind)
    limbs(k, c, d, kind)
    ARMOUR[kind](k, c, d)
    HEAD[zone](k, c, kind)
    extras(k, c, d, zone, kind)
    weapon(k, c, zone, kind)
    if kind == GUARD:
        shield(k, c, zone)
    return k


def build():
    for zone in range(len(PEOPLE)):
        for kind in KINDS:
            draw(zone, kind).write("mini%d_%d" % (kind, zone))


if __name__ == "__main__":
    build()
