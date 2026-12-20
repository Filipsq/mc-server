"""Previews of the guild windows with example data, composed like the game draws them.

The live text and item positions copy the Java screens (GuildMenu, GuildTreeScreens,
GuildMoneyScreens, GuildPeopleScreens, GuildChronicleScreen). Run:
``python3 legendy_gui_guild.py preview <folder>``.
"""
import os
import random

from PIL import Image, ImageDraw

import legendy_gui as g
import legendy_gui_guild as gg
import legendy_gui_guild_text as live

GOLD, TEXT, MUTED, TURQ = "#F6C453", "#F1F5FF", "#9AA8C4", "#20D6C7"
SUCCESS, WARNING, ERROR, LOCKED = "#64E99B", "#FFB454", "#FF6464", "#505A70"
ICONS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting", "textures", "item",
                     "legendy", "ui")
GLYPHS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting", "textures", "font",
                      "legendy_gui")


class Shot:
    def __init__(self, window):
        gg.g = g
        self.image = dict(gg.WINDOWS)[window]()

    def text(self, size, x, y, value, color, align="l", max_w=0):
        if max_w and live.width(size, value) > max_w:
            while value and live.width(size, value + "…") > max_w:
                value = value[:-1]
            value = value.rstrip() + "…"
        w = live.width(size, value)
        x = x - w // 2 if align == "c" else x - w if align == "r" else x
        live.render(g, self.image, size, x, y, value, color)

    def icon(self, slot, name, area="guild"):
        path = os.path.join(ICONS, area, name + ".png")
        picture = Image.open(path).convert("RGBA")
        if picture.height > picture.width:
            picture = picture.crop((0, picture.width * 3, picture.width, picture.width * 4))
        picture = picture.resize((32, 32), Image.NEAREST)
        x, y = g.slot_xy(slot)
        self.image.alpha_composite(picture, (2 * (x + 1), 2 * (y + 1)))

    def head(self, slot, seed):
        rnd = random.Random(seed)
        skin = rnd.choice(["#F2C29B", "#C98E64", "#8D5A3B", "#F7D7B5"])
        hair = rnd.choice(["#3B2A1A", "#D9B060", "#1A1A1A", "#A23A1E", "#6B4A2E"])
        face = Image.new("RGBA", (8, 8), g.rgb(skin))
        d = ImageDraw.Draw(face)
        d.rectangle((0, 0, 7, 1), fill=g.rgb(hair))
        d.point((0, 2), fill=g.rgb(hair))
        d.point((7, 2), fill=g.rgb(hair))
        d.point((2, 4), fill=g.rgb("#FFFFFF"))
        d.point((5, 4), fill=g.rgb("#FFFFFF"))
        d.point((1, 4), fill=g.rgb("#2E5FA8"))
        d.point((6, 4), fill=g.rgb("#2E5FA8"))
        d.line((3, 6, 4, 6), fill=g.rgb("#7A4030"))
        face = face.resize((24, 24), Image.NEAREST)
        x, y = g.slot_xy(slot)
        self.image.alpha_composite(face, (2 * (x + 1) + 4, 2 * (y + 1) + 4))

    def nav(self, back=True, home=True, close=True, prev=False, next_=False):
        for flag, slot, name in ((back, 45, "back"), (home, 49, "home"), (close, 53, "close"), (prev, 47, "previous"),
                                 (next_, 51, "next")):
            if flag:
                self.icon(slot, name, "common")

    def glyph(self, name, x, top, color):
        picture = Image.open(os.path.join(GLYPHS, f"guild_{name}.png")).convert("RGBA")
        tint = g.rgb(color)
        px = picture.load()
        for yy in range(picture.height):
            for xx in range(picture.width):
                r, gg_, b, a = px[xx, yy]
                px[xx, yy] = (r * tint[0] // 255, gg_ * tint[1] // 255, b * tint[2] // 255, a)
        self.image.alpha_composite(picture, (2 * x, 2 * top))

    def save(self, folder, name):
        out = self.image.resize((self.image.width * 2, self.image.height * 2), Image.NEAREST)
        out.save(os.path.join(folder, name + ".png"))


def header(shot, prefix, value):
    w = live.width("l", prefix) + live.width("l", value)
    x = 88 - w // 2
    shot.text("l", x, 4, prefix, TEXT)
    shot.text("l", x + live.width("l", prefix), 4, value, GOLD)


def home(folder):
    s = Shot("home_manager")
    header(s, "Gildia • ", "smocza_straz")
    s.text("m", 46, 20, "Lider: ", MUTED)
    s.text("m", 46 + live.width("m", "Lider: "), 20, "Fiqmi", TEXT)
    s.text("s", 46, 31, "6 członków • 3 online", MUTED)
    for b, rank in enumerate((4, 2, 1)):
        for i in range(rank):
            s.glyph("seg_home", 48 + b * 25 + i * 3, gg.HOME_BAR_Y, gg.BRANCH_COLORS[b])
    s.text("s", 26, 62, "3 online", SUCCESS, max_w=34)
    s.text("s", 26, 80, "5 wolnych", MUTED, max_w=34)
    s.text("s", 26, 98, "Ty: #2", MUTED, max_w=34)
    s.text("s", 134, 62, "48 250 PG", GOLD, max_w=34)
    s.text("s", 134, 80, "263 tys. PG", MUTED, max_w=34)
    s.text("s", 134, 98, "128 wygr.", MUTED, max_w=34)
    s.text("m", 88, 95, "7 / 21", GOLD, "c")
    for slot, name in ((18, "members"), (27, "invite"), (36, "ranking"), (24, "treasury"), (33, "stats"),
                       (42, "bosses")):
        s.icon(slot, name)
    s.nav()
    s.save(folder, "01_panel_lider")


def noguild(folder):
    s = Shot("noguild")
    s.text("s", 122, 35, "2 aktywne", SUCCESS)
    s.text("s", 103, 43, "ważne 5 minut", MUTED)
    for i, (guild, who) in enumerate((("smocza_straz", "Fiqmi"), ("nocne_wilki", "Nika"))):
        y = 53 + 18 * i
        s.text("s", 83, y + 2, guild, GOLD, max_w=50)
        s.text("s", 83, y + 10, "od " + who, MUTED, max_w=50)
        s.icon(25 + 9 * i, "check")
        s.icon(26 + 9 * i, "cross")
    s.text("s", 26, 90, "Twoje punkty gildii", MUTED)
    s.text("m", 26, 97, "1 250 PG", GOLD)
    s.icon(36, "coins_2")
    s.nav()
    s.save(folder, "02_bez_gildii")


def tree(folder, mask=0b1_0000011_0011011, bank=48250, goal=5):
    s = Shot("tree")
    cost = (10000, 25000, 25000, 60000, 90000, 90000, 250000)
    parents = ((), (0,), (0,), (1, 2), (3,), (3,), (4, 5))

    def owned(i):
        return mask >> i & 1

    def available(i):
        if owned(i):
            return False
        b, n = divmod(i, 7)
        ps = [owned(b * 7 + p) for p in parents[n]]
        return True if not ps else all(ps) if n == 6 else any(ps)

    for b in range(3):
        rank = bin(mask >> (7 * b) & 127).count("1")
        s.text("s", 7 + 54 * b + 51, 5, f"{rank}/7", gg.BRANCH_COLORS[b], "r")
        for parent, child in gg.EDGES:
            if owned(b * 7 + parent):
                x, level, shape = gg.edge_geometry(b, parent, child)
                s.glyph(f"edge_{level}_{'a' if shape == chr(92) else 'b'}", x, 26 + 18 * level - 1,
                        SUCCESS if owned(b * 7 + child) else GOLD)
    for i in range(21):
        n = i % 7
        state = ("maxed" if n == 6 else "owned") if owned(i) else (
            "available" if bank >= cost[n] else "short") if available(i) else "locked"
        s.icon(gg.node_slot(i), f"node_{i}_{state}")
    s.text("m", 29, 115, f"{bank:,}".replace(",", "\u202F") + " PG", GOLD, max_w=48)
    s.text("s", 102, 116, "Prawy filar" if goal is None else "Młot wojenny", TEXT, max_w=48)
    s.icon(49, "help")
    s.nav(home=False)
    s.save(folder, "03_drzewko")


def node(folder):
    s = Shot("node")
    s.icon(10, "node_4_available")
    s.text("l", 66, 19, "Płonący miecz", gg.BRANCH_COLORS[0], max_w=102)
    s.text("s", 66, 31, "Furia • Lewy filar • gałąź 4/7", MUTED, max_w=102)
    s.text("s", 66, 40, "Teraz: +12% obrażeń broni", TEXT, max_w=102)
    s.text("s", 66, 49, "Po zakupie: +15% obrażeń broni", SUCCESS, max_w=102)
    s.text("s", 66, 58, "Premia działa od następnej wyprawy", MUTED, max_w=102)
    s.text("m", 34, 79, "90 000 PG", GOLD, "c", 50)
    s.text("m", 88, 79, "112 400 PG", TEXT, "c", 50)
    s.text("m", 142, 79, "0 ✓", SUCCESS, "c", 50)
    s.text("s", 12, 91, "Skarbiec po zakupie: 22 400 PG", SUCCESS, max_w=152)
    s.text("s", 12, 98, "Wymaga: Splot", MUTED, max_w=152)
    s.text("m", 88, 112, "Potwierdź zakup za 90 000 PG", SUCCESS, "c", 86)
    s.icon(46, "flag")
    s.nav(home=False)
    s.save(folder, "04_ulepszenie_potwierdzenie")


def treasury(folder):
    s = Shot("treasury")
    s.text("l", 66, 25, "48 250 PG", GOLD)
    s.text("s", 58, 44, "1 250 PG", TEXT)
    s.text("s", 112, 44, "12 000 PG", TEXT)
    s.text("s", 17, 55, "✓ Wpłacono 500 PG — dziękujemy!", SUCCESS, max_w=150)
    for i in range(int(50 * 48250 / 90000)):
        s.glyph("seg_goal", 12 + 3 * i, gg.GOAL_BAR_Y, GOLD)
    icons = ("coins_1", "coins_2", "coins_off", "coins_off", "sack", "quill")
    for i in range(6):
        first = 27 + 9 * (i // 3) + 3 * (i % 3)
        x, y = g.slot_xy(first)
        s.icon(first, icons[i])
        if i in (2, 3):
            s.text("s", x + 19, y + 10, "za mało", WARNING, max_w=34)
        elif i == 4:
            s.text("s", x + 19, y + 10, "1 250 PG", GOLD, max_w=34)
        elif i == 5:
            s.text("s", x + 19, y + 10, "na czacie", MUTED, max_w=34)
    s.icon(1, "sparkle")
    s.nav()
    s.save(folder, "05_skarbiec_po_wplacie")


def deposit(folder):
    s = Shot("deposit")
    s.text("l", 88, 50, "500 PG", GOLD, "c")
    s.text("s", 88, 64, "Twoje PG: 1 250 → 750", TEXT, "c")
    s.text("s", 88, 73, "Skarbiec: 48 250 → 48 750", MUTED, "c")
    s.icon(36, "check")
    s.icon(41, "cross")
    s.nav(home=False)
    s.save(folder, "06_potwierdzenie_wplaty")


PEOPLE = (("Fiqmi", 12000, "Lider", 61), ("Nika", 8500, "Zastępca", 34), ("Miro", 8500, "Członek", 12),
          ("Zuzia_PL", 2300, "Członek", 5), ("Kacper2011", 300, "poza gildią", 0))


def ranking(folder):
    s = Shot("ranking")
    places = (1, 2, 2, 4, 5)
    for r, (name, amount, role, _) in enumerate(PEOPLE):
        y = 17 + 18 * r
        s.head(9 * r, name)
        if places[r] <= 3:
            s.icon(9 * r + 1, f"medal_{places[r]}")
        else:
            s.text("m", 34, y + 5, f"#{places[r]}", MUTED, "c")
        me = name == "Nika"
        s.text("m", 46, y + 1, name, TURQ if me else TEXT, max_w=70)
        s.text("s", 46, y + 10, ("to ty • " if me else "") + role, MUTED, max_w=70)
        s.text("m", 166, y + 5, f"{amount:,}".replace(",", "\u202F") + " PG", GOLD if places[r] == 1 else TEXT, "r")
    s.text("s", 88, 128, "Ty: #2 • strona 1/2", MUTED, "c")
    s.nav(next_=True)
    s.save(folder, "07_ranking")


def chronicle(folder):
    s = Shot("chronicle")
    rows = (("deposit", "Nika wpłaca 500 PG", "Dziś • 18:42", "Wpłata", GOLD),
            ("boss", "Fiqmi i Nika pokonują: loch 23 • Grota", "Dziś • 17:12", "Boss pokonany", ERROR),
            ("upgrade", "Fiqmi kupuje Furia • Splot ostrzy", "Wczoraj • 21:35", "Ulepszenie", TURQ),
            ("join", "Miro dołącza", "Wczoraj • 16:07", "Dołączenie", SUCCESS),
            ("other", "17.12 stary wpis bez rozpoznanej akcji", "data nieznana", "Wpis", MUTED))
    for r, (icon, text, when, kind, color) in enumerate(rows):
        y = 17 + 18 * r
        s.icon(9 * r, "event_" + icon)
        s.text("m", 26, y + 1, text, TEXT, max_w=140)
        s.text("s", 26, y + 10, when, MUTED, max_w=80)
        s.text("s", 166, y + 10, kind, color, "r", 60)
    s.text("s", 88, 128, "Wszystko • strona 1/4", MUTED, "c")
    s.icon(46, "filter")
    s.nav(next_=True)
    s.save(folder, "08_kronika")


def members(folder):
    s = Shot("members")
    online = (True, True, False, False, True)
    for r, (name, amount, role, wins) in enumerate(PEOPLE[:4] + (("Ola", 0, "Członek", 1),)):
        y = 17 + 18 * r
        s.head(9 * r, name)
        s.text("m", 26, y + 1, name, TEXT, max_w=80)
        status = "w Legendach" if online[r] else "offline"
        s.text("s", 26, y + 10, f"{role} • {status}", SUCCESS if online[r] else MUTED, max_w=80)
        s.text("s", 166, y + 2, f"{amount:,}".replace(",", "\u202F") + " PG", GOLD, "r")
        s.text("s", 166, y + 10, f"{wins} wygr.", MUTED, "r")
    s.text("s", 88, 128, "6 w gildii • 3 online • 1/2", MUTED, "c")
    s.icon(46, "invite")
    s.nav(next_=True)
    s.save(folder, "09_czlonkowie")


def profile(folder):
    s = Shot("profile")
    s.head(1, "Miro")
    s.icon(10, "role_member")
    s.text("l", 50, 20, "Miro", TEXT)
    s.text("s", 50, 33, "Członek", MUTED)
    s.text("s", 50, 42, "offline", MUTED)
    s.text("m", 34, 61, "8 500 PG", GOLD, "c", 50)
    s.text("m", 88, 61, "12", TEXT, "c", 50)
    s.text("m", 142, 61, "Wczoraj", TEXT, "c", 50)
    for i, (label, sub, icon, on) in enumerate((("Awansuj", "na zastępcę", "role_officer", True),
                                                ("Przekaż", "przywództwo", "role_leader", True),
                                                ("Usuń", "z gildii", "event_kick", True))):
        s.icon(27 + 3 * i, icon)
        s.text("m", 34 + 54 * i, 91, label, TEXT if on else LOCKED, "c", 52)
        s.text("s", 34 + 54 * i, 100, sub, MUTED, "c", 52)
    s.nav()
    s.save(folder, "10_profil")


def invite(folder):
    s = Shot("invite")
    for i in range(13):
        s.head(i, f"p{i}")
    s.icon(36, "search")
    s.text("s", 83, 91, "Online bez gildii: 13", TEXT)
    s.text("s", 83, 98, "Ważne 5 minut", MUTED)
    s.text("s", 88, 128, "Strona 1/1", MUTED, "c")
    s.nav()
    s.save(folder, "11_zapros")


def stats(folder):
    s = Shot("stats")
    for y, value, color in zip(gg.STATS_Y_NOW, ("33 300 PG", "4", "128"), (GOLD, TEXT, TEXT)):
        s.text("s", 165, y + 1, value, color, "r")
    for y, value, color in zip(gg.STATS_Y_ALL, ("48 250 PG", "7/21 • 215 000 PG", "263 250 PG", "229 950 PG"),
                               (TEXT, TEXT, GOLD, MUTED)):
        s.text("s", 165, y + 1, value, color, "r")
    s.text("s", 88, 128, "Ranking: wpłaty od aktualizacji", MUTED, "c", 116)
    s.icon(47, "help")
    s.nav()
    s.save(folder, "12_statystyki")


def bosses(folder):
    s = Shot("bosses")
    s.text("m", 50, 20, "Zwycięstwa: 128", TEXT)
    s.text("s", 50, 31, "od aktualizacji panelu", MUTED, max_w=116)
    s.text("s", 50, 40, "Ostatnio: Dziś • Fiqmi i Nika", MUTED, max_w=116)
    s.text("s", 10, 54, "Rajd Noxa • dziś 18/30", TEXT, max_w=94)
    for i in range(18):
        s.glyph("seg_raid", 12 + 3 * i, gg.RAID_BAR_Y, "#B48CFF")
    s.text("s", 108, 58, "W rajdzie ✓", SUCCESS, max_w=60)
    for i, (name, wins) in enumerate((("Fiqmi", 61), ("Nika", 34), ("Miro", 12), ("Zuzia_PL", 5), ("Ola", 1))):
        first = 27 + 9 * (i // 3) + 3 * (i % 3)
        x, y = g.slot_xy(first)
        s.head(first, name)
        s.text("s", x + 19, y + 2, name, GOLD if i == 0 else TEXT, max_w=34)
        s.text("s", x + 19, y + 10, f"{wins} wygr.", MUTED, max_w=34)
    s.nav()
    s.save(folder, "13_bossowie")


def confirm(folder):
    s = Shot("confirm")
    s.text("m", 88, 52, "Usunąć Miro z gildii?", TEXT, "c", 156)
    s.text("s", 88, 64, "Jego wpłaty zostają w skarbcu.", MUTED, "c", 156)
    s.text("s", 88, 73, "Zmiana trafi do kroniki.", MUTED, "c", 156)
    s.icon(36, "check")
    s.icon(41, "cross")
    s.nav(home=False)
    s.save(folder, "14_potwierdzenie")


def manage(folder):
    s = Shot("manage")
    for i, icon in enumerate(("invite", "members", "flag", "upgrade", "chronicle", "lock")):
        s.icon(9 * (i // 2) + 5 * (i % 2), icon)
    s.text("s", 10, 82, "Ranga: Lider", GOLD)
    s.text("s", 10, 90, "✓ zaproszenia  ✓ usuwanie  ✓ wspólny cel", SUCCESS, max_w=156)
    s.text("s", 10, 98, "✓ rangi  ✓ władza  ✓ zakupy", SUCCESS, max_w=156)
    s.nav()
    s.save(folder, "15_zarzadzanie")


def icons_sheet(folder):
    names = sorted(n[:-4] for n in os.listdir(os.path.join(ICONS, "guild")) if n.endswith(".png"))
    nodes = [n for n in names if n.startswith("node_")]
    other = [n for n in names if not n.startswith("node_")]
    cols = 20
    rows = (len(nodes) + cols - 1) // cols + (len(other) + cols - 1) // cols + 1
    sheet = Image.new("RGBA", (cols * 40 + 8, rows * 40 + 8), g.rgb(g.BG))
    for i, name in enumerate(nodes + [""] * (-len(nodes) % cols) + other):
        if not name:
            continue
        picture = Image.open(os.path.join(ICONS, "guild", name + ".png")).convert("RGBA")
        if picture.height > picture.width:
            picture = picture.crop((0, picture.width * 3, picture.width, picture.width * 4))
        sheet.alpha_composite(picture.resize((32, 32), Image.NEAREST), (8 + (i % cols) * 40, 8 + (i // cols) * 40))
    sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST).save(os.path.join(folder, "00_ikony.png"))


def main(folder):
    os.makedirs(folder, exist_ok=True)
    gg.g = g
    for shot in (home, noguild, tree, node, treasury, deposit, ranking, chronicle, members, profile, invite, stats,
                 bosses, confirm, manage, icons_sheet):
        shot(folder)
