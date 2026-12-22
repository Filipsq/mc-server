"""Pictures of the Legends enemies outside the game: every family on one sheet and their poses frame by frame.

There is no Minecraft client where the enemies are made, so this script draws the item models the way an item
display does: the model is centred (0..16 -> -0.5..0.5), turned half a circle around y, then moved by the
display's transformation. The transformations of the poses come from the plugin itself: the test
PuppetFilmTest writes them to a file when LEGENDY_FILM names one, so the pictures show exactly what Pack.Unit
sends to the players.

    python3 legendy_foes_preview.py sheet out.png              every enemy (whole model), 10 regions x 10 roles
    python3 legendy_foes_preview.py parts out.png              the same, put together from the limb models
    python3 legendy_foes_preview.py film poses.json out_dir    a filmstrip of every animation in the dump
"""

import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import render3d

ROOT = os.path.dirname(os.path.abspath(__file__))
REGIONS = ("Zielona Dolina", "Złote Wydmy", "Kraina Lodu", "Koralowa Rafa", "Grzybowy Las", "Kuźnia Magmy",
           "Bambusowy Gaj", "Kryształowe Groty", "Wyspy Burz", "Astralne Ruiny")
ROLES = ("Tarczownik", "Łucznik", "Szaman", "Skrytobójca", "Zapalnik", "Berserker", "Skarbnik", "Zaklinacz",
         "Tropiciel", "Gwardzista")
LIMBS = ("body", "head", "arm_r", "arm_l", "leg_r", "leg_l", "fore_r", "fore_l", "shin_r", "shin_l")
BACKGROUND = (16, 24, 44, 255)


def font(size, bold=False):
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    try:
        return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/" + name, size)
    except OSError:
        return ImageFont.load_default()


def model(key):
    path = os.path.join(render3d.ROOT, "mchosting", "models", "item", "legendy", key + ".json")
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def placed(key, matrix):
    """The faces of a part as the item display draws them, moved by a 4x4 transformation (row major)."""
    m = model(key)
    if m is None:
        return []
    matrix = np.array(matrix, float).reshape(4, 4)
    turn = matrix[:3, :3]
    out = []
    for corners, normal, ref, uv, glow in render3d.faces_of(m):
        moved = []
        for c in corners:
            local = np.array([-(c[0] / 16 - .5), c[1] / 16 - .5, -(c[2] / 16 - .5), 1])
            moved.append((matrix @ local)[:3])
        n = turn @ np.array([-normal[0], normal[1], -normal[2]])
        length = np.linalg.norm(n)
        out.append((moved, n / length if length > 1e-9 else n, ref, uv, glow))
    return out


def standing(size):
    """The transformation Pack.Unit gives a whole model at rest: scaled and lifted so the feet are on y=0."""
    m = np.eye(4)
    m[:3, :3] *= size
    m[1, 3] = size / 2
    return m


def facing(faces, yaw):
    """Turns faces around y (the entity's own yaw), so a sheet can show the enemies from the front."""
    c, s = math.cos(yaw), math.sin(yaw)
    turn = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return [([turn @ p for p in corners], turn @ n, ref, uv, glow) for corners, n, ref, uv, glow in faces]


def picture(faces, size, fit, yaw=-30, pitch=12):
    if not faces:
        return Image.new("RGBA", (size, size), (0, 0, 0, 0))
    image, _ = render3d.render(faces, size, yaw, pitch, margin=0.04, oversample=2, fit=fit)
    return image


def fit_of(height, width=None):
    width = width or height * .75
    return np.array([-width, -.15, 0]), np.array([width, height, 0])


def sheet(out, parts=False, ids=range(100), title="Przeciwnicy Legend"):
    cell, label = 150, 30
    ids = list(ids)
    regions = sorted({i // 10 for i in ids})
    image = Image.new("RGBA", (130 + 10 * cell, 50 + len(regions) * (cell + label)), BACKGROUND)
    draw = ImageDraw.Draw(image)
    draw.text((12, 10), title, font=font(24, True), fill=(246, 196, 83))
    for c, role in enumerate(ROLES):
        draw.text((130 + c * cell + 6, 40), role, font=font(13, True), fill=(241, 245, 255))
    for r, region in enumerate(regions):
        y = 60 + r * (cell + label)
        draw.text((8, y + cell // 2 - 8), REGIONS[region].replace(" ", "\n"), font=font(13, True),
                  fill=(32, 214, 199))
        for role in range(10):
            index = region * 10 + role
            if index not in ids:
                continue
            size = 2.1 if role in (0, 5) else 1.6
            if parts:
                faces = []
                for limb in LIMBS:
                    faces += placed("foe%d_%s" % (index, limb), standing(size))
            else:
                faces = placed("foe%d" % index, standing(size))
            # Item display: the model's front looks towards -z; the camera of render3d looks from +z,
            # so the enemy is turned round to face it.
            faces = facing(faces, math.pi)
            image.alpha_composite(picture(faces, cell, fit_of(2.9)), (130 + role * cell, y))
            draw.text((130 + role * cell + 6, y + cell - 4), "foe%d" % index, font=font(11),
                      fill=(154, 168, 196))
    image.save(out)


def film(dump, out_dir, only=None):
    """One filmstrip per (enemy, animation) of the dump written by PuppetFilmTest."""
    with open(dump, encoding="utf-8") as f:
        data = json.load(f)
    os.makedirs(out_dir, exist_ok=True)
    groups = {}
    for clip in data["clips"]:
        groups.setdefault(clip["id"], []).append(clip)
    cell = 170
    for index, clips in sorted(groups.items()):
        if only and index not in only:
            continue
        frames = max(len(c["frames"]) for c in clips)
        image = Image.new("RGBA", (150 + frames * cell, 40 + len(clips) * (cell + 18)), BACKGROUND)
        draw = ImageDraw.Draw(image)
        region, role = divmod(index, 10)
        draw.text((10, 8), "foe%d  %s • %s" % (index, REGIONS[region], ROLES[role]), font=font(20, True),
                  fill=(246, 196, 83))
        for row, clip in enumerate(clips):
            y = 40 + row * (cell + 18)
            draw.text((10, y + cell // 2 - 10), clip["name"], font=font(15, True), fill=(32, 214, 199))
            for k, frame in enumerate(clip["frames"]):
                faces = []
                for limb, matrix in frame["parts"].items():
                    faces += placed("foe%d_%s" % (index, limb), matrix)
                faces = facing(faces, math.pi + math.radians(clip.get("turn", 0)))
                image.alpha_composite(picture(faces, cell, fit_of(3.2, 1.7), yaw=float(os.environ.get("FILM_YAW", -60))), (150 + k * cell, y))
                if frame.get("note"):
                    draw.text((150 + k * cell + 4, y + cell + 1), frame["note"], font=font(11), fill=(255, 180, 84))
                if frame.get("hit"):
                    draw.rectangle((150 + k * cell, y, 150 + (k + 1) * cell - 1, y + cell - 1),
                                   outline=(255, 100, 100), width=3)
        image.save(os.path.join(out_dir, "foe%d.png" % index))


if __name__ == "__main__":
    what = sys.argv[1]
    if what == "sheet":
        sheet(sys.argv[2])
    elif what == "parts":
        sheet(sys.argv[2], parts=True, title="Przeciwnicy Legend (z części)")
    elif what == "film":
        film(sys.argv[2], sys.argv[3], {int(a) for a in sys.argv[4:]})
    else:
        raise SystemExit(__doc__)


def closeup(out, ids, cell=260):
    """Bigger pictures of some enemies from three sides (front three-quarter, side, back three-quarter)."""
    ids = list(ids)
    views = ((-30, 12), (-90, 8), (-150, 14))
    image = Image.new("RGBA", (len(views) * cell, len(ids) * (cell + 22)), BACKGROUND)
    draw = ImageDraw.Draw(image)
    for row, index in enumerate(ids):
        size = 2.1 if index % 10 in (0, 5) else 1.6
        faces = []
        for limb in LIMBS:
            faces += placed("foe%d_%s" % (index, limb), standing(size))
        faces = facing(faces, math.pi)
        y = row * (cell + 22)
        for col, (yaw, pitch) in enumerate(views):
            image.alpha_composite(picture(faces, cell, fit_of(3.2, 2.2), yaw=yaw, pitch=pitch), (col * cell, y + 20))
        region, role = divmod(index, 10)
        draw.text((6, y + 2), "foe%d • %s • %s" % (index, REGIONS[region], ROLES[role]), font=font(14, True),
                  fill=(246, 196, 83))
    image.save(out)
