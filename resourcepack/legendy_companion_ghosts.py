"""Half see-through companions of Legendy, for the moments one would hide the game from its player (CompanionVeil).

    python3 legendy_companion_ghosts.py

The game cannot make a model see-through by itself, so every companion gets its skin once more with less alpha
(textures/item/legendy/v2/duch) and every part of its body a model that only changes the skin
(models/item/legendy/split/duch). The item of a part shows that one while the first flag of its custom model data is
on. v2/build.py and v2/ultimate_build.py run this at the end; run it by hand when only a skin was changed.
"""
import json
import os
import shutil

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "pack", "assets", "mchosting")
PARTS = os.path.join(PACK, "models", "item", "legendy", "split")
ITEMS = os.path.join(PACK, "items", "legendy", "split")
SKINS = os.path.join(PACK, "textures", "item", "legendy", "v2")
NAME = "mchosting:item/legendy/"
# How much of each of its faces is left (two to five lie behind one another, together that is about half), and the
# size of its see-through skin: nobody sees its grain then.
ALPHA, SIZE = .22, 64


def skin(name):
    image = Image.open(os.path.join(SKINS, name + ".png")).convert("RGBA")
    image = image.resize((SIZE, SIZE * image.height // image.width), Image.BOX)
    image.putalpha(image.getchannel("A").point(lambda a: round(a * ALPHA)))
    image.save(os.path.join(SKINS, "duch", name + ".png"))


def write(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        out.write(json.dumps(data, separators=(",", ":")) + "\n")


def build():
    parts = sorted(f[:-5] for f in os.listdir(PARTS) if f.startswith("h") and f.endswith(".json"))
    for folder in (os.path.join(PARTS, "duch"), os.path.join(SKINS, "duch")):
        shutil.rmtree(folder, ignore_errors=True)
        os.makedirs(folder)
    worn = {}
    for part in parts:
        with open(os.path.join(PARTS, part + ".json"), encoding="utf-8") as file:
            worn[part] = json.load(file)["textures"]["skin"].rsplit("/", 1)[1]
    skins = set(worn.values())
    for name in sorted(skins):
        skin(name)
    for part in parts:
        ref = f"{NAME}v2/duch/{worn[part]}"
        write(os.path.join(PARTS, "duch", part + ".json"),
              {"parent": f"{NAME}split/{part}", "textures": {"skin": ref, "particle": ref}})
        write(os.path.join(ITEMS, part + ".json"), {"model": {
            "type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
            "on_true": {"type": "minecraft:model", "model": f"{NAME}split/duch/{part}"},
            "on_false": {"type": "minecraft:model", "model": f"{NAME}split/{part}"}}})
    return len(skins), len(parts)


if __name__ == "__main__":
    print("%d skins, %d parts" % build())
