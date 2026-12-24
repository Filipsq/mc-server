"""Pictures of the pack's own item models: a small software renderer with textures and a depth buffer.

Reads a model the way the game does (boxes with a texture on every face, optionally turned around one axis)
and draws it without perspective, lit from the upper left. Used for the product pictures of the mcoin shop
and the 512x512 renders in MCHOSTING-COSMETICS/previews.

    python3 resourcepack/render3d.py glowa_czapka out.png
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets")
LIGHT = np.array([-0.45, 0.80, 0.40])
LIGHT = LIGHT / np.linalg.norm(LIGHT)

# For every face: the corners where the texture's (u1, v1), (u2, v1) and (u1, v2) land, as picks of
# from (0) or to (1) on x, y, z; and the face's normal.
FACES = {
    "north": (((1, 1, 0), (0, 1, 0), (1, 0, 0)), (0, 0, -1)),
    "south": (((0, 1, 1), (1, 1, 1), (0, 0, 1)), (0, 0, 1)),
    "west": (((0, 1, 0), (0, 1, 1), (0, 0, 0)), (-1, 0, 0)),
    "east": (((1, 1, 1), (1, 1, 0), (1, 0, 1)), (1, 0, 0)),
    "up": (((0, 1, 0), (1, 1, 0), (0, 1, 1)), (0, 1, 0)),
    "down": (((0, 0, 1), (1, 0, 1), (0, 0, 0)), (0, -1, 0)),
}


def asset(ref, kind, ext):
    namespace, _, path = ref.rpartition(":")
    return os.path.join(ROOT, namespace or "minecraft", kind, path + ext)


def load_model(ref):
    with open(asset(ref, "models", ".json"), encoding="utf-8") as f:
        model = json.load(f)
    parent = model.get("parent", "")
    if parent.startswith("mchosting:item/legendy/") and "elements" not in model:
        base = load_model(parent)
        model = {**base, **model, "textures": {**base.get("textures", {}), **model.get("textures", {})}}
    return model


_textures = {}


def texture(ref):
    """The first frame of a texture as an array."""
    if ref not in _textures:
        image = Image.open(asset(ref, "textures", ".png")).convert("RGBA")
        if image.height > image.width and image.height % image.width == 0:
            image = image.crop((0, 0, image.width, image.width))
        _textures[ref] = np.asarray(image)
    return _textures[ref]


def rotation(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == "y":
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def faces_of(model, shift=(0, 0, 0), glow_from=1):
    """Every textured face of the model: three corners in model space, its normal, texture, uv and whether it gives
    light (light_emission of at least glow_from)."""
    refs = model.get("textures", {})

    def resolve(name):
        while name.startswith("#"):
            name = refs[name[1:]]
        return name

    out = []
    for e in model.get("elements", []):
        box = (np.array(e["from"], float), np.array(e["to"], float))
        turn, origin = np.eye(3), np.zeros(3)
        if "rotation" in e:
            r = e["rotation"]
            # Around one axis, or first around x, then y, then z (resource pack format 74 and newer).
            turn = (rotation(r["axis"], r["angle"]) if "axis" in r else
                    rotation("z", r.get("z", 0)) @ rotation("y", r.get("y", 0)) @ rotation("x", r.get("x", 0)))
            origin = np.array(r["origin"], float)
        for name, face in e["faces"].items():
            picks, normal = FACES[name]
            corners = [np.array([box[p[i]][i] for i in range(3)]) for p in picks]
            corners = [turn @ (c - origin) + origin + np.array(shift, float) for c in corners]
            out.append((corners, turn @ np.array(normal, float), resolve(face["texture"]),
                        face.get("uv", [0, 0, 16, 16]), e.get("light_emission", 0) >= glow_from))
    return out


def render(faces, size=512, yaw=35, pitch=22, margin=0.08, oversample=2, fit=None, shade=None, lamp=(0.52, 0.48)):
    """Draws the faces; returns the picture and a picture of only the parts that give light. shade: how bright a face
    with a given normal (in the model's space) is, instead of the light of the shop's pictures; lamp: how much of that
    light comes from everywhere and how much from the upper left."""
    n = size * oversample
    view = rotation("x", pitch) @ rotation("y", yaw)
    pts = np.array([view @ c for corners, *_ in faces for c in
                    (corners[0], corners[1], corners[2], corners[1] + corners[2] - corners[0])])
    lo, hi = pts.min(axis=0), pts.max(axis=0)
    if fit is not None:
        lo, hi = fit
    span = max(hi[0] - lo[0], hi[1] - lo[1])
    unit = n * (1 - 2 * margin) / span
    cx, cy = (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2
    color = np.zeros((n, n, 4), np.uint8)
    lit = np.zeros((n, n, 4), np.uint8)
    depth = np.full((n, n), -1e9)
    clear = []  # what one sees through is laid over everything else, the furthest first
    for corners, normal, ref, uv, glowing in faces:
        vn = view @ normal
        if vn[2] <= 1e-6:
            continue   # looks away from the viewer
        p = [view @ c for c in corners]
        s2 = [np.array([n / 2 + (q[0] - cx) * unit, n / 2 - (q[1] - cy) * unit]) for q in p]
        a, b = s2[1] - s2[0], s2[2] - s2[0]
        det = a[0] * b[1] - a[1] * b[0]
        if abs(det) < 1e-9:
            continue
        quad = np.array([s2[0], s2[1], s2[2], s2[1] + s2[2] - s2[0]])
        x0, y0 = np.floor(quad.min(axis=0)).astype(int)
        x1, y1 = np.ceil(quad.max(axis=0)).astype(int)
        x0, y0, x1, y1 = max(x0, 0), max(y0, 0), min(x1, n), min(y1, n)
        if x1 <= x0 or y1 <= y0:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5 - s2[0][0], np.arange(y0, y1) + 0.5 - s2[0][1])
        s = (gx * b[1] - gy * b[0]) / det
        t = (gy * a[0] - gx * a[1]) / det
        inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        if not inside.any():
            continue
        z = p[0][2] + s * (p[1][2] - p[0][2]) + t * (p[2][2] - p[0][2])
        tex = texture(ref)
        th, tw = tex.shape[:2]
        u = np.clip(((uv[0] + (uv[2] - uv[0]) * s) / 16 * tw).astype(int), 0, tw - 1)
        v = np.clip(((uv[1] + (uv[3] - uv[1]) * t) / 16 * th).astype(int), 0, th - 1)
        texel = tex[v, u]
        window = depth[y0:y1, x0:x1]
        thin = inside & (texel[..., 3] > 0) & (texel[..., 3] < 250)
        draw = inside & (texel[..., 3] > 249) & (z > window)
        if not draw.any() and not thin.any():
            continue
        bright = 1.0 if glowing else shade(normal) if shade else lamp[0] + lamp[1] * max(0.0, float(vn @ LIGHT))
        rgb = np.clip(texel[..., :3] * bright, 0, 255).astype(np.uint8)
        if thin.any():
            clear.append((float(z[thin].mean()), (slice(y0, y1), slice(x0, x1)), thin, z, rgb, texel[..., 3] / 255.0))
        target = color[y0:y1, x0:x1]
        target[draw, :3] = rgb[draw]
        target[draw, 3] = 255
        window[draw] = z[draw]
        glow = lit[y0:y1, x0:x1]
        glow[draw] = 0
        if glowing:
            glow[draw, :3] = rgb[draw]
            glow[draw, 3] = 255
    for _, spot, thin, z, rgb, much in sorted(clear, key=lambda c: c[0]):
        k = np.where(thin & (z > depth[spot]), much, 0)[..., None]
        under = color[spot][..., 3:] / 255.0
        whole = k + under * (1 - k)
        mixed = (rgb * k + color[spot][..., :3] * under * (1 - k)) / np.maximum(whole, 1e-6)
        color[spot] = np.where(k > 0, np.concatenate([mixed, whole * 255], 2), color[spot]).astype(np.uint8)
    picture = Image.fromarray(color).resize((size, size), Image.LANCZOS)
    light = Image.fromarray(lit).resize((size, size), Image.LANCZOS)
    return picture, light


def flat(ref, size=512, margin=0.1):
    """A flat item (one picture): the picture itself, enlarged without blur."""
    image = Image.fromarray(texture(ref))
    box = image.getbbox()
    image = image.crop(box)
    f = int(size * (1 - 2 * margin) / max(image.size))
    image = image.resize((image.width * f, image.height * f), Image.NEAREST)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.alpha_composite(image, ((size - image.width) // 2, (size - image.height) // 2))
    return out, Image.new("RGBA", (size, size), (0, 0, 0, 0))


def item(name, size=512, yaw=35, pitch=22, parts=(), glow_from=1, lamp=(0.52, 0.48)):
    """A cosmetic's model ("glowa_czapka"), with more models placed beside it as (name, shift)."""
    model = load_model("mchosting:item/kosmetyki/" + name)
    if model.get("parent") == "minecraft:item/generated":
        return flat(model["textures"]["layer0"], size)
    faces = faces_of(model, glow_from=glow_from)
    for other, shift in parts:
        faces += faces_of(load_model("mchosting:item/kosmetyki/" + other), shift, glow_from)
    return render(faces, size, yaw, pitch, lamp=lamp)


if __name__ == "__main__":
    picture, _ = item(sys.argv[1])
    picture.save(sys.argv[2] if len(sys.argv) > 2 else sys.argv[1] + ".png")
