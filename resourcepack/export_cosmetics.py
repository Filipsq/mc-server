"""Builds MCHOSTING-COSMETICS/: the product catalog, 512x512 pictures of every product and copies of the
models, textures and equipment files the resource pack uses for them.

    python3 resourcepack/export_cosmetics.py        # run from the repository's root or anywhere

The catalog is made from the Cosmetic enum of the plugin (ids, names, prices never change here), so the
shop in the game, the website and the web store show the same things.
"""
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import products  # noqa: E402

OUT = os.path.join(HERE, "..", "MCHOSTING-COSMETICS")
PACK = os.path.join(HERE, "pack", "assets", "mchosting")

# Slot of the plugin -> category of the catalog, folder of its models, where it is worn.
SLOTS = {
    "PELERYNA": ("back", "back", "back"),
    "GLOWA": ("head", "head", "head"),
    "REKAWICE": ("hands", "gloves", "hands"),
    "BUTY": ("feet", "boots", "feet"),
    "AURA": ("aura", "particles", "aura"),
    "NAKRYCIE": ("ornament", "ornaments", "halo"),
    "PET": ("pet", "pets", "pet"),
    "LATAJACY": ("flying_pet", "flying_pets", "flying"),
    "SLAD": ("aura", "particles", "trail"),
    "TELEPORT": ("aura", "particles", "arrival"),
    "ZBROJA": ("back", "armor", "body"),
}
SLOT_IDS = {"PELERYNA": "peleryna", "GLOWA": "glowa", "REKAWICE": "rekawice", "BUTY": "buty", "AURA": "aura",
            "NAKRYCIE": "nakrycie", "PET": "pet", "LATAJACY": "latajacy", "SLAD": "slad", "TELEPORT": "teleport",
            "ZBROJA": "zbroja"}
DESCRIPTIONS = {
    "PELERYNA": "Widać ją na Twoich plecach w każdej grze.",
    "GLOWA": "Nosisz ją na głowie zamiast hełmu.",
    "REKAWICE": "Idą za Twoimi rękami i błyskają przy uderzeniu.",
    "BUTY": "Zostawiają iskry przy chodzeniu i lądowaniu.",
    "AURA": "Kolorowe cząsteczki wokół Twojej postaci.",
    "NAKRYCIE": "Unosi się nad Tobą i leci za Tobą.",
    "PET": "Mały zwierzak, który chodzi za Tobą.",
    "LATAJACY": "Mały zwierzak, który lata obok Ciebie.",
    "SLAD": "Cząsteczki, które zostają za Tobą, gdy idziesz.",
    "TELEPORT": "Efekt, gdy znikasz i pojawiasz się w nowym miejscu.",
    "ZBROJA": "Napierśnik, naramienniki i pas w 3D. Tylko wygląd, bez pancerza.",
}
HELMET = "Hełm w 3D. Tylko wygląd, bez pancerza."
COLLECTIONS = [("sakur", "sakura"), ("galakt", "galaxy"), ("cyber", "cyber"), ("natur", "nature"), ("niebios", "heavens"), ("aniol", "heavens"), ("mchosting", "exclusive"), ("krysztal", "crystal"), ("bursztyn", "crystal"), ("zorzy", "aurora"), ("feniks", "phoenix"), ("ognist", "phoenix"), ("lodow", "glacier"),
               ("sniezn", "glacier"), ("balwan", "glacier"), ("zimow", "glacier"), ("otchlan", "abyss"),
               ("kresu", "abyss"), ("czarn", "abyss"), ("nietoperz", "abyss"), ("zlot", "royal"), ("krolewsk", "royal"),
               ("gwiezdn", "galaxy"), ("gwiazd", "galaxy"), ("teczow", "rainbow"), ("smok", "dragon")]


def shelf(name, slot):
    """The number of the cosmetic's shelf in its category: must match Shelf.of in the plugin."""
    if slot == "PELERYNA":
        return 1 if name.startswith("SKRZYDLA_") else 2 if name.startswith("PLECAK_") else 0
    if slot == "GLOWA":
        if name in ("GLOWA_KOCIE_USZY", "GLOWA_KROLICZE_USZY", "GLOWA_KOTEK", "GLOWA_PIESEK", "GLOWA_SWINKA",
                    "GLOWA_PTASZEK"):
            return 2
        if name in ("GLOWA_OKULARY", "GLOWA_MASKA_LISA", "GLOWA_IROKEZ", "GLOWA_AFRO"):
            return 3
        return 1 if name.startswith("GLOWA_HELM_") else 0
    if slot == "ZBROJA":
        return 3
    if slot == "BUTY":
        return 2
    if slot in ("SLAD", "TELEPORT"):
        return 1 if slot == "SLAD" else 2
    if slot == "NAKRYCIE":
        return 0 if name == "AUREOLA" else 1 if name in ("KRYSZTAL", "SERCE_OCEANU", "GWIAZDA") else 3
    if slot == "LATAJACY":
        return 1 if name == "LATAJACY_SMOK" else 2 if name in ("LATAJACY_ALLAY", "LATAJACY_AKWARIUM", "LATAJACY_GHAST") else 0
    return 0


SHELF_KEYS = {
    "PELERYNA": ["capes", "wings", "backpacks", "armor"], "GLOWA": ["hats", "helmets", "animals", "extras"],
    "REKAWICE": ["classic", "animated", "special"], "BUTY": ["classic", "animated", "trails"],
    "AURA": ["auras", "trails", "teleports"], "NAKRYCIE": ["halos", "crystals", "orbits", "floating"],
    "PET": ["animals", "fantasy"], "LATAJACY": ["birds", "dragons", "magical"],
}
SHELF_KEYS["SLAD"] = SHELF_KEYS["TELEPORT"] = SHELF_KEYS["AURA"]
SHELF_KEYS["ZBROJA"] = SHELF_KEYS["PELERYNA"]


def product_id(name, slot):
    low, prefix = name.lower(), SLOT_IDS[slot] + "_"
    return SLOT_IDS[slot] + "." + (low[len(prefix):] if low.startswith(prefix) else low)


def rarity(price):
    return "common" if price < 200 else "rare" if price < 400 else "epic" if price < 700 else \
        "legendary" if price < 1500 else "mythic"


def mount(name, slot):
    if slot == "PELERYNA":
        if name.startswith("SKRZYDLA_"):
            return "item_display_pair", "wing_pose"
        if name.startswith("PLASZCZ_"):
            return "equipment_wings", "native_elytra_fold"
        return ("item_display_rider", "none") if name.startswith("PLECAK_") else ("item_display_rider", "cape_swing")
    return {"GLOWA": ("head_slot_model", "none"), "REKAWICE": ("equipment_layer", "sparks_on_swing"),
            "BUTY": ("equipment_layer", "sparks_on_step"), "AURA": ("particles", "aura_pattern"),
            "NAKRYCIE": ("item_display_floating", "float_and_follow"), "PET": ("entity_follow", "walk_follow"),
            "LATAJACY": ("flying_follow", "fly_follow"), "SLAD": ("particles", "trail_on_walk"),
            "TELEPORT": ("particles", "burst_on_teleport"), "ZBROJA": ("item_display_rider", "none")}[slot]


def copy(source, target):
    if os.path.exists(source):
        os.makedirs(os.path.dirname(target), exist_ok=True)
        shutil.copyfile(source, target)
        return True
    return False


def main():
    for folder in ("previews", "gui/products", "website", "models", "textures", "equipment"):
        shutil.rmtree(os.path.join(OUT, folder), ignore_errors=True)
    catalog = []
    pictures = products.pictures([name for name, *_ in products.cosmetics()])
    for index, (name, slot, title, price) in enumerate(products.cosmetics()):
        pid = product_id(name, slot)
        low = name.lower()
        file = pid.replace(".", "_")
        category, folder, worn = SLOTS[slot]
        picture = pictures[name]
        for sub, size, ext in (("previews", 512, "png"), ("gui/products", 128, "png"), ("website", 512, "webp")):
            path = os.path.join(OUT, sub, f"{file}.{ext}")
            os.makedirs(os.path.dirname(path), exist_ok=True)
            (picture if size == 512 else picture.resize((size, size))).save(path)
        models = {}
        if copy(os.path.join(PACK, "models", "item", "kosmetyki", low + ".json"),
                os.path.join(OUT, "models", folder, low + ".json")):
            models["item"] = "mchosting:kosmetyki/" + low
            for texture in sorted(os.listdir(os.path.join(PACK, "textures", "item", "kosmetyki"))):
                if texture.startswith(low + "_") or texture.split(".")[0] == low:
                    copy(os.path.join(PACK, "textures", "item", "kosmetyki", texture),
                         os.path.join(OUT, "textures", folder, texture))
        if copy(os.path.join(PACK, "equipment", "kosmetyki", low + ".json"),
                os.path.join(OUT, "equipment", low + ".json")):
            models["equipment"] = "mchosting:kosmetyki/" + low
            for kind in ("humanoid", "humanoid_leggings", "wings"):
                copy(os.path.join(PACK, "textures", "entity", "equipment", kind, "kosmetyki", low + ".png"),
                     os.path.join(OUT, "textures", "equipment", kind, low + ".png"))
        mount_type, animation = mount(name, slot)
        catalog.append({
            "id": pid,
            "name": title,
            "category": category,
            "subcategory": SHELF_KEYS[slot][shelf(name, slot)],
            "collection": next((c for key, c in COLLECTIONS if key in low), "classic"),
            "rarity": rarity(price),
            "price": price,
            "currency": "mcoin",
            "description": HELMET if name.startswith("GLOWA_HELM_") else DESCRIPTIONS[slot],
            "equipmentSlot": worn,
            "mount": mount_type,
            "models": models,
            "assets": {"icon": f"gui/products/{file}.png", "preview": f"previews/{file}.png",
                       "website": f"website/{file}.webp"},
            "animation": {"type": animation},
            "previewDurationSeconds": 15,
            "enabled": True,
            "pluginKey": name,
            "shopPicture": index,
        })
    with open(os.path.join(OUT, "catalog.json"), "w", encoding="utf-8") as f:
        json.dump({"version": 1, "currency": "mcoin", "products": catalog}, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print(len(catalog), "products")


if __name__ == "__main__":
    main()
