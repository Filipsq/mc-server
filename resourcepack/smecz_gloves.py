"""The volleyball gloves of Smecz! with their aura: 3D models that the game itself hangs on the hand.

Until 2026-12-29 the aura was a flat picture held by the empty other hand and sparks that the server put where it thought the
hand was, so both stayed in the air when the arm hit the ball. What a player holds is drawn on the arm in every move the game
knows (running, hitting, diving, jumping), so a glove and its aura are now one model held in the hand:

    smecz/dlon/<glove>         in the main hand: seen by its player in the first person and by everybody on the arm
    smecz/dlon/<glove>_pusty   the same for the other slots of the hotbar, which look empty
    smecz/aura/<glove>         in the other hand: seen on the arm only, never in the first person

One drawing serves both hands and both views. It is measured like every glove of the shop (gear3d_kit.py): the zero is the
right shoulder joint, the arm is -1..3, -10..2, -2..2, +x points away from the body and -z to the front. Every glove has a
file of its own, smecz_glove_<name>.py, with a function draw(own) that adds what is special to the plain glove (`mitt`). own:
as its player sees it, with the hand before them pointing up; everybody else sees an arm that mostly hangs down.

    python3 smecz_gloves.py board.png [glove ...]        looks at the drawings
    python3 -c "import generator, smecz_gloves; smecz_gloves.build(generator)"      writes them into the pack
"""

import functools
import importlib
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

from gear3d_kit import MATERIALS, Baked, Box, Piece, rgb, rounded, turned

# Keys in the order of BallEffect (lower case key).
GLOVES = ["ogniste", "cieniste", "lodowe", "burzowe", "kwiatowe", "kosmiczne", "zlote"]
FOLDER = "item/smecz/rekawica/"
FRAMETIME = 2  # ticks for one frame of an aura

# The game swings what somebody holds around a point next to the hand, so a glove as big and as far away as the bare hand would
# dive out of the picture with every hit. This much nearer to the eye, and that much smaller, it looks the same while it
# rests, and a hit takes it to the middle of the picture and away from the player.
NEAR = 0.6
PIVOT = np.array((0.56, -0.52, -0.72))  # where the game holds an item, in blocks from the eyes
# The bare hand points away from its player, a hit would turn it so far down that they saw nothing but its cut end. A hand
# that is raised by this many degrees shows its back while it waits for the ball, and when it hits it.
RAISED, INWARDS = 48, 35  # INWARDS: its back turned towards the player
SMALLER = 0.88  # a raised hand would cover more of the picture than the bare one

MATERIALS.update({
    "mitt_white": (("#6c7484", "#9aa4b4", "#c6ced8", "#e4e9ee", "#f6f8fa", "#ffffff"), "cloth", 0.2, 0.6),
    "mitt_rubber": (("#0e1016", "#191c26", "#262b38", "#363d4e", "#4c566c", "#707c96"), "plain", 0.24, 0.8),
})


def mitt(p, own, cloth, pad, trim, band="mitt_rubber"):
    """The plain glove: an open hand with pads on its back and on the knuckles, a thumb and a strap around the wrist.
    cloth: of the hand; pad: of the pads; trim: along their edges and on the strap."""
    p.box(cloth, (1, -8.4, 0), (4.6, 3.2, 4.7))
    for z, long in ((-1.75, 1.9), (-0.58, 2.3), (0.58, 2.2), (1.75, 1.6)):  # the fingers
        p.box(cloth, (0.8, -9.9 - long / 2, z), (2.3, long, 1.02))
        p.box(pad, (2.0, -9.8 - long * 0.36, z), (0.5, long * 0.62, 0.86), edge=0.6)
    # the back of the hand and its knuckles
    p.box(pad, (3.45, -8.0, 0), (0.7, 2.4, 3.9), rim=(trim, "ud", 1))
    for z in (-1.72, -0.58, 0.58, 1.72):
        p.box(pad, (3.05, -9.75, z), (1.1, 1.0, 0.98), (0, 0, 12), rim=(trim, "d", 1))
    # the thumb lies at the front
    p.box(cloth, (0.1, -8.9, -2.6), (1.5, 2.5, 1.1), (18, 0, -8))
    p.box(pad, (0.75, -8.8, -3.0), (0.5, 1.5, 0.8), (18, 0, -8), edge=0.6)
    # the strap
    p.box(band, (1, -6.2, 0), (4.9, 1.3, 5.0))
    p.box(trim, (3.55, -6.2, 0.5), (0.5, 0.9, 2.2), rim=(band, "ew", 1))
    p.box(cloth, (1, -5.2, 0), (4.6, 0.8, 4.7), rim=(trim, "u", 1))
    if own:  # the arm in a sleeve, as the game would draw it: it runs out of the picture instead of ending in it
        p.box(trim, (1, -4.75, 0), (4.3, 0.3, 4.4))
        p.box("mitt_rubber", (1, -1.0, 0), (3.8, 7.8, 3.9), edge=0.5)


def around(p, own, cards, wide=4.6, high=5.2, out=0.45, lean=16, light=15):
    """Stands live pictures around the hand: on its back, at its front and behind it. They start at the knuckles and grow up
    the arm. The player looks at the back of a raised hand: theirs start at the wrist, grow out over the fingers, and the
    first one stands behind the hand instead of before it. out: how far they stand off the glove; lean: how much their tips
    lean away from it."""
    way = -1 if own else 1
    foot = -6.2 if own else -8.9
    spots = (((-1.2 - out, 0, 180, 1.4) if own else (3.8 + out, 0, 0, 1)), (1, 2.5 + out, -90, 1), (1, -2.7 - out, 90, 1))
    for frames, (x, z, turn, size) in zip(cards, spots):
        if frames:
            m = turned(0, turn + 90, 0) @ turned(way * lean, 0, 0) @ turned(0, 0, 180 * own)
            away = np.array((math.cos(math.radians(turn)), 0, -math.sin(math.radians(turn))))
            at = np.array((x, foot + way * high * size / 2, z)) + away * math.sin(math.radians(lean)) * high * size / 2
            p.picture(frames, at, (wide * size, high * size, 0.0), m, light=light)


# ---- auras: live pictures ----------------------------------------------------------------------------------


def _waves(w, h, frames, seed, rise):
    """Soft noise from 0 to 1 that climbs `rise` times through the picture while its frames run once, without a jump."""
    rnd = np.random.default_rng(seed)
    out = np.zeros((frames, h, w))
    y, x = np.mgrid[0:h, 0:w]
    for k, (cells, part) in enumerate(((3, 0.55), (6, 0.3), (12, 0.15))):
        grid = rnd.random((cells, cells))
        for f in range(frames):
            v = (y / h + rise * (k + 1) * f / frames) * cells
            u = x / w * cells
            y0, x0 = np.floor(v).astype(int), np.floor(u).astype(int)
            a, b = v - y0, u - x0
            a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
            corner = lambda i, j: grid[(y0 + i) % cells, (x0 + j) % cells]
            out[f] += part * ((corner(0, 0) * (1 - b) + corner(0, 1) * b) * (1 - a) + (corner(1, 0) * (1 - b) + corner(1, 1) * b) * a)
    return out


def tongues(w, h, tones, seed=1, frames=16, high=1.0, thin=1.0, clear=0.0):
    """Tongues of fire that grow upwards from the lower edge: live frames of w x h pixels. tones: from their edge to their
    heart; high: how far up they reach; clear: how much one sees through their outer tone."""
    noise = _waves(w, h, frames, seed, 1)
    y, x = np.mgrid[0:h, 0:w]
    up = (h - 0.5 - y) / h / high                               # 0 at the foot, 1 at the tips
    side = np.abs((x + 0.5) / w * 2 - 1) ** 2.2
    colors = np.array([rgb(c) for c in tones], float)
    out = []
    for f in range(frames):
        heat = 1.25 - up * 1.15 - side * (0.35 + 0.75 * up) * thin + (noise[f] - 0.5) * (0.5 + 1.5 * up)
        heat -= np.clip(0.2 - up, 0, 1) * (2.4 + 3 * side)      # a round foot, no straight edge
        step = np.clip(np.floor((heat - 0.28) / 0.8 * len(tones)), -1, len(tones) - 1).astype(int)
        picture = np.zeros((h, w, 4), np.uint8)
        picture[..., :3] = colors[np.maximum(step, 0)]
        picture[..., 3] = np.where(step < 0, 0, np.where(step == 0, round(255 * (1 - clear)), 255))
        out.append(Image.fromarray(picture))
    return out


def bolts(w, h, tones, seed=1, frames=16, count=2, stay=2):
    """Lightning that jumps from the lower to the upper edge, another way every `stay` frames, dark in between."""
    rnd = np.random.default_rng(seed)
    out = []
    for f in range(frames):
        if f % stay == 0:
            ways = []
            for _ in range(count if (f // stay) % 3 else count - 1):
                x, y, way = rnd.uniform(0.2, 0.8) * w, h - 1, []
                while y >= 0:
                    way.append((x, y))
                    y -= rnd.integers(2, 5)
                    x = min(w - 2, max(1, x + rnd.integers(-3, 4)))
                ways.append(way)
                if len(way) > 3:                                # a branch
                    k = int(rnd.integers(1, len(way) - 1))
                    ways.append([way[k], (min(w - 1, max(0, way[k][0] + rnd.integers(-5, 6))), max(0, way[k][1] - rnd.integers(3, 7)))])
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        pen, bright = ImageDraw.Draw(image), f % stay == 0
        for way in ways:
            pen.line(way, fill=rgb(tones[0]) + (255,), width=3)
        for way in ways:
            pen.line(way, fill=rgb(tones[2] if bright else tones[1]) + (255,), width=1)
        out.append(image)
    return out


def motes(w, h, pictures, seed=1, frames=16, count=7, rise=1, fade=False):
    """Small pictures (snowflakes, petals, stars) that float through: up (rise 1), down (-1) or twinkle in their place (0)."""
    rnd = np.random.default_rng(seed)
    out = [Image.new("RGBA", (w, h), (0, 0, 0, 0)) for _ in range(frames)]
    for i in range(count):
        picture = pictures[i % len(pictures)]
        x, y, phase, sway = rnd.uniform(0, w - picture.width), h * (i + rnd.uniform(0.2, 0.8)) / count, rnd.uniform(0, 1), rnd.uniform(0.5, 1.8)
        for f in range(frames):
            t = f / frames
            age = (t + phase) % 1
            if rise:
                yy = (y - rise * t * h) % h
                at = round(x + sway * math.sin(2 * math.pi * age)), round(yy - picture.height / 2)
                size = 1
            else:
                at, size = (round(x), round(y - picture.height / 2)), math.sin(math.pi * age) ** 1.5
            if size < 0.25:
                continue
            small = picture if size > 0.75 else picture.resize([max(1, round(v * size / 2) * 2 - 1) for v in picture.size], Image.NEAREST)
            shift = (picture.width - small.width) // 2
            out[f].alpha_composite(small, (min(w - small.width, max(0, at[0] + shift)), min(h - small.height, max(0, at[1] + shift))))
    return out


def layered(*films):
    """Films over each other."""
    out = []
    for frames in zip(*films):
        image = frames[0].copy()
        for frame in frames[1:]:
            image.alpha_composite(frame)
        out.append(image)
    return out


def dots(rows, colours):
    """A small picture written down: one string for every row, a letter of `colours` for every pixel, a dot for none."""
    image = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                image.putpixel((x, y), rgb(colours[c]) + (255,))
    return image


def emblem(p, picture, size, at=(3.95, -8.0, 0), light=8, thick=0.5):
    """A picture as a plate on the back of the hand, its top towards the wrist (the arm hangs down)."""
    from gear3d_parts import outlined

    outlined(p, picture, at, size, turned(0, 90, 0), thick, light=light)


# ---- drawings --------------------------------------------------------------------------------------------


@functools.lru_cache(maxsize=None)
def baked(name, own=False):
    import gear3d

    piece = importlib.import_module("smecz_glove_" + name).draw(own)
    # The game does not draw the arm of a player who looks at the glove in their own hand.
    return Baked(piece, () if own else [Box(None, at, size, np.eye(3)) for at, size in gear3d.BARE["arm"]])


def board(path, names):
    """Every glove on a player, from five sides, and what its frames look like."""
    import gear3d_view as look

    rows = []
    for name in names or GLOVES:
        b, faces = baked(name), look.player()
        for left in (False, True):
            faces = faces + look.worn(b, "arm", "smecz_" + name, left)
        print(name, len(b.boxes), "boxes", len(b.faces), "faces", b.still and b.still.size, b.live and (len(b.live), b.live[0].size))
        rows.append(look.board(faces, ((208, 10), (260, 8), (150, 12), (90, 6), (0, 6)), 420, middle=(5, 13.5, 0), reach=8.5))
    out = Image.new("RGBA", (rows[0].width, sum(r.height for r in rows)))
    for i, row in enumerate(rows):
        out.paste(row, (0, i * row.height))
    out.convert("RGB").save(path, quality=92)


# ---- the pack --------------------------------------------------------------------------------------------


def _model(name):
    return {"type": "minecraft:model", "model": "mchosting:" + name}


def _select(cases, fallback=None):
    return {"type": "minecraft:select", "property": "minecraft:display_context",
            "cases": [{"when": when, "model": model} for when, model in cases], "fallback": fallback or {"type": "minecraft:empty"}}


def _own_view(middle, size, left):
    """The display settings of the first person: the hand raised around its own middle, and nearer to the eye than the bare one."""
    import own_hand

    arm = own_hand._bare(-1 if left else 1)[0] @ own_hand.FLIP
    turn = arm.T @ turned(0, INWARDS if left else -INWARDS, 0) @ turned(RAISED, 0, 0) @ arm
    hand = np.array((-1 if left else 1, -8.6, 0))
    display = own_hand.display(hand + turn @ (middle - hand) * SMALLER, size / SMALLER, left, turn)
    for look in display.values():
        spot = PIVOT + np.array(look["translation"]) / 16
        look["translation"] = rounded(16 * (spot * NEAR - PIVOT))
        look["scale"] = rounded([v * NEAR for v in look["scale"]], 4)
    return display


def _pictures(g, name, piece):
    import fewer

    refs = [None, None]
    ref = FOLDER + name
    if piece.still:
        g.save(fewer.fewer(piece.still), "textures", *(ref + ".png").split("/"))
        refs[0] = "mchosting:" + ref
    if piece.live:
        side = piece.live[0].width
        strip = Image.new("RGBA", (side, side * len(piece.live)))
        for i, frame in enumerate(piece.live):
            strip.paste(frame, (0, i * side))
        g.save(fewer.fewer(strip), "textures", *(ref + "_aura.png").split("/"))
        g.write_json({"animation": {"frametime": FRAMETIME}}, "textures", *(ref + "_aura.png.mcmeta").split("/"))
        refs[1] = "mchosting:" + ref + "_aura"
    return refs


def build(g, names=None):
    """Textures, models and items of the gloves (g = the generator module)."""
    import gear3d_pack
    import legendy_armor
    import own_hand

    for name in names or GLOVES:
        for own in (False, True):
            piece, file = baked(name, own), name + "_reka" * own
            refs, (at, size) = _pictures(g, file, piece), piece.fit()
            for left, make in ((False, piece.model), (True, lambda *a: gear3d_pack.left_model(piece, *a))):
                model = make(*refs, (at, size))
                middle = at * (-1 if left else 1, 1, 1)
                if own:
                    model["display"] = _own_view(middle, size, left)
                else:
                    model["display"] = {"thirdperson_%shand" % ("left" if left else "right"): legendy_armor._hand(middle, size, left)}
                g.write_json(model, "models", *f"{FOLDER}{file}_{'l' if left else 'r'}.json".split("/"), compact=True)
        right, left = _model(FOLDER + name + "_r"), _model(FOLDER + name + "_l")
        arm = [("thirdperson_righthand", right), ("thirdperson_lefthand", left)]
        own = [("firstperson_%shand" % side, _model(f"{FOLDER}{name}_reka_{side[0]}")) for side in ("right", "left")]
        icon = [("gui", _model("item/smecz/sklep/rekawice_" + name))]
        # Without the swap the game does not lower the hand after every hit, it would hide most of the move.
        still = {"swap_animation_scale": 0}
        g.write_json({"model": _select(own + arm + icon), **still}, "items", "smecz", "dlon", name + ".json")
        g.write_json({"model": _select(own + arm), **still}, "items", "smecz", "dlon", name + "_pusty.json")
        g.write_json({"model": _select(arm + icon)}, "items", "smecz", "aura", name + ".json")


__all__ = ["GLOVES", "MATERIALS", "Piece", "around", "bolts", "build", "dots", "emblem", "layered", "mitt", "motes", "tongues"]

if __name__ == "__main__":
    board(sys.argv[1], sys.argv[2:])
