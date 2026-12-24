"""Wings as real 3D models: a left and a right one for each pair, which the plugin holds at the shoulder
blades and moves (Wearers.updateWings, WingPose). Every feather, shard, bone and flower is a part of its own that
stands at its own angle and overlaps the next one (tools: wings3d_kit.py).

    python3 resourcepack/wings3d.py board.png [name ...]     # on a player seen from behind, as the game shows them

The models are "<name>_p" (reaches to +x) and "<name>_l" (its mirror image), with the joint at the edge of the model.
"""

import math
import sys

import numpy as np
from PIL import Image, ImageDraw

import wings3d_kit as kit3d
from fewer import fewer
from wings3d_kit import PX, Wing, bar, bezier, feather, jewel, mix, ramp, rgb, sparkle, towards, turn


def along(path, t):
    """A place on a path of points, t from 0 to 1."""
    t = max(0.0, min(1.0, t)) * (len(path) - 1)
    i = min(int(t), len(path) - 2)
    return path[i] + (path[i + 1] - path[i]) * (t - i)


def row(
    wing,
    path,
    count,
    start,
    end,
    turns,
    lengths,
    widths,
    depth,
    paint,
    *,
    roll=9,
    pitch=3,
    curve=0,
    lift=0,
    thick=0.32,
    sides="nsewu",
    light=0,
    bow=1.0,
    jitter=1.5,
):
    """Feathers side by side along the arm. turns, lengths and widths are the values at the body, on the way and at the
    wing's end; paint(t, length, width) draws one."""
    rnd = wing.rnd
    for i in range(count):
        t = i / max(1, count - 1)
        # The last ones stick out over the arm, where the side towards the body shows as well.
        seen = sides if t < 0.7 or "n" in sides else sides + "n"
        at = along(path, start + (end - start) * t) + np.array((0, 0, depth))
        n = len(turns) - 1

        def value(stops):
            k = min(int(t * n), n - 1)
            return stops[k] + (stops[k + 1] - stops[k]) * (t * n - k)

        length = value(lengths) * rnd.uniform(0.94, 1.06)
        width = value(widths)
        # Every other feather a hair higher, so that two neighbours never lie in one plane.
        wing.slice(
            paint(t, length, width),
            at + (0, 0, 0.05 * (i % 2)),
            value(turns) + rnd.uniform(-jitter, jitter),
            thick,
            pitch,
            roll,
            curve if not callable(curve) else curve(t),
            lift,
            seen,
            light,
        )


def arm(wing, path, picture, wide, thin, depth=0.35, every=3, light=0, flat=1.0):
    """The arm of a feathered wing: a rod over the roots of the feathers, seen from both sides."""
    spots = [tuple(p + np.array((0, 0, depth))) for p in path[::every]]
    wing.horn(picture, [spots[0], spots[0]] if len(spots) < 3 else spots, wide, thin, len(spots) - 1, flat, light)


# The arm of the feathered wings: out of the back, up over the shoulder and out to the last feathers.
ARM = [(0, 0), (2.4, -0.9), (3.0, 4.4), (5.0, 6.6), (8.2, 7.6)]
FAN = (-97, -84, -58, -22, 14, 46)


def fallen():
    """Black feathers with glowing ends on an arm of thorns."""
    w = Wing(6)
    rnd = w.rnd
    path = bezier(ARM, 24)
    shadow, light = "#050309", "#c8a0ff"

    def long(t, length, width):
        return feather(
            rnd,
            length,
            width,
            ("#120d1c", "#251b3a", "#4a3070"),
            shadow,
            light,
            tip="#c01c34",
            tip_at=0.86,
            shaft="#e03048",
            slits=3,
            skew=0.5,
            power=1.6,
            blunt=1.2,
            slant=0.3,
        )

    def middle(t, length, width):
        return feather(
            rnd,
            length,
            width,
            ("#170f26", "#33204e", "#5c3a80"),
            shadow,
            light,
            tip="#d82840",
            tip_at=0.86,
            shaft="#ff4a5a",
            slits=3,
            skew=0.45,
            power=1.6,
            blunt=1.1,
            slant=0.3,
        )

    def short(t, length, width):
        return feather(
            rnd,
            length,
            width,
            ("#1c1230", "#432456", "#7a2c5c"),
            shadow,
            "#ffa0b0",
            tip="#ff4a58",
            tip_at=0.84,
            slits=1,
            skew=0.35,
            blunt=0.9,
            power=1.7,
        )

    def cover(t, length, width):
        return feather(rnd, length, width, ("#120c1c", "#1f1530", "#3a2050"), shadow, light, slits=1, skew=0.3, blunt=0.8)

    row(
        w,
        path,
        13,
        0.1,
        1.0,
        FAN,
        (8.6, 11.2, 11.6, 10.6, 9.4, 7.8),
        (2.5, 2.7, 2.9, 2.8, 2.6, 2.3),
        -0.35,
        long,
        curve=8,
        lift=-4,
    )
    row(
        w,
        path,
        12,
        0.1,
        0.99,
        (-94, -78, -50, -14, 20, 49),
        (5.8, 7.6, 8.0, 7.4, 6.6, 5.6),
        (2.2, 2.4, 2.6, 2.6, 2.4, 2.0),
        0.05,
        middle,
        curve=8,
        lift=4,
        sides="sewu",
    )
    row(
        w,
        path,
        11,
        0.12,
        0.97,
        (-88, -68, -40, -4, 28, 52),
        (3.7, 4.8, 5.2, 4.8, 4.4, 3.8),
        (1.9, 2.1, 2.3, 2.2, 2.0, 1.8),
        0.45,
        short,
        curve=6,
        lift=8,
        sides="sewu",
    )
    row(
        w,
        path,
        10,
        0.12,
        0.95,
        (-80, -58, -30, 6, 34, 54),
        (2.0, 2.6, 2.8, 2.7, 2.5, 2.2),
        (1.6, 1.8, 1.9, 1.8, 1.7, 1.5),
        0.8,
        cover,
        curve=4,
        lift=10,
        sides="sewu",
    )
    row(
        w,
        path,
        9,
        0.12,
        0.97,
        (-90, -72, -44, -8, 26, 50),
        (4.4, 5.6, 6.0, 5.6, 5.0, 4.2),
        (2.2, 2.4, 2.5, 2.4, 2.2, 1.9),
        -0.75,
        cover,
        lift=-6,
        sides="newu",
    )
    bone = bar(4, 40, ("#2c2438", "#1c1626", "#3a2f4c"), shadow, "#b8a8d8", rnd, seams=8)
    arm(w, path, bone, 1.3, 0.6, 0.95, 2)
    thorn = bar(3, 12, ("#2c2438", "#6a5a86", "#d8ccf0"), shadow, "#ffffff", rnd)
    for t, long_, angle in ((0.48, 1.8, 120), (0.62, 2.3, 112), (0.78, 2.8, 100), (0.93, 2.4, 78)):
        at = along(path, t) + np.array((0, 0, 0.9))
        way = np.array((math.cos(math.radians(angle)), math.sin(math.radians(angle)), 0.15))
        w.horn(
            thorn, [tuple(at), tuple(at + way * long_ * 0.6), tuple(at + way * long_ + np.array((0.7, -0.1, 0)))], 0.75, 0.2, 4
        )
    jewel(w, "#4a4060", "#1c1626", "#8a7cb0", "#e02840", "#8a1020", "#ff8a90")
    return w


def angel():
    """S05: white feathers, the long ones dipped in gold, on an arm of golden plates."""
    w = Wing(5)
    rnd = w.rnd
    path = bezier(ARM, 24)
    shadow, light, gold = "#5c5a86", "#ffffff", "#f0b428"

    def white(tipped, colors=("#8884b4", "#c8c4e0", "#f6f4fc"), **more):
        def draw(t, length, width):
            gilded = tipped if isinstance(tipped, bool) else rnd.random() < tipped
            return feather(
                rnd,
                length,
                width,
                colors,
                shadow,
                light,
                tip=gold if gilded else None,
                tip_at=0.86,
                skew=0.5,
                slant=0.35,
                contrast=1.25,
                **more,
            )

        return draw

    row(
        w,
        path,
        13,
        0.1,
        1.0,
        FAN,
        (9.0, 11.8, 11.8, 10.6, 9.8, 8.4),
        (2.5, 2.7, 2.9, 2.8, 2.6, 2.3),
        -0.35,
        white(0.8, slits=2, power=1.6, blunt=1.2),
        curve=9,
        lift=-4,
    )
    row(
        w,
        path,
        12,
        0.1,
        0.99,
        (-94, -78, -50, -14, 20, 49),
        (6.0, 7.8, 8.0, 7.4, 6.8, 6.0),
        (2.2, 2.4, 2.6, 2.6, 2.4, 2.0),
        0.05,
        white(0.55, ("#8e8ab8", "#d4d1e8", "#fbfaff"), slits=2, power=1.7, blunt=1.0),
        curve=8,
        lift=4,
        sides="sewu",
    )
    row(
        w,
        path,
        11,
        0.12,
        0.97,
        (-88, -68, -40, -4, 28, 52),
        (3.9, 5.0, 5.4, 5.0, 4.6, 4.0),
        (1.9, 2.1, 2.3, 2.2, 2.0, 1.8),
        0.45,
        white(0.45, ("#9490bc", "#dcdaee", "#ffffff"), slits=1, blunt=0.9),
        curve=6,
        lift=8,
        sides="sewu",
    )
    row(
        w,
        path,
        10,
        0.12,
        0.95,
        (-80, -58, -30, 6, 34, 54),
        (2.2, 2.8, 3.0, 2.9, 2.7, 2.4),
        (1.6, 1.8, 1.9, 1.8, 1.7, 1.5),
        0.8,
        white(0.3, ("#a09cc6", "#e6e4f4", "#ffffff"), slits=0, blunt=0.8),
        curve=4,
        lift=10,
        sides="sewu",
    )
    row(
        w,
        path,
        9,
        0.12,
        0.97,
        (-90, -72, -44, -8, 26, 50),
        (4.4, 5.6, 6.0, 5.6, 5.0, 4.2),
        (2.2, 2.4, 2.5, 2.4, 2.2, 1.9),
        -0.75,
        white(False, slits=1),
        lift=-6,
        sides="newu",
    )
    plates = bar(5, 48, ("#c8881a", "#f0b428", "#ffd860"), "#6a3c08", "#fff6c0", rnd, seams=6, edge=0.4)
    arm(w, path, plates, 1.4, 0.8, 0.95, 2)
    for t in (0.34, 0.5, 0.66, 0.82):  # raised plates that step up along the arm
        at, on = along(path, t), along(path, t + 0.1)
        angle = math.degrees(math.atan2(on[1] - at[1], on[0] - at[0]))
        w.slice(bar(4, 9, ("#d89a20", "#ffd860"), "#6a3c08", "#fff6c0", rnd), at + (0, 0, 1.25), angle + 14, 1.1, light=3)
    jewel(w, "#f0b428", "#8a5410", "#ffe890", "#2ad4f0", "#0c84b8", "#c0fbff")
    return w


def phoenix():
    """S01: every feather another flame, from dark red to gold, with embers over the longest ones."""
    w = Wing(3)
    rnd = w.rnd
    path = bezier(ARM, 24)
    shadow, light = "#4a0604", "#fff4a0"
    flames = (
        ("#6a0c08", "#a81c0c", "#d8380e"),
        ("#8a1408", "#d8400c", "#ff7a14"),
        ("#a82008", "#f06010", "#ffa024"),
        ("#c03c0a", "#ff8a18", "#ffd040"),
    )

    def fire(*weights, **more):
        def draw(t, length, width):
            colors = rnd.choices(flames, weights)[0]
            return feather(
                rnd,
                length,
                width,
                colors,
                shadow,
                light,
                tip="#ffd848" if rnd.random() < 0.4 else None,
                tip_at=0.9,
                skew=0.95,
                slant=0.5,
                power=1.35,
                blunt=1.9,
                contrast=1.1,
                **more,
            )

        return draw

    def up(t):
        return 26 if t > 0.5 else 14

    row(
        w,
        path,
        13,
        0.1,
        1.0,
        (-99, -86, -60, -26, 8, 40),
        (9.6, 12.0, 11.8, 10.8, 10.2, 9.4),
        (2.6, 2.8, 3.0, 2.9, 2.7, 2.4),
        -0.35,
        fire(2, 4, 4, 1, slits=3),
        curve=up,
        lift=-4,
        jitter=3,
    )
    row(
        w,
        path,
        12,
        0.1,
        0.99,
        (-96, -80, -54, -18, 14, 42),
        (6.4, 8.0, 8.2, 7.8, 7.2, 6.6),
        (2.2, 2.4, 2.6, 2.6, 2.4, 2.1),
        0.05,
        fire(1, 3, 4, 3, slits=2),
        curve=up,
        lift=4,
        sides="sewu",
        jitter=3,
    )
    row(
        w,
        path,
        11,
        0.12,
        0.97,
        (-90, -70, -44, -8, 20, 44),
        (4.2, 5.2, 5.6, 5.2, 4.8, 4.4),
        (1.9, 2.1, 2.3, 2.2, 2.0, 1.8),
        0.45,
        fire(2, 4, 3, 1, slits=1),
        curve=up,
        lift=8,
        sides="sewu",
        jitter=3,
    )
    row(
        w,
        path,
        10,
        0.12,
        0.95,
        (-82, -60, -34, 0, 26, 46),
        (2.4, 3.0, 3.2, 3.0, 2.8, 2.6),
        (1.6, 1.8, 1.9, 1.8, 1.7, 1.5),
        0.8,
        fire(4, 3, 1, 0, slits=0),
        curve=12,
        lift=10,
        sides="sewu",
        jitter=3,
    )
    row(
        w,
        path,
        9,
        0.12,
        0.97,
        (-90, -74, -48, -12, 20, 44),
        (4.4, 5.6, 6.0, 5.6, 5.0, 4.2),
        (2.2, 2.4, 2.5, 2.4, 2.2, 1.9),
        -0.75,
        fire(3, 4, 1, 0, slits=1),
        lift=-6,
        sides="newu",
    )
    arm(w, path, bar(4, 40, ("#7a1008", "#b8240c", "#e8500e"), shadow, "#ffb040", rnd, seams=5), 1.3, 0.7, 0.95, 2)
    ember = [ember_frame(i) for i in range(8)]
    tile = w.tile(ember)
    for x, y, z, size in (
        (13.2, 12.6, 0.6, 0.9),
        (15.6, 6.4, 0.9, 1.0),
        (15.2, -1.4, 0.5, 0.8),
        (9.6, -9.4, 0.7, 0.9),
        (4.4, -11.4, 0.4, 0.8),
    ):
        w.sprite(tile, (x, y, z), turn("y", 20), 15, size)
    jewel(w, "#f0b428", "#8a4a08", "#ffe890", "#f03a1c", "#a81408", "#ffb0a0")
    return w


def ember_frame(i, count=8):
    """A small flame that licks up and shrinks."""
    image = Image.new("RGBA", (7, 9), (0, 0, 0, 0))
    wave = 2 * math.pi * i / count
    tall = 6.6 + 1.8 * math.sin(wave)
    for y in range(9):
        for x in range(7):
            up = 8 - y
            lean = math.sin(wave + up * 0.7) * up * 0.12
            half = 2.6 * math.sin(math.pi * min(1.0, (up + 1.4) / (tall + 1.2)) ** 0.8)
            d = abs(x - 3 - lean)
            if up <= tall and d <= half:
                image.putpixel(
                    (x, y),
                    rgb("#fffbd0" if d < half * 0.35 and up < tall * 0.6 else "#ffd040" if d < half * 0.75 else "#ff7a18")
                    + (255,),
                )
    return image


SPECTRUM = ("#e8182c", "#f0401c", "#ff8a14", "#ffc81e", "#6cc828", "#12a88a", "#1a94e8", "#2f58e0", "#5a30c8", "#b030b8")


def rainbow():
    """S09: the colours run over the whole wing, red over the shoulder and violet at the lowest feathers."""
    w = Wing(9)
    rnd = w.rnd
    path = bezier(ARM, 24)

    def dyed(reach, first, **more):
        def draw(t, length, width):
            hue = min(1.0, max(0.0, first + reach * (1 - t) ** 0.9 + rnd.uniform(-0.02, 0.02)))
            color = ramp(SPECTRUM, hue)
            deep = mix(color, "#200a40", 0.45)
            return feather(
                rnd,
                length,
                width,
                (deep, color, mix(color, "#ffffff", 0.12)),
                mix(color, "#12062c", 0.75),
                mix(color, "#ffffff", 0.75),
                skew=0.4,
                power=1.7,
                blunt=1.1,
                **more,
            )

        return draw

    row(
        w,
        path,
        13,
        0.1,
        1.0,
        FAN,
        (10.2, 12.0, 11.6, 10.6, 9.6, 8.0),
        (2.5, 2.7, 2.9, 2.8, 2.6, 2.3),
        -0.35,
        dyed(0.9, 0.1, slits=2),
        curve=6,
        lift=-4,
    )
    row(
        w,
        path,
        12,
        0.1,
        0.99,
        (-94, -78, -50, -14, 20, 49),
        (6.8, 8.4, 8.4, 7.8, 7.0, 6.0),
        (2.2, 2.4, 2.6, 2.6, 2.4, 2.0),
        0.05,
        dyed(0.68, 0.06, slits=2),
        curve=6,
        lift=4,
        sides="sewu",
    )
    row(
        w,
        path,
        12,
        0.12,
        0.97,
        (-88, -68, -40, -4, 28, 52),
        (4.6, 5.8, 6.0, 5.6, 5.0, 4.2),
        (1.9, 2.1, 2.3, 2.2, 2.0, 1.8),
        0.42,
        dyed(0.42, 0.03, slits=1),
        curve=5,
        lift=7,
        sides="sewu",
    )
    row(
        w,
        path,
        11,
        0.12,
        0.96,
        (-84, -62, -34, 2, 32, 53),
        (3.0, 3.7, 3.9, 3.7, 3.3, 2.9),
        (1.7, 1.9, 2.1, 2.0, 1.8, 1.6),
        0.78,
        dyed(0.24, 0.0, slits=1),
        curve=4,
        lift=9,
        sides="sewu",
    )
    row(
        w,
        path,
        10,
        0.12,
        0.95,
        (-78, -54, -26, 10, 36, 54),
        (1.7, 2.1, 2.3, 2.2, 2.0, 1.8),
        (1.5, 1.6, 1.8, 1.7, 1.6, 1.4),
        1.1,
        dyed(0.0, 0.0, slits=0),
        curve=4,
        lift=11,
        sides="sewu",
    )
    row(
        w,
        path,
        9,
        0.12,
        0.97,
        (-90, -72, -44, -8, 26, 50),
        (4.4, 5.6, 6.0, 5.6, 5.0, 4.2),
        (2.2, 2.4, 2.5, 2.4, 2.2, 1.9),
        -0.75,
        dyed(0.5, 0.0, slits=1),
        lift=-6,
        sides="newu",
    )
    arm(w, path, bar(4, 40, ("#a80c1c", "#d8182c", "#ff3a3a"), "#4a0410", "#ffb0a0", rnd, seams=5), 1.3, 0.7, 1.15, 2)
    for i, (x, y, z, size, color) in enumerate(
        (
            (13.0, 13.4, 0.8, 0.8, "#ff7ae0"),
            (15.8, 10.0, 0.6, 0.6, "#ffc84a"),
            (12.6, -8.0, 0.8, 0.8, "#ffc84a"),
            (14.6, -5.0, 0.6, 0.6, "#ff7ae0"),
            (9.4, -11.0, 0.7, 0.7, "#7ad8ff"),
        )
    ):
        w.sprite(sparkle("#ffffff", color, phase=i * 3), (x, y, z), None, 15, size)
    jewel(w, "#e0a030", "#7a4a10", "#ffe890", "#5af0a0", "#b040e0", "#ffd0f0")
    return w


def crystal_picture(rnd, length, width, dark, main, bright, widest=0.56, tilt=0.0, edge="#ffffff"):
    """A shard of ice, tip up: flat cut faces that meet in fine bright lines, each one lit on its own."""
    w, h = max(3, round(width * PX)) | 1, round(length * PX)
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    c = w // 2
    belt, low = 1 - widest, 1 - widest * rnd.uniform(0.35, 0.5)
    ridge = tilt + rnd.uniform(-0.12, 0.12)  # where the ridge crosses the belt, -1..1
    white, deep = kit3d.rgb(edge), mix(dark, "#101c70", 0.35)
    for y in range(h):
        v = (y + 0.5) / h  # 0 at the tip
        half = v / belt if v < belt else 1 - 0.68 * max(0.0, (v - low) / (1 - low))
        half = max(0.0, half) * c
        line = ridge * c * (min(1.0, v / belt) if v < low else 1 - (v - low) / (1 - low))
        for x in range(w):
            d = x - c
            if abs(d) > half + 0.25:
                continue
            left = d < line
            seam = belt + 0.05 * (d / max(1, c)) * (1 if left else -1)
            if v < seam:
                tone = mix(bright, main, 0.2 * (1 - v / belt)) if left else mix(main, bright, 0.25)
            elif v < low + 0.1 * abs(d - line) / max(1, c):
                tone = main if left else dark
            else:
                tone = mix(dark, main, 0.3) if left else deep
            shine = 0.0
            if abs(d - line) < 0.55:
                shine = 0.55
            elif abs(v - seam) < 0.55 / h or (v < belt and d < 0 and abs(d) >= half - 0.8):
                shine = 0.5
            elif abs(d) >= half - 0.8:
                shine = 0.22
            elif abs((d - line) * 0.9 + (v - belt * 0.55) * h * 0.5) < 0.5 and left and v < belt:
                shine = 0.3  # a glint across the bright face
            f = 1 + rnd.uniform(-0.03, 0.03)
            color = mix(tone, white, shine)
            image.putpixel((x, y), tuple(int(max(0, min(255, k * f))) for k in color) + (255,))
    return image


def crystal():
    """S02: great cut shards around the joint, one over another, with a few that broke off and float."""
    w = Wing(2)
    rnd = w.rnd
    tones = (
        ("#1c3cb4", "#2f66e0", "#58a8ff"),
        ("#2350c8", "#3088f0", "#6ccaff"),
        ("#2474dc", "#40acf6", "#8ce2ff"),
        ("#3434b8", "#5a62ea", "#949eff"),
    )

    def shard(at, angle, length, width, tone, depth, thick=0.55, pitch=0.0):
        roll = rnd.uniform(-10, 10)
        tilt = rnd.choice((-0.25, 0.25))
        picture = crystal_picture(rnd, length, width, *tones[tone], tilt=tilt)
        w.slice(picture, (*at, depth), angle, thick, pitch, roll, light=6, thin=0.0)
        # A second, narrower body through the middle: from the side the shard is as thick as it is wide.
        if width > 1.4:
            core = crystal_picture(rnd, length * 0.86, width * 0.42, *tones[min(2, tone + 1)], tilt=tilt)
            on = np.array((*at, depth)) + towards(angle, pitch, roll) @ (0, length * 0.05, 0)
            w.slice(core, on, angle, thick + 0.75, pitch, roll, light=8, thin=0.0)

    for x, y, angle, length, width, tone, depth in (
        (2.0, 2.2, 63, 10.8, 3.6, 3, -0.7),
        (3.0, 1.6, 21, 11.8, 3.4, 1, -0.9),
        (3.0, -0.2, -13, 13.2, 4.4, 0, -0.5),
        (3.0, 2.0, 41, 13.4, 4.4, 1, -0.2),
        (2.6, -0.8, -42, 11.6, 4.0, 1, -0.8),
        (2.0, -1.2, -66, 10.0, 3.6, 0, -0.4),
        (1.5, -1.6, -86, 11.8, 2.6, 2, -0.7),
    ):
        shard((x, y), angle, length, width, tone, depth)
    for x, y, angle, length, width, tone, depth in (
        (1.5, 1.8, 82, 5.8, 1.9, 2, 0.4),
        (2.2, 1.6, 53, 7.6, 2.6, 0, 0.7),
        (2.6, 1.0, 29, 8.4, 2.8, 2, 0.9),
        (2.6, 0.2, 3, 8.0, 2.6, 1, 0.8),
        (2.4, -0.4, -27, 8.4, 2.8, 2, 0.9),
        (2.0, -1.0, -53, 7.4, 2.6, 1, 0.8),
        (1.4, -1.4, -77, 6.8, 2.2, 0, 1.0),
        (0.8, -1.6, -98, 5.4, 1.6, 2, 0.5),
    ):
        shard((x, y), angle, length, width, tone, depth, 0.45, 5)
    for x, y, angle, length, width, tone in (
        (9.0, -7.8, -80, 4.6, 1.9, 1),
        (12.6, -5.8, -58, 2.8, 1.2, 2),
        (6.4, -10.8, -88, 2.8, 1.1, 2),
    ):
        shard((x, y), angle, length, width, tone, 0.2)
    rock = bar(4, 16, ("#3c4460", "#5a6484", "#7c88a8"), "#141828", "#d0dcf4", rnd, seams=4)
    for angle, long_ in ((62, 2.8), (24, 3.0), (-14, 3.0), (-54, 2.8), (-88, 2.4)):
        a = math.radians(angle)
        w.horn(rock, [(0.4, 0, 1.4), (math.cos(a) * long_, math.sin(a) * long_, 1.4)], 0.95, 0.7, 1)
    for i, (x, y, size) in enumerate(
        ((12.0, 11.0, 1.1), (15.8, -3.4, 0.9), (6.4, 11.6, 0.9), (8.6, -9.4, 0.8), (14.2, 5.8, 0.8))
    ):
        w.sprite(sparkle("#ffffff", "#8ce8ff", phase=i * 3), (x, y, 0.9), None, 15, size)
    jewel(w, "#5a6484", "#20263c", "#aab8d8", "#2ac8ff", "#0c6cc8", "#c8faff", depth=2.0)
    return w


def silk(rnd, stops, width, length, edge, frames=12):
    """A band of light: fine threads along it, dark on one side and bright on the other, and a glow that travels down."""
    stars = [(rnd.randrange(2, width - 1), rnd.randrange(length)) for _ in range(length // 9)]
    threads = [rnd.uniform(-0.09, 0.09) for _ in range(width)]
    drift = [rnd.uniform(0, 6) for _ in range(width)]
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (width, length))
        for y in range(length):
            t = y / length
            for x in range(width):
                across = x / (width - 1)
                wave = 0.5 + 0.5 * math.cos(2 * math.pi * (t * 2 - i / frames) + across * 1.6)
                color = ramp(stops, 0.08 + 0.72 * across + 0.2 * math.sin(2 * math.pi * t * 1.5 + drift[x] * 0.2))
                color = mix(color, "#eafffa", 0.3 * wave**4)
                f = 1 + threads[x] + 0.05 * math.sin(y * 0.7 + drift[x])
                if x == width - 1:
                    color = mix(color, edge, 0.75)
                elif x == 0:
                    f *= 0.72
                image.putpixel((x, y), tuple(int(max(0, min(255, k * f))) for k in color) + (255,))
        for x, y in stars:
            if (x + y + i) % frames > 3:
                image.putpixel((x, y), (240, 250, 255, 255))
        out.append(image)
    return out


def ribbon(wing, tile, points, width, n, twist=0.0, turns=0.0, start=0.0, thick=0.12, narrow=0.45, light=8):
    """A band that flows along a curve and turns over on its way. twist: how far it leans, turns: whole turns around
    its own length."""
    spots = bezier(points, n)
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        t = i / n
        y = (b - a) / np.linalg.norm(b - a)
        x = np.cross(y, (0, 0, 1))
        x = x / max(1e-6, np.linalg.norm(x))
        m = np.stack([x, y, np.cross(x, y)], 1) @ turn("y", twist * math.sin(start + 2 * math.pi * turns * t))
        size = width * (1 - (1 - narrow) * smooth_end(t))
        after = spots[min(i + 2, n)] - b
        bend = np.linalg.norm(np.cross(y, after)) / max(1e-6, np.linalg.norm(after))
        top, low = round(tile.height * (1 - (i + 1) / n)), round(tile.height * (1 - i / n))
        wing.box(
            tile,
            (a + b) / 2,
            (size, float(np.linalg.norm(b - a) + 0.2 + size * bend), thick - 0.03 * (i % 2)),
            m,
            (0, top, tile.width, low),
            "nsew" + ("u" if i == n - 1 else ""),
            light,
        )


def smooth_end(t):
    return kit3d.smooth(0.6, 1.0, t)


def aurora():
    """S03: feathers of light over the shoulder and long bands that fall from them and turn in the wind."""
    w = Wing(4)
    rnd = w.rnd
    teal = w.tile(silk(rnd, ("#0a7c90", "#1cc4b4", "#4cecc8"), 9, 60, "#a8ffe8"))
    blue = w.tile(silk(rnd, ("#1a3ea0", "#2670d0", "#38b4dc"), 9, 60, "#98dcff"))
    violet = w.tile(silk(rnd, ("#34188e", "#5e2ed8", "#9458fa"), 9, 60, "#cca8ff"))
    pink = w.tile(silk(rnd, ("#4c1ca4", "#8a3ae0", "#c868f0"), 9, 60, "#f4c0ff"))
    bands = (  # tile, the way it takes, width, pieces, lean, turns
        # the one that rolls over the highest feathers
        (
            teal,
            [(3, 3, -1.6), (8.0, 9.6, -1.8), (13.0, 14.6, -1.0), (17.6, 12.6, 0.0), (15.6, 7.6, 0.6), (18.0, 3.6, 0.4)],
            2.3,
            18,
            24,
            1.2,
        ),
        # the long outer ones
        (
            violet,
            [
                (1.5, 0.5, -1.6),
                (8, 8.6, -2.2),
                (17.4, 10.8, -1.8),
                (17.0, 2.6, 0.0),
                (11.4, -1.0, 0.8),
                (16.8, -4.6, 0.0),
                (15.0, -9.4, 0.3),
            ],
            3.0,
            20,
            34,
            1.6,
        ),
        (
            teal,
            [
                (1.5, 0.3, -1.2),
                (6, 6.4, -1.6),
                (15.2, 8.6, -1.0),
                (13.4, 0.6, 1.2),
                (10.4, -4.6, 0.6),
                (17.2, -7.6, 0.2),
                (12.0, -12.4, 0.4),
            ],
            2.9,
            21,
            36,
            1.8,
        ),
        (
            blue,
            [
                (1.4, 0.2, -0.9),
                (5.4, 5.6, -1.2),
                (12.8, 7.4, -0.8),
                (12.6, -1.2, 0.2),
                (8.8, -5.6, 1.0),
                (13.4, -9.4, 0.2),
                (11.2, -13.0, 0.0),
            ],
            3.2,
            19,
            34,
            1.4,
        ),
        (
            pink,
            [
                (1.4, 0, -0.6),
                (5, 4.4, -0.7),
                (11.6, 6.0, -0.2),
                (10.4, -2.4, 0.9),
                (7.4, -7, 0.4),
                (11.2, -10.4, 0.2),
                (8.8, -14.0, 0.3),
            ],
            2.8,
            19,
            38,
            1.7,
        ),
        (
            violet,
            [(1.2, 0, -1.2), (4.4, 3.6, -1.4), (9.4, 4.0, -1.0), (9.4, -4.2, -0.4), (5.6, -8.4, 0.2), (8.8, -13.6, 0.0)],
            3.1,
            17,
            32,
            1.4,
        ),
        (
            teal,
            [(1.2, -0.2, 0.1), (4.4, 2.6, 0.1), (8.8, 2.4, 0.5), (7.6, -4.8, 1.0), (4.8, -8.4, 0.6), (7.4, -12.4, 0.3)],
            2.6,
            16,
            38,
            1.6,
        ),
        (
            blue,
            [(1.0, -0.3, -0.8), (3.6, 1.4, -1.0), (6.8, 1.0, -0.6), (6.2, -6, 0.0), (3.2, -9.6, 0.4), (5.4, -13.2, 0.2)],
            2.8,
            15,
            34,
            1.3,
        ),
        (
            pink,
            [(0.9, -0.5, 0.3), (3.0, 0.4, 0.4), (5.2, -0.8, 0.8), (4.4, -6.2, 1.0), (2.4, -8.8, 0.6), (4.0, -11.6, 0.3)],
            2.2,
            13,
            34,
            1.4,
        ),
        (teal, [(0.7, -0.7, -0.4), (2.2, -0.6, -0.4), (3.4, -3, 0.0), (1.6, -6.6, 0.4), (2.2, -9.0, 0.2)], 2.2, 11, 30, 1.2),
    )
    for i, (tile, way, width, n, lean, turns) in enumerate(bands):
        ribbon(w, tile, way, width, n, lean, turns, i * 0.9, narrow=0.08)
    shadow = "#140a40"
    tones = (
        ("#34188e", "#6a34e4", "#b07cff"),
        ("#0a5c80", "#18b4ac", "#6cf4d4"),
        ("#22248e", "#3468dc", "#6cc4ff"),
        ("#4c1ca4", "#9040e4", "#dc90fc"),
    )
    for angle, length, width, tone, depth in (
        (72, 9.6, 2.4, 1, -0.5),
        (62, 13.6, 2.9, 0, -0.1),
        (52, 15.2, 2.9, 1, -0.4),
        (42, 15.0, 3.0, 3, 0.2),
        (31, 13.6, 2.8, 2, -0.1),
        (20, 12.2, 2.8, 1, 0.4),
        (62, 7.2, 2.0, 2, 0.7),
        (48, 8.0, 2.2, 1, 1.0),
        (33, 7.8, 2.3, 0, 1.2),
        (16, 7.2, 2.2, 2, 1.1),
        (0, 7.4, 2.3, 0, 0.6),
        (-3, 6.0, 2.0, 1, 1.5),
        (-22, 6.8, 2.2, 2, 1.0),
        (-28, 4.8, 1.8, 3, 1.7),
        (-46, 6.0, 2.0, 1, 1.1),
        (-56, 4.2, 1.6, 0, 1.8),
        (-74, 5.2, 1.8, 2, 1.2),
    ):
        plume = feather(
            rnd, length, width, tones[tone], shadow, "#e8ffff", skew=0.7, power=1.5, blunt=1.7, slits=1, contrast=1.0, root=0.3
        )
        w.slice(plume, (0.9, 0.35 * angle / 40, depth), angle, 0.3, 3, 8, -24, 5, light=8)
    core = bar(4, 16, ("#2c2646", "#4a4270", "#6c62a0"), "#0c0818", "#c8c0f0", rnd, seams=4)
    for angle in (52, 8, -36):
        a = math.radians(angle)
        w.horn(
            core,
            [(0.4, 0, 2.1), (1.6 * math.cos(a), 1.6 * math.sin(a), 2.2), (3.2 * math.cos(a - 0.3), 3.2 * math.sin(a - 0.3), 2.1)],
            0.8,
            0.25,
            3,
        )
    for i, (x, y, size, color) in enumerate(
        ((14.6, 6.4, 0.8, "#a8ffe8"), (12.0, -6.0, 0.9, "#e0b0ff"), (8.6, 12.4, 0.8, "#e0b0ff"), (6.4, -10.8, 0.7, "#a8ffe8"))
    ):
        w.sprite(sparkle("#ffffff", color, 12, phase=i * 3), (x, y, 1.6), None, 15, size)
    jewel(w, "#4a4270", "#1c1636", "#9a90d0", "#c070ff", "#6a20c8", "#ffe0ff", depth=2.5)
    return w


def membrane(solid, inner, veins, colors, shadow, light, rnd, top, bottom):
    """The skin of a bat's wing: dark at the bones, glowing towards its lower edge, with veins."""
    h, w = solid.shape
    net = Image.new("L", (w, h), 0)
    draw = ImageDraw.Draw(net)
    for line in veins:
        draw.line([(x, y) for x, y in line], fill=255, width=1)
    net = np.asarray(net)

    def color(x, y):
        t = (y - top[x]) / max(1, bottom[x] - top[x])
        f = 0.94 + rnd.uniform(-0.05, 0.05) + 0.1 * math.sin(x * 0.55 + y * 0.12)
        if inner[y, x] <= 1:
            f += 0.22
        if net[y, x]:
            f -= 0.42
        elif y and net[y - 1, x]:
            f += 0.16
        return kit3d.lit(ramp(colors, t), f, shadow, light)

    return kit3d.paint(solid, color)


def leather(seed, skin, bone, claw, shadow, light, stone, fingers, spikes=False):
    """S04 and the dragon: skin between long jointed fingers, with a horn over the wrist and claws at every end."""
    w = Wing(seed)
    rnd = w.rnd
    elbow, wrist = (3.4, 3.6), (6.4, 6.8)
    hip = (1.2, -2.6)
    # The skin: one piece between every two fingers, each leaning its own way so that the light breaks on it.
    ends = [*fingers, hip]
    box = (0, 10, 17, -12)
    folds = [[] for _ in ends]
    for i, (a, b) in enumerate(zip(ends, ends[1:])):
        last = i == len(ends) - 2
        low = ((a[0] + b[0]) / 2 * 0.72 + wrist[0] * 0.28, (a[1] + b[1]) / 2 * 0.72 + wrist[1] * 0.28)
        if last:
            low = ((a[0] + b[0]) / 2 + 0.2, (a[1] + b[1]) / 2 + 2.0)
        edge = kit3d.curve(
            [a, ((a[0] + low[0]) / 2, (a[1] + low[1]) / 2 + 0.25), low, ((b[0] + low[0]) / 2, (b[1] + low[1]) / 2 + 0.25), b],
            8,
            False,
        )
        outline = [wrist, *edge] + ([(0.3, 0.2), elbow] if last else [])
        solid = kit3d.mask(outline, box)
        if not last:  # small torn notches along the lower edge
            for _ in range(3):
                x = rnd.randrange(solid.shape[1])
                column = np.flatnonzero(solid[:, x])
                if len(column) > 12:
                    solid[column[-1] - rnd.randrange(1, 4) :, x : x + 1] = False
        inner = kit3d.inside_by(solid, 3)
        top, bottom = [0] * solid.shape[1], [1] * solid.shape[1]
        for x in range(solid.shape[1]):
            column = np.flatnonzero(solid[:, x])
            if len(column):
                top[x], bottom[x] = column[0], column[-1]
        veins = []
        for k in range(4):
            at = np.array(wrist, float) if k < 3 else np.array(elbow, float)
            aim = np.array(edge[int((k + 0.5) / 4 * (len(edge) - 1))])
            line = [((at[0] - box[0]) * PX, (box[1] - at[1]) * PX)]
            for step in range(1, 9):
                spot = at + (aim - at) * step / 8 + np.array((rnd.uniform(-0.35, 0.35), rnd.uniform(-0.35, 0.35)))
                line.append(((spot[0] - box[0]) * PX, (box[1] - spot[1]) * PX))
                if step in (3, 5, 6) and rnd.random() < 0.8:
                    veins.append([line[-1], (line[-1][0] + rnd.uniform(-8, 8), line[-1][1] + rnd.uniform(2, 9))])
            veins.append(line)
        picture = membrane(solid, inner, veins, skin, shadow, light, rnd, top, bottom)
        middle = np.array(((a[0] + b[0]) / 2 - wrist[0], (a[1] + b[1]) / 2 - wrist[1], 0.0))
        middle /= np.linalg.norm(middle)
        lean = 7 if i % 2 else -7
        c, s_, k = math.cos(math.radians(lean)), math.sin(math.radians(lean)), middle
        cross = np.array(((0, -k[2], k[1]), (k[2], 0, -k[0]), (-k[1], k[0], 0)))
        m = np.eye(3) * c + cross * s_ + np.outer(k, k) * (1 - c)
        for k, end in ((i, a), (i + 1, b)):
            folds[k].append(float((m @ (end[0] - wrist[0], end[1] - wrist[1], 0.0))[2]))
        w.panel(picture, (*wrist, 0.0), m, ((wrist[0] - box[0]) * PX, (box[1] - wrist[1]) * PX), 0.16, 4)
    rod = bar(5, 40, bone, shadow, light, rnd, seams=9, edge=0.25)
    knuckle = bar(6, 6, (bone[0], bone[2]), shadow, light, rnd, seams=3)
    nail = bar(4, 18, claw, "#141018", "#ffffff", rnd)

    def joint(at, size, angle=0.0):
        w.box(w_knuckle, (*at[:2], at[2] if len(at) > 2 else 0.05), (size, size, size), turn("z", angle))

    w_knuckle, w_rod, w_nail = w.tile(knuckle), w.tile(rod), w.tile(nail)
    w.horn(w_rod, [(0.2, 0, 0.1), (2.6, 0.2, 0.1), (*elbow, 0.1)], 1.35, 1.25, 4, ribs=True)
    w.horn(w_rod, [(*elbow, 0.1), (4.2, 6.2, 0.1), (*wrist, 0.1)], 1.25, 1.1, 4, ribs=True)
    for i, end in enumerate(fingers):
        deep = sum(folds[i]) / len(folds[i])  # the bone runs along the fold between two pieces of skin
        far = np.array((*end, deep)) - np.array((*wrist, 0.0))
        side = np.array((-far[1], far[0], 0.0)) / np.linalg.norm(far) * (0.9 if i == 0 else 0.0)
        middle = np.array((*wrist, 0.05)) + far * 0.5 + side
        w.horn(w_rod, [(*wrist, 0.05), tuple(middle), (*end, 0.05 + deep)], 0.95 if i == 0 else 0.85, 0.55, 6)
        joint((*end, 0.05 + deep), 1.05, math.degrees(math.atan2(far[1], far[0])))
        bend = np.array((-0.25 * (i + 1) if i else 0.4, -1.0, 0)) if i else np.array((0.55, -0.85, 0))
        bend /= np.linalg.norm(bend)
        start = np.array((*end, 0.05 + deep))
        out = far / np.linalg.norm(far)
        w.horn(
            w_nail, [tuple(start), tuple(start + out * 1.6 + bend * 0.6), tuple(start + out * 1.6 + bend * 3.4)], 0.85, 0.14, 6
        )
    joint(elbow, 1.6, 30)
    joint(wrist, 1.6, 20)
    # The horn over the wrist, the small one over the elbow, and the claw at the hip.
    w.horn(w_nail, [(*wrist, 0.05), (5.6, 9.4, 0.05), (8.6, 12.2, 0.05)], 1.35, 0.16, 7, ribs=True)
    w.horn(w_nail, [(*elbow, 0.05), (2.2, 5.6, 0.05), (4.0, 7.6, 0.05)], 1.0, 0.14, 6)
    w.horn(w_rod, [(0.4, -0.4, 0.4), (1.4, -1.0, 0.5), (*hip, 0.3)], 0.8, 0.6, 3)
    w.horn(w_nail, [(*hip, 0.3), (1.6, -4.0, 0.4), (0.7, -5.6, 0.3)], 0.7, 0.12, 5)
    if spikes:
        for t, long_ in ((0.25, 1.4), (0.5, 1.7), (0.75, 1.4)):
            for a, b in (((0.2, 0), elbow), (elbow, wrist), (wrist, fingers[0])):
                at = np.array((a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, 0.1))
                way = np.array((-(b[1] - a[1]), b[0] - a[0], 0)) / math.hypot(b[0] - a[0], b[1] - a[1])
                if a == wrist:
                    at[1] += 1.1 * math.sin(math.pi * t)
                lean = np.array((b[0] - a[0], b[1] - a[1], 0)) / math.hypot(b[0] - a[0], b[1] - a[1])
                w.horn(
                    w_nail,
                    [tuple(at), tuple(at + way * long_ * 0.6 + lean * 0.1), tuple(at + way * long_ * 1.2 + lean * 0.7)],
                    0.7,
                    0.14,
                    3,
                )
    jewel(w, *stone)
    return w


def bat():
    return leather(
        4,
        ("#2a1450", "#4a1f9a", "#8a30d8", "#d850f0"),
        ("#2a2634", "#3c3648", "#565066"),
        ("#5a5464", "#a8a2ac", "#e8e2e6"),
        "#0c0716",
        "#d8b8ff",
        ("#5a5468", "#1c1826", "#a8a0b8", "#a050ff", "#5a1cb8", "#ecd0ff"),
        [(15.2, 3.8), (12.8, -6.4), (6.6, -8.8)],
    )


def dragon():
    return leather(
        8,
        ("#4a0c0c", "#9a1c10", "#e04c14", "#ffb030"),
        ("#3a0e0c", "#5c1812", "#8a2a1c"),
        ("#a86a18", "#f0b83a", "#fff0b0"),
        "#1c0406",
        "#ffd890",
        ("#d89a28", "#5a2c08", "#ffe890", "#ff7a18", "#b83008", "#ffe0a0"),
        [(15.4, 5.0), (14.6, -2.8), (10.4, -8.0), (5.4, -9.4)],
        spikes=True,
    )


def petal(rnd, colors, size=8, wide=7):
    """A cherry petal, tip up, with the little notch at its end."""
    image = Image.new("RGBA", (wide, size), (0, 0, 0, 0))
    c = (wide - 1) / 2
    for y in range(size):
        t = 1 - (y + 0.5) / size
        half = (0.28 + 0.72 * math.sin(math.pi * min(1.0, t * 0.62 + 0.02))) * wide / 2
        if y == 0:
            half *= 0.72
        for x in range(wide):
            if abs(x - c) <= half:
                f = 1.0 - 0.12 * (x - c) / c + (-0.3 if abs(x - c) < 0.6 and t < 0.6 else 0.0) + rnd.uniform(-0.03, 0.03)
                image.putpixel((x, y), kit3d.lit(ramp(colors, t), f, "#a02060", "#ffffff"))
    return image


def blossom(wing, at, size, lean=(0.0, 0.0), start=90, colors=("#d83a80", "#f884b4", "#ffd0e2"), light=5):
    """A cherry flower of five petals that open like a cup."""
    rnd = wing.rnd
    tile = wing.tile(petal(rnd, colors))
    scale = size * PX / 16
    face = turn("x", lean[0]) @ turn("y", lean[1])
    for i in range(5):
        m = face @ turn("z", start + 72 * i - 90) @ turn("x", 24)
        # petal by petal, a hair higher each time, so that they overlap without flicker
        wing.panel(
            tile, np.array(at) + face @ (0, 0, 0.03 * i), m, (tile.width / 2, tile.height + 0.4), 0.22, light, True, scale, 2
        )
    heart = wing.tile(
        Image.fromarray(
            np.array(
                [
                    [(*rgb(c), 255) for c in line]
                    for line in (
                        ("#ffe070", "#fff4b0", "#ffd040"),
                        ("#ffd040", "#e02868", "#ffe070"),
                        ("#f0a020", "#ffd040", "#f0a020"),
                    )
                ],
                np.uint8,
            )
        )
    )
    for angle in (0, 45):
        wing.box(
            heart, np.array(at) + face @ (0, 0, 0.25), (size * 0.24, size * 0.24, 0.6), face @ turn("z", angle), None, "nsewud", 9
        )


def twig(wing, points, stem, leaves=(), buds=(), wide=0.36):
    """A thin stalk with leaves at (t, angle, size) and buds at (t, size)."""
    rnd = wing.rnd
    spots = wing.horn(bar(3, 24, stem, "#1c2c08", "#e8f0a0", rnd), points, wide, wide * 0.6, 7)
    for t, angle, size in leaves:
        wing.slice(
            feather(
                rnd,
                size,
                size * 0.52,
                ("#2c7a28", "#4cae38", "#a4e060"),
                "#103c14",
                "#f0ffb0",
                skew=0.3,
                power=1.4,
                blunt=1.1,
                slits=0,
                barb=3,
                root=0.2,
            ),
            along(spots, t) + (0, 0, 0.1),
            angle,
            0.18,
            18,
            0,
            20,
            12,
            light=3,
        )
    for t, size in buds:
        at = along(spots, t)
        for turn_ in (0, 45):
            wing.slice(
                petal(rnd, ("#ffb8d4", "#f884b4", "#d83a80"), 8, 5),
                at + (0, 0.1, 0),
                -90,
                size * 0.5,
                0,
                turn_,
                light=5,
                scale=size * PX / 8,
            )


def scaled(points, k, around):
    return [(around[0] + (x - around[0]) * k, around[1] + (y - around[1]) * k) for x, y in points]


def butterfly_part(wing, outline, veins, box, pivot, m, depth, colors, border, spots, root):
    """One wing of a butterfly: a dark border with pale spots under, and the bright cells between the veins raised on it."""
    rnd = wing.rnd
    edge = kit3d.curve(outline, 10)
    solid = kit3d.mask(edge, box)
    inner = kit3d.inside_by(solid, 14)
    left, top = box[0], box[1]
    lines = Image.new("L", (solid.shape[1], solid.shape[0]), 0)
    pen = ImageDraw.Draw(lines)
    for line in veins:
        pen.line([((x - left) * PX, (top - y) * PX) for x, y in kit3d.curve(line, 8, False)], fill=255, width=1)
    lines = np.asarray(lines) > 0

    def reach(x, y):  # 0 at the body, 1 at the far edge
        dx, dy = x / PX + left - root[0], top - y / PX - root[1]
        return math.hypot(dx, dy)

    far = max(reach(x, y) for y, x in zip(*np.nonzero(solid)))
    dots = np.zeros(solid.shape, int)
    for x, y, size in spots:
        cx, cy = (x - left) * PX, (top - y) * PX
        for j in range(max(0, int(cy - size) - 1), min(solid.shape[0], int(cy + size) + 2)):
            for i in range(max(0, int(cx - size) - 1), min(solid.shape[1], int(cx + size) + 2)):
                d = math.hypot(i + 0.5 - cx, j + 0.5 - cy)
                if d <= size:
                    dots[j, i] = 2 if d < size * 0.6 else 1

    def width(x, y):  # the border is wider the farther it is from the body
        return 1 + border * kit3d.smooth(0.35, 0.95, reach(x, y) / far)

    def under(x, y):
        f = 1.0 + rnd.uniform(-0.06, 0.06) + 0.12 * math.sin(x * 0.4 - y * 0.3)
        color = ramp(colors[0], reach(x, y) / far)
        if inner[y, x] <= 1:
            return kit3d.lit(color, 1.35, "#12040e", "#f088b8")
        if dots[y, x]:
            return rgb("#ffe2ee" if dots[y, x] == 2 else "#e878ac")
        return kit3d.lit(color, f, "#12040e", "#c05088")

    wing.panel(kit3d.paint(solid, under), (*pivot, depth), m, ((pivot[0] - left) * PX, (top - pivot[1]) * PX), 0.3, 2)
    cells = solid & ~lines & ~(dots > 0)
    for y, x in zip(*np.nonzero(solid)):
        if inner[y, x] <= width(x, y) + (1 if (x * 3 + y) % 7 < 2 else 0):
            cells[y, x] = False
    depth_in = kit3d.inside_by(cells, 6)

    def over(x, y):
        t = reach(x, y) / far
        k = depth_in[y, x]
        f = 1.0 + rnd.uniform(-0.05, 0.05)
        if y and not cells[y - 1, x]:
            f += 0.35
        elif k <= 1:
            f -= 0.14
        color = mix(ramp(colors[1], t), "#fff4f8", 0.12 * min(4, k) if 0.25 < t < 0.8 else 0.05 * k)
        return kit3d.lit(color, f, "#a01c60", "#ffffff")

    wing.panel(
        kit3d.paint(cells, over), (*pivot, depth), m, ((pivot[0] - left) * PX, (top - pivot[1]) * PX), 0.62, 6, True, 1.0, 3
    )


def falling(rnd, width, height, count, colors, frames=16):
    """Petals that sail down through the picture."""
    flakes = [(rnd.uniform(3, width - 4), rnd.random(), rnd.uniform(0, 6), rnd.choice(colors)) for _ in range(count)]
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        for x, start, phase, color in flakes:
            t = (start + i / frames) % 1
            cx, cy = round(x + 2.2 * math.sin(2 * math.pi * t * 1.5 + phase)), round(t * (height - 3))
            flat = math.sin(2 * math.pi * t * 2 + phase) > 0
            for dx, dy, k in ((0, 0, 0), (1, 0, 1), (0, 1, 1), (1, 1, 2)) if flat else ((0, 0, 0), (1, 0, 0), (2, 0, 1)):
                if 0 <= cx + dx < width and 0 <= cy + dy < height:
                    image.putpixel((cx + dx, cy + dy), tuple(int(v) for v in mix(color, "#ffffff", 0.5 - 0.25 * k)) + (255,))
        out.append(image)
    return out


def butterfly():
    """S06: a pink butterfly with a plum border, grown over with cherry blossom."""
    w = Wing(6)
    rnd = w.rnd
    top = [
        (0.6, 0.2),
        (3.0, 4.6),
        (6.6, 8.6),
        (10.8, 11.6),
        (14.2, 12.9),
        (16.1, 12.6),
        (16.6, 10.8),
        (15.6, 9.0),
        (16.0, 7.4),
        (14.9, 5.6),
        (15.2, 3.9),
        (13.9, 2.2),
        (13.8, 0.4),
        (12.0, -0.6),
        (9.4, -1.8),
        (6.4, -1.5),
        (2.6, -1.0),
    ]
    low = [
        (0.5, -0.6),
        (4.0, -0.9),
        (8.4, -1.6),
        (11.4, -3.6),
        (12.5, -5.6),
        (11.7, -7.2),
        (11.6, -9.0),
        (9.9, -10.0),
        (8.6, -11.6),
        (7.0, -10.6),
        (5.4, -10.3),
        (4.2, -8.8),
        (3.0, -6.6),
        (1.4, -4.4),
    ]
    plum, pink = ("#3a1230", "#4c1a40", "#641f50"), ("#e0408c", "#f478b0", "#ffb4d4", "#f070aa")
    heart = (5.6, 3.0)
    butterfly_part(
        w,
        low,
        [[(0.8, -0.8), (4.0, -3.0), end] for end in ((11.2, -4.0), (11.6, -7.0), (8.6, -10.4), (5.0, -9.0))]
        + [[(4.0, -3.0), (3.6, -5.2), (3.0, -6.4)]],
        (0, 0, 13, -12),
        (0.5, -0.6),
        towards(-45) @ turn("x", -6) @ towards(-45).T,
        -0.55,
        (plum, pink),
        5.5,
        [(11.3, -5.4, 1.7), (10.6, -7.4, 1.4), (10.5, -8.7, 1.7), (8.6, -10.2, 1.7), (7.0, -9.3, 1.2), (5.6, -9.2, 1.3)],
        (0.5, -0.6),
    )
    butterfly_part(
        w,
        top,
        [
            [(0.8, 0.4), (3.0, 2.8), heart, (10.0, 6.6), (14.6, 10.6)],
            [(0.8, 0.2), (4.0, 1.0), (7.0, 1.2), heart],
            [(3.0, 2.8), (6.0, 6.2), (11.0, 10.2)],
            [heart, (10.0, 4.6), (15.2, 6.8)],
            [(7.0, 1.2), (10.6, 2.0), (14.8, 2.6)],
            [(7.0, 1.2), (9.6, 0.2), (12.0, -0.8)],
            [(4.0, 1.0), (6.0, -0.2), (7.4, -1.4)],
        ],
        (0, 14, 18, -3),
        (0.6, 0.2),
        towards(30) @ turn("x", 5) @ towards(30).T,
        0.0,
        (plum, pink),
        8.5,
        [
            (15.4, 11.4, 2.1),
            (14.9, 9.1, 1.7),
            (14.9, 7.4, 1.9),
            (14.0, 5.6, 1.6),
            (13.9, 3.9, 1.7),
            (12.7, 2.1, 1.4),
            (12.6, 0.6, 1.6),
            (13.4, 11.7, 1.6),
            (11.4, 10.7, 1.2),
        ],
        (0.6, 0.2),
    )
    green = ("#4a5a20", "#5c8a2c", "#7ab03c")
    twig(
        w,
        [(8.0, 8.6, 0.8), (6.4, 10.6, 1.0), (7.2, 12.6, 0.8), (5.2, 14.0, 0.6)],
        green,
        ((0.35, 170, 2.0), (0.65, 20, 1.9), (0.98, 120, 2.0)),
        ((0.8, 1.1),),
    )
    twig(
        w,
        [(11.6, -4.6, 0.8), (13.6, -5.4, 1.0), (14.2, -8.0, 0.8), (13.6, -9.8, 0.6)],
        green,
        ((0.4, 10, 1.7), (0.7, -140, 1.6)),
        ((0.55, 1.1), (1.0, 1.5)),
    )
    twig(
        w,
        [(8.6, -9.8, 0.8), (9.2, -12.0, 0.9), (8.4, -14.0, 0.7), (9.0, -15.8, 0.6)],
        green,
        ((0.3, -20, 1.8), (0.55, -160, 1.7)),
        ((0.7, 1.2), (1.0, 1.6)),
    )
    twig(w, [(6.6, -9.4, 0.4), (6.0, -11.6, 0.6), (6.6, -13.4, 0.5)], green, ((0.5, -150, 1.5),), ((1.0, 1.4),))
    twig(w, [(14.2, 2.4, 0.7), (16.2, 1.0, 0.9), (15.8, -1.6, 0.7)], green, ((0.35, 30, 1.6),), ((0.7, 1.0), (1.0, 1.4)))
    for x, y, z, size, lean, start in (
        (8.0, 9.0, 1.2, 3.3, (-14, 10), 80),
        (12.4, -0.6, 1.0, 2.3, (10, 18), 100),
        (11.4, -4.2, 0.9, 2.5, (12, 20), 60),
        (8.4, -9.8, 0.9, 3.0, (16, 0), 95),
        (3.2, -1.2, 1.0, 2.0, (6, -8), 85),
        (15.0, 6.4, 0.9, 1.9, (-6, 18), 70),
    ):
        blossom(w, (x, y, z), size, lean, start)
    drift = w.tile(falling(rnd, 30, 46, 5, ("#ff9cc4", "#f878ac")))
    w.sprite(drift, (12.4, -8.0, 1.6), turn("y", 10), 6)
    jewel(w, "#f0b428", "#8a4a10", "#ffe890", "#ff4a9c", "#b01860", "#ffd0e8", depth=1.7)
    return w


def cog(size, teeth, frames=6, metal=("#3c200c", "#b06c24", "#ffd884")):
    """A gear seen from the front, turning by one tooth over all frames, so that it never stops."""
    out = []
    c = size / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        shift = 2 * math.pi / teeth * i / frames
        for y in range(size):
            for x in range(size):
                full = 0
                for sx, sy in ((0.25, 0.25), (0.75, 0.25), (0.25, 0.75), (0.75, 0.75)):
                    dx, dy = x + sx - c, y + sy - c
                    r, a = math.hypot(dx, dy) / c, (math.atan2(dy, dx) - shift) * teeth / (2 * math.pi) % 1
                    full += 0.3 < r < (0.98 if abs(a - 0.5) < 0.27 else 0.76)
                if full < 2:
                    continue
                dx, dy = x + 0.5 - c, y + 0.5 - c
                r = math.hypot(dx, dy) / c
                f = 1 - 0.35 * (dx * 0.4 + dy) / c + (0.35 if r > 0.78 else 0) - (0.55 if 0.62 < r < 0.71 else 0)
                spoke = (math.atan2(dy, dx) - shift) * 4 / (2 * math.pi) % 1
                if 0.36 < r < 0.62 and 0.2 < spoke < 0.8:
                    f -= 0.6
                image.putpixel((x, y), kit3d.lit(metal[1], f, metal[0], metal[2]))
        out.append(image)
    return out


def bolt(rnd, width, height, start, end, frames=12, lit_on=(0, 1, 2, 5, 6)):
    """Lightning from one place of the picture to another, a new way in every frame it shows."""
    out = []
    way = None
    for i in range(frames):
        image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        if i in lit_on:
            if way is None or i - 1 not in lit_on or i % 2:
                way = [start]
                n = max(3, int(math.hypot(end[0] - start[0], end[1] - start[1]) / 6))
                for k in range(1, n):
                    way.append(
                        (
                            start[0] + (end[0] - start[0]) * k / n + rnd.uniform(-4, 4),
                            start[1] + (end[1] - start[1]) * k / n + rnd.uniform(-4, 4),
                        )
                    )
                way.append(end)
            pen = ImageDraw.Draw(image)
            pen.line(way, fill=(40, 170, 240, 255), width=3)
            if i % 3 != 2:
                k = way[len(way) // 2]
                pen.line([k, (k[0] + rnd.uniform(-7, 7), k[1] + rnd.uniform(3, 8))], fill=(60, 200, 250, 255), width=1)
            pen.line(way, fill=(224, 252, 255, 255), width=1)
        out.append(image)
    return out


def blade(rnd, length, width, handle):
    """A blade, tip up: a riveted bronze handle, then glass on one side and a bronze edge on the other."""
    w, h = round(width * PX) | 1, round(length * PX)
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    c = w // 2
    point = w * 1.5
    joint = round(h * (1 - handle))
    for y in range(h):
        left, right = 0, w
        if y < point:  # cut to a point that leans to the right
            left = round((1 - y / point) * (w - 1))
            right = w - round(max(0, 1 - y / (point * 0.35)) * 1)
        if y > h - 4:
            left, right = left + (y - h + 4) // 2, right - (y - h + 4) // 2
        for x in range(left, max(left + 1, right)):
            n = rnd.uniform(-0.05, 0.05)
            slope = joint + (x - c) * 0.8
            if y > slope:  # the handle
                f = 1 + n - 0.22 * (x - c) / c
                seam = (y - round(slope)) % 11
                if seam == 0:
                    f -= 0.45
                elif seam == 1:
                    f += 0.3
                if x in (left, right - 1):
                    f -= 0.3
                color = kit3d.lit(("#8a6238", "#6c4c30", "#9a6c34")[(y - joint) // 11 % 3], f, "#24160c", "#ffd890")
                if seam in (5, 6) and x in (c - 1, c):
                    color = rgb("#f0c070" if seam == 5 and x == c - 1 else "#5a3818") + (255,)
            else:
                metal = x >= right - max(2, w // 4) or y < 7 or slope - y < 2.5
                if metal:
                    f = 1 + n + (0.35 if x in (left, right - max(2, w // 4)) else -0.25 if x == right - 1 else 0)
                    color = kit3d.lit("#c8842c", f, "#5a3210", "#ffe8a0")
                else:
                    f = (
                        1
                        + n
                        + (0.45 if x == left else 0.0)
                        + (0.5 if (x * 2 + y) % 23 < 2 else 0)
                        - (0.25 if (y + x) % 17 == 0 else 0)
                    )
                    color = kit3d.lit(ramp(("#a8fcff", "#34d4f4", "#108cd0"), (y - 4) / max(1, joint)), f, "#0a4c90", "#ffffff")
            image.putpixel((x, y), color)
    return image


def cyber():
    """S07: glass blades in bronze that fold out of a clockwork, with lightning jumping between them."""
    w = Wing(7)
    rnd = w.rnd
    bronze = ("#7a5228", "#b87c34", "#e0a850")
    hub, low_hub, small = (6.2, 4.6), (6.0, -0.6), (3.8, -3.8)
    for at, angle, length, width, handle, depth in (
        (hub, 61, 10.6, 2.0, 0.55, -0.55),
        (hub, 40, 12.0, 2.5, 0.42, -0.2),
        (hub, 20, 10.2, 2.1, 0.5, -0.6),
        (hub, 3, 10.6, 2.5, 0.4, -0.2),
        (low_hub, -10, 9.4, 2.0, 0.42, -0.55),
        (low_hub, -29, 11.8, 2.6, 0.38, -0.2),
        (low_hub, -47, 11.4, 2.2, 0.45, -0.6),
        (low_hub, -62, 12.6, 2.7, 0.36, -0.2),
        (small, -72, 11.6, 2.1, 0.42, -0.55),
        (small, -86, 11.8, 2.3, 0.36, -0.15),
        (small, -101, 7.0, 1.7, 0.5, -0.5),
    ):
        way = np.array((math.cos(math.radians(angle)), math.sin(math.radians(angle)), 0))
        w.slice(blade(rnd, length, width, handle), np.array((*at, depth)) + way * 0.8, angle, 0.5, 0, 7, light=5, thin=0.1)
        # A thicker sleeve around the end of the handle.
        w.slice(
            bar(round(width * PX * 1.15), 8, bronze, "#3a2008", "#ffe8a0", rnd, seams=4),
            np.array((*at, depth)) + way * (0.4 + length * handle * 0.8),
            angle,
            0.85,
            0,
            7,
            thin=0.0,
        )
    frame = bar(5, 40, bronze, "#3a2008", "#ffe8a0", rnd, seams=8, edge=0.35)
    steel = bar(4, 40, ("#3c3430", "#584a40", "#7c6a58"), "#141010", "#e8d8c0", rnd, seams=6)
    for points, wide in (
        ([(0.2, 0, 0.3), (3.4, 2.2, 0.3)], 1.7),
        ([(3.2, 1.8, 0.3), (3.5, 5.4, 0.3)], 1.5),
        ([(3.3, 5.0, 0.3), (*hub, 0.3)], 1.4),
        ([(3.2, 1.8, 0.2), (*low_hub, 0.2)], 1.3),
        ([(1.0, -0.4, 0.2), (*small, 0.2)], 1.3),
    ):
        w.horn(frame, points, wide, wide * 0.92, 1)
    for points in (
        [(1.4, 1.6, 0.0), (*hub, 0.0)],
        [(0.8, -0.6, 0.0), (*low_hub, 0.0)],
        [(*hub, 0.0), (*low_hub, 0.0)],
        [(*low_hub, 0.0), (*small, 0.0)],
    ):
        w.horn(steel, points, 0.8, 0.8, 1)
    for (x, y), size, teeth, light_ in ((hub, 5.6, 10, 2), (low_hub, 4.4, 8, 2), (small, 3.4, 8, 2)):
        dots = round(size * PX)
        wheel = w.tile(cog(dots, teeth))
        for i in range(5):  # leaves of one wheel, close enough to look like solid metal
            w.sprite(wheel, (x, y, 0.75 + i * 0.13), None, light_)
        for angle in (0, 45):
            w.box(
                w.tile(bar(5, 5, bronze, "#3a2008", "#ffe8a0", rnd)), (x, y, 1.0), (size * 0.3, size * 0.3, 1.3), turn("z", angle)
            )
            w.box(
                w.tile(bar(3, 3, ("#30c8f0", "#a0f8ff"), "#0868b0", "#ffffff", rnd)),
                (x, y, 1.05),
                (size * 0.15, size * 0.15, 1.5),
                turn("z", angle),
                None,
                "nsewud",
                14,
            )
    for x, y, z, width, height, start, end, on in (
        (10.4, 11.4, 0.9, 44, 30, (4, 26), (40, 6), (0, 1, 2, 6, 7)),
        (14.6, 3.4, 0.9, 26, 44, (4, 4), (18, 40), (3, 4, 5, 9)),
        (11.2, -8.2, 0.9, 40, 34, (36, 4), (4, 30), (1, 2, 7, 8, 9)),
        (4.0, -10.6, 0.8, 24, 40, (18, 3), (8, 36), (4, 5, 10, 11)),
    ):
        w.sprite(w.tile(bolt(rnd, width, height, start, end, 12, on)), (x, y, z), None, 15)
    jewel(w, "#e0a040", "#6a3c10", "#ffe090", "#30d0f8", "#0c74c0", "#d8fcff", depth=1.7)
    return w


def swirl(size, frames=16, phase=0.0):
    """A small spiral galaxy that turns; two arms, so half a turn brings the first picture back."""
    out = []
    c = size / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                dx, dy = x + 0.5 - c, y + 0.5 - c
                r = math.hypot(dx, dy) / c
                if r > 1:
                    continue
                a = math.atan2(dy, dx) + phase
                arm_ = 0.5 + 0.5 * math.cos(2 * (a - math.pi * i / frames) - 5.2 * r**0.7 * 1.6)
                glow = max(0.0, 1 - r * 2.6)
                k = arm_**2 * (1 - r) ** 0.6 + glow
                if k < 0.14 + 0.08 * ((x + y) % 2):
                    continue
                color = ramp(("#3c24b4", "#6a34e0", "#b050f4", "#f088ff", "#ffd0ff", "#ffffff"), min(1.0, k * 0.95))
                image.putpixel((x, y), tuple(int(v) for v in color) + (255,))
        out.append(image)
    return out


def star_metal(size=11):
    """A golden star with four points."""
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = size // 2
    for y in range(size):
        for x in range(size):
            dx, dy = abs(x - c), abs(y - c)
            if dx * dy <= 1 and dx + dy <= c or dx + dy <= 2:
                f = 1.3 if y < c or x < c else 0.85
                image.putpixel((x, y), kit3d.lit("#ffd050", 1.6 if dx + dy < 2 else f, "#a86410", "#fffbe0"))
    return image


def galaxy():
    """S08: dark wings with galaxies that turn on them, golden stars on arcs around them and hanging from chains."""
    w = Wing(8)
    rnd = w.rnd
    night = ("#1a0c56", "#2c1a90", "#4a2cc8", "#7a48ec")

    def lobe(outline, box, lean, axis, depth, whirl, tones=night, rim="#b48cff"):
        edge = kit3d.curve(outline, 10)
        solid = kit3d.mask(edge, box)
        inner = kit3d.inside_by(solid, 14)
        clouds = [
            (
                rnd.uniform(0, solid.shape[1]),
                rnd.uniform(0, solid.shape[0]),
                rnd.uniform(6, 14),
                rnd.choice(("#3c6cf0", "#a040e0", "#2030b0", "#d060f0")),
            )
            for _ in range(8)
        ]
        stars = {}
        for y, x in zip(*np.nonzero(solid)):
            if inner[y, x] > 1 and rnd.random() < 0.022:
                stars[x, y] = rnd.choice(("#ffffff", "#c8d8ff", "#ffd8ff", "#8cb8ff"))

        def color(x, y):
            t = kit3d.smooth(14, 0, inner[y, x])
            c = ramp(tones, 0.15 + 0.75 * t + 0.1 * math.sin(x * 0.21 + y * 0.13))
            for cx, cy, r, tint in clouds:
                c = mix(c, tint, 0.5 * max(0.0, 1 - math.hypot(x - cx, y - cy) / r) ** 1.2)
            if inner[y, x] <= 1:
                return mix(c, rim, 0.85)
            if inner[y, x] == 2:
                return mix(c, "#0c0430", 0.45)
            if (x, y) in stars:
                return rgb(stars[x, y])
            near = stars.get((x - 1, y)) or stars.get((x + 1, y)) or stars.get((x, y - 1)) or stars.get((x, y + 1))
            f = 1 + rnd.uniform(-0.06, 0.06)
            return kit3d.lit(mix(c, near, 0.22) if near else c, f, "#08022c", "#ffffff")

        m = towards(axis) @ turn("x", lean) @ towards(axis).T
        root = outline[0]
        w.panel(kit3d.paint(solid, color), (*root, depth), m, ((root[0] - box[0]) * PX, (box[1] - root[1]) * PX), 0.34, 6)
        for x, y, size in whirl:
            place = np.array((*root, depth)) + m @ (x - root[0], y - root[1], 0.3)
            w.sprite(w.tile(swirl(round(size * PX), phase=rnd.uniform(0, 3))), place, m, 13)

    def oval(angle, length, wide):
        """An outline that starts at the joint, is `wide` at its widest and ends in a soft point."""
        way, side = towards(angle) @ (0, 1, 0), towards(angle) @ (1, 0, 0)
        belly = ((0.16, 0.34), (0.36, 0.8), (0.55, 1.0), (0.73, 0.86), (0.88, 0.44))
        points = [(0, 0), *belly, (1, 0), *((t, -k) for t, k in reversed(belly))]
        return [tuple((way * t * length + side * k * wide / 2)[:2] + np.array((0.4, 0.1))) for t, k in points]

    lobe(
        oval(1, 15.6, 6.2),
        (0, 5, 17, -5),
        5,
        0,
        -0.75,
        ((11.4, 0.4, 3.8),),
        ("#102060", "#1c44b0", "#2c78e0", "#60b4ff"),
        "#9cd4ff",
    )
    lobe(oval(21, 17.6, 5.4), (0, 11, 18, -2), -4, 25, -0.4, ((13.0, 5.0, 3.0),))
    lobe(oval(40, 21.2, 7.2), (0, 16, 18, -2), 5, 38, 0.0, ((10.0, 8.4, 6.2),), ("#1c0e64", "#3420a4", "#5838d8", "#8a5cf4"))
    lobe(
        [
            (0.4, -0.4),
            (3.0, -2.2),
            (4.6, -6.0),
            (4.9, -9.6),
            (4.0, -12.6),
            (2.4, -15.0),
            (5.6, -14.2),
            (8.2, -11.0),
            (9.0, -6.6),
            (7.0, -3.2),
            (3.6, -0.8),
        ],
        (0, 1, 10, -16),
        -5,
        -60,
        -0.7,
        (),
        ("#3a1a90", "#6a3cd0", "#a070f0", "#d4b0ff"),
        "#ecd4ff",
    )
    lobe(
        [
            (0.4, -0.2),
            (3.4, -0.4),
            (8.0, -1.6),
            (11.8, -4.0),
            (13.2, -7.4),
            (11.8, -9.0),
            (10.4, -7.6),
            (9.4, -9.4),
            (7.4, -8.2),
            (6.4, -8.6),
            (3.8, -5.4),
            (1.6, -2.4),
        ],
        (0, 1, 14, -10),
        5,
        -35,
        -0.2,
        ((7.8, -4.7, 5.4),),
        ("#1c0e64", "#3420a4", "#5838d8", "#8a5cf4"),
    )
    gold = w.tile(star_metal())
    bead = w.tile(bar(2, 2, ("#ffc840", "#ffe890"), "#a86410", "#fffbe0", rnd))

    def star(at, size):
        w.panel(gold, at, turn("y", rnd.uniform(-15, 15)), (5.5, 5.5), 0.3, 13, True, size * PX / 11)

    for points, ends in (
        ([(6.2, 11.4, 0.9), (8.6, 16.0, 1.2), (13.4, 17.0, 1.0), (16.4, 15.6, 0.6)], (0.0, 0.62)),
        ([(15.4, 1.6, 0.9), (17.8, 0.4, 1.3), (16.8, -3.0, 1.2), (12.2, -3.4, 1.2)], (0.32, 0.8)),
    ):
        spots = bezier(points, 22)
        for i in range(1, 22, 1):
            if all(abs(i / 22 - t) > 0.06 for t in ends):
                w.box(bead, along(spots, i / 22), (0.24, 0.24, 0.24), turn("z", 45), None, "nsewud", 11)
        for t in ends:
            star(along(spots, t), 2.3)
    for x, y, long_, size in ((9.6, -9.0, 3.6, 2.0), (11.8, -8.6, 5.6, 2.5), (2.6, -4.4, 4.6, 1.9)):
        for i in range(int(long_ / 0.55)):
            w.box(bead, (x, y - i * 0.55, 0.3), (0.22, 0.3, 0.22), None, None, "nsewud", 11)
        star((x, y - long_ - size * 0.4, 0.3), size)
    for i, (x, y, size) in enumerate(
        ((5.0, 11.0, 1.0), (13.6, 9.6, 0.9), (13.0, 2.0, 0.8), (6.0, -6.6, 0.9), (4.4, 4.4, 0.8), (10.8, -5.8, 0.7))
    ):
        w.sprite(sparkle("#ffffff", "#c8b0ff" if i % 2 else "#9cd4ff", 16, phase=i * 3), (x, y, 0.95), None, 15, size)
    jewel(w, "#f0b428", "#8a5410", "#ffe890", "#4a8cff", "#1c3cc0", "#d0e4ff", depth=1.8)
    return w


def big_leaf(wing, at, angle, length, width, fold=16, pitch=0.0, colors=("#14502c", "#1f7a38", "#46ac40"), light=3, bend=0.12):
    """A leaf folded along its middle: two halves that catch the light each in its own way, veins and a saw edge."""
    rnd = wing.rnd
    h, half = round(length * PX), round(width * PX / 2)
    m = towards(angle, pitch)
    for side in (-1, 1):  # -1: the upper half
        solid = np.zeros((h, half + 2), bool)
        for y in range(h):
            t = 1 - (y + 0.5) / h
            k = math.sin(math.pi * min(1.0, t**0.82)) ** 0.85 * (1.06 if side < 0 else 0.94)
            reach = k * half + (1 if y % 6 < 3 else 0) * (k > 0.25) - (y % 6 == 5)
            solid[y, : max(1, min(half + 2, round(reach)))] = True
        inner = kit3d.inside_by(np.pad(solid, ((0, 0), (1, 0)), constant_values=True), 4)[:, 1:]

        def color(x, y, solid=solid, inner=inner):
            t = 1 - (y + 0.5) / h
            k = (y + x * 0.9) % 13
            f = 1 + rnd.uniform(-0.05, 0.05) + 0.1 * math.sin((y + x * 0.9) / 13 * 2 * math.pi)
            c = mix(ramp(colors, 0.15 + 0.6 * x / half + 0.3 * t), colors[2], 0.15 * t)
            if x == 0:
                return kit3d.lit("#a4d860", f, "#1c4a20", "#f4ffc0")
            if k < 1:
                c, f = mix(c, "#b8ec70", 0.6), 1.05
            elif k < 2:
                f -= 0.25
            elif (y * 2 - x) % 11 == 0:
                f -= 0.12
            if x + 1 >= solid.shape[1] or not solid[y, x + 1] or inner[y, x] <= 1:
                c, f = mix(c, "#a8e858", 0.55), f + 0.1
            return kit3d.lit(c, f, "#08301c", "#f0ffb0")

        picture = kit3d.paint(solid, color)
        if side < 0:
            picture = picture.transpose(Image.FLIP_LEFT_RIGHT)
        # Side to side the halves rise from the middle, like the leaf of a plant.
        wing.panel(picture, at, m @ turn("y", -side * fold), (0 if side > 0 else picture.width, h), 0.22, light, True, 1.0, 2)
    tip = np.array(at, float) + m @ (0, length * 0.94, 0)
    wing.horn(bar(3, 30, ("#6a8a2c", "#8cc040", "#b8e868"), "#2c4a14", "#f8ffd0", rnd), [tuple(at), tuple(tip)], 0.5, 0.2, 1)
    return tip


def firefly(phase, frames=16):
    """A light that swells and fades while it floats in a small loop."""
    out = []
    for i in range(frames):
        a = 2 * math.pi * (i + phase) / frames
        image = Image.new("RGBA", (13, 13), (0, 0, 0, 0))
        cx, cy = 6 + round(3 * math.cos(a)), 6 + round(3 * math.sin(2 * a) * 0.8)
        glow = 0.5 + 0.5 * math.sin(a * 2)
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), *(((2, 0), (-2, 0), (0, 2), (0, -2)) if glow > 0.6 else ())):
            if glow < 0.2 and (dx or dy):
                continue
            color = "#ffffe0" if dx == dy == 0 else "#d8ff60" if abs(dx) + abs(dy) == 1 else "#8cd830"
            image.putpixel((max(0, min(12, cx + dx)), max(0, min(12, cy + dy))), rgb(color) + (255,))
        out.append(image)
    return out


def leaf():
    """S10: great folded leaves on golden vines that curl around them, with fireflies."""
    w = Wing(10)
    rnd = w.rnd
    deep, fresh = ("#0f4428", "#1a6c34", "#3c9c3c"), ("#1a6430", "#2f9440", "#78cc48")
    for at, angle, length, width, fold, pitch, colors in (
        ((0.8, -0.2, -0.7), -12, 12.6, 4.4, 15, 0, deep),
        ((0.8, 0.2, -0.4), 8, 11.0, 4.2, -14, 2, fresh),
        ((0.8, 0.6, 0.0), 38, 18.6, 7.4, 13, 0, deep),
        ((0.8, 0.8, 0.4), 60, 9.0, 3.4, 16, 3, fresh),
        ((0.8, -0.6, -0.2), -34, 12.8, 4.8, 15, 1, fresh),
        ((0.6, -0.8, -0.6), -57, 15.2, 5.4, -13, 0, deep),
        ((0.6, -1.0, 0.2), -78, 9.4, 3.4, 15, 3, fresh),
    ):
        big_leaf(w, at, angle, length, width, fold, pitch, colors)
    wood = w.tile(bar(4, 40, ("#6a4418", "#a87428", "#d8a444"), "#2c1808", "#fff0b0", rnd, seams=7, grain=0.09))

    def curl(points, wide, n, turns=1.6, size=1.5, way=1):
        """A vine that ends in a spiral."""
        spots = [np.array(p, float) for p in bezier(points, n)]
        a0 = spots[-1] - spots[-2]
        a = math.atan2(a0[1], a0[0])
        middle = spots[-1] + np.array((-math.sin(a), math.cos(a), 0)) * size * way
        steps = int(turns * 9)
        for i in range(1, steps + 1):
            k = i / steps
            b = a - way * math.pi / 2 + way * turns * 2 * math.pi * k
            spots.append(
                middle + np.array((math.cos(b), math.sin(b), 0.25 * k)) * (size * (1 - 0.75 * k), size * (1 - 0.75 * k), 1)
            )
        total = len(spots) - 1
        for i, (p, q) in enumerate(zip(spots, spots[1:])):
            size_ = wide * (1 - 0.6 * i / total)
            y = (q - p) / np.linalg.norm(q - p)
            x = np.cross(y, (0, 0, 1))
            x = x / np.linalg.norm(x)
            row_ = i * 3 % (wood.height - 4)
            w.box(
                wood,
                (p + q) / 2,
                (size_, float(np.linalg.norm(q - p)) + size_ * 0.35, size_ * (1 - 0.02 * (i % 2))),
                np.stack([x, y, np.cross(x, y)], 1),
                (0, row_, 4, row_ + 4),
                "nsew" + ("u" if i == total - 1 else ""),
            )
        return spots

    green = (("#2c7a28", "#4cae38", "#a4e060"), ("#3c8c2c", "#78c840", "#d0f070"))

    def sprigs(spots, places):
        for t, angle, size in places:
            w.slice(
                feather(
                    rnd,
                    size,
                    size * 0.55,
                    rnd.choice(green),
                    "#103c14",
                    "#f8ffc0",
                    skew=0.3,
                    power=1.35,
                    blunt=1.2,
                    slits=0,
                    barb=3,
                    root=0.15,
                ),
                along(spots, t) + (0, 0, 0.1),
                angle,
                0.2,
                16,
                rnd.uniform(-20, 20),
                22,
                14,
                light=5,
            )

    sprigs(
        curl(
            [(0.3, 0.2, 0.9), (3.0, 3.0, 1.4), (2.0, 7.0, 1.3), (6.4, 9.4, 1.4), (5.6, 13.2, 1.0), (9.8, 13.4, 0.8)],
            0.8,
            20,
            1.3,
            1.2,
            -1,
        ),
        ((0.24, 150, 1.8), (0.4, 30, 2.0), (0.52, 130, 2.0), (0.64, 160, 2.2), (0.76, 70, 2.0), (0.6, 5, 1.7)),
    )
    sprigs(
        curl([(0.4, 0.0, 1.0), (4.0, -1.2, 1.6), (7.0, 2.0, 1.5), (11.0, 0.6, 1.5), (14.4, 1.6, 1.0)], 0.7, 18, 1.5, 1.3, -1),
        ((0.3, 80, 1.7), (0.46, -70, 1.9), (0.58, 60, 1.9), (0.7, 10, 2.0)),
    )
    sprigs(
        curl([(0.4, -0.4, 1.0), (2.6, -3.6, 1.6), (6.4, -3.4, 1.6), (7.6, -8.0, 1.4), (11.4, -8.6, 0.9)], 0.7, 18, 1.4, 1.2, 1),
        ((0.32, -110, 1.8), (0.5, 30, 1.8), (0.62, -150, 1.9), (0.74, -20, 2.0)),
    )
    sprigs(
        curl([(0.3, -0.6, 0.9), (1.4, -4.6, 1.5), (4.4, -7.4, 1.4), (3.4, -11.4, 1.2), (5.6, -14.6, 0.8)], 0.65, 18, 1.3, 1.0, 1),
        ((0.4, -160, 1.7), (0.56, -20, 1.8), (0.68, -140, 1.9), (0.8, -30, 1.8)),
    )
    for i, (x, y) in enumerate(((12.6, 12.4), (15.6, 5.2), (9.6, 5.8), (13.0, -4.6), (8.4, -11.6), (3.4, 10.2))):
        w.sprite(w.tile(firefly(i * 3)), (x, y, 1.5 + 0.2 * (i % 3)), None, 15)
    jewel(w, "#e0a830", "#6a4410", "#ffe890", "#50e060", "#148838", "#e0ffc8", depth=2.2)
    return w


# name: (its drawing, half of the span in blocks as in CosmeticLook.wingScale, ticks a picture of its live parts lasts)
WINGS = {
    "skrzydla_feniksa": (phoenix, 1.2, 2),
    "skrzydla_krysztalowe": (crystal, 1.05, 4),
    "skrzydla_zorzy": (aurora, 1.1, 4),
    "skrzydla_nietoperza": (bat, 1.4, 0),
    "skrzydla_aniola": (angel, 1.3, 0),
    "skrzydla_motyla": (butterfly, 0.95, 4),
    "skrzydla_cyber": (cyber, 1.15, 2),
    "skrzydla_galaktyki": (galaxy, 1.1, 4),
    "skrzydla_teczy": (rainbow, 1.25, 4),
    "skrzydla_drzewa_zycia": (leaf, 1.0, 4),
    "skrzydla_smoka": (dragon, 1.35, 0),
    "skrzydla_upadlego": (fallen, 1.3, 0),
}

DISPLAY = {
    "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def build(kit):
    import render3d

    folder = ("textures", "item", "kosmetyki")
    for name, (draw, _, ticks) in WINGS.items():
        wing = draw()
        still, live = kit3d.sheets(wing)
        refs = {"a": f"mchosting:item/kosmetyki/{name}_3d"}
        kit.save(fewer(still), *folder, name + "_3d.png")
        if live:
            refs["b"] = f"mchosting:item/kosmetyki/{name}_3d_live"
            side = live[0].width
            strip = Image.new("RGBA", (side, side * len(live)), (0, 0, 0, 0))
            for i, picture in enumerate(live):
                strip.paste(picture, (0, i * side))
            kit.save(fewer(strip), *folder, name + "_3d_live.png")
            kit.write_json({"animation": {"frametime": ticks}}, *folder, name + "_3d_live.png.mcmeta")
        faces = []
        for side, mirrored in (("p", False), ("l", True)):
            model = {
                "textures": {**refs, "particle": refs["a"]},
                "gui_light": "front",
                "display": DISPLAY,
                "elements": kit3d.elements(wing, mirrored),
            }
            kit.write_json(model, "models", "item", "kosmetyki", f"{name}_{side}.json", compact=True)
            kit.write_json(
                {"model": {"type": "minecraft:model", "model": f"mchosting:item/kosmetyki/{name}_{side}"}},
                "items",
                "kosmetyki",
                f"{name}_{side}.json",
            )
            faces += render3d.faces_of(model, (-16 if mirrored else 0, 0, 0), 99)
        # The pair is also an item of the shop and the inventory: a flat picture of both wings.
        for ref in refs.values():
            render3d._textures.pop(ref, None)
        icon = np.array(render3d.render(faces, 128, 0, 0, 0.01, 4, shade=lambda normal: 0.62 + 0.38 * daylight(normal))[0])
        icon[..., 3] = np.where(icon[..., 3] > 110, 255, 0)
        icon[icon[..., 3] == 0] = 0
        kit.save(Image.fromarray(icon), *folder, name + ".png")
        ref = "mchosting:item/kosmetyki/" + name
        kit.write_json(
            {"parent": "minecraft:item/generated", "textures": {"layer0": ref}}, "models", "item", "kosmetyki", name + ".json"
        )
        kit.write_json({"model": {"type": "minecraft:model", "model": ref}}, "items", "kosmetyki", name + ".json")


# ---- on a player, for the board -------------------------------------------------------------------------


def models(name):
    """The two models of a pair without writing them; their sheets go to render3d under names of their own."""
    import render3d

    wing = WINGS[name][0]()
    still, live = kit3d.sheets(wing)
    refs = {}
    for key, picture in (("a", still), ("b", live and live[0])):
        if picture:
            refs[key] = f"wings3d:{name}/{key}"
            render3d._textures[refs[key]] = np.asarray(picture)
    return wing, [{"textures": refs, "elements": kit3d.elements(wing, side)} for side in (False, True)]


def daylight(normal):
    """How the game lights an entity: two suns and some light from everywhere."""
    total = sum(max(0.0, float(np.dot(normal, np.array(sun) / np.linalg.norm(sun)))) for sun in ((0.2, 1, -0.7), (-0.2, 1, 0.7)))
    return min(1.0, 0.4 + 0.6 * total)


def worn(name, fold=0.38, lift=0.04):
    """The faces of a pair on a player who looks to -z, in sixteenths of a block, held as Wearers.poseWing does it."""
    import render3d

    scale = WINGS[name][1]
    wing, pair = models(name)
    out = []
    for side, model in zip((1, -1), pair):
        m = turn("y", -side * math.degrees(fold)) @ turn("z", side * math.degrees(lift))
        joint = np.array((0 if side == 1 else 16, 10, 8), float)
        base = np.array((side * 0.05 * 16, (1.8 - 0.36 - 0.22) * 16, 0.2 * 16))
        for corners, normal, ref, uv, glowing in render3d.faces_of(model, glow_from=99):
            out.append(([base + m @ (c - joint) * scale for c in corners], m @ normal, ref, uv, glowing))
    return wing, out


def mannequin():
    import render3d

    for name, color in (("skin", (196, 150, 122)), ("shirt", (58, 66, 88)), ("legs", (40, 44, 58)), ("hair", (74, 52, 40))):
        render3d._textures["wings3d:" + name] = np.full((16, 16, 4), color + (255,), np.uint8)
    boxes = [
        ("hair", -4, 24, -4, 8, 8, 8),
        ("shirt", -4, 12, -2, 8, 12, 4),
        ("shirt", -8, 16, -2, 4, 8, 4),
        ("shirt", 4, 16, -2, 4, 8, 4),
        ("skin", -8, 12, -2, 4, 4, 4),
        ("skin", 4, 12, -2, 4, 4, 4),
        ("legs", -4, 0, -2, 4, 12, 4),
        ("legs", 0, 0, -2, 4, 12, 4),
    ]
    elements = [
        {
            "from": [v * 0.9 for v in (x, y, z)],
            "to": [v * 0.9 for v in (x + a, y + b, z + c)],
            "faces": {side: {"texture": "wings3d:" + ref} for side in render3d.FACES},
        }
        for ref, x, y, z, a, b, c in boxes
    ]
    return render3d.faces_of({"elements": elements})


def view(faces, size=640, yaw=0, pitch=8, reach=26):
    """The picture of a player and their wings, lit like in the game."""
    import render3d

    middle = render3d.rotation("x", pitch) @ (0, 16, 0)
    fit = (np.array((-reach, middle[1] - reach, 0)), np.array((reach, middle[1] + reach, 0)))
    return render3d.render(faces, size, yaw, pitch, 0.0, 2, fit, shade=daylight)[0]


if __name__ == "__main__":
    names = sys.argv[2:] or list(WINGS)
    size, body = 560, mannequin()
    board = Image.new("RGBA", (size * 3, size * len(names)), (124, 160, 214, 255))
    for i, name in enumerate(names):
        wing, faces = worn(name)
        print(name, len(wing.parts), "boxes,", kit3d.quads(wing), "faces")
        for j, (yaw, pitch) in enumerate(((0, 6), (38, 14), (160, 6))):
            board.alpha_composite(view(body + faces, size, yaw, pitch), (j * size, i * size))
    board.save(sys.argv[1])
