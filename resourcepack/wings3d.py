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


# name -> (drawing, light of each layer from the back to the front, half of the span in blocks)
WINGS = {
    "skrzydla_feniksa": (phoenix, (6, 9, 13, 15), 1.2),
    "skrzydla_krysztalowe": (crystal, (8, 13, 15), 1.05),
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
    scale = 6
    board = Image.new("RGBA", (SIZE * 2 * scale * len(WINGS), SIZE * scale), (7, 19, 33, 255))
    for i, (name, (draw, _, _)) in enumerate(WINGS.items()):
        board.alpha_composite(pair(draw()).resize((SIZE * 2 * scale, SIZE * scale), Image.NEAREST),
                              (i * SIZE * 2 * scale, 0))
    board.save(sys.argv[1])
