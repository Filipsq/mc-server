"""What the window of a trade shows on top of the pictures of all windows (Java: BarterWindow.java).

Two halves side by side, what I give and what the other one gives: eight cells, the shells and an answer below them. Between them
two arrows, or the seconds that are left. lowisko_windows.py puts the pictures into the font."""

# The upper edges: of the middle, of the shells and of the answers.
MIDDLE, SHELLS, ANSWERS = 44, 71, 89


def arrows(w, size):
    """There and back."""
    def paint(d, u):
        def one(top, right, tone, light):
            def f(points, more=0):
                return [((x if right else 100 - x) * u, (top + y) * u) for x, y in points]
            d.polygon(f(((2, 14), (52, 14), (52, 0), (98, 23), (52, 46), (52, 32), (2, 32))), fill=w.rgb(w.INK))
            d.polygon(f(((8, 19), (58, 19), (58, 9), (87, 23), (58, 37), (58, 27), (8, 27))), fill=w.rgb(tone))
            d.polygon(f(((8, 19), (58, 19), (58, 9), (87, 23), (8, 23))), fill=w.rgb(light))
        one(4, True, "#4fc4f5", "#c8f0ff")
        one(50, False, w.GOLD, "#fff0b8")
    return w.big(size, paint)


def clock(w, size):
    """Stands behind the seconds."""
    def paint(d, u):
        d.ellipse((1 * u, 1 * u, 99 * u, 99 * u), fill=w.rgb(w.INK))
        d.ellipse((6 * u, 6 * u, 94 * u, 94 * u), fill=w.rgb("#b8ffb0"))
        d.ellipse((11 * u, 11 * u, 89 * u, 89 * u), fill=w.rgb("#1f8a3c"))
        d.pieslice((11 * u, 11 * u, 89 * u, 89 * u), 180, 360, fill=w.rgb("#2fa851"))
    return w.big(size, paint)


def shells(w, look):
    """The shells somebody gives: a groove with a shell at its left end."""
    image = w.simple(71.5, 17.5, *look, 2.8, .8)
    image.alpha_composite(w.shell(11), (w.s(3.5), w.s(3.2)))
    return image


def yes(w):
    """A green light around everything of somebody who has agreed."""
    from PIL import Image, ImageDraw, ImageFilter

    wide, high = 75.5, 74
    glow = Image.new("RGBA", (w.s(wide), w.s(high)), (0, 0, 0, 0))
    d = ImageDraw.Draw(glow)
    inner = (w.s(1), w.s(1), w.s(wide - 1) - 1, w.s(high - 1) - 1)
    d.rounded_rectangle(inner, radius=w.s(3.6), outline=w.rgb("#5fe06b", 190), width=w.s(1.6))
    glow = glow.filter(ImageFilter.GaussianBlur(3))
    ImageDraw.Draw(glow).rounded_rectangle(inner, radius=w.s(3.6), outline=w.rgb("#8df07e"), width=w.s(.9))
    return glow


def pictures(windows):
    """name: (picture, upper edges in the window)."""
    w = windows
    all_ = {
        "zamiana": (arrows(w, 16.5), [MIDDLE + 1]),
        "zamiana_zegar": (clock(w, 17.5), [MIDDLE]),
        "suma": (shells(w, ("#061524", "#0a2236", "#28536e")), [SHELLS]),
        "suma_nowa": (shells(w, ("#7a4e0c", "#3a2606", "#fff0b0")), [SHELLS]),
        "zgoda": (yes(w), [34]),
    }
    for name, look in {"tak": ("#4fd06a", "#1f8a3c", "#b8ffb0"), "nie": ("#17496a", "#0d2d44", "#2f7aa0")}.items():
        all_["odpowiedz_" + name] = (w.simple(71.5, 17.5, *look, 2.8, .7, .16 if name == "tak" else 0), [ANSWERS])
    for name, look in {"tak": ("#ffcf4d", "#c98414", "#fff2b8"), "nie": ("#33475a", "#22323f", "#5d7488")}.items():
        all_["dorzuc_" + name] = (w.simple(17.5, 17.5, *look, 3, .7, .2), [ANSWERS])
    return all_
