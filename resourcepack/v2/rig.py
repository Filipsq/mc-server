"""Marks the boxes of a companion's legs while a family builds it, so build.py can cut them out as separate models
that the server swings while the companion walks (Fiq 2026-12-21: walkers slid instead of using their legs)."""
from contextlib import contextmanager

current = None


@contextmanager
def legs(pair=0):
    """Boxes added inside belong to a leg of pair ``pair`` (four-legged: 0 front, 1 back); the side follows from
    the box's x."""
    global current
    before, current = current, pair
    try:
        yield
    finally:
        current = before
