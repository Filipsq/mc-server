"""Wielkie Łowisko: the big fish and their shadows (Java: lowisko/Giants.java).

Everything is sculpted out of cubes with the tools of lowisko.py and painted with small palettes of 16 by 16 colours: the big
picture of all items is almost full.

Run it alone (python3 resourcepack/lowisko_giants.py) to make only these files again.
"""
import os
import sys


def build(g):
    pass


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
