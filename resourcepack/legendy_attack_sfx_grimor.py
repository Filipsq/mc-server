"""GRIMOR, the Book of Spells: paper that cuts, a quill that scratches, a stamp as heavy as a tombstone and whispers.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

TAKES = {
    "grimor_wyrwanie": (0.5, "One page ripped out of an old book, quick paper tear, close, dry", (0, 1, 2)),
    "grimor_swist": (0.6, "Sheet of thick paper whipping through the air like a blade, fast papery flutter whoosh, close", (0, 1, 2)),
    "grimor_skladanie": (0.7, "Thick paper being folded quickly and crisply, origami, several sharp folds, close, dry", (0, 1)),
    "grimor_trzepot": (0.9, "Paper bird flapping its wings fast while flying past, light paper flutter, close", (0, 1)),
    "grimor_pioro": (0.8, "Quill pen scratching fast on parchment, quick writing strokes, close, dry", (0, 1, 2)),
    "grimor_trafienie": (0.5, "Thick heavy book slapped hard on a wooden table, short sharp papery smack, close, dry", (0, 1, 2)),
    "grimor_stempel": (0.9, "Giant heavy stone stamp slammed down on parchment, deep solid thud, dry", (0, 1, 2)),
    "grimor_magia": (1.2, "Arcane spell bursting, deep magical pulse with a sparkling purple energy burst, no music", (0, 1, 2)),
    "grimor_lancuchy": (1.2, "Heavy iron chains shooting out and wrapping tight, fast rattling metal, close, dry", (0, 1, 2)),
    "grimor_szepty": (2.2, "Many ghostly voices whispering an ancient spell at once, unintelligible, eerie, close, no music", (0, 1, 2)),
    "grimor_karty": (0.8, "Deck of large cards fanned out and snapped open, five quick papery snaps, close, dry", (0, 1)),
    "grimor_ksiega": (1.4, "Enormous old book opening, heavy leather cover creak and thick pages turning", (0, 1)),
    "grimor_zatrzask": (1.6, "Gigantic ancient book slammed shut, huge booming papery thud with echo of a great hall", (0, 1, 2)),
}
SWINGS, FILES = {}, {}
