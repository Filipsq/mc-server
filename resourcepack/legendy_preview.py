"""Draws the attack effects of Legends weapons outside the game, frame by frame.

There is no Minecraft client where the effects are written, so this script repeats what the plugin
(`VfxStage`) and the game client do with an effect: it reads `walka/efekty.yml` and `walka/bronie.yml`,
poses every layer exactly like the plugin, maps the model faces like the client and paints the result
from a camera behind the player. It is a check of placement, size, direction and timing, not of the
final look (no particles in motion, no lighting).

A weapon sheet shows every attack in its five beats (wind-up, swing, contact, hit, fade), on the same
tick plan the plugin derives from the move (`vfx/Beats.java`), with the weapon's motif and with an enemy
standing in reach, so the hit effect is in the picture.

Weapons with attacks of their own (`_wlasne` in efekty.yml) are left out: their shapes swing, flap and leave
trails in ways only the plugin's own `vfx/Pose.java` knows.

    python3 legendy_preview.py weapon hyora out.png      one sheet: every attack of a weapon
    python3 legendy_preview.py effect tornado out.png    one effect, 8 frames
    python3 legendy_preview.py all folder                a sheet for every weapon
"""

import json
import math
import os
import sys

import numpy as np
import yaml
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(ROOT, "..", "legendy", "src", "main", "resources", "walka")
PACK = os.path.join(ROOT, "pack", "assets", "mchosting")
CELL = (300, 230)
ELEMENTS = {  # colours of combat/Element.java: main, second
    "wind": (0x7DF2D0, 0xEEFAF6), "fire": (0xFF7A1A, 0xFFD24A), "ice": (0x7CCBFF, 0xE8FBFF),
    "storm": (0xFFE64A, 0xB48AF0), "dark": (0x8A4AE0, 0x2A1E4A), "earth": (0xC89A4A, 0x8A8478),
    "shadow": (0xA66AFF, 0x241C3C), "light": (0xFFE680, 0xFFFBE0), "cosmos": (0x8A7AFF, 0xFF8AE0),
    "arcane": (0xC07AFF, 0x6AE8FF), "dragon": (0xFF5A1A, 0x8A2A22), "nature": (0xFF9AC8, 0x7AD06A),
    "water": (0x4AC8F0, 0xC8F8FF), "energy": (0xFFB020, 0xFFF0A0), "rune": (0x6AF0FF, 0x8A5AE0),
    "tech": (0x4AF0FF, 0xAEB8C8), "blood": (0xE81E3A, 0x5A0818), "time": (0x6AFFE0, 0xD8B46A),
    "primal": (0xFFFFFF, 0xFFE24A),
}
RARITY = {"common": 0xFFFFFF, "uncommon": 0x55FF55, "rare": 0x5599FF, "epic": 0xC060FF, "legendary": 0xFFAA00,
          "mythic": 0xFF4040, "secret": 0xFF67C9, "divine": 0xFFF3B0}


# ---------------------------------------------------------------- data (same defaults as Layer.parse / Move.parse)

MOTIFS = {}
OWN = []


def load():
    with open(os.path.join(DATA, "efekty.yml"), encoding="utf-8") as f:
        book = yaml.safe_load(f)
    MOTIFS.update(book.get("_motywy", {}))
    OWN.extend(book.get("_wlasne", []))
    effects = {name: [layer(raw) for raw in layers] for name, layers in book.items() if not name.startswith("_")}
    with open(os.path.join(DATA, "bronie.yml"), encoding="utf-8") as f:
        weapons = yaml.safe_load(f)
    return effects, weapons


def triple(value, fallback):
    out = [fallback] * 3
    if isinstance(value, list):
        for i, v in enumerate(value[:3]):
            out[i] = float(v)
    return out


def layer(raw):
    scale = raw.get("scale")
    if isinstance(scale, list) and len(scale) == 2:
        start, end = [[float(v)] * 3 if not isinstance(v, list) else triple(v, 1) for v in scale]
    elif isinstance(scale, (int, float)):
        start = end = [float(scale)] * 3
    else:
        start = end = [1.0] * 3
    ring = triple(raw.get("ring"), None)
    ring = [ring[0] or 1, ring[1] or 0, ring[1] or 0 if ring[2] is None else ring[2]]
    return dict(
        on=raw.get("beat", "move"), face=raw.get("face") is True, key=raw.get("key") is True, ring_to=ring[2],
        tumble=float(raw.get("tumble", 0)), lod=raw.get("lod", "low"),
        model=raw.get("model"), particle=raw.get("particle"), tint=raw.get("tint", "main"), at=raw.get("at", "origin"),
        pos=triple(raw.get("pos"), 0), rot=triple(raw.get("rot"), 0), start=int(raw.get("start", 0)),
        life=int(raw.get("life", 6)), frm=start, to=end, spin=float(raw.get("spin", 0)),
        travel=float(raw.get("travel", 0)), rise=float(raw.get("rise", 0)), ease=raw.get("ease", "out"),
        fade=int(raw.get("fade", 2)), sized=raw.get("sized") is not False, copies=max(1, int(ring[0])),
        ring=ring[1], count=int(raw.get("count", 8)), spread=float(raw.get("spread", 0.4)))


def ease(kind, t):
    t = min(1, max(0, t))
    if kind == "linear":
        return t
    if kind == "in":
        return t ** 3
    if kind == "back":
        c, u = 1.70158, t - 1
        return 1 + (c + 1) * u ** 3 + c * u * u
    return 1 - (1 - t) ** 3


# ---------------------------------------------------------------- beats (same rules as vfx/Beats.java, Layer.on)

NOMINAL_PREPARE, NOMINAL_FADE, MIN_PREPARE, IMPACT = 6, 8, 2, 2


def beats(m):
    """The tick plan of a move: release, contact, last hit, start and end of the fade."""
    shape = m.get("shape", "arc")
    windup, hits, every = int(m.get("windup", 3)), int(m.get("hits", 1)), int(m.get("every", 3))
    contact = windup + 1
    last = contact + (hits - 1) * every
    fade = last + IMPACT
    return dict(move=windup, contact=contact, last=last, fade=fade,
                end=fade + min(12, max(4, int(m.get("recovery", 5)))), flies=shape == "shot")


def on_hit(m):
    return dict(move=0, contact=0, last=0, fade=IMPACT, end=IMPACT + min(12, max(4, int(m.get("recovery", 5)))), flies=False)


def jround(x):
    """Java's Math.round."""
    return math.floor(x + 0.5)


def planned(layers, plan):
    """Layers on the clock of a real attack; flying layers are left out."""
    out = []
    for l in layers:
        if l["at"] == "path":
            continue
        stretch, limit = 1, 10 ** 9
        if l["on"] == "prepare":
            if plan["move"] < MIN_PREPARE:
                continue
            stretch, limit = plan["move"] / NOMINAL_PREPARE, plan["move"]
        elif l["on"] == "fade":
            stretch = (plan["end"] - plan["fade"]) / NOMINAL_FADE
        begin = {"prepare": 0, "move": plan["move"], "contact": plan["contact"], "fade": plan["fade"]}[l["on"]] + jround(l["start"] * stretch)
        length = max(1, jround(l["life"] * stretch))
        if begin < 0:
            length += begin
            begin = 0
        length = min(length, limit - begin)
        if length < 1:
            continue
        fading = 0 if l["fade"] <= 0 else min(length, max(1, jround(l["fade"] * stretch)))
        out.append(dict(l, start=begin, life=length, fade=fading))
    return out


def fade_step(l, age):
    if l["fade"] <= 0 or age < l["life"] - l["fade"]:
        return 0
    return min(3, 1 + (age - (l["life"] - l["fade"])) * 3 // l["fade"])


# ---------------------------------------------------------------- matrices (same order as VfxStage.pose)

def rot(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    if axis == "x":
        m[1:3, 1:3] = [[c, -s], [s, c]]
    elif axis == "y":
        m[0, 0], m[0, 2], m[2, 0], m[2, 2] = c, s, -s, c
    else:
        m[0:2, 0:2] = [[c, -s], [s, c]]
    return m


def move(x, y, z):
    m = np.eye(4)
    m[:3, 3] = [x, y, z]
    return m


def pose(l, copy, t, size, pitch_up=0, spin=None):
    e = ease(l["ease"], t)
    s = size if l["sized"] else 1
    spin = l["spin"] * e if spin is None else spin
    radius = (l["ring"] + (l["ring_to"] - l["ring"]) * e) * s
    scale = [(l["frm"][i] + (l["to"][i] - l["frm"][i]) * e) * s for i in range(3)]
    if l["face"]:
        m = np.eye(4)
        if l["copies"] > 1:
            m = m @ rot("z", 360 * copy / l["copies"] + spin) @ move(0, radius, 0)
        elif spin:
            m = m @ rot("z", spin)
        m = m @ rot("z", -(l["rot"][2] + l["tumble"] * e))
        if l["rot"][1]:
            m = m @ rot("x", l["rot"][1])
        return m @ np.diag(scale + [1])
    m = rot("x", pitch_up) if pitch_up else np.eye(4)
    m = m @ move(l["pos"][0] * s, l["pos"][1] + l["rise"] * e, -(l["pos"][2] + l["travel"] * e) * s)
    if l["copies"] > 1:
        m = m @ rot("y", -(360 * copy / l["copies"] + spin)) @ move(0, 0, -radius)
    m = m @ rot("y", -l["rot"][0]) @ rot("x", l["rot"][1]) @ rot("z", -l["rot"][2])
    if l["copies"] == 1 and spin:
        m = m @ rot("y", -spin)
    if l["tumble"]:
        m = m @ rot("x", l["tumble"] * e + 47.0 * copy)
    return m @ np.diag(scale + [1])


# ---------------------------------------------------------------- models as the client maps them

# Corner order of each face in the game (FaceInfo): which end of each axis, for the four vertices that get
# the texture corners (u0,v0), (u0,v1), (u1,v1), (u1,v0).
FACES = {
    "down": [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)],
    "up": [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    "north": [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
    "south": [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    "west": [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)],
    "east": [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)],
}
_models, _textures = {}, {}


def model(name):
    """Faces of an effect model: (three corners in blocks around the model centre, texture key, uv)."""
    if name not in _models:
        with open(os.path.join(PACK, "models", "item", "legendy", "fx", name + ".json")) as f:
            data = json.load(f)
        faces = []
        for element in data["elements"]:
            ends = (element["from"], element["to"])
            turn = np.eye(4)
            if "rotation" in element:
                r = element["rotation"]
                o = [(v - 8) / 16 for v in r["origin"]]
                turn = move(*o) @ rot(r["axis"], r["angle"]) @ move(*[-v for v in o])
            for side, spec in element["faces"].items():
                corners = []
                for pick in FACES[side]:
                    p = [(ends[pick[i]][i] - 8) / 16 for i in range(3)] + [1]
                    corners.append(turn @ np.array(p))
                texture = data["textures"][spec["texture"][1:]].split("/")[-1]
                faces.append((corners, texture, spec["uv"]))
        _models[name] = faces
    return _models[name]


CLOCK = [0]  # the tick being drawn: animated textures show the frame the game would show


def texture(name, uv, color, fade):
    """The part of a texture a face shows, tinted; cached."""
    key = (name, tuple(uv), color, fade, CLOCK[0] % 12)
    if key not in _textures:
        base = name[:-2] if name[-2:] in ("_1", "_2", "_3") else name
        path = os.path.join(PACK, "textures", "item", "legendy", "fx", base + ("" if fade == 0 else f"_{fade}") + ".png")
        image = Image.open(path).convert("RGBA")
        if os.path.exists(path + ".mcmeta"):
            with open(path + ".mcmeta") as f:
                ticks = json.load(f)["animation"].get("frametime", 1)
            side = image.size[0]
            shown = CLOCK[0] // ticks % (image.size[1] // side)
            image = image.crop((0, shown * side, side, (shown + 1) * side))
        w, h = image.size
        u0, v0, u1, v1 = [c / 16 for c in uv]
        box = (min(u0, u1) * w, min(v0, v1) * h, max(u0, u1) * w, max(v0, v1) * h)
        left, top = int(math.floor(box[0] + 1e-6)), int(math.floor(box[1] + 1e-6))
        part = image.crop((left, top, max(left + 1, int(math.ceil(box[2] - 1e-6))), max(top + 1, int(math.ceil(box[3] - 1e-6)))))
        if part.size[0] < 2 or part.size[1] < 2:
            part = part.resize((max(2, part.size[0]), max(2, part.size[1])), Image.NEAREST)
        if u0 > u1:
            part = part.transpose(Image.FLIP_LEFT_RIGHT)
        if v0 > v1:
            part = part.transpose(Image.FLIP_TOP_BOTTOM)
        data = np.asarray(part).astype(float)
        for c in range(3):
            data[..., c] *= (color >> (16 - 8 * c) & 255) / 255
        _textures[key] = Image.fromarray(data.astype(np.uint8), "RGBA")
    return _textures[key]


# ---------------------------------------------------------------- camera and painting

AZIMUTH, ELEVATION = math.radians(38), math.radians(30)
# The player stands at the origin looking along +z. The camera floats behind their right shoulder.
VIEW = np.array([-math.sin(AZIMUTH) * math.cos(ELEVATION), -math.sin(ELEVATION), math.cos(AZIMUTH) * math.cos(ELEVATION)])
RIGHT = np.cross(VIEW, [0, 1, 0])
RIGHT /= np.linalg.norm(RIGHT)
UP = np.cross(RIGHT, VIEW)


class Canvas:
    def __init__(self, zoom, focus):
        self.image = Image.new("RGBA", CELL, (22, 24, 34, 255))
        self.zoom, self.focus = zoom, np.array(focus, dtype=float)
        self.items = []

    def project(self, p):
        d = np.array(p[:3], dtype=float) - self.focus
        return (CELL[0] / 2 + float(d @ RIGHT) * self.zoom, CELL[1] * 0.56 - float(d @ UP) * self.zoom, float(d @ VIEW))

    def quad(self, corners, image):
        """A textured face; corners carry (u0,v0), (u0,v1), (u1,v1), (u1,v0)."""
        pts = [self.project(c) for c in corners]
        depth = sum(p[2] for p in pts) / 4
        self.items.append((depth, "quad", (pts, image)))

    def box(self, lo, hi, color):
        lo, hi = np.array(lo, dtype=float), np.array(hi, dtype=float)
        sides = [((0, 1, 2), 1.0), ((0, 2, 1), 0.8), ((1, 2, 0), 0.62)]
        for (a, b, fixed), shade in sides:
            for end in (lo, hi):
                corners = []
                for da, db in ((0, 0), (1, 0), (1, 1), (0, 1)):
                    p = np.array(end)
                    p[a] = (lo, hi)[da][a]
                    p[b] = (lo, hi)[db][b]
                    corners.append(self.project(p))
                tone = tuple(int(c * shade) for c in color)
                self.items.append((sum(c[2] for c in corners) / 4 + 0.01, "poly", (corners, tone)))

    def dot(self, p, color, radius=1.6):
        x, y, depth = self.project(p)
        self.items.append((depth, "dot", ((x, y), color, radius)))

    def paint(self):
        draw = ImageDraw.Draw(self.image)
        for k in range(-12, 13):  # the floor, one line per block
            for a, b in (((k, 0, -4), (k, 0, 16)), ((-12, 0, k + 4), (12, 0, k + 4))):
                pa, pb = self.project(a), self.project(b)
                draw.line([pa[:2], pb[:2]], fill=(44, 48, 66, 255), width=1)
        for depth, kind, data in sorted(self.items, key=lambda item: -item[0]):
            if kind == "poly":
                ImageDraw.Draw(self.image).polygon([c[:2] for c in data[0]], fill=data[1] + (255,))
            elif kind == "dot":
                (x, y), color, radius = data
                ImageDraw.Draw(self.image).ellipse((x - radius, y - radius, x + radius, y + radius), fill=color)
            else:
                pts, image = data
                (x0, y0, _), (x1, y1, _), _, (x3, y3, _) = pts
                w, h = image.size
                # screen = p0 + (p3 - p0) * u / w + (p1 - p0) * v / h; invert it to look texture pixels up
                m = np.array([[(x3 - x0) / w, (x1 - x0) / h], [(y3 - y0) / w, (y1 - y0) / h]])
                if abs(np.linalg.det(m)) < 1e-6:
                    continue
                inv = np.linalg.inv(m)
                offset = -inv @ np.array([x0, y0])
                layer_image = image.transform(CELL, Image.AFFINE, (inv[0, 0], inv[0, 1], offset[0], inv[1, 0], inv[1, 1], offset[1]), Image.NEAREST)
                self.image.alpha_composite(layer_image)
        return self.image


FLIP = rot("y", 180)  # the client turns item models half a circle before drawing them


def facing(matrix):
    """Turns a pose written in the plane of the screen into the world, for pictures that face the viewer."""
    basis = np.eye(4)
    basis[:3, 0], basis[:3, 1], basis[:3, 2] = RIGHT, UP, -VIEW
    return basis @ matrix


def frame(plays, tick, palette, zoom, focus, enemy=None):
    """One picture `tick` ticks after the attack started.

    A play is one running effect: dict(layers, at (tick it starts), origin (feet), target, size, rider).
    """
    CLOCK[0] = tick
    canvas = Canvas(zoom, focus)
    canvas.box((-0.25, 0, -0.14), (0.25, 0.75, 0.14), (52, 62, 110))  # legs
    canvas.box((-0.3, 0.75, -0.16), (0.3, 1.45, 0.16), (60, 150, 170))  # body
    canvas.box((-0.22, 1.45, -0.22), (0.22, 1.89, 0.22), (214, 170, 130))  # head
    canvas.box((-0.06, 1.55, 0.22), (0.06, 1.65, 0.3), (120, 80, 60))  # nose: shows where the player looks
    if enemy is not None:
        canvas.box((enemy[0] - 0.35, 0, enemy[2] - 0.35), (enemy[0] + 0.35, 2.0, enemy[2] + 0.35), (120, 52, 52))
    rng = np.random.default_rng(3)
    for play in plays:
        origin, target, size, rider = play["origin"], play["target"], play["size"], play.get("rider")
        hand = play.get("hand", (origin[0], origin[1] + 1.25, origin[2]))
        for l in play["layers"]:
            age = tick - play["at"] - l["start"]
            path = l["at"] == "path"
            if age < 0 or (path and rider is None) or (not path and age >= l["life"]):
                continue
            anchor = {"origin": origin, "hand": hand, "target": target,
                      "sky": (target[0], target[1] + 10, target[2]), "path": rider}[l["at"]]
            t = min(1, age / l["life"])
            e = ease(l["ease"], t)
            s = size if l["sized"] else 1
            spot = np.array(anchor) + [-l["pos"][0] * s, l["pos"][1] + l["rise"] * e, (l["pos"][2] + l["travel"] * e) * s]
            if l["particle"]:
                spread = l["spread"] * (max(1, s / 3) if l["sized"] else 1)
                color = "#%06x" % palette[0]
                for _ in range(min(12, l["count"])):
                    canvas.dot(spot + rng.normal(0, 1, 3) * [spread, spread * 0.6, spread], color)
                continue
            color = {"core": blend(palette[0], 0xFFFFFF, 0.78), "main": palette[0], "second": palette[1],
                     "rarity": palette[2], "gold": 0xFFD76A, "none": 0xFFFFFF}[l["tint"]]
            fade = 0 if path else fade_step(l, age)
            for copy in range(l["copies"]):
                if l["face"]:
                    matrix = move(*spot) @ facing(pose(l, copy, t, size))
                elif path:
                    matrix = move(*anchor) @ FLIP @ pose(l, copy, t, size, 0, l["spin"] * age / l["life"])
                else:
                    matrix = move(*anchor) @ FLIP @ pose(l, copy, t, size)
                for corners, tex, uv in model(l["model"]):
                    canvas.quad([matrix @ c for c in corners], texture(tex, uv, color, fade))
    return canvas.paint()


def blend(a, b, t):
    out = 0
    for shift in (16, 8, 0):
        x, y = a >> shift & 255, b >> shift & 255
        out |= int(round(x + (y - x) * t)) << shift
    return out


# ---------------------------------------------------------------- sheets

def font(size):
    for path in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf"):
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


BEATS = ("1 przygotowanie", "2 ruch", "3 kontakt", "4 trafienie", "5 wygaszanie")


def strip(effects, name, move_spec, palette, frames=6, motif=None, hit=True):
    """A row of frames for one attack (or one bare effect when `move_spec` is None).

    With a move, the row has five frames, one per beat, and the effect is dressed like in the game: the
    weapon's motif around the move's own effect, and the hit effect on an enemy standing in reach (`hit`
    false shows a miss instead).
    """
    layers = effects.get(name, [])
    shape = (move_spec or {}).get("shape", "arc")
    if move_spec is None:
        size, reach = 3.0, 6.0
    else:
        reach = float(move_spec.get("range", 18 if shape == "shot" else 0 if shape == "nova" else 4))
        radius = float(move_spec.get("radius", 0.6 if shape == "shot" else 3))
        size = {"arc": reach, "line": reach, "dash": reach, "guard": 3.0, "shot": radius * 1.5}.get(shape, radius)
    flies = any(l["at"] == "path" for l in layers)
    speed = float((move_spec or {}).get("speed", 1.6))
    distance = min(reach, 9) if shape in ("blast", "chain") or move_spec is None else 0
    target = (0, 0, distance)
    extent = max(4.5, distance + (size if shape in ("blast", "nova", "blink") else 0) + 1.5, reach if shape in ("arc", "line", "dash") else 0,
                 speed * 8 if flies else 0)
    extent = min(extent, 20)
    zoom = CELL[0] / (extent * 1.55)
    focus = (0, 0.9, extent * 0.42)
    label = font(12)
    if move_spec is None:
        length = 14 if flies else max(l["start"] + l["life"] for l in layers)
        out = Image.new("RGBA", (CELL[0] * frames, CELL[1]), (22, 24, 34, 255))
        for i in range(frames):
            tick = round(i * (length - 1) / (frames - 1))
            play = dict(layers=layers, at=0, origin=(0, 0, 0), target=target, size=size,
                        rider=(0, 1.3, 0.8 + speed * tick) if flies else None)
            picture = frame([play], tick, palette, zoom, focus, (0, 0, 7))
            ImageDraw.Draw(picture).text((6, CELL[1] - 18), f"tick {tick}", font=label, fill=(150, 156, 180, 255))
            out.paste(picture, (CELL[0] * i, 0))
        return out

    plan = beats(move_spec)
    if shape in ("arc", "line", "dash"):
        enemy = (0, 0, max(2.2, reach * 0.8))
    elif shape == "shot":
        enemy = (0, 0, min(reach, 0.8 + speed * 5))
    elif shape in ("blast", "chain"):
        enemy = (0, 0, distance)
    else:
        enemy = (min(2.2, size * 0.6), 0, min(2.2, size * 0.6))
    dressed = list(layers)
    if motif:
        dressed += effects.get("prep_" + motif, [])
        if shape != "guard":
            dressed += effects.get("trail_" + motif, [])
    plays = [dict(layers=planned(dressed, plan), at=0, origin=(0, 0, 0), target=target, size=size)]
    # When the hit lands: on contact, or for a projectile when it has flown to the enemy.
    flight = max(1, round((enemy[2] - 0.8) / speed)) if flies else 0
    struck = plan["contact"] + flight
    if flies:
        ticks = lambda tick: (0, 1.3, 0.8 + speed * (tick - plan["contact"])) if plan["contact"] <= tick <= struck else None
    else:
        ticks = lambda tick: None
    if shape == "guard":
        pass
    elif hit:
        effect = effects.get("hit_" + motif if motif else "hit", effects["hit"])
        plays.append(dict(layers=planned(effect, on_hit(move_spec)), at=struck, origin=(enemy[0], 1.1, enemy[2]),
                          hand=(enemy[0], 1.1, enemy[2]), target=(enemy[0], 0, enemy[2]), size=1.0))
    elif shape in ("arc", "line", "dash", "nova"):
        plays.append(dict(layers=planned(effects["miss"], on_hit(move_spec)), at=struck, origin=(0, 0, 0), target=target, size=reach))
    last = struck + (plan["last"] - plan["contact"])
    fade = last + IMPACT
    shown = [max(0, plan["move"] * 2 // 3), plan["move"] + (flight // 2 if flies else 0), struck, struck + 2,
             fade + max(1, (plan["end"] - plan["fade"]) // 3)]
    out = Image.new("RGBA", (CELL[0] * 5, CELL[1]), (22, 24, 34, 255))
    for i, tick in enumerate(shown):
        if flies:
            plays[0]["rider"] = None
            flying = dict(layers=[l for l in layers if l["at"] == "path"], at=plan["contact"], origin=(0, 0, 0), target=target,
                          size=size, rider=ticks(tick))
            picture = frame(plays + [flying], tick, palette, zoom, focus, None if not hit else enemy)
        else:
            picture = frame(plays, tick, palette, zoom, focus, enemy if hit else None)
        ImageDraw.Draw(picture).text((6, CELL[1] - 18), f"{BEATS[i]}  •  tick {tick}", font=label, fill=(190, 196, 220, 255))
        out.paste(picture, (CELL[0] * i, 0))
    return out


def weapon_sheet(effects, weapons, wid, path):
    spec = weapons[wid]
    main, second = ELEMENTS[spec["element"]]
    palette = (main, second, RARITY[spec["rarity"]])
    rows = [(f"combo {i + 1}: {m['name']}", m) for i, m in enumerate(spec["combo"])]
    rows += [(f"{label}: {spec[key]['name']}", spec[key]) for key, label in
             (("heavy", "mocny atak"), ("skill1", "PPM"), ("skill2", "Shift+PPM"), ("ultimate", "ultimate"))]
    for label, m in list(rows):
        if "then" in m:
            rows.insert(rows.index((label, m)) + 1, (f"  potem: {m['then']['name']}", m["then"]))
    title, small = font(20), font(13)
    head = 44
    motif = MOTIFS.get(wid)
    rows.append(("pudło (combo 1 bez wroga w zasięgu)", dict(spec["combo"][0], miss=True)))
    sheet = Image.new("RGBA", (CELL[0] * 5, head + (CELL[1] + 22) * len(rows)), (16, 17, 26, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((10, 10), f"{spec['name']} - {spec['title']}  ({spec['kind']}, {spec['element']}, {spec['rarity']}, motyw {motif})", font=title,
              fill="#%06x" % palette[2])
    y = head
    for label, m in rows:
        vfx = m.get("vfx", "slash_a")
        plan = beats(m)
        timing = (f"zamach 0-{plan['move']}, kontakt {plan['contact']}, ostatnie trafienie {plan['last']}, "
                  f"wygaszanie {plan['fade']}-{plan['end']}")
        note = "  (błyskawica między wrogami rysowana w kodzie)" if vfx not in effects else ""
        draw.text((10, y + 3), f"{label}   [{m.get('shape', 'arc')}, efekt {vfx}, {timing}]{note}", font=small, fill=(210, 214, 230, 255))
        sheet.paste(strip(effects, vfx, m, palette, motif=motif, hit=not m.get("miss")), (0, y + 22))
        y += CELL[1] + 22
    sheet.convert("RGB").save(path)


if __name__ == "__main__":
    effects, weapons = load()
    mode = sys.argv[1] if len(sys.argv) > 1 else ""
    if mode == "weapon" and sys.argv[2] in OWN:
        sys.exit(f"{sys.argv[2]} has attacks of its own, which this script cannot draw")
    if mode == "weapon":
        weapon_sheet(effects, weapons, sys.argv[2], sys.argv[3])
    elif mode == "effect":
        strip(effects, sys.argv[2], None, (0x7CCBFF, 0xE8FBFF, 0xFFAA00), frames=8).convert("RGB").save(sys.argv[3])
    elif mode == "all":
        os.makedirs(sys.argv[2], exist_ok=True)
        for wid in weapons:
            if wid in OWN:
                continue
            weapon_sheet(effects, weapons, wid, os.path.join(sys.argv[2], wid + ".png"))
    else:
        print(__doc__)
