"""The big volleyball over the entrance of Smecz! in the hub (item hub/pilka), with the cup of Legends under it.

A ball of small cubes in the colours of the game's own ball: on each of its six sides a yellow band between two white
seams, blue around it. Drawn by hub/.../SceneStage, which also turns it.

    cd resourcepack && python3 -c "import generator, hub_ball; hub_ball.build(generator)"
"""

import random

from PIL import Image

RADIUS = 7
COLOURS = {"blue": (43, 63, 160), "yellow": (246, 190, 40), "white": (236, 240, 244)}
SIDES = {"east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0), "south": (0, 0, 1), "north": (0, 0, -1)}


def colour(cube):
    """The panel a cube belongs to: which side of the ball it is on, and how far from the middle of its band."""
    middle = [c + .5 for c in cube]
    axis = max(range(3), key=lambda i: abs(middle[i]))
    away = abs(middle[(axis + 1) % 3]) / abs(middle[axis])
    if away < .36:
        return "yellow"
    return "white" if away < .5 or away > .93 else "blue"


def model():
    reach = range(-RADIUS, RADIUS)
    ball = {(x, y, z) for x in reach for y in reach for z in reach
            if (x + .5) ** 2 + (y + .5) ** 2 + (z + .5) ** 2 <= (RADIUS + .1) ** 2}
    parts = []
    for cube in sorted(ball):
        # Only the faces one can see; a cube without any would make the game refuse the whole model.
        seen = [side for side, way in SIDES.items() if tuple(c + w for c, w in zip(cube, way)) not in ball]
        if seen:
            low = [c + 8 for c in cube]
            face = {"texture": "#" + colour(cube), "uv": [0, 0, 16, 16]}
            parts.append({"from": low, "to": [c + 1 for c in low], "faces": {side: face for side in seen}})
    return {"textures": {n: "mchosting:item/hub/pilka_" + n for n in COLOURS} | {"particle": "#white"}, "elements": parts}


def picture(tone, seed):
    """One cube: the colour with a soft grain, a little darker at the edges."""
    grain = random.Random(seed)
    image = Image.new("RGBA", (8, 8))
    for x in range(8):
        for y in range(8):
            shade = grain.uniform(.96, 1.03) * (.93 if x in (0, 7) or y in (0, 7) else 1)
            image.putpixel((x, y), tuple(min(255, round(c * shade)) for c in tone) + (255,))
    return image


def build(g):
    for seed, (name, tone) in enumerate(COLOURS.items()):
        g.save(picture(tone, seed), "textures", "item", "hub", f"pilka_{name}.png")
    g.write_json(model(), "models", "item", "hub", "pilka.json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/hub/pilka"}}, "items", "hub", "pilka.json")
