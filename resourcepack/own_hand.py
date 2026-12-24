"""The hand players see of themselves, where the game does not draw it.

A player of Legendy who wears armour always holds something: the model on it dresses the arm for everybody who looks at
them (legendy_armor.py). But the game draws the player's own hand only while that hand is empty, so with armour on it was
gone (Fiq 2026-12-23: "w legendach nie widać ręki"). The item in an empty slot therefore shows a hand itself, exactly
where the game would draw the bare one: the gauntlet of the set, or the gloves the player bought.

Only the gauntlet, never the whole arm: the game swings an item around a point a little above the wrist, and a longer arm
would turn over and show its other end.

    cd resourcepack && python3 -c "import generator, own_hand; own_hand.build(generator)"
"""

import json
import math
import re

import numpy as np

FOLDER = "item/kosmetyki/reka/"         # the gloves, as <glove>_r and <glove>_l
FLIP = np.diag([-1., -1., 1.])          # from the arm as we measure it (x outwards of the right hand, y up) to the game's
FINGERS = (8.4, 15.3, 7.9)              # of the shop's glove: the middle of its hand, at the tips of the fingers
GLOVE = .68                             # pixels of the skin for a unit of that glove


def _turn(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    m = np.eye(3)
    m[i, i] = m[j, j] = c
    m[i, j], m[j, i] = -s, s
    return m


def _bare(side):
    """Where the game draws the bare arm (ItemInHandRenderer.renderPlayerArm), as a turn and a shift in blocks from the
    eyes; the zero of the arm is the shoulder joint. side: 1 for the right hand, -1 for the left one."""
    m, at = np.eye(3), np.zeros(3)
    for step in ((side * .64, -.6, -.72), ("y", 45 * side), (-side, 3.6, 3.5), ("z", 120 * side), ("x", 200),
                 ("y", -135 * side), (side * 5.6, 0, 0), (-side * 5 / 16, 2 / 16, 0), ("z", math.degrees(.1) * side)):
        if len(step) == 2:
            m = m @ _turn(*step)
        else:
            at = at + m @ np.array(step, float)
    return m, at


def display(at, size, left, turn=np.eye(3)):
    """The display settings of a model that hangs on the player's own arm.

    at: where its middle belongs, in pixels of the skin from the shoulder joint (x outwards of the right hand, y up, z back)
    size: units of the model for a pixel of the skin; turn: from the model's axes to those of the arm"""
    side = -1 if left else 1
    arm, joint = _bare(side)
    whole = arm @ FLIP @ turn
    # The game brings an item to this place before it looks at the display settings.
    move = 16 * (joint + arm @ FLIP @ np.array(at, float) / 16 - (side * .56, -.52, -.72))
    y = math.asin(max(-1, min(1, whole[0][2])))                     # the angles of Rx Ry Rz, the order of the settings
    x, z = math.atan2(-whole[1][2], whole[2][2]), math.atan2(-whole[0][1], whole[0][0])
    # Settings of the left hand are mirrored by the game, this undoes it.
    return {"firstperson_%shand" % ("left" if left else "right"): {
        "rotation": [round(math.degrees(a), 3) + 0. for a in (x, side * y, side * z)],
        "translation": [round(float(v), 3) + 0. for v in (side * move[0], move[1], move[2])],
        "scale": [round(1 / size, 4)] * 3}}


def gloves():
    """The names of all gloves of the shop."""
    import wearables
    return [name for name, _, boot in wearables.names() if not boot]


def _write(g, name, left, model):
    g.write_json(model, "models", *f"{FOLDER}{name}_{'l' if left else 'r'}.json".split("/"), compact=True)


def gauntlet(g, name):
    """A glove drawn for the arm itself (gear3d.py): it is measured from the shoulder joint already."""
    import gear3d
    import gear3d_pack
    piece = gear3d.baked(name)
    at, size = piece.fit()
    refs = [f"mchosting:item/kosmetyki/{name}_3d" if piece.still else None, f"mchosting:item/kosmetyki/{name}_3d_live" if piece.live else None]
    for left, model in ((False, piece.model(*refs, (at, size))), (True, gear3d_pack.left_model(piece, *refs, (at, size)))):
        model["display"] = display(at * (-1 if left else 1, 1, 1), size, left)
        _write(g, name, left, model)


def build(g):
    """The gloves of the shop on the player's own hand. Their pictures are already in the pack (toys.py, gear3d_pack.py)."""
    import gear3d
    import headwear
    import toys
    import wearables
    for name, theme, boot in wearables.names():
        if boot:
            continue
        if name in gear3d.PIECES:
            gauntlet(g, name)
            continue
        right = toys.single(g, theme, False)
        for left, parts in ((False, right), (True, [headwear.mirror(e) for e in right])):
            side = -1 if left else 1
            # The shop's glove stands on its cuff with the back of the hand to -z; here the fingers point away from the
            # shoulder, the back of the hand looks outwards and the thumb to the front.
            turn = np.array([[0., 0., -side], [0., -1., 0.], [-side, 0., 0.]])
            middle = np.array([8., 8., 8.]) - (FINGERS if not left else (16 - FINGERS[0], *FINGERS[1:]))
            at = np.array([side, -11.2, 0.]) + turn @ middle * GLOVE
            keys = sorted(set(re.findall(r'"#(\w+)"', json.dumps(parts))))
            refs = {key: f"mchosting:item/kosmetyki/{name}_{key}" for key in keys}
            _write(g, name, left, {"textures": {**refs, "particle": refs[keys[0]]}, "display": display(at, 1 / GLOVE, left, turn),
                                   "elements": parts})
