"""Pictures of the armour: an icon for every part (legendy/zbroja/ikona/<set>_<part>, and _chest_ciemna for no armour at all)
and the figure of the armour window (legendy/zbroja/manekin), which the game draws from the real models. Built by
legendy_armor.py.
"""

import numpy as np
from PIL import Image, ImageFilter

import legendy_armor as armor
import legendy_armor_kit as kit
import legendy_armorer

SIZE = 64                       # of an icon; a slot shows it 16 pixels wide
SMOOTH = 4                      # everything is drawn that many times larger first
JOINTS = {"head": (0, 24, 0), "arm_r": (5, 22, 0), "arm_l": (-5, 22, 0)}       # where the zero of a piece is on the figure
CLOTH = ("tails", "ribbon", "ends", "cape", "heart")                            # moving parts that belong to the chest


def view(pitch, yaw):
    """The turn of display settings: the figure looks away from the viewer until it is turned around."""
    return kit._axis("x", pitch) @ kit._axis("y", yaw)


# ---- a small painter for baked pieces --------------------------------------------------------------


def draw(quads, turn, scale, size, middle):
    """An image of quads: (four corners, their places in a picture, the picture, glow)."""
    w, h = size[0] * SMOOTH, size[1] * SMOOTH
    out, depth = np.zeros((h, w, 4)), np.full((h, w), -1e9)
    sun = kit.unit((-.42, .78, .55))
    for corners, uv, picture, glow in quads:
        p = np.array(corners) @ turn.T * scale * SMOOTH * (1, -1, 1) + (middle[0] * SMOOTH, middle[1] * SMOOTH, 0)
        across, down = p[3] - p[0], p[1] - p[0]
        area = across[0] * down[1] - across[1] * down[0]
        if abs(area) < 1e-6:
            continue
        x0, y0 = np.maximum(np.floor(p[:, :2].min(0)), 0).astype(int)
        x1, y1 = np.minimum(np.ceil(p[:, :2].max(0)) + 1, (w, h)).astype(int)
        if x0 >= x1 or y0 >= y1:
            continue
        y, x = np.mgrid[y0:y1, x0:x1] + .5
        dx, dy = x - p[0, 0], y - p[0, 1]
        a, b = (dx * down[1] - dy * down[0]) / area, (across[0] * dy - across[1] * dx) / area
        z = p[0, 2] + a * across[2] + b * down[2]
        uv = np.array(uv)
        place = uv[0] + a[..., None] * (uv[3] - uv[0]) + b[..., None] * (uv[1] - uv[0])
        th, tw = picture.shape[:2]
        color = picture[np.clip((place[..., 1] * th).astype(int), 0, th - 1), np.clip((place[..., 0] * tw).astype(int), 0, tw - 1)]
        seen = (a >= 0) & (a <= 1) & (b >= 0) & (b <= 1) & (color[..., 3] > 127) & (z > depth[y0:y1, x0:x1])
        normal = turn @ kit.unit(np.cross(corners[1] - corners[0], corners[3] - corners[0]))
        light = 1.06 if glow else .62 + .5 * max(0, normal @ sun)
        out[y0:y1, x0:x1][seen] = np.concatenate([np.minimum(color[seen][:, :3] * light, 255), np.full((seen.sum(), 1), 255)], 1)
        depth[y0:y1, x0:x1][seen] = z[seen]
    alpha = out[..., 3:] / 255
    small = np.concatenate([out[..., :3] * alpha, alpha], 2).reshape(size[1], SMOOTH, size[0], SMOOTH, 4).mean((1, 3))
    small[..., :3] /= np.maximum(small[..., 3:], 1e-6)
    return Image.fromarray(np.dstack([small[..., :3], small[..., 3] * 255]).round().clip(0, 255).astype(np.uint8), "RGBA")


def seen(piece, quads, picture, by=(0, 0, 0)):
    """Baked quads as the painter wants them, moved to their place on the figure. Glass is left out: it only flashes."""
    sheet = np.asarray(picture.convert("RGBA"))
    return [(np.array(c) + by, uv, sheet if mat is None else _still(mat), glow)
            for c, uv, _, mat, glow, _ in quads if mat not in kit.GLASS]


def _still(mat):
    frame = kit.MOVING[mat][0][3] if mat in kit.MOVING else kit.paint(mat, 16, 16, "north", 1, np.ones((2, 2)))
    return frame if frame.shape[2] == 4 else np.dstack([frame, np.full(frame.shape[:2], 255, np.uint8)])


def framed(quads, turn, size=SIZE, margin=4):
    """The quads as large as they fit."""
    p = np.concatenate([q[0] for q in quads]) @ turn.T
    low, high = p[:, :2].min(0), p[:, :2].max(0)
    scale = (size - 2 * margin) / (high - low).max()
    middle = (low + high) / 2 * scale
    return draw(quads, turn, scale, (size, size), (size / 2 - middle[0], size / 2 + middle[1]))


def outlined(image, color=(16, 14, 30, 255), wide=2):
    """A dark rim around a slightly lighter picture, so that the icon stands out in a slot of any colour."""
    solid = image.getchannel("A").point(lambda v: 255 if v > 90 else 0)
    image = Image.merge("RGBA", [c.point(lambda v: round(255 * (v / 255) ** .82)) for c in image.split()[:3]] + [image.getchannel("A")])
    rim = solid.filter(ImageFilter.MaxFilter(wide * 2 + 1))
    out = Image.new("RGBA", image.size, color)
    out.putalpha(rim)
    out.alpha_composite(image)
    return out


def darkened(image):
    """The same part as a shadow: its shape can be told, its colours not."""
    a = np.asarray(image).astype(float)
    grey = a[..., :3] @ (.3, .59, .11)
    out = np.dstack([18 + grey * .30, 24 + grey * .34, 42 + grey * .42, a[..., 3] * .9])
    return Image.fromarray(out.clip(0, 255).astype(np.uint8), "RGBA")


# ---- trousers and boots, which are pictures only ---------------------------------------------------


def legs(picture, grow, apart=0.):
    """Both legs with an armour layer wrapped around them, as the game does it: a baked piece."""
    sheet = Image.new("RGBA", (128, 128))
    sheet.paste(picture, (0, 0))
    piece, quads = kit.Piece(), []
    rects = {"east": (0, 20, 4, 32), "north": (4, 20, 8, 32), "west": (8, 20, 12, 32), "south": (12, 20, 16, 32),
             "up": (8, 20, 4, 16), "down": (12, 16, 8, 20)}
    for i, x in enumerate((1.95 + apart, -1.95 - apart)):
        piece.box("black", (x, 6, 0), (4 + 2 * grow, 12 + 2 * grow, 4 + 2 * grow + i * .01))
        for side, (u0, v0, u1, v1) in rects.items():
            if i:           # the left leg is the mirror image of the right one
                side, u0, u1 = {"east": "west", "west": "east"}.get(side, side), u1, u0
            uv = [(u / 64, v / 64) for u, v in ((u0, v0), (u0, v1), (u1, v1), (u1, v0))]
            quads.append([piece.boxes[i].side(side)[2], uv, None, None, False, (i, side)])
    return piece, quads, sheet


# ---- the figure ------------------------------------------------------------------------------------

VIEWS = {"przod": (8, 205), "tyl": (8, 25)}
CENTRE, ZOOM = np.array([0, 20, 0]), 1.5        # what is in the middle of the figure's picture, pixels of a menu for one of the skin
LOWER = -9                                      # the figure stands over four rows, its item is in the second one


def figure():
    """A training dummy of cloth and wood that wears the armour."""
    p = kit.Piece()
    p.box("linen", (0, 28, 0), (8, 8, 8)).box("linen_d", (0, 18, 0), (8, 12, 4))
    p.box("linen", (6, 18, 0), (4, 12, 4), pair=True).box("linen_d", (1.95, 6, 0), (3.9, 12, 4), pair=True)
    p.box("leather", (1.7, 28.4, -4.1), (.6, 2.6, .3), (0, 0, 45), True).box("leather", (1.7, 28.4, -4.1), (.6, 2.6, .3), (0, 0, -45), True)
    p.box("leather", (0, 25.4, -4.1), (3.4, .5, .3))
    p.box("leather", (0, 24.1, 0), (8.6, .8, 5)).box("leather", (0, 12.2, 0), (8.5, 1, 4.5))
    p.round("wood", (0, -.8, 0), 9, 1.5)
    return (p, *kit.bake(p))


def _display(place, piece, turn, angles):
    middle, size = armor.fit(piece)
    move = turn @ (middle + JOINTS.get(place, (0, 0, 0)) - CENTRE) * ZOOM + (0, LOWER, 0)
    return {"gui": {"rotation": [*angles, 0], "translation": armor.rounded(move), "scale": armor.rounded([ZOOM / size] * 3, 5)}}


def dummy(g, baked):
    """The item of the armour window. The plugin names on it the sets in the four places, then the side to look at."""
    folder = armor.ROOT + "manekin/"

    def shown(name, place, piece):
        for side, angles in VIEWS.items():
            data = {"parent": "mchosting:" + armor.ROOT + name + "_" + place, "display": _display(place, piece, view(*angles), angles)}
            g.write_json(data, "models", *(folder + name + "_" + place + "_" + side + ".json").split("/"), compact=True)

    piece, quads, picture = figure()
    ref = armor.ROOT + "manekin_figura"
    g.save(picture, "textures", *(ref + ".png").split("/"))
    g.write_json(armor.model("", piece, quads, "mchosting:" + ref), "models", *(ref + ".json").split("/"), compact=True)
    shown("manekin", "figura", piece)
    worn = {}
    for name in armor.SETS:
        chest = [k for (n, k) in baked if n == name and (k in ("front", "back", "arm_r", "arm_l") or k in CLOTH)]
        worn[name] = {"head": ["head"], "chest": chest, "legs": ["legs"], "feet": ["feet"]}
        for place in sum(worn[name].values(), []):
            shown(name, place, baked[name, place][0])

    def picked(side):
        def part(i, key):
            return armor.looks(i, [(n, armor.composite(*(armor.plain(folder + n + "_" + p + "_" + side) for p in worn[n][key])))
                                   for n in armor.SETS])
        return armor.composite(armor.plain(folder + "manekin_figura_" + side), *(part(i, k) for i, k in enumerate(("head", "chest", "legs", "feet"))))
    g.write_json({"model": armor.looks(4, [("tyl", picked("tyl"))], picked("przod")), "oversized_in_gui": True},
                 "items", "legendy", "zbroja", "manekin.json", compact=True)
    stands(g, worn, baked, piece)


def stands(g, worn, baked, figure_piece):
    """The same dummy as a thing of the square, next to the armourer: legendy/zbrojmistrz/stojak_<set>, in every set as a
    whole. 0,0,0 is the ground it stands on and one pixel is one unit (Armourer.java makes it larger)."""
    folder = legendy_armorer.FOLDER + "stojak/"

    def placed(ref, name, piece, by):
        middle, size = armor.fit(piece)
        display = {"translation": armor.rounded(middle + by), "scale": armor.rounded([1 / size] * 3, 5)}
        g.write_json({"parent": "mchosting:" + ref, "display": {"fixed": display}}, "models", *(folder + name + ".json").split("/"), compact=True)
        return armor.plain(folder + name)

    dummy_model = placed(armor.ROOT + "manekin_figura", "figura", figure_piece, np.zeros(3))
    for name in armor.SETS:
        parts = [placed(armor.ROOT + name + "_" + place, name + "_" + place, baked[name, place][0], np.array(JOINTS.get(place, (0, 0, 0))))
                 for place in sum(worn[name].values(), [])]
        g.write_json({"model": armor.composite(dummy_model, *parts)},
                     "items", *(legendy_armorer.FOLDER[5:] + "stojak_" + name + ".json").split("/"), compact=True)


def posed(baked, worn, side="przod", size=(54, 72), zoom=4):
    """The figure as the window shows it, for previews: worn is a set for the head, the chest, the legs and the feet."""
    quads = seen(*figure())
    for (name, place), piece in baked.items():
        key = place if place in ("head", "legs", "feet") else "chest" if place in ("front", "back", "arm_r", "arm_l") or place in CLOTH else None
        if key and worn[("head", "chest", "legs", "feet").index(key)] == name:
            quads += seen(*piece, JOINTS.get(place, (0, 0, 0)))
    turn = view(*VIEWS[side])
    at = turn @ CENTRE * ZOOM * zoom
    return draw(quads, turn, ZOOM * zoom, (size[0] * zoom, size[1] * zoom), (size[0] * zoom / 2 - at[0], size[1] * zoom / 2 + at[1]))


# ---- the icons -------------------------------------------------------------------------------------


# In the game trousers and boots are only wrapped around the legs. Their icons get a belt and toes, or nobody would know them.
BELTS = {"goblin": ("leather", "brass"), "skeld": ("silver", "core"), "zarodnik": ("bark", "cap_r"), "kragor": ("steel_d", "ember"),
         "veyra": ("silk_y", "star"), "nox": ("night", "curse")}
TOES = {"goblin": "scrap", "skeld": "frost", "zarodnik": "bark_l", "kragor": "steel", "veyra": "silk_n", "nox": "silver"}


def icons(name, baked):
    """The four parts of a set."""
    def of(*places):
        return sum((seen(*baked[name, p], JOINTS.get(p, (0, 0, 0))) for p in places if (name, p) in baked), [])

    def made(piece):
        return seen(piece, *kit.bake(piece))
    top, low = armor.layers(name)
    belt, toes = kit.Piece(), kit.Piece()
    band, buckle = BELTS[name]
    belt.box(band, (0, 11.2, 0), (12.6, 3.6, 5.8)).box(buckle, (0, 11.2, -3), (2.8, 2.4, .8))
    toes.box(TOES[name], (3.7, 1.1, -4), (4.6, 3.4, 3.4), pair=True).box("black", (3.7, 4.4, 0), (4.6, 1, 4.6), pair=True)
    turned = view(14, 207)
    return {"head": framed(of("head"), turned), "chest": framed(of("front", "back", "arm_r", "arm_l", "heart"), view(12, 200)),
            "legs": framed(seen(*legs(low, .5, 1.9)) + made(belt), view(12, 204)),
            "feet": framed(seen(*legs(top, 1., 1.75)) + made(toes), view(26, 216))}


def build(g, baked):
    """baked: (set, place) -> piece, quads, picture of everything legendy_armor.py made; trousers and boots are added."""
    for name in armor.SETS:
        top, low = armor.layers(name)
        for place, picture, grow in (("legs", low, .5), ("feet", top, 1.)):
            baked[name, place] = piece, quads, sheet = legs(picture, grow)
            ref = armor.ROOT + name + "_" + place
            g.save(sheet, "textures", *(ref + ".png").split("/"))
            g.write_json(armor.model(place, piece, quads, "mchosting:" + ref), "models", *(ref + ".json").split("/"), compact=True)
        drawn = icons(name, baked)
        pictures = {part: outlined(image) for part, image in drawn.items()}
        pictures["chest_ciemna"] = outlined(darkened(drawn["chest"]), (10, 12, 24, 255))
        for part, picture in pictures.items():
            ref = armor.ROOT + "ikona/" + name + "_" + part
            g.save(picture, "textures", *(ref + ".png").split("/"))
            g.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": "mchosting:" + ref}},
                         "models", *(ref + ".json").split("/"))
            g.write_json({"model": armor.plain(ref)}, "items", *(ref[5:] + ".json").split("/"))
    dummy(g, baked)
