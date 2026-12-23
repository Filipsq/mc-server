"""Shapes that belong to one weapon only.

`legendy_fx.py` draws white shapes every weapon shares and tints. A weapon with its own attacks (list `_wlasne` in
`efekty.yml`) gets shapes of its own, already in colour (`tint: none`), from its own file: `legendy_attacks_terron.py`
has the cracks, stone and dust of the titan's hammer, `legendy_attacks_ignar.py` the feathers and flames of the phoenix
blade, and so on. Such a file says in `PICTURES` which pictures it draws (name -> maker, frames, ticks per frame; a maker
with several frames takes the phase of the loop, 0..1) and in `models()` what they are drawn on (name -> textures by
letter, elements, and the `display` of shapes that need one). Names start with the weapon's theme (`tytan_`, `feniks_`).
The brushes and the sheets are in `legendy_attack_kit.py`.

`reka_<weapon>` is the weapon itself, held by the end of its handle: the model that strikes in the player's hands.

The rules of `legendy_fx.py` hold: one block large, centred on the model origin, four fade steps (`name`, `name_1` ..
`name_3`), flat shapes lie on the ground with the top of the picture pointing forward. Shapes that stand on the
ground (flames, pillars, sparks) rise from the origin and turn to the viewer (`face: upright`).

`build(g)` writes the shapes; `python3 legendy_attacks.py sheet out.png [weapon]` draws the pictures. Run it after
`legendy_weapons.build`: the models in the hands are made of the weapons.
"""

import importlib
import sys

import numpy as np
from PIL import Image

import legendy_weapons
from legendy_attack_kit import HIGHEST, LOWEST

FADES = (1.0, .68, .42, .2)
FAINT = 2  # from this fade step on a picture is half as large: it is hardly seen any more, and four copies cost memory
WEAPONS = ("terron", "ignar", "kazen", "feral", "umbra", "vortex", "nereus", "hyora", "solaris", "grimor", "raigen", "astra", "hanami", "noctis", "arcanum", "draven", "crimson", "chronos", "nebula", "eternum")


def shapes(weapon):
    return importlib.import_module("legendy_attacks_" + weapon)


def frames(maker, count):
    return [maker()] if count == 1 else [maker(k / count) for k in range(count)]


def smaller(pixels):
    """Half the size, without dark rims where a shape ends. Sides stay multiples of 16: the game gives up a step of
    detail for a whole atlas (textures seen from afar) when one picture in it cannot be halved four times."""
    h, w = pixels.shape[0], pixels.shape[1]
    if h % 32 or w % 32:
        return pixels
    alpha = pixels[:h, :w, 3:4]
    parts = np.concatenate([pixels[:h, :w, :3] * alpha, alpha], axis=-1).reshape(h // 2, 2, w // 2, 2, 4).mean(axis=(1, 3))
    return np.concatenate([parts[..., :3] / np.maximum(parts[..., 3:], 1e-6), parts[..., 3:]], axis=-1)


def picture(pixels, fade=1.0):
    data = np.clip(pixels, 0, 1).copy()
    data[..., 3] *= fade
    data[data[..., 3] <= 0] = 0
    return Image.fromarray(np.round(data * 255).astype(np.uint8), "RGBA")


def boxes(name, elements):
    """The elements of a model, if the game can read them. One box that is too far out, or inside out, is enough for it to
    draw the purple and black block of a missing model instead."""
    for e in elements:
        if min(*e["from"], *e["to"]) < LOWEST or max(*e["from"], *e["to"]) > HIGHEST or any(a > b for a, b in zip(e["from"], e["to"])):
            raise ValueError(f"{name}: a model cannot have a box from {e['from']} to {e['to']}")
    return elements


def in_hands(g, weapon, own):
    """The weapon that strikes in the player's hands: the same model with the end of its handle on the origin. Its file
    may have `looks()`, the same weapon with something around it (name -> textures by letter, elements): a blade that
    catches fire while it strikes. A third part is a pose of its own, for a weapon that flies through the hall. And
    `bare()`, the weapon with a piece of it gone (name -> elements)."""
    sprite = legendy_weapons.finish(weapon, legendy_weapons.WEAPONS[weapon][0]())
    pose = legendy_weapons.held(weapon, sprite)
    folder, steel = ("models", "item", "legendy", "fx"), "mchosting:item/legendy/bron/" + weapon
    g.write_json({"parent": steel, "display": pose}, *folder, "reka_" + weapon + ".json", compact=True)
    write_item(g, "reka_" + weapon)
    looks = {name: (textures, legendy_weapons.relief(sprite) + around, *posed) for name, (textures, around, *posed) in getattr(own, "looks", dict)().items()}
    looks |= {name: ({}, elements) for name, elements in getattr(own, "bare", dict)().items()}
    for name, (textures, elements, *posed) in looks.items():
        texture = {"t": steel, "particle": steel, **{k: "mchosting:item/legendy/fx/" + v for k, v in textures.items()}}
        g.write_json({"textures": texture, "elements": boxes(name, elements), "display": posed[0] if posed else pose}, *folder, name + ".json", compact=True)
        write_item(g, name)


def write_item(g, name):
    g.write_json({"model": {
        "type": "minecraft:model", "model": "mchosting:item/legendy/fx/" + name,
        "tints": [{"type": "minecraft:dye", "default": -1}],
    }}, "items", "legendy", "fx", name + ".json")


def write(g, own):
    """Writes the pictures and models of one file of shapes; returns the models."""
    folder = ("textures", "item", "legendy", "fx")
    drawn = {name: frames(maker, count) for name, (maker, count, _) in own.PICTURES.items()}
    built = own.models()
    for step, fade in enumerate(FADES):
        suffix = "" if step == 0 else f"_{step}"
        for name, pictures in drawn.items():
            images = [picture(smaller(p) if step >= FAINT else p, fade) for p in pictures]
            strip = Image.new("RGBA", (images[0].width, images[0].height * len(images)))
            for i, image in enumerate(images):
                strip.paste(image, (0, i * image.height))
            g.save(strip, *folder, name + suffix + ".png")
            if len(images) > 1:
                wide, high = images[0].size
                # Without a size the game takes frames for squares.
                size = {} if wide == high else {"width": wide, "height": high}
                g.write_json({"animation": {"frametime": own.PICTURES[name][2], **size}}, *folder, name + suffix + ".png.mcmeta")
        for name, (textures, elements, *display) in built.items():
            texture = {k: "mchosting:item/legendy/fx/" + v + suffix for k, v in textures.items()}
            model = {"textures": texture, "elements": boxes(name, elements)}
            if display:
                model["display"] = display[0]
            if step:
                model = {"parent": "mchosting:item/legendy/fx/" + name, "textures": texture}
            g.write_json(model, "models", "item", "legendy", "fx", name + suffix + ".json", compact=True)
            write_item(g, name + suffix)
    return built


def build(g, only=None):
    """Writes the shapes of every weapon, or of `only` one."""
    made = {}
    for weapon in WEAPONS:
        if only and weapon != only:
            continue
        own = shapes(weapon)
        made.update(write(g, own))
        if weapon in legendy_weapons.SWINGING:
            in_hands(g, weapon, own)
    return sorted(made)


def sheet(path, only=None):
    draw_sheet(path, [(name, frames(maker, count)[0]) for weapon in WEAPONS if not only or weapon == only
                      for name, (maker, count, _) in shapes(weapon).PICTURES.items()])


def draw_sheet(path, drawn, cell=268, cols=6):
    """All pictures side by side, on a dark ground."""
    out = Image.new("RGBA", (cols * cell, (len(drawn) + cols - 1) // cols * cell), (58, 62, 74, 255))
    for i, (_, pixels) in enumerate(drawn):
        tile = picture(pixels)
        size = cell - 12
        tile = tile.resize((size * tile.width // max(tile.size), size * tile.height // max(tile.size)), Image.NEAREST)
        out.alpha_composite(tile, (i % cols * cell + 6, i // cols * cell + 6))
    out.save(path)


if __name__ == "__main__":
    if sys.argv[1] == "sheet":
        sheet(*sys.argv[2:4])
