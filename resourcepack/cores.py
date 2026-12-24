"""Runs the same work for many things on all the cores of the computer."""

import multiprocessing


def each(work, things):
    """[work(thing), ...] in the order of the things. work is a function of a module; what it needs besides the thing has to be
    there before (the workers are copies of this process). Where a process cannot be copied (Windows) one thing follows the
    other."""
    things = list(things)
    if len(things) < 2 or "fork" not in multiprocessing.get_all_start_methods():
        return [work(thing) for thing in things]
    with multiprocessing.get_context("fork").Pool() as pool:
        return pool.map(work, things, chunksize=1)
