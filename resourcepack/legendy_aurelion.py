"""Aurelion, the guardian dragon of the Colosseum: a long serpentine eastern dragon (Legends 2026-12 rebuild).

The plugin (Aurelion.java, AurelionFlight.java) shows the dragon as ~34 separate item displays: head, jaw, eyes,
whiskers, mane, neck, chest, body and tail segments, four tucked legs and a tail tuft. Every segment follows the
head along the flight path, so the body bends in turns.

Design coordinates of every part: the part's pivot is at the origin, +z is the front (the way the dragon flies),
+y is up and +x is the dragon's left side (ItemDisplay turns models by 180 degrees). One unit is 1/16 block at
display scale 1; the plugin scales the parts (head 2.6, chest 2.4, tail down to ~0.8). Item model elements must
stay inside -16..32, so every coordinate here stays inside -24..24.

Pivots the plugin relies on (keep in step with AurelionFlight.java):
  head, jaw, eyes, lids, mane, whiskers: the neck joint of the head; the jaw opens around HINGE;
  whiskers hang from WHISKER, the mane from MANE (both mirrored on x);
  segment, chest, tip: the middle of the spine; legs: the shoulder or hip.
"""
import math
import random

NS = "mchosting:item/legendy/aurelion/"
HINGE = (0, -3.5, 3)
WHISKER = (5.6, -0.5, 21)
MANE = (6.5, 3, -1)

# ---------------------------------------------------------------------------------------------- the voxel kit


class Kit:
    """Boxes of one item model, each with a texture of its own; the guardians use it too.

    Faces show a part of the texture as big as the face (one texel per unit, cut from a seeded spot), so small
    boxes are not a squeezed copy of the whole picture. Boxes may turn by 22.5 or 45 degrees around one axis.
    """

    LIMIT = 24  # design coordinates stay within -24..24, model coordinates within -16..32

    def __init__(self, ns, seed=1, centre=(0, 0, 0)):
        self.ns = ns
        self.elements = []
        self.rng = random.Random(seed)
        self.centre = centre

    def box(self, tex, a, b, rot=None, light=0, uv=None, shade=True):
        """A box between the corners a and b; rot = (axis, angle) around the box middle or (axis, angle, origin)."""
        lo = [min(a[i], b[i]) for i in range(3)]
        hi = [max(a[i], b[i]) for i in range(3)]
        size = [hi[i] - lo[i] for i in range(3)]
        faces = {}
        for face, (w, h) in (("north", (size[0], size[1])), ("south", (size[0], size[1])),
                             ("east", (size[2], size[1])), ("west", (size[2], size[1])),
                             ("up", (size[0], size[2])), ("down", (size[0], size[2]))):
            if uv == "full":
                box_uv = [0, 0, 16, 16]
            else:
                w, h = min(16, max(1, w)), min(16, max(1, h))
                u = round(self.rng.uniform(0, 16 - w), 2)
                v = round(self.rng.uniform(0, 16 - h), 2)
                box_uv = [u, v, round(u + w, 2), round(v + h, 2)]
            faces[face] = {"texture": "#" + tex, "uv": box_uv}
        c = self.centre
        e = {"from": [round(lo[i] + 8 + c[i], 3) for i in range(3)],
             "to": [round(hi[i] + 8 + c[i], 3) for i in range(3)], "faces": faces}
        for i in range(3):
            assert -16 <= e["from"][i] and e["to"][i] <= 32, (self.ns, tex, e["from"], e["to"])
        if rot and rot[1]:
            axis, angle = rot[0], rot[1]
            assert angle in (-45, -22.5, 22.5, 45), angle
            o = rot[2] if len(rot) > 2 else [(lo[i] + hi[i]) / 2 for i in range(3)]
            e["rotation"] = {"origin": [round(o[i] + 8 + c[i], 3) for i in range(3)], "axis": axis, "angle": angle}
        if light:
            e["light_emission"] = light
        if not shade:
            e["shade"] = False
        self.elements.append(e)
        return e

    def pair(self, tex, a, b, rot=None, light=0, uv=None, shade=True):
        """The box and its mirror image across x = 0."""
        self.box(tex, a, b, rot, light, uv, shade)
        ma, mb = (-a[0], a[1], a[2]), (-b[0], b[1], b[2])
        mrot = None
        if rot and rot[1]:
            axis, angle = rot[0], rot[1]
            if len(rot) > 2:
                o = rot[2]
                o = (-o[0], o[1], o[2])
            else:
                o = None
            angle = angle if axis == "x" else -angle
            mrot = (axis, angle, o) if o else (axis, angle)
        self.box(tex, ma, mb, mrot, light, uv, shade)

    def cbox(self, tex, centre, size, **kw):
        """A box given by its middle and size."""
        a = tuple(centre[i] - size[i] / 2 for i in range(3))
        b = tuple(centre[i] + size[i] / 2 for i in range(3))
        return self.box(tex, a, b, **kw)

    def strand(self, tex, points, thick, rot_axis=None, pair=False):
        """Small cubes along a polyline: whiskers, hair, tendrils. thick may be a list that tapers."""
        total = sum(math.dist(points[i], points[i + 1]) for i in range(len(points) - 1))
        step = .7
        done = 0.0
        for i in range(len(points) - 1):
            p, q = points[i], points[i + 1]
            length = math.dist(p, q)
            n = max(1, int(length / step))
            for j in range(n):
                t = j / n
                at = [p[k] + (q[k] - p[k]) * t for k in range(3)]
                f = (done + length * t) / total
                th = thick[0] + (thick[1] - thick[0]) * f if isinstance(thick, (list, tuple)) else thick
                pick = tex[min(len(tex) - 1, int(f * len(tex)))] if isinstance(tex, (list, tuple)) else tex
                (self.pair if pair else self.box)(pick, tuple(v - th / 2 for v in at), tuple(v + th / 2 for v in at))
            done += length
        last = points[-1]
        th = thick[1] if isinstance(thick, (list, tuple)) else thick
        pick = tex[-1] if isinstance(tex, (list, tuple)) else tex
        (self.pair if pair else self.box)(pick, tuple(v - th / 2 for v in last), tuple(v + th / 2 for v in last))

    def model(self):
        used = sorted({f["texture"][1:] for e in self.elements for f in e["faces"].values()})
        return {"textures": {t: self.ns + t for t in used}, "elements": self.elements}


def write(g, folder, name, model):
    """Writes the model and its item definition: mchosting:legendy/<folder>/<name>."""
    g.write_json(model, "models", "item", "legendy", folder, name + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + folder + "/" + name}},
                 "items", "legendy", folder, name + ".json")


# ---------------------------------------------------------------------------------------------- textures

def _rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def _mix(a, b, t):
    return tuple(max(0, min(255, round(a[i] + (b[i] - a[i]) * t))) for i in range(3))


def _scales(base, dark, light, seed, size=16):
    """Overlapping round scales in rows: a dark rim at the bottom of each scale and a light top."""
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    b, d, l = _rgb(base), _rgb(dark), _rgb(light)
    for y in range(size):
        for x in range(size):
            row = y // 4
            sx = (x + (2 if row % 2 else 0)) % 4
            sy = y % 4
            # distance from the scale's middle, scales are 4x4 cells
            dx, dy = sx - 1.5, sy - 1.0
            r = math.hypot(dx, dy * 1.1)
            c = b
            if sy == 3 or r > 2.0:
                c = _mix(b, d, .55)
            elif sy == 0 and 1 <= sx <= 2:
                c = _mix(b, l, .55)
            elif r < .9:
                c = _mix(b, l, .22)
            c = _mix(c, (0, 0, 0), rng.uniform(-.06, .06)) if rng.random() < .5 else _mix(c, (255, 255, 255), rng.uniform(0, .05))
            img.putpixel((x, y), c + (255,))
    return img


def _plates(base, line, seed, size=16):
    """Belly plates: horizontal bands with a dark seam and a lit edge."""
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    b, l = _rgb(base), _rgb(line)
    for y in range(size):
        for x in range(size):
            sy = y % 4
            c = _mix(b, l, .7) if sy == 3 else _mix(b, (255, 255, 255), .25) if sy == 0 else b
            c = _mix(c, (0, 0, 0), rng.uniform(0, .05))
            img.putpixel((x, y), c + (255,))
    return img


def _metal(base, dark, light, seed, size=16):
    """Polished gold: bevelled edges, a soft highlight and a little grain."""
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    b, d, l = _rgb(base), _rgb(dark), _rgb(light)
    for y in range(size):
        for x in range(size):
            c = b
            if x == 0 or y == 0:
                c = _mix(b, l, .5)
            elif x == size - 1 or y == size - 1:
                c = _mix(b, d, .6)
            elif (x + y) % 7 == 0:
                c = _mix(b, l, .25)
            c = _mix(c, d, rng.uniform(0, .12))
            img.putpixel((x, y), c + (255,))
    return img


def _meander(bg, fg, dark, size=16):
    """The gold Greek key on emerald, like the panels on the dragon's flanks."""
    from PIL import Image
    img = Image.new("RGBA", (size, size), _rgb(bg) + (255,))
    pat = [
        "################",
        "#..............#",
        "#.############.#",
        "#.#..........#.#",
        "#.#.########.#.#",
        "#.#.#......#.#.#",
        "#.#.#.####.#.#.#",
        "#.#.#.#..#.#.#.#",
        "#.#.#.##.#.#.#.#",
        "#.#.#....#.#.#.#",
        "#.#.######.#.#.#",
        "#.#........#.#.#",
        "#.##########.#.#",
        "#............#.#",
        "##############.#",
        "################",
    ]
    f, d = _rgb(fg), _rgb(dark)
    for y, row in enumerate(pat):
        for x, ch in enumerate(row):
            if ch == "#":
                img.putpixel((x, y), (f if (x + y) % 5 else _mix(f, (255, 255, 255), .3)) + (255,))
            elif (x + y) % 3 == 0:
                img.putpixel((x, y), _mix(_rgb(bg), d, .3) + (255,))
    return img


def _strands(top, bottom, seed, size=16, alpha=255):
    """Hair: vertical strands fading from top to bottom colour."""
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    t, b = _rgb(top), _rgb(bottom)
    for x in range(size):
        shift = rng.uniform(-.15, .15)
        light = .9 + .2 * ((x * 5) % 3) / 2
        for y in range(size):
            c = _mix(t, b, min(1, max(0, y / (size - 1) + shift)))
            c = tuple(min(255, int(v * light)) for v in c)
            img.putpixel((x, y), c + (alpha,))
    return img


def _flat(colour, seed, spread=.06, size=16, alpha=255, edge=None):
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    c0 = _rgb(colour)
    for y in range(size):
        for x in range(size):
            c = _mix(c0, (0, 0, 0) if rng.random() < .5 else (255, 255, 255), rng.uniform(0, spread))
            if edge and (x in (0, size - 1) or y in (0, size - 1)):
                c = _mix(c, _rgb(edge), .5)
            img.putpixel((x, y), c + (alpha,))
    return img


def _eye(size=16):
    """A glowing turquoise eye with a bright slit pupil."""
    from PIL import Image
    img = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            r = math.hypot(x - 7.5, y - 7.5) / 8
            c = _mix(_rgb("e8fffb"), _rgb("20d6c7"), min(1, r * 1.4))
            if abs(x - 7.5) < 1.1 and 2 < y < 13:
                c = _rgb("0b3d3a")
            img.putpixel((x, y), c + (255,))
    return img


TEXTURES = {
    "scale": lambda: _scales("1f8f5f", "0d4f37", "4fd69a", 3),
    "scale_dark": lambda: _scales("166f4a", "0a3a29", "2fbf8f", 4),
    "scale_light": lambda: _scales("2aa870", "12603f", "7ff0c0", 5),
    "belly": lambda: _plates("efe0b8", "a8915e", 6),
    "gold": lambda: _metal("f6c453", "a87a22", "fff2b8", 7),
    "gold_dark": lambda: _metal("c9952f", "7a5512", "f6c453", 8),
    "meander": lambda: _meander("17734c", "f6c453", "0b3d2a"),
    "mane": lambda: _strands("fff6dd", "bfe8cf", 9),
    "mane_tip": lambda: _strands("cfeedd", "7fcfaa", 10),
    "eye": _eye,
    "lid": lambda: _scales("1b7d53", "0d4f37", "3fc58a", 11),
    "mouth": lambda: _flat("5a1622", 12, edge="2e0910"),
    "tongue": lambda: _flat("c0485a", 13),
    "tooth": lambda: _flat("fffaf0", 14, spread=.04, edge="d8cfb6"),
    "claw": lambda: _flat("f3ead2", 15, edge="b9ab86"),
    "pearl": lambda: _flat("bff7ff", 16, spread=.03, edge="ffffff"),
}


# ---------------------------------------------------------------------------------------------- body parts

def spikes(k, z_front, z_back, base_y, count, height, width=1.2):
    """Golden dorsal spikes: stepped saw teeth that sweep back like fins."""
    span = (z_front - z_back) / count
    for i in range(count):
        z0 = z_front - i * span - span * .15
        tall = height * (1 if i % 2 == 0 else .72)
        steps = 4
        for s in range(steps):
            f = s / steps
            h0 = base_y - .6 + tall * f
            h1 = base_y + tall * (f + 1 / steps)
            back = span * .55 * f * 1.5
            depth = span * .7 * (1 - f * .72)
            w = width * (1 - f * .35)
            k.box("gold" if s < steps - 1 else "gold_dark" if i % 2 else "gold",
                  (-w / 2, h0, z0 - back - depth), (w / 2, h1, z0 - back))


def segment(name, seed, fat=1.0, spike_h=8.0, flank=True, legs=False):
    """One body ring: rounded emerald body, cream belly plates, gold meander on the flanks, dorsal spikes."""
    k = Kit(NS, seed)
    r = 10 * fat
    z0, z1 = -14, 14
    # Rounded cross-section from three crossing boxes (a voxel circle).
    k.box("scale", (-r, -r * .7, z0), (r, r * .78, z1))
    k.box("scale_dark", (-r * .72, -r, z0 + .2), (r * .72, r, z1 - .2))
    k.box("scale", (-r * .9, -r * .9, z0 + .1), (r * .9, r * .92, z1 - .1))
    # Top ridge of lighter scales where the spikes grow.
    k.box("scale_light", (-r * .38, r * .92, z0 + 1), (r * .38, r * 1.06, z1 - 1))
    # Belly plates: a cream band under the body that reaches up the lower flanks.
    for i in range(3):
        a, b = z0 + 1 + i * 9.2, z0 + 9.4 + i * 9.2
        k.box("belly", (-r * .66, -r * 1.12, a), (r * .66, -r * .82, b))
        k.pair("belly", (r * .62, -r * 1.02, a + .3), (r * .92, -r * .56, b - .3))
        k.pair("belly", (r * .9, -r * .78, a + .5), (r * 1.03, -r * .4, b - .5))
    # Scale rings: slightly raised bands that make each segment read as a separate plate.
    k.box("scale_dark", (-r * 1.04, -r * .38, z1 - 3), (r * 1.04, r * .7, z1 - 1.6))
    k.box("scale_dark", (-r * .7, r * .7, z1 - 3), (r * .7, r * 1.02, z1 - 1.6))
    if flank:
        k.pair("meander", (r * 1.0, -r * .34, -7.5), (r * 1.07, r * .46, 7.5), uv="full")
        k.pair("gold", (r * .99, -r * .42, -8.3), (r * 1.09, -r * .34, 8.3))
        k.pair("gold", (r * .99, r * .46, -8.3), (r * 1.09, r * .54, 8.3))
    else:
        k.pair("gold", (r * .99, -r * .44, -12), (r * 1.06, -r * .36, 12))
    if legs:
        # Shoulder bulge where the leg joins.
        k.pair("scale_light", (r * .7, -r * .9, -3), (r * 1.12, -r * .2, 7))
        k.pair("gold", (r * 1.1, -r * .75, -1), (r * 1.18, -r * .35, 5))
    spikes(k, z1 - 1, z0 + 1, r * 1.0, 2, spike_h * fat, width=2.2)
    return name, k.model()


def head(name="head", blink=False):
    """The head: long snout, golden antlers, brow ridges, cheek spirals, fangs; pivot at the neck joint."""
    k = Kit(NS, 21)
    # cranium
    k.box("scale", (-8.5, -3.5, -3), (8.5, 7, 9))
    k.box("scale_dark", (-7, -4, -4), (7, 8, 10))
    k.box("scale_light", (-5.5, 7, -2), (5.5, 8.6, 8))
    # upper jaw / snout, tapering to the nose
    k.box("scale", (-6.5, -3.5, 9), (6.5, 4, 16))
    k.box("scale", (-5.6, -3.5, 16), (5.6, 3, 21.5))
    k.box("scale_light", (-4.8, -3.2, 21.5), (4.8, 2.2, 23.6))
    k.box("scale_dark", (-3.6, 2, 9), (3.6, 5.2, 18))
    k.box("scale_light", (-2.2, 4.6, 10), (2.2, 6, 16))
    # nose ornament: golden square spiral on the tip and nostrils
    k.box("gold", (-2.8, 1.2, 22.2), (2.8, 4.2, 24))
    k.box("gold_dark", (-1.6, 2, 23.6), (1.6, 3.4, 24))
    k.pair("mouth", (2.2, .4, 23.5), (3.4, 1.5, 23.8))
    # mouth inside and upper fangs
    k.box("mouth", (-5.4, -4.2, 9), (5.4, -3.4, 21.5))
    for i, z in enumerate((11, 14, 17, 20)):
        long = 1.9 if i == 3 else 1.1
        k.pair("tooth", (4.2, -3.6 - long, z), (5.1, -3.4, z + .9))
    k.pair("tooth", (2, -5, 21.5), (3, -3.4, 22.6))
    # brow ridges over the eyes, sweeping back
    k.pair("scale_light", (5, 5.4, 6.5), (9.8, 7.6, 13))
    k.pair("gold", (6.4, 7.2, 4), (9.6, 8.2, 12))
    k.pair("gold", (7, 7.8, 0), (9.2, 8.8, 5))
    # eye sockets (the glowing eyes are a model of their own)
    k.pair("mouth", (8.3, 2.6, 8.3), (8.9, 5.8, 12.4))
    # cheeks: golden spiral discs behind the eyes
    k.pair("scale_light", (8, -3, 0), (10, 3, 7))
    k.pair("gold", (9.9, -2.2, .8), (10.6, 2.4, 5.6))
    k.pair("gold_dark", (10.5, -1.2, 1.8), (11.1, 1.4, 4.6))
    k.pair("scale", (10.4, -.4, 2.6), (11.2, .6, 3.8))
    # cheek fins: golden scalloped plates sweeping back
    for i in range(3):
        k.pair("gold", (8.6 + i * .6, -4 + i * 1.4, -3 - i * 3), (9.6 + i * .6, 2.6 - i * .6, 1 - i * 3))
    # golden crest on the forehead
    for i in range(4):
        k.box("gold", (-.8, 8.4, 6 - i * 3), (.8, 10.2 + (i % 2) * .8 - i * .2, 8 - i * 3))
    # antlers: two golden branching horns sweeping up and back
    horn = [(3.6, 8, 2), (4.4, 12, 0), (5.4, 15.5, -3), (6.6, 18, -7), (7.6, 20, -11.5), (8, 21.2, -15)]
    for i in range(len(horn) - 1):
        p, q = horn[i], horn[i + 1]
        th = 3.2 - i * .45
        steps = 4
        for s in range(steps):
            t = s / steps
            at = [p[j] + (q[j] - p[j]) * t for j in range(3)]
            k.pair("gold" if (i + s) % 3 else "gold_dark", (at[0] - th / 2, at[1] - th / 2, at[2] - th / 2),
                   (at[0] + th / 2, at[1] + th / 2, at[2] + th / 2))
    # tines: an upward branch and a forward one, ending in a hook (the stepped look of the concept)
    for base, tip in (((5.4, 15.5, -3), (6.2, 21, -1.5)), ((6.6, 18, -7), (8.6, 22.3, -6.5)),
                      ((7.6, 20, -11.5), (7.8, 22.6, -13.5))):
        n = 6
        for s in range(n + 1):
            t = s / n
            at = [base[j] + (tip[j] - base[j]) * t for j in range(3)]
            th = 1.9 - t * .8
            k.pair("gold", (at[0] - th / 2, at[1] - th / 2, at[2] - th / 2),
                   (at[0] + th / 2, at[1] + th / 2, at[2] + th / 2))
    k.pair("gold_dark", (7.4, 22, -6.8), (9.6, 23.4, -5))
    k.pair("gold_dark", (5.4, 21, -2), (7.2, 22, -.2))
    # ear frills
    k.pair("mane", (8, 4, -4), (9.6, 8, 0), rot=("y", 22.5))
    k.pair("mane_tip", (8.6, 6, -7), (10, 9, -3), rot=("y", 22.5))
    # the neck collar where the head meets the body
    k.box("scale_dark", (-7.5, -5, -6), (7.5, 6.5, -2.5))
    k.box("belly", (-5, -5.6, -5.6), (5, -3.6, 8))
    return name, k.model()


def jaw():
    """Lower jaw with fangs, tongue and a cream beard; drawn in head coordinates, opens around HINGE."""
    k = Kit(NS, 22)
    k.box("scale", (-5.4, -7.2, 3), (5.4, -3.5, 12))
    k.box("scale", (-4.6, -6.6, 12), (4.6, -3.5, 21.4))
    k.box("scale_light", (-3.6, -6, 21.4), (3.6, -3.5, 22.6))
    k.box("belly", (-4, -7.8, 4), (4, -6.4, 20))
    k.box("mouth", (-4, -3.9, 4), (4, -3.4, 21))
    k.box("tongue", (-1.6, -3.7, 8), (1.6, -3.2, 20))
    k.box("tongue", (-1.2, -3.6, 20), (-.2, -3.3, 22.4))
    k.box("tongue", (.2, -3.6, 20), (1.2, -3.3, 22.4))
    for i, z in enumerate((12.5, 15.5, 18.5)):
        k.pair("tooth", (3.4, -3.6, z), (4.3, -2.2 + (.7 if i == 2 else 0), z + .9))
    k.pair("tooth", (1.6, -3.6, 21), (2.6, -1.8, 22))
    # beard: thin cream strands hanging under the chin and streaming back
    for i in range(6):
        x = -2.5 + i
        z = 17 - (i % 3) * 1.5
        length = 5 + (i * 7) % 4
        k.strand(["mane", "mane", "mane_tip"], [(x, -7.6, z), (x * 1.1, -9 - length * .5, z - 3), (x * 1.2, -9.5 - length, z - 7)],
                 (1.4, .8))
    k.pair("gold", (5.2, -6.4, 4), (5.8, -4.2, 9))
    return "jaw", k.model()


def eyes(state="eyes"):
    """The two glowing eyes, the white-hot flare of their pulse, or the lids that close when the dragon blinks."""
    k = Kit(NS, 23)
    if state == "lids":
        k.pair("lid", (8.2, 2.4, 8), (9.3, 6, 12.8))
        k.pair("gold", (8.4, 5.6, 7.8), (9.5, 6.4, 13))
        return "lids", k.model()
    hot = state == "eyes_hot"
    k.pair("eye", (8.4, 2.9, 8.6), (9.15, 5.5, 12.1), light=15, uv="full")
    k.pair("pearl", (8.6, 4.2, 11.4), (9.25 + (.3 if hot else 0), 5.1, 12.2), light=15)
    if hot:
        k.pair("pearl", (8.9, 3.2, 9), (9.45, 5.2, 11.8), light=15)
        k.pair("eye", (9.2, 2.6, 8.3), (9.6, 5.8, 12.4), light=15, uv="full")
    return state, k.model()


def whisker(side):
    """A long golden whisker that hangs from the snout, curls down and back and ends in a spiral."""
    k = Kit(NS, 24 + side)
    s = 1 if side == 0 else -1
    pts = [(0, 0, 0), (3, -.5, -2), (6, -1.5, -7), (8, -3, -12), (9, -5, -17), (9.5, -7, -21),
           (8.6, -9.5, -23), (7, -10.5, -22), (6.8, -9.4, -20.6), (7.8, -8.8, -21.2)]
    pts = [(s * p[0], p[1], p[2]) for p in pts]
    k.strand(["gold", "gold", "gold_dark"], pts, (1.5, .9))
    return "whisker_" + ("l" if side == 0 else "r"), k.model()


def mane(side):
    """The mane: cream and mint fronds fanning back from the cheek along the neck."""
    k = Kit(NS, 30 + side)
    s = 1 if side == 0 else -1
    fronds = [
        ((0, 5, 0), (2, 10, -7), (3, 13, -16)),
        ((0, 3, 0), (4, 6, -8), (6, 8, -17)),
        ((0, 1, 0), (5, 2, -7), (8, 1, -16)),
        ((0, -1, 0), (4, -3, -8), (6, -6, -16)),
        ((0, -3, 0), (3, -7, -7), (4, -10, -14)),
        ((-2, 7, 1), (0, 12, -6), (0, 16, -13)),
    ]
    for i, (a, b, c) in enumerate(fronds):
        pts = [(s * a[0], a[1], a[2]), (s * b[0], b[1], b[2]), (s * c[0], c[1], c[2])]
        # thick base thinning to a point: a stepped frond
        total = 12
        for j in range(total + 1):
            t = j / total
            if t < .5:
                p = [pts[0][m] + (pts[1][m] - pts[0][m]) * t * 2 for m in range(3)]
            else:
                p = [pts[1][m] + (pts[2][m] - pts[1][m]) * (t - .5) * 2 for m in range(3)]
            w = 4.4 * (1 - t) ** .7 + .7
            h = 3.0 * (1 - t) ** .7 + .6
            tex = "mane" if t < .6 else "mane_tip"
            k.box(tex, (p[0] - w / 2, p[1] - h / 2, p[2] - 1.2), (p[0] + w / 2, p[1] + h / 2, p[2] + 1.2))
    return "mane_" + ("l" if side == 0 else "r"), k.model()


def leg(name, seed, side, hind):
    """A short scaled leg tucked against the belly while flying, with a gold ornament and four ivory claws.

    Pivot at the shoulder/hip; the leg points backwards and the claws curl forwards under the body.
    """
    k = Kit(NS, seed)
    s = 1 if side == 0 else -1
    th = 4.6 if hind else 4.2
    # upper leg: back and down from the hip
    k.box("scale", (s * -th / 2 + s * 0, -th / 2, -9), (s * th / 2, th / 2, 2))
    k.box("scale_light", (s * -th / 2, -th / 2 - 1, -7), (s * th / 2, -th / 2, 0))
    # gold elbow ornament (square spiral like the concept)
    k.box("gold", (s * th / 2, -2, -8.5), (s * (th / 2 + .7), 2, -4.5))
    k.box("gold_dark", (s * (th / 2 + .6), -1, -7.4), (s * (th / 2 + 1), 1, -5.6))
    # lower leg: comes forward again under the body
    k.box("scale", (s * -th * .42, -th / 2 - 6, -10), (s * th * .42, -th / 2 + 1, -5.8))
    k.box("scale_dark", (s * -th * .4, -th / 2 - 6.6, -6.4), (s * th * .4, -th / 2 - 2.6, 3))
    # feathery cream tuft at the elbow (the concept's fur fringe)
    k.box("mane", (s * -th * .3, th / 2 - 2, -13), (s * th * .3, th / 2, -8.6))
    k.box("mane_tip", (s * -th * .25, th / 2 - 1.6, -15), (s * th * .25, th / 2 - .4, -12.6))
    # foot and four curled claws
    k.box("scale_light", (s * -th * .5, -th / 2 - 7.4, 2), (s * th * .5, -th / 2 - 4.4, 6))
    for i in range(4):
        x = (-th * .45 + i * th * .3) * s
        k.box("claw", (x - .5, -th / 2 - 7.6, 6), (x + .5, -th / 2 - 6.2, 7.6))
        k.box("claw", (x - .4, -th / 2 - 8.4, 7), (x + .4, -th / 2 - 7.2, 8))
    return name, k.model()


def tip():
    """Tail end: the last tapering scales and a big tuft of cream and mint fronds with a gold meander plate."""
    k = Kit(NS, 41)
    # tapering last scales (front at +z joins the last tail segment)
    k.box("scale", (-4, -3.6, 8), (4, 4, 22))
    k.box("scale_dark", (-3, -3, -2), (3, 3, 10))
    k.box("belly", (-2.6, -4.4, 0), (2.6, -3, 20))
    k.pair("meander", (3.9, -2.4, 10), (4.3, 2.4, 20), uv="full")
    spikes(k, 22, 4, 3.6, 3, 4.5, width=.9)
    # the tuft: fronds fanning up, down and to the sides
    fronds = [((0, 2, 4), (0, 10, -8), (2, 17, -22)), ((0, -2, 4), (0, -9, -9), (-1, -14, -23)),
              ((2, 0, 2), (8, 4, -10), (13, 7, -23)), ((-2, 0, 2), (-8, 4, -10), (-13, 7, -23)),
              ((2, 0, 2), (7, -5, -11), (11, -9, -23)), ((-2, 0, 2), (-7, -5, -11), (-11, -9, -23)),
              ((0, 1, 0), (0, 3, -12), (0, 5, -24)), ((1, 3, 3), (4, 12, -6), (7, 20, -17)),
              ((-1, 3, 3), (-4, 12, -6), (-7, 20, -17))]
    for i, (a, b, c) in enumerate(fronds):
        c = (c[0], c[1], max(c[2], -22.6))
        total = 14
        for j in range(total + 1):
            t = j / total
            if t < .5:
                p = [a[m] + (b[m] - a[m]) * t * 2 for m in range(3)]
            else:
                p = [b[m] + (c[m] - b[m]) * (t - .5) * 2 for m in range(3)]
            w = 3.8 * (1 - t) + .7
            tex = "mane" if t < .45 else "mane_tip"
            k.box(tex, (p[0] - w / 2, p[1] - w / 2, p[2] - 1.1), (p[0] + w / 2, p[1] + w / 2, p[2] + 1.1))
    k.box("gold", (-3.2, -3.2, 1), (3.2, 3.2, 3))
    k.box("meander", (-2.6, 3.1, -1), (2.6, 3.4, 5), uv="full")
    return "tip", k.model()


PARTS = (
    lambda: head(),
    jaw,
    lambda: eyes("eyes"),
    lambda: eyes("eyes_hot"),
    lambda: eyes("lids"),
    lambda: whisker(0),
    lambda: whisker(1),
    lambda: mane(0),
    lambda: mane(1),
    lambda: segment("neck", 51, fat=.86, spike_h=8, flank=False),
    lambda: segment("chest", 52, fat=1.0, spike_h=11, legs=True),
    lambda: segment("body_a", 53, fat=1.0, spike_h=12),
    lambda: segment("body_b", 54, fat=1.0, spike_h=10, flank=False),
    lambda: segment("hips", 55, fat=1.0, spike_h=10, legs=True),
    lambda: segment("tail", 56, fat=1.0, spike_h=11),
    tip,
    lambda: leg("leg_front_l", 61, 0, False),
    lambda: leg("leg_front_r", 62, 1, False),
    lambda: leg("leg_hind_l", 63, 0, True),
    lambda: leg("leg_hind_r", 64, 1, True),
)


def build(g):
    for name, make in TEXTURES.items():
        g.save(make(), "textures", "item", "legendy", "aurelion", name + ".png")
    for make in PARTS:
        name, model = make()
        write(g, "aurelion", name, model)
