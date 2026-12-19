"""Pets and floating ornaments of Cosmetics 3.0 that the game has no animal for: the plugin shows them as
item displays (Wearers.updateFlyer / updateWalker / updateFloating).

    python3 resourcepack/creatures.py board.png     # all of them on one board

Winged ones are three models like the Ender dragon pet: the body and "<name>_skrzydlo_l" / "_p", joined
to the body at x 5 / 11, height 10.7 (the plugin turns the wings there). The front is -z.
"""
import sys

from PIL import Image, ImageDraw


def wing_texture(skin, bone):
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.polygon([(0, 0), (31, 2), (31, 6), (25, 12), (27, 18), (20, 24), (21, 31), (0, 31)], fill=skin)
    for i, (x, y) in enumerate([(31, 2), (27, 15), (21, 27)]):
        d.line((0, 4 + i * 6, x, y), fill=bone, width=2)
    d.line((0, 0, 31, 2), fill=bone, width=2)
    return image


def feather_texture(colors):
    """A bird's wing: rows of feathers, each row its own colour, longest at the tip."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for row, color in enumerate(colors):
        top = row * 32 // len(colors)
        for x in range(0, 32, 4):
            length = 32 // len(colors) + (3 if (x // 4) % 2 else 0) + x // 6
            d.rectangle((x, top, x + 3, min(31, top + length)), fill=color)
            d.line((x, top, x, min(31, top + length)), fill=tuple(max(0, c - 40) for c in color[:3]) + (255,))
    return image


def wings(kit, name, texture):
    for side, frm, to, uv in (("l", [-11, 10.4, 4], [5, 11, 13], [16, 0, 0, 16]),
                              ("p", [11, 10.4, 4], [27, 11, 13], [0, 0, 16, 16])):
        elements = [kit.element(frm, to, "#skin", faces=("up", "down"), uv=uv),
                    kit.element([frm[0], 10.2, 4], [to[0], 11.2, 5], "#skin", uv=[0, 0, 16, 1])]
        kit.pet_model(f"{name}_skrzydlo_{side}", {"skin": texture}, elements)


def ice_dragon(kit):
    el = kit.element
    skin = {"skin": kit.scales_texture("#bfe8ff", "#6aa8d8", "#ffffff"), "belly": kit.noise_texture("#f4fbff", "#d4ecfa", 503),
            "horn": kit.solid("#e8faff", "#9ad4f0"), "eye": kit.solid("#2ad4ff", "#ffffff"),
            "spike": kit.solid("#8adcff", "#4a9ad0")}
    body = [
        el([5, 5.5, 3.5], [11, 10.5, 12.5], "#skin"),
        el([5.5, 5, 4.5], [10.5, 5.5, 11.5], "#belly", faces=("down", "north", "south", "east", "west")),
        el([6.5, 8.5, 0], [9.5, 11.5, 3.5], "#skin"),
        el([5.5, 10, -4.5], [10.5, 14, 0.5], "#skin"),
        el([6.3, 10, -7.5], [9.7, 12.6, -4.5], "#skin"),
        el([6.6, 9.4, -7.2], [9.4, 10, -4.6], "#belly"),
        el([5.3, 12.4, -3.6], [6.0, 13.2, -2.2], "#eye", light=15),
        el([10.0, 12.4, -3.6], [10.7, 13.2, -2.2], "#eye", light=15),
        el([6.2, 14, -1.5], [7.2, 17.5, 0], "#horn", light=8),       # icicle horns
        el([8.8, 14, -1.5], [9.8, 17.5, 0], "#horn", light=8),
        el([7.5, 14, -3], [8.5, 15.6, -1.8], "#horn", light=8),
        el([7.5, 10.5, 5], [8.5, 12.6, 6.2], "#spike", light=8),
        el([7.5, 10.5, 8], [8.5, 13, 9.2], "#spike", light=8),
        el([7.5, 10.5, 11], [8.5, 12.2, 12], "#spike", light=8),
        el([6.8, 6.8, 12.5], [9.2, 9.2, 17.5], "#skin"),
        el([7.3, 7.3, 17.5], [8.7, 8.7, 22], "#skin"),
        el([6.8, 7.2, 22], [9.2, 9.6, 24.5], "#spike", light=8),     # a crystal at the end of the tail
        el([5.2, 2.5, 4.5], [6.8, 5.5, 6.5], "#skin"), el([9.2, 2.5, 4.5], [10.8, 5.5, 6.5], "#skin"),
        el([5.2, 2.5, 9.5], [6.8, 5.5, 11.5], "#skin"), el([9.2, 2.5, 9.5], [10.8, 5.5, 11.5], "#skin"),
    ]
    kit.pet_model("latajacy_lodowy_smok", skin, body)
    wings(kit, "latajacy_lodowy_smok", wing_texture((150, 214, 250, 235), (240, 252, 255, 255)))


def phoenix(kit):
    el, n = kit.element, kit.noise_texture
    tex = {"fire": n("#ff7a1e", "#e0500c", 510, light="#ffa63a"), "gold": n("#ffd23a", "#f0a818", 511, light="#fff08a"),
           "red": n("#d82a1a", "#a81808", 512, light="#f0503a"), "beak": kit.solid("#ffe9a0", "#c89a30"),
           "eye": kit.solid("#ffffff", "#2a1a10")}
    body = [
        el([5.6, 6, 4], [10.4, 10.6, 12], "#fire"),                  # body
        el([6, 5.5, 5], [10, 6, 11], "#gold", faces=("down", "north", "south", "east", "west")),
        el([6.6, 9, 1.5], [9.4, 12.5, 4.5], "#fire"),                # neck
        el([6, 11.5, -2], [10, 15, 2], "#fire"),                     # head
        el([7.2, 12, -4.4], [8.8, 13.4, -2], "#beak"),
        el([7.5, 11.4, -3.6], [8.5, 12, -2], "#beak"),
        el([5.8, 13.2, -1.2], [6.1, 14, -0.4], "#eye", light=15),
        el([9.9, 13.2, -1.2], [10.2, 14, -0.4], "#eye", light=15),
        el([7.4, 15, -1], [8.6, 17.4, 0.4], "#gold", light=12),      # the crest
        el([7.5, 15, 0.4], [8.5, 18.4, 1.6], "#red", light=12),
        el([7.5, 15, 1.6], [8.5, 17, 2.6], "#gold", light=12),
        el([6.4, 7, 12], [9.6, 9.6, 15], "#red"),                    # the tail spreads into three feathers
        el([7.2, 7.4, 15], [8.8, 8.8, 24], "#gold", light=12),
        el([4.8, 7.4, 14], [6.2, 8.6, 21], "#fire", light=12),
        el([9.8, 7.4, 14], [11.2, 8.6, 21], "#fire", light=12),
        el([7, 7, 24], [9, 9.2, 26], "#red", light=12),
        el([6.4, 3.6, 7], [7.4, 6, 8], "#beak"), el([8.6, 3.6, 7], [9.6, 6, 8], "#beak"),   # legs
    ]
    kit.pet_model("latajacy_feniks", tex, body)
    wings(kit, "latajacy_feniks", feather_texture([(216, 42, 26, 255), (255, 122, 30, 255), (255, 210, 58, 255)]))


def ghost(kit):
    el, n = kit.element, kit.noise_texture
    tex = {"sheet": n("#eef8ff", "#d4e8f8", 520, light="#ffffff"), "shade": n("#b8d4ec", "#9cbcdc", 521),
           "dark": kit.solid("#1a2444"), "blush": kit.solid("#ffb0c8")}
    body = [
        el([4, 5, 4], [12, 13, 12], "#sheet", light=6),
        el([5, 13, 5], [11, 14.4, 11], "#sheet", light=6),
        el([4, 3.4, 4], [6, 5, 6], "#shade", light=6), el([10, 3.4, 4], [12, 5, 6], "#shade", light=6),   # the wavy hem
        el([4, 3.4, 10], [6, 5, 12], "#shade", light=6), el([10, 3.4, 10], [12, 5, 12], "#shade", light=6),
        el([7, 2.6, 7], [9, 5, 9], "#shade", light=6),
        el([2.6, 7.4, 6.6], [4, 9.4, 8.6], "#sheet", light=6), el([12, 7.4, 6.6], [13.4, 9.4, 8.6], "#sheet", light=6),  # arms
        el([5.4, 9.4, 3.8], [7, 11.6, 4], "#dark"), el([9, 9.4, 3.8], [10.6, 11.6, 4], "#dark"),   # eyes
        el([7.3, 7.4, 3.8], [8.7, 8.8, 4], "#dark"),                 # an open mouth
        el([4.6, 8.4, 3.85], [5.4, 9, 4], "#blush"), el([10.6, 8.4, 3.85], [11.4, 9, 4], "#blush"),
    ]
    kit.pet_model("latajacy_duszek", tex, body)


def whale(kit):
    el, n = kit.element, kit.noise_texture
    tex = {"blue": n("#3a7ad8", "#2a5cb0", 530, light="#5a9af0"), "belly": n("#e8f4ff", "#c8dcf0", 531),
           "dark": kit.solid("#12203a"), "spray": kit.solid("#a8e8ff", "#6ac8f0")}
    body = [
        el([3.5, 5, -1], [12.5, 12, 11], "#blue"),                   # the big body
        el([4, 4.2, -0.4], [12, 5, 10], "#belly", faces=("down", "north", "south", "east", "west")),
        el([3.8, 5, -1.3], [12.2, 7.4, -1], "#belly"),               # the chin
        el([5, 6, 11], [11, 10.6, 15], "#blue"),
        el([6.4, 7, 15], [9.6, 9.6, 18.4], "#blue"),
        el([3.4, 7.6, 18.4], [12.6, 8.8, 21.4], "#blue"),            # the tail fin
        el([1, 5.4, 3], [3.5, 6.4, 7], "#blue"), el([12.5, 5.4, 3], [15, 6.4, 7], "#blue"),   # side fins
        el([3.3, 8.6, 0.6], [3.5, 9.8, 1.8], "#dark"), el([12.5, 8.6, 0.6], [12.7, 9.8, 1.8], "#dark"),
        el([7.5, 12, 3], [8.5, 14, 4], "#spray", light=15),          # the little fountain
        el([6.2, 14, 2.6], [7.4, 15.2, 4.4], "#spray", light=15), el([8.6, 14, 2.6], [9.8, 15.2, 4.4], "#spray", light=15),
        el([7.5, 15.2, 3], [8.5, 16, 4], "#spray", light=15),
    ]
    kit.pet_model("latajacy_wieloryb", tex, body)


def dinosaur(kit):
    """A walking pet: stands on y=0, so the plugin can put the model's bottom on the ground."""
    el, n = kit.element, kit.noise_texture
    tex = {"green": n("#5ac84a", "#3aa030", 540, light="#82e06a"), "belly": n("#f4e8a0", "#dccc7a", 541),
           "plate": n("#ff8a3a", "#e0641a", 542, light="#ffb060"), "dark": kit.solid("#16241a"),
           "tooth": kit.solid("#ffffff", "#d8d8d8")}
    body = [
        el([5, 4, 4], [11, 9.6, 12], "#green"),                      # body
        el([5.4, 3.5, 4.6], [10.6, 4, 11.4], "#belly", faces=("down", "north", "south", "east", "west")),
        el([6, 8, 1], [10, 12, 5], "#green"),                        # neck
        el([5.2, 10.6, -3.4], [10.8, 15.4, 2.4], "#green"),          # a big head
        el([5.6, 10.6, -5.4], [10.4, 13, -3.4], "#green"),           # the snout
        el([5.9, 10, -5], [10.1, 10.6, -1], "#belly"),               # the jaw
        el([6.2, 10.3, -5.45], [6.9, 10.9, -5.2], "#tooth"), el([9.1, 10.3, -5.45], [9.8, 10.9, -5.2], "#tooth"),
        el([5, 13, -2.2], [5.2, 14.4, -0.8], "#dark"), el([10.8, 13, -2.2], [11, 14.4, -0.8], "#dark"),
        el([7.4, 15.4, -1], [8.6, 16.6, 0.6], "#plate"),             # plates along the back
        el([7.4, 12, 3], [8.6, 13.4, 4.6], "#plate"), el([7.4, 9.6, 6], [8.6, 11.6, 7.8], "#plate"),
        el([7.4, 9.6, 9], [8.6, 11.2, 10.6], "#plate"),
        el([6, 5, 12], [10, 8.4, 16], "#green"), el([6.8, 5.4, 16], [9.2, 7.6, 20], "#green"),   # tail
        el([7.4, 5.8, 20], [8.6, 7, 23], "#green"),
        el([4.4, 0, 6.4], [6.6, 4.4, 9.4], "#green"), el([9.4, 0, 6.4], [11.6, 4.4, 9.4], "#green"),   # strong legs
        el([4.2, 0, 4.8], [6.8, 0.9, 6.4], "#green"), el([9.2, 0, 4.8], [11.8, 0.9, 6.4], "#green"),
        el([4.6, 6.4, 2.6], [5.4, 7.2, 4.6], "#green"), el([10.6, 6.4, 2.6], [11.4, 7.2, 4.6], "#green"),  # tiny arms
    ]
    kit.pet_model("pet_dinozaur", tex, body)


def crown(kit):
    el, n = kit.element, kit.noise_texture
    tex = {"gold": n("#ffd23a", "#e0a818", 550, light="#fff08a"), "red": kit.solid("#ff3a4a", "#c81830"),
           "blue": kit.solid("#3ac8ff", "#1a90d0"), "velvet": n("#8a1a3a", "#6a1028", 551)}
    parts = [el([3, 6, 3], [13, 8.4, 13], "#gold", light=6), el([3.6, 7, 3.6], [12.4, 9.4, 12.4], "#velvet")]
    for x, z in ((3, 3), (11.4, 3), (3, 11.4), (11.4, 11.4), (7.2, 3), (7.2, 11.4), (3, 7.2), (11.4, 7.2)):
        tall = 11.6 if (x == 7.2 or z == 7.2) else 10.4
        parts.append(el([x, 8.4, z], [x + 1.6, tall, z + 1.6], "#gold", light=6))
        parts.append(el([x + 0.3, tall, z + 0.3], [x + 1.3, tall + 1, z + 1.3], "#red" if tall > 11 else "#blue", light=15))
    parts += [el([7.2, 6.6, 2.8], [8.8, 7.8, 3], "#red", light=15), el([7.2, 6.6, 13], [8.8, 7.8, 13.2], "#red", light=15),
              el([2.8, 6.6, 7.2], [3, 7.8, 8.8], "#blue", light=15), el([13, 6.6, 7.2], [13.2, 7.8, 8.8], "#blue", light=15)]
    kit.pet_model("korona", tex, parts)


def planet(kit):
    el, n = kit.element, kit.noise_texture
    tex = {"rock": n("#c86ad8", "#8a3aa8", 560, light="#f0a0ff"), "band": n("#ffcb45", "#e09a20", 561, light="#fff0a0"),
           "ring": kit.solid("#58ffff", "#00c8d4"), "moon": n("#e8ecf4", "#b8c0d0", 562)}
    parts = [
        el([4.5, 4.5, 4.5], [11.5, 11.5, 11.5], "#rock"),
        el([5.2, 11.5, 5.2], [10.8, 12.2, 10.8], "#rock"), el([5.2, 3.8, 5.2], [10.8, 4.5, 10.8], "#rock"),
        el([3.8, 5.2, 5.2], [4.5, 10.8, 10.8], "#rock"), el([11.5, 5.2, 5.2], [12.2, 10.8, 10.8], "#rock"),
        el([5.2, 5.2, 3.8], [10.8, 10.8, 4.5], "#rock"), el([5.2, 5.2, 11.5], [10.8, 10.8, 12.2], "#rock"),
        el([4.4, 8.6, 4.4], [11.6, 9.6, 11.6], "#band"),
        el([0.6, 7.7, 1.6], [15.4, 8.3, 3], "#ring", light=15), el([0.6, 7.7, 13], [15.4, 8.3, 14.4], "#ring", light=15),
        el([0.6, 7.7, 3], [2, 8.3, 13], "#ring", light=15), el([14, 7.7, 3], [15.4, 8.3, 13], "#ring", light=15),
        el([13.4, 11.4, 2], [15.4, 13.4, 4], "#moon", light=10),
    ]
    kit.pet_model("planeta", tex, parts)


MODELS = ("latajacy_lodowy_smok", "latajacy_feniks", "latajacy_duszek", "latajacy_wieloryb", "pet_dinozaur",
          "korona", "planeta")


def build(kit):
    for make in (ice_dragon, phoenix, ghost, whale, dinosaur, crown, planet):
        make(kit)


def winged(name):
    return tuple((f"{name}_skrzydlo_{side}", (0, 0, 0)) for side in "lp") if name in (
        "latajacy_lodowy_smok", "latajacy_feniks") else ()


if __name__ == "__main__":
    import generator
    import render3d
    build(generator)
    size = 256
    board = Image.new("RGBA", (4 * size, 2 * size), (16, 36, 58, 255))
    for i, name in enumerate(MODELS):
        board.alpha_composite(render3d.item(name, size=size, yaw=145, parts=winged(name))[0], ((i % 4) * size, (i // 4) * size))
    board.save(sys.argv[1])
