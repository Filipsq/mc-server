"""Jak złowić Lewiatana: the twelve guests, fish that only bite during an event (Occasion.java)."""
from lowisko import SPECIES
from lowisko_fish import MORE
from lowisko_fish_zatoka import FISH as REEF

HERE = SPECIES | MORE | REEF

# Not made yet: until then every guest looks like a fish we have.
FISH = {"sztabka": HERE["plotka"], "skarbonka": HERE["najezka"], "midas": HERE["karp"],
        "pirat": HERE["pstrag"], "armata": HERE["krab"], "korsarz": HERE["rekin"],
        "kosmonauta": HERE["pokolec"], "ufo": HERE["meduza"], "ksiezyc": HERE["samoglow"],
        "baczek": HERE["ciernik"], "cyklon": HERE["konik"], "charybda": HERE["jezowiec"]}
