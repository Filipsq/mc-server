"""Wielkie Łowisko: the seven first boats, from the raft to the ghost ship. How they are made: lowisko_boats.py."""
import math

import lowisko_boats_kit as kit
import lowisko_smooth as smooth
from lowisko import noise
from lowisko_boats import (CREAM, DARK, GOLD, GOLD_DARK, IRON, IRON_DARK, IRON_LIGHT, OAK, PINE, ROPE, ROPE_DARK, WARM, WHITE, Ship, barrel, coat,
                           lit, outfit, shade, tones)


def tratwa():
    """Barrels and planks tied together, with a sail out of an old blanket."""
    s = Ship("tratwa", 1 / 11, 44, 34)
    s.coats, s.blunt = ["#a9793f", "#6b4327", "#f2e4c4"], .86
    staves, dark, cloth = coat(0, .8, 1, .9), coat(1, .8, 1), coat(2, .9, 1, .82)
    h = s.part("kadlub", (0, 9, 0))
    for side in (-1, 1):
        for k in (-1, 0, 1):  # barrels, one behind the other
            z = k * 14.6
            ends = [("north",), (), ("south",)][k + 1]
            kit.rod(h, 2, (side * 11, 0), z - 6.9, z + 6.9, 5, staves if k else staves[::-1], "#6e4b28", ends=ends)
            for at in (-5.2, 4):
                kit.rod(h, 2, (side * 11, 0), z + at, z + at + 1.2, 5.25, IRON_DARK)
        for z, sides in ((-21.75, "north"), (21.55, "south")):
            h.slat((side * 11 - 3.6, -.5, z), (side * 11 + 3.6, .5, z + .2), IRON_DARK, sides=(sides,))
    woods = PINE[2], OAK[2], "#b58a5a", PINE[1], "#a5744a", OAK[3], PINE[3], "#b58a5a", OAK[2]
    for i, wood in enumerate(woods):  # the deck: every plank is a little different
        x, front, behind = -17 + i * 3.8, -22 + (i * 5 % 4) * .8, 21.6 - (i * 7 % 5) * .8
        lift = (i * 3 % 4) * .1
        h.slat((x, 5, front), (x + 3.55, 6.6 + lift, behind), {"up": wood, "": shade(wood, .8)}, (0, (i * 5 % 3 - 1) * .7, 0), sides=kit.OPEN + ("down",))
        for z in (-19.4,):  # nails
            h.slat((x + 1.4, 6.5, z), (x + 2, 6.8 + lift, z + .6), IRON_DARK, sides=("up",))
    for z in (-16.4, 14):  # beams across, tied with rope
        h.slat((-18, 6.6, z), (18, 8.6, z + 2), dark[1], sides=kit.OPEN)
        for x in (-14.6, -7, .8, 8.4, 15):
            h.slat((x - .7, 6.4, z - .4), (x + .7, 9, z + 2.4), ROPE, (0, 8 if x > 0 else -8, 0), sides=kit.OPEN)
    # the barrel the captain sits on, with a cushion
    kit.rod(h, 1, (0, 8), 6.6, 13, 4.6, tones("#a9793f", 1, .86), DARK[1])
    for y in (7.4, 11):
        kit.rod(h, 1, (0, 8), y, y + 1, 4.8, IRON_DARK)
    kit.rod(h, 1, (0, 8), 12.8, 14, 4.2, ["#d9584a", "#b8463a"], "#e0685a")
    # a coil of rope, a crate with apples, a life belt on the post at the stern
    kit.ring(h, 1, (-12, 2.6), 6.6, 7.8, 2.6, 1.4, ROPE, sides=("up", "east", "west", "north", "south"))
    kit.ring(h, 1, (-12, 2.6), 7.8, 8.8, 2.2, 1.2, ROPE_DARK, sides=("up", "east", "west", "north", "south"))
    h.slat((-15.6, 6.6, -8), (-9.4, 11, -2.6), OAK[1], (0, 9, 0), sides=kit.AROUND)
    h.slat((-15.9, 8, -8.3), (-9.1, 9.2, -2.3), DARK[3], (0, 9, 0), sides=kit.AROUND)
    h.slat((-15.2, 10, -7.6), (-9.8, 10.4, -3), DARK[0], (0, 9, 0), sides=("up",))
    for x, z, tone in ((-14, -6.6, "#d8402f"), (-11.4, -5.6, "#e2603c"), (-13.4, -4.2, "#8fc04a"), (-11, -3.9, "#d8402f")):
        h.slat((x - 1.1, 9.8, z - 1.1), (x + 1.1, 11.8, z + 1.1), tone, (0, 30, 0), sides=kit.OPEN)
    for x in (-16.4, 16.4):
        h.slat((x - 1, 6.6, 17), (x + 1, 13, 19), dark[0], sides=kit.OPEN)
    kit.ring(h, 2, (-16.4, 10), 19, 20, 2, 1.3, WHITE, sides=("south", "north", "east", "west", "up", "down"))
    m = s.part("zagiel", (-7, 29, -8), "SAIL")
    kit.mast(m, -7, -8, 6.6, 48, 2.2, dark[0], thin=.8)
    m.bar((-20, 43, -9.6), (6, 44.4, -9.6), 1.8, 1.8, dark[1])
    m.slat((-8.8, 41.8, -10.8), (-5.2, 45.4, -6.6), ROPE, (0, 0, 20), sides=kit.AROUND)
    m.slat((-8, 48, -9), (-6, 49.6, -7), GOLD, sides=kit.OPEN)
    m.slat((-7.15, 45.6, -7), (-6.85, 48, 1.6), "#d8402f", sides=("east", "west", "up", "down", "south"))
    spot = kit.cloth(m, lambda t: (-18.4, 3.4), (26, 43), 3.4, -10, lambda r, c: cloth[(r + c) % 2], back=cloth[2])
    for x, wide, down in ((-16.6, 3.2, 1.6), (-10.4, 5, .8), (-3, 4, 2.2), (1.6, 2.6, .9)):  # its torn edge
        m.slat((x - wide / 2, 26 - down, spot(x, 26)[2] + .02), (x + wide / 2, 26.8, spot(x, 26)[2] + .28), cloth[1], sides=("north", "south", "down"))
    for x, y, wide, high, tone, edge, roll in ((-13, 33.4, 6.4, 6.6, "#c8503a", "#8f3427", 4), (-1.4, 37.6, 5.4, 5.6, "#4a7fb5", "#31597f", -5), (-2.6, 29, 4.8, 3.6, "#e2b23e", "#a97f22", 7)):
        z = spot(x, y)[2] + .1
        lean = math.degrees(math.atan2(spot(x, y + 1)[2] - spot(x, y - 1)[2], 2))
        for grow, colour, thick in ((.45, edge, .6), (0, tone, .74)):
            m.slat((x - wide / 2 - grow, y - high / 2 - grow, z - thick), (x + wide / 2 + grow, y + high / 2 + grow, z + thick), colour, (lean, 0, roll), sides=("north", "south"))
    for x in (-18, 3):
        m.bar((x, 26.6, spot(x, 27)[2] + .3), (x + (1 if x < 0 else -1), 9, -12), .5, .5, ROPE, sides=kit.AROUND)
    o = s.part("ster", (0, 13, 21), "RUDDER")
    o.bar((0, 13, 13.4), (0, 13, 36), 1.5, 1.5, PINE[2])
    o.slat((-.9, 11.9, 12.6), (.9, 14.1, 16.6), dark[0])
    o.slat((-.6, 9.2, 35.4), (.6, 16.8, 44), OAK[3])
    o.slat((-.75, 9.1, 41.4), (.75, 16.9, 42.8), "#d8402f", sides=("east", "west", "up", "down"))
    s.seats = [(0, 14, 8)]
    outfit(s, naped=(9, 7, 20.6), ladownia=(11.4, 6.8, 2), latarnia=(14, 6.8, -19.4), echosonda=(7, 6.8, -11.6), wyciagarka=(-11, 6.8, 9.6))
    return s


def lodz():
    """A rowing boat, painted like those in every fishing village, with two oars that work."""
    s = Ship("lodz", 5.2 / 46, 46, 20)
    s.coats = ["#3abcb1", "#6b4327"]
    sea, wood, red, inside = coat(0, .74, .86, 1), coat(1, .82, 1), "#b23a2e", PINE[0]
    h = s.part("kadlub", (0, 9, -.6))
    stations = [(-21.4, .5, 12.4, 2.6), (-17.6, 4.6, 10.9, 4), (-11, 8, 9.2, 5), (-3, 10, 8.1, 5), (6, 10.4, 7.6, 5), (14, 9.6, 7.8, 4.6), (21.8, 7.6, 8.8, 3.4)]
    # every plank lies over the edge of the one below it, as on a real one
    under = kit.lines(stations, [(-1, .3, -3.4), (0, .8, -.8), (.22, .86, -.3)])
    kit.skin(h, under, [red, WHITE, PINE[0]], inner=0)
    for k, (low, high, a, b) in enumerate(((.2, .5, .86, .95), (.48, .77, .93, 1), (.75, 1, .98, 1.03))):
        row = kit.lines(stations, [(low, a, .2 + k * .5), (high, b, .7 + k * .5)])
        kit.skin(h, row, [sea[k], inside if k else PINE[1]], thick=.8)
    g = kit.lines(stations, [(-1, .3, -3.4), (0, .8, -.8), (.5, .92, .7), (1, 1.03, 1.7)])
    kit.strake(h, g, 3, 1.5, .9, wood[1], lift=.25)
    kit.stem(h, g, 1.1, 1.3, wood[0])
    kit.transom(h, g, [red, sea[1], sea[2]], post=wood[0])
    h.slat((-5.4, 5.6, 22.3), (5.4, 6.4, 22.8), WHITE, sides=("south",))
    h.slat((-7.9, 8.4, 21.5), (7.9, 9.4, 22.7), wood[1])
    kit.deck(h, g, 1.5, -20.4, 21.6, tones("#c89a5a", .86, .94), PINE[0], wide=2.6, inset=.1, edging=2.4)
    for z in (-13.6, -7, 9.2, 17.8):  # ribs
        x, y = kit.beam(g, z, 1), kit.beam(g, z, 7.6)
        h.bar((x - .9, .8, z), (y - .9, 8, z), .7, .9, DARK[2], sides=("west", "north", "south"), mirror=True)
    for z, y in ((-11.6, 5), (2, 6), (14, 6)):  # benches out of two boards
        for k in (0, 1):
            half = kit.beam(g, z + k * 2.6 + (0 if z < 0 else 2.6), y + .8) - .7
            h.slat((-half, y, z + k * 2.6), (half, y + 1, z + 2.4 + k * 2.6), PINE[2 + k], sides=("up", "north", "south", "down"))
        h.slat((-.8, .8, z + 1.6), (.8, y, z + 3), DARK[2], sides=kit.AROUND)
    h.slat((-4.2, 9.4, -19), (4.2, 10, -15), PINE[2], (-6, 0, 0), sides=("up", "south"))  # the little deck at the bow
    kit.ring(h, 1, (0, -16.8), 9.9, 10.5, 1.2, .8, ROPE, sides=("up", "east", "west", "north", "south"))
    h.bar((0, 11.6, -22.6), (0, 13.6, -23), 1, 1, GOLD, sides=kit.OPEN)
    # what lies in it: a bucket and a coil of rope
    kit.rod(h, 1, (4.4, 9.8), 1.5, 5, 1.8, ["#7f8fa0", "#98a8b8"], "#3d4a58")
    kit.ring(h, 1, (-4.2, -4), 1.4, 2.3, 2, 1.2, ROPE, sides=("up", "east", "west", "north", "south"))
    kit.ring(h, 1, (-4, -3.8), 2.3, 3.1, 1.6, 1, ROPE_DARK, sides=("up", "east", "west", "north", "south"))
    for name, k in (("wioslo_prawe", 1), ("wioslo_lewe", -1)):
        h.slat((k * 10.8 - .9, 7.6, -1.1), (k * 10.8 + .9, 9, 1.1), IRON_DARK, sides=kit.OPEN)
        o = s.part(name, (11 * k, 9.4, 0), "OAR_RIGHT" if k > 0 else "OAR_LEFT")
        def piece(x1, x2, high, wide, colour, sides=smooth.SIDES):
            o.slat((x1 * k, 9.4 - high / 2, -wide / 2), (x2 * k, 9.4 + high / 2, wide / 2), colour, sides=sides)
        side = "east" if k > 0 else "west"
        around = ("up", "down", "north", "south")
        piece(3.6, 7, .9, .9, DARK[2])
        piece(7, 27, .75, .75, PINE[3], around)
        piece(10, 12, 1.05, 1.05, "#8f3427", around)
        piece(26, 28, .6, 1.8, WHITE, around + ("west" if k > 0 else "east",))
        piece(27.8, 30, .5, 2.8, WHITE, around + ("west" if k > 0 else "east",))
        piece(30, 32, .5, 2.8, "#d8402f", around)
        piece(32, 34, .5, 2.8, WHITE, around + (side,))
    s.seats = [(0, 7, 4), (0, 7, 16)]
    outfit(s, naped=(0, 9.2, 22), ladownia=(0, 1.5, -2.4), latarnia=(0, 10, -19.6), echosonda=(3.6, 6, -9.4), wyciagarka=(-4.6, 7, 11.4))
    return s


def zaglowka():
    """A slim white yacht with one tall sail, a blue stripe along the hull and an orange one in the sail."""
    s = Ship("zaglowka", 7.2 / 46, 46, 17)
    s.coats = ["#faf8f0", "#2f7fc4", "#fffdf5"]
    white, blue, cloth, teak, metal = coat(0, .78, .9, 1), coat(1, .72, 1), coat(2, .9, 1), tones("#c08a55", .92, 1, 1.07), "#d9dde2"
    h = s.part("kadlub", (0, 9, 0))
    stations = [(-21.8, .3, 8.4, 1.4), (-17, 3, 7.7, 2.6), (-10, 5.8, 6.8, 3.8), (-1, 7.8, 6.1, 4), (8, 8.3, 5.8, 3.6), (16, 7.6, 5.9, 2.6), (22, 6.3, 6.3, 1.2)]
    g = kit.lines(stations, [(-1, .3, -3), (0, .84, -.6), (.62, .97, .6), (1, 1, 1.2)])
    kit.skin(h, g, ["#1f4f86", white[1], white[2], white[1]])
    kit.strake(h, g, 1, .4, .7, "#ff8a3c", lift=.5, sides=("up", "east"))
    kit.strake(h, g, 2, .4, 1, blue[1], sides=("up", "east"))
    kit.strake(h, g, 3, .9, .6, teak[2], lift=.2)
    kit.stem(h, g, .8, .9, white[2])
    kit.transom(h, g, ["#1f4f86", white[1], white[1]], post=white[0])
    h.slat((-6, 6, 21.6), (6, 6.7, 22.6), teak[2])
    h.slat((-.4, -8.6, -2), (.4, -3, 6), "#1f4f86", (8, 0, 0), sides=kit.AROUND + ("down",))  # the keel
    kit.deck(h, g, 5, -20, 6.6, teak, teak[0], wide=1.4, inset=.6)
    # the cabin with round corners at its front, dark windows and a hatch
    h.slat((-4.9, 5, -8), (4.9, 8.6, 5), white[2], sides=("east", "west", "south"))
    h.slat((-4.9, 4.6, -9.6), (4.9, 8.9, -8.4), white[2], (32, 0, 0), sides=("north", "up", "east", "west"))
    h.slat((-5.4, 8.5, -7.6), (5.4, 9.1, 5.5), white[2])
    h.slat((-4.6, 9, -6.4), (4.6, 9.5, 5), white[1], sides=kit.OPEN)
    for z, to in ((-6.4, -3.6), (-2.8, .2), (1, 4)):
        kit.window(h, 0, 4.9, (6.1, z), (7.8, to), "#28506f", metal, rim=.25)
    h.slat((-3.4, 6, -9.85), (3.4, 8.2, -9.7), "#28506f", (32, 0, 0), about=(0, 6.8, -9), sides=("north",))
    h.slat((-2, 9.4, -5.6), (2, 9.9, -2.2), "#5fb4d8", sides=kit.OPEN)
    h.slat((-1.5, 5, 5), (1.5, 8.4, 5.12), teak[0], sides=("south",))
    for side in (-1, 1):
        h.bar((side * 3.8, 9.5, -5.6), (side * 3.8, 9.5, 4), .4, .9, teak[2], sides=("up", "east", "west"))
    # the cockpit: benches along its sides with blue cushions, the captain in the middle
    h.slat((-6.8, 2.6, 5), (6.8, 3, 21.8), teak[1], sides=("up",))
    h.slat((4, 3, 5.4), (7.4, 5.2, 21.6), white[1], sides=("west", "up", "north"), mirror=True)
    h.slat((4, 5.2, 6), (6.9, 6, 18), blue[1], sides=("west", "up", "north", "south"), mirror=True)
    h.slat((-2.6, 3, 12), (2.6, 7.2, 16.4), white[2], sides=kit.OPEN)
    h.slat((-2.8, 7.2, 11.8), (2.8, 8, 16.6), blue[1], sides=kit.OPEN)
    h.slat((-4, 3, 17.6), (4, 6.2, 21.6), white[2], sides=kit.OPEN)
    h.slat((-4, 6.2, 18), (4, 7, 21.8), blue[1], sides=kit.OPEN)
    h.bar((0, 3, 7.4), (0, 8, 8), 1, .9, metal, sides=kit.AROUND)  # the wheel, low: the captain looks over it
    kit.ring(h, 2, (0, 8.2), 8.2, 8.6, 2.6, .5, GOLD)
    for turn in (0, 90):
        h.slat((-2.4, 8, 8.3), (2.4, 8.4, 8.55), GOLD_DARK, (0, 0, turn), sides=("north", "south", "up", "down"))
    # rails of steel at the bow and the stern, the wires of the mast
    for a, b in (((.2, 11, -21.6), (3.3, 10.6, -16.4)), ((3.3, 10.6, -16.4), (5.4, 9.9, -10.6))):
        h.bar(a, b, .35, .35, metal, sides=("up", "east", "west", "down"), mirror=True)
    for x, y, z in ((3.1, 7.6, -16.4), (5.4, 6.8, -10.6)):
        h.bar((x, y, z), (x + .1, y + 3.1, z), .35, .35, metal, sides=kit.AROUND, mirror=True)
    h.bar((0, 8.6, -22), (0, 11.2, -21.6), .4, .4, metal, sides=kit.AROUND)
    m = s.part("zagiel", (0, 33, -7), "SAIL")
    kit.mast(m, 0, -7, 9.4, 56, 1.4, metal)
    m.bar((0, 18.2, -6.4), (0, 18.2, 15), 1.1, 1.2, metal, sides=smooth.SIDES)
    kit.wing(m, (19, -6.6), (19, 14.6), (55.5, -6.8), ((25, cloth[0]), (29.4, "#ff8a3c"), (31.6, "#ffc93c"), (38, cloth[1]), (44.6, cloth[0]), (55.5, cloth[1])))
    m.slat((-.12, 54.4, -6.4), (.12, 56, -1.4), "#d8402f", sides=("east", "west", "up", "down", "south"))
    j = s.part("fok", (0, 25, -15))
    j.bar((0, 9.4, -21.4), (0, 47.6, -7.9), .3, .3, metal, sides=kit.AROUND)
    kit.wing(j, (11, -20.6), (11, -9), (47, -8.1), ((18, cloth[1]), (25, cloth[0]), (32, cloth[1]), (47, cloth[0])), hem=1.8)
    s.seats = [(0, 8, 14), (0, 7, 20)]
    outfit(s, naped=(0, 6.6, 22), ladownia=(0, 5, -14), latarnia=(-5.6, 5.4, 20), echosonda=(3.6, 9.5, 2.6), wyciagarka=(0, 9.5, -.6))
    return s


def kuter():
    """A red fishing cutter: the wheelhouse behind, a yellow boom with a net over the deck, a steel bow for the ice."""
    s = Ship("kuter", 8.2 / 46, 46, 20)
    s.coats = ["#d23c2e", "#f7f3e8", "#c8372b"]
    red, white, roof, black, yellow = coat(0, .7, .86, 1), coat(1, .8, .92, 1), coat(2, .8, 1), "#22262e", "#ffc93c"
    h = s.part("kadlub", (0, 9, -1))
    stations = [(-22, .5, 13, 3), (-18, 4.6, 11.4, 4), (-12, 7.9, 9.6, 5), (-4, 9.7, 7.9, 5), (6, 10, 6.9, 5), (15, 9.7, 6.9, 5), (22, 8.5, 7.8, 4)]
    g = kit.lines(stations, [(-1, .4, -3), (0, .88, -.6), (.5, .96, .6), (1, 1, 1.8)])
    steel = [IRON_DARK, IRON, None]  # plates against the ice, only at the bow
    kit.skin(h, g, lambda j, i: steel[j] if i < 2 and j < 2 else (black, red[1], red[2])[j])
    for x in (-19.8, -16.4, -13.2):  # rivets of the plates
        h.slat((kit.beam(g, x, 2) + .1, 2.6, x - .3), (kit.beam(g, x, 2) + .75, 3.3, x + .3), IRON_LIGHT, sides=("east", "up", "north"), mirror=True)
    kit.strake(h, g, 1, .5, .9, white[2], lift=.9, sides=("up", "east"), first=2)
    kit.strake(h, g, 2, .5, .6, red[0], sides=("up", "east"))
    kit.strake(h, g, 3, 1.4, 1, white[2], lift=.3)
    kit.stem(h, g, 1.1, 1.2, IRON)
    kit.transom(h, g, [black, red[1], red[2]], post=white[1])
    h.slat((-8.4, 7.6, 21.8), (8.4, 8.6, 22.8), white[2])
    kit.deck(h, g, 4, -18.5, 22, tones("#c89a5a", .9, 1), DARK[3])
    kit.deck(h, g, 7.4, -21.5, -14.6, tones("#c89a5a", 1, .9), DARK[3], inset=.9)
    h.slat((-1, 12.6, -23.4), (1, 13.7, -21), white[1], (-8, 0, 0), sides=("up", "south"))
    h.slat((-6.3, 4, -15), (6.3, 7.4, -14.6), white[1], sides=("south",))
    # the wheelhouse, its windows lean forward under the roof
    h.slat((-6, 4, 8.6), (6, 14, 18), white[2], sides=kit.AROUND)
    h.slat((-6.1, 4, 8.5), (6.1, 5, 18.1), roof[0], sides=kit.AROUND)
    h.slat((-6.15, 8.6, 8.45), (6.15, 9.1, 18.15), roof[1], sides=kit.AROUND)
    glass = "#8fd8f2"
    for x in (-3.9, 0, 3.9):
        kit.window(h, 2, 8.4, (x - 1.4, 9.8), (x + 1.4, 12.8), glass, IRON_DARK)
    kit.window(h, 0, 6, (9.8, 9.8), (12.8, 12.6), glass, IRON_DARK)
    kit.window(h, 0, 6, (9.8, 14), (12.8, 16.8), glass, IRON_DARK)
    kit.window(h, -2, 18, (-4.6, 4.8), (-1.6, 11.6), DARK[2], DARK[0])
    kit.window(h, -2, 18, (1, 9.4), (4.2, 12), glass, IRON_DARK)
    h.slat((-7.2, 13.8, 6.8), (7.2, 14.7, 19.2), roof[1], (2, 0, 0))
    h.slat((-6, 14.5, 8.2), (6, 15.3, 18), roof[0], (2, 0, 0), sides=kit.OPEN)
    # a life belt on both sides
    kit.rod(h, 0, (6.9, 13.3), 6, 6.5, 1.9, "#d8602c", "#ff7a3c", ends=("east",), mirror=True)
    kit.rod(h, 0, (6.9, 13.3), 6, 6.56, 1, white[1], white[1], ends=("east",), mirror=True)
    for turn in (45, 135):
        h.slat((6, 4.98, 12.9), (6.53, 8.82, 13.7), white[2], (turn, 0, 0), sides=("east",), mirror=True)
    # the funnel
    kit.rod(h, 1, (3, 15.2), 15, 21.4, 1.7, [black, "#2d323c"], "#0c0e12")
    kit.rod(h, 1, (3, 15.2), 18, 19.8, 1.85, yellow)
    kit.rod(h, 1, (3, 15.2), 21, 21.7, 2, black, "#0c0e12")
    # the mast and its boom, a net hangs from it
    kit.mast(h, -3.4, 14, 15, 29, 1.3, IRON_LIGHT)
    h.bar((-3.4, 16.6, 12.8), (-3.4, 23.4, -8), 1.3, 1.3, yellow, sides=smooth.SIDES)
    h.bar((-3.4, 28, 13.6), (-3.4, 23.8, -7.6), .3, .3, ROPE_DARK, sides=kit.OPEN)
    h.bar((-6.4, 26.4, 14), (-.4, 26.4, 14), .6, .6, IRON_LIGHT)
    h.slat((-4, 28.8, 13.4), (-2.8, 30, 14.6), lit("#ff5a46"), sides=kit.OPEN)
    h.bar((-3.4, 23, -7.4), (-3.4, 19.6, -7.4), .35, .35, ROPE, sides=kit.AROUND)
    kit.rod(h, 1, (-3.4, -7.4), 17.6, 19.8, 1.1, ["#57b08f", "#3f8f74"])
    kit.rod(h, 1, (-3.4, -7.4), 13.6, 17.8, 2.1, ["#57b08f", "#3f8f74"], "#6cc6a4", ends=("up", "down"))
    for x, z in ((-1.9, 0), (1.9, 0), (0, 1.9), (0, -1.9)):
        h.slat((-3.4 + x - .7, 17, -7.4 + z - .7), (-3.4 + x + .7, 18.4, -7.4 + z + .7), "#ff9a3c", sides=kit.OPEN)
    # the captain's bench with a wheel before it, the boxes for the crew
    h.slat((-3, 4, 2.6), (3, 6, 6.8), DARK[2], sides=kit.AROUND)
    h.slat((-3.4, 6, 2.2), (3.4, 7, 7), yellow, sides=kit.OPEN)
    h.slat((-3.4, 6.6, 7), (3.4, 10.4, 7.9), yellow, (6, 0, 0), sides=kit.OPEN)
    h.bar((0, 4, -1.6), (0, 8, -1), 1.2, 1, IRON_DARK, sides=kit.AROUND)
    for turn in (0, 45, 90, 135):
        h.slat((-1.8, 7.9, -.8), (1.8, 8.4, -.4), GOLD if turn % 90 else GOLD_DARK, (0, 0, turn), sides=("north", "south", "up", "down"))
    h.slat((4.8, 4, -7.2), (8.1, 6, -2.4), OAK[1], sides=kit.AROUND, mirror=True)
    h.slat((4.6, 6, -7.4), (8.3, 7, -2.2), "#3f86c6", sides=kit.OPEN, mirror=True)
    # the fore deck: an anchor winch with rope and two bollards; fish boxes at the stern
    kit.rod(h, 0, (9.2, -17), -2, 2, 1.4, [ROPE, ROPE_DARK])
    h.slat((2, 7.4, -18.4), (2.6, 10.8, -15.6), IRON_DARK, sides=smooth.SIDES, mirror=True)
    for z, x in ((-19, 2.4),):
        kit.rod(h, 1, (x, z), 7.4, 9.4, .7, yellow, yellow, edges=4)
        kit.rod(h, 1, (-x, z), 7.4, 9.4, .7, yellow, yellow, edges=4)
    for x, tone in ((-7.4, "#3f86c6"), (7.4, "#ff9a3c")):
        h.slat((x - 1.2, 4, 9), (x + 1.2, 6.2, 12.6), tone, sides=kit.OPEN)
    for z in (-9, .8, 10):  # old tyres soften the pier
        x = kit.beam(g, z, 5)
        kit.rod(h, 0, (4.6, z), x - .3, x + .9, 1.6, "#2d323c", black, ends=("east",), mirror=True)
        h.slat((x, 4, z - .6), (x + 1, 5.2, z + .6), IRON, sides=("east",), mirror=True)
    r = s.part("radar", (3, 17, 10), "RADAR")
    r.slat((2.6, 15.2, 9.6), (3.4, 16.6, 10.4), IRON, sides=kit.AROUND)
    r.slat((.2, 16.5, 9.4), (5.8, 17.6, 10.4), WHITE, sides=kit.OPEN + ("down",))
    r.slat((.4, 16.8, 9.3), (5.6, 17.3, 9.35), "#d8402f", sides=("north",))
    s.seats = [(0, 7, 4), (6.6, 7, -4.8), (-6.6, 7, -4.8)]
    s.places["smoke"] = (3, 22, 15)
    outfit(s, naped=(0, 8, 22), ladownia=(0, 4, -8), latarnia=(0, 15, 8.4), echosonda=(5, 4, 4), wyciagarka=(-6, 4, 3))
    return s


def parowiec():
    """An iron steamer with two paddle wheels under red arches, a boiler with a fire door and a tall funnel."""
    s = Ship("parowiec", 9.2 / 46, 46, 26)
    s.coats = ["#53677f", GOLD, "#c8372b"]
    iron, trim, red, cream = coat(0, .62, .8, 1), coat(1, .76, 1), coat(2, .74, 1), "#efe6cf"
    h = s.part("kadlub", (0, 11, -1))
    stations = [(-22.2, .5, 11, 2.4), (-18, 3.9, 9.6, 3), (-12, 6.7, 8.2, 4), (-5, 8.2, 7.1, 4), (6, 8.6, 6.6, 4), (15, 8.2, 6.8, 4), (22, 6.8, 7.8, 3)]
    g = kit.lines(stations, [(-1, .4, -2), (0, .88, 0), (.5, .97, .5), (1, 1, 1)])
    kit.skin(h, g, ["#7d2b22", iron[1], iron[2], iron[0]])
    kit.strake(h, g, 2, .5, .7, trim[1], sides=("up", "east"))
    kit.strake(h, g, 1, .5, .8, "#b23a2e", lift=.4, sides=("up", "east"))
    kit.strake(h, g, 3, 1.3, .9, trim[1], lift=.3)
    kit.stem(h, g, 1.1, 1.2, trim[0])
    kit.transom(h, g, ["#7d2b22", iron[1], iron[2]], post=trim[0])
    h.slat((-6.7, 7.6, 21.7), (6.7, 8.5, 22.7), trim[1])
    kit.deck(h, g, 4, -20.6, 21.8, OAK[1:], DARK[3], inset=.6)
    # the cabin with its lit windows, the bridge on top of it
    h.slat((-5.6, 4, -4.6), (5.6, 7.2, 6.4), cream, sides=kit.AROUND)
    h.slat((-5.7, 4, -4.7), (5.7, 4.6, 6.5), DARK[1], sides=kit.AROUND)
    for z in (-3, .9, 4.8):
        kit.window(h, 0, 5.6, (5.2, z - .9), (6.4, z + .9), WARM, trim[0])
    for x in (-3.4, 3.4):
        kit.window(h, 2, -4.6, (x - 1, 5.2), (x + 1, 6.4), WARM, trim[0])
    kit.window(h, 2, -4.6, (-1.1, 4.1), (1.1, 6.8), DARK[2], DARK[0])
    h.slat((-6.9, 7.1, -5.8), (6.9, 7.6, 7.2), trim[1], sides=kit.AROUND + ("down",))
    for k in range(7):
        h.slat((-6.8 + k * 13.6 / 7, 7.2, -5.7), (-6.8 + (k + 1) * 13.6 / 7, 8, 7.1), OAK[1 + k % 3], sides=("up", "north", "south") + (("west",) if k == 0 else ("east",) if k == 6 else ()))
    for z in (-5.3, .7, 6.7):
        h.bar((6.4, 8, z), (6.4, 11, z), .55, .55, trim[0], sides=kit.AROUND, mirror=True)
    h.bar((6.4, 11, -5.5), (6.4, 11, 6.9), .8, .5, trim[1], mirror=True)
    h.bar((6.4, 9.5, -5.3), (6.4, 9.5, 6.7), .25, .25, trim[0], sides=("east", "west", "up"), mirror=True)
    h.slat((-2.6, 8, 1), (2.6, 9.3, 5), DARK[2], sides=kit.AROUND)  # the captain's bench and the wheel
    h.slat((-2.8, 9.3, .8), (2.8, 10, 5.1), red[1], sides=kit.OPEN)
    h.slat((-2.8, 9.8, 5), (2.8, 13, 5.8), red[1], (7, 0, 0), sides=kit.OPEN)
    h.bar((0, 8, -3.6), (0, 11, -3.6), .9, .9, DARK[1], sides=kit.AROUND)
    for turn in (0, 45, 90, 135):
        h.slat((-1.9, 10.8, -3), (1.9, 11.25, -2.6), trim[1] if turn % 90 else trim[0], (0, 0, turn), sides=("north", "south", "up", "down"))
    kit.rod(h, 1, (-3.6, -4), 8, 10.4, .5, trim[0], edges=4, ends=())
    kit.rod(h, 0, (10.8, -4), -4.2, -3, .9, trim[1], CREAM, ends=("east", "west"))
    # the boiler, its fire can be seen from behind, and the funnel
    h.slat((-3.6, 4, 9.4), (3.6, 5, 17), IRON_DARK, sides=kit.OPEN)
    kit.rod(h, 2, (0, 7.6), 9, 17.4, 3.5, ["#566273", "#495465"], "#3a4351", ends=("north", "south"))
    for z in (10, 15.6):
        kit.rod(h, 2, (0, 7.6), z, z + .9, 3.7, GOLD, GOLD_DARK, ends=())
    h.slat((-1.7, 5.9, 17.3), (1.7, 8.7, 17.7), "#22262e", sides=kit.OPEN)
    h.slat((-1.1, 6.4, 17.4), (1.1, 8.2, 17.85), lit("#ff9a3c"), sides=("south",))
    kit.rod(h, 1, (0, 12.6), 10, 28, 2.4, ["#2d323c", "#23272f"])
    kit.rod(h, 1, (0, 12.6), 10, 12.4, 2.8, GOLD, GOLD_DARK)
    kit.rod(h, 1, (0, 12.6), 21, 24.4, 2.55, red[1])
    kit.rod(h, 1, (0, 12.6), 27.2, 29, 3, [IRON_DARK, "#3a4351"], "#14171c")
    for z in (8.8, 19):
        h.bar((1.6, 26, 12.6), (kit.beam(g, z, 99), 7, z), .22, .22, IRON, sides=kit.AROUND, mirror=True)
    h.bar((2.2, 13, 15), (2.2, 19, 15), .5, .5, GOLD_DARK, sides=kit.OPEN)  # the whistle
    h.slat((1.6, 17, 14.4), (2.8, 19.4, 15.6), GOLD, sides=kit.OPEN + ("down",))
    # benches of the crew, a rope and the bell at the bow
    h.slat((3.9, 4, -11.8), (6.3, 5.3, -7.8), DARK[2], sides=kit.AROUND, mirror=True)
    h.slat((3.7, 5.3, -12), (6.6, 6, -7.6), red[1], sides=kit.OPEN, mirror=True)
    h.slat((-1.4, 9.8, -23), (1.4, 11, -19.8), trim[1], (-6, 0, 0), sides=kit.OPEN)
    paddles(s, h, g, trim, red)
    f = s.part("flaga", (5.6, 13, 21), "FLAG")
    f.bar((5.6, 7.6, 21), (5.6, 16.4, 21), .5, .5, GOLD_DARK, sides=kit.OPEN)
    for k, tone in enumerate((WHITE, "#d8402f", WHITE)):
        f.slat((5.45, 12.4 + k * 1.2, 21.2), (5.75, 13.6 + k * 1.2, 27), tone, sides=("east", "west", "south") + (("down",) if k == 0 else ("up",) if k == 2 else ()))
    s.seats = [(0, 10, 3), (5.3, 6, -10), (-5.3, 6, -10)]
    s.places["smoke"] = (0, 30, 12)
    outfit(s, naped=(0, 8, 22), ladownia=(0, 4, -13), latarnia=(0, 10, -20.4), echosonda=(4, 8, -3), wyciagarka=(-3.4, 4, -7))
    return s


def paddles(s, h, g, trim, red):
    """The two wheels, and over each of them an arch with golden rays, through which one sees it turn."""
    y, z, far = 3, 2, 8.7
    def round_about(part, radius, turns, wide, low, high, colour, sides):
        """Slats side by side on a circle around the axle, like staves."""
        for turn in turns:
            part.slat((low, y + radius - wide[1], z - wide[0] / 2), (high, y + radius, z + wide[0] / 2), colour, (turn, 0, 0),
                      about=((low + high) / 2, y, z), sides=sides, mirror=True)
    arch = [-75 + 30 * k for k in range(6)]
    stave = 2 * far * math.tan(math.radians(15))
    round_about(h, far, arch, (stave, .7), 8, 12.6, {"up": red[1], "": red[0]}, ("up", "down"))
    round_about(h, far + .3, arch, (stave + .15, 1.3), 12.4, 13.1, trim[1], ("up", "east", "down"))
    round_about(h, far - .6, [-60, -30, 0, 30, 60], (.6, far - 2.6), 12.5, 12.9, trim[0], ("east", "north", "south"))
    kit.rod(h, 0, (y, z), 12, 13.4, 2.1, trim[0], red[1], ends=("east",), mirror=True)
    h.slat((12.2, y - .7, z - far - .4), (13.2, y + .4, z + far + .4), trim[1], sides=("up", "down", "east", "west"), mirror=True)
    for way in (-1, 1):  # the brackets before and behind the wheels
        a = z + way * far
        h.bar((kit.beam(g, a + way * 5, 3) - .4, y - .1, a + way * 5.2), (12.7, y - .1, a), 1, .9, trim[1], over=.3, sides=("up", "down", "east", "west"), mirror=True)
        h.slat((8, y - .3, a - .4), (12.6, y + .4, a + .4), trim[0], sides=("up", "down", "north", "south"), mirror=True)
    w = s.part("kola", (0, y, z), "WHEEL")
    for k in range(4):
        w.slat((10.2, y - 6.8, z - .35), (10.9, y + 6.8, z + .35), "#f0dfae", (k * 45, 0, 0), sides=("east", "north", "south"), mirror=True)
    for k in range(8):
        turn = (k * 45, 0, 0)
        w.slat((9, y + 5, z - .3), (12.1, y + 7.6, z + .3), "#c8553d", turn, about=(10.5, y, z), sides=("east", "up", "north", "south"), mirror=True)
        turn = (k * 45 + 22.5, 0, 0)
        w.slat((10, y + 4.7, z - 2.2), (11.1, y + 5.4, z + 2.2), "#8f3427", turn, about=(10.5, y, z), sides=("east", "up", "down"), mirror=True)
    kit.rod(w, 0, (y, z), 9, 11.6, 1.2, GOLD_DARK, GOLD, ends=("east",), mirror=True)


def paddles(s, h, g, trim, red):
    """The two wheels, and over each of them an arch with golden rays, through which one sees it turn."""
    y, z, far = 3, 2, 8.7
    def round_about(part, radius, turns, wide, low, high, colour, sides):
        """Slats side by side on a circle around the axle, like staves."""
        for turn in turns:
            part.slat((low, y + radius - wide[1], z - wide[0] / 2), (high, y + radius, z + wide[0] / 2), colour, (turn, 0, 0),
                      about=((low + high) / 2, y, z), sides=sides, mirror=True)
    arch = [-75 + 30 * k for k in range(6)]
    stave = 2 * far * math.tan(math.radians(15))
    round_about(h, far, arch, (stave, .7), 8, 12.6, {"up": red[1], "": red[0]}, ("up", "down"))
    round_about(h, far + .3, arch, (stave + .15, 1.3), 12.4, 13.1, trim[1], ("up", "east", "down"))
    round_about(h, far - .6, [-60, -30, 0, 30, 60], (.6, far - 2.6), 12.5, 12.9, trim[0], ("east", "north", "south"))
    kit.rod(h, 0, (y, z), 12, 13.4, 2.1, trim[0], red[1], ends=("east",), mirror=True)
    h.slat((12.2, y - .7, z - far - .4), (13.2, y + .4, z + far + .4), trim[1], sides=("up", "down", "east", "west"), mirror=True)
    for way in (-1, 1):  # the brackets before and behind the wheels
        a = z + way * far
        h.bar((kit.beam(g, a + way * 5, 3) - .4, y - .1, a + way * 5.2), (12.7, y - .1, a), 1, .9, trim[1], over=.3, sides=("up", "down", "east", "west"), mirror=True)
        h.slat((8, y - .3, a - .4), (12.6, y + .4, a + .4), trim[0], sides=("up", "down", "north", "south"), mirror=True)
    w = s.part("kola", (0, y, z), "WHEEL")
    for k in range(4):
        w.slat((10.2, y - 6.8, z - .35), (10.9, y + 6.8, z + .35), "#f0dfae", (k * 45, 0, 0), sides=("east", "north", "south"), mirror=True)
    for k in range(8):
        turn = (k * 45, 0, 0)
        w.slat((9, y + 5, z - .3), (12.1, y + 7.6, z + .3), "#c8553d", turn, about=(10.5, y, z), sides=("east", "up", "north", "south"), mirror=True)
        turn = (k * 45 + 22.5, 0, 0)
        w.slat((10, y + 4.7, z - 2.2), (11.1, y + 5.4, z + 2.2), "#8f3427", turn, about=(10.5, y, z), sides=("east", "up", "down"), mirror=True)
    kit.rod(w, 0, (y, z), 9, 11.6, 1.2, GOLD_DARK, GOLD, ends=("east",), mirror=True)


ANCHOR = ("....##....", "...#..#...", "....##....", "..######..", "#...##...#", "##..##..##", ".##.##.##.", "...####...")


def galleon(name, hull, trim, cloth, mark, light, ghost=False):
    """Two masts, a castle at the stern and a figure under the bowsprit."""
    s = Ship(name, 11 / 46, 46, 17)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if ghost and noise(x, y // 2, z // 2, 3) < .12: return light
        if y <= -1: return hull[0]
        if y in (3, 6): return trim
        return hull[1 + int(noise(0, y, z // 7) * 3)]
    h.hull(46, 8, lambda t: -4 + 4 * max(0, .3 - t) * 3, 3,
           lambda t: 5 + 9 * max(0, .4 - t) + (5 if t > .72 else 0), side,
           lambda x, y, z: hull[3] if ghost else PINE[x // 2 % 3], bow=.42, stern=.86, rail=trim)
    h.put(-6, 4, 10, 5, 7, 21, hull[2])  # the castle, its deck and its lit windows
    h.put(-6, 8, 10, 5, 8, 21, hull[3] if ghost else OAK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 5, 9, x, 6, 9, light)
    h.put(-1, 4, 9, 0, 7, 9, DARK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 4, 22, x, 6, 22, light)
    for z in (-10, -5, 0, 5):  # guns
        h.both(7, 4, z, 8, 4, z + 1, "#15181d")
    h.both(1, 9, 17, 5, 9, 20, "#7d2b22" if not ghost else hull[3])
    h.put(2, 9, 12, 3, 9, 12, DARK[2])  # the wheel, low: the captain looks over it
    h.put(1, 9, 13, 4, 9, 13, trim)
    h.put(1, 11, 13, 4, 11, 13, trim)
    h.put(1, 10, 13, 1, 10, 13, trim)
    h.put(4, 10, 13, 4, 10, 13, trim)
    h.both(3, 4, -14, 5, 4, -11, hull[2])
    b = s.part("dziob", (0, 12, -28))
    b.put(-1, 11, -34, 0, 12, -19, hull[3])
    b.put(-1, 6, -26, 0, 10, -22, trim)
    b.put(-1, 11, -26, 0, 13, -24, trim)
    b.put(0, 13, -34, 0, 16, -34, hull[3])
    b.put(0, 14, -33, 0, 16, -30, mark)
    for part, z, tall, wide in (("fok", -9, 36, 10), ("grot", 6, 40, 11)):
        m = s.part(part, (0, 24, z), "SAIL")
        m.put(-1, 4, z - 1, 0, tall, z, hull[3] if ghost else DARK[2])
        m.put(-1, tall + 1, z, -1, tall + 3, z + 4, mark)
        for low, high, half in ((16, 25, wide), (28, tall - 2, wide - 3)):
            m.put(-half - 1, high + 1, z - 2, half, high + 1, z - 2, hull[3] if ghost else DARK[3])
            for y in range(low, high + 1):
                belly = round(2.4 * math.sin(math.pi * (y - low + 1) / (high - low + 3)))
                for x in range(-half, half):
                    if ghost and (noise(x // 2, y // 2, z, 4) < .17 or y < low + 4 * noise(x // 2, 0, z, 5)):
                        continue
                    c = cloth[0] if x // 4 % 2 else cloth[1]
                    if low == 16 and 17 <= y <= 24 and -5 <= x < 5 and ANCHOR[24 - y][x + 5] == "#":
                        c = mark
                    m.cubes[x, y, z - 3 - belly] = c
    s.seats = [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12)]
    outfit(s, naped=(0, 9, 21), ladownia=(0, 4, -4), latarnia=(-5, 11, 21), echosonda=(5, 9, 12), wyciagarka=(-4, 4, -1))
    return s


def frigate(name, look):
    """Two masts, a castle at the stern with lit windows and a figure under the bowsprit."""
    s = Ship(name, 11 / 46, 46, 17)
    hull, trim, wood, cloths, mark, light, rope, ghost = (look[k] for k in ("hull", "trim", "wood", "sail", "mark", "light", "rope", "ghost"))
    h = s.part("kadlub", (0, 13, -1))
    stations = [(-22.4, .4, 11, 2), (-18.6, 3.5, 9.8, 3), (-13, 6.3, 8.6, 4), (-6, 7.8, 7.7, 4), (3, 8.2, 7.2, 4), (12, 8, 7.4, 4), (22, 6.7, 8.6, 3.4)]
    g = kit.lines(stations, [(-1, .45, -2), (0, .86, 0), (.45, .97, .6), (1, 1, 1.4)])
    kit.skin(h, g, [hull[0], hull[2], hull[3], hull[1]])
    kit.strake(h, g, 2, .5, .7, trim[1], sides=("up", "east"))
    kit.strake(h, g, 3, 1.2, .8, trim[1], lift=.3)
    kit.stem(h, g, 1, 1.2, trim[0])
    # the castle: higher sides at the stern with a rail of their own
    c = kit.lines([(9.6, 8.1, 11.6, 0), (15.6, 7.7, 11.9, 0), (22, 6.8, 12.8, 0)], [(.62, 1, 0), (1, .93, 0)])
    kit.skin(h, c, [hull[2], hull[1]])
    kit.strake(h, c, 1, 1.2, .8, trim[1], lift=.3)
    h.bar(c[0][0], (c[0][1][0], c[0][1][1] + .6, c[0][1][2]), 1.2, 1.1, trim[1], sides=("north", "east", "west", "up"), mirror=True)
    kit.transom(h, g, [hull[0], hull[2], hull[2]])
    kit.transom(h, c, [hull[3]], post=trim[0])
    h.slat((-6.7, 12.9, 21.8), (6.7, 13.7, 22.7), trim[1])
    h.slat((-7, 7.6, 21.8), (7, 8.3, 22.7), trim[0])
    for x in (-4.6, 0, 4.6):
        kit.window(h, -2, 22.4, (x - 1.2, 9.2), (x + 1.2, 11.8), light, trim[0])
    kit.deck(h, g, 4, -18, 10, wood, wood[0])
    kit.deck(h, g, 6.6, -21, -15, wood[::-1], wood[0])  # a step up at the bow
    h.slat((-5.6, 4, -15.4), (5.6, 6.6, -15), hull[2], sides=("south",))
    kit.deck(h, c, 9, 9.7, 21.8, wood, wood[0])
    h.slat((-7.7, 4, 9.6), (7.7, 9, 10), hull[2], sides=("north",))  # the wall of the castle: a door between two windows
    h.slat((-7.7, 8.5, 9.2), (7.7, 9.1, 10), trim[1], sides=("north", "up", "south"))
    kit.window(h, 2, 9.6, (-1.3, 4.1), (1.3, 7.6), DARK[1] if not ghost else light, trim[0])
    for x in (-4.6, 4.6):
        kit.window(h, 2, 9.6, (x - 1.2, 5.2), (x + 1.2, 7.3), light, trim[0])
    for k in range(3):  # stairs to the captain
        h.slat((4.4, 4, 6.4 + k), (7.2, 5.2 + k * 1.3, 7.4 + k), wood[2], sides=("up", "north", "west"))
    for z in (-10.4, -5, .4, 5.8):  # guns behind their ports
        x = kit.beam(g, z, 5.2)
        h.slat((x - .3, 4.2, z - 1), (x + .22, 6.4, z + 1), trim[0], sides=("east", "up", "north", "south"), mirror=True)
        h.slat((x - .3, 4.55, z - .65), (x + 1.3, 5.85, z + .65), {"east": "#0c0e12", "": "#2a2f38"}, sides=("east", "up", "north", "south"), mirror=True)
    # the captain: a wheel that is low enough to look over it, and the bench
    h.bar((2.9, 9, 12), (2.9, 11.2, 12), .8, .8, wood[0] if ghost else DARK[1], sides=kit.AROUND)
    for turn in (0, 45, 90, 135):
        h.slat((1.4, 11, 12.5), (4.4, 11.45, 12.9), trim[1] if turn % 90 else trim[0], (0, 0, turn), sides=("north", "south", "up", "down"))
    for x in (-3.8, 2.9):
        h.slat((x - 2, 9, 17), (x + 2, 10, 20.4), look["seat"], sides=("up", "north", "east", "west"))
        h.slat((x - 2, 9, 20.4), (x + 2, 12.6, 21), look["seat"], (8, 0, 0), sides=("up", "north", "east", "west"))
    for x in (-1, 1):  # the crew sits on chests, a hatch between them
        h.slat((x * 4.4 - 1.3, 4, -13), (x * 4.4 + 1.3, 5, -9.6), wood[0], sides=kit.OPEN)
    h.slat((-2.8, 4, -4.8), (2.8, 4.7, .4), wood[0], sides=kit.OPEN)
    for k in range(3):
        h.slat((-2.3, 4, -4.4 + k * 1.6), (2.3, 4.8, -3.3 + k * 1.6), hull[0], sides=("up",))
    for z, high in ((-9, 33), (6, 36.4)):  # ropes from the rail to the masts, with steps to climb
        x, y = kit.beam(g, z, 99), 7.6
        for dz in (.8, 3.6):
            h.bar((x, y, z + dz), (.4, high, z + .4), .28, .28, rope, sides=kit.AROUND, mirror=True)
        for t in (.14, .28, .42):
            at = x + (.4 - x) * t, y + (high - y) * t
            h.bar((*at, z + .8 - .4 * t), (*at, z + 3.6 - 3.2 * t), .22, .22, rope, sides=("up", "east", "west"), mirror=True)
    if ghost:  # planks are missing, and there is something behind them that shines
        for z, y, long, high, roll in ((-15, 5.4, 3.4, .9, 8), (-9.6, 1.6, 2.6, .8, -7), (-2.4, 2.2, 4, 1, 4), (3.4, 5.6, 2, .8, -9), (9.6, 2, 3, 1.1, 6), (13, 9.6, 3, 1, -6), (17.6, 5.4, 3.6, .9, 5)):
            a, b = (7.75, 7.4) if y > 9 else (kit.beam(g, z, y) + .15, kit.beam(g, z + long, y) + .15)
            h.bar((a, y, z), (b, y, z + long), .4, high, light, roll, sides=("east",), mirror=True)
    b = s.part("dziob", (0, 12, -28))
    b.bar((0, 9.6, -19), (0, 15.4, -35), 1.5, 1.5, wood[1], sides=("up", "down", "east", "west", "north"))
    b.bar((0, 14.9, -33.4), (0, 15.6, -35.4), 1.8, 1.8, trim[1])
    figure(b, g, trim)
    masts = (("fok", -9, 36.5, 10, 7), ("grot", 6, 40, 11, 8))
    for part, z, tall, wide, top in masts:
        m = s.part(part, (0, 24, z), "SAIL")
        kit.mast(m, 0, z, 4, tall, 1.8, wood[0] if ghost else DARK[2])
        m.slat((-1.7, 26.2, z - 1.7), (1.7, 27, z + 1.7), wood[1], sides=smooth.SIDES)  # the crow's nest
        for low, high, below, above, belly, sign in ((16, 25.6, wide, wide, 3, True), (28, tall - 2.4, top, top, 2.2, False)):
            m.bar((-above - 1.4, high, z - 1.5), (above + 1.4, high, z - 1.5), 1.1, 1.2, wood[0] if ghost else DARK[3], sides=smooth.SIDES)
            torn = look["torn"].get((part, sign), ())
            tone = (lambda r, c: cloths[1 if c == 1 else 0]) if not ghost else (lambda r, c: cloths[(3, 1, 0, 0)[r]])
            spot = kit.cloth(m, lambda t: (-below + (below - above) * t, below - (below - above) * t), (low, high - .2), belly, z - 1.5, tone,
                             rows=4 if ghost else 3 if sign else 2, cols=4 if ghost else 3, back=cloths[2], holes=torn)
            for x, long in ((-.8, 2.6), (-.36, 1.2), (.1, 3), (.6, 1.6)) if ghost else ():  # rags
                m.slat((x * below - 1, low - long, spot(x * below, low)[2]), (x * below + 1, low + 2, spot(x * below, low)[2] + .3), cloths[3], (0, 0, 6 * x),
                       sides=("north", "south"))
            if sign:
                anchor(m, spot, mark, ghost)
        m.bar((0, tall, z), (0, tall + 3.6, z), .5, .5, trim[1], sides=kit.OPEN)
        m.slat((-.12, tall + .4, z + .2), (.12, tall + 3.2, z + 3.4), mark, sides=("east", "west", "up", "down"))
        m.slat((-.1, tall + 1, z + 3.3), (.1, tall + 2.6, z + 6), mark, sides=("east", "west", "up", "down", "south"))
    s.seats = [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12)]
    outfit(s, naped=(0, 5.4, 22), ladownia=(0, 4.8, -2), latarnia=(-5.6, 12.4, 21), echosonda=(5, 9, 12), wyciagarka=(-4, 4, 3.4))
    return s


def figure(b, g, trim):
    """Under the bowsprit: a golden figure whose wings lie against the bow."""
    b.bar((0, 4.4, -22.8), (0, 11.2, -25.6), 1.7, 1.6, trim[0], sides=("north", "east", "west"))
    b.slat((-1.05, 10.2, -27.2), (1.05, 12.2, -25), trim[1], (18, 0, 0))
    for k, (y, z, far) in enumerate(((9.2, -21.8, 5.4), (7.9, -21.4, 4), (6.6, -21, 2.8))):
        to = z + far
        b.bar((kit.beam(g, z, y) + .3, y - .7, z), (kit.beam(g, to, y + .6) + .35, y + .5, to), .5, .9, trim[1 - k % 2], sides=("east", "up", "down", "south"), mirror=True)


def anchor(m, spot, mark, ghost):
    """The sign on a sail: a shank with a ring, a stock and two arms."""
    def line(x1, y1, x2, y2, wide):
        (_, _, a), (_, _, b) = spot(x1, y1), spot(x2, y2)
        m.bar((x1, y1, a - .3), (x2, y2, b - .3), *((wide, .3) if abs(y2 - y1) > abs(x2 - x1) else (.3, wide)), mark, sides=("north",))
    line(0, 18.2, 0, 23, 1.1)
    line(-2, 22, 2, 22, .9)
    for x in (-1, 1):
        line(0, 18.2, x * 2.6, 19.2, 1.1)
        line(x * 2.6, 19, x * 3.8, 21, 1)
        line(x * .1, 24.7, x * .95, 23.75, .5)
        line(x * .1, 22.8, x * .95, 23.75, .5)


def fregata():
    s = frigate("fregata", {
        "hull": [coat(0, .5), coat(0, .68), coat(0, .84), coat(0, 1)], "trim": coat(1, .74, 1), "wood": PINE, "sail": coat(2, .96, 1, .9),
        "mark": "#c8372b", "light": WARM, "rope": "#7d6a4c", "seat": "#a8322a", "torn": {}, "ghost": False})
    s.coats = ["#34507e", GOLD, "#fffaee"]
    return s


def widmo():
    """The ghost ship: rotten planks with green light behind them and sails in rags."""
    glow, bright = lit("#5dffb0"), lit("#d6ffec")
    return frigate("widmo", {
        "hull": ["#142220", "#1f3532", "#274340", "#2e4f4a"], "trim": ["#3d7362", "#57a088"], "wood": ["#1d302e", "#233a37", "#2a4541", "#30504b"],
        "sail": (lit("#4fe3a4"), lit("#41d398"), lit("#36b683"), lit("#33bd86")), "mark": bright, "light": glow, "rope": "#3d6a5e", "seat": "#24403b",
        "torn": {("fok", True): {(0, 0), (1, 3), (2, 0)}, ("fok", False): {(0, 3), (1, 0), (3, 3)},
                 ("grot", True): {(0, 3), (1, 0), (3, 3)}, ("grot", False): {(0, 0), (1, 0), (2, 3), (0, 2)}}, "ghost": True})


SHIPS = (tratwa, lodz, zaglowka, kuter, parowiec, fregata, widmo)
