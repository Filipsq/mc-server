"""Hollow masks with hanging cloaks and branching antlers."""

def build(g):
    for name in ("widmo", "mgla", "rogaty"):
        boss = name == "mgla"
        parts = []

        def box(x, y, z, width, height, depth, texture):
            faces = {side: {"texture": "#" + texture, "uv": [0, 0, 16, 16]}
                     for side in ("north", "south", "east", "west", "up", "down")}
            parts.append({"from": [x, y, z], "to": [x+width, y+height, z+depth], "faces": faces})

        box(4, 3, 5, 8, 7, 6, "cloak")
        box(3, 8, 4, 10, 7, 8, "cloak")
        box(4, 9, 12, 8, 5, 1, "bone")
        box(6, 7, 12, 4, 3, 1, "bone")
        box(7, 7, 13, 2, 2, 0.5, "dark")
        for x in (4, 9):
            box(x, 10, 13, 3, 2, 0.5, "dark")
            box(x+1, 10, 13.5, 1, 1.5, 0.5, "glow")
        for x in range(4, 12, 2):
            box(x, x % 3 - 1, 6, 1.5, 5, 4, "cloak")
        for side in (-1, 1):
            box(7+side*5, 4, 6, 2, 6, 4, "dark")
            box(7+side*5, 3, 8, 2, 2, 4, "bone")
            if boss:
                box(7+side*4, 14, 6, 2, 4, 2, "bone")
                box(6+side*6, 17, 6, 4, 1, 2, "bone")
                for offset in (5, 8):
                    box(7.5+side*offset, 17, 6, 1, offset-2, 2, "bone")
                box(6+side*6, 9, 5, 4, 2, 7, "trim")
        if name == "rogaty":
            # A long charcoal muzzle, split antlers and four trailing legs.
            box(5, 7, 13, 6, 3, 5, "bone")
            box(6, 8, 18, 4, 2, 1, "dark")
            box(4, 4, 0, 8, 5, 6, "cloak")
            for side in (-1, 1):
                for z in (1, 8):
                    box(7 + side * 3, -3, z, 2, 8, 2, "dark")
                    box(7 + side * 3, -4, z, 2, 1, 2, "trim")
                box(7 + side * 4, 14, 7, 2, 5, 2, "bone")
                box(4 + side * 7, 18, 7, 8, 2, 2, "bone")
                for offset, height in ((5, 4), (8, 6), (11, 3)):
                    box(7 + side * offset, 19, 7, 2, height, 2, "bone")
        box(7, 4, 11, 2, 2, 1, "glow")
        textures = {"cloak": "crying_obsidian" if boss else "sculk", "dark": "black_concrete",
                    "bone": "bone_block_side", "trim": "gold_block",
                    "glow": "redstone_block" if boss else "sea_lantern"}
        if name == "rogaty":
            textures.update(cloak="dark_oak_log", glow="shroomlight", trim="blackstone")
        model = {"textures": {k: "minecraft:block/"+v for k, v in textures.items()}, "elements": parts}
        g.write_json(model, "models", "item", "las", name+".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/las/"+name}},
                     "items", "las", name+".json")
