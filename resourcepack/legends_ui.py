"""Candy-colored Legends menus, currency icons and combat HUD."""
from PIL import Image, ImageDraw


MENUS = (
    (6, "#b65bd9", ()),
    (6, "#d46dbc", ()),
    (6, "#36bfc9", ()),
    (6, "#5189ed", ((29, "Jajka", "#ac64e8"), (33, "Portale", "#32bda6"))),
    (3, "#aa63e0", ()),
    (6, "#a979ec", ()),
)


def candy(d, box, color, radius, g):
    x, y, right, bottom = box
    rgb = g.hexrgb(color)[:3]
    d.rounded_rectangle((x, y + 3, right, bottom), radius=radius, fill=g.mix(rgb, (30, 11, 58), .68))
    d.rounded_rectangle((x, y, right, bottom - 2), radius=radius, fill=rgb,
                        outline=g.mix(rgb, (26, 13, 57), .40), width=1)
    if right - x > 10:
        d.line((x + radius, y + 2, right - radius, y + 2),
               fill=g.mix(rgb, (255, 255, 255), .57), width=1)


def window(g, rows, accent, buttons):
    width, height = 176, 114 + rows * 18
    panel = Image.new("RGBA", (width, height))
    d = ImageDraw.Draw(panel)
    d.rounded_rectangle((0, 0, width - 1, height - 1), radius=8,
                        fill="#563772", outline="#341a51", width=2)
    d.rounded_rectangle((3, 3, width - 4, height - 4), radius=6,
                        fill="#faeaff", outline="#ffcfff", width=1)
    candy(d, (3, 2, width - 4, 15), accent, 5, g)
    occupied = {slot + offset for slot, _, _ in buttons for offset in (0, 1, 9, 10)}
    for slot in range(rows * 9):
        x, y = 7 + slot % 9 * 18, 17 + slot // 9 * 18
        if slot not in occupied:
            d.rounded_rectangle((x, y, x + 17, y + 17), radius=4, fill="#eddbff", outline="#d9bce9")
    if accent == "#b65bd9":
        for col, color in ((2, "#199ab2"), (4, "#7045db"), (6, "#da3670")):
            x, y = 7 + col * 18, 17 + 3 * 18
            candy(d, (x, y, x + 17, y + 17), color, 4, g)
    for slot, label, color in buttons:
        x, y = 7 + slot % 9 * 18, 17 + slot // 9 * 18
        candy(d, (x, y, x + 35, y + 35), color, 7, g)
        lines = label.split(" ")
        for i, line in enumerate(lines):
            d.text((x + 17, y + 18 + (i - (len(lines) - 1) / 2) * 11), line,
                   font=g.font(8), anchor="mm", fill="#ffffff", stroke_width=1, stroke_fill="#4c295e")
    for i in range(36):
        x = 7 + i % 9 * 18
        y = 31 + rows * 18 + i // 9 * 18 + (4 if i >= 27 else 0)
        d.rounded_rectangle((x, y, x + 17, y + 17), radius=4, fill="#eddbff", outline="#d9bce9")
    return panel


def icon(index):
    image = Image.new("RGBA", (11, 9))
    d = ImageDraw.Draw(image)
    if index == 0:
        d.polygon([(0, 3), (3, 0), (7, 0), (10, 3), (5, 8)], fill="#39d9fa", outline="#1c5599")
        d.polygon([(2, 3), (4, 1), (6, 1), (5, 6)], fill="#b9ffff")
    elif index == 1:
        d.polygon([(0, 7), (0, 3), (5, 0), (10, 3), (10, 7), (5, 8)], fill="#66e5ae", outline="#236869")
        d.polygon([(3, 4), (5, 2), (7, 4), (5, 6)], fill="#eaffc6")
    else:
        fill, shine, edge = (("#ffbe39", "#ffe4a0", "#a14e20") if index == 2
                             else ("#e180ff", "#ffcbff", "#732b9f"))
        d.ellipse((1, 0, 10, 8), fill=fill, outline=edge)
        d.arc((3, 1, 8, 7), 184, 317, fill=shine, width=2)
        d.line((5, 3, 5, 6), fill=edge)
    return image


def health(value, g):
    image = Image.new("RGBA", (104, 16))
    d = ImageDraw.Draw(image)
    candy(d, (0, 0, 103, 15), "#552c66", 5, g)
    width = round(98 * value / 100)
    if width:
        color = "#f95688" if value <= 25 else "#ffad53" if value <= 50 else "#32cf9c"
        d.rounded_rectangle((3, 3, 2 + width, 11), radius=3, fill=color)
        d.line((3, 4, 2 + width, 4), fill="#ffefef")
    d.text((51, 7), f"HP {value} / 100", font=g.font(10), anchor="mm", fill="white",
           stroke_width=1, stroke_fill="#44214f")
    return image


def badge(value, label, color, g):
    image = Image.new("RGBA", (51, 13))
    d = ImageDraw.Draw(image)
    candy(d, (0, 0, 50, 12), color, 4, g)
    d.text((4, 5), label, font=g.font(8), anchor="lm", fill="white", stroke_width=1, stroke_fill="#392553")
    d.text((46, 5), value, font=g.font(8), anchor="rm", fill="white", stroke_width=1, stroke_fill="#392553")
    return image


def build(g):
    providers = []

    def sprite(name, image, first, height, ascent):
        g.save(image, "textures", "font", "legends_ui", name + ".png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/legends_ui/{name}.png",
                          "height": height, "ascent": ascent, "chars": [chr(first)]})

    def atlas(name, images, first, ascent):
        width, height = images[0].size
        if ascent > height:
            extended = []
            for image in images:
                backing = Image.new("RGBA", (width, ascent))
                backing.paste(image, (0, 0))
                extended.append(backing)
            images, height = extended, ascent
        columns = 8
        rows = (len(images) + columns - 1) // columns
        atlas_image = Image.new("RGBA", (width * columns, height * rows))
        for i, image in enumerate(images):
            atlas_image.paste(image, ((i % columns) * width, (i // columns) * height))
        chars = [("".join(chr(first + k) for k in range(i * columns, min((i + 1) * columns, len(images))))
                  .ljust(columns, "\0")) for i in range(rows)]
        g.save(atlas_image, "textures", "font", "legends_ui", name + ".png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/legends_ui/{name}.png",
                          "height": height, "ascent": ascent, "chars": chars})

    for index, (rows, accent, buttons) in enumerate(MENUS):
        panel = window(g, rows, accent, buttons)
        for q in range(4):
            x, y = (q % 2) * 88, (q // 2) * 111
            tile = panel.crop((x, y, x + 88, y + 111))
            # Keep each tile's horizontal glyph advance identical at rounded edges.
            tile.putpixel((87, 108), (0, 0, 0, 1))
            sprite(f"menu_{index}_{q}", tile, 0xE200 + index * 4 + q, 111, g.ascent_for(y))
    for index in range(4):
        sprite(f"currency_{index}", icon(index), 0xE300 + index, 9, 8)
    atlas("health", [health(value, g) for value in range(101)], 0xE400, 25)
    statuses = ["✓"] + [f"{i}s" for i in range(1, 61)] + ["—"]
    atlas("weapon", [badge(value, "PPM", "#c17735", g) for value in statuses[:61]], 0xE480, 8)
    atlas("ultimate", [badge(f"{i}%", "ULT", "#a95cce", g) for i in range(101)], 0xE4C0, 8)
    for index, color in enumerate(("#a961e0", "#479ec9", "#2c9e8d", "#d6648b")):
        atlas(f"helper_{index}", [badge(value, str(index + 2), color, g) for value in statuses],
              0xE540 + index * 0x40, -6 - 14 * (index // 2))
    advances = {chr(base + bit): sign * (1 << bit)
                for base, sign in ((0xF801, -1), (0xF811, 1)) for bit in range(9)}
    providers.append({"type": "space", "advances": advances})
    g.write_json({"providers": providers}, "font", "legends_ui.json")
    g.write_json({"model": {"type": "minecraft:empty"}}, "items", "legendy", "empty.json")

    # Pixel digits stay crisp at the native inventory resolution.
    digits = {"1": ("010", "110", "010", "010", "111"),
              "4": ("101", "101", "111", "001", "001"),
              "0": ("111", "101", "101", "101", "111"),
              "x": ("000", "101", "010", "101", "000")}
    for count, accent in ((1, "#058eae"), (4, "#6635bd"), (10, "#ba285c")):
        for enabled in (True, False):
            key = "buy_" + str(count) + ("" if enabled else "_locked")
            image = Image.new("RGBA", (16, 16))
            draw = ImageDraw.Draw(image)
            candy(draw, (0, 0, 15, 15), accent if enabled else "#635b79", 4, g)
            label = "x" + str(count)
            left = (17 - 4 * len(label)) // 2
            for index, digit in enumerate(label):
                for row, pattern in enumerate(digits[digit]):
                    for col, bit in enumerate(pattern):
                        if bit == "1":
                            draw.point((left + 4 * index + col, 5 + row), fill="#ffffff")
            g.save(image, "textures", "item", "legendy", key + ".png")
            g.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": "mchosting:item/legendy/" + key}},
                         "models", "item", "legendy", key + ".json")
            g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + key}},
                         "items", "legendy", key + ".json")

    arrow = [(2, 8), (7, 3), (7, 6), (14, 6), (14, 10), (7, 10), (7, 13)]
    back = [(2, 7), (7, 2), (7, 5), (11, 5), (14, 8), (14, 13),
            (11, 13), (11, 9), (10, 8), (7, 8), (7, 12)]
    for key, shape, color, shadow in (
            ("nav_previous", arrow, "#b0faff", "#134a89"),
            ("nav_next", [(16 - x, y) for x, y in arrow], "#b0faff", "#134a89"),
            ("nav_back", back, "#ffe296", "#84471d")):
        image = Image.new("RGBA", (16, 16))
        draw = ImageDraw.Draw(image)
        draw.polygon([(x, y + 1) for x, y in shape], fill=shadow, outline="#1c1732")
        draw.polygon(shape, fill=color, outline=shadow)
        g.save(image, "textures", "item", "legendy", key + ".png")
        g.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": "mchosting:item/legendy/" + key}},
                     "models", "item", "legendy", key + ".json")
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + key}},
                     "items", "legendy", key + ".json")
