"""The eggs of the hatchery as a player sees them from across the square: a handful of flat pictures instead of a few
hundred faces, so that the game does not draw thirty thousand faces for a hundred eggs that are 20 pixels tall.

The front, both sides and the top of an egg are photographed straight on. Each photograph is hung inside the egg several
times, one behind another, and each time only the part of the egg that reaches this far is cut out of it: from any side a
player can see it, the flat pieces together have the shape and the colours of the egg. Nobody sees an egg from behind or from
below, so there is nothing there.

The plugin swaps the models with the distance (Showcase.detail); the models are `mchosting:legendy/daleko/egg<id>`.

    python3 -c "import generator, legendy_eggs_far; legendy_eggs_far.build(generator)"
    python3 legendy_eggs_far.py podglad.png 0 39 99    # the egg and its far model next to each other, from four sides
"""

import json
import math
import os
import sys

import numpy as np
from PIL import Image

EGGS = 100
TEXELS = 2                  # a pixel of the model in a photograph, as in the picture of the shell
FIELD = 28                  # the photographed square, in pixels of the model
LEVELS = 7                  # how often a photograph is hung at most
NEAR_ENOUGH = .8            # pieces of the egg this close to a hung photograph (in pixels, on average) need no other one
CUTS = 4                    # rectangles cut out of a photograph at one depth at most
SMALL = 8                   # texels of the egg that are not worth a rectangle
GAP = 2                     # texels between two photographs in the picture

HERE = os.path.dirname(os.path.abspath(__file__))
SIDE = {"south": (2, 1), "north": (2, 0), "east": (0, 1), "west": (0, 0), "up": (1, 1), "down": (1, 0)}


class Look:
    """Somebody who looks at the middle of the egg: where right and up are for them, and the way to them."""

    def __init__(self, right, up):
        self.right, self.up = np.array(right, float), np.array(up, float)
        self.to = np.cross(self.right, self.up)

    @staticmethod
    def at(yaw, pitch):
        y, p = math.radians(yaw), math.radians(pitch)
        right = np.array([math.cos(y), 0, -math.sin(y)])
        return Look(right, np.cross([math.sin(y) * math.cos(p), math.sin(p), math.cos(y) * math.cos(p)], right))


# The photographs; the last value is who sees the same outline from behind.
PHOTOS = {"south": (Look((1, 0, 0), (0, 1, 0)), Look((-1, 0, 0), (0, 1, 0))),
          "east": (Look((0, 0, -1), (0, 1, 0)), Look((0, 0, 1), (0, 1, 0))),
          "west": (Look((0, 0, 1), (0, 1, 0)), Look((0, 0, -1), (0, 1, 0))),
          "up": (Look((1, 0, 0), (0, 0, -1)), Look((-1, 0, 0), (0, 0, -1)))}


# ---------------------------------------------------------------------------------------------- the egg


def corners(box, side):
    """The corners of a face around the middle of the cube, in the order in which the game lays the picture on them: its
    upper left, lower left, lower right and upper right."""
    x0, y0, z0 = box["from"]
    x1, y1, z1 = box["to"]
    at = np.array({"down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)],
                   "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)],
                   "north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)],
                   "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
                   "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
                   "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)]}[side], float)
    if "rotation" in box:
        a, origin = math.radians(box["rotation"]["angle"]), np.array(box["rotation"]["origin"], float)
        c, s = math.cos(a), math.sin(a)
        turn = np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]],
                         "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[box["rotation"]["axis"]])
        at = (at - origin) @ turn.T + origin
    return at - 8


def faces(model, picture):
    """Every face of a model with one picture: its corners, the texels on them, the picture."""
    height, width = picture.shape[:2]
    for box in model["elements"]:
        for side, face in box["faces"].items():
            u0, v0, u1, v1 = face["uv"]
            uv = np.array([(u0, v0), (u0, v1), (u1, v1), (u1, v0)], float) * (width / 16, height / 16)
            yield corners(box, side), uv, picture


def photograph(shapes, look, texels, field=FIELD):
    """What {@code look} sees: the colours and how near everything is; nan where there is nothing."""
    n = round(field * texels)
    near, colour = np.full((n, n), -np.inf), np.zeros((n, n, 4), np.uint8)
    for at, uv, picture in shapes:
        if np.cross(at[1] - at[0], at[3] - at[0]) @ look.to <= 1e-6:
            continue
        x, y, z = (at @ look.right + field / 2) * texels, (field / 2 - at @ look.up) * texels, at @ look.to
        x0, x1 = max(int(x.min()), 0), min(math.ceil(x.max()), n)
        y0, y1 = max(int(y.min()), 0), min(math.ceil(y.max()), n)
        if x0 >= x1 or y0 >= y1:
            continue
        px, py = np.meshgrid(np.arange(x0, x1) + .5 - x[0], np.arange(y0, y1) + .5 - y[0])
        ax, ay, bx, by = x[1] - x[0], y[1] - y[0], x[3] - x[0], y[3] - y[0]
        area = ax * by - ay * bx
        a, b = (px * by - py * bx) / area, (py * ax - px * ay) / area
        depth = z[0] + a * (z[1] - z[0]) + b * (z[3] - z[0])
        here = np.s_[y0:y1, x0:x1]
        hit = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (depth > near[here] + 1e-6)
        u = uv[0] + a[hit, None] * (uv[1] - uv[0]) + b[hit, None] * (uv[3] - uv[0])
        seen = picture[np.clip(u[:, 1].astype(int), 0, picture.shape[0] - 1),
                       np.clip(u[:, 0].astype(int), 0, picture.shape[1] - 1)]
        hit[hit] = seen[:, 3] > 25
        near[here][hit] = depth[hit]
        colour[here][hit] = seen[seen[:, 3] > 25]
    near[np.isinf(near)] = np.nan
    return colour, near


# ---------------------------------------------------------------------------------------------- the pieces


def depths(near):
    """Where to hang a photograph so that everything on it is close to its true place: as few depths as will do."""
    values, count = np.unique(near[~np.isnan(near)].round(1), return_counts=True)
    n, best = len(values), None
    weight, first, second = (np.concatenate([[0], np.cumsum(count * values ** k)]) for k in range(3))

    def spread(i, j):
        return second[j] - second[i] - (first[j] - first[i]) ** 2 / (weight[j] - weight[i])

    cost = np.array([[spread(i, j) if i < j else np.inf for j in range(n + 1)] for i in range(n)])
    total, cuts = cost[0].copy(), [[0] * (n + 1)]
    for levels in range(1, LEVELS + 1):
        if levels > 1:
            table = total[:n, None] + cost
            cuts.append(table.argmin(0))
            total = table.min(0)
        best = levels
        if total[n] / weight[n] <= NEAR_ENOUGH ** 2 or levels == n:
            break
    out, j = [], n
    for level in range(best - 1, -1, -1):
        i = cuts[level][j]
        out.append((first[j] - first[i]) / (weight[j] - weight[i]))
        j = i
    return out[::-1]


def largest(gain, free):
    """The rectangle within {@code free} with the most of {@code gain}: (gain, y0, x0, y1, x1)."""
    height, width = free.shape
    summed = np.zeros((height + 1, width + 1))
    summed[1:, 1:] = gain.cumsum(0).cumsum(1)
    open_down = np.zeros(width, int)
    best = (0, 0, 0, 0, 0)
    for y in range(height):
        open_down = np.where(free[y], open_down + 1, 0)
        stack = []
        for x in range(width + 1):
            tall = open_down[x] if x < width else 0
            start = x
            while stack and stack[-1][1] >= tall:
                start, high = stack.pop()
                top = y + 1 - high
                value = summed[y + 1, x] - summed[top, x] - summed[y + 1, start] + summed[top, start]
                if value > best[0]:
                    best = (value, top, start, y + 1, x)
            stack.append((start, tall))
    return best


def pieces(shapes, side):
    """The photograph of one side, cut to the egg, and the pieces of it: (depth, y0, x0, y1, x1) in its texels."""
    look, behind = PHOTOS[side]
    colour, near = photograph(shapes, look, TEXELS)
    # Seen from behind left and right change places.
    far = -photograph(shapes, behind, TEXELS)[1][:, ::-1]
    egg = ~np.isnan(near)
    ys, xs = np.nonzero(egg)
    cut = np.s_[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    levels = np.array(depths(near))
    nearest = np.abs(np.nan_to_num(near)[..., None] - levels).argmin(-1)
    out = []
    for level, depth in enumerate(levels):
        # The egg is here, or it is empty and the photograph shows nothing.
        inside = egg & (nearest >= level) & (depth >= np.nan_to_num(far, nan=-np.inf) - .5)
        free = (inside | ~egg)[cut]
        # What has to be seen at this very depth counts, the rest only fills what is behind it.
        gain = np.where(nearest == level, 1, .15)[cut] * inside[cut]
        for _ in range(CUTS):
            value, y0, x0, y1, x1 = largest(gain, free)
            if value < SMALL:
                break
            gain[y0:y1, x0:x1] = 0
            ys, xs = np.nonzero(egg[cut][y0:y1, x0:x1])
            out.append((depth, y0 + ys.min(), x0 + xs.min(), y0 + ys.max() + 1, x0 + xs.max() + 1))
    return look, colour[cut], (cut[0].start, cut[1].start), out


def filled(picture):
    """Gives the empty texels the colour of their neighbours, so that a picture made smaller has no dark edge."""
    out = picture.copy()
    known = out[..., 3] > 0
    for _ in range(GAP):
        total, count = np.zeros(out.shape[:2] + (3,)), np.zeros(out.shape[:2])
        for axis in (0, 1):
            for step in (1, -1):
                total += np.roll(out[..., :3] * known[..., None], step, axis)
                count += np.roll(known, step, axis)
        new = ~known & (count > 0)
        out[new, :3] = (total[new] / count[new, None]).round()
        known |= new
    return out


def pack(sizes):
    """Lays the photographs on shelves in the smallest picture whose sides are whole sixteens."""
    best = None
    order = sorted(range(len(sizes)), key=lambda i: -sizes[i][0])
    for width in range(32, 161, 16):
        x = y = shelf = 0
        places = {}
        for i in order:
            h, w = sizes[i][0] + GAP, sizes[i][1] + GAP
            if x + w > width:
                x, y, shelf = 0, y + shelf, 0
            places[i], x, shelf = (y, x), x + w, max(shelf, h)
        height = -(-(y + shelf) // 16) * 16
        if max(sizes[i][1] + GAP for i in order) <= width and (best is None or width * height < best[0]):
            best = (width * height, height, width, places)
    return best[1:]


def far(model, picture):
    """The far model of an egg and its picture."""
    shapes = list(faces(model, picture))
    views = {side: pieces(shapes, side) for side in PHOTOS}
    height, width, places = pack([v[1].shape for v in views.values()])
    sheet, boxes = np.zeros((height, width, 4), np.uint8), []
    for (side, (look, photo, (top, left), cuts)), (y, x) in zip(views.items(), (places[i] for i in range(len(views)))):
        sheet[y:y + photo.shape[0], x:x + photo.shape[1]] = photo
        for depth, y0, x0, y1, x1 in cuts:
            low = look.right * ((left + x0) / TEXELS - FIELD / 2) + look.up * (FIELD / 2 - (top + y1) / TEXELS)
            high = look.right * ((left + x1) / TEXELS - FIELD / 2) + look.up * (FIELD / 2 - (top + y0) / TEXELS)
            a, b = low + look.to * depth + 8, high + look.to * depth + 8
            boxes.append({"from": np.minimum(a, b).round(3).tolist(), "to": np.maximum(a, b).round(3).tolist(),
                          "faces": {side: {"texture": "#t", "uv": [round(float(v), 4) for v in (
                              (x + x0) * 16 / width, (y + y0) * 16 / height,
                              (x + x1) * 16 / width, (y + y1) * 16 / height)]}}})
    return boxes, filled(sheet)


# ---------------------------------------------------------------------------------------------- output


def read(g, number):
    item = os.path.join(g.NS, "models", "item", "legendy", "egg%d.json" % number)
    picture = os.path.join(g.NS, "textures", "item", "legendy", "jajka", "egg%d.png" % number)
    with open(item, encoding="utf-8") as f:
        return json.load(f), np.asarray(Image.open(picture).convert("RGBA"))


def make(job):
    """One egg, on its own processor."""
    import generator as g
    number, space = job
    g.NS = space
    boxes, sheet = far(*read(g, number))
    key = "egg%d" % number
    picture = "mchosting:item/legendy/daleko/" + key
    g.save(Image.fromarray(sheet), "textures", "item", "legendy", "daleko", key + ".png")
    g.write_json({"textures": {"t": picture, "particle": picture}, "elements": boxes},
                 "models", "item", "legendy", "daleko", key + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": picture}},
                 "items", "legendy", "daleko", key + ".json")
    return len(boxes), sheet.shape[0] * sheet.shape[1]


def build(g):
    from multiprocessing import Pool
    with Pool() as pool:
        made = pool.map(make, [(number, g.NS) for number in range(EGGS)])
    print("legendy_eggs_far: %d eggs, %d faces and %d texels each on average" % (
        len(made), sum(m[0] for m in made) / len(made), sum(m[1] for m in made) / len(made)))


def preview(file, numbers):
    import generator as g
    rows = []
    for number in numbers:
        model, picture = read(g, number)
        boxes, sheet = far(model, picture)
        print(number, sum(len(b["faces"]) for b in model["elements"]), "->", len(boxes), "faces, picture", sheet.shape)
        shapes, plain = list(faces(model, picture)), list(faces({"elements": boxes}, sheet))
        row = []
        for size in (2, 1.25):          # as large as an egg is on a screen 26 and 42 blocks away
            for look in (Look.at(0, 2), Look.at(35, 2), Look.at(70, 2), Look.at(-30, 35)):
                for shown in (shapes, plain):
                    seen = photograph(shown, look, size * 4)[0]
                    seen = np.where(seen[..., 3:] > 0, seen[..., :3], (40, 44, 52)).astype(float)
                    n = seen.shape[0] // 4
                    small = seen.reshape(n, 4, n, 4, 3).mean((1, 3)).astype(np.uint8)
                    row.append(np.asarray(Image.fromarray(small).resize((168, 168), Image.NEAREST)))
        rows.append(np.concatenate(row, 1))
    Image.fromarray(np.concatenate(rows)).save(file)


if __name__ == "__main__":
    preview(sys.argv[1], [int(n) for n in sys.argv[2:]])
