"""Jak złowić Lewiatana: little films that show what a hand has to do now (Java: Gestures.java).

The mouse travels to one side again and again, along a bold arrow; a finger clicks a key, or stays on the space bar while the ring around
it fills with light. A click has no plate behind it, a hold has one, so they differ even in a still picture. The films are characters of the font mchosting:lowisko_hol, one for every picture, and lie above the middle of the
screen; lowisko_hol.py puts them there together with everything else of a fight. Which picture is seen in which tick of a film goes into
lowisko/src/main/resources/gesty.json.

A plate looks like the porthole of a ship: a wooden ring with brass and nails, dark water inside. Every picture is put together from
layers: functions that draw one small thing each, and put(), which says where it lies. All of them are drawn on the same paper of
WIDE x HIGH pixels of the screen, with its middle MID on that of the screen and its upper edge TOP pixels below it.

Run it: python3 resourcepack/lowisko_hol.py
"""
import json
import math
import os

from PIL import Image

import lowisko_hol as hol
from lowisko_hol import GOLD, INK, KEY_HIGH, KEY_WIDE, SPACE_WIDE, TWICE, WOOD, WOOD_DARK, WOOD_LIGHT, rimmed, sheet

RESOURCE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lowisko", "src", "main", "resources", "gesty.json")

# The first character of the films.
FIRST = 0xE400

WIDE, HIGH, MID, TOP = 146, 58, 73, -108

# The mouse has the colours of the keys (lowisko_hol.key); gold means "do it", green means "good, it stays down".
CREAM, CREAM_LIGHT, CREAM_DARK, SIDE = (238, 232, 218), (255, 255, 255), (206, 196, 180), (146, 134, 124)
SUN, SUN_LIGHT, SUN_DARK = (255, 201, 60), (255, 236, 150), (214, 138, 34)
LEAF, LEAF_LIGHT, LEAF_DARK = (107, 235, 107), (206, 255, 190), (52, 168, 84)
SEA = ((36, 98, 142), (26, 76, 120), (19, 58, 100), (14, 42, 84))
FOAM = (120, 196, 226)
GLOVE = {"o": INK, "h": (255, 224, 186), "s": (242, 190, 142), "d": (208, 144, 102),
         "Y": (255, 214, 92), "y": (232, 176, 52), "w": (184, 128, 34)}


# ---------------------------------------------------------------- shapes

def depth(x, y, wide, high, corner):
    """How far a pixel lies below the edge of a rounded box; negative outside of it."""
    a, b = abs(x + .5 - wide / 2) - wide / 2 + corner, abs(y + .5 - high / 2) - high / 2 + corner
    return corner - math.hypot(max(a, 0), max(b, 0)) - min(max(a, b), 0)


def around(x, y, wide, high):
    """Where on the edge of a pill a pixel lies: 0 at its top, then clockwise up to 1."""
    r = high / 2
    flat = wide / 2 - r
    a, b = x + .5 - wide / 2, y + .5 - high / 2
    whole = 4 * flat + 2 * math.pi * r
    if abs(a) <= flat:
        way = a if b < 0 else 2 * flat + math.pi * r - a
    elif a > 0:
        way = flat + r * (math.atan2(b, a - flat) + math.pi / 2)
    else:
        way = 3 * flat + math.pi * r + r * (math.atan2(-b, -a - flat) + math.pi / 2)
    return way / whole % 1


def painted(rows, colours):
    """A picture from rows of letters, each letter one colour."""
    image, _ = sheet(max(map(len, rows)), len(rows))
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark in colours:
                image.putpixel((x, y), colours[mark] + (255,))
    return image


def flipped(image):
    """The mirror image, left and right changed."""
    return image.transpose(Image.Transpose.FLIP_LEFT_RIGHT)


def upside_down(image):
    """The mirror image, top and bottom changed."""
    return image.transpose(Image.Transpose.FLIP_TOP_BOTTOM)


def faded(image, solid):
    """The same picture, partly transparent."""
    out = image.copy()
    out.putalpha(image.getchannel("A").point(lambda a: a * solid // 255))
    return out


def recoloured(image, colours):
    """The same picture with some of its colours changed."""
    out = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = image.getpixel((x, y))
            if (r, g, b) in colours:
                out.putpixel((x, y), colours[r, g, b] + (a,))
    return out


def capped(key, colours):
    """A key with its cap in gold ("now!") or in green ("good, it stays down")."""
    light, plain, dark = colours
    return recoloured(key, {CREAM_LIGHT: light, CREAM: plain, CREAM_DARK: dark, SIDE: dark})


def put(canvas, image, left, top):
    """Lays a layer on the picture; what lies outside is cut off. The font can only step 2 pixels sideways, so all places are even."""
    assert (left - MID) % 2 == 0 and image.width % 2 == 0, (left - MID, image.width)
    whole, _ = sheet(*canvas.size)
    whole.paste(image, (left, top))
    canvas.alpha_composite(whole)


# ---------------------------------------------------------------- the porthole

RIM = 6


def water(wide, high):
    """The dark water in the porthole, with a few waves and the shine of the glass."""
    image, _ = sheet(wide, high)
    corner = high / 2
    for y in range(high):
        for x in range(wide):
            if depth(x, y, wide, high, corner) > RIM - 1:
                sway = round(1.5 * math.sin(x * .22))
                band = min(3, max(0, (y - RIM + sway) * 4 // (high - 2 * RIM)))
                image.putpixel((x, y), SEA[band] + (255,))
    return image


def ring(wide, high):
    """The wooden ring with a line of brass and nails."""
    image, _ = sheet(wide, high)
    corner = high / 2
    for y in range(high):
        for x in range(wide):
            deep = depth(x, y, wide, high, corner)
            if deep <= 0 or deep > RIM:
                continue
            slope = (x + .5 - wide / 2) / (wide / 2) * .5 + (y + .5 - high / 2) / (high / 2)
            if deep <= 1 or deep > RIM - 1:
                colour = INK
            elif deep > RIM - 2:
                colour = (150, 112, 56) if slope < 0 else GOLD
            elif deep <= 2:
                colour = WOOD_LIGHT if slope < -.2 else WOOD_DARK if slope > .3 else WOOD
            else:
                colour = WOOD
            image.putpixel((x, y), colour + (255,))
    # The shine of the glass, and four nails.
    for y in range(high):
        for x in range(wide):
            if RIM + 1 < depth(x, y, wide, high, corner) <= RIM + 3 and x < corner and -.72 < (y + .5 - corner) / corner < -.12:
                image.putpixel((x, y), (255, 255, 255, 90))
    turn = round(corner * .66) if wide - high < 4 else 0
    for x in (corner - turn, wide - corner + turn - 2):
        for y in ((2, high - 4) if not turn else (corner - turn, high - corner + turn - 2)):
            for a, b in ((0, 0), (1, 0), (0, 1), (1, 1)):
                image.putpixel((round(x) + a, round(y) + b), (GOLD if a + b < 2 else (150, 112, 56)) + (255,))
    return image


def ring_light(wide, high, share, colours, first=0.):
    """The part of the ring that is filled with light, clockwise from its top or from another part of it."""
    light, plain, dark = colours
    image, _ = sheet(wide, high)
    corner = high / 2
    for y in range(high):
        for x in range(wide):
            deep = depth(x, y, wide, high, corner)
            if 1 < deep <= RIM - 1 and (around(x, y, wide, high) - first) % 1 < share:
                image.putpixel((x, y), (light if deep <= 2 else dark if deep > RIM - 2 else plain) + (255,))
    return image


# ---------------------------------------------------------------- the mouse

SMALL, MIDDLE, BIG = (20, 26, 9), (24, 32, 10), (28, 36, 12)


def mouse(size=SMALL):
    """A computer mouse from above: two buttons, a wheel, a round back."""
    wide, high, corner = size
    image, _ = sheet(wide, high)
    half, split = wide // 2, round(high * .46)
    for y in range(high):
        for x in range(wide):
            deep = depth(x, y, wide, high, corner)
            if deep <= 0:
                continue
            low = y > high / 2
            if deep <= 1 or x in (half - 1, half) and y < split or y == split:
                colour = INK
            elif low and depth(x, y + 3, wide, high, corner) <= 1:
                colour = SIDE
            elif low and depth(x, y + 4, wide, high, corner) <= 1 or y == split - 1:
                colour = CREAM_DARK
            elif deep <= 2 and not low or y == split + 1:
                colour = CREAM_LIGHT
            else:
                colour = CREAM
            image.putpixel((x, y), colour + (255,))
    image.paste(wheel(high // 4), (half - 2, high // 7 - 1))
    return image


def wheel(tall):
    """The wheel between the buttons."""
    image, d = sheet(4, tall + 2)
    d.rectangle((0, 0, 3, tall + 1), INK + (255,))
    for y in range(tall):
        d.line((1, y + 1, 2, y + 1), ((120, 196, 226) if y % 2 == 0 else (60, 120, 160)) + (255,))
    return image


RAISED = 3


def button(side, down, colours, size=BIG):
    """The left (-1) or right (1) button in colour. It stands RAISED pixels higher than the mouse until it is pressed."""
    wide, high, corner = size
    light, plain, dark = colours
    half, split = wide // 2, round(high * .46)
    image, _ = sheet(wide, split + 1 + RAISED)
    own = [(x, y) for y in range(split + 1) for x in range(wide)
           if (x >= half) == (side > 0) and depth(x, y, wide, high, corner) > 0]
    edge = {(x, y) for x, y in own if depth(x, y, wide, high, corner) <= 1 or x in (half - 1, half) or y == split}
    if not down:
        for x, y in own:
            for lift in range(RAISED):
                image.putpixel((x, y + RAISED - lift), (INK if (x, y) in edge and (y < split or lift == 0) else dark) + (255,))
    for x, y in own:
        deep = depth(x, y, wide, high, corner)
        if (x, y) in edge:
            colour = INK
        elif down:
            colour = dark if deep <= 2 else light if y < split - 3 and deep > 3.5 else plain
        else:
            colour = light if deep <= 2.2 or y == 2 else plain
        image.putpixel((x, y + (RAISED if down else 0)), colour + (255,))
    return image


def cable(high, sway=0, lean=1):
    """The cable of the mouse. It bends by sway to where the mouse came from; its foot is at x 15, in the last row but one."""
    image, _ = sheet(32, high + 2)
    for y in range(high):
        up = high - 1 - y
        x = 15 + round(sway * (up / 9) ** 2 + lean * 2.2 * math.sin(up * math.pi / 11))
        for i in range(2):
            if 0 < x + i < 31:
                image.putpixel((x + i, y + 1), ((214, 204, 190) if i == 0 else SIDE) + (255,))
    return rimmed(image, INK)


# ---------------------------------------------------------------- arrows, finger, rays

def arrow_up(wide, high, shaft):
    """A bold arrow upwards, light from its left; the other directions are this one turned."""
    image, _ = sheet(wide, high)
    head = wide // 2
    for y in range(1, high - 1):
        for x in range(1, wide - 1):
            off = abs(x + .5 - wide / 2)
            far = y - .5 if y < head else shaft / 2 - .5
            if off <= far:
                if off > far - 1.5 if y < head else off > far - 1:
                    colour = SUN_LIGHT if x < wide / 2 else SUN_DARK
                elif y == high - 2 or y == head - 1 and off > shaft / 2:
                    colour = SUN_DARK
                else:
                    colour = SUN
                image.putpixel((x, y), colour + (255,))
    return rimmed(image, INK)


def arrow_side(sign, long, wide, shaft):
    """The same arrow lying down, to the left (-1) or to the right (1), light from above."""
    left = flipped(arrow_up(wide, long, shaft)).transpose(Image.Transpose.ROTATE_90)
    return left if sign < 0 else flipped(left)


POINTING = (
    "...oooooooooo...",
    "..oYYYYYYYYYyo..",
    "..oYyyyyyyyywo..",
    "..oyyyyyyyyywo..",
    "...oooooooooo...",
    "...ohssssssdo...",
    "..ohsssssssssdo.",
    ".ohssssssssssdo.",
    ".ohsssssssssssdo",
    "ohsssssssssssddo",
    "ohsoossssosssodo",
    "ohsohsssoosssodo",
    ".ohohssdohsdohdo",
    ".ooohssdoddoddo.",
    "...ohssdoooooo..",
    "...ohssdo.......",
    "...ohssdo.......",
    "...ohssdo.......",
    "...ohhsdo.......",
    "....ohdo........",
    ".....oo.........",
)


OPEN = (
    ".......oooooooooo.....",
    "......oYYYYYYYYYyo....",
    "......oYyyyyyyyywo....",
    "......oyyyyyyyyywo....",
    ".......oooooooooo.....",
    "......ohssssssssdo....",
    "...ooohssssssssssdo...",
    "..ohsshsssssssssssdo..",
    ".ohssdhssssssssssssdo.",
    ".ohsdohsssssssssssssdo",
    ".ohdoohssohssohssossdo",
    "..oo.ohsdohsdohsdohsdo",
    "....ohsdoohsdohsdohsdo",
    "....ohsdoohsdohsdohsdo",
    "...ohsdo.ohsdohsdohdo.",
    "...ohdo..ohsdohsdooo..",
    "....oo...ohsdohdo.....",
    ".........ohdooo.......",
    "..........oo..........",
)


def open_hand():
    """The same hand that has let go; its middle is at x 12."""
    return painted(OPEN, GLOVE)


def finger():
    """A hand in the sleeve of a raincoat that presses something with its finger; the tip is at x 6, y 20."""
    return painted(POINTING, GLOVE)


RAYS = 30


def rays(angles, first, last):
    """Short strokes that fly away from one point and say "now!". Angles from the top, clockwise; the point is at (RAYS, RAYS)."""
    image, _ = sheet(2 * RAYS, 2 * RAYS)
    for angle in angles:
        dx, dy = math.sin(math.radians(angle)), -math.cos(math.radians(angle))
        for i in range(first * 2, last * 2 + 1):
            a, b = round(RAYS + dx * i / 2 - 1), round(RAYS + dy * i / 2 - 1)
            for p, q in ((0, 0), (1, 0), (0, 1), (1, 1)):
                image.putpixel((a + p, b + q), (SUN_LIGHT if i > last * 2 - 3 else SUN) + (255,))
    return rimmed(image, INK)


AIR = 4


def halo(wide, colour, grow=0, thick=2):
    """The light around a key, or a ring that has spread from it by some pixels; AIR pixels of empty paper around the key."""
    w, h = wide + 2 * grow, KEY_HIGH + 2 * grow
    image, _ = sheet(wide + 2 * AIR, KEY_HIGH + 2 * AIR)
    for y in range(h):
        for x in range(w):
            if 0 < depth(x, y, w, h, 5 + grow) <= thick:
                image.putpixel((x + AIR - grow, y + AIR - grow), colour + (255,))
    return image


def wake(sign, long):
    """Foam behind a mouse that goes to one side, above and below the shaft of the arrow."""
    image, d = sheet(40, 26)
    for y, first, part, light, colour in ((0, 7, .6, (206, 240, 250), FOAM), (8, 2, 1, SUN_LIGHT, SUN_LIGHT),
                                          (20, 2, .9, (206, 240, 250), FOAM), (23, 6, .5, (206, 240, 250), FOAM)):
        for i, each in enumerate((light, colour)):
            d.line((first, y + i, first + round(long * part), y + i), each + (255,))
    return image if sign < 0 else flipped(image)


def wake_below(sign, long):
    """The same foam, for a mouse that goes up or down."""
    image, d = sheet(20, 20)
    for x, part in ((3, .6), (7, 1), (11, 1), (15, .6)):
        d.rectangle((x, 0, x + 1, round(long * part)), FOAM + (255,))
        d.line((x, 0, x, round(long * part)), (206, 240, 250, 255))
    return image if sign < 0 else upside_down(image)


def well(wide, high=KEY_HIGH):
    """The dark hole into which a key sinks."""
    image, _ = sheet(wide, high)
    for y in range(high):
        for x in range(wide):
            if depth(x, y, wide, high, 5) > 1:
                image.putpixel((x, y), (62, 46, 50, 255))
    return image


# ---------------------------------------------------------------- the films

GOLDEN, GREEN, WHITE = (SUN_LIGHT, SUN, SUN_DARK), (LEAF_LIGHT, LEAF, LEAF_DARK), ((255, 255, 255), (228, 228, 228), (180, 180, 180))
SPACE = hol.written(hol.SMALL, "SPACJA", 2)

# The way of the mouse in one loop, in parts of the whole: it waits, goes with a jerk, waits, and is back at its place.
WAY = (0, 0, 0, -.03, .06, .22, .48, .76, .94, 1.03, 1, 1, 1, 1, 1, 0)
# How solid the mouse is: it fades away at the end, so that nobody sees it go back.
SEEN = (255,) * 14 + (110, 130)


def pushed(tick):
    """The mouse gives the arrow a little push at the end of its way."""
    return {9: 2, 10: 2}.get(tick, 0)


SIDEWAYS, UPRIGHT = (144, 48, 9), (100, 58, 0)


def reached(arrow, tick):
    """The arrow lights up when the mouse has come to its head."""
    return recoloured(arrow, {SUN: SUN_LIGHT, SUN_LIGHT: (255, 255, 255)}) if pushed(tick) else arrow


def swing_side(tick, sign):
    """The mouse goes to the left (sign -1) or to the right (1) along the arrow."""
    canvas, _ = sheet(WIDE, HIGH)
    wide, high, top = SIDEWAYS
    left = MID - wide // 2
    way = [sign * (2 * round(part * 66 / 2) - 42) for part in WAY]
    x, y = MID + way[tick] - 12, top + 12
    put(canvas, water(wide, high), left, top)
    put(canvas, reached(arrow_side(sign, 124, 34, 12), tick), MID - 62 + sign * pushed(tick), top + 7)
    speed = abs(way[tick] - way[tick - 1]) if 4 <= tick <= 9 else 0
    if speed > 4:
        put(canvas, wake(sign, min(34, speed * 3 // 2)), x + 22 if sign < 0 else x - 38, y + 3)
    put(canvas, faded(cable(9, -sign * speed * .4, -sign), SEEN[tick]), x - 4, y - 9)
    put(canvas, faded(mouse(MIDDLE), SEEN[tick]), x, y)
    put(canvas, ring(wide, high), left, top)
    return canvas


def swing_height(tick, sign):
    """The mouse goes up (sign -1) or down (1) between two arrows."""
    canvas, _ = sheet(WIDE, HIGH)
    wide, high, top = UPRIGHT
    left = MID - wide // 2
    way = [17 + sign * (round(part * 26) - 13) for part in WAY]
    y = way[tick]
    put(canvas, water(wide, high), left, top)
    arrow = reached(arrow_up(24, 40, 10), tick)
    arrow = arrow if sign < 0 else upside_down(arrow)
    for x in (-38, 14):
        put(canvas, arrow, MID + x, 9 + sign * pushed(tick))
    speed = abs(way[tick] - way[tick - 1]) if 4 <= tick <= 9 else 0
    if speed > 2:
        put(canvas, wake_below(sign, min(18, speed * 2)), MID - 10, y + 26 if sign < 0 else y - 20)
    put(canvas, ring(wide, high), left, top)
    # Some of the cable always lies over the ring, or a mouse at the upper end looks like a pill.
    put(canvas, faded(cable(y), SEEN[tick]), MID - 16, 0)
    put(canvas, faded(mouse(), SEEN[tick]), MID - 10, y)
    return canvas


def lit(shape):
    """The ring of one of these plates full of light, white: the plugin gives it a colour when the mouse has done it, or has not."""
    canvas, _ = sheet(WIDE, HIGH)
    wide, high, top = shape
    put(canvas, ring_light(wide, high, 1, WHITE), MID - wide // 2, top)
    return canvas


# How far the rays of a click have come, step 1 to 3: around a finger, and around the button of a mouse.
FLIGHT, SPARKS = ((17, 19), (18, 25), (23, 27)), ((17, 21), (19, 28), (25, 29))
# For each tick of a click: how high the hand is, whether the key is down, the step of the rays.
TAP = ((10, 0, 0), (10, 0, 0), (11, 0, 0), (5, 0, 0), (0, 1, 1), (0, 1, 2), (0, 1, 3), (4, 0, 0),
       (8, 0, 0), (10, 0, 0), (10, 0, 0), (10, 0, 0))


def tap(tick, rows, wide):
    """The finger clicks a key: down and up again at once."""
    canvas, _ = sheet(WIDE, HIGH)
    lift, down, step = TAP[tick]
    left, top = MID - wide // 2, 26
    put(canvas, halo(wide, SUN_LIGHT if down else SUN), left - AIR, top - AIR)
    if down:
        put(canvas, well(wide), left, top)
    cap = hol.key(rows, wide, down)
    put(canvas, capped(cap, GOLDEN) if down else cap, left, top)
    if step:
        put(canvas, rays((-62, -38, 38, 62), *FLIGHT[step - 1]), MID - RAYS, 36 - RAYS)
    put(canvas, finger(), MID - 6, 14 - lift)
    return canvas


def bar(lift, down, share, cap=None, glints=None, hand=finger, colours=GREEN, waits=False):
    """
    The space bar in a porthole whose ring fills with light while the bar is down.

    lift: how high the hand is above it; cap: the colours of the bar; glints: where two lights run around the full ring;
    waits: the bar is still to be pressed
    """
    canvas, _ = sheet(WIDE, HIGH)
    wide, high, top = 100, 44, 14
    left, key_left, key_top = MID - wide // 2, MID - SPACE_WIDE // 2, 21
    put(canvas, water(wide, high), left, top)
    put(canvas, ring(wide, high), left, top)
    put(canvas, ring_light(wide, high, share, colours), left, top)
    if glints is not None:
        for first in (glints, glints + .5):
            put(canvas, ring_light(wide, high, .1, (WHITE[0], colours[0], colours[0]), first), left, top)
    if down:
        put(canvas, well(SPACE_WIDE), key_left, key_top)
    if waits:
        put(canvas, halo(SPACE_WIDE, SUN), key_left - AIR, key_top - AIR)
    key = hol.key(SPACE, SPACE_WIDE, down)
    put(canvas, capped(key, cap) if cap else key, key_left, key_top)
    put(canvas, hand(), MID - (6 if hand is finger else 12), 10 - lift)
    return canvas


def round_and_round(tick):
    """Where the two lights are that say "go on like this"."""
    return tick // 2 / 20


def hold(tick):
    """The finger presses the space bar and stays there: the ring fills, and then two lights go round and round."""
    if tick < 3 or tick >= 42:
        return bar({2: 5, 42: 5}.get(tick, 10), False, 0, waits=True)
    share = min(1, (tick - 1) // 2 / 10)
    return bar(0, True, share, cap=GREEN, glints=round_and_round(tick - 21) if share == 1 else None)


def held(tick):
    """The bar is down and all is well."""
    return bar(0, True, 1, cap=GREEN, glints=round_and_round(tick))


# Two arrows rise beside the hand that has let go, fade away and rise again: how low they are, and how solid.
RISE = ((9, 110), (7, 200), (6, 255), (4, 255), (3, 255), (1, 200), (0, 110))


def release(tick):
    """The hand lets go: the bar comes up. Nothing is green before that, green would say "keep it down"."""
    if tick < 2:
        return bar(0, True, 1, cap=GOLDEN, colours=GOLDEN)
    since = tick - 2
    canvas = bar((4, 8, 10)[min(2, since)], False, 0, hand=open_hand if since else finger)
    if since > 1:
        low, solid = RISE[(since - 2) % len(RISE)]
        for x in (-32, 14):
            put(canvas, faded(arrow_up(18, 17, 6), solid), MID + x, low)
    return canvas


def released(_):
    """The hand is off the bar, and that is right for now."""
    return bar(10, False, 1, hand=open_hand)


def click(tick):
    """The right button of a mouse goes down and comes up again at once."""
    canvas, _ = sheet(WIDE, HIGH)
    x, y, down = MID - 14, 18, 3 <= tick <= 5
    # No longer, or it lies over the two lines of the tutorial on a small screen.
    put(canvas, cable(8), MID - 16, 9)
    put(canvas, mouse(BIG), x, y)
    put(canvas, button(1, down, GOLDEN), x, y - RAISED)
    put(canvas, wheel(9), MID - 2, y + 4)
    if down:
        put(canvas, rays((8, 48, 88), *SPARKS[tick - 3]), MID + 6 - RAYS, y + 12 - RAYS)
    return canvas


def films():
    """All of them by name, each as a list with one picture for every tick."""
    all_ = {
        "swing_left": [swing_side(tick, -1) for tick in range(len(WAY))],
        "swing_right": [swing_side(tick, 1) for tick in range(len(WAY))],
        "swing_up": [swing_height(tick, -1) for tick in range(len(WAY))],
        "swing_down": [swing_height(tick, 1) for tick in range(len(WAY))],
        "swing_left_end": [swing_side(11, -1)],
        "swing_right_end": [swing_side(11, 1)],
        "swing_up_end": [swing_height(11, -1)],
        "swing_down_end": [swing_height(11, 1)],
        "ring_side": [lit(SIDEWAYS)],
        "ring_height": [lit(UPRIGHT)],
        "click": [click(tick) for tick in range(9)],
        "hold": [hold(tick) for tick in range(44)],
        "held": [held(tick) for tick in range(20)],
        "release": [release(tick) for tick in range(18)],
        "released": [released(0)],
        "tap": [tap(tick, SPACE, SPACE_WIDE) for tick in range(1, 11)],
    }
    return all_ | {f"tap_{letter.lower()}": [tap(tick, rows, KEY_WIDE) for tick in range(len(TAP))]
                   for letter, rows in hol.LETTERS.items()}


def even(low, high):
    """The same stretch, or one pixel more at an end that lies between two pixels of the font."""
    return low - low % TWICE, high + high % TWICE


def add(signs):
    """Puts the films into the font; pictures that look the same are one character, also in different films."""
    char, seen, told = FIRST, {}, {}
    for name, frames in films().items():
        boxes = [frame.getbbox() for frame in frames]
        # Both sides are counted from the middle of the screen.
        left, right = even(min(box[0] for box in boxes) - MID, max(box[2] for box in boxes) - MID)
        top, low = min(box[1] for box in boxes), max(box[3] for box in boxes)
        new, ticks = [], ""
        for frame in frames:
            cut = frame.crop((left + MID, top, right + MID, low))
            what = left, top, cut.size, cut.tobytes()
            if what not in seen:
                seen[what] = chr(char + len(new))
                new.append((TOP + top, cut))
            ticks += seen[what]
        if new:
            signs.add("film_" + name, char, new)
            char += len(new)
        told[name] = {"left": left, "wide": right - left, "ticks": ticks}
    with open(RESOURCE, "w", encoding="utf-8") as out:
        json.dump(told, out, indent=1)
        out.write("\n")
