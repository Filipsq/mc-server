"""Wielkie Łowisko: the motorboats. How they are made: lowisko_boats.py."""
from lowisko_boats import CREAM, DARK, GOLD, GOLD_DARK, IRON, IRON_DARK, IRON_LIGHT, OAK, WARM, WHITE, Ship, coat, lit, outfit, shade, tones

MAHOGANY = tones("#8a3b1c", .84, .93, 1, 1.1)
GLASS = "#9fdcf0"


def motorowka():
    """A runabout of dark red wood with a white waterline, two rows of cream seats and a flag."""
    s = Ship("motorowka", 7 / 46, 46, 17)
    s.coats = ["#9a4320", "#f4f1e6"]
    h = s.part("kadlub", (0, 9, 0))
    # half of the outline at some places from the bow to the stern: keel, chine, waterline, rail
    ribs = [(-23, [(.3, 2.5), (.5, 5), (.7, 7.5), (.9, 9.6)]), (-19, [(.4, -1), (2, 2), (3.4, 6), (4.2, 9)]),
            (-13, [(.5, -3), (4.2, 0), (6, 4.5), (6.7, 8.2)]), (-5, [(.5, -3.6), (6, -1), (7.6, 3.6), (8, 7.4)]),
            (5, [(.5, -3.6), (6.8, -1.4), (8, 3), (8.2, 6.8)]), (14, [(.5, -3.4), (6.8, -1.4), (7.8, 2.8), (7.9, 6.4)]),
            (22, [(.5, -3), (6.4, -1.2), (7.2, 2.6), (7.3, 6.2)])]
    wood = coat(0, .8, .9, 1)
    h.shell(ribs, lambda i, j: "#f4f1e6" if j == 0 else wood[1 + (i + j) % 2])
    h.rim(ribs, 1.3, .8, coat(1), lift=.3)
    h.slat((-7.2, -1, 21.6), (7.2, 6.3, 22.6), wood[0])  # the transom
    decks = [(-21.5, 1.6, 8.6), (-19, 3.6, 8.3), (-16, 5, 7.9), (-13, 6.1, 7.6), (-9, 6.9, 7.3)]
    for (z, w, y), (to, *_) in zip(decks, decks[1:] + [(-5.2,)]):  # the long fore deck with its white seams
        h.slat((-w, y - .7, z), (w, y, to), wood[2], sides=("up", "north"))
        h.slat((-.25, y - .5, z), (.25, y + .08, to), coat(1), sides=("up",))
        h.slat((w * .5, y - .5, z), (w * .5 + .35, y + .06, to), coat(1), sides=("up",), mirror=True)
    h.slat((-6.6, .4, -5.2), (6.6, 1, 21.6), OAK[1], sides=("up",))  # the floor
    h.slat((-6.8, 1, -5.6), (6.8, 6.8, -5), wood[1])
    for z in (4, 13):  # two benches with round backs
        h.slat((-5.6, 1, z), (5.6, 3.6, z + 5), CREAM)
        h.slat((-5.6, 3, z + 4.4), (5.6, 8.4, z + 5.8), CREAM, (12, 0, 0))
        h.slat((-5.7, 7.4, z + 4.8), (5.7, 8.7, z + 6.4), "#c8372b", (12, 0, 0))
    h.slat((-6.8, 5.5, 19.6), (6.8, 6.6, 22.4), wood[2])  # over the engine
    h.slat((-6, 7.2, -5.6), (6, 11.4, -5.3), GLASS + "90", (-32, 0, 0))  # the windscreen, leaning back
    h.bar((-6.2, 7.2, -5.3), (-6.2, 10.9, -2.9), .5, .5, IRON_LIGHT, mirror=True)
    h.bar((-6.2, 10.9, -2.9), (6.2, 10.9, -2.9), .5, .5, IRON_LIGHT)
    h.bar((2.6, 5.6, -3.2), (2.6, 7.4, -1.4), .5, .5, IRON_DARK)  # the wheel
    h.slat((1, 6.9, -1.9), (4.2, 7.5, -1.3), GOLD, (-45, 0, 0))
    h.bar((0, 9.4, -22), (0, 11.4, -22.6), .7, .7, IRON_LIGHT)
    h.slat((-.8, 11.2, -23), (.8, 12.2, -21.8), lit("#ffd36b"))
    h.bar((0, 6.4, 17.4), (0, 14.5, 18.6), .5, .5, GOLD_DARK)
    h.slat((-.15, 10.8, 18.4), (.15, 14.4, 23.6), "#d8402f", (8, 0, 0))
    s.seats = [(2.6, 5.8, 6), (-2.6, 5.8, 6), (0, 5.8, 15)]
    outfit(s, naped=(0, 6, 18), ladownia=(0, 1, 10), latarnia=(-7, 7, 19), echosonda=(-3, 6, -6), wyciagarka=(0, 8, -9))
    return s


def ponton():
    s = motorowka()
    s.name = "ponton"
    s.unit, s.seats = 4.6 / 46, [(0, 9, 4), (0, 9, 14)]
    return s


def skuter():
    s = motorowka()
    s.name = "skuter"
    s.unit, s.seats, s.fitted = 3.4 / 46, [(0, 12, 6)], {}
    return s


def scigacz():
    s = motorowka()
    s.name = "scigacz"
    s.unit, s.seats = 8 / 46, [(0, 6, 6), (0, 6, 14)]
    return s


SHIPS = (ponton, skuter, motorowka, scigacz)
