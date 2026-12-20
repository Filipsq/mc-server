"""Pictures of the Colosseum showpieces (Aurelion and the four guardians) without a Minecraft client.

Places the item models exactly like the plugin does: every part is an ItemDisplay whose model is turned by
180 degrees around y (what the client does with item displays) and then moved by the part's transformation.
The transformations come from the plugin's own code: `ShowpieceDump` (a helper in the test sources) prints the
poses of AurelionFlight and GuardianIdle as JSON, so the pictures check the real Java math.

    python3 showpieces_preview.py models OUT_DIR            every model alone from four sides
    python3 showpieces_preview.py scene POSES.json OUT.png   one scene from the dump
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

import render3d

BG_TOP = (16, 24, 44)
BG_BOTTOM = (30, 52, 78)


def flip_faces(ref, matrix):
    """Faces of a model in world space: json/16 - 0.5, turned 180 degrees around y, then the matrix."""
    model = render3d.load_model(ref)
    out = []
    m = np.array(matrix, float).reshape(4, 4)
    turn = m[:3, :3]
    flip = np.diag([-1.0, 1.0, -1.0])
    for corners, normal, tex, uv, glow in render3d.faces_of(model):
        pts = []
        for c in corners:
            local = flip @ (c / 16 - .5)
            pts.append(turn @ local + m[:3, 3])
        n = turn @ (flip @ normal)
        n = n / (np.linalg.norm(n) or 1)
        out.append((pts, n, tex, uv, glow))
    return out


def translate(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


def scale(s):
    m = np.eye(4)
    m[0, 0] = m[1, 1] = m[2, 2] = s
    return m


def rot_y(deg):
    a = math.radians(deg)
    m = np.eye(4)
    m[0, 0], m[0, 2], m[2, 0], m[2, 2] = math.cos(a), math.sin(a), -math.sin(a), math.cos(a)
    return m


def background(size):
    w, h = size
    img = Image.new("RGBA", size)
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        d.line([(0, y), (w, y)], fill=tuple(round(BG_TOP[i] + (BG_BOTTOM[i] - BG_TOP[i]) * t) for i in range(3)) + (255,))
    return img


def picture(faces, size=900, yaw=35, pitch=22, fit=None, bloom=True):
    pic, light = render3d.render(faces, size, yaw, pitch, margin=.06, fit=fit)
    out = background((size, size))
    if bloom:
        glow = light.filter(ImageFilter.GaussianBlur(size / 90))
        out.alpha_composite(glow)
    out.alpha_composite(pic)
    if bloom:
        out.alpha_composite(light.filter(ImageFilter.GaussianBlur(size / 300)))
    return out


def label(img, text, at=(12, 8), size=22):
    d = ImageDraw.Draw(img)
    try:
        f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", size)
    except OSError:
        f = ImageFont.load_default()
    d.text((at[0] + 2, at[1] + 2), text, font=f, fill=(0, 0, 0, 200))
    d.text(at, text, font=f, fill=(246, 196, 83, 255))
    return img


def sheet(images, cols):
    w, h = images[0].size
    rows = (len(images) + cols - 1) // cols
    out = Image.new("RGBA", (w * cols, h * rows), BG_TOP + (255,))
    for i, img in enumerate(images):
        out.alpha_composite(img, ((i % cols) * w, (i // cols) * h))
    return out


def models(folder, names, out, size=420):
    views = ((35, 22), (145, 22), (-90, 5), (0, 80))
    rows = []
    for name in names:
        faces = flip_faces("mchosting:item/legendy/" + folder + "/" + name, np.eye(4))
        cells = [picture(faces, size, yaw, pitch) for yaw, pitch in views]
        label(cells[0], name)
        rows += cells
    sheet(rows, len(views)).convert("RGB").save(out, quality=90)


def scene(dump, out, views=((35, 18),), size=1400, title=None):
    """Draws every part of a dumped pose (list of {model, matrix}) as one picture per view, side by side."""
    faces = []
    for part in dump:
        faces += flip_faces(part["model"], part["matrix"])
    cells = [picture(faces, size, yaw, pitch) for yaw, pitch in views]
    if title:
        label(cells[0], title, size=max(18, size // 40))
    return cells


if __name__ == "__main__":
    if sys.argv[1] == "models":
        folder = sys.argv[2]
        names = sys.argv[4].split(",")
        models(folder, names, sys.argv[3])
    elif sys.argv[1] == "scene":
        with open(sys.argv[2], encoding="utf-8") as f:
            data = json.load(f)
        cells = scene(data, sys.argv[3])
        cells[0].convert("RGB").save(sys.argv[3], quality=90)


def dragon_views(path, frame, out, size=1100):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    parts = data["frames"][frame]
    cells = scene(parts, out, views=((20, 15), (110, 25), (0, 89)), size=size, title="Aurelion t=" + frame)
    sheet(cells, 3).convert("RGB").save(out, quality=90)


def dragon_closeup(path, frame, out, first=0, last=14, size=900, views=((25, 15), (150, 20), (-90, 0))):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    parts = data["frames"][frame]
    picked = [p for i, p in enumerate(parts) if i < 7 or 7 + first <= i < 7 + last or len(parts) - 4 <= i < len(parts) - 2 and last > 3]
    cells = scene(picked, out, views=views, size=size, title="Aurelion t=" + frame)
    sheet(cells, len(cells)).convert("RGB").save(out, quality=90)


def flight_map(path, out, size=1000):
    """Top view of the loop over the Colosseum plus height along the loop (checks the clearances at a glance)."""
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    pts = data["path"]
    wall_r, wall_h = data["wall"]
    img = background((size * 2, size))
    d = ImageDraw.Draw(img)
    k = size / 210
    c = size / 2

    def at(x, z):
        return c + x * k, c + z * k

    d.ellipse([at(-wall_r, -wall_r), at(wall_r, wall_r)], fill=(214, 196, 150, 255), outline=(255, 240, 200, 255), width=3)
    d.ellipse([at(-wall_r + 3, -wall_r + 3), at(wall_r - 3, wall_r - 3)], fill=(150, 160, 150, 255))
    d.ellipse([at(-30, -30), at(30, 30)], outline=(32, 214, 199, 255), width=2)
    for b in data["bastions"]:
        d.ellipse([at(b[0] - 9, b[2] - 9), at(b[0] + 9, b[2] + 9)], outline=(255, 100, 100, 255), width=2)
        d.ellipse([at(b[0] - 4, b[2] - 4), at(b[0] + 4, b[2] + 4)], fill=(160, 120, 90, 255))
    lo = min(p[1] for p in pts)
    hi = max(p[1] for p in pts)
    for i in range(len(pts)):
        p, q = pts[i], pts[(i + 1) % len(pts)]
        t = (p[1] - lo) / max(1, hi - lo)
        col = (round(40 + 215 * t), round(200 - 60 * t), round(120 + 60 * (1 - t)), 255)
        d.line([at(p[0], p[2]), at(q[0], q[2])], fill=col, width=4)
    d.text(at(-6, -wall_r - 12), "N (wylegarnia)", fill=(255, 255, 255, 255))
    d.text(at(-6, wall_r + 6), "S (wejscie)", fill=(255, 255, 255, 255))
    # height profile on the right
    x0, y0, w, h = size + 40, 60, size - 80, size - 120
    d.rectangle([x0, y0, x0 + w, y0 + h], outline=(120, 140, 170, 255))
    top = 60

    def py(v):
        return y0 + h - v / top * h

    d.line([x0, py(wall_h), x0 + w, py(wall_h)], fill=(214, 196, 150, 255), width=2)
    d.text((x0 + 4, py(wall_h) - 14), "szczyt muru", fill=(214, 196, 150, 255))
    d.line([x0, py(wall_h + 30), x0 + w, py(wall_h + 30)], fill=(255, 100, 100, 255), width=1)
    d.text((x0 + 4, py(wall_h + 30) - 14), "glowy straznikow", fill=(255, 100, 100, 255))
    for i in range(len(pts) - 1):
        a = pts[i]
        b = pts[i + 1]
        ra, rb = math.hypot(a[0], a[2]), math.hypot(b[0], b[2])
        d.line([x0 + i / len(pts) * w, py(a[1]), x0 + (i + 1) / len(pts) * w, py(b[1])], fill=(32, 214, 199, 255), width=3)
        d.line([x0 + i / len(pts) * w, py(ra - 30), x0 + (i + 1) / len(pts) * w, py(rb - 30)], fill=(246, 196, 83, 255), width=2)
    d.text((x0 + 4, y0 + 4), "turkus: wysokosc nad placem; zloto: odleglosc od srodka - 30", fill=(255, 255, 255, 255))
    img.convert("RGB").save(out, quality=90)


def front_yaw(dx, dz):
    """The render yaw (degrees) that looks at a face pointing along (dx, dz)."""
    best, yaw = -9, 0
    for a in range(0, 360):
        r = math.radians(a)
        z = -math.sin(r) * dx + math.cos(r) * dz
        if z > best:
            best, yaw = z, a
    return yaw


def guardian_views(path, frame, out, size=700, names=("Kamienny Kolos", "Król Trolli", "Lodowy Tytan", "Władca Magmy")):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    parts = data["frames"][frame]
    rows = []
    for g, b in enumerate(data["bastions"]):
        mine = [p for p in parts if p["guardian"] == g]
        faces = []
        for p in mine:
            faces += flip_faces(p["model"], p["matrix"])
        base = front_yaw(-b[0], -b[2])
        cells = [picture(faces, size, base + d, pitch) for d, pitch in ((0, 8), (35, 15), (90, 5), (180, 10))]
        label(cells[0], names[g])
        rows += cells
    sheet(rows, 4).convert("RGB").save(out, quality=88)


def _fake(name, rgb, seed=0):
    """A flat stand-in texture for the preview's scenery (wall, floor)."""
    ref = "preview:" + name
    if ref not in render3d._textures:
        rng = np.random.default_rng(seed)
        base = np.array(rgb, float)
        img = np.zeros((16, 16, 4), np.uint8)
        for y in range(16):
            for x in range(16):
                f = 1 + rng.uniform(-.05, .05) - (.18 if y % 4 == 3 or (x + (y // 4) * 4) % 8 == 7 else 0)
                img[y, x, :3] = np.clip(base * f, 0, 255)
        img[..., 3] = 255
        render3d._textures[ref] = img
    return ref


def box_faces(a, b, tex):
    lo, hi = np.minimum(a, b).astype(float), np.maximum(a, b).astype(float)
    out = []
    for name, (picks, normal) in render3d.FACES.items():
        corners = [np.array([(lo, hi)[p[i]][i] for i in range(3)]) for p in picks]
        out.append((corners, np.array(normal, float), tex, [0, 0, 16, 16], False))
    return out


def colosseum(wall_r, wall_h, bastions):
    """Rough scenery: plaza floor, the outer wall ring with pillars and the bastions."""
    sand = _fake("sand", (222, 204, 160), 1)
    sand_d = _fake("sand_d", (190, 170, 128), 2)
    floor = _fake("floor", (200, 196, 182), 3)
    grass = _fake("grass", (110, 150, 80), 4)
    faces = []
    step = 8
    for x in range(-int(wall_r), int(wall_r), step):
        for z in range(-int(wall_r), int(wall_r), step):
            if math.hypot(x + step / 2, z + step / 2) < wall_r - 2:
                faces += [f for f in box_faces((x, -1, z), (x + step, 0, z + step), floor if (x + z) % 16 else grass)
                          if f[1][1] > 0]
    n = 72
    for i in range(n):
        a0, a1 = 2 * math.pi * i / n, 2 * math.pi * (i + 1) / n
        am = (a0 + a1) / 2
        w = wall_r * (a1 - a0) / 2 + .3
        cx, cz = wall_r * math.cos(am), wall_r * math.sin(am)
        # an axis-aligned box per segment, turned by building it in the segment's frame
        tx, tz = -math.sin(am), math.cos(am)
        rx, rz = math.cos(am), math.sin(am)
        for (r0, r1, y0, y1, tex) in ((-1.5, 1.5, -1, wall_h, sand), (-2, 2, wall_h - 1, wall_h, sand_d)):
            corners8 = {}
            for sx in (0, 1):
                for sy in (0, 1):
                    for sz in (0, 1):
                        t = -w if sx == 0 else w
                        r = r0 if sz == 0 else r1
                        corners8[(sx, sy, sz)] = np.array([cx + tx * t + rx * r, (y0, y1)[sy], cz + tz * t + rz * r])
            normals = {"north": -np.array([rx, 0, rz]), "south": np.array([rx, 0, rz]),
                       "west": -np.array([tx, 0, tz]), "east": np.array([tx, 0, tz]),
                       "up": np.array([0, 1, 0.]), "down": np.array([0, -1, 0.])}
            for name, (picks, _) in render3d.FACES.items():
                faces.append(([corners8[p] for p in picks], normals[name], tex, [0, 0, 16, 16], False))
    for b in bastions:
        faces += box_faces((b[0] - 5, -1, b[2] - 5), (b[0] + 5, b[1], b[2] + 5), sand_d)
        faces += box_faces((b[0] - 5.5, b[1] - 1, b[2] - 5.5), (b[0] + 5.5, b[1], b[2] + 5.5), sand)
    return faces


def lobby(dragon_path, guardian_path, frame, out, size=1600, views=((200, 38),)):
    with open(dragon_path, encoding="utf-8") as f:
        d = json.load(f)
    with open(guardian_path, encoding="utf-8") as f:
        g = json.load(f)
    faces = colosseum(d["wall"][0], d["wall"][1], d["bastions"])
    for part in d["frames"][frame]:
        faces += flip_faces(part["model"], part["matrix"])
    for part in g["frames"][next(iter(g["frames"]))]:
        faces += flip_faces(part["model"], part["matrix"])
    cells = [picture(faces, size, yaw, pitch) for yaw, pitch in views]
    sheet(cells, len(cells)).convert("RGB").save(out, quality=88)


GUARDIAN_NAMES = ("Kamienny Kolos", "Król Trolli", "Lodowy Tytan", "Władca Magmy")


def guardian_film(path, out, size=380):
    """Each guardian from the front at several moments: breathing, looking around, weight shift, energy pulse."""
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    frames = list(data["frames"])
    cells = []
    for g, b in enumerate(data["bastions"]):
        base = front_yaw(-b[0], -b[2])
        for t in frames:
            faces = []
            for p in data["frames"][t]:
                if p["guardian"] == g:
                    faces += flip_faces(p["model"], p["matrix"])
            cell = picture(faces, size, base + 20, 8)
            label(cell, (GUARDIAN_NAMES[g] + " " if t == frames[0] else "") + "t=%.0fs" % (float(t) / 20), size=16)
            cells.append(cell)
    sheet(cells, len(frames)).convert("RGB").save(out, quality=88)


def publish(out_dir, dragon_path, guardian_path, film_path):
    """Writes every preview picture of the showpieces into out_dir."""
    os.makedirs(out_dir, exist_ok=True)
    models("aurelion", ["head", "jaw", "eyes", "whisker_l", "mane_l", "neck", "chest", "body_a", "body_b", "hips",
                        "tail", "tip", "leg_front_l", "leg_hind_l"], os.path.join(out_dir, "aurelion_czesci.jpg"), 300)
    with open(dragon_path, encoding="utf-8") as f:
        d = json.load(f)
    frames = list(d["frames"])
    cells = []
    for t in frames[:6]:
        cells += scene(d["frames"][t], None, views=((0, -25),), size=700,
                       title="t=%.0f s%s" % (float(t) / 20, " (ryk)" if t == "244" else " (oddech)" if t == "640" else ""))
    sheet(cells, 3).convert("RGB").save(os.path.join(out_dir, "aurelion_lot_klatki.jpg"), quality=88)
    side = scene(d["frames"][frames[3]], None, views=((-90, 5), (20, 15), (0, 89)), size=900, title="Aurelion")
    sheet(side, 3).convert("RGB").save(os.path.join(out_dir, "aurelion_widoki.jpg"), quality=88)
    parts = d["frames"][frames[2]]
    pick = [p for i, p in enumerate(parts) if i < 12 or len(parts) - 4 <= i < len(parts) - 2]
    close = scene(pick, None, views=((-70, 10), (200, 15), (20, -20)), size=900, title="Głowa i przód (ryk)")
    sheet(close, 3).convert("RGB").save(os.path.join(out_dir, "aurelion_glowa.jpg"), quality=88)
    flight_map(dragon_path, os.path.join(out_dir, "aurelion_trasa.jpg"))
    guardian_views(guardian_path, next(iter(json.load(open(guardian_path))["frames"])),
                   os.path.join(out_dir, "straznicy.jpg"), 500)
    guardian_film(film_path, os.path.join(out_dir, "straznicy_animacja.jpg"))
    lobby(dragon_path, guardian_path, frames[3], os.path.join(out_dir, "koloseum_widok.jpg"), 1300,
          ((180, 35), (45, 20)))
