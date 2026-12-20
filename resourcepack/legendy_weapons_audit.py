"""Audit pictures of the Legends weapons, drawn from the generated item models with their `display` applied.

Reads the model JSON and its texture (so it shows what the client gets, not the drawing) and renders:

    gui    the inventory icon in a slot, large and at the real size of a slot
    third  a blocky player holding the weapon in the right hand, from the side and from the front
    first  the first-person view (16:9, the fixed 70 degree hand field of view)
    fixed  the weapon as item displays and stands show it

The placement follows the client: in third person the item frame hangs on the arm (10 px down the arm and 2 px
in front of it, turned so the item's +y points forward out of the fist and +z up the arm); in first person the
frame sits at (0.56, -0.52, -0.72) blocks from the eye. `display` is translation * rotation(XYZ) * scale around
the centre of the model. Blockbench places items the same way.

    python3 legendy_weapons_audit.py sheets <out dir> [--root <dir with models/ and textures/>] [--tag after]
    python3 legendy_weapons_audit.py compare <before root> <out.png>
"""

import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import legendy_weapons

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "pack", "assets", "mchosting")
FONT = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 13)
SMALL = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 11)
LIGHT = np.array([-0.35, 0.8, 0.5])
LIGHT = LIGHT / np.linalg.norm(LIGHT)
BACK = (24, 22, 40, 255)
ARM_ANGLE = 18.0  # the arm of a player who holds an item hangs 18 degrees forward

# corners of each face as picks of from (0) / to (1): origin (u1, v1), end of u, end of v
FACES = {
    "north": (((1, 1, 0), (0, 1, 0), (1, 0, 0)), (0, 0, -1)),
    "south": (((0, 1, 1), (1, 1, 1), (0, 0, 1)), (0, 0, 1)),
    "west": (((0, 1, 0), (0, 1, 1), (0, 0, 0)), (-1, 0, 0)),
    "east": (((1, 1, 1), (1, 1, 0), (1, 0, 1)), (1, 0, 0)),
    "up": (((0, 1, 0), (1, 1, 0), (0, 1, 1)), (0, 1, 0)),
    "down": (((0, 0, 1), (1, 0, 1), (0, 0, 0)), (0, -1, 0)),
}


def rot(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == "y":
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def default_root():
    return {"models": os.path.join(PACK, "models", "item", "legendy", "bron"),
            "textures": os.path.join(PACK, "textures", "item", "legendy", "bron")}


def snapshot_root(folder):
    return {"models": os.path.join(folder, "models"), "textures": os.path.join(folder, "textures")}


def load(root, key):
    """The model as small flat quads: (origin, u edge, v edge, normal, colour, glowing), model units."""
    with open(os.path.join(root["models"], key + ".json"), encoding="utf-8") as f:
        model = json.load(f)
    image = Image.open(os.path.join(root["textures"], key + ".png")).convert("RGBA")
    if image.height > image.width:
        image = image.crop((0, 0, image.width, image.width))
    tex = np.asarray(image)
    th, tw = tex.shape[:2]
    quads = []
    for e in model["elements"]:
        box = (np.array(e["from"], float), np.array(e["to"], float))
        glow = e.get("light_emission", 0) > 0
        for name, face in e["faces"].items():
            picks, normal = FACES[name]
            o, pu, pv = (np.array([box[p[i]][i] for i in range(3)]) for p in picks)
            u0, v0, u1, v1 = face.get("uv", [0, 0, 16, 16])
            nu = max(1, round(abs(u1 - u0) * tw / 16))
            nv = max(1, round(abs(v1 - v0) * th / 16))
            du, dv = (pu - o) / nu, (pv - o) / nv
            for i in range(nu):
                for j in range(nv):
                    tu = u0 + (u1 - u0) * (i + .5) / nu
                    tv = v0 + (v1 - v0) * (j + .5) / nv
                    texel = tex[min(th - 1, int(tv / 16 * th)), min(tw - 1, int(tu / 16 * tw))]
                    if texel[3] < 128:
                        continue
                    quads.append((o + du * i + dv * j, du, dv, np.array(normal, float), tuple(int(c) for c in texel[:3]), glow))
    return model, quads


def box_quads(lo, hi, color):
    """A plain box as six quads."""
    lo, hi = np.array(lo, float), np.array(hi, float)
    box = (lo, hi)
    out = []
    for picks, normal in FACES.values():
        o, pu, pv = (np.array([box[p[i]][i] for i in range(3)]) for p in picks)
        out.append((o, pu - o, pv - o, np.array(normal, float), color, False))
    return out


def moved(quads, matrix, shift):
    """Quads after p -> matrix @ p + shift."""
    shift = np.array(shift, float)
    return [(matrix @ o + shift, matrix @ du, matrix @ dv, matrix @ n / max(1e-9, np.linalg.norm(matrix @ n)), c, g)
            for o, du, dv, n, c, g in quads]


def split(quads, size=2.0):
    """Cuts big quads into pieces so the affine fill stays right under perspective."""
    out = []
    for o, du, dv, n, c, g in quads:
        a = max(1, math.ceil(np.linalg.norm(du) / size))
        b = max(1, math.ceil(np.linalg.norm(dv) / size))
        for i in range(a):
            for j in range(b):
                out.append((o + du * i / a + dv * j / b, du / a, dv / b, n, c, g))
    return out


def placed(model, quads, slot):
    """The item's quads in the frame of a display slot (model units, the frame's origin at the anchor)."""
    d = model["display"][slot]
    r = d.get("rotation", [0, 0, 0])
    s = d.get("scale", [1, 1, 1])
    m = rot("x", r[0]) @ rot("y", r[1]) @ rot("z", r[2]) @ np.diag(s)
    return moved(quads, m, np.array(d.get("translation", [0, 0, 0]), float) - m @ np.array([8.0, 8.0, 8.0]))


class Canvas:
    def __init__(self, width, height, background=BACK):
        self.w, self.h = width, height
        self.color = np.zeros((height, width, 3), np.uint8)
        self.color[:] = background[:3]
        self.depth = np.full((height, width), -1e18)

    def quad(self, s0, s1, s2, z, rgb):
        """Fills the parallelogram s0, s1, s2 (screen points) with depths z (bigger = nearer)."""
        a, b = s1 - s0, s2 - s0
        det = a[0] * b[1] - a[1] * b[0]
        if abs(det) < 1e-9:
            return
        s3 = s1 + s2 - s0
        xs, ys = (s0[0], s1[0], s2[0], s3[0]), (s0[1], s1[1], s2[1], s3[1])
        x0, x1 = max(0, int(math.floor(min(xs)))), min(self.w, int(math.ceil(max(xs))))
        y0, y1 = max(0, int(math.floor(min(ys)))), min(self.h, int(math.ceil(max(ys))))
        if x1 <= x0 or y1 <= y0:
            return
        gx, gy = np.meshgrid(np.arange(x0, x1) + .5 - s0[0], np.arange(y0, y1) + .5 - s0[1])
        s = (gx * b[1] - gy * b[0]) / det
        t = (gy * a[0] - gx * a[1]) / det
        depth = z[0] + s * (z[1] - z[0]) + t * (z[2] - z[0])
        window = self.depth[y0:y1, x0:x1]
        draw = (s >= -1e-6) & (s <= 1 + 1e-6) & (t >= -1e-6) & (t <= 1 + 1e-6) & (depth > window)
        if draw.any():
            self.color[y0:y1, x0:x1][draw] = rgb
            window[draw] = depth[draw]

    def image(self):
        return Image.fromarray(self.color, "RGB")


def shade(color, normal, glow):
    f = 1.0 if glow else 0.5 + 0.5 * max(0.0, float(normal @ LIGHT))
    return tuple(min(255, int(c * f)) for c in color)


def ortho(quads, width, height, view, centre, unit, oversample=3):
    """Parallel projection: `view` turns the scene, `centre` (scene point) lands in the middle, `unit` px per unit."""
    canvas = Canvas(width * oversample, height * oversample)
    unit *= oversample
    c = view @ np.array(centre, float)

    def screen(p):
        q = view @ p - c
        return np.array([canvas.w / 2 + q[0] * unit, canvas.h / 2 - q[1] * unit]), q[2]

    for o, du, dv, n, color, glow in quads:
        vn = view @ n
        if vn[2] <= 1e-6:
            continue
        (s0, z0), (s1, z1), (s2, z2) = screen(o), screen(o + du), screen(o + dv)
        canvas.quad(s0, s1, s2, (z0, z1, z2), shade(color, vn, glow))
    return canvas.image().resize((width, height), Image.LANCZOS)


def perspective(quads, width, height, fov=70.0, oversample=3):
    """The first-person camera: eye at the origin looking down -z, units are model units (16 per block)."""
    canvas = Canvas(width * oversample, height * oversample, (58, 74, 96, 255))
    half = math.tan(math.radians(fov / 2))
    k = canvas.h / 2 / half

    def screen(p):
        return np.array([canvas.w / 2 + p[0] / -p[2] * k, canvas.h / 2 - p[1] / -p[2] * k]), 1 / p[2]

    for o, du, dv, n, color, glow in split(quads):
        centre = o + (du + dv) / 2
        if n @ centre >= 0 or min(o[2], (o + du)[2], (o + dv)[2], (o + du + dv)[2]) > -1.5:
            continue
        (s0, z0), (s1, z1), (s2, z2) = screen(o), screen(o + du), screen(o + dv)
        # 1/z is negative in front of the eye, so flip it: nearer = bigger
        canvas.quad(s0, s1, s2, (-z0, -z1, -z2), shade(color, n, glow))
    image = canvas.image().resize((width, height), Image.LANCZOS)
    d = ImageDraw.Draw(image)
    cx, cy = width // 2, height // 2
    d.line((cx - 5, cy, cx + 5, cy), fill=(255, 255, 255))
    d.line((cx, cy - 5, cx, cy + 5), fill=(255, 255, 255))
    return image


# --- the four views -------------------------------------------------------------------------------------------
SKIN, SHIRT, PANTS, HAIR = (224, 172, 132), (60, 150, 170), (58, 62, 110), (84, 56, 36)


def player():
    """A blocky player facing -z, feet on y = 0; the right arm (at +x) is added by `third`."""
    quads = []
    quads += box_quads((-4, 0, -2), (-0.05, 12, 2), PANTS) + box_quads((0.05, 0, -2), (4, 12, 2), PANTS)
    quads += box_quads((-4, 12, -2), (4, 24, 2), SHIRT)
    quads += box_quads((-8, 12, -2), (-4, 24, 2), SHIRT) + box_quads((-8, 12, -2.01), (-4, 16, 2.01), SKIN)
    quads += box_quads((-4, 24, -4), (4, 32, 4), SKIN) + box_quads((-4.05, 29, -4.05), (4.05, 32.05, 4.05), HAIR)
    quads += box_quads((-3, 27, -4.1), (-1, 28, -4), (40, 40, 60)) + box_quads((1, 27, -4.1), (3, 28, -4), (40, 40, 60))
    return quads


def third_scene(model, quads, angle=ARM_ANGLE):
    arm = rot("x", angle)
    pivot = np.array([6.0, 22.0, 0.0])
    scene = player()
    scene += moved(box_quads((-2, -10, -2), (2, 2, 2), SHIRT) + box_quads((-2.01, -10.01, -2.01), (2.01, -6, 2.01), SKIN),
                   arm, pivot)
    frame = arm @ rot("x", -90)
    anchor = pivot + arm @ np.array([0.0, -10.0, -2.0])
    scene += moved(placed(model, quads, "thirdperson_righthand"), frame, anchor)
    return scene


def third(model, quads, size=(230, 250), front=False, angle=ARM_ANGLE):
    scene = third_scene(model, quads, angle)
    view = rot("x", 12) @ rot("y", -128) if front else rot("x", 4) @ rot("y", -90)
    return ortho(scene, size[0], size[1], view, (5, 22, -8), size[1] / 70)


def first(model, quads, size=(320, 180)):
    scene = moved(placed(model, quads, "firstperson_righthand"), np.eye(3), (0.56 * 16, -0.52 * 16, -0.72 * 16))
    return perspective(scene, size[0], size[1])


def gui(model, quads, size=160):
    """The icon in a slot: the slot is 16 units wide, drawn with a little air around it."""
    scene = placed(model, quads, "gui")
    picture = ortho(scene, size, size, np.eye(3), (0, 0, 0), size / 18).convert("RGBA")
    slot = Image.new("RGBA", (size, size), (54, 50, 70, 255))
    d = ImageDraw.Draw(slot)
    edge = size / 18
    d.rectangle((edge, edge, size - edge - 1, size - edge - 1), fill=(38, 35, 52, 255), outline=(96, 90, 120, 255))
    mask = Image.eval(ortho_mask(scene, size, size / 18), lambda v: v)
    slot.paste(picture, (0, 0), mask)
    return slot


def ortho_mask(scene, size, unit, oversample=3):
    canvas = Canvas(size * oversample, size * oversample, (0, 0, 0, 255))
    for o, du, dv, n, color, glow in scene:
        if n[2] <= 1e-6:
            continue
        pts = [np.array([canvas.w / 2 + p[0] * unit * oversample, canvas.h / 2 - p[1] * unit * oversample])
               for p in (o, o + du, o + dv)]
        canvas.quad(pts[0], pts[1], pts[2], (o[2], (o + du)[2], (o + dv)[2]), (255, 255, 255))
    return canvas.image().convert("L").resize((size, size), Image.LANCZOS)


def gui_real(model, quads, px=48, zoom=3):
    """The icon at the size a player sees it (a slot is 16 GUI pixels, here at GUI scale 3), enlarged without blur."""
    return gui(model, quads, px * 18 // 16).resize((px * 18 // 16 * zoom,) * 2, Image.NEAREST)


def fixed(model, quads, size=200):
    scene = placed(model, quads, "fixed")
    return ortho(scene, size, size, rot("x", 10) @ rot("y", 25), (0, 0, 0), size / 30)


# --- sheets ---------------------------------------------------------------------------------------------------
def label(d, x, y, text, font=FONT, fill=(240, 235, 255)):
    d.text((x, y), text, anchor="mm", fill=fill, font=font)


def title(key):
    _, name, kind = legendy_weapons.WEAPONS[key]
    return f"{key.upper()} - {name}"


def sheet(cells, cell, cols, path, head=None):
    """`cells` is a list of (picture, caption); pictures are pasted centred into `cell`-sized boxes."""
    rows = (len(cells) + cols - 1) // cols
    top = 34 if head else 0
    out = Image.new("RGBA", (cols * cell[0], top + rows * (cell[1] + 24)), BACK)
    d = ImageDraw.Draw(out)
    if head:
        label(d, out.width / 2, 17, head)
    for i, (picture, caption) in enumerate(cells):
        x, y = i % cols * cell[0], top + i // cols * (cell[1] + 24)
        out.paste(picture.convert("RGBA"), (x + (cell[0] - picture.width) // 2, y + (cell[1] - picture.height) // 2))
        label(d, x + cell[0] / 2, y + cell[1] + 12, caption, SMALL)
    out.convert("RGB").save(path)


def hand_sheet(root, path, head):
    cells = []
    for key in legendy_weapons.WEAPONS:
        model, quads = load(root, key)
        strip = Image.new("RGB", (230 + 190 + 320, 250), BACK[:3])
        strip.paste(third(model, quads), (0, 0))
        strip.paste(third(model, quads, (190, 250), front=True), (230, 0))
        strip.paste(first(model, quads), (420, 35))
        cells.append((strip, title(key) + "   (z boku, z przodu, widok z oczu gracza)"))
    sheet(cells, (750, 256), 2, path, head)


def gui_sheet(root, path, head):
    cells = []
    for key in legendy_weapons.WEAPONS:
        model, quads = load(root, key)
        strip = Image.new("RGB", (160 + 162, 162), BACK[:3])
        strip.paste(gui(model, quads).convert("RGB"), (0, 1))
        strip.paste(gui_real(model, quads).convert("RGB"), (160, 0))
        cells.append((strip, title(key)))
    sheet(cells, (332, 168), 5, path, head)


def compare(before, after, path):
    """Before and after, side by side: the 3D look of the model and the icon."""
    cells = []
    for key in legendy_weapons.WEAPONS:
        strip = Image.new("RGB", (2 * 250 + 20, 250), BACK[:3])
        for i, root in enumerate((before, after)):
            model, quads = load(root, key)
            look = ortho(quads, 250, 250, rot("z", -38) @ rot("x", 12) @ rot("y", 32), centre_of(quads), 250 / 52)
            strip.paste(look, (i * 270, 0))
        d = ImageDraw.Draw(strip)
        d.line((259, 20, 259, 230), fill=(96, 90, 120))
        cells.append((strip, title(key) + "   (po lewej: było, po prawej: jest)"))
    sheet(cells, (540, 256), 4, path, "Bronie Legend: przed i po audycie")


def centre_of(quads):
    pts = np.array([q[0] for q in quads])
    return (pts.min(axis=0) + pts.max(axis=0)) / 2


def fixed_sheet(root, path, head):
    cells = []
    for key in legendy_weapons.WEAPONS:
        model, quads = load(root, key)
        cells.append((fixed(model, quads), title(key)))
    sheet(cells, (204, 204), 10, path, head)


if __name__ == "__main__":
    args = sys.argv[1:]
    root = default_root()
    tag = ""
    if "--root" in args:
        i = args.index("--root")
        root = snapshot_root(args[i + 1])
        del args[i:i + 2]
    if "--tag" in args:
        i = args.index("--tag")
        tag = "-" + args[i + 1]
        del args[i:i + 2]
    if args[0] == "sheets":
        os.makedirs(args[1], exist_ok=True)
        hand_sheet(root, os.path.join(args[1], f"bronie-w-rece{tag}.png"), "Bronie Legend w ręce")
        gui_sheet(root, os.path.join(args[1], f"bronie-ikony{tag}.png"), "Bronie Legend: ikony w oknach (duża i w prawdziwej wielkości)")
        fixed_sheet(root, os.path.join(args[1], f"bronie-stojak{tag}.png"), "Bronie Legend na stojaku")
    elif args[0] == "compare":
        compare(snapshot_root(args[1]), root, args[2])
