"""Models of the shots in Łowcy: what flies out of a weapon and what gathers where it hits.

Each weapon's shot is built from a few small 3D models that the plugin moves every tick
(`lowy/.../shot/`), so a dragon can flap its wings and a storm can roll in. All models are centred on the
model origin and look to -z (north), like the pets: an item display turns its item around, so the plugin's
forward is the front of the model.

    python3 resourcepack/lowy_shots.py            writes mchosting:lowy/strzal/<name>
"""

import math
import random
import sys

from PIL import Image, ImageDraw

FACES = ("north", "south", "east", "west", "up", "down")
MIDDLE = 8


def rgba(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def speckled(base, dark, light, seed, spots=70):
    """A flat colour broken up by darker and lighter pixels, like Minecraft's own blocks."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba(base))
    draw = ImageDraw.Draw(image)
    for _ in range(spots):
        draw.point((rnd.randrange(16), rnd.randrange(16)), fill=rgba(dark if rnd.random() < .65 else light))
    return image


def scales(base, dark, edge):
    image = Image.new("RGBA", (16, 16), rgba(base))
    draw = ImageDraw.Draw(image)
    for row in range(0, 16, 4):
        shift = 2 if row // 4 % 2 else 0
        for x in range(-2, 16, 4):
            draw.arc((x + shift, row, x + shift + 4, row + 4), 0, 180, fill=rgba(dark))
            draw.point((x + shift + 2, row + 3), fill=rgba(edge))
    return image


def glowing(core, rim):
    """Bright in the middle, coloured at the edge: for fire, eyes and lightning."""
    image = Image.new("RGBA", (16, 16), rgba(rim))
    ImageDraw.Draw(image).rectangle((3, 3, 12, 12), fill=rgba(core))
    return image


def membrane(skin, bone, edge):
    """A wing seen from above, the shoulder on the left: skin between three bones, torn at the back."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.polygon([(0, 3), (30, 0), (31, 4), (27, 13), (29, 20), (21, 21), (20, 30), (11, 25), (5, 31), (0, 24)],
                 fill=rgba(skin))
    rnd = random.Random(4)
    for _ in range(90):
        x, y = rnd.randrange(32), rnd.randrange(32)
        if image.getpixel((x, y))[3]:
            draw.point((x, y), fill=rgba(edge, 255))
    for tip in ((30, 2), (28, 19), (20, 29), (5, 30)):
        draw.line((1, 5, *tip), fill=rgba(bone), width=2)
    return image


WHOLE = ("#glow", "#bolt", "#deep", "#core", "#shine")  # textures drawn whole on every face


def box(frm, to, texture, light=0, faces=FACES, uv=None, turn=None):
    """A box around the model origin; sizes are pixels (16 are a block)."""
    if texture in WHOLE and not uv:
        uv = [0, 0, 16, 16]
    size = [to[i] - frm[i] for i in range(3)]
    sides = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
    out = {"from": [round(v + MIDDLE, 3) for v in frm], "to": [round(v + MIDDLE, 3) for v in to], "faces": {}}
    for face in faces:
        w, h = (min(16, max(1, size[axis])) for axis in sides[face])
        out["faces"][face] = {"uv": list(uv) if uv else [0, 0, w, h], "texture": texture}
    if light:
        out["light_emission"] = light
    if turn:
        axis, angle, origin = turn
        out["rotation"] = {"axis": axis, "angle": angle, "origin": [v + MIDDLE for v in origin]}
    return out


def mirrored(elements):
    """The same boxes on the other side of the middle."""
    both = []
    for e in elements:
        both.append(e)
        twin = {**e, "from": [16 - e["to"][0], *e["from"][1:]], "to": [16 - e["from"][0], *e["to"][1:]]}
        if "rotation" in e:
            turn = e["rotation"]
            twin["rotation"] = {**turn, "angle": turn["angle"] if turn["axis"] == "x" else -turn["angle"],
                                "origin": [16 - turn["origin"][0], *turn["origin"][1:]]}
        both.append(twin)
    return both


# ---------------------------------------------------------------- the dragon of the Dragon Bow

DRAGON = {
    "skin": scales("#241a33", "#120c1c", "#5a3f7c"),
    "belly": speckled("#5b3b78", "#45295f", "#7a55a0", 3),
    "horn": speckled("#d9cfe6", "#a897bd", "#ffffff", 5),
    "glow": glowing("#ffe0ff", "#ff6bf0"),
    "spike": speckled("#a020c0", "#7a1496", "#d75cf0", 6),
}


def dragon_head():
    return [
        box((-3.5, -2.5, -4), (3.5, 3.5, 4), "#skin"),
        box((-2.6, -1.6, -10), (2.6, 1.4, -4), "#skin"),  # snout
        box((-2.9, 1.2, -10.2), (2.9, 2.1, -3.6), "#spike"),  # ridge over the snout
        *mirrored([
            box((1.1, 1.7, -10.1), (2.1, 2.7, -8.8), "#horn"),  # nostril
            box((3.2, .9, -3), (3.9, 2.3, -.9), "#glow", light=15),  # eye
            box((2.4, 2.4, -3.4), (4.3, 3.2, -.4), "#spike"),  # brow
            box((1.6, 3, 1), (3.1, 4.6, 6), "#horn", turn=("x", 22.5, (0, 3, 1))),  # horn
            box((1.9, 4.8, 5), (2.9, 5.9, 10), "#horn", turn=("x", 22.5, (0, 3, 1))),
            box((3.3, -1.5, 1.5), (5.4, 1.2, 3.6), "#spike", turn=("y", -22.5, (3.3, 0, 2))),  # cheek
            box((1.6, -2.5, -9.6), (2.3, -1.4, -8.8), "#horn"),  # fang
        ]),
    ]


def dragon_jaw():
    return [
        box((-2.3, -1.1, -6), (2.3, 0, .5), "#skin"),
        box((-1.8, -.1, -5.6), (1.8, .3, -.4), "#glow", light=15),  # the fire inside
        *mirrored([box((1.5, 0, -5.8), (2.1, 1, -5.1), "#horn"), box((1.6, 0, -3.6), (2.1, .7, -3), "#horn")]),
    ]


def dragon_body(width, spike):
    half = width / 2
    return [
        box((-half, -half, -5.2), (half, half, 5.2), "#skin"),
        box((-half + .8, -half - .4, -4.8), (half - .8, -half + .1, 4.8), "#belly"),
        box((-.6, half, -3.4), (.6, half + spike, -.6), "#spike"),
        box((-.6, half, 1), (.6, half + spike * .8, 3.6), "#spike"),
    ]


def dragon_tail():
    return [
        box((-1.1, -1.1, -5.2), (1.1, 1.1, 3), "#skin"),
        box((-.5, 1, -3), (.5, 2.4, -1), "#spike"),
        box((-3, -.4, 2), (3, .4, 5), "#spike"),  # the blade at the end
        box((-1.7, -.4, 5), (1.7, .4, 7.6), "#spike"),
        box((-.6, -.4, 7.6), (.6, .4, 9.6), "#glow", light=15),
    ]


def spirit(alpha):
    """The wing of the dragon's spirit: light with holes, fading with the alpha."""
    image = membrane("#c44dff", "#ffd9ff", "#ff8df6")
    fade = image.getchannel("A").point(lambda a: a * alpha // 255)
    image.putalpha(fade)
    return image


def spirit_wing(side):
    tip = 23 * side
    skin = sorted((0, tip))
    return [box((skin[0], 0, -6), (skin[1], 0, 14), "#wing", light=15, faces=("up", "down"),
                uv=[0, 0, 16, 16] if side > 0 else [16, 0, 0, 16])]


def dragon_wing(side):
    """Joined to the body at the origin; the plugin beats it around the z axis."""
    tip = 23 * side
    skin, bone, claw = (sorted(pair) for pair in ((0, tip), (0, 21 * side), (20 * side, tip)))
    return [
        box((skin[0], -.1, -6), (skin[1], .1, 14), "#wing", faces=("up", "down"),
            uv=[0, 0, 16, 16] if side > 0 else [16, 0, 0, 16]),
        box((bone[0], -.7, -6.2), (bone[1], .7, -4.8), "#skin"),
        box((claw[0], -.5, -8.4), (claw[1], .5, -5.4), "#horn"),
    ]


# ---------------------------------------------------------------- the storm of the Storm Crossbow

def clear(color, alpha):
    return Image.new("RGBA", (16, 16), rgba(color, alpha))


STORM = {
    "metal": speckled("#7f93b8", "#5d6f93", "#aebedb", 8),
    "bolt": glowing("#ffffff", "#9ee7ff"),
    "deep": glowing("#9ee7ff", "#3b6bff"),
    "cloud": speckled("#4d566d", "#464e64", "#566079", 9, 90),
    "dark": speckled("#333a4e", "#2d3345", "#3b4359", 10, 90),
    "core": clear("#f6feff", 255),
    "shine": clear("#7fd0ff", 78),
}
# The same cloud while a flash is inside it.
LIT = {"cloud": speckled("#6b7ba6", "#62719b", "#7889b6", 9, 90), "dark": speckled("#dff1ff", "#bfe0ff", "#ffffff", 10)}


def storm_bolt():
    """A crossbow bolt whose head is a flash of lightning."""
    return [
        box((-.5, -.5, -3), (.5, .5, 9), "#metal"),
        box((-1.6, -.45, -5.5), (.4, .45, -2.4), "#bolt", light=15),
        box((-.4, -.45, -8.4), (1.6, .45, -4.8), "#bolt", light=15),
        box((-1.2, -.45, -11), (.5, .45, -7.7), "#bolt", light=15),
        box((-.35, -.35, -13), (.35, .35, -10.8), "#bolt", light=15),
        box((-2.4, -.2, 5.4), (2.4, .2, 9), "#deep", light=12),
        box((-.2, -2.4, 5.4), (.2, 2.4, 9), "#deep", light=12),
    ]


def storm_cloud(light=0):
    """A heap of puffs: big ones in the middle, small ones around them, flat and dark below."""
    rnd = random.Random(21)
    boxes = [((-12, -3, -8), (12, 4, 8), "#cloud"), ((-9, -4, -11), (8, 2, 11), "#cloud"),
             ((-9, 3, -6), (5, 9, 6), "#cloud"), ((-3, 2, -5), (9, 7, 7), "#cloud"),
             ((-9, -5.5, -6), (9, -2.5, 6), "#dark"), ((-5, -7, -3), (6, -5, 4), "#dark")]
    for i in range(13):
        angle, half = i * 6.283 / 13, rnd.uniform(2, 3.6)
        x, y, z = 13.5 * math.cos(angle), rnd.uniform(-2.4, 1.6), 9.5 * math.sin(angle)
        boxes.append(((x - half * 1.2, y - half * .8, z - half), (x + half * 1.2, y + half * .8, z + half), "#cloud"))
    return [box([round(v, 1) for v in a], [round(v, 1) for v in b], texture, light=light) for a, b, texture in boxes]


def lightning():
    """One straight piece of a flash, a block long: a white core in a blue glow. The plugin strings pieces together
    and scales them."""
    return [box((-half, -half, -8), (half, half, 8), texture, light=15)
            for texture, half in (("#core", .5), ("#shine", 1.5))]


def floor_light():
    """Light on the ground: the round glow of the Legends, lying down."""
    return [{"from": [0, 8, 0], "to": [16, 8, 16], "shade": False, "light_emission": 15,
             "faces": {side: {"uv": [0, 0, 16, 16], "texture": "#t", "tintindex": 0} for side in ("up", "down")}}]


SPIRIT = {"": 215, "_1": 160, "_2": 105, "_3": 50}
MODELS = {
    "smok_glowa": (DRAGON, dragon_head()),
    "smok_szczeka": (DRAGON, dragon_jaw()),
    "smok_szyja": (DRAGON, dragon_body(4.6, 1.8)),
    "smok_tulow": (DRAGON, dragon_body(6.6, 2.6)),
    "smok_biodra": (DRAGON, dragon_body(5, 2)),
    "smok_ogon": (DRAGON, dragon_tail()),
    "smok_skrzydlo_l": ({**DRAGON, "wing": membrane("#6a2a92", "#1c1428", "#8436b0")}, dragon_wing(-1)),
    "smok_skrzydlo_p": ({**DRAGON, "wing": membrane("#6a2a92", "#1c1428", "#8436b0")}, dragon_wing(1)),
    **{f"smok_duch_{side}{step}": ({"wing": spirit(alpha)}, spirit_wing(way))
       for side, way in (("l", -1), ("p", 1)) for step, alpha in SPIRIT.items()},
    "burza_belt": (STORM, storm_bolt()),
    "burza_chmura": (STORM, storm_cloud()),
    "burza_chmura_blysk": (LIT, storm_cloud(light=15)),
    "burza_piorun": (STORM, lightning()),
}


LIGHTS = {"swiatlo" + step: "mchosting:item/legendy/fx/glow" + step for step in SPIRIT}  # tinted by the plugin


def build(g):
    folder = ("item", "lowy", "strzal")
    drawn = {}
    for name, (textures, elements) in MODELS.items():
        used = {face["texture"][1:] for e in elements for face in e["faces"].values()}
        # Parts of one dragon share their textures; a cloud lit from inside and a fading wing have their own.
        kit = name if textures not in (DRAGON, STORM) and "duch" in name or textures is LIT else name.split("_")[0]
        refs = {}
        for key in sorted(used):
            file = f"{kit}_{key}"
            if file not in drawn:
                g.save(textures[key], "textures", *folder, file + ".png")
                drawn[file] = True
            refs[key] = "mchosting:item/lowy/strzal/" + file
        write(g, name, refs, elements, "side")
    for name, texture in LIGHTS.items():
        write(g, name, {"t": texture}, floor_light(), "front", tinted=True)
    return sorted((*MODELS, *LIGHTS))


def write(g, name, refs, elements, light, tinted=False):
    refs["particle"] = refs[sorted(refs)[0]]
    model = {"type": "minecraft:model", "model": "mchosting:item/lowy/strzal/" + name}
    if tinted:
        model["tints"] = [{"type": "minecraft:dye", "default": -1}]
    g.write_json({"textures": refs, "gui_light": light, "elements": elements},
                 "models", "item", "lowy", "strzal", name + ".json", compact=True)
    g.write_json({"model": model}, "items", "lowy", "strzal", name + ".json")


if __name__ == "__main__":
    import generator
    sys.stdout.write("\n".join(build(generator)) + "\n")
