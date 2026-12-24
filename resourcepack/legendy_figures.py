"""Pictures of the bosses and the enemies of the Legends for the painted windows (the bestiary, the trials, the maps).

The enemies are the models of the pack as they are. A boss is put together from the models of his bones, in a pose the
plugin itself has worked out: legendy_boss_poses.json, written by the test class BossPoseDump (after a change of a boss:
run it again, see there).

Preview of everybody: python3 legendy_figures.py <folder>
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

import render3d

HERE = os.path.dirname(os.path.abspath(__file__))
KEYS = ("king", "avar", "skeld", "crab", "mother", "kragor", "kitsune", "geode", "veyra", "nox")       # RigBoss.KEYS
KEY_LIGHT = np.array([-.48, .62, .62]) / np.linalg.norm([-.48, .62, .62])                                 # seen by the viewer
OVER = 3                                                                                                # samples a pixel, each way

_poses = {}


def _turn(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def moved(faces, turn=np.eye(3), at=(0, 0, 0), size=1.):
    """Faces somewhere else: turned, enlarged, then moved."""
    at = np.array(at, float)
    return [([size * (turn @ c) + at for c in corners], turn @ normal, *rest) for corners, normal, *rest in faces]


def boss(zone, pose="stand", fury=False):
    """A boss facing the viewer, his feet at 0, in model units (he is ``scale`` blocks high for every 16 of them)."""
    if not _poses:
        with open(os.path.join(HERE, "legendy_boss_poses.json"), encoding="utf-8") as f:
            _poses.update(json.load(f))
    key, out = KEYS[zone], []
    for bone, place in _poses[key][pose].items():
        model = render3d.load_model(f"mchosting:item/legendy/{key}{'_fury' if fury else ''}_{bone}")
        out += moved(render3d.faces_of(model, (-8, -8, -8)), _turn(place[3:]), place[:3])
    return out


def foe(index):
    """An ordinary enemy facing the viewer."""
    return render3d.faces_of(render3d.load_model(f"mchosting:item/legendy/foe{index}"), (-8, -8, -8))


def bounds(faces, view):
    points = np.array([view @ p for (a, b, c), *_ in faces for p in (a, b, c, b + c - a)])
    return points.min(0), points.max(0)


def raster(faces, view, unit, origin, width, height):
    """Colour, depth and light of every pixel. ``unit`` pixels for one of the model; ``origin`` is where its 0 lands."""
    color = np.zeros((height, width, 3), np.uint8)
    light = np.zeros((height, width), np.float32)
    depth = np.full((height, width), -1e9, np.float32)
    ox, oy = origin
    clear = []
    for corners, normal, ref, uv, glowing in faces:
        n = view @ normal
        if n[2] <= 1e-6:
            continue
        a3, b3, c3 = (view @ c for c in corners)
        ax, ay = ox + a3[0] * unit, oy - a3[1] * unit
        ux, uy = (b3[0] - a3[0]) * unit, (a3[1] - b3[1]) * unit
        vx, vy = (c3[0] - a3[0]) * unit, (a3[1] - c3[1]) * unit
        det = ux * vy - uy * vx
        if abs(det) < 1e-9:
            continue
        xs, ys = (ax, ax + ux, ax + vx, ax + ux + vx), (ay, ay + uy, ay + vy, ay + uy + vy)
        x0, x1 = max(int(min(xs)), 0), min(int(max(xs)) + 2, width)
        y0, y1 = max(int(min(ys)), 0), min(int(max(ys)) + 2, height)
        if x1 <= x0 or y1 <= y0:
            continue
        gx = np.arange(x0, x1, dtype=np.float32)[None, :] + (.5 - ax)
        gy = np.arange(y0, y1, dtype=np.float32)[:, None] + (.5 - ay)
        s, t = (gx * vy - gy * vx) / det, (gy * ux - gx * uy) / det
        z = a3[2] + s * (b3[2] - a3[2]) + t * (c3[2] - a3[2])
        spot = (slice(y0, y1), slice(x0, x1))
        inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z > depth[spot])
        if not inside.any():
            continue
        tex = render3d.texture(ref)
        th, tw = tex.shape[:2]
        u = np.clip(((uv[0] + (uv[2] - uv[0]) * s) / 16 * tw).astype(int), 0, tw - 1)
        v = np.clip(((uv[1] + (uv[3] - uv[1]) * t) / 16 * th).astype(int), 0, th - 1)
        texel = tex[v, u]
        bright = 1.16 if glowing else .60 + .46 * max(0., float(n @ KEY_LIGHT)) + .10 * max(0., float(n[1]))
        full = inside & (texel[..., 3] > 249)
        thin = inside & (texel[..., 3] > 0) & ~full
        if thin.any():
            clear.append((float(z[thin].mean()), spot, thin, z, texel, bright))
        color[spot][full] = texel[..., :3][full]
        light[spot][full] = bright
        depth[spot][full] = z[full]
    return color, light, depth, clear


def _hollows(depth, solid, reach, strength):
    """How much of the light is lost in corners: where things around a point stand nearer to the viewer."""
    lost = np.zeros(depth.shape, np.float32)
    base = np.where(solid, depth, np.nan)
    count = 0
    for ring in (.45, 1.):
        for k in range(8):
            a = (k + ring) * np.pi / 4
            dx, dy = round(np.cos(a) * reach[1] * ring), round(np.sin(a) * reach[1] * ring)
            other = np.roll(base, (dy, dx), (0, 1))
            ahead = np.nan_to_num(other - base, nan=0.)
            # What is far in front of a point does not darken it.
            lost += np.clip(ahead / reach[0], 0, 1) * np.clip(2.5 - ahead / reach[0], 0, 1)
            count += 1
    return 1 - strength * np.clip(lost / count * 1.7, 0, 1)


def draw(faces, view, unit, origin, width, height, lift=1.12, over=OVER):
    """The faces as an RGBA picture of ``width`` x ``height`` pixels with soft shadows in the corners."""
    color, light, depth, clear = raster(faces, view, unit * over, (origin[0] * over, origin[1] * over), width * over, height * over)
    solid = depth > -1e8
    shade = light * _hollows(depth, solid, (3.2, max(2, 1.5 * unit * over)), .42)
    rgb = np.clip(color * (shade * lift)[..., None] + 6 * solid[..., None], 0, 255)
    alpha = np.where(solid, 255., 0.)
    for _, spot, thin, z, texel, bright in sorted(clear, key=lambda c: c[0]):
        k = np.where(thin & (z > depth[spot]), texel[..., 3] / 255., 0)[..., None]
        under = alpha[spot][..., None] / 255
        whole = k + under * (1 - k)
        rgb[spot] = (np.clip(texel[..., :3] * bright * lift, 0, 255) * k + rgb[spot] * under * (1 - k)) / np.maximum(whole, 1e-6)
        alpha[spot] = whole[..., 0] * 255
    # Shrunk with the colours weighted by how much of them is there, or the edges would get dark.
    big = Image.fromarray(np.dstack([rgb, alpha]).astype(np.uint8), "RGBA").convert("RGBa")
    return big.resize((width, height), Image.BOX).convert("RGBA")


def looking(yaw, pitch):
    return render3d.rotation("x", pitch) @ render3d.rotation("y", yaw)


def figure(faces, width, height, yaw=-26, pitch=10, edge=2, lift=1.12):
    """Somebody as large as fits into ``width`` x ``height`` pixels, cut out, with a dark edge ``edge`` pixels wide."""
    view = looking(yaw, pitch)
    low, top = bounds(faces, view)
    unit = min((width - 2 * edge) / (top[0] - low[0]), (height - 2 * edge) / (top[1] - low[1]))
    w, h = round((top[0] - low[0]) * unit) + 2 * edge, round((top[1] - low[1]) * unit) + 2 * edge
    picture = draw(faces, view, unit, (edge - low[0] * unit, h - edge + low[1] * unit), w, h, lift)
    return outlined(picture, edge)


def outlined(picture, edge, color=(6, 10, 24), alpha=215):
    """A dark edge around a picture, which keeps it apart from what is behind it."""
    if not edge:
        return picture
    around = picture.getchannel("A").filter(ImageFilter.MaxFilter(2 * edge + 1)).filter(ImageFilter.GaussianBlur(.6))
    out = Image.new("RGBA", picture.size, color)
    out.putalpha(around.point(lambda v: v * alpha // 255))
    out.alpha_composite(picture)
    return out


# The pose that shows each boss best.
PORTRAIT = ("gather0", "high1", "high1", "gather2", "stand", "high1", "gather0", "stand", "gather2", "gather0")


def preview(folder):
    os.makedirs(folder, exist_ok=True)
    sheet = Image.new("RGB", (10 * 300, 2 * 300), "#22335C")
    for zone in range(10):
        for row, fury in enumerate((False, True)):
            picture = figure(boss(zone, PORTRAIT[zone], fury), 290, 290)
            sheet.paste(picture, (zone * 300 + 150 - picture.width // 2, row * 300 + 296 - picture.height), picture)
    sheet.save(os.path.join(folder, "bosses.png"))
    sheet = Image.new("RGB", (10 * 140, 10 * 150), "#22335C")
    for index in range(100):
        picture = figure(foe(index), 130, 140)
        x, y = index % 10 * 140, index // 10 * 150
        sheet.paste(picture, (x + 70 - picture.width // 2, y + 146 - picture.height), picture)
    sheet.save(os.path.join(folder, "foes.png"))


if __name__ == "__main__":
    preview(sys.argv[1])
