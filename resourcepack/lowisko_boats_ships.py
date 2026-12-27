"""Wielkie Łowisko: the ships of stage 6. How they are made: lowisko_boats.py."""
from lowisko_boats_first import fregata, kuter


def like(ship, name, unit, seats):
    """Only until the ship has a shape of its own."""
    ship.name, ship.unit, ship.seats = name, unit, seats
    return ship


def smocza():
    return like(kuter(), "smocza", 10.5 / 46, [(0, 6, 4), (4, 6, -5), (-4, 6, -5), (4, 6, -10), (-4, 6, -10)])


def trawler():
    return like(kuter(), "trawler", 10.5 / 46, [(0, 6, 4), (7, 6, -5), (-7, 6, -5)])


def podwodna():
    return like(kuter(), "podwodna", 8.5 / 46, [(0, 7, 4), (7, 7, -5), (-7, 7, -5)])


def piracki():
    return like(fregata(), "piracki", 11 / 46, [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12), (5, 5, -4), (-5, 5, -4)])


SHIPS = (smocza, trawler, podwodna, piracki)
