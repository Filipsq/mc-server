"""Wielkie Łowisko: where an angler can fight on a boat (Java: lowisko/Footing.java).

The angler sits, but in the fight with a better fish they look at their own double from behind, and it stands (TussleShow.java).
This finds the places for that on every boat, out of its models: a piece of deck near the side, water in front of it, and behind it
enough free space for the eyes: no sail and no cabin between them, the double and the fish.

The places go to lowisko/src/main/resources/miejsca.json. A place is [x, y, z] in blocks as everywhere in lodki.json, the way the
double looks there [x, z], where the eyes are, counted from the double: [behind, beside, above], where beside is negative on the
left, from which side one can see the double from beside: -1 from the left, 1 from the right, 0 from none, and whether one can see it
from the front.

Run it alone after a change of a boat (python3 resourcepack/lowisko_boats_stands.py, about 25 seconds); BoatLookTest tells when the
models are newer than the places. With names of boats behind it, it only prints theirs.
"""
import importlib
import glob
import json
import math
import multiprocessing
import os
import sys
import zlib

import numpy as np

import lowisko_boats
import lowisko_smooth as smooth

CELL = .1
# Beside the boat, below the water and above the deck there is still something to look at.
SPARE, DOWN, UP = 3.6, .6, 6.4
STEP = .2  # between two places that are tried
WAYS = 16  # directions
HEAD, CHEST, HIPS = 1.62, 1.15, .8
TALL = 1.9
# Where the eyes are, the best one first; the first is that of TussleShow.java.
EYES = ((3, 1.5, 2.4), (3.5, 1.2, 2.9), (2.7, 1.9, 2.4), (2.6, 1.1, 2.7), (3.9, 1.7, 3.5), (2.2, 1.5, 2.3), (2.1, 1, 2.9))
# From beside, see TussleShow.java.
BESIDE = (1.3, 3.4, 1.7)
# From the front, when the fish is caught; the last two are the middle of the fish and its card. See TussleShow.java, too.
FRONT, SHOWN, CARD = (3.3, 1.6, 1.35), (.35, 1.4, 1.75), (.35, 3, 1.4)
FISH = 4.6  # blocks from the double to the fish
RUN = 2.4
LESS = 2  # points of all that there is to see may be missing
ENDING = 3  # points for a place where the caught fish can be shown from the front
# Where the fish mostly is: blocks behind that place, to its side and above the water; each of them is worth so much.
BODY_OF_FISH = ((0, 0, .1), (0, -.8, .2), (0, .8, .2), (0, 0, .9), (1, 0, .1), (1, -.8, .2), (1, .8, .2))
CLEAR = 1.2
SECTORS = 8


class Shape:
    """Which small cells of the space around a boat are full."""

    def __init__(self, length, width):
        self.low = np.array([-width / 2 - SPARE, -DOWN, -length / 2 - SPARE])
        high = np.array([width / 2 + SPARE, UP, length / 2 + SPARE])
        self.full = np.zeros(np.ceil((high - self.low) / CELL).astype(int) + 1, bool)
        self.boxes = []

    def index(self, points):
        """The cells of some points, and which of the points are inside."""
        at = np.floor((np.asarray(points) - self.low) / CELL + 1e-9).astype(int)
        good = ((at >= 0) & (at < self.full.shape)).all(-1)
        return np.where(good[..., None], at, 0), good

    def has(self, points):
        at, good = self.index(points)
        return self.full[at[..., 0], at[..., 1], at[..., 2]] & good

    def box(self, corners):
        """One box, by its eight corners as smooth.corners gives them."""
        c = np.asarray(corners)
        self.boxes.append(c)
        sides = [c[1 << k] - c[0] for k in range(3)]
        along = [np.linspace(0, 1, int(np.linalg.norm(side) / (CELL * .6)) + 2) for side in sides]
        a, b, d = np.meshgrid(*along, indexing="ij")
        points = c[0] + a[..., None] * sides[0] + b[..., None] * sides[1] + d[..., None] * sides[2]
        at, good = self.index(points.reshape(-1, 3))
        at = at[good]
        self.full[at[:, 0], at[:, 1], at[:, 2]] = True


    def top(self, x, y, z):
        """How high the ground exactly is there, near a height."""
        best = None
        for c in self.boxes:
            if not (c.min(0) - .01 <= (x, y + .15, z)).all() or not ((x, y - .3, z) <= c.max(0) + .01).all():
                continue
            # In the axes of the box, the way straight up goes in and out between its sides.
            low, high = -9, 9
            for k in range(3):
                side = c[1 << k] - c[0]
                size = side @ side
                if size < 1e-9:
                    continue
                start, step = ((x, y, z) - c[0]) @ side / size, side[1] / size
                if abs(step) < 1e-9:
                    if not 0 <= start <= 1:
                        low = 99
                    continue
                a, b = sorted((-start / step, (1 - start) / step))
                low, high = max(low, a), min(high, b)
            if low <= high and -.3 < high < .06 and (best is None or y + high > best):
                best = y + high
        return best


def shape(ship):
    """The boat with everything that can be fitted to it, and its sails where the wind swings them."""
    unit = ship.unit
    space = Shape(ship.length * unit, ship.width * unit)
    hull = ship.parts[0]
    boxes = [(part, box) for part in ship.parts for box in part.elements(unit)]
    for name in ship.fitted:
        for _, thing, size, at in ship.fitted[name][-1:]:
            joint = [hull.joint[i] - at[i] for i in range(3)]
            boxes += [(hull, box) for box in thing.elements(size, unit, joint)]
    for part, box in boxes:
        points = (np.array(smooth.corners(box)) - 8) * unit
        turns = {"SAIL": (-9, 0, 9), "RADAR": (0, 45, 90, 135)}.get(part.motion, (0,))
        for turn in turns:
            s, c = math.sin(math.radians(turn)), math.cos(math.radians(turn))
            turned = points @ np.array([[c, 0, -s], [0, 1, 0], [s, 0, c]])
            space.box(turned + np.array(part.joint) * unit)
    return space


def ray(a, b):
    """Points from one place to another."""
    a, b = np.asarray(a, float), np.asarray(b, float)
    count = int(np.linalg.norm(b - a) / (CELL * .8)) + 2
    return a + np.linspace(0, 1, count)[:, None] * (b - a)


def round_about(radius, step=CELL):
    n = int(radius / step)
    return np.array([(x * step, z * step) for x in range(-n, n + 1) for z in range(-n, n + 1) if math.hypot(x, z) * step <= radius + 1e-6])


SOLE, BODY = round_about(.45, .15), round_about(.22)


def decks(space, x, z):
    """Heights on which somebody can stand there, with the share of the ground around that is as high."""
    at, _ = space.index([x, 0, z])
    column = space.full[at[0], :, at[2]]
    tall = int(TALL / CELL)
    for i in np.nonzero(column[:-1] & ~column[1:])[0]:
        y = space.low[1] + (i + 1) * CELL
        if y < .1 or y > 3.4 or column[i + 1:i + 1 + tall].any():
            continue
        body = np.array([(x + dx, y + h, z + dz) for dx, dz in BODY for h in np.arange(.4, TALL, CELL)])
        if space.has(body).any():
            continue
        flat = 0
        for dx, dz in SOLE:
            under = space.has([(x + dx, y + h, z + dz) for h in (-.15, -.05)]).any()
            flat += under and not space.has([(x + dx, y + h, z + dz) for h in (.15, .25)]).any()
        yield y, flat / len(SOLE)


class Way:
    """Everything that has to be free for somebody who stands at (0, y, 0) and looks in one direction, as one list of points."""

    def __init__(self, angle, y):
        ahead = np.array([math.sin(angle), 0, -math.cos(angle)])
        right = np.array([math.cos(angle), 0, math.sin(angle)])
        feet, water = np.array([0, y, 0]), ahead * FISH
        # Where the boat ends in front of the feet: slices of it, each a little farther away.
        heights = np.arange(-.1, y + .3, CELL)
        self.far = np.arange(0, 7, .1)
        self.edge = np.array([[ahead * far + right * side + (0, h, 0) for side in (-.3, 0, .3) for h in heights] for far in self.far])
        # Nothing in front of the hands and the rod.
        self.arms = np.array([feet + ahead * far + right * side + (0, h, 0)
                              for far in np.arange(.3, 1.8, .15) for side in (-.3, 0, .3) for h in np.arange(1, 2.4, .15)])
        self.goals = [(water + ahead * far + right * side + (0, h, 0), CLEAR) for far, side, h in BODY_OF_FISH]
        self.goals += [(water + (0, 2.2, 0), 1), (water - right * RUN, 1.5), (water + right * RUN, 1.5),
                      (feet + (0, HIPS, 0), 1), (feet + (0, .3, 0), .5), (feet + ahead * 1.3 + (0, 2.2, 0), 1)]
        self.views = []
        for n, (behind, beside, above) in enumerate(EYES):
            for side in (1, -1):
                eye = feet - ahead * behind + right * beside * side + (0, above, 0)
                must = [self.around(eye)] + [ray(eye, feet + right * w + (0, h, 0)) for w, h in ((0, HEAD), (0, CHEST), (-.3, HEAD), (.3, HEAD))]
                self.views.append((n, (behind, beside * side, above), np.concatenate(must), Rays(eye, [goal for goal, _ in self.goals])))
        self.sides = []
        for side in (1, -1):
            eye = feet - ahead * BESIDE[0] + right * BESIDE[1] * side + (0, BESIDE[2], 0)
            rays = [ray(eye, goal)[:-3] for goal in (feet + (0, HEAD, 0), feet + (0, HIPS, 0), feet + ahead * 1.2 + (0, 1.7, 0), water + (0, .2, 0))]
            self.sides.append((side, np.concatenate([self.around(eye)] + rays)))
        self.worth = np.array([worth for _, worth in self.goals])
        self.whole = self.worth.sum()
        self.fronts = {}
        for side in (1, -1):
            eye, fish, card = (feet + ahead * a + right * b * side + (0, c, 0) for a, b, c in (FRONT, SHOWN, CARD))
            seen = [feet + (0, HEAD, 0), feet + (0, HIPS, 0), feet - right * .3 + (0, CHEST, 0), feet + right * .3 + (0, CHEST, 0), fish, card]
            self.fronts[side] = np.concatenate([self.around(eye)] + [ray(eye, goal)[:-3] for goal in seen])

    @staticmethod
    def around(eye):
        return np.array([eye + (dx, h, dz) for dx, dz in round_about(.4, .2) for h in (-.3, 0, .3)])

    def look(self, space, x, z, less):
        """How good it is from a place on the boat if so much may be hidden: (points, eyes, side, front), or nothing."""
        here = np.array([x, 0, z])
        if space.has(self.arms + here).any():
            return None
        under = self.far[space.has(self.edge + here).any(1)]
        edge = under[-1] if len(under) else 0
        if edge > 1.5:
            return None
        best = None
        for n, eyes, must, rays in self.views:
            if best and self.whole - n * .35 - edge * .9 <= best[0] or space.has(must + here).any():
                continue
            seen = self.worth[rays.free(space, here)].sum()
            points = seen - n * .35 - edge * .9
            if seen >= self.whole - less and (best is None or points > best[0]):
                best = points, eyes
        if best is None:
            return None
        sides = [side for side, points in self.sides if not space.has(points + here).any()]
        beside = 0 if not sides else max(sides, key=lambda side: side * best[1][1])
        front = not space.has(self.fronts[1 if best[1][1] > 0 else -1] + here).any()
        return best[0] + (.6 if beside else 0) + (ENDING if front else 0), best[1], beside, front


class Rays:
    """Some ways from the eyes to what they want to see."""

    def __init__(self, eye, goals):
        rays = [ray(eye, goal)[:-3] for goal in goals]
        self.points = np.concatenate(rays)
        self.begins = np.cumsum([0] + [len(one) for one in rays[:-1]])

    def free(self, space, here):
        return ~np.logical_or.reduceat(space.has(self.points + here), self.begins)


def find(ship):
    """The best place for every direction in which one can fight on this boat; where the fish is never seen well, a worse one."""
    space = shape(ship)
    found = search(ship, space, LESS)
    if len(found) < SECTORS:
        found = {**search(ship, space, 2 * LESS + CLEAR), **found}
    return [{"at": [round(float(v), 2) for v in ground(space, *at, angle)], "way": [round(math.sin(angle), 3), round(-math.cos(angle), 3)],
             "eyes": list(eyes), "beside": side, "front": front} for _, (points, at, angle, eyes, side, front) in sorted(found.items())]


def search(ship, space, less):
    ways = {}
    long, wide = ship.length * ship.unit / 2, ship.width * ship.unit / 2
    found = {}
    for x in np.arange(0, wide, STEP):
        for z in np.arange(-long, long + .01, STEP):
            for place in {x, -x}:
                for y, flat in decks(space, place, z):
                    if flat < .6:
                        continue
                    for k in range(WAYS):
                        angle = 2 * math.pi * k / WAYS
                        key = k, round(y / CELL)
                        if key not in ways:
                            ways[key] = Way(angle, y)
                        good = ways[key].look(space, place, z, less)
                        if good:
                            points = good[0] + flat * 6 - max(0, y - 1.6) * .8
                            sector = round(k / WAYS * SECTORS) % SECTORS
                            if sector not in found or points > found[sector][0]:
                                found[sector] = points, (place, y, z), angle, good[1], good[2], good[3]
    return found


def ground(space, x, y, z, angle):
    """The same place, exactly as high as what is under the soles there."""
    under = [space.top(x + math.sin(angle) * far + math.cos(angle) * side, y, z - math.cos(angle) * far + math.sin(angle) * side)
             for far in (-.3, 0, .3) for side in (-.15, .15)]
    under = sorted(one for one in under if one is not None)
    return x, under[len(under) // 2] if under else y, z


def print_of(name):
    """What tells whether the models of a boat have changed since."""
    files = sorted(glob.glob(os.path.join(lowisko_boats.HERE, "pack", "assets", "mchosting", "models", "item", "lowisko", f"lodka_{name}_*.json")))
    seen = 0
    for file in files:
        with open(file, "rb") as f:
            seen = zlib.crc32(f.read(), seen)
    return seen


def ships():
    for fleet in lowisko_boats.FLEETS:
        for sculpt in importlib.import_module(f"lowisko_boats_{fleet}").SHIPS:
            yield fleet, sculpt.__name__


def one(which):
    fleet, name = which
    ship = getattr(importlib.import_module(f"lowisko_boats_{fleet}"), name)()
    return ship.name, find(ship)


if __name__ == "__main__":
    wanted = sys.argv[1:]
    with multiprocessing.Pool() as pool:
        found = dict(pool.imap(one, [which for which in ships() if not wanted or which[1] in wanted]))
    for name, rows in found.items():
        print(f"{name:10} {len(rows)} places", *rows if wanted else (), sep="\n    ")
    if not wanted:
        table = {name: {"print": print_of(name), "places": rows} for name, rows in found.items()}
        file = os.path.join(lowisko_boats.HERE, "..", "lowisko", "src", "main", "resources", "miejsca.json")
        with open(file, "w", encoding="utf-8") as f:
            f.write("{\n" + ",\n".join(f'"{name}": ' + json.dumps(row) for name, row in table.items()) + "\n}\n")
