"""Wings as real 3D models: a left and a right one for each pair, which the plugin holds at the shoulder
blades and moves (Wearers.updateWings, WingPose). Each wing is a few layers of pixel art, one behind the
other, turned into boxes.

    python3 resourcepack/wings3d.py board.png     # all pairs, spread

A wing is drawn on a 64x64 picture as the wing of the right side: its joint with the body is the point
HINGE on the left edge, and it reaches the right edge, so the picture's width is half of the span. The
models are "<name>_p" (as drawn) and "<name>_l" (mirrored).
"""
import math
import random
import sys

from PIL import Image, ImageDraw

SIZE = 64
HINGE = (0, 24)       # in the picture; Wearers.WING_HINGE is the same point in blocks
UNIT = 16 / SIZE


def rgba(color, alpha=255):
    color = color.lstrip("#")
    return tuple(int(color[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    a, b = rgba(a), rgba(b)
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def blade(d, base, angle, length, width, fill, edge, shaft=None, bulge=0.35):
    """A feather or a shard: a pointed shape from `base` towards `angle` (degrees, 0 = right, 90 = down)."""
    a = math.radians(angle)
    ax, ay = math.cos(a), math.sin(a)
    px, py = -ay, ax
    bx, by = base
    wide = (bx + ax * length * bulge, by + ay * length * bulge)
    tip = (bx + ax * length, by + ay * length)
    shape = [(bx - px * width * 0.35, by - py * width * 0.35), (wide[0] - px * width / 2, wide[1] - py * width / 2), tip,
             (wide[0] + px * width / 2, wide[1] + py * width / 2), (bx + px * width * 0.35, by + py * width * 0.35)]
    d.polygon(shape, fill=fill, outline=edge)
    if shaft:
        d.line((bx, by, bx + ax * length * 0.85, by + ay * length * 0.85), fill=shaft)


def layer():
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    return image, ImageDraw.Draw(image)


def arm(points, t):
    """A point on the wing's arm (a line through `points`), t from 0 at the body to 1 at the tip."""
    t = max(0.0, min(1.0, t)) * (len(points) - 1)
    i = min(int(t), len(points) - 2)
    (x0, y0), (x1, y1) = points[i], points[i + 1]
    return x0 + (x1 - x0) * (t - i), y0 + (y1 - y0) * (t - i)


def feathered(bone, rows, flame=False, seed=1, clasp=("#ffcb45", "#ff3a2a")):
    """Layers of feathers hanging from the arm: the long ones behind, the short ones in front.
    rows: (count, length at the body, length at the tip, angle at the body, angle at the tip, width,
    colours from the body to the tip, edge, shaft)."""
    rnd = random.Random(seed)
    layers = []
    for count, near, far, turn_near, turn_far, width, colors, edge, shaft in rows:
        image, d = layer()
        for i in range(count):
            t = i / (count - 1)
            base = arm(bone, 0.06 + 0.94 * t)
            length = near + (far - near) * t ** 0.8 + rnd.uniform(-1.5, 1.5)
            angle = turn_near + (turn_far - turn_near) * t + rnd.uniform(-3, 3)
            fill = mix(colors[0], colors[1], t) if t < 0.5 else mix(colors[1], colors[2], t)
            blade(d, base, angle, length, width, fill, rgba(edge), rgba(shaft))
            if flame:   # a bright licking tip
                a = math.radians(angle)
                tip = (base[0] + math.cos(a) * length * 0.82, base[1] + math.sin(a) * length * 0.82)
                blade(d, tip, angle - 14, length * 0.24, width * 0.6, rgba(shaft), rgba(colors[2]))
        layers.append(image)
    image, d = layer()                      # the arm itself and the clasp at the body, in front
    d.line([tuple(p) for p in bone], fill=rgba(rows[-1][7]), width=4)
    d.line([(x, y - 1) for x, y in bone], fill=rgba(rows[-1][6][0]), width=2)
    hx, hy = HINGE
    d.polygon([(hx, hy - 4), (hx + 5, hy), (hx, hy + 4)], fill=rgba(clasp[0]), outline=rgba("#5a3400"))
    d.rectangle((hx, hy - 1, hx + 2, hy + 1), fill=rgba(clasp[1]))
    layers.append(image)
    return layers


def phoenix():
    bone = [(0, 24), (10, 17), (20, 13), (30, 12), (38, 14)]
    return feathered(bone, [
        (9, 30, 34, 100, -28, 12, ("#7a1006", "#c8300a", "#ff6a10"), "#3a0604", "#ff9a2a"),
        (8, 20, 24, 98, -14, 10, ("#d8400a", "#ff7a14", "#ffa820"), "#8a1c06", "#ffd060"),
        (7, 11, 13, 96, 4, 8, ("#ff8a1a", "#ffb02a", "#ffe070"), "#c84a0a", "#fff6b0"),
    ], flame=True, seed=3)


def crystal():
    """Shards of ice of a few sizes radiating from the joint: dark ones behind, bright ones in front."""
    back, d_back = layer()
    front, d_front = layer()
    hx, hy = HINGE
    for angle, length, width in ((-52, 30, 10), (-30, 52, 13), (-8, 62, 14), (16, 50, 13), (40, 44, 12), (66, 40, 11),
                                 (88, 26, 9)):
        blade(d_back, (hx + 3, hy), angle, length, width, rgba("#2a78d0"), rgba("#123a78"), rgba("#58a8ec"), bulge=0.55)
    for angle, length, width in ((-40, 30, 8), (-18, 40, 9), (4, 42, 9), (28, 34, 8), (54, 30, 8), (78, 24, 7)):
        blade(d_front, (hx + 3, hy), angle, length, width, rgba("#9adcff"), rgba("#3a90d8"), rgba("#ffffff"), bulge=0.55)
    core, d = layer()
    d.polygon([(hx, hy - 6), (hx + 8, hy), (hx, hy + 6)], fill=rgba("#e4f6ff"), outline=rgba("#3a90d8"))
    d.polygon([(hx, hy - 3), (hx + 4, hy), (hx, hy + 3)], fill=rgba("#2ad4ff"))
    return [back, front, core]


def bezier(p0, p1, p2, steps=22):
    out = []
    for i in range(steps + 1):
        t = i / steps
        out.append(((1 - t) ** 2 * p0[0] + 2 * t * (1 - t) * p1[0] + t * t * p2[0],
                    (1 - t) ** 2 * p0[1] + 2 * t * (1 - t) * p1[1] + t * t * p2[1]))
    return out


def ribbon(d, path, wide, narrow, fill, edge):
    """A band along `path` that gets thinner towards its end, with a darker edge."""
    for i in range(len(path) - 1):
        w = wide + (narrow - wide) * i / (len(path) - 2)
        d.line((path[i], path[i + 1]), fill=edge, width=max(1, round(w + 2)))
    for i in range(len(path) - 1):
        w = wide + (narrow - wide) * i / (len(path) - 2)
        d.line((path[i], path[i + 1]), fill=fill, width=max(1, round(w)))


def clasp(d, plate, gem):
    hx, hy = HINGE
    d.polygon([(hx, hy - 5), (hx + 6, hy), (hx, hy + 5)], fill=rgba(plate), outline=rgba("#20182c"))
    d.polygon([(hx, hy - 2), (hx + 3, hy), (hx, hy + 2)], fill=rgba(gem))


def aurora():
    """S03: ribbons of light flowing out of the joint and down, turquoise over violet."""
    back, d_back = layer()
    front, d_front = layer()
    for p1, p2, wide in (((28, -4), (62, 6), 7), ((40, 16), (60, 36), 7), ((30, 26), (46, 58), 6), ((12, 34), (20, 63), 5)):
        ribbon(d_back, bezier((2, 24), p1, p2), wide, 2, rgba("#7a4dff"), rgba("#2a1c7a"))
    for p1, p2, wide in (((34, 4), (63, 20), 5), ((34, 22), (54, 48), 5), ((22, 30), (34, 62), 5), ((6, 34), (8, 58), 4)):
        ribbon(d_front, bezier((2, 24), p1, p2), wide, 1.5, rgba("#2be0c0"), rgba("#0c6a7a"))
        path = bezier((2, 24), p1, p2)
        d_front.line(path[2:14], fill=rgba("#c8fff0"))
    core, d = layer()
    clasp(d, "#3a2a8a", "#b48aff")
    return [back, front, core]


def bat(skin=("#3a1c6a", "#5a2c9a", "#7a4dc8"), bone="#16121e", shine="#4a4460", claw="#c8c8d8"):
    """S04: a membrane between long finger bones, claws at the ends and a horn on the wrist."""
    back, d_back = layer()
    front, d = layer()
    elbow, wrist = (15, 11), (30, 5)
    tips = [(62, 15), (57, 38), (44, 54), (24, 59)]
    edge = [HINGE, elbow, wrist, tips[0], (47, 23), tips[1], (41, 38), tips[2], (29, 45), tips[3], (13, 44), (5, 40), (0, 30)]
    d_back.polygon(edge, fill=rgba(skin[0]), outline=rgba(bone))
    for tip in tips:   # lighter skin along every finger, like light through the membrane
        mid = ((wrist[0] + tip[0]) / 2, (wrist[1] + tip[1]) / 2 + 3)
        d_back.line((wrist, mid, tip), fill=rgba(skin[1]), width=5)
        d_back.line((wrist, mid), fill=rgba(skin[2]), width=2)
    d_back.polygon(edge, outline=rgba(bone))
    for a, b_ in ((HINGE, elbow), (elbow, wrist), (elbow, (13, 44)), *[(wrist, tip) for tip in tips]):
        d.line((a, b_), fill=rgba(bone), width=3)
        d.line(((a[0], a[1] - 1), (b_[0], b_[1] - 1)), fill=rgba(shine))
    for x, y in tips + [(13, 44)]:
        d.polygon([(x - 2, y - 1), (x + 2, y - 1), (x + 1, y + 5)], fill=rgba(claw), outline=rgba(bone))
    d.polygon([(27, 6), (33, 6), (36, -2), (31, 0)], fill=rgba(claw), outline=rgba(bone))   # the horn
    clasp(d, bone, skin[2])
    return [back, front]


def lobe(d, points, border, tones):
    """A butterfly's or a leaf's wing panel: its outline, then lighter and lighter towards the middle."""
    d.polygon(points, fill=rgba(border))
    cx = sum(p[0] for p in points) / len(points)
    cy = sum(p[1] for p in points) / len(points)
    for shrink, tone in zip((0.86, 0.62, 0.36), tones):
        d.polygon([(cx + (x - cx) * shrink, cy + (y - cy) * shrink) for x, y in points], fill=rgba(tone))
    return cx, cy


def flower(d, x, y, petal="#ffc4dc", heart="#ffe070"):
    for dx, dy in ((0, -2), (2, -1), (1, 2), (-1, 2), (-2, -1)):
        d.rectangle((x + dx - 1, y + dy - 1, x + dx, y + dy), fill=rgba(petal))
    d.point((x, y), fill=rgba(heart))


UPPER = [(0, 24), (9, 7), (32, 0), (57, 3), (63, 15), (52, 29), (30, 32), (4, 28)]
LOWER = [(2, 28), (30, 34), (46, 40), (48, 52), (36, 62), (18, 58), (6, 42)]


def butterfly():
    """S06: a pink butterfly with a dark edge, pale spots and cherry blossoms."""
    back, d_back = layer()
    front, d = layer()
    for points in (LOWER, UPPER):
        cx, cy = lobe(d_back, points, "#5a1838", ("#e85a9a", "#f88abc", "#ffc8e0"))
        for x, y in points[1:]:
            d.line((HINGE[0] + 2, HINGE[1] + 2, cx + (x - cx) * 0.8, cy + (y - cy) * 0.8), fill=rgba("#c83a7a"))
        for x, y in points[2:-1]:
            d.rectangle((cx + (x - cx) * 0.92 - 1, cy + (y - cy) * 0.92 - 1, cx + (x - cx) * 0.92, cy + (y - cy) * 0.92),
                        fill=rgba("#fff0f6"))
    for x, y in ((12, 10), (44, 5), (58, 22), (40, 46), (22, 54), (30, 20)):
        flower(d, x, y)
    clasp(d, "#8a2c5a", "#ffe070")
    return [back, front]


def galaxy():
    """S08: fairy wings of deep blue with a spiral galaxy on each panel and gold stars."""
    rnd = random.Random(21)
    back, d_back = layer()
    front, d = layer()
    upper = [(0, 24), (8, 8), (28, 0), (56, 1), (63, 9), (50, 26), (28, 30), (4, 28)]
    lower = [(2, 28), (28, 32), (44, 40), (41, 56), (26, 63), (12, 54), (6, 40)]
    for points in (lower, upper):
        cx, cy = lobe(d_back, points, "#0c0a3a", ("#241c8a", "#4a2cc8", "#7a4dff"))
        for i in range(34):   # the arms of the spiral, pink near the heart
            a, r = i * 0.55, 0.9 + i * 0.26
            for turn in (0, math.pi):
                d.point((cx + math.cos(a + turn) * r, cy + math.sin(a + turn) * r * 0.75),
                        fill=rgba("#ffd0f4" if i < 10 else "#ff8ad8" if i < 22 else "#b48aff"))
        d.rectangle((cx - 1, cy - 1, cx, cy), fill=rgba("#ffffff"))
        for _ in range(9):
            x, y = cx + rnd.uniform(-20, 20), cy + rnd.uniform(-10, 10)
            if back.getpixel((int(x) % SIZE, int(y) % SIZE))[3]:
                d.point((x, y), fill=rgba("#ffffff"))
    for x, y in ((20, 4), (48, 12), (36, 50), (16, 46)):   # four-pointed gold stars
        d.line((x - 2, y, x + 2, y), fill=rgba("#ffe070"))
        d.line((x, y - 2, x, y + 2), fill=rgba("#ffe070"))
        d.point((x, y), fill=rgba("#ffffff"))
    clasp(d, "#c8a030", "#4dc3ff")
    return [back, front]


def leaf():
    """S10: two great leaves on golden branches, with fireflies."""
    back, d_back = layer()
    front, d = layer()
    upper = [(0, 24), (14, 6), (36, 0), (61, 3), (52, 22), (34, 30), (10, 30)]
    lower = [(2, 28), (22, 32), (40, 44), (47, 61), (28, 56), (12, 46)]
    for points, tip in ((lower, (47, 61)), (upper, (61, 3))):
        cx, cy = lobe(d_back, points, "#c8a030", ("#1e6a22", "#2e9a30", "#4abf3a"))
        d.line((HINGE[0] + 2, HINGE[1] + 2, tip[0], tip[1]), fill=rgba("#e8c84a"), width=2)   # the midrib
        for i in range(1, 6):
            t = i / 6
            mx, my = HINGE[0] + (tip[0] - HINGE[0]) * t, HINGE[1] + (tip[1] - HINGE[1]) * t
            for x, y in points:
                if abs((x - HINGE[0]) / max(1, tip[0] - HINGE[0]) - t) < 0.2 and (x, y) != tip:
                    d.line((mx, my, cx + (x - cx) * 0.8, cy + (y - cy) * 0.8), fill=rgba("#a8e870"))
        d.arc((tip[0] - 8, tip[1] - 6, tip[0] + 2, tip[1] + 4), 200, 60, fill=rgba("#e8c84a"))   # a curled tendril
    for x, y in ((18, 12), (44, 8), (40, 24), (26, 44), (38, 54), (12, 38)):
        d.rectangle((x, y, x + 1, y + 1), fill=rgba("#fff6a0"))
    clasp(d, "#c8a030", "#3ae06a")
    return [back, front]


def gear(d, x, y, r, metal="#c8963a", dark="#5a3a10"):
    for i in range(8):
        a = i * math.pi / 4
        tx, ty = x + math.cos(a) * (r + 1.5), y + math.sin(a) * (r + 1.5)
        d.rectangle((tx - 1.5, ty - 1.5, tx + 1.5, ty + 1.5), fill=rgba(metal), outline=rgba(dark))
    d.ellipse((x - r, y - r, x + r, y + r), fill=rgba(metal), outline=rgba(dark))
    d.ellipse((x - r / 2.4, y - r / 2.4, x + r / 2.4, y + r / 2.4), fill=rgba("#58ffff"), outline=rgba(dark))


def storm():
    """S07: a machine: blades of bronze with a core of energy, turning on gears."""
    back, d_back = layer()
    mid, d_mid = layer()
    front, d = layer()
    hub = (9, 23)
    for angle, length in ((-46, 44), (-20, 56), (6, 54), (32, 48), (58, 42), (82, 32)):
        blade(d_back, hub, angle, length, 9, rgba("#8a5a1c"), rgba("#3a240a"), rgba("#c8963a"), bulge=0.6)
        blade(d_mid, hub, angle, length * 0.84, 4, rgba("#2ad4ff"), rgba("#0c7ab8"), rgba("#d8ffff"), bulge=0.6)
    gear(d, hub[0], hub[1], 7)
    gear(d, 15, 37, 4)
    gear(d, 20, 10, 3)
    for path in (((30, 4), (34, 9), (31, 11), (36, 16)), ((50, 34), (54, 38), (51, 41), (56, 45))):   # sparks
        d.line(path, fill=rgba("#a8f4ff"))
    return [back, mid, front]


def angel():
    bone = [(0, 24), (11, 14), (24, 8), (38, 8), (50, 13)]
    return feathered(bone, [
        (10, 30, 40, 102, 34, 11, ("#aab8d4", "#d4dcee", "#f4f6ff"), "#6a7898", "#e8c860"),
        (8, 20, 27, 100, 40, 10, ("#dfe6f4", "#f4f6ff", "#ffffff"), "#8a98b8", "#f0d478"),
        (7, 10, 15, 98, 48, 8, ("#ffffff", "#fff8dc", "#ffe9a0"), "#c8a84a", "#ffffff"),
    ], seed=5, clasp=("#f0c440", "#58ffff"))


def fallen():
    bone = [(0, 24), (11, 14), (24, 8), (38, 8), (50, 13)]
    return feathered(bone, [
        (10, 30, 40, 102, 34, 11, ("#08060c", "#1a1424", "#34204c"), "#000000", "#5a2a6a"),
        (8, 20, 27, 100, 40, 10, ("#1a1424", "#2c1e46", "#5a2a6a"), "#08060c", "#c0283a"),
        (7, 10, 15, 98, 48, 8, ("#34204c", "#5a2a6a", "#c0283a"), "#1a1424", "#ff5a6a"),
    ], seed=6, clasp=("#3a3048", "#e02a3a"))


def rainbow():
    bone = [(0, 24), (12, 13), (26, 7), (42, 6), (56, 10)]
    return feathered(bone, [
        (10, 30, 40, 102, 22, 11, ("#2a8aff", "#6a4dff", "#c44dff"), "#2a1c7a", "#b8d8ff"),
        (8, 20, 27, 100, 30, 10, ("#ffe03a", "#57e36a", "#2ad4c8"), "#1e7a52", "#f4ffd0"),
        (7, 10, 15, 98, 40, 8, ("#ff3a3a", "#ff7a1a", "#ffcb2a"), "#a81818", "#fff0c0"),
    ], seed=9, clasp=("#f0c440", "#ff5ac8"))


def dragon():
    return bat(skin=("#7a1c14", "#b8341c", "#e86a2a"), bone="#2a0c08", shine="#6a2c1c", claw="#ffd060")


# name -> (drawing, light of each layer from the back to the front, half of the span in blocks)
WINGS = {
    "skrzydla_feniksa": (phoenix, (6, 9, 13, 15), 1.2),
    "skrzydla_krysztalowe": (crystal, (8, 13, 15), 1.05),
    "skrzydla_zorzy": (aurora, (10, 15, 15), 1.1),
    "skrzydla_nietoperza": (bat, (4, 0), 1.4),
    "skrzydla_aniola": (angel, (6, 8, 10, 12), 1.3),
    "skrzydla_motyla": (butterfly, (6, 8), 0.95),
    "skrzydla_cyber": (storm, (0, 15, 6), 1.15),
    "skrzydla_galaktyki": (galaxy, (8, 15), 1.1),
    "skrzydla_teczy": (rainbow, (8, 10, 12, 12), 1.25),
    "skrzydla_drzewa_zycia": (leaf, (4, 12), 1.0),
    "skrzydla_smoka": (dragon, (5, 0), 1.35),
    "skrzydla_upadlego": (fallen, (0, 0, 4, 10), 1.3),
}

DISPLAY = {
    "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def boxes(image, z, depth, key, light):
    """One box per run of the same row of the picture, `depth` thick, its middle at z."""
    alpha = image.split()[3].load()
    out = []
    for y in range(SIZE):
        x = 0
        while x < SIZE:
            if not alpha[x, y]:
                x += 1
                continue
            end = x
            while end + 1 < SIZE and alpha[end + 1, y]:
                end += 1
            u0, u1, v0, v1 = x * UNIT, (end + 1) * UNIT, y * UNIT, (y + 1) * UNIT
            r = lambda v: round(v, 3)
            element = {
                "from": [r(u0), r(16 - v1), r(z - depth / 2)], "to": [r(u1), r(16 - v0), r(z + depth / 2)],
                "faces": {
                    "south": {"uv": [r(u0), r(v0), r(u1), r(v1)], "texture": key},
                    "north": {"uv": [r(u1), r(v0), r(u0), r(v1)], "texture": key},
                    "up": {"uv": [r(u0), r(v0), r(u1), r(v0 + UNIT)], "texture": key},
                    "down": {"uv": [r(u0), r(v1 - UNIT), r(u1), r(v1)], "texture": key},
                    "west": {"uv": [r(u0), r(v0), r(u0 + UNIT), r(v1)], "texture": key},
                    "east": {"uv": [r(u1 - UNIT), r(v0), r(u1), r(v1)], "texture": key},
                },
            }
            if light:
                element["light_emission"] = light
            out.append(element)
            x = end + 1
    return out


def build_wing(kit, name, layers, lights):
    for side in "pl":
        refs, elements = {}, []
        for i, image in enumerate(layers):
            if side == "l":
                image = image.transpose(Image.FLIP_LEFT_RIGHT)
            file = f"{name}_{side}_{i}"
            kit.save(image, "textures", "item", "kosmetyki", file + ".png")
            refs[f"l{i}"] = "mchosting:item/kosmetyki/" + file
            # The layers stand one behind the other: +z of the model is what shows behind the player.
            elements += boxes(image, 8 + (i - (len(layers) - 1) / 2) * 0.45, 0.4, f"#l{i}", lights[i])
        refs["particle"] = refs["l0"]
        kit.write_json({"textures": refs, "gui_light": "front", "display": DISPLAY, "elements": elements},
                       "models", "item", "kosmetyki", f"{name}_{side}.json", compact=True)
        kit.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/kosmetyki/{name}_{side}"}},
                       "items", "kosmetyki", f"{name}_{side}.json")


def pair(layers):
    """Both wings spread, as the shop shows them."""
    right = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for image in layers:
        right.alpha_composite(image)
    out = Image.new("RGBA", (SIZE * 2, SIZE), (0, 0, 0, 0))
    out.alpha_composite(right, (SIZE, 0))
    out.alpha_composite(right.transpose(Image.FLIP_LEFT_RIGHT), (0, 0))
    return out


def build(kit):
    for name, (draw, lights, _) in WINGS.items():
        layers = draw()
        build_wing(kit, name, layers, lights)
        # The pair is also the item of the shop and the inventory: a flat picture of both wings.
        icon = Image.new("RGBA", (SIZE * 2, SIZE * 2), (0, 0, 0, 0))
        icon.alpha_composite(pair(layers), (0, SIZE // 2))
        kit.save(icon, "textures", "item", "kosmetyki", name + ".png")
        tex = "mchosting:item/kosmetyki/" + name
        kit.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": tex}},
                       "models", "item", "kosmetyki", name + ".json")
        kit.write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")


if __name__ == "__main__":
    scale, cols = 4, 4
    rows = (len(WINGS) + cols - 1) // cols
    board = Image.new("RGBA", (SIZE * 2 * scale * cols, SIZE * scale * rows), (7, 19, 33, 255))
    for i, (name, (draw, _, _)) in enumerate(WINGS.items()):
        board.alpha_composite(pair(draw()).resize((SIZE * 2 * scale, SIZE * scale), Image.NEAREST),
                              ((i % cols) * SIZE * 2 * scale, (i // cols) * SIZE * scale))
    board.save(sys.argv[1])
