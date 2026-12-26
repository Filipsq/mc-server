"""A figure made of parts that turn about their joints, and its movement worked out into a timeline.

The server moves an item display by telling it a new place, a new turn and how long to take; the player's game goes there in a
straight line. A swing is a curve, so every movement is cut here into as few straight pieces as look the same (TOLERANCE). The
core plugin (Figures) only plays what it reads: no angles, no curves.
"""

import math

import numpy as np

from legendy_armor_kit import Piece, turned

TOLERANCE = .45         # pixels a point of a part may be away from where it should be, between two orders
LONGEST = 20            # ticks one order may take
EASE = {"smooth": lambda t: .5 - .5 * math.cos(math.pi * t), "lin": lambda t: t, "hit": lambda t: t ** 2.4,
        "out": lambda t: 1 - (1 - t) ** 2.2, "hold": lambda t: 0.}


class Figure:
    """name: the folder of its models, also what the plugins ask for. beat: ticks until it starts again. eyes: their height,
    for looking at a player. once: it does not start again, an actor of a scene: before its first key and after its last one a
    part stands still."""

    def __init__(self, name, title, beat, eyes=28., once=False):
        self.name, self.title, self.beat, self.eyes, self.once = name, title, beat, eyes, once
        self.parts, self.keys, self.events = {}, {}, []

    def part(self, name, piece, joint=(0, 0, 0), on=None):
        """A part drawn where it is at rest. on: the part that takes it along."""
        self.parts[name] = piece, np.array(joint, float), on
        self.keys.setdefault(name, [])
        return self

    def move(self, name, *keys):
        """(tick, turn in degrees around x, y, z[, shift in pixels][, how it gets there]); how: a name of EASE. Around x: an arm
        that hangs swings forward, a trunk leans back; around y: to the figure's left; around z: a right arm swings outwards."""
        for key in keys:
            how = key[-1] if isinstance(key[-1], str) else "smooth"
            rest = [k for k in key if not isinstance(k, str)]
            self.keys[name].append((rest[0], np.array(rest[1], float), np.array(rest[2] if len(rest) > 2 else (0, 0, 0), float), how))
        self.keys[name].sort(key=lambda k: k[0])
        return self

    def breathe(self, name, depth=.35, lean=1., at=0, slow=1):
        """A calm coming and going, for parts that do nothing else."""
        half = self.beat / (2 * slow)
        for i in range(slow):
            self.move(name, (at + 2 * i * half, (0, 0, 0)), (at + (2 * i + 1) * half, (lean, 0, 0), (0, depth, 0)))
        return self

    def on(self, tick, what, at, part=None):
        """Something to see or hear at a tick. at: where, on the figure at rest; part: what takes that place along."""
        self.events.append((tick, what, np.array(at, float), part))
        return self

    # ---- where everything is at a tick

    def _own(self, name, t):
        keys = self.keys[name]
        if not keys:
            return np.zeros(3), np.zeros(3)
        if self.once:
            t = min(max(t, keys[0][0]), keys[-1][0])
            if t == keys[-1][0]:
                return keys[-1][1], keys[-1][2]
        t %= self.beat
        later = next((i for i, k in enumerate(keys) if k[0] > t), None)
        b = keys[0] if later is None else keys[later]
        a = keys[-1] if later in (None, 0) else keys[later - 1]
        start, end = a[0] - (self.beat if later == 0 else 0), b[0] + (self.beat if later is None else 0)
        k = EASE[b[3]]((t - start) / max(1e-9, end - start)) if end > start else 1.
        return a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k

    def follows(self, name, other):
        """Whether another part takes this one along."""
        on = self.parts[name][2]
        return on is not None and (on == other or self.follows(on, other))

    def pose(self, name, t):
        """The turn of a part and where its joint is."""
        _, joint, on = self.parts[name]
        turn, shift = self._own(name, t)
        m = turned(*turn)
        if on is None:
            return m, joint + shift
        pm, pat = self.pose(on, t)
        return pm @ m, pm @ (joint - self.parts[on][1] + shift) + pat

    def middle(self, name):
        """What is in the middle of the model of a part: its joint, or where that would leave a box out of reach the middle of
        all its boxes. The head keeps its joint, because the plugin turns it to the players."""
        piece, joint, _ = self.parts[name]
        low, high = np.min([b.at - b.half for b in piece.boxes], 0), np.max([b.at + b.half for b in piece.boxes], 0)
        near = name == "glowa" or max(np.max(high - joint), np.max(joint - low)) < 23.9
        return joint if near else (low + high) / 2

    def local(self, name):
        """The boxes of a part around its middle."""
        return self.parts[name][0].moved(-self.middle(name))

    def top(self):
        """The highest place any part ever reaches: what floats over the figure, its name for example, starts above it."""
        corners = np.array([[x, y, z] for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)], float)
        best = -math.inf
        for name in self.parts:
            points = np.concatenate([b.at + corners * b.half @ np.array(b.m).T for b in self.parts[name][0].boxes])
            for t in range(self.beat + 1):
                m, at = self.pose(name, t)
                best = max(best, float(((points - self.parts[name][1]) @ m.T)[:, 1].max() + at[1]))
        return best

    def orders(self, name):
        """[(tick, ticks it takes, the middle, quaternion)]: what to tell the display of a part, and when. The first order of a
        figure that plays once says where the part is before it all begins."""
        reach = max([8.] + [float(np.linalg.norm(b.at)) + float(np.max(b.half)) for b in self.local(name).boxes])
        probes = np.concatenate([np.eye(3), -np.eye(3), np.zeros((1, 3))]) * reach
        off = self.middle(name) - self.parts[name][1]
        at = [(m, p + m @ off) for m, p in (self.pose(name, t) for t in range(self.beat + 1))]
        quats = [quaternion(m) for m, _ in at]
        spots = [probes @ m.T + p for m, p in at]
        still = all(np.abs(s - spots[0]).max() < .02 for s in spots)
        if still:
            return [(0, 1, at[0][1], quats[0])]
        out, t = [], 0
        if self.once:
            out, t = [(0, 1, at[1][1], quats[1])], 1
        while t < self.beat:
            best = t + 1
            for end in range(t + 2, min(self.beat, t + LONGEST) + 1):
                ok = True
                for mid in range(t + 1, end):
                    k = (mid - t) / (end - t)
                    guess = probes @ matrix(slerp(quats[t], quats[end], k)).T + at[t][1] + (at[end][1] - at[t][1]) * k
                    if np.abs(guess - spots[mid]).max() > TOLERANCE:
                        ok = False
                        break
                if not ok:
                    break
                best = end
            if np.abs(spots[best] - spots[t]).max() > .02:
                out.append((t, best - t, at[best][1], quats[best]))
            t = best
        return out

    def whole(self, t=0):
        """The figure in one piece as it is at a tick, for pictures."""
        p = Piece()
        for name in self.parts:
            m, at = self.pose(name, t)
            p.extend(self.parts[name][0].moved(-self.parts[name][1]).moved(at, m))
        return p


def quaternion(m):
    """x, y, z, w of a turn."""
    w = math.sqrt(max(0, 1 + m[0][0] + m[1][1] + m[2][2])) / 2
    x = math.copysign(math.sqrt(max(0, 1 + m[0][0] - m[1][1] - m[2][2])) / 2, m[2][1] - m[1][2])
    y = math.copysign(math.sqrt(max(0, 1 - m[0][0] + m[1][1] - m[2][2])) / 2, m[0][2] - m[2][0])
    z = math.copysign(math.sqrt(max(0, 1 - m[0][0] - m[1][1] + m[2][2])) / 2, m[1][0] - m[0][1])
    q = np.array([x, y, z, w])
    return q / np.linalg.norm(q)


def matrix(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def slerp(a, b, k):
    d = float(a @ b)
    if d < 0:
        b, d = -b, -d
    if d > .9995:
        q = a + (b - a) * k
    else:
        o = math.acos(d)
        q = (math.sin((1 - k) * o) * a + math.sin(k * o) * b) / math.sin(o)
    return q / np.linalg.norm(q)
