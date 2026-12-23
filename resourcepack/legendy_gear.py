"""What the enemies of the later regions have in common: arms and legs with joints, a four-legged beast, a round body
for the bombers and the things they hold. A region (legendy_reef.py, legendy_spores.py...) brings the materials, the
heads and whatever makes its creatures its own.

Things held follow the forearm: spears, staffs and bows go on along it (their tip is at -y), blades of axes and swords
stand out of the fist to the front (+z), a shield lies across the left forearm. ``hand`` is the middle of the right fist.
Coordinates as in legendy_creatures.py.
"""


def at(b, hand, mat, x, y, z, w, h, d, left=False):
    """A box placed from the right fist, or mirrored from the left one."""
    b.box(-hand[0] - x - w if left else hand[0] + x, hand[1] + y, hand[2] + z, w, h, d, mat)


def both(b, hand, mat, x, y, z, w, h, d):
    at(b, hand, mat, x, y, z, w, h, d)
    at(b, hand, mat, x, y, z, w, h, d, True)


def legs(b, x, hip, w, thigh, shin, foot, long=3.8, toe=None, cuff=None):
    """Two legs with knees and feet; ``toe`` adds claws, ``cuff`` a band under the knee."""
    knee = hip / 2 + .3
    b.part("leg", (x, hip, 0))
    b.pair(x - w / 2, knee - .3, -w / 2, w, hip - knee + .8, w, thigh)
    b.part("shin", (x, knee, 0))
    b.pair(x - w / 2 + .2, .8, -w / 2 + .15, w - .4, knee - .5, w - .3, shin)
    if cuff:
        b.pair(x - w / 2, knee - 1.4, -w / 2 - .05, w, .9, w + .1, cuff)
    b.pair(x - w / 2 - .1, 0, -w / 2 - .1, w + .2, 1.2, long, foot)
    if toe:
        for i in range(3):
            b.pair(x - w / 2 + i * (w - .7) / 2, 0, long - w / 2 - .2, .7, .8, .9, toe)


def arms(b, x, top, low, w, upper, fore, hand, cuff=None):
    """Two arms with elbows, shoulders at height ``top``, fists standing on ``low``. Returns the right fist."""
    elbow = (top + low) / 2 + .4
    b.part("arm", (x, top, 0))
    b.pair(x - w / 2, elbow - .4, -w / 2, w, top - elbow + 1, w, upper)
    b.part("fore", (x, elbow, 0))
    b.pair(x - w / 2 - .1, low + 1.5, -w / 2 - .1, w + .2, elbow - low - 1.2, w + .2, fore)
    if cuff:
        b.pair(x - w / 2 - .3, low + 1.7, -w / 2 - .3, w + .6, .9, w + .6, cuff)
    b.pair(x - w / 2 - .1, low, -w / 2 - .1, w + .2, 1.7, w + .3, hand)
    return x, low + .9, .1


# ---- things held

def bow(b, hand, limb, tip, string, grip="r_leather"):
    b.part("fore")
    for i, (dy, d) in enumerate(((1, 1.4), (-.3, 2), (-1.4, 2.2), (-1.5, 2.4), (-1.4, 2.2), (-.3, 2), (1, 1.4))):
        at(b, hand, limb, -.5, dy - .5, -6.9 + i * 2, 1, 1.1, d)
    at(b, hand, tip, -.45, .2, -8.2, .9, 2.2, 1.2)
    at(b, hand, tip, -.45, .2, 6.9, .9, 2.2, 1.2)
    at(b, hand, string, -.1, 1.1, -6.6, .2, .2, 13.2)
    at(b, hand, grip, -.65, -2.2, -1.1, 1.3, 1.4, 2.2)


def quiver(b, case, shaft, tail, z=-2.6):
    b.part("body")
    b.box(-2.8, 6, z - 2, 2.4, 6.4, 2, case)
    for i in range(3):
        b.box(-2.6 + i * .7, 12.2, z - 1.6 + (i % 2) * .7, .4, 2.2, .4, shaft)
        b.box(-2.8 + i * .7, 13.6, z - 1.8 + (i % 2) * .7, .8, 1.3, .8, tail)


def pole(b, hand, mat, up=9, down=8, w=.9):
    """The shaft of a staff or a spear: ``up`` towards the tip, ``down`` behind the fist."""
    b.part("fore")
    at(b, hand, mat, -w / 2, -up, -w / 2, w, up + down, w)


def spear(b, hand, shaft, metal, edge, up=11):
    pole(b, hand, shaft, up)
    at(b, hand, metal, -.8, -up - .6, -.8, 1.6, 1.4, 1.6)
    at(b, hand, edge, -.35, -up - 2.6, -1.1, .7, 2.2, 2.2)
    at(b, hand, edge, -.3, -up - 4.4, -.6, .6, 2, 1.2)


def trident(b, hand, shaft, metal, edge, up=10):
    pole(b, hand, shaft, up)
    at(b, hand, metal, -.6, -up - 1, -2.6, 1.2, 1.2, 5.2)
    for z, h in ((-2.6, 3), (-.5, 4.6), (1.6, 3)):
        at(b, hand, edge, -.4, -up - h - .8, z, .8, h, 1)


def glaive(b, hand, shaft, metal, edge, up=11):
    """A long pole with a curved blade; the guards sweep it."""
    pole(b, hand, shaft, up, 9, 1.1)
    at(b, hand, metal, -.9, -up - .2, -.9, 1.8, 1.4, 1.8)
    at(b, hand, edge, -.4, -up - 4.8, -.4, .8, 5, 2.6)
    at(b, hand, edge, -.35, -up - 7, 1, .7, 4, 2.2)
    at(b, hand, edge, -.3, -up - 7.8, 2.8, .6, 2.2, 1.3)
    at(b, hand, metal, -.35, -up - 1.8, -2.4, .7, 1.4, 2)


def knives(b, hand, grip, guard, edge, long=3.8):
    b.part("fore")
    both(b, hand, guard, -.9, -1.6, -.6, 1.8, .7, 1.4)
    both(b, hand, grip, -.4, -1, -.4, .8, 1.2, .9)
    both(b, hand, edge, -.4, -1.6 - long, -.4, .8, long, 1.1)
    both(b, hand, edge, -.25, -3 - long, -.2, .5, 1.5, .7)


def axes(b, hand, haft, metal, edge):
    b.part("fore")
    both(b, hand, haft, -.5, -.5, -3, 1, 1, 12)
    both(b, hand, metal, -.9, -1, 6, 1.8, 1.8, 2.6)
    both(b, hand, edge, -.4, -3.4, 5.6, .8, 2.8, 3.6)
    both(b, hand, edge, -.35, -4.6, 4.5, .7, 1.6, 5.8)
    both(b, hand, metal, -.4, .7, 6.5, .8, 1.6, 1.6)


def hammers(b, hand, haft, head, band, glow):
    """A pair of heavy mauls."""
    b.part("fore")
    both(b, hand, haft, -.5, -.5, -3, 1, 1, 9)
    both(b, hand, head, -1.6, -2.8, 5, 3.2, 5.2, 3.4)
    both(b, hand, band, -1.8, -.8, 4.9, 3.6, 1.2, 3.6)
    both(b, hand, glow, -.9, -3.2, 5.8, 1.8, .7, 1.8)


def sword(b, hand, grip, guard, edge, long=7):
    b.part("fore")
    at(b, hand, grip, -.45, -.45, -1.6, .9, .9, 3)
    at(b, hand, guard, -.6, -1.5, 1.2, 1.2, 3, .9)
    at(b, hand, edge, -.35, -.9, 2, .7, 1.9, long)
    at(b, hand, edge, -.3, -.5, 2 + long, .6, 1.1, 1.3)


def shield(b, hand, face, rim, boss, w=8, d=11, spikes=None):
    """Across the left forearm, its face to the front (-y)."""
    b.part("fore")
    x, y, z = -hand[0], hand[1] - 1.8, hand[2]
    b.box(x - w / 2, y, z - d / 2, w, 1, d, face)
    b.box(x - w / 2 - .4, y - .2, z - d / 2 - .5, w + .8, 1.3, 1.1, rim)
    b.box(x - w / 2 - .4, y - .2, z + d / 2 - .6, w + .8, 1.3, 1.1, rim)
    b.box(x - w / 2 - .5, y - .2, z - d / 2, 1.1, 1.3, d, rim)
    b.box(x + w / 2 - .6, y - .2, z - d / 2, 1.1, 1.3, d, rim)
    b.box(x - 1.5, y - .9, z - 1.5, 3, 1, 3, boss)
    if spikes:
        for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            b.box(x + dx * w * .28 - .6, y - 1.4, z + dz * d * .28 - .6, 1.2, 1.5, 1.2, spikes)


def bomb(b, hand, shell, band, glow, size=4.4):
    b.part("fore")
    s = size
    at(b, hand, shell, -s / 2, -s, -s / 2 + .3, s, s - .4, s)
    at(b, hand, shell, -s / 2 + .6, -s - .6, -s / 2 + .9, s - 1.2, s + .8, s - 1.2)
    at(b, hand, band, -s / 2 - .15, -s / 2 - .6, -s / 2 + .15, s + .3, .9, s + .3)
    at(b, hand, glow, -s / 2 - .2, -s + .8, -.4, s + .4, .9, 1.2)
    at(b, hand, glow, -.6, -s - 1.8, -.3, 1.2, 1.2, 1.2)


def wand(b, hand, stick, gem, up=5.4):
    b.part("fore")
    at(b, hand, stick, -.35, -up, -.3, .7, up + .8, .7)
    at(b, hand, gem, -.8, -up - 1.6, -.75, 1.6, 1.8, 1.6)


def book(b, hand, cover, page, glow):
    b.part("fore")
    x, y, z = -hand[0], hand[1] - 1.4, hand[2] + 1.6
    b.box(x - 2.9, y - 2.2, z, 5.8, 4.4, .5, cover)
    b.box(x - 2.6, y - 1.9, z + .5, 2.4, 3.8, .6, page)
    b.box(x + .2, y - 1.9, z + .5, 2.4, 3.8, .6, page)
    b.box(x + .7, y - 1, z + 1.05, 1.4, 1.8, .2, glow)


def chest(b, wood, metal, loot, z=-2.8, y=5):
    """The treasurer's load: a strapped chest that does not close over what is in it."""
    b.part("body")
    b.box(-4.2, y, z - 4.4, 8.4, 5, 4.4, wood)
    b.pair(2.4, y - .1, z - 4.6, 1, 5.2, 4.8, metal)
    b.box(-3.7, y + 4.8, z - 4, 7.4, 1, 3.6, loot)
    b.box(-2.2, y + 5.6, z - 3.4, 4.6, 1, 2.6, loot)
    b.box(-4.2, y + 6, z - 5, 8.4, 3.4, 1.4, wood)
    b.box(-1, y + 2.6, z - 4.9, 2, 1.8, .7, metal)


def purse(b, hand, bag, coin):
    b.part("fore")
    at(b, hand, bag, -1.5, -3, -1.2, 3, 2.6, 3)
    at(b, hand, coin, -1, -3.7, -.7, 2, 1, 2)


# ---- bodies

def ball(b, y, r, mat, dark, x=0, z=0):
    """A round body out of three crossed boxes and a darker underside."""
    b.box(x - r, y - r * .62, z - r * .8, r * 2, r * 1.3, r * 1.6, mat)
    b.box(x - r * .8, y - r * .92, z - r * .8, r * 1.6, r * 1.84, r * 1.6, mat)
    b.box(x - r * .8, y - r * .62, z - r, r * 1.6, r * 1.3, r * 2, mat)
    b.box(x - r * .6, y - r * 1.08, z - r * .6, r * 1.2, r * .5, r * 1.2, dark)


def beast(b, coat, dark, paw, eye, bulk=1., snout=3.2, hump=0., claw="r_claw", tail=True):
    """Four legs, arms being the front ones: hips, a deep chest, a head with jaws. What is drawn next
    belongs to the head; returns the height of its chin."""
    w = 5.4 * bulk
    b.part("body")
    b.box(-w / 2 + .4, 6.2, -6.8, w - .8, 4.4, 5.6, dark)
    b.box(-w / 2, 5.8, -1.9, w, 5.2 + hump * .5, 6, coat)
    b.box(-w / 2 - .4, 6.8, .8, w + .8, 5 + hump, 3.8, coat)
    b.box(-w / 2 + .5, 5, -.2, w - 1, 1.4, 4.2, dark)
    if tail:
        b.box(-.9, 8.8, -9.6, 1.8, 1.6, 3.2, dark)
        b.box(-1.1, 8.6, -12.4, 2.2, 2, 3.2, coat)
    b.part("head", (0, 10.2 + hump * .4, 4))
    y = 9 + hump * .3
    b.box(-3, y - .4, 3.6, 6, 5, 2, dark)
    b.box(-2.5, y + .2, 5, 5, 4.4, 3.8, coat)
    b.box(-1.5, y + .4, 8.4, 3, 2, snout, dark)
    b.box(-1.3, y - .5, 8, 2.6, .9, snout, dark)
    b.box(-.8, y + 1.7, 8 + snout, 1.6, 1, .8, "r_black")
    b.pair(.8, y - .2, 7.4 + snout, .6, 1.2, .6, "r_bone")
    b.pair(1.15, y + 2.4, 8.55, 1.2, .9, .4, eye)
    b.pair(1, y + 3.2, 7.8, 1.6, .8, 1.3, dark)
    b.part("arm", (w / 2 - .6, 7.6, 2.6))
    b.pair(w / 2 - 1.6, 3.6, 1.1, 2.3 * bulk, 4.8, 3, coat)
    b.pair(w / 2 - 1.4, .8, 1.7, 1.9 * bulk, 3.2, 2, dark)
    b.pair(w / 2 - 1.6, 0, 1.5, 2.3 * bulk, 1.1, 3.2, paw)
    b.pair(w / 2 - 1.3, 0, 4.4, .7, .8, .9, claw)
    b.pair(w / 2 - .2, 0, 4.4, .7, .8, .9, claw)
    b.part("leg", (w / 2 - .8, 8, -4.6))
    b.pair(w / 2 - 1.7, 4, -6.4, 2.3 * bulk, 5, 3.8, dark)
    b.pair(w / 2 - 1.5, 1, -6.6, 1.8 * bulk, 3.6, 2, dark)
    b.pair(w / 2 - 1.7, 0, -6.7, 2.3 * bulk, 1.1, 3.2, paw)
    b.part("head")
    return y
