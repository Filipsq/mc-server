"""The people who keep the shops of all games (Fiq 2026-12-23: "wszędzie w każdym sklepiku, gdzie stoją te zwykłe NPC-ty ...
charakterystyczne dla tych miejsc postaci", "żeby miały swoje animacje, waliły młotkiem w kowadło").

    body.py       materials and parts of people: limbs that reach from one point to another, fists, faces, boots
    rig.py        a figure: parts that turn about their joints, and how they move, worked out into a timeline
    legendy.py    the twelve of the Colosseum
    lowcy.py      the five stall keepers of the hunters
    las.py        the four in the camp of the cursed forest
    smecz.py      the ball seller
    build.py      writes models, pictures and items (postac/<name>/<part>) and the timelines the core plugin plays

Measures are pixels, as in legendy_armor_kit.py: the figure looks towards -z, its right hand is at +x, 0,0,0 is the ground
under it. Everything is drawn where it is on the figure at rest; rig.py takes it to its joint.

    cd resourcepack && python3 -m npc.build [name ...]
"""
