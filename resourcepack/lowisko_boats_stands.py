"""Jak złowić Lewiatana: where an angler can fight on a boat and how they run there (Java: lowisko/Footing.java).

The angler sits, but in the fight with a better fish they look at their own double from behind, and it stands (TussleShow.java).
This finds the places for that on every boat, out of its models: a piece of deck near the side, water in front of it, and behind it
enough free space for the eyes: no sail and no cabin between them, the double and the fish.

The places go to lowisko/src/main/resources/miejsca.json. A place is [x, y, z] in blocks as everywhere in lodki.json, the way the
double looks there [x, z], where the eyes are, counted from the double: [behind, beside, above], where beside is negative on the
left, from which side one can see the double from beside: -1 from the left, 1 from the right, 0 from none, and whether one can see it
from the front. The double comes running to its place: `run` is its way over the deck, `after` is how many ticks it waits before, and
`wide` is from where the eyes look at that, if there is such a place farther back; otherwise they go to `eyes` at once. What counts
for a way is how much of it the player really sees: step by step, on their screen, with nothing of the boat before it.

A big fish says something when it is tired (Finale.java), and nobody should see a lantern instead of its mouth. So `views` has a line
for every seat: a digit for each 5 degrees, from the bow to the left all around, that tells how much of what one sees there the boat
hides with everything fitted to it, from 0 for nothing to 9.

Run it alone after a change of a boat (python3 resourcepack/lowisko_boats_stands.py, about half a minute); BoatLookTest tells when the
models are newer than the places. With names of boats behind it, it only prints theirs.
"""
import importlib
import glob
import heapq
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

# The way on which the double comes running: blocks on which one likes to see it, with how many one sees that it runs, and the least.
LONG, SEEN, SHORT = 3.8, 1.8, 1.1
DOWNHILL = .8
# How high a step may be and how much of the ground around a foot has to be there; with the second pair it leaps where there is no
# good way without that, and so much worse such a way is.
STEPS, LEAPS = ((.56, .62), (1.25, .3)), .5
# What makes a way worse: every block up or down, every radian of a corner, to come from ahead, and to begin where the eyes look.
STAIRS, CORNER, AHEAD, POPS = 1.5, .5, .03, 2
# A foot over the water looks as if it ran beside the boat: how much of what is around its feet may be water, and what every block
# with more of it is worth.
RIM, WET = .25, 4
# From where the eyes see it run, the best one first: times what `eyes` is behind and beside, and blocks higher.
WIDE = ((1.55, 1.35, .5), (1.4, 1.2, .4), (1.25, 1.1, .3))
# Ticks in which they fly there and on to `eyes`; when the double begins to run, its blocks in a tick and in how many it stops.
# TussleShow.java, Runup.java.
OUT, ON, BEGINS, FAST, BRAKES = 12, 14, 4, 4.5 * .9375 / 16, 7
# So many ticks later the game of the player shows where the eyes and the double are. Lens.java, Twin.java.
LATE_EYES, LATE = 3.5, 2
# So many ticks it may wait before, until the eyes are far enough out to see it run, and by when it has to be there: a little before
# the first order, see OPENING in Tussle.java. What a tick counts that it waits.
WAITS, THERE, PATIENCE = range(0, 13, 2), 27, .03
LOOKS = np.arange(BEGINS, THERE + LATE, .5)
# How the eyes look: degrees to the side where the double is, and how far down; see `eyes` and `down` in TussleShow.java.
INWARD, HIGH, DOWNWARD = 8, 10, (10, 27)
# What a wide screen shows beside the middle of the picture and above and below it, for every block that something is away.
PICTURE = 1.24, .7
# Blocks between the eyes and the double that runs past them: the least, how many are good, and what every one less is worth.
APART, ROOM, CROWDED = .75, 1.7, 1.2
# A way that is worth so much is good. Where the best place has none, so many other places are tried that are not worse by more than
# this, and so much a way counts against what one sees from there.
GOOD, TRIED, WORSE, FOR_THE_WAY = 4.5, 12, 2.5, .5

# The eyes over a seat, and what they look at: a big head with its words over it, in degrees to the side and up, before `NOSE` blocks.
SITS, NOSE = 1.02, 3.4
BESIDES, HEIGHTS, TURNS = range(-9, 10, 3), range(-8, 17, 4), range(0, 360, 5)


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


def shape(ship, without=()):
    """The boat with everything that can be fitted to it, and its sails where the wind swings them.

    :param without: pieces that move like this are left out
    """
    unit = ship.unit
    space = Shape(ship.length * unit, ship.width * unit)
    hull = ship.parts[0]
    boxes = [(part, box) for part in ship.parts for box in part.elements(unit)]
    for name in ship.fitted:
        for _, thing, size, at in ship.fitted[name][-1:]:
            joint = [hull.joint[i] - at[i] for i in range(3)]
            boxes += [(hull, box) for box in thing.elements(size, unit, joint)]
    for part, box in boxes:
        if part.motion in without:
            continue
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
    rows = []
    decks = Decks(shape(ship, LOOSE), shape(ship, MOVES))
    for _, places in sorted(found.items()):
        best = None
        for points, at, angle, eyes, side, front in others(places):
            feet = [round(float(v), 2) for v in ground(space, *at, angle)]
            worth, way, after, wide = runs(space, decks, (float(at[0]), float(feet[1]), float(at[2])), angle, eyes,
                                           [v * ship.unit for v in ship.seats[0]])
            points += FOR_THE_WAY * min(worth, GOOD)
            if best is None or points > best[0]:
                best = points, {"at": feet, "way": [round(math.sin(angle), 3), round(-math.cos(angle), 3)], "eyes": list(eyes),
                                "beside": side, "front": front, "wide": wide and [round(v, 2) for v in wide],
                                "after": after, "run": [[round(v, 2) for v in point] for point in way]}
            if worth >= GOOD:
                break
        rows.append(best[1])
    return rows


def others(places):
    """The best place of one side of a boat, and the next ones that are not almost the same."""
    places.sort(key=lambda place: -place[0])
    taken = []
    for place in places:
        if place[0] < places[0][0] - WORSE or len(taken) == TRIED:
            break
        if all(math.dist(place[1], one[1]) > .45 or place[2] != one[2] for one in taken):
            taken.append(place)
            yield place


# Nothing to run on: an oar and whatever else moves, and what is as narrow as a rail.
LOOSE = ("OAR_LEFT", "OAR_RIGHT", "RUDDER")
MOVES = LOOSE + ("SAIL", "WHEEL", "SCREW", "FLAG", "RADAR", "FOAM")
TREAD = np.array([[(dx, h, dz) for h in (-.25, -.15, -.05, .05, .15)] for dx, dz in round_about(.3, .1)])
AROUND = np.array([(.45 * math.cos(turn), h, .45 * math.sin(turn)) for turn in np.arange(16) * math.pi / 8 for h in np.arange(-1.2, .6, CELL)])
RUNNER = np.array([(dx, h, dz) for dx, dz in round_about(.18, .09) for h in np.arange(.6, 1.8, CELL)])


class Decks:
    """Where on a boat somebody who runs can put a foot, remembered for all the places on it."""

    def __init__(self, space, deck):
        self.space, self.deck, self.known, self.wet = space, deck, {}, {}

    def floors(self, x, z):
        """Heights there, each with how much of the ground around a foot is there, too."""
        key = round(x / CELL * 4), round(z / CELL * 4)
        if key not in self.known:
            self.known[key] = list(self.look(x, z))
        return self.known[key]

    def look(self, x, z):
        at, good = self.deck.index([x, 0, z])
        if not good:
            return
        column = self.deck.full[at[0], :, at[2]]
        for i in np.nonzero(column[:-1] & ~column[1:])[0]:
            y = float(self.deck.low[1] + (i + 1) * CELL)
            if .1 < y < 3.7 and not self.space.has(RUNNER + (x, y, z)).any():
                yield y, self.deck.has(TREAD + (x, y, z)).any(1).mean()

    def rim(self, x, y, z):
        """How much a cell is over the water beside the boat."""
        key = round(x / CELL * 4), round(y / CELL), round(z / CELL * 4)
        if key not in self.wet:
            boat = self.deck.has(AROUND + (x, y, z))
            self.wet[key] = WET * max(0, 1 - boat.reshape(16, -1).any(1).mean() - RIM)
        return self.wet[key]


class Floor:
    """The deck around a place, as far as one can run there from it."""

    def __init__(self, decks, place, uphill, broad):
        self.decks, self.start, self.uphill, self.broad = decks, place, uphill, broad
        self.steps = {(0, 0): (0, place[1], None)}
        queue = [(0, 0, (0, 0))]
        while queue:
            cost, far, key = heapq.heappop(queue)
            if cost > self.steps[key][0] or far > LONG:
                continue
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)):
                to = key[0] + dx, key[1] + dz
                height = self.near(to, self.steps[key][1])
                if height is None:
                    continue
                step = math.hypot(dx, dz) * CELL
                worse = cost + step * (1 + self.rim(to, height)) + STAIRS * abs(height - self.steps[key][1])
                if to not in self.steps or worse < self.steps[to][0] - 1e-9:
                    self.steps[to] = worse, height, key
                    heapq.heappush(queue, (worse, far + step, to))

    def near(self, key, height):
        """The height on which one goes on in a cell, coming from another height."""
        floors = self.decks.floors(self.start[0] + key[0] * CELL, self.start[2] + key[1] * CELL)
        fit = [y for y, broad in floors if broad >= self.broad and -self.uphill <= y - height <= DOWNHILL]
        return min(fit, key=lambda y: abs(y - height), default=None)

    def rim(self, key, height):
        return self.decks.rim(self.start[0] + key[0] * CELL, height, self.start[2] + key[1] * CELL)

    def straight(self, a, b):
        """The heights from one cell to another and what that costs, or nothing if one cannot run straight there."""
        count = max(1, max(abs(b[0] - a[0]), abs(b[1] - a[1])))
        step = math.hypot(b[0] - a[0], b[1] - a[1]) * CELL / count
        heights, cost = [self.steps[a][1]], 0
        for i in range(1, count + 1):
            key = round(a[0] + (b[0] - a[0]) * i / count), round(a[1] + (b[1] - a[1]) * i / count)
            height = self.near(key, heights[-1])
            if height is None:
                return None
            cost += step * (1 + self.rim(key, height)) + STAIRS * abs(height - heights[-1])
            heights.append(height)
        return heights, cost

    def way(self, key):
        """Corners and heights from the place to a cell, with as few corners as there have to be."""
        cells = [key]
        while cells[-1] != (0, 0):
            cells.append(self.steps[cells[-1]][2])
        cells.reverse()
        corners, heights, i = [cells[0]], [self.steps[cells[0]][1]], 0
        while i < len(cells) - 1:
            for j in range(len(cells) - 1, i, -1):
                between = self.straight(cells[i], cells[j])
                if between and between[1] < self.steps[cells[j]][0] - self.steps[cells[i]][0] + .1 or j == i + 1:
                    heights += between[0][1:] if between else [self.steps[cells[j]][1]]
                    corners.append(cells[j])
                    i = j
                    break
        return corners, heights

    def water(self, corners, heights):
        """What it costs that a way goes along the edge."""
        cells = [corners[0]]
        for a, b in zip(corners, corners[1:]):
            count = max(1, max(abs(b[0] - a[0]), abs(b[1] - a[1])))
            cells += [(round(a[0] + (b[0] - a[0]) * i / count), round(a[1] + (b[1] - a[1]) * i / count)) for i in range(1, count + 1)]
        return CELL * sum(self.rim(key, height) for key, height in zip(cells, heights))


def soft(t):
    t = np.clip(t, 0, 1)
    return t * t * (3 - 2 * t)


class Sight:
    """What the player sees while their eyes fly out of their head: where they are in every one of LOOKS and how they look."""

    def __init__(self, space, head, wide, rest, ahead, beside):
        self.space, self.ahead = space, ahead
        ticks = np.maximum(0, LOOKS - LATE_EYES)[:, None]
        if wide is None:
            self.eyes = head + (rest - head) * soft(ticks / (OUT + 4))
        else:
            self.eyes = head + (wide - head) * soft(ticks / OUT) + (rest - wide) * soft((ticks - OUT) / ON)
        turn = -math.copysign(math.radians(INWARD), beside)
        self.along = ahead * math.cos(turn) + np.array([-ahead[2], 0, ahead[0]]) * math.sin(turn)
        self.down = np.radians(np.clip(np.degrees(np.arctan2(self.eyes[:, 1], FISH + EYES[0][0])) - HIGH, *DOWNWARD))

    def shows(self, points):
        """Which points are inside the picture; there is one for every look."""
        way = points - self.eyes
        front, side = way @ self.along, abs(way @ (-self.along[2], 0, self.along[0]))
        far = front * np.cos(self.down) - way[:, 1] * np.sin(self.down)
        high = abs(way[:, 1] * np.cos(self.down) + front * np.sin(self.down))
        return (far > .15) & (side < far * PICTURE[0]) & (high < far * PICTURE[1])

    def free(self, points):
        """Between which points and the eyes there is nothing of the boat."""
        parts = np.linspace(.04, 1, 64)[:, None, None]
        return ~self.space.has(self.eyes + (points - self.eyes) * parts).any(0)

    def pops(self, begin, after):
        """Whether somebody who is suddenly there would be in the middle of the picture; it goes down a little to the water."""
        way = np.array(begin) + (0, 1, 0) - self.eyes[2 * after]
        far = way @ self.ahead
        aside = abs(way @ (-self.ahead[2], 0, self.ahead[0]))
        return far > .3 and aside < far * 1.25 and -way[1] < far * 1.2

    def run(self, line, after):
        """The double on its way in the eyes: how near it comes to them, and a function for the blocks on which they see all of it."""
        points = np.array(line)
        far = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(points[:, [0, 2]], axis=0), axis=1))])
        left = np.clip(lasts(far[-1]) - (LOOKS - BEGINS - after - LATE), 0, lasts(far[-1]))
        done = far[-1] - np.where(left < BRAKES, FAST * left ** 2 / (2 * BRAKES), FAST * (left - BRAKES / 2))
        body = np.stack([np.interp(done, far, points[:, k]) for k in range(3)], 1)
        way = body - self.eyes
        front, side = way @ self.ahead, abs(way @ (-self.ahead[2], 0, self.ahead[0]))
        there = LOOKS >= BEGINS + after
        near = np.hypot(front, side)[there & (front > .1) & (side < front * 1.3 + .4)].min(initial=9)

        def seen():
            steps, blocks = np.diff(done, prepend=0), 0
            for high in (HEAD, CHEST, HIPS):
                part = body + (0, high, 0)
                blocks += steps[self.shows(part) & self.free(part)].sum() / 3
            return blocks

        return near, seen


def lasts(long):
    """Ticks from the first step of a way that long until the double stands, see Runup.java."""
    stop = FAST * BRAKES / 2
    return BRAKES + (long - stop) / FAST if long > stop else math.sqrt(2 * long * BRAKES / FAST)


def runs(space, decks, place, angle, eyes, seat):
    """How the double comes to its place, as good as it can be there: (how good, its way, after how long, from where the eyes see it)."""
    feet = np.array(place, float)
    ahead, right = np.array([math.sin(angle), 0, -math.cos(angle)]), np.array([math.cos(angle), 0, math.sin(angle)])
    rest = feet - ahead * eyes[0] + right * eyes[1] + (0, eyes[2], 0)
    wide = None
    for behind, beside, above in WIDE:
        at = eyes[0] * behind, eyes[1] * beside, eyes[2] + above
        eye = feet - ahead * at[0] + right * at[1] + (0, at[2], 0)
        must = [Way.around(eye), ray(eye, rest)] + [ray(eye, feet - ahead * far + (0, h, 0)) for far in (0, 1, 2) for h in (HEAD, HIPS)]
        if not space.has(np.concatenate(must)).any():
            wide = eye, at
            break
    sight = Sight(space, np.array([seat[0], seat[1] + 1.02, seat[2]]), wide and wide[0], rest, ahead, eyes[1])
    worth, way, after = -9, [], 0
    for leaps, (uphill, broad) in enumerate(STEPS):
        found = best_way(Floor(decks, place, uphill, broad), place, ahead, sight)
        if found and found[0] - LEAPS * leaps > worth:
            worth, way, after = found[0] - LEAPS * leaps, found[1], found[2]
        if worth >= GOOD:
            break
    return worth, way, after, wide and wide[1]


def worth_of(long):
    """What it is worth to see somebody run so far. One step is hardly noticed, so the first blocks count most."""
    return min(long, LONG) + 2 * min(long, SEEN)


def best_way(floor, place, ahead, sight):
    """The best way over this floor: (what it is worth, its points, after how long the double begins), or nothing."""
    best = None
    for key, (cost, _, _) in sorted(floor.steps.items(), key=lambda step: -step[1][0]):
        # The way as it is can only be worse than this, and all that come now are shorter.
        if cost < SHORT or best and worth_of(cost) <= best[0]:
            break
        if key[0] % 2 or key[1] % 2:
            continue
        corners, heights = floor.way(key)
        points = [np.array([place[0] + x * CELL, 0, place[2] + z * CELL]) for x, z in corners]
        legs = [b - a for a, b in zip(points, points[1:])]
        long = sum(np.linalg.norm(leg) for leg in legs)
        if long < SHORT:
            continue
        bends = sum(math.acos(max(-1, min(1, a @ b / np.linalg.norm(a) / np.linalg.norm(b)))) for a, b in zip(legs, legs[1:]))
        front = math.degrees(math.acos(max(-1, min(1, -(legs[0] @ ahead) / np.linalg.norm(legs[0])))))
        good = -STAIRS * .5 * sum(abs(b - a) for a, b in zip(heights, heights[1:])) - CORNER * bends - AHEAD * max(0, front - 60)
        if best and good + worth_of(long) <= best[0]:
            continue
        good -= .5 * floor.water(corners, heights)
        if best and good + worth_of(long) <= best[0]:
            continue
        line = along(points, heights, place[1])
        for after in WAITS:
            if after and BEGINS + after + lasts(long) > THERE:
                break
            near, seen = sight.run(line, after)
            worth = good - PATIENCE * after - (POPS if sight.pops(line[0], after) else 0) - CROWDED * max(0, ROOM - near)
            if near < APART or best and worth + worth_of(long) <= best[0]:
                continue
            worth += worth_of(seen())
            if best is None or worth > best[0]:
                best = worth, line, after
    return best


def along(points, heights, last):
    """The way as points .3 blocks from each other; it goes up a little before a step and down a little after it."""
    lengths = [0]
    for a, b in zip(points, points[1:]):
        lengths.append(lengths[-1] + float(np.linalg.norm(b - a)))
    where = np.linspace(0, lengths[-1], len(heights))
    high = np.array([max(h for w, h in zip(where, heights) if abs(w - at) <= .2) for at in where])
    high = np.array([np.mean([h for w, h in zip(where, high) if abs(w - at) <= .25]) for at in where])
    high += (last - high[0]) * np.clip(1 - where / .5, 0, 1)
    out = []
    for far in np.linspace(0, lengths[-1], max(2, round(lengths[-1] / .3) + 1)):
        i = max(1, next((i for i, long in enumerate(lengths) if long >= far - 1e-9), len(lengths) - 1))
        part = (far - lengths[i - 1]) / max(1e-9, lengths[i] - lengths[i - 1])
        at = points[i - 1] + (points[i] - points[i - 1]) * part
        out.append((float(at[0]), float(np.interp(far, where, high)), float(at[2])))
    return out[::-1]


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
                            found.setdefault(sector, []).append((points, (place, y, z), angle, good[1], good[2], good[3]))
    return found


def ground(space, x, y, z, angle):
    """The same place, exactly as high as what is under the soles there."""
    under = [space.top(x + math.sin(angle) * far + math.cos(angle) * side, y, z - math.cos(angle) * far + math.sin(angle) * side)
             for far in (-.3, 0, .3) for side in (-.15, .15)]
    under = sorted(one for one in under if one is not None)
    return x, under[len(under) // 2] if under else y, z


def views(ship):
    """How much of the boat somebody has before them on every seat, see above."""
    boxes = shape(ship).boxes
    ways = np.array([[-math.sin(a) * math.cos(e), math.sin(e), -math.cos(a) * math.cos(e)]
                     for a, e in ((math.radians(turn + side), math.radians(up)) for turn in TURNS for side in BESIDES for up in HEIGHTS)])
    lines = []
    for seat in ship.seats:
        eye = np.array([v * ship.unit for v in seat]) + (0, SITS, 0)
        met = np.zeros(len(ways), bool)
        for corners in boxes:
            met |= meets(eye, ways, np.asarray(corners))
        lines.append("".join(str(min(9, round(9 * share))) for share in met.reshape(len(TURNS), -1).mean(1)))
    return lines


def meets(eye, ways, corners):
    """Which looks from the eyes meet a box, given by its eight corners, before they are so long."""
    sides = np.array([corners[1 << k] - corners[0] for k in range(3)])
    size = (sides ** 2).sum(1)
    if (size < 1e-9).sum() > 1:
        return False
    # A plate has no thickness, but the looks have to go in and out of it.
    flat = np.array([np.cross(sides[k - 2], sides[k - 1]) for k in range(3)])
    axes = np.array([sides[k] / size[k] if size[k] >= 1e-9 else flat[k] / np.linalg.norm(flat[k]) * 1e4 for k in range(3)])
    start, step = axes @ (eye - corners[0]), ways @ axes.T
    step = np.where(abs(step) < 1e-9, 1e-9, step)
    a, b = -start / step, (1 - start) / step
    return np.maximum(np.minimum(a, b).max(1), .05) <= np.minimum(np.maximum(a, b).min(1), NOSE)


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
    return ship.name, find(ship), views(ship)


if __name__ == "__main__":
    wanted = sys.argv[1:]
    with multiprocessing.Pool() as pool:
        found = list(pool.imap(one, [which for which in ships() if not wanted or which[1] in wanted]))
    for name, rows, _ in found:
        print(f"{name:10} {len(rows)} places", *rows if wanted else (), sep="\n    ")
    if not wanted:
        table = {name: {"print": print_of(name), "views": lines, "places": rows} for name, rows, lines in found}
        file = os.path.join(lowisko_boats.HERE, "..", "lowisko", "src", "main", "resources", "miejsca.json")
        with open(file, "w", encoding="utf-8") as f:
            f.write("{\n" + ",\n".join(f'"{name}": ' + json.dumps(row) for name, row in table.items()) + "\n}\n")
