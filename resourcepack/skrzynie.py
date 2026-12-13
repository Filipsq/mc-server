"""Łowcy Okazów crates opened in the world (pl.mchosting.server.lowy.CrateShow): a 3D chest in
three looks, each as a body and a separate lid (the plugin swings the lid on its back hinge), the
light rays and the shockwave ring in three colours (by how rare the reward is), a star that flies
out, and a white screen flash for the slam (font mchosting:blysk, one character U+E900).

Item models: mchosting:lowy/skrzynia/<crate>_korpus and <crate>_wieko (crate = id from
skrzynki.yml: drewniana, zlota, diamentowa), promienie_<colour>, fala_<colour> (colour = zwykla,
rzadka, epicka), gwiazdka. The lock is on the north side (z 0): the plugin turns the chest so it
faces the player. Our own drawings, nothing copied.
"""
import random

from PIL import Image, ImageDraw

CRATES = {
    # wood, wood dark, band, band dark, lock, gem or None
    "drewniana": ("#a8743e", "#7a5028", "#5a5e68", "#3a3d44", "#c8ccd4", None),
    "zlota": ("#8a2f2a", "#5e1d1a", "#f0b82a", "#b07c12", "#fff07a", "#ff4040"),
    "diamentowa": ("#2a3a5e", "#1a2540", "#5ff0ff", "#2ab8d8", "#e8ffff", "#c070ff"),
}

# Colours of the rays and the ring, by tier (CrateAnimation.Tier).
TIERS = {
    "zwykla": ((255, 226, 110), (255, 250, 210)),
    "rzadka": ((90, 220, 255), (220, 250, 255)),
    "epicka": ((210, 100, 255), (255, 220, 255)),
}

DISPLAY = {
    "gui": {"rotation": [25, 145, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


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
    return image


def metal(base, dark, seed):
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgb(base))
    d = ImageDraw.Draw(image)
    for _ in range(30):
        d.point((rnd.randrange(16), rnd.randrange(16)), fill=rgb(dark))
    d.rectangle((0, 0, 15, 15), outline=rgb(dark))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        d.point((x, y), fill=(255, 255, 255, 200))
    return image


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
    return image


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
        e([2, 7.2, 3], [14, 8.4, 13], "#gold", light=15),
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


def beam_texture(color, core):
    """Five beams fanning up from the bottom middle, bright at the bottom, fading out at the top."""
    w, h = 64, 64
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = image.load()
    for x in range(w):
        for y in range(h):
            fade = (y / (h - 1)) ** 1.3  # 0 at the top, 1 at the bottom
            stripe = abs(((x + 0.5) / w * 5) % 1 - 0.5) * 2  # 0 in the middle of a beam
            if stripe < 0.45:
                t = 1 - stripe / 0.45
                c = tuple(round(color[i] + (core[i] - color[i]) * t) for i in range(3))
                px[x, y] = c + (round(200 * fade * (0.4 + 0.6 * t)),)
    return image


def rays(g, tier, color, core):
    e = g.element
    textures = {"beam": beam_texture(color, core)}
    planes = []
    for angle in (-45, -22.5, 0, 22.5):
        for axis_x in (True, False):
            if axis_x:
                el = e([-8, 0, 8], [24, 32, 8], "#beam", light=15, faces=("north", "south"), uv=[0, 0, 16, 16])
            else:
                el = e([8, 0, -8], [8, 32, 24], "#beam", light=15, faces=("east", "west"), uv=[0, 0, 16, 16])
            planes.append(g.with_rotation(el, g.rot(angle, "y", (8, 0, 8))) if angle else el)
    model(g, f"promienie_{tier}", textures, planes)


def ring(g, tier, color, core):
    e = g.element
    image = Image.new("RGBA", (16, 16), core + (230,))
    ImageDraw.Draw(image).rectangle((0, 0, 15, 15), outline=color + (160,))
    r, half, y = 7, 3, 0.5
    bars = [e([8 - half, y, 8 - r - 0.5], [8 + half, y + 0.6, 8 - r + 0.5], "#glow", light=15),
            e([8 - half, y, 8 + r - 0.5], [8 + half, y + 0.6, 8 + r + 0.5], "#glow", light=15),
            e([8 - r - 0.5, y, 8 - half], [8 - r + 0.5, y + 0.6, 8 + half], "#glow", light=15),
            e([8 + r - 0.5, y, 8 - half], [8 + r + 0.5, y + 0.6, 8 + half], "#glow", light=15)]
    bars += [g.with_rotation(b, g.rot(45, "y", (8, y, 8))) for b in bars[:4]]
    bars += [g.with_rotation(b, g.rot(22.5, "y", (8, y, 8))) for b in bars[:4]]
    bars += [g.with_rotation(b, g.rot(-22.5, "y", (8, y, 8))) for b in bars[:4]]
    model(g, f"fala_{tier}", {"glow": image}, bars)


def star(g):
    textures = {"star": g.noise_texture("#fff4a0", "#ffd23a", 81, light="#ffffff"),
                "star_core": g.noise_texture("#ffffff", "#fff6c0", 82)}
    model(g, "gwiazdka", textures, g.star_model())


def flash(g):
    """A white picture as a font character; shown as a fading title it flashes the screen."""
    g.save(Image.new("RGBA", (32, 16), (255, 255, 255, 170)), "textures", "font", "blysk.png")
    g.write_json({"providers": [{"type": "bitmap", "file": "mchosting:font/blysk.png", "height": 256,
                                 "ascent": 128, "chars": [""]}]}, "font", "blysk.json")


def build(g):
    """Writes the crate models into the pack (g = the generator module)."""
    for seed, (name, colors) in enumerate(CRATES.items()):
        chest(g, name, 70 + seed, *colors)
    for tier, (color, core) in TIERS.items():
        rays(g, tier, color, core)
        ring(g, tier, color, core)
    star(g)
    flash(g)
