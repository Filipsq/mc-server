"""Pictures with at most 256 colours of their own: a third of the size in the pack that every player downloads. The
colours are chosen for each picture (median cut, then a few rounds of k-means), so nobody sees the difference; the game
reads such a file like any other.

What is clear stays clear and nothing else becomes so, however faint it is: the game takes a character of a font for as
wide as its last column with a pixel that is not clear, and draws whatever follows it there."""

import numpy as np
from PIL import Image

MOST = 256
FAINT = 2           # out of 255: nobody sees a pixel as clear as this, but the game counts it
ROUNDS = 6

# Eyes tell greens apart best and blues worst; the edge of a picture matters as much as its colours.
WEIGHT = np.array([1.0, 1.2, 0.8, 1.2], np.float32)


def exact(numbers):
    """The colours that these numbers stand for, with how clear they are in the highest eight bits."""
    return np.stack([(numbers >> s) & 255 for s in (0, 8, 16, 24)], 1).astype(np.float32)


def alike(numbers, many):
    """The colours of these numbers, how many pixels each has, and which one every number has. Of very many the ones
    that are nearly the same count as one."""
    colors = exact(numbers)
    if len(numbers) <= 6000:
        return colors, many.astype(np.float32), np.arange(len(numbers))
    coarse, which = np.unique(numbers & 0xFCFCFCFC, return_inverse=True)
    count = np.bincount(which, many, len(coarse))
    mean = np.stack([np.bincount(which, many * colors[:, k], len(coarse)) / count for k in range(4)], 1)
    return mean.astype(np.float32), count.astype(np.float32), which


def cut(found, many, most):
    """Splits the colours into boxes, always the one with the most difference, and returns their middles."""
    seen = found * WEIGHT

    def spread(box):
        weight = many[box][:, None]
        middle = (seen[box] * weight).sum(0) / weight.sum()
        return ((seen[box] - middle) ** 2 * weight).sum(0)

    boxes = [np.arange(len(found))]
    spreads = [spread(boxes[0])]
    total = [spreads[0].sum()]
    while len(boxes) < min(most, len(found)):
        i = int(np.argmax(total))
        order = boxes[i][np.argsort(found[boxes[i], int(spreads[i].argmax())], kind="stable")]
        filled = np.cumsum(many[order])
        half = min(max(int(np.searchsorted(filled, filled[-1] / 2)), 1), len(order) - 1)
        for k, part in ((i, order[:half]), (len(boxes), order[half:])):
            if k == len(boxes):
                boxes.append(part), spreads.append(None), total.append(0)
            boxes[k], spreads[k] = part, spread(part)
            total[k] = spreads[k].sum() if len(part) > 1 else -1
    return np.stack([(found[b] * many[b][:, None]).sum(0) / many[b].sum() for b in boxes])


def nearest(found, palette):
    """Which colour of the palette is closest to each."""
    a, b = found * WEIGHT, (palette * WEIGHT).astype(np.float32)
    return ((b**2).sum(1) - 2 * a @ b.T).argmin(1)


def chosen(numbers, many):
    """A palette for the colours of these numbers, in rising order, and which of its colours each of them gets. Clear
    and faint pixels come first in that order; each kind has one colour of the palette to itself."""
    clear = int(numbers[0] == 0)
    hidden = int(np.searchsorted(numbers, (FAINT + 1) << 24))
    own = [(0, 0, 0, 0)] * clear + [(0, 0, 0, FAINT)] * (hidden > clear)
    found, count, which = alike(numbers[hidden:], many[hidden:])
    palette = cut(found, count, MOST - len(own))
    label = nearest(found, palette)
    for _ in range(ROUNDS):
        pixels = np.bincount(label, count, len(palette))
        used = pixels > 0
        for k in range(4):
            palette[used, k] = np.bincount(label, count * found[:, k], len(palette))[used] / pixels[used]
        label = nearest(found, palette)
    first = np.minimum(np.arange(hidden), clear)        # the clear one, then all the faint ones
    return np.concatenate([np.reshape(own, (-1, 4)), palette]), np.concatenate([first, label[which] + len(own)])


def fewer(image):
    """The picture as one with a palette."""
    pixels = np.asarray(image.convert("RGBA"))
    numbers = pixels.astype(np.uint32) @ np.array([1, 1 << 8, 1 << 16, 1 << 24], np.uint32)
    numbers[pixels[..., 3] == 0] = 0
    found, which, many = np.unique(numbers, return_inverse=True, return_counts=True)
    palette, label = (exact(found), np.arange(len(found))) if len(found) <= MOST else chosen(found, many)
    palette = np.round(palette).astype(np.uint8)
    out = Image.fromarray(label[which].reshape(numbers.shape).astype(np.uint8), "P")
    out.putpalette(palette[:, :3].tobytes())
    # Not in the palette itself: Pillow forgets that part when a picture comes back from another process (cores.py).
    out.info["transparency"] = palette[:, 3].tobytes()
    return out
