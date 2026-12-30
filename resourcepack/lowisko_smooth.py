"""Wielkie Łowisko: smooth shapes out of few boxes, for fish and boats (lowisko.py, lowisko_boats.py).

Cubes make stairs wherever a line is slanted, and every step is drawn on its own. A slat is one box that is turned: a ray
of a fin, a plank of a hull, a rope, a window. One slat does the work of a whole staircase, so what is made of slats
looks better and is lighter to draw.

Places are counted in the cubes of the sculpture, as edges: the cube 0 goes from 0 to 1, and the middle of a fish or a
boat is x = 0. Fractions are fine. A slat is turned first around x, then around y, then around z, around its own middle.
"""
import math

SIDES = ("west", "east", "down", "up", "north", "south")


class Slat:
    """low, high: the box before it is turned; colour: one for all sides or {side: colour}, with "" for the others;
    sides: which of them are drawn, in the box's own directions (leave out what nobody can see)."""

    def __init__(self, low, high, colour, turn=(0, 0, 0), sides=SIDES, about=None):
        self.low = tuple(min(a, b) for a, b in zip(low, high))
        self.high = tuple(max(a, b) for a, b in zip(low, high))
        self.colour, self.turn, self.sides = colour, turn, tuple(sides)
        self.about = about or tuple((a + b) / 2 for a, b in zip(low, high))

    def tone(self, side):
        return self.colour.get(side, self.colour.get("")) if isinstance(self.colour, dict) else self.colour

    def mirrored(self):
        """The same on the other side of x = 0."""
        swap = {"west": "east", "east": "west"}
        colour = {swap.get(s, s): c for s, c in self.colour.items()} if isinstance(self.colour, dict) else self.colour
        return Slat((-self.high[0], *self.low[1:]), (-self.low[0], *self.high[1:]), colour,
                    (self.turn[0], -self.turn[1], -self.turn[2]), [swap.get(s, s) for s in self.sides],
                    (-self.about[0], *self.about[1:]))

    def pair(self):
        """It and the same on the other side. What lies right in the middle is its own twin and is drawn once."""
        twin = self.mirrored()
        near = lambda a, b: all(abs(p - q) < 1e-6 for p, q in zip(a, b))
        same = (near(self.low, twin.low) and near(self.high, twin.high) and near(self.turn, twin.turn) and near(self.about, twin.about)
                and set(self.sides) == set(twin.sides) and all(self.tone(s) == twin.tone(s) for s in self.sides))
        return [self] if same else [self, twin]


def matrix(turn):
    """The rows of a turn around x, then y, then z, in degrees, as the game does it."""
    (a, b, c) = (math.radians(v) for v in turn)
    ca, sa, cb, sb, cc, sc = math.cos(a), math.sin(a), math.cos(b), math.sin(b), math.cos(c), math.sin(c)
    return ((cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa),
            (sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa),
            (-sb, cb * sa, cb * ca))


def degrees(across, up, along):
    """The turn that brings x, y and z to these three directions, which stand at right angles to each other."""
    m = tuple(zip(across, up, along))
    b = math.asin(max(-1, min(1, -m[2][0])))
    if math.cos(b) > 1e-6:
        a, c = math.atan2(m[2][1], m[2][2]), math.atan2(m[1][0], m[0][0])
    else:
        a, c = math.atan2(-m[1][2], m[1][1]), 0
    return tuple(round(math.degrees(v), 2) for v in (a, b, c))


def less(a, b):
    return tuple(p - q for p, q in zip(a, b))


def long(v):
    return math.sqrt(sum(p * p for p in v))


def one(v):
    size = long(v) or 1
    return tuple(p / size for p in v)


def cross(a, b):
    return a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]


def dot(a, b):
    return sum(p * q for p, q in zip(a, b))


def bar(a, b, wide, thick, colour, roll=0, sides=SIDES, over=0):
    """A stick from the point a to the point b: wide across, thick upwards (for one that stands upright: thick along z);
    over: so much longer at both ends. Its long way is the axis of the box that it is nearest to, so its ends are north and
    south, up and down or west and east. That way it also stays inside the space a model may use."""
    way = one(less(b, a))
    axis = max(range(3), key=lambda k: abs(way[k]))
    way = tuple(v if way[axis] > 0 else -v for v in way)
    if axis == 1:
        across = one(cross(way, (0, 0, 1)))
        frame, size = lambda: (across, way, cross(across, way)), (wide / 2, None, thick / 2)
    else:
        across = one(cross((0, 1, 0), way))
        up = cross(way, across)
        frame = (lambda: (across, up, way)) if axis == 2 else (lambda: (way, up, cross(way, up)))
        size = (wide / 2, thick / 2, None) if axis == 2 else (None, thick / 2, wide / 2)
    axes = list(frame())
    if roll:
        p, q = (k for k in range(3) if k != axis)
        c, s = math.cos(math.radians(roll)), math.sin(math.radians(roll))
        axes[p], axes[q] = (tuple(m * c + n * s for m, n in zip(axes[p], axes[q])), tuple(n * c - m * s for m, n in zip(axes[p], axes[q])))
    middle = tuple((p + q) / 2 for p, q in zip(a, b))
    half = tuple(long(less(b, a)) / 2 + over if v is None else v for v in size)
    return Slat(less(middle, half), tuple(p + q for p, q in zip(middle, half)), colour, degrees(*axes), sides)


def board(p00, p01, p10, p11, thick, colour, outside, over=.0, sides=SIDES):
    """A plank whose outer face lies on four points: p00 to p10 is its long way (z), p00 to p01 its height (y). Outside is a
    direction that points out of the ship; there is its east side, or its west side where east would point inwards."""
    run = tuple((a + b - c - d) / 2 for a, b, c, d in zip(p10, p11, p00, p01))
    rise = tuple((a + b - c - d) / 2 for a, b, c, d in zip(p01, p11, p00, p10))
    way = one(run)
    up = one(tuple(r - w * dot(rise, way) for r, w in zip(rise, way)))
    across = cross(up, way)
    far = max(long(less(p10, p00)), long(less(p11, p01))) / 2 + over
    high = max(long(less(p01, p00)), long(less(p11, p10))) / 2 + over
    face = tuple(sum(p) / 4 for p in zip(p00, p01, p10, p11))
    sign = 1 if dot(across, outside) >= 0 else -1
    middle = tuple(f - a * sign * thick / 2 for f, a in zip(face, across))
    size = thick / 2, high, far
    return Slat(less(middle, size), tuple(p + q for p, q in zip(middle, size)), colour, degrees(across, up, way), sides)


def corners(box):
    """The eight corners of a box of a model file, turned the way the game turns it."""
    turn, points = box.get("rotation"), [[box[("from", "to")[i >> k & 1]][k] for k in range(3)] for i in range(8)]
    if not turn:
        return points
    spin = matrix([turn["angle"] if turn["axis"] == k else 0 for k in "xyz"] if "axis" in turn
                  else [turn.get(k, 0) for k in "xyz"])
    about = turn["origin"]
    return [[sum(row[i] * (p[i] - about[i]) for i in range(3)) + about[k] for k, row in enumerate(spin)] for p in points]


def element(slat, face, k=1, move=(8, 8, 8)):
    """The slat as a box of a model file: face(colour) gives what is written for a side; k: size of a cube in the file."""
    box = {"from": [round(v * k + m, 3) for v, m in zip(slat.low, move)],
           "to": [round(v * k + m, 3) for v, m in zip(slat.high, move)]}
    if any(slat.turn):
        box["rotation"] = {"origin": [round(v * k + m, 3) for v, m in zip(slat.about, move)],
                           **{axis: v for axis, v in zip("xyz", slat.turn)}}
    box["faces"] = {side: face(slat.tone(side)) for side in slat.sides if slat.tone(side)}
    return box


# A half turn around one of its own axes leaves a box as it is, only its sides change places.
HALVES = (((0, 0, 0), {}),
          ((180, 0, 0), {"up": "down", "down": "up", "north": "south", "south": "north"}),
          ((0, 180, 0), {"east": "west", "west": "east", "north": "south", "south": "north"}),
          ((0, 0, 180), {"east": "west", "west": "east", "up": "down", "down": "up"}))


def times(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def within(box, low=-16, high=32):
    """The same box of a model file, written so that its from and to are inside of what the game allows. Only these two are
    limited and not where a turn puts the box: so it is moved in and turned back out, around a point that is further away."""
    middle = [(a + b) / 2 for a, b in zip(box["from"], box["to"])]
    out = [min(0, high - b) + max(0, low - a) for a, b in zip(box["from"], box["to"])]
    if not any(out):
        return box
    turn = box.get("rotation")
    spin = matrix([turn.get(k, 0) for k in "xyz"]) if turn else matrix((0, 0, 0))
    if turn:  # where its middle really is
        middle = [sum(spin[k][i] * (middle[i] - turn["origin"][i]) for i in range(3)) + turn["origin"][k] for k in range(3)]
    size = [(b - a) / 2 for a, b in zip(box["from"], box["to"])]
    for half, swap in HALVES[1:] + HALVES[:1]:
        way = times(spin, matrix(half))
        around = one((way[2][1] - way[1][2], way[0][2] - way[2][0], way[1][0] - way[0][1]))
        angle = math.acos(max(-1, min(1, (way[0][0] + way[1][1] + way[2][2] - 1) / 2)))
        if angle > math.pi - .001:  # half a turn: the axis is the column that is left
            columns = [tuple(way[k][i] + (k == i) for k in range(3)) for i in range(3)]
            around = one(max(columns, key=long))
        if angle < .5:
            continue
        # The way in must stand at right angles to the axis.
        need = [min(0, high - m - s) + max(0, low - m + s) for m, s in zip(middle, size)]
        k = max(range(3), key=lambda i: abs(need[i]))
        flat = [(i == k) - around[k] * around[i] for i in range(3)]
        if flat[k] < .3:
            continue
        move = [f * need[k] / flat[k] for f in flat]
        start = [round(m + d - s, 3) for m, d, s in zip(middle, move, size)]
        end = [round(m + d + s, 3) for m, d, s in zip(middle, move, size)]
        if any(v < low or v > high for v in start + end):
            continue
        # The point that stays where it is: halfway between both places, and aside by as much as the turn is less than a half one.
        aside, lean = cross(around, move), 1 / math.tan(angle / 2)
        point = [m + d / 2 - a * lean / 2 for m, d, a in zip(middle, move, aside)]
        turns = degrees(*zip(*way))
        return box | {"from": start, "to": end, "faces": {swap.get(side, side): f for side, f in box["faces"].items()},
                      "rotation": {"origin": [round(v, 3) for v in point], **dict(zip("xyz", turns))}}
    raise AssertionError(f"too far out for a model: {box}")
