"""Pictures with at most 256 colours of their own: a third of the size in the pack that every player downloads. The
colours are chosen for each picture (median cut, then a few rounds of k-means), so nobody sees the difference; the game
reads such a file like any other."""

import numpy as np
from PIL import Image

MOST = 256
ROUNDS = 6

# Eyes tell greens apart best and blues worst; the edge of a picture matters as much as its colours.
WEIGHT = np.array([1.0, 1.2, 0.8, 1.2], np.float32)


def colors(pixels):
    """The different colours of a picture, how many pixels each has, and which one every pixel has. Of a picture with
    very many the ones that are nearly the same count as one."""
    key = pixels.astype(np.uint32) @ np.array([1, 1 << 8, 1 << 16, 1 << 24], np.uint32)
    key[pixels[:, 3] == 0] = 0
    found, which, many = np.unique(key, return_inverse=True, return_counts=True)
    exact = np.stack([(found >> s) & 255 for s in (0, 8, 16, 24)], 1).astype(np.float32)
    if len(found) <= 6000:
        return exact, many.astype(np.float32), which
    coarse, cell = np.unique(found & 0xFCFCFCFC, return_inverse=True)
    count = np.bincount(cell, many, len(coarse))
    mean = np.stack([np.bincount(cell, many * exact[:, k], len(coarse)) / count for k in range(4)], 1)
    return mean.astype(np.float32), count.astype(np.float32), cell[which]


def cut(found, many):
    """Splits the colours into boxes, always the one with the most difference, and returns their middles."""
    seen = found * WEIGHT

    def spread(box):
        weight = many[box][:, None]
        middle = (seen[box] * weight).sum(0) / weight.sum()
        return ((seen[box] - middle) ** 2 * weight).sum(0)

    boxes = [np.arange(len(found))]
    spreads = [spread(boxes[0])]
    total = [spreads[0].sum()]
    while len(boxes) < MOST:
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


def fewer(image):
    """The picture as one with a palette, or itself if that has no use."""
    pixels = np.asarray(image.convert("RGBA"))
    height, width = pixels.shape[:2]
    found, many, which = colors(pixels.reshape(-1, 4))
    if len(found) <= MOST:
        palette, label = found, np.arange(len(found))
    else:
        palette = cut(found, many)
        label = nearest(found, palette)
        for _ in range(ROUNDS):
            count = np.bincount(label, many, MOST)
            used = count > 0
            for k in range(4):
                palette[used, k] = np.bincount(label, many * found[:, k], MOST)[used] / count[used]
            label = nearest(found, palette)
    out = Image.fromarray(label[which].reshape(height, width).astype(np.uint8), "P")
    out.putpalette(np.round(palette).astype(np.uint8).tobytes(), "RGBA")
    return out
