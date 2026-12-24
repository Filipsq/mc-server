"""The crates of Łowcy Okazów (pl.mchosting.server.lowy.CrateStands, CrateScene): a 3D chest in three
looks, each as a body and a separate lid (the plugin swings the lid on its back hinge). What comes out
of them is in lowy_skrzynki_art.py.

Item models: mchosting:lowy/skrzynia/<crate>_korpus and <crate>_wieko (crate = id from
skrzynki.yml: drewniana, zlota, diamentowa). The lock is on the north side (z 0): the plugin turns the
chest so it faces the player. Our own drawings, nothing copied.
"""
import random

from PIL import Image, ImageDraw

CRATES = {
    # wood, wood dark, band, band dark, lock, gem or None
    "drewniana": ("#a8743e", "#7a5028", "#5a5e68", "#3a3d44", "#c8ccd4", None),
    "zlota": ("#8a2f2a", "#5e1d1a", "#f0b82a", "#b07c12", "#fff07a", "#ff4040"),
    "diamentowa": ("#2a3a5e", "#1a2540", "#5ff0ff", "#2ab8d8", "#e8ffff", "#c070ff"),
}

DISPLAY = {
    "gui": {"rotation": [25, 145, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def solid(image, base):
    """The picture on its own colour: whatever is half clear in it would let one look through the crate."""
    out = Image.new("RGBA", image.size, rgb(base))
    out.alpha_composite(image)
    return out


def planks(base, dark, seed):
    """Wooden planks: three horizontal boards with grain and dark gaps."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgb(base))
    d = ImageDraw.Draw(image)
    for row in (5, 10, 15):
        d.line((0, row, 15, row), fill=rgb(dark))
    for _ in range(26):
        x, y = rnd.randrange(16), rnd.randrange(16)
        d.line((x, y, min(15, x + rnd.randrange(2, 5)), y), fill=rgb(dark, 150))
    return solid(image, base)


def metal(base, dark, seed):
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgb(base))
    d = ImageDraw.Draw(image)
    for _ in range(30):
        d.point((rnd.randrange(16), rnd.randrange(16)), fill=rgb(dark))
    d.rectangle((0, 0, 15, 15), outline=rgb(dark))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        d.point((x, y), fill=(255, 255, 255, 200))
    return solid(image, base)


def treasure():
    """Glowing gold coins seen from above when the lid opens."""
    rnd = random.Random(7)
    image = Image.new("RGBA", (16, 16), rgb("#f0b82a"))
    d = ImageDraw.Draw(image)
    for _ in range(18):
        x, y = rnd.randrange(16), rnd.randrange(16)
        d.ellipse((x - 1, y - 1, x + 1, y + 1), fill=rgb("#ffe066"), outline=rgb("#c08a18"))
    for _ in range(6):
        d.point((rnd.randrange(16), rnd.randrange(16)), fill=(255, 255, 255, 255))
    return image


def gem(color):
    image = Image.new("RGBA", (16, 16), rgb(color))
    d = ImageDraw.Draw(image)
    d.rectangle((0, 0, 15, 15), outline=rgb("#ffffff", 180))
    d.line((3, 3, 7, 3), fill=(255, 255, 255, 230))
    return solid(image, color)


def model(g, name, textures, elements):
    refs = {}
    for key, image in textures.items():
        g.save(image, "textures", "item", "lowy", "skrzynia", f"{name}_{key}.png")
        refs[key] = f"mchosting:item/lowy/skrzynia/{name}_{key}"
    refs["particle"] = refs[next(iter(textures))]
    g.write_json({"textures": refs, "gui_light": "side", "display": DISPLAY, "elements": elements},
                 "models", "item", "lowy", "skrzynia", name + ".json")
    g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowy/skrzynia/{name}"}},
                 "items", "lowy", "skrzynia", name + ".json")


def chest(g, name, seed, wood, wood_dark, band, band_dark, lock, gem_color):
    e = g.element
    textures = {"wood": planks(wood, wood_dark, seed), "band": metal(band, band_dark, 3),
                "lock": metal(lock, band_dark, 4), "gold": treasure(), "inside": g.solid("#1a120a")}
    # Body: 14 wide, 9 high, 12 deep; its top edge at y 9 carries the lid hinge at the back (z 14).
    body = [
        e([1, 0, 2], [15, 9, 14], "#wood", faces=("north", "south", "east", "west", "down")),
        e([1.5, 8.6, 2.5], [14.5, 8.6, 13.5], "#inside", faces=("up",)),
        e([2, 8.2, 3], [14, 8.9, 13], "#gold", light=15),
        e([0.8, 0, 1.8], [2.6, 9, 3.6], "#band"), e([13.4, 0, 1.8], [15.2, 9, 3.6], "#band"),
        e([0.8, 0, 12.4], [2.6, 9, 14.2], "#band"), e([13.4, 0, 12.4], [15.2, 9, 14.2], "#band"),
        e([0.8, -0.2, 1.8], [15.2, 1.2, 14.2], "#band"),
        e([6.8, 5, 1.4], [9.2, 9, 2], "#lock"),
    ]
    lid = [
        e([1, 9, 2], [15, 12.5, 14], "#wood"),
        e([1.6, 12.5, 2.6], [14.4, 14, 13.4], "#wood"),
        e([0.8, 9, 1.8], [2.6, 12.7, 14.2], "#band"), e([13.4, 9, 1.8], [15.2, 12.7, 14.2], "#band"),
        e([7, 9, 1.8], [9, 14.2, 14.2], "#band"),
        e([6.6, 7.6, 1.1], [9.4, 10.6, 1.9], "#lock"),
        e([7.5, 8.2, 0.9], [8.5, 9.4, 1.1], "#inside", faces=("north",)),
    ]
    if gem_color:
        textures["gem"] = gem(gem_color)
        lid.append(e([7.2, 12.4, 1.5], [8.8, 13.6, 2.2], "#gem", light=12))
        body += [e([3.6, 3.6, 1.6], [5, 5, 2.1], "#gem", light=10), e([11, 3.6, 1.6], [12.4, 5, 2.1], "#gem", light=10)]
    extra = ["gem"] if gem_color else []
    model(g, f"{name}_korpus", {k: textures[k] for k in ["wood", "band", "lock", "inside", "gold"] + extra}, body)
    model(g, f"{name}_wieko", {k: textures[k] for k in ["wood", "band", "lock", "inside"] + extra}, lid)


def build(g):
    """Writes the crate models into the pack (g = the generator module)."""
    for seed, (name, colors) in enumerate(CRATES.items()):
        chest(g, name, 70 + seed, *colors)
