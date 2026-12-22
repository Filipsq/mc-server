"""Enemies and eggs for Legendy: a different creature for every region and a different egg for every slot.

Enemy ids are region * 10 + role (Pack.NAMES). Every region has a file of its own (TRIBES) that draws its ten
roles. Egg ids are region * 10 + sigil (Atlas.SIGILS):
the region picks the shape and decoration, the sigil picks the pattern on the shell.

Models use the same coordinates as the rest of legendy.py: x and z are centred on the block, y grows
from the feet and the face looks towards +z. All drawings are our own.
"""

import math
import os
import random

import legendy_caverns
import legendy_dunes
import legendy_forge
import legendy_frost
import legendy_gales
import legendy_goblins
import legendy_grove
import legendy_reef
import legendy_rigs
import legendy_ruins
import legendy_spores

# Colours added for these models. Older colours (black, steel, gold, ...) come from legendy.bosses().
COLORS = dict(
    c_leaf="6fbf3c", c_lime="a8d83f", c_brown="6e4426", c_sand="e3c27c", c_cream="f3e7cc",
    c_coral="ff7466", c_pink="f6a1c8", c_magma="ff7a16", c_rock="463b45", c_lilac="b98cff",
    c_storm="566684", c_cloud="eef3ff", c_teal="1f9f8f", c_ember="ffc23a", c_white="fbfbff",
    c_shell="f2d9b0",
)
REGIONS = 10
ROLES = 10


def palette(g):
    from PIL import Image
    rng = random.Random(1812)
    for name, value in COLORS.items():
        tile = Image.new("RGB", (16, 16))
        for x in range(16):
            for y in range(16):
                light = rng.uniform(.94, 1.06) + (.16 if y == 0 else -.16 if y == 15 else 0)
                tile.putpixel((x, y), tuple(min(255, int(v * light)) for v in bytes.fromhex(value)))
        g.save(tile, "textures", "item", "legendy", name + ".png")


def _write(g, key, parts, display=None):
    hues = sorted({p["faces"]["up"]["texture"][1:] for p in parts})
    model = {"textures": {h: "mchosting:item/legendy/" + h for h in hues}, "elements": parts}
    if display:
        model["display"] = display
    g.write_json(model, "models", "item", "legendy", key + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + key}},
                 "items", "legendy", key + ".json")


class Body:
    """Collects boxes in centred coordinates; pair() mirrors a box to the other side.

    part() names the limb the following boxes belong to, so an enemy can also be written as separate models
    that the game moves on their own: body, head, arm and leg. Arms and legs are split by side.
    """

    def __init__(self):
        self.parts = []
        self.limbs = []
        self.pivots = {}
        self.limb = "body"

    def part(self, name, pivot=None):
        """The following boxes belong to this limb; pivot is the joint (right side) it turns around."""
        self.limb = name
        if pivot:
            self.pivots[name] = pivot

    def box(self, x, y, z, w, h, d, color):
        lo = [8 + x, y, 8 + z]
        hi = [8 + x + w, y + h, 8 + z + d]
        if color.startswith("r_"):
            self._lift(lo, hi, color)
        for v in lo + hi:
            assert -16 <= v <= 32, (x, y, z, w, h, d)
        if color.startswith("r_"):
            # Materials shared with the bosses that have a skeleton (legendy_rigs.py).
            faces = legendy_rigs.shaded(color, w, h, d, len(self.parts))
        elif color.startswith("f_"):
            # Pattern textures keep one texel per model unit, so bricks and fur stay the same size on every box.
            def uv(a, b, u0, v0):
                a, b = min(16, max(1, a)), min(16, max(1, b))
                u0, v0 = round(u0 % (16 - a + 1), 2) if a < 16 else 0, round(v0 % (16 - b + 1), 2) if b < 16 else 0
                return [u0, v0, round(u0 + a, 2), round(v0 + b, 2)]
            sizes = {"north": (w, h, x, y), "south": (w, h, x, y), "east": (d, h, z, y), "west": (d, h, z, y),
                     "up": (w, d, x, z), "down": (w, d, x, z)}
            faces = {f: {"texture": "#" + color, "uv": uv(*sizes[f])} for f in sizes}
        else:
            faces = {f: {"texture": "#" + color, "uv": [0, 0, 16, 16]}
                     for f in ("north", "south", "east", "west", "up", "down")}
        self.parts.append({"from": [round(v, 3) for v in lo], "to": [round(v, 3) for v in hi], "faces": faces})
        if color.startswith("r_") and legendy_rigs.MATERIALS[color[2:]][2]:
            self.parts[-1]["light_emission"] = 15
        side = ("_r" if x + w / 2 >= 0 else "_l") if self.limb in ("arm", "leg", "fore", "shin") else ""
        self.limbs.append(self.limb + side)

    def _lift(self, lo, hi, color):
        """Two faces of different colours in one plane flicker, so the later box, the detail, stands out a hair."""
        for other, limb in zip(self.parts, self.limbs):
            if limb.split("_")[0] != self.limb or other["faces"]["up"]["texture"] == "#" + color:
                continue
            a, b = other["from"], other["to"]
            for axis in range(3):
                if any(min(hi[k], b[k]) - max(lo[k], a[k]) <= 0 for k in range(3) if k != axis):
                    continue
                if abs(lo[axis] - a[axis]) < .02:
                    lo[axis] = a[axis] - .03
                if abs(hi[axis] - b[axis]) < .02:
                    hi[axis] = b[axis] + .03

    def pair(self, x, y, z, w, h, d, color):
        self.box(x, y, z, w, h, d, color)
        self.box(-x - w, y, z, w, h, d, color)

    def whole(self):
        """All the boxes as one still model; elbows, where there are any, are bent as if it stood ready."""
        out = []
        for limb, box in zip(self.limbs, self.parts):
            if limb.startswith("fore"):
                x, y, z = self.pivots["fore"]
                box = {**box, "rotation": {"origin": [8, y, 8 + z], "axis": "x", "angle": -45}}
            out.append(box)
        return out

    def split(self):
        """The boxes of every limb that has any."""
        groups = {}
        for limb, box in zip(self.limbs, self.parts):
            groups.setdefault(limb, []).append(box)
        return groups


# ---------------------------------------------------------------- enemies

# The enemies of every region: a creature of its own for every role, with elbows and knees.
TRIBES = (legendy_goblins, legendy_dunes, legendy_frost, legendy_reef, legendy_spores, legendy_forge, legendy_grove,
          legendy_caverns, legendy_gales, legendy_ruins)

LIMBS = ("body", "head", "arm_r", "arm_l", "leg_r", "leg_l", "fore_r", "fore_l", "shin_r", "shin_l")
RIGS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources",
                    "moby", "rigi.txt")


def foes(g):
    """Writes every enemy twice: whole (menus, gallery) and cut into limbs for the animated enemies in the game.

    The region's file draws the enemy; the two that are left out there come from legendy_foes.py, whose FAMILIES also
    name the enemies that are not built like a man. The joints the limbs turn around, the build and the height of every model go
    to the plugin as moby/rigi.txt, in blocks from the middle of the model.
    """
    import legendy_foes
    palette(g)
    legendy_foes.build(g)
    rigs = ["# Generated by resourcepack/legendy_creatures.py - joints of the enemies' limbs.",
            "# model limb x y z   (model = 10 * region + role; blocks from the middle of the model, before scaling)",
            "# model build biped|quadruped|scorpion|floater, model height h (top of the model above the feet)"]
    for index in range(REGIONS * ROLES):
        region, role = divmod(index, ROLES)
        body = Body()
        family = legendy_foes.FAMILIES.get(index)
        if role in TRIBES[region].ROLES:
            TRIBES[region].draw(body, region, role)
        else:
            family.draw(body, region, role)
        build = family.build if family is not None else "floater" if region == 9 else "biped"
        _write(g, "foe" + str(index), body.whole())
        groups = body.split()
        assert set(groups) <= set(LIMBS), sorted(groups)
        for limb, boxes in groups.items():
            _write(g, "foe%d_%s" % (index, limb), boxes)
        for limb in set(LIMBS) - set(groups):
            # A limb this creature no longer has (a fire spirit floats): its old model must not linger in the pack.
            for kind, ext in (("models/item/legendy", ".json"), ("items/legendy", ".json")):
                stale = os.path.join(g.NS, *kind.split("/"), "foe%d_%s%s" % (index, limb, ext))
                if os.path.exists(stale):
                    os.remove(stale)
        rigs.append("%d build %s" % (index, build))
        rigs.append("%d height %.4f" % (index, max(p["to"][1] for p in body.parts) / 16))
        for limb in LIMBS:
            if limb not in groups:
                continue
            x, y, z = body.pivots.get(limb.split("_")[0], (0, 0, 0))
            if limb.endswith("_l"):
                x = -x
            rigs.append("%d %s %.4f %.4f %.4f" % (index, limb, x / 16, (y - 8) / 16, z / 16))
    with open(RIGS, "w", encoding="utf-8") as f:
        f.write("\n".join(rigs) + "\n")


# ---------------------------------------------------------------- eggs

SIGIL_GEMS = ("c_pink", "c_cloud", "sun", "frost", "c_ember", "c_lilac", "c_white", "aqua", "c_coral", "violet")
# shell, accent, second accent, radius, height, pointiness
EGG_REGIONS = (
    ("c_leaf", "c_cream", "moss", 6.1, 14, .16),
    ("c_sand", "bronze", "gold", 5.5, 15, .3),
    ("frost", "ice", "c_white", 6.3, 14, .1),
    ("c_pink", "c_coral", "c_cream", 5.9, 14, .2),
    ("c_cream", "c_shell", "red", 5.7, 12, .05),
    ("c_rock", "c_magma", "c_ember", 6.1, 14, .18),
    ("c_lime", "moss", "c_leaf", 5.7, 14.5, .22),
    ("violet", "c_lilac", "aqua", 6.1, 14, .2),
    ("c_storm", "sun", "c_cloud", 5.9, 14, .18),
    ("night", "violet", "sun", 6.1, 14, .16),
)


def _egg_voxels(radius, height, point, stretch):
    """Filled voxels of an egg standing on y=1, wider at the bottom like a real egg."""
    height = round(height + stretch)
    cells = set()
    for y in range(1, 1 + height):
        u = (y + .5 - 1 - height / 2) / (height / 2)
        r = radius * math.sqrt(max(0, 1 - u * u)) * (1 - point * u) + .15
        for x in range(16):
            for z in range(16):
                if (x + .5 - 8) ** 2 + (z + .5 - 8) ** 2 <= r * r:
                    cells.add((x, y, z))
    return cells, height


def _pattern(sigil, x, y, z, t, angle, shell, accent, second, gem):
    front = z > 8 and abs(x + .5 - 8) < 3.2
    if sigil == 0:  # Rosy: dots
        n = (x * 37 + y * 61 + z * 17) % 13
        return accent if n in (0, 5) else shell
    if sigil == 1:  # Echa: rings
        return accent if abs(t - .38) < .05 or abs(t - .62) < .05 else shell
    if sigil == 2:  # Blasku: spiral
        return accent if (y + round(angle / (2 * math.pi) * 10)) % 5 == 0 else shell
    if sigil == 3:  # Mgły: misty top
        return second if t > .7 else second if t > .55 and (x + z) % 2 else shell
    if sigil == 4:  # Iskier: zigzag band
        zig = abs(((angle / (2 * math.pi) * 16) % 2) - 1) * 2
        return gem if abs(y - (6 + zig)) < .6 else accent if abs(y - (7 + zig)) < 1 else shell
    if sigil == 5:  # Tajemnic: meridians
        k = (angle / (2 * math.pi) * 8) % 1
        return accent if k < .22 and .12 < t < .9 else shell
    if sigil == 6:  # Pełni: moon spots front and back
        for cz in (1, -1):
            if (x + .5 - 8) ** 2 + (y - 7) ** 2 < 6 and (z - 8) * cz > 2:
                return gem
        return shell
    if sigil == 7:  # Run: rune band
        if abs(t - .5) < .09:
            return gem if (round(angle / (2 * math.pi) * 14)) % 2 else second
        return shell
    if sigil == 8:  # Świtu: dawn bottom
        return accent if t < .3 else gem if t < .38 else shell
    # Zaćmienia: half dark, gold seam
    if abs(x + .5 - 8) < .6:
        return "gold"
    return "black" if x < 8 else shell


def _surface_boxes(cells, colors):
    """Greedy merges equally coloured voxels into boxes; inner voxels match any colour."""
    def color_at(c):
        return colors.get(c)

    covered = set()
    boxes = []
    order = sorted(cells, key=lambda c: (c[1], c[2], c[0]))
    for start in order:
        if start in covered or color_at(start) is None:
            continue
        color = color_at(start)

        def fits(c):
            return c in cells and c not in covered and (color_at(c) is None or color_at(c) == color)

        x0, y0, z0 = start
        x1 = x0
        while fits((x1 + 1, y0, z0)):
            x1 += 1
        z1 = z0
        while all(fits((x, y0, z1 + 1)) for x in range(x0, x1 + 1)):
            z1 += 1
        y1 = y0
        while all(fits((x, y1 + 1, z)) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)):
            y1 += 1
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    covered.add((x, y, z))
        boxes.append(((x0, y0, z0), (x1 + 1, y1 + 1, z1 + 1), color))
    return boxes


def _egg_extras(region, sigil, b, top, shell, accent, second, gem, radius):
    """Region decorations in centred coordinates; small offsets keep faces off the shell planes."""
    level = sigil // 3
    if region == 0:  # leaf sprout
        b.box(-.4, top - .2, -.4, .8, 1.8 + level * .4, .8, "moss")
        b.box(-3, top + 1.2 + level * .4, -.6, 2.8, .5, 1.6, "c_leaf")
        b.box(.2, top + 1.6 + level * .4, -.8, 2.6, .5, 1.6, "c_lime")
        if sigil >= 5:
            b.box(-.9, top + 2.2 + level * .4, -.9, 1.8, 1.4, 1.8, "c_pink")
    elif region == 1:  # scarab and gold tip
        b.box(-1.4, 6, radius - .1, 2.8, 2.6, .8, "gold")
        b.box(-.9, 6.4, radius + .6, 1.8, 1.8, .4, "aqua")
        b.pair(1.3, 6.6, radius, 1.4, .5, .5, "gold")
        b.box(-1, top - .3, -1, 2, 1, 2, "gold")
        b.box(-.5, top + .7, -.5, 1, 1 + level * .5, 1, "sun")
    elif region == 2:  # ice spikes
        spikes = ((-4.6, -.8, 4.4), (3.8, 2, 5.4), (.6, -4.6, 3.8), (-2.2, 4, 3.2), (4.6, -3, 3))
        for i, (x, z, h) in enumerate(spikes[:3 + level]):
            y = top - 4.5
            h += 1.5
            b.box(x - .7, y, z - .7, 1.4, h, 1.4, "ice" if i % 2 else "aqua")
            b.box(x - .35, y + h, z - .35, .7, 1.2, .7, "c_white")
        b.box(-2, top - .4, -2, 4, .6, 4, "c_white")
    elif region == 3:  # coral branches and a pearl
        for side in (1, -1):
            def arm(x, y, z, w, h, d):
                b.box(x if side > 0 else -x - w, y, z, w, h, d, "c_coral")
            x = radius - .6
            arm(x, 3, -.6, 2, 1.2, 1.2)
            arm(x + 1, 3, -.6, 1.2, 5 + level, 1.2)
            arm(x + 2, 5, -.5, 1.6, 1, 1)
            arm(x + 2.6, 5, -.5, 1, 3 + level * .5, 1)
            arm(x + .2, 7 + level, -.5, 1, 1.6, 1)
        b.box(-1, top - .3, -1, 2, 1.8, 2, "c_cloud")
        b.box(-.4, top + 1.5, -.4, .8, .5, .8, "c_white")
        for x, z in ((-2.4, 3.4), (2, -3.8)):
            b.box(x, 1.2, z, 1.2, 1.2, 1.2, "c_cloud")
    elif region == 4:  # mushroom cap
        cap = second if sigil % 2 == 0 else "violet"
        w = 12 - (sigil % 3)
        b.box(-w / 2 + .2, top - 2.5, -w / 2 + .2, w - .4, .4, w - .4, "c_pink")
        b.box(-w / 2, top - 2.1, -w / 2, w, 2, w, cap)
        b.box(-w / 2 + 1.5, top - .1, -w / 2 + 1.5, w - 3, 1.4, w - 3, cap)
        b.box(-.9, top + 1.3, -.9, 1.8, .4, 1.8, "c_white")
        for x, z in ((-w / 2 + .6, w / 2 - 2.2), (w / 2 - 2.2, w / 2 - 2), (w / 2 - 2.4, -w / 2 + .8),
                     (-w / 2 + 1, -w / 2 + .6)):
            b.box(x, top - .1, z, 1.5, .3, 1.5, "c_white")
        for x in (-w / 2 + 1.4, 1.2)[:1 + (level > 0)]:
            b.box(x, top - 1.6, w / 2, 1.6, 1.2, .3, "c_white")
            b.box(-x - 1.6, top - 1.6, -w / 2 - .3, 1.6, 1.2, .3, "c_white")
    elif region == 5:  # flames
        for i, (x, h) in enumerate(((-1.6, 2), (0, 3), (1.5, 2.2), (-.6, 1.6))[:2 + level]):
            b.box(x - .7, top - .4, -.7 + (i % 2) * .4, 1.4, h, 1.4, "c_magma")
            b.box(x - .35, top - .4 + h, -.35 + (i % 2) * .4, .7, h * .5, .7, "c_ember")
    elif region == 6:  # bamboo stalks
        for i, angle in enumerate((40, 160, 280, 100)[:2 + (level > 1)]):
            a = math.radians(angle)
            x, z = math.cos(a) * (radius + .4), math.sin(a) * (radius + .4)
            h = 9 + i % 2 * 3 + level
            for s in range(0, int(h), 3):
                b.box(x - .6, 1 + s, z - .6, 1.2, 2.7, 1.2, "c_leaf")
                b.box(x - .7, 1 + s + 2.7, z - .7, 1.4, .3, 1.4, "moss")
            b.box(x + .5, 1 + h - 1, z - .3, 2.2, .4, .8, "c_leaf")
    elif region == 7:  # crystal cluster
        crystals = ((0, 0, 4, "aqua"), (-1.8, .6, 2.6, "c_lilac"), (1.6, -.8, 3, "c_white"),
                    (.6, 1.8, 2.2, "c_lilac"), (-.8, -1.8, 2.4, "aqua"))
        for x, z, h, c in crystals[:2 + level]:
            b.box(x - .6, top - 1, z - .6, 1.2, h, 1.2, c)
        b.box(radius - .4, 4, -.6, 1.4, 2.4, 1.2, "aqua")
        b.box(-radius - 1, 6, -.6, 1.4, 1.8, 1.2, "c_lilac")
    elif region == 8:  # little wings and a cloud
        for side in (1, -1):
            x = radius - .5 if side > 0 else -radius - 2.5
            b.box(x, 7, -1, 3, 1.6, 2, "c_cloud")
            b.box(x + (1 if side > 0 else 0), 8.6, -1, 2, 1.6 + level * .4, 2, "c_cloud")
        b.box(-3.6, .2, -3.6, 7.2, 1.2, 7.2, "c_cloud")
        b.box(-.4, top - .1, -.4, .8, 1.4, .8, "sun")
    else:  # planet ring and a small moon
        r = radius + 1.6
        b.box(-r, 6.2, -r, 2 * r, .4, 2 * r, "gold")
        b.box(-r + 1.2, 6.25, -r + 1.2, 2 * r - 2.4, .4, 2 * r - 2.4, "night")
        b.box(radius + 1, top - 1, -.6, 1.2, 1.2, 1.2, "c_white")
        if level >= 2:
            b.box(-radius - 2.4, top - 3, .6, 1, 1, 1, "sun")
    if sigil >= 7:  # crown for the dearest eggs
        for x, z in ((-1.4, -1.4), (.6, -1.4), (-1.4, .6), (.6, .6)):
            b.box(x, top + (3.6 if region in (0, 2, 4, 5, 7) else 1.2), z, .8, 1.2, .8, "gold")
        y = top + (3.2 if region in (0, 2, 4, 5, 7) else .8)
        b.box(-1.6, y, -1.6, 3.2, .5, 3.2, "gold")
        b.box(-.4, y + .5, -.4, .8, .8, .8, gem)


def eggs(g):
    palette(g)
    for number in range(100):
        region, sigil = divmod(number, 10)
        shell, accent, second, radius, height, point = EGG_REGIONS[region]
        gem = SIGIL_GEMS[sigil]
        cells, tall = _egg_voxels(radius + (sigil % 3 - 1) * .25, height, point, (sigil % 2) * .6)
        colors = {}
        for (x, y, z) in cells:
            exposed = any(n not in cells for n in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z),
                                                     (x, y, z + 1), (x, y, z - 1)))
            if not exposed:
                continue
            t = (y - 1) / max(1, tall - 1)
            angle = math.atan2(z + .5 - 8, x + .5 - 8)
            color = _pattern(sigil, x, y, z, t, angle, shell, accent, second, gem)
            if region == 5 and color == shell and (x * 5 + y * 3 + z * 7) % 9 == 0:
                color = "c_magma"
            if region == 9 and color == shell and (x * 11 + y * 7 + z * 13) % 17 == 0:
                color = "sun"
            colors[(x, y, z)] = color
        b = Body()
        for lo, hi, color in _surface_boxes(cells, colors):
            b.box(lo[0] - 8, lo[1], lo[2] - 8, hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2], color)
        top = 1 + tall
        extras = Body()
        _egg_extras(region, sigil, extras, top, shell, accent, second, gem, radius)
        for part in extras.parts:  # nudge decorations off the shell planes
            part["from"] = [round(v - .01, 3) for v in part["from"]]
            part["to"] = [round(v + .01, 3) for v in part["to"]]
        _write(g, "egg" + str(number), b.parts + extras.parts, {"gui": {"rotation": [15, 30, 0]}})
