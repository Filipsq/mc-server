"""Compact animal portraits and travel islands for Łowcy. Keys match Species and Zone."""
from PIL import Image, ImageDraw, ImageEnhance

from tiles3d import island, tree
from voxels import Scene


ZONES = ("laka", "las", "sawanna", "pustynia", "dzungla", "bagno", "grzyby", "tajga",
         "szczyty", "tundra", "jaskinie", "glebiny", "karmazynowy", "wypaczony", "dolina_dusz", "end")


def landscape(zone, ground):
    """One small floating island with a landmark that reads at inventory scale."""
    scene = Scene()
    rock = "#443255" if zone in ("karmazynowy", "wypaczony", "dolina_dusz", "end") else "#98633d"
    island(scene, 7, 7, ground, dirt=rock)
    block = scene.box
    if zone == "laka":
        for x, y, color in [(1, 3, "#ff4766"), (4, 2, "#fefb83"), (4, 5, "#f4feff")]:
            block(x, y, 1, 1, 1, 2, "#239242")
            block(x, y, 3, 1, 1, 1, color)
    elif zone == "sawanna":
        block(3, 3, 1, 1, 1, 4, "#865236")
        block(1, 1, 5, 5, 4, 1, "#c2cf30")
        block(1, 3, 6, 3, 2, 1, "#ffe63d")
    elif zone == "pustynia":
        block(3, 3, 1, 1, 1, 5, "#289b50")
        for x in (1, 4):
            block(x, 3, 2, 2, 1, 1, "#51cf54")
        block(1, 3, 3, 1, 1, 2, "#51cf54")
        block(5, 3, 3, 1, 1, 1, "#51cf54")
        block(3, 3, 6, 1, 1, 1, "#ff4571")
    elif zone in ("las", "dzungla", "bagno", "tajga"):
        leaf = {"las": "#64d436", "dzungla": "#1fe891", "bagno": "#8fba46", "tajga": "#2a936f"}[zone]
        tree(scene, 1, 1, 1, leaf, 5 if zone == "dzungla" else 3)
        tree(scene, 4, 2, 1, leaf, 2)
        if zone == "bagno":
            block(0, 5, 0, 7, 2, 1, "#339ddd")
        if zone == "tajga":
            block(2, 2, 6, 1, 1, 1, "#ffffff")
    elif zone in ("grzyby", "karmazynowy", "wypaczony"):
        cap = {"grzyby": "#fd344d", "karmazynowy": "#ac1146", "wypaczony": "#1ce6b8"}[zone]
        stem = "#fff1bd" if zone == "grzyby" else "#602b6a"
        block(2, 2, 1, 2, 2, 4, stem)
        block(1, 1, 5, 4, 4, 2, cap)
        for x, y in ((1, 2), (3, 1), (3, 4)):
            block(x, y, 6, 1, 1, 1, "#fff396")
    else:
        body, tip = {
            "szczyty": ("#798195", "#f7ffff"), "tundra": ("#69bfff", "#e7ffff"),
            "jaskinie": ("#8855df", "#e6a3ff"), "glebiny": ("#ff557e", "#ffa886"),
            "dolina_dusz": ("#16cce4", "#e4ffff"), "end": ("#241933", "#e875ff"),
        }[zone]
        for x, y, height in ((1, 1, 6), (4, 1, 4), (2, 4, 2)):
            block(x, y, 1, 2, 2, height, body)
            block(x, y, height + 1, 2, 2, 1, tip)
    picture, _ = scene.render(8, light=1.15)
    picture.thumbnail((32, 32), Image.Resampling.LANCZOS)
    icon = Image.new("RGBA", (32, 32))
    icon.alpha_composite(picture, ((32 - picture.width) // 2, (32 - picture.height) // 2))
    return icon


def locked(island_icon, milestone):
    result = ImageEnhance.Color(island_icon).enhance(0.55)
    result = ImageEnhance.Brightness(result).enhance(0.68)
    d = ImageDraw.Draw(result)
    rim = "#17122e"
    bright, shade = ("#fff187", "#ee9222") if milestone else ("#f0f3ff", "#95a2d4")
    d.rounded_rectangle((17, 11, 28, 24), 5, fill=rim)
    d.rounded_rectangle((19, 13, 26, 22), 3, outline=bright, width=2)
    d.rounded_rectangle((14, 17, 31, 31), 3, fill=shade, outline=rim, width=2)
    d.rectangle((16, 19, 29, 21), fill=bright)
    if milestone:
        d.polygon([(23, 19), (25, 22), (29, 23), (26, 25), (27, 29),
                   (23, 27), (19, 29), (20, 25), (17, 23), (21, 22)], fill="#822dbd")
    else:
        d.ellipse((21, 21, 24, 24), fill=rim)
        d.rectangle((22, 24, 23, 26), fill=rim)
    return result


def build(g):
    def item(name, texture):
        g.model("minecraft:item/generated", "mchosting:item/lowy/" + texture, "lowy", "kolekcja", name)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/lowy/kolekcja/" + name}},
                     "items", "lowy", "kolekcja", name + ".json")

    arrow = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(arrow)
    draw.polygon([(2, 6), (8, 6), (8, 2), (14, 8), (8, 14), (8, 10), (2, 10)], fill="#78e6cc")
    draw.line([(2, 6), (8, 6), (8, 2), (13, 7)], fill="#defff5")
    for name, icon in (("dalej", arrow), ("wstecz", arrow.transpose(Image.Transpose.FLIP_LEFT_RIGHT))):
        g.save(icon, "textures", "item", "lowy", "kolekcja", name + ".png")
        item(name, "kolekcja/" + name)

    # Share book_animal textures but omit the oversized book GUI transform.
    for species in g.ANIMALS:
        item(species, "ksiega/" + species)

    for zone, (_, ground, _) in zip(ZONES, g.BOOK_ZONES, strict=True):
        picture = landscape(zone, ground)
        variants = {"": picture, "_blokada": locked(picture, False)}
        if zone in ("bagno", "jaskinie", "end"):
            variants["_cel"] = locked(picture, True)
        for suffix, icon in variants.items():
            name = "krainy/" + zone + suffix
            g.save(icon, "textures", "item", "lowy", "kolekcja", name + ".png")
            item(name, "kolekcja/" + name)
