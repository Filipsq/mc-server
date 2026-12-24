"""Writes MCHOSTING_COLLECTIONS/: the ten premium collections (boots, gloves, cape, wings) with their models,
textures, animation settings and pictures, and a catalog.json for the website.

    python3 export_collections.py        (after the pack and the shop pictures were generated)
"""
import glob
import json
import os
import re
import shutil
import sys

import gear3d
import products
import wings3d

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "pack", "assets", "mchosting")
OUT = os.path.join(os.path.dirname(HERE), "MCHOSTING_COLLECTIONS")
JAVA = os.path.join(os.path.dirname(HERE), "kosmetyki", "src", "main", "java", "pl", "mchosting", "server", "kosmetyki")
FOLDERS = ["01_feniks", "02_lodowiec", "03_zorza", "04_nietoperz", "05_niebiosa", "06_sakura", "07_burza",
           "08_galaktyka", "09_tecza", "10_drzewo_zycia"]
KINDS = ["boots", "gloves", "cape", "wings"]   # the order of Collection.parts()
PRICE = 899


def collections():
    """(ENUM NAME, title, [boots, gloves, cape, wings]) read from Collection.java, in its order."""
    with open(os.path.join(JAVA, "Collection.java"), encoding="utf-8") as f:
        source = f.read()
    found = re.findall(r'(\w+)\(\s*"([^"]+)",\s*Cosmetic\.(\w+),\s*Cosmetic\.(\w+),\s*Cosmetic\.(\w+),\s*Cosmetic\.(\w+)\)',
                       source)
    return [(name, title, list(parts)) for name, title, *parts in found]


def copy(pattern, to):
    os.makedirs(to, exist_ok=True)
    files = sorted(glob.glob(os.path.join(PACK, pattern)))
    for file in files:
        shutil.copy(file, to)
    return [os.path.basename(file) for file in files]


def main():
    for entry in os.scandir(OUT) if os.path.isdir(OUT) else ():
        if entry.is_dir():  # the report beside the folders is written by hand
            shutil.rmtree(entry.path)
    known = {name: (slot, label, price) for name, slot, label, price in products.cosmetics()}
    catalog = []
    pictures = products.pictures([name for _, _, parts in collections() for name in parts])
    for folder, (key, title, parts) in zip(FOLDERS, collections()):
        base = os.path.join(OUT, folder)
        entry = {"id": folder, "pluginKey": key, "name": title, "price": PRICE, "currency": "mcoin", "products": []}
        for kind, name in zip(KINDS, parts):
            low = name.lower()
            slot, label, price = known[name]
            models = copy(f"models/item/kosmetyki/{low}*.json", os.path.join(base, kind))
            textures = copy(f"textures/item/kosmetyki/{low}*.png*", os.path.join(base, "textures"))
            textures += copy(f"textures/entity/equipment/humanoid/kosmetyki/{low}.png", os.path.join(base, "textures"))
            layers = copy(f"equipment/kosmetyki/{low}.json", os.path.join(base, kind))
            if kind == "wings":
                animation = {"type": "wing_pose", "span_blocks": round(2 * wings3d.WINGS[low][1], 2),
                             "states": ["IDLE", "WALK", "SPRINT", "JUMP", "FALL", "SNEAK"],
                             "interpolation_ticks": 3, "source": "WingPose.java, Wearers.poseWing"}
            elif kind == "cape":
                moving = any(file.endswith(".mcmeta") for file in textures)
                animation = {"type": "cape_swing", "texture_frames": 8 if moving else 1,
                             "states": ["IDLE", "RUN", "JUMP", "SNEAK"], "source": "AuraPattern.capeSwing"}
            else:
                animation = {"type": "sparks_on_step" if kind == "boots" else "sparks_on_swing",
                             "source": "CosmeticLook.spark"}
            os.makedirs(os.path.join(base, "animations"), exist_ok=True)
            with open(os.path.join(base, "animations", low + ".json"), "w", encoding="utf-8") as f:
                json.dump(animation, f, indent=2)
            os.makedirs(os.path.join(base, "previews"), exist_ok=True)
            picture = pictures[name]
            picture.save(os.path.join(base, "previews", low + ".png"))
            picture.save(os.path.join(base, "previews", low + ".webp"), quality=90)
            entry["products"].append({
                "id": slot.lower() + "." + (low[len(slot) + 1:] if low.startswith(slot.lower() + "_") else low), "pluginKey": name, "name": label, "category": kind, "price": price,
                "models": models, "equipmentLayers": layers, "textures": textures,
                "animation": f"{folder}/animations/{low}.json", "preview": f"{folder}/previews/{low}.png",
                "website": f"{folder}/previews/{low}.webp",
                "source": "resourcepack/" + (wings3d if kind == "wings" else sys.modules[gear3d.PIECES[low][0].__module__]).__name__ + ".py"})
        catalog.append(entry)
    with open(os.path.join(OUT, "catalog.json"), "w", encoding="utf-8") as f:
        json.dump({"collections": catalog}, f, ensure_ascii=False, indent=2)
    print(len(catalog), "collections,", sum(len(c["products"]) for c in catalog), "products")


if __name__ == "__main__":
    main()
