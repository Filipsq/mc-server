"""KOMPANI, the companions: one shared set of voices, bodies, elements and things for all of them.

A weapon has its own dozen sounds; 165 companions cannot. So this family is a box of building blocks: an animal's voice, what
a body does, an element, a thing. An attack takes two or three of them, each at its own pitch, so every sound here is
one clear thing that starts at once and leaves room for the next.

One part of legendy_attack_sfx.py, which explains the pieces of such a file and builds it. Nothing here comes from Fiq's
recordings, so the family sounds the same whether their folder is given or not."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import (FLAME, STONE, at_peak, bend, drive, dull, embers, eq, even, fire, piece, power, rise, rubble, snap, soft, stack, take,
                                thud, tick, wander)
from legendy_sfx import SR, band, clock, cut, decay, echo, grains, length, noise, pitched, ring, shape, sweep, tail, tone

TAKES = {
    # ---- animals
    "kompan_wilk_klapniecie": (0.7, "Wolf snapping its jaws shut once, hard clack of teeth with a short sharp snarl, close, dry, no background noise", (0,)),
    "kompan_wilk_wycie": (2.2, "Lone wolf howl, one single clear howl that rises quickly and holds its note, close, natural, no background noise", (0,)),
    "kompan_wilk_szczek": (1.0, "Vicious wolf bark and bite, jaws snapping hard, close, no background noise", (1,)),
    "kompan_pies_warkot": (1.1, "Big hound growling through bared teeth, low rattling angry growl, close, dry, no background noise", (0,)),
    "kompan_lis_skowyt": (1.2, "Fox barking, short hoarse high pitched yelps of a wild fox, close, no background noise", (1,)),
    "kompan_kot_syk": (1.2, "Angry cat hissing, one long sharp hiss, close, no background noise", (1,)),
    "kompan_kot_gardlo": (0.9, "Black panther hissing with bared fangs, one sharp breathy hiss with a throaty rasp, close, dry", (0,)),
    "kompan_lew_ryk": (1.5, "Male lion roar, one short powerful roar that starts at once, close, dry, no background noise", (0,)),
    "kompan_niedzwiedz_ryk": (1.4, "Huge grizzly bear roar, one deep angry roar with a wet growl, close, dry, no background noise", (0,)),
    "kompan_kon_rzenie": (1.5, "Horse neighing loudly, one high whinny with a shaking end, close, dry, no background noise", (0,)),
    "kompan_kopyta": (1.0, "Horse galloping on hard dirt, four quick heavy hoofbeats, close, dry, no background noise", (0,)),
    "kompan_sowa_huk": (1.3, "Great horned owl hooting twice, deep round hoo hoo, close, dry, no background noise", (0,)),
    "kompan_kruk_krakanie": (0.9, "Raven croaking, two harsh deep caws, close, dry, no background noise", (0,)),
    "kompan_orzel_krzyk": (1.3, "Eagle scream, one fierce piercing cry that falls in pitch, close, dry, no background noise", (0,)),
    "kompan_zuraw_klekot": (1.3, "Sandhill crane calling, rough throaty trumpet of a big wild bird, close, no background noise", (2,)),
    "kompan_zuraw_trabienie": (1.3, "Common crane trumpeting, one loud bugling honk, wild bird call, close, no background noise", (1,)),
    "kompan_nietoperz_pisk": (0.9, "Little bat screeching, short high squeals one after another, close, dry", (2,)),
    "kompan_skrzydla": (1.0, "Giant bird flapping its wings once, loud feathery whoosh of air, close", (1,)),
    "kompan_skrzydla_male": (1.2, "Pigeon taking off, wings flapping fast, close, no background noise", (1,)),
    "kompan_smok_ryk": (1.6, "Dragon roar, one fierce raspy roar of a young dragon with hot breath behind it, close, dry, no music", (0,)),
    "kompan_smok_kichniecie": (0.9, "Cute baby dragon sneezing once, tiny squeaky sneeze with a puff of icy sparkles, cartoon creature, close, dry", (0,)),
    "kompan_waz_syk": (1.2, "Big snake hissing angrily, long breathy hiss, close, no background noise", (1,)),
    "kompan_zaba_kum": (1.0, "One low bullfrog croak, loud deep brrrup, single frog, close, dry", (0,)),
    "kompan_foka_ryk": (1.4, "Big bull sea lion barking, two deep hoarse throaty barks, close, no background noise", (1,)),
    "kompan_wieloryb_spiew": (2.4, "Humpback whale singing, clear high wailing call under water with a soft echo", (1,)),
    "kompan_wieloryb_glebia": (2.2, "Whale song, one short singing moan that slides upward, clear, underwater, no music", (0,)),
    "kompan_wydra_pisk": (0.8, "Playful otter squeaking, three quick happy high squeaks, close, dry, no background noise", (0,)),
    "kompan_owad_bzyk": (0.9, "Fly buzzing past the ear, one quick bzzt, close, dry", (2,)),
    "kompan_owad_roj": (1.4, "Angry swarm of hornets, dense aggressive buzzing all around, close, dry, no background noise", (0,)),
    "kompan_zadlo": (0.5, "Quick sharp sting, thin needle stabbing with a short zip and a small prick, close, dry", (0,)),
    "kompan_szczypce": (0.8, "Big crab pincers snapping shut, one hard hollow clack, close, dry", (1,)),
    "kompan_pajak_syk": (1.0, "Giant spider hissing while its many legs skitter over stone, raspy hiss and quick hard clicks, close, dry", (0,)),
    "kompan_pajak_szczeki": (1.2, "Giant insect creature hissing and chittering, fast clicking mandibles, close, dry", (2,)),
    "kompan_pancerz_toczenie": (1.6, "Heavy stone ball rolling fast across a wooden floor, loud rumbling roll, close", (1,)),
    "kompan_pancerz_uderzenie": (0.8, "Hard ball hitting a thick wooden shield once, loud hollow knock, close, dry", (1,)),
    "kompan_kogut_pianie": (1.6, "Rooster crowing once, one loud proud cock-a-doodle-doo of a farm rooster, starts at once, close, dry, no background noise", (1,)),
    "kompan_owca_beczenie": (0.9, "Sheep bleating once, one short loud surprised baa, close, dry, no background noise", (0,)),
    # ---- the little ones, the golems, the people
    "kompan_sluz_skok": (0.8, "Squishy jelly slime jumping, wet springy boing, cartoon, close", (1,)),
    "kompan_sluz_kropla": (0.6, "Slime blob jumping up, short wet elastic squelch that rises in pitch, close, dry", (0,)),
    "kompan_sluz_plask": (0.9, "Big wet slime hitting the floor, gooey squelching splat, close", (1,)),
    "kompan_sluz_klap": (0.7, "Big slime blob landing, one heavy wet gooey splat, close, dry", (0,)),
    "kompan_maluch_radosc": (0.9, "Tiny cute creature cheering with joy, high squeaky happy chirp, no words, cartoon, close, dry", (0,)),
    "kompan_maluch_zlosc": (0.9, "Small cute monster grumbling, short grumpy hmph and a snort, funny cartoon voice, no words, close", (2,)),
    "kompan_golem_krok": (1.0, "Huge stone statue taking one step, hard rock slamming on rock with crunching gravel, close", (1,)),
    "kompan_golem_ryk": (1.8, "Rock monster roaring, deep gravelly growl with stones grinding together, close, no music", (1,)),
    "kompan_maszyna_start": (1.2, "Old clockwork automaton waking up, spring released and brass gears clicking faster and faster, close, dry", (0,)),
    "kompan_maszyna_tlok": (1.2, "Old steam engine piston firing once, heavy iron clank and a loud burst of steam, close", (1,)),
    "kompan_krzyk_wojownika": (0.8, "Male warrior battle shout, one short fierce yell, haah, no words, close, dry", (0,)),
    "kompan_krzyk_wojowniczki": (0.8, "Female warrior battle shout, one short fierce yell, hyah, no words, close, dry", (0,)),
    "kompan_smiech_mnicha": (1.4, "Old man laughing heartily from the belly, short warm laugh, ha ha ha, no words, close, dry", (0,)),
    "kompan_spiew_syreny": (2.2, "Female voice singing one short wordless enchanting phrase, ahh, soft and clear, light echo, no instruments", (0,)),
    "kompan_szept": (1.4, "Woman whispering a secret spell very softly, hushed breathy voice, unintelligible nonsense syllables, close", (2,)),
    "kompan_chichot_wiedzmy": (1.2, "Old witch giggling, short high mischievous cackle, hee hee hee, no words, close, dry", (0,)),
    "kompan_starzec_zaklecie": (1.8, "Old wizard chanting open vowels, deep resonant voice, oh aah, mysterious, no words, no music", (1,)),
    "kompan_starzec_mruczenie": (1.5, "Old man humming a magic chant, low mmm that opens into aah, one voice, no words, close, dry", (0,)),
    "kompan_gniew_wladcy": (1.4, "Angry old man roaring in rage, one deep rough bass yell, no words, close", (1,)),
    # ---- elements and things
    "kompan_liscie": (1.4, "Pile of dry autumn leaves blown away by a strong gust, crisp rustling leaves, close", (1,)),
    "kompan_pnacza": (1.2, "Old wooden ship hull creaking under strain, one long slow deep creak of bending timber, close, no background noise", (1,)),
    "kompan_drewno_trzask": (0.7, "Thick wooden log breaking, one loud splintering crack, close, dry", (0,)),
    "kompan_drzewo_pada": (2.0, "Tree falling, sharp crack of the trunk, branches rushing down and a heavy crash on the ground, close", (0,)),
    "kompan_piasek_podmuch": (1.1, "Strong gust of wind full of sand, gritty hissing sweep of sand grains, close, dry", (0,)),
    "kompan_piasek_zapada": (1.5, "Sand avalanche sliding down, heavy pouring sand with a low rumble, close", (1,)),
    "kompan_snieg_podmuch": (1.1, "Sudden gust of snowy wind, cold whistling whoosh with fine powder snow, close", (0,)),
    "kompan_sniezka": (0.8, "Snowball smashing against a wall, loud crunchy splat of snow, close", (1,)),
    "kompan_snieg_but": (0.8, "Boot stepping into fresh snow once, loud crunchy squeak of packed snow, close, dry", (1,)),
    "kompan_kra_peka": (1.2, "Thick ice floe breaking apart, loud sharp crack, grinding ice and a splash of water, close", (0,)),
    "kompan_babelki": (0.9, "Bubbles rising quickly through water, light round bloops going up, close, dry", (0,)),
    "kompan_babel_peka": (0.5, "One big bubble popping, round wet pop, close, dry", (0,)),
    "kompan_gejzer": (1.3, "Geyser bursting out of the ground, sudden roaring jet of water and hissing steam, close", (0,)),
    "kompan_muszla": (0.9, "Two heavy ceramic bowls clapped together once, loud hollow clonk, close, dry", (1,)),
    "kompan_muszla_klap": (0.9, "Big sea shell closing with a hard hollow clap, close, dry", (2,)),
    "kompan_zarodniki_puf": (0.8, "Someone blowing a short puff of air at a dandelion, soft breathy pff, close, dry", (1,)),
    "kompan_grzyb_boing": (1.0, "Cartoon spring boing, one rubbery bounce, close", (1,)),
    "kompan_mikstura": (1.1, "Small glass bottle smashing on stone, then its liquid fizzing and bubbling, close, dry", (0,)),
    "kompan_lawa_chlup": (1.2, "Thick boiling mud bubble bursting, heavy gooey plop and splatter, close", (1,)),
    "kompan_lawa_syk": (1.0, "Thick lava splashing, heavy gooey plop with a hot sizzle, close, dry", (0,)),
    "kompan_erupcja": (1.7, "Small volcano erupting, sudden explosive burst, roaring lava fountain and falling stones, close", (0,)),
    "kompan_para_syk": (1.4, "Boiling kettle whistling, shrill steam whistle that starts suddenly with hissing steam, close", (1,)),
    "kompan_kowadlo": (1.2, "Blacksmith hammer hitting an anvil once, loud metallic clang, close", (1,)),
    "kompan_kowadlo_brzek": (0.9, "Blacksmith hammer striking an anvil once, bright clear ping with a short ring, close, dry", (0,)),
    "kompan_gong": (2.4, "Large gong hit once, bright metallic shimmering crash that keeps ringing, close", (1,)),
    "kompan_dzwon": (1.6, "Huge old bronze bell struck once, deep clear toll, close", (0,)),
    "kompan_dzwoneczki": (1.2, "Small jingle bells shaken twice, bright silvery jingle, close", (1,)),
    "kompan_wachlarz": (1.0, "Large paper hand fan flicked open, quick ruffling paper snap and then one airy swoosh, close", (1,)),
    "kompan_luk_strzal": (1.0, "Archer shooting a longbow, bowstring snaps with a twang and the arrow whooshes away, close", (1,)),
    "kompan_luk_cieciwa": (0.7, "Wooden bow shot once, string twang and the arrow whooshing away, close, dry", (0,)),
    "kompan_kusza_strzal": (1.0, "Crossbow firing, loud string snap with a wooden thunk and the bolt flying off, close", (1,)),
    "kompan_kusza_loze": (0.6, "Old wooden crossbow fired once, hard clack, string snap and a short whizz, close, dry", (0,)),
    "kompan_lancuch": (1.3, "Thick iron chain yanked tight, heavy metal links clanking and rattling, close", (1,)),
    "kompan_krysztal_dzwiek": (1.6, "Single glass wind chime struck once, pure bright tinkle with a long clear ring, close", (1,)),
    "kompan_krysztal_peka": (0.9, "Big crystal shattering at once, sharp bright crack and small glassy pieces falling, close, dry", (0,)),
    "kompan_grad": (1.2, "Bucket of gravel and ice cubes poured onto stone floor, loud dense clatter, close, dry", (2,)),
    "kompan_grad_dach": (1.2, "Hailstorm pounding on a wooden roof, dense shower of ice pellets rattling and bouncing, loud, close", (1,)),
    "kompan_iskra": (0.8, "Static electricity discharge, one sharp crackling electric snap, close, dry", (1,)),
    "kompan_iskra_luk": (0.8, "High voltage arc jumping once between two wires, short buzzing electric zap, close, dry", (2,)),
    "kompan_grzmot_krotki": (1.8, "Thunder clap right above, loud ripping crackle of lightning and a rumble, no rain", (1,)),
    "kompan_grzmot_daleki": (1.6, "Thunder, one loud crackling thunderclap rolling away into the distance, storm sky, no rain", (1,)),
    "kompan_beben": (0.9, "One single hit on a huge war drum, deep powerful boom with a loud skin slap, close, dry", (0,)),
    "kompan_portal": (1.6, "Magic portal opening, bright swirling whoosh and sparkling crackle of energy, fantasy, no music", (1,)),
    "kompan_grawitacja": (1.3, "Space bending inwards, deep reversed suction pulling everything in, low wobbling drone, ends suddenly, no music", (0,)),
    "kompan_laser": (1.3, "Magic beam of light, thin high humming ray with sizzling energy, no music", (1,)),
    "kompan_kosmos_szum": (1.3, "Soft cosmic shimmer, airy sparkling stardust swelling gently, no melody, no music", (0,)),
    "kompan_swist": (0.7, "Arrow flying past the ear, one quick bright whoosh, close, dry", (2,)),
    "kompan_skok": (0.9, "Person jumping up, cloth rustle and one quick airy whoosh, close, dry, no voice", (1,)),
    "kompan_cios_piesc": (0.8, "Boxing punch, one loud crisp smack of a fist on a body, movie fight sound effect, close, dry", (1,)),
    "kompan_cios_worek": (0.8, "Bare fist hitting a leather punching bag, one sharp loud slap with a thump, close, dry", (1,)),
    "kompan_ciecie": (0.5, "One clean sword cut through a target, sharp crisp steel slice, close, dry", (0, 1)),
}

# What a small speaker needs to hear, by the kind of sound.
VOICE = ((80, -12), (200, -2), (500, 1), (1500, 4), (4000, 3), (10000, -2))
SMALL = ((200, -24), (500, -8), (1000, 0), (3000, 2), (7000, 0), (13000, -10))
FEATHER = ((60, -30), (120, -16), (300, 0), (900, 7), (2500, 9), (6000, 4), (12000, -6))
SHELL = ((60, -18), (150, -4), (400, 3), (1200, 5), (4000, 2), (10000, -6))
WET = ((50, -18), (120, -5), (300, 2), (900, 5), (3000, 2), (7000, -4), (13000, -14))


def ours(name, pitch=1.0, start=0.0, end=None, k=None):
    """A part of one of the takes above, at another pitch. A take ends with a click, so its last moment is left out, and
    so is what lies under all hearing: it would only push the rest of the sound off the middle."""
    name = "kompan_" + name
    x = eq(take(name, TAKES[name][2][0] if k is None else k)[:-length(0.03)], (12, -60), (30, 0))
    return pitched(soft(x[length(start):length(end) if end else len(x)], 0.001, 0.03), pitch)


def struck(x, db=-12):
    """Starts a recording at its first loud moment: a blow has to sound in the tick in which it lands."""
    loud = power(x, 0.004)
    return soft(x[max(0, int(np.argmax(loud > loud.max() * 10 ** (db / 20))) - length(0.002)):], 0.0005, 0.03)


def awake(x, seconds=0.1, db=-6):
    """Starts a voice so that it is fully there after `seconds`, however slowly the animal began."""
    loud = power(x)
    lead = int(np.argmax(loud > loud.max() * 10 ** (db / 20))) - length(seconds)
    return soft(x[lead:], 0.02, 0.03) if lead > 0 else np.concatenate([np.zeros(-lead), x])


def drawn(x, seconds, loudness):
    """Draws the loudness of a sound by hand: how much of it is left at which second."""
    return x * np.interp(np.arange(len(x)) / SR, seconds, loudness)


def overtones(x, amount=2.0):
    """Gives a pure deep tone its octave and more: a phone plays those, and the ear adds the deep note by itself."""
    x = x / max(1e-9, np.max(np.abs(x)))
    return eq(np.tanh(x * amount) / np.tanh(amount) + 0.45 * x * x, (15, -60), (40, 0))


def knock(notes, time, seconds=0.25):
    """The hollow of a shell, a pole or a box: a few notes that are gone at once."""
    return ring(seconds, [(f, 0.8 ** k) for k, f in enumerate(notes)], time)


def flaps(moments, lo=700, hi=5200, long=0.03):
    """Little wings: one soft burst of air for every moment."""
    return stack(*[(band(noise(long + 0.02), lo, hi) * shape(length(long + 0.02), long * 0.4, long), at, -0.5 * k) for k, at in enumerate(moments)])


def glitter(seconds, count, lo=4200, hi=9000, time=0.05, bunch=1.3):
    """Ice, dust or stars that catch the light: tiny pure notes, none of them in tune with the next."""
    return grains(seconds, count, lambda k: ring(time * 4, [(sfx.rng.uniform(lo, hi), 1),
                                                            (sfx.rng.uniform(lo, hi) * 1.5, 0.4)], time) * sfx.rng.uniform(0.2, 1), bunch)


# ---------------------------------------------------------------- animals

def kompan_wilk_klapniecie(i):
    """A bark that ends between the teeth."""
    bark = eq(struck(ours("wilk_szczek", 0.9)), *VOICE)[: length(0.3)]
    teeth = eq(struck(ours("wilk_klapniecie")), (150, -20), (500, 0), (2500, 3), (9000, -3))[: length(0.13)]
    growl = eq(ours("pies_warkot", 1.15, 0.05), *VOICE)[: length(0.42)]
    return cut(tail(stack((bark, 0, 0), (teeth, 0.12, -1), (growl * shape(len(growl), 0.05, 0.36), 0.1, -8)), 0.15, 0.07), 0.55, 0.3)


def kompan_wilk_wycie(i):
    howl = awake(eq(ours("wilk_wycie"), (100, -20), (300, 0), (1200, 3), (4000, 3), (10000, -8)), 0.12)
    return cut(echo(howl, 0.17, 0.25, 2), 1.8, 0.35)


def kompan_pies_warkot(i):
    return cut(eq(ours("pies_warkot"), (70, -16), (180, -4), (500, 4), (1500, 8), (4000, 6), (9000, -4)), 0.95, 0.25)


def kompan_lis_skowyt(i):
    return cut(tail(awake(eq(ours("lis_skowyt", 1.16), *SMALL), 0.03), 0.15, 0.08), 0.56, 0.3)


def kompan_kot_syk(i):
    hiss = ours("kot_syk", 0.87)
    hiss = drawn(hiss, (0, 0.05, 0.18, 0.48, 0.84), (0.25, 1, 0.85, 0.65, 0))
    throat = eq(ours("kot_gardlo", 1.1, 0.0, 0.2), (100, -20), (300, 0), (1500, 4))
    return cut(stack((hiss, 0, 0), (throat, 0, -5)), 0.82, 0.15)


def kompan_lew_ryk(i):
    voice = eq(ours("lew_ryk"), *VOICE)
    return cut(tail(stack((voice, 0, 0), (eq(ours("lew_ryk", 0.8), *VOICE), 0.01, -9)), 0.25, 0.08), 1.35, 0.3)


def kompan_niedzwiedz_ryk(i):
    return cut(tail(eq(ours("niedzwiedz_ryk", 0.94), (60, -10), (200, -1), (700, 3), (2000, 5), (6000, 2)), 0.2, 0.06), 1.3, 0.25)


def kompan_kon_rzenie(i):
    return cut(tail(eq(ours("kon_rzenie"), (120, -18), (300, -4), (900, 1), (3000, 3), (9000, -3)), 0.2, 0.07), 1.25, 0.25)


HOOFS = (0.0, 0.095, 0.25, 0.465)  # when the hooves of the recording come down


def kompan_kopyta(i):
    run = eq(ours("kopyta", 1.0, 0.153), (50, -14), (120, -2), (400, 3), (1500, 6), (5000, 2), (10000, -8))
    hoofs = [(stack((thud(96 + 8 * (k % 2), 0.035), 0, 0), (knock((430 + 40 * (k % 2), 790, 1260), 0.014, 0.1), 0, -4),
                    (tick(600, 4200, 0.004), 0, -5)), at, (0, -2, 0, -1)[k]) for k, at in enumerate(HOOFS)]
    dirt = [(band(noise(0.07), 900, 4500) * decay(length(0.07), 0.016), at + 0.006, -11) for at in HOOFS]
    return cut(stack((run, 0, 0), *hoofs, *dirt), 0.62, 0.22)


def kompan_sowa_huk(i):
    round_ = eq(awake(ours("sowa_huk", 1.06), 0.05), (120, -20), (300, -1), (500, 1), (1000, 6), (1700, 0), (4000, -24))
    return cut(tail(round_, 0.35, 0.12), 1.05, 0.2)


def kompan_kruk_krakanie(i):
    caw = eq(ours("kruk_krakanie", 1.0, 0.0, 0.24), (200, -14), (600, 0), (1500, 3), (4000, 3), (9000, -6))
    return cut(tail(stack((caw, 0, 0), (pitched(caw, 0.92), 0.27, -1)), 0.2, 0.1), 0.66, 0.25)


def kompan_orzel_krzyk(i):
    cry = eq(ours("orzel_krzyk"), (500, -16), (1200, 0), (3000, 3), (6000, 2), (12000, -8))
    return cut(echo(cry, 0.13, 0.25, 2), 1.1, 0.35)


def kompan_zuraw_klekot(i):
    """The rattle in its throat, and the trumpet behind it."""
    return cut(tail(stack((ours("zuraw_klekot", 0.94, 0.385), 0, 0), (ours("zuraw_trabienie", 0.8, 0.75), 0, -4)), 0.25, 0.1), 0.85, 0.2)


def kompan_nietoperz_pisk(i):
    calls = [(ours("nietoperz_pisk", pitch, 0.05, 0.3), at, db)
             for pitch, at, db in ((1.4, 0, 0), (1.62, 0.13, -2), (1.5, 0.27, -1), (1.75, 0.38, -4))]
    skin = flaps((0.03, 0.12, 0.2, 0.29, 0.37), 500, 2400)
    return cut(stack(*[(eq(call, (700, -24), (2000, 0), (6000, 2), (12000, -4)), at, db) for call, at, db in calls], (skin, 0, -15)), 0.56, 0.2)


def kompan_skrzydla(i):
    cloth = at_peak(eq(ours("skrzydla"), *FEATHER), 0.12)
    plumes = at_peak(eq(take("eternum_skrzydla", 0), *FEATHER), 0.13)
    other = at_peak(eq(take("pioro", 2), (50, -14), (120, 0), (500, 6), (2500, 9)), 0.11)
    push = rise(sweep(noise(0.6), 220, 950, 0.6, 0.6), 0.13, 0.42, 1.4)
    return cut(stack((cloth, 0, -1), (plumes, 0, -2), (other, 0, 0), (push, 0, -2), (thud(84, 0.05), 0.11, -4)), 0.66, 0.5)


def kompan_skrzydla_male(i):
    return cut(eq(ours("skrzydla_male", 1.2), (100, -12), (300, -2), (1000, 2), (4000, 3)), 0.7, 0.2)


def kompan_smok_ryk(i):
    voice = bend(eq(ours("smok_ryk"), *VOICE), 1.1, 0.86)
    deep = eq(ours("smok_ryk", 0.75), *VOICE)
    return cut(tail(stack((voice, 0, 0), (deep, 0.015, -9)), 0.3, 0.1), 1.45, 0.3)


def kompan_smok_kichniecie(i):
    """Ah-choo: it breathes in with a squeak, and what comes out is snow."""
    voice = ours("smok_kichniecie", 1.04)
    puff = band(noise(0.3), 1800, 9000) * shape(length(0.3), 0.01, 0.26)
    return cut(stack((voice, 0, 0), (puff, 0.16, -13), (glitter(0.5, 22), 0.19, -13)), 0.78, 0.3)


def kompan_waz_syk(i):
    """It hisses, holds its breath, and strikes."""
    hiss = eq(ours("waz_syk", 0.8), (300, -20), (1200, 0), (4000, 1), (12000, -4))
    hiss = drawn(hiss, (0, 0.03, 0.29, 0.37, 0.5), (0.2, 1, 0.8, 0.35, 0))
    strike = rise(sweep(noise(0.25), 1200, 6000, 0.5), 0.07, 0.16)
    return cut(stack((hiss, 0, 0), (strike, 0.33, 1)), 0.62, 0.15)


def kompan_zaba_kum(i):
    return cut(tail(eq(ours("zaba_kum", 0.88, 0.02), (80, -10), (300, 2), (1200, 0), (5000, 0)), 0.2, 0.08), 0.62, 0.2)


def kompan_zaba_jezyk(i):
    out = rise(sweep(noise(0.1), 500, 3600, 0.5), 0.05, 0.03, 1.2)
    stretch = drive(tone(np.geomspace(240, 980, length(0.075))) * shape(length(0.075), 0.01, 0.06), 2)
    smack = stack((tick(700, 5200, 0.004), 0, 0), (eq(struck(ours("sluz_plask", 1.7)), *WET)[: length(0.16)], 0, -1), (thud(150, 0.02), 0, -5))
    slurp = eq(pitched(take("crimson_wysysanie", 0)[length(0.8):length(1.4)], 1.4), *WET)
    return cut(stack((out, 0, -2), (stretch, 0, -5), (smack, 0.075, 1), (slurp * shape(len(slurp), 0.04, 0.38), 0.12, -3)), 0.52, 0.25)


def kompan_foka_ryk(i):
    barks = eq(ours("foka_ryk", 0.66, 0.13), *VOICE)
    chest = eq(ours("foka_ryk", 0.5, 0.13), (50, -10), (120, 0), (500, 4), (1500, 2), (5000, -10))
    return cut(tail(stack((barks, 0, 0), (chest, 0, -9)), 0.25, 0.08), 1.05, 0.2)


def kompan_wieloryb_spiew(i):
    call = overtones(awake(ours("wieloryb_spiew", 1.5), 0.12), 2.2)
    under = overtones(awake(ours("wieloryb_glebia", 1.0), 0.14), 1.6)
    song = eq(stack((call, 0, 0), (under, 0, -6)), (100, -18), (250, 0), (900, 6), (2500, 6), (6000, -6))
    return cut(tail(echo(song, 0.21, 0.35, 2), 0.5, 0.25), 1.7, 0.4)


def kompan_wydra_pisk(i):
    return cut(tail(eq(ours("wydra_pisk", 0.94), (400, -18), (1000, 0), (3000, 1), (7000, -5), (12000, -14)), 0.12, 0.06), 0.56, 0.2)


def kompan_owad_bzyk(i):
    return cut(eq(ours("owad_bzyk", 1.0, 0.0, 0.6), (150, -10), (400, 0), (2000, 1), (8000, 0)), 0.55, 0.25)


def buzz(freq, seconds):
    """Wings that are too fast to count: a rough saw with air in it."""
    n = length(seconds)
    way = freq * (1 + 0.012 * np.interp(np.arange(n), np.linspace(0, n, 40), sfx.rng.normal(size=40)))
    saw = sum(tone(way * h) / h ** 0.7 for h in range(1, 15))
    return saw * (0.8 + 0.2 * sfx.rng.standard_normal(n))


def kompan_owad_roj(i):
    swarm = eq(ours("owad_roj", 1.0, 0.28), (120, -10), (250, -1), (800, 4), (2500, 6), (7000, 2))
    lone = [(eq(buzz(f, 1.1), (200, -8), (1000, 4), (4000, 2),
                (10000, -10)) * (0.3 + 0.7 * np.sin(np.pi * (f * 0.7 % 1 + clock(1.1) * rate)) ** 2), 0, -15) for f, rate in ((236, 2.3), (271, 2.9),
                        (312, 3.7))]
    return cut(stack((swarm[: length(1.1)], 0, 0), *lone), 1.05, 0.2)


def kompan_zadlo(i):
    zip_ = rise(sweep(noise(0.1), 1500, 8000, 0.35), 0.045, 0.02, 1.4)
    prick = stack((tick(2200, 11000, 0.0025), 0, 0), (eq(struck(take("umbra_klucie", 0)), (150, -10), (500, 2), (3000, 4),
                                                         (9000, 0))[: length(0.2)], 0, -1), (thud(170, 0.022), 0, -4))
    sting = ring(0.42, [(3150, 1), (4730, 0.6), (6900, 0.3)], 0.09)
    return cut(tail(stack((zip_, 0, -3), (prick, 0.045, 1), (sting, 0.047, -11),
                          (eq(ours("zadlo", 1.3), (700, -20), (2000, 0), (8000, 0)), 0, -8)), 0.15, 0.08), 0.5, 0.5)


def kompan_szczypce(i):
    claw = eq(struck(ours("szczypce", 0.9), -9), *SHELL)
    hollow = knock((540, 905, 1480, 2350), 0.022)
    return cut(tail(stack((tick(1200, 8000, 0.003), 0, -1), (claw, 0, 0), (hollow, 0, -3), (knock((610, 1020, 1660), 0.018), 0.05, -4),
                          (thud(125, 0.03), 0, -4)), 0.2, 0.12), 0.5, 0.5)


def kompan_pajak_syk(i):
    hiss = eq(ours("pajak_syk"), (400, -20), (1500, -1), (3500, 1), (7000, -1), (12000, -8))
    hiss = drawn(hiss, (0, 0.01, 0.24, 0.31, 0.36, 0.62, 0.85), (0, 1, 0.75, 0.3, 0.9, 0.6, 0))
    legs = [(stack((tick(1500, 9000, 0.0016), 0, 0), (knock((sfx.rng.uniform(1500, 2600), sfx.rng.uniform(3000, 4200)), 0.006, 0.04), 0, -4)), at,
             -5 - sfx.rng.uniform(0, 8))
            for at in np.concatenate([start + np.cumsum(sfx.rng.uniform(0.008, 0.034, 9)) for start in (0.02, 0.3, 0.55)])]
    return cut(stack((hiss, 0, 0), *legs, (eq(ours("pajak_szczeki", 0.85), (800, -20), (2500, 0), (9000, 0)), 0, -9)), 0.85, 0.2)


def kompan_siec(i):
    """A wet flick through the air, and then the thread takes the load and creaks."""
    flick = sweep(noise(0.22), 700, 4200, 0.4, 0.5) * shape(length(0.22), 0.035, 0.17)
    lash = eq(take("crimson_bicz", 0), (15, -60), (40, 0))[: length(0.25)]
    thread = bend(ours("pnacza", 2.6, 0.0, 0.9), 0.9, 1.3)
    return cut(tail(stack((flick, 0, 0), (lash, 0, -2), (thread, 0.14, -6)), 0.1, 0.05), 0.55, 0.2)


def kompan_pancerz_toczenie(i):
    """Something round, hard and hollow on stone: it rattles without a pause, louder once in every turn."""
    n = length(1.1)
    turn = 0.6 + 0.4 * np.sin(2 * np.pi * np.cumsum(np.interp(np.arange(n) / SR, (0, 1.1), (7.5, 10.5))) / SR)

    def rattle(k):
        size = sfx.rng.uniform(0.92, 1.08)
        return stack((knock((392 * size, 806 * size, 1330 * size, 2140 * size), 0.012, 0.08), 0, 0),
                     (tick(400, 2800, 0.003), 0, -6)) * sfx.rng.uniform(0.15, 1)

    roll = eq(ours("pancerz_toczenie", 1.0), (60, -12), (150, -4), (500, 3), (1500, 5), (4000, 2), (9000, -8))
    floor = eq(even(noise(1.1)), (200, -30), (420, 0), (800, -2), (1500, -6), (4000, -24))
    return cut(stack((roll, 0, 0), (floor * turn, 0, -4), (grains(1.1, 110, rattle, 1.0) * turn, 0, -6)), 1.05, 0.2)


def kompan_pancerz_uderzenie(i):
    ram = eq(ours("pancerz_uderzenie"), (50, -16), (120, -4), (300, 1), (700, 7), (2000, 9), (6000, 2))
    return cut(tail(stack((tick(500, 3600, 0.005), 0, -3), (ram, 0, 0), (knock((305, 545, 905, 1420), 0.045, 0.35), 0, 0),
                          (thud(98, 0.055), 0, -4)), 0.25, 0.1), 0.52, 0.45)


# ---------------------------------------------------------------- the little ones, the golems, the people

def kompan_kogut_pianie(i):
    """All of it, from the three short calls to the long one: nobody takes half a crow for a rooster."""
    crow = eq(ours("kogut_pianie", 1.12, 0.0, 1.46), (250, -18), (600, -2), (1200, 2), (3000, 2), (6000, -2), (12000, -10))
    return cut(tail(echo(crow, 0.17, 0.2, 2), 0.3, 0.1), 1.45, 0.25)


def kompan_owca_beczenie(i):
    return cut(tail(eq(ours("owca_beczenie", 1.04, 0.0, 0.68), (200, -14), (500, 0), (1500, 3), (4000, 2), (9000, -6)), 0.12, 0.06), 0.72, 0.2)


def bubble(freq, time=0.03, up=1.6):
    """A bubble rings higher while it shrinks: the round "bloop" of water, slime, lava and potions."""
    n = length(time * 6)
    return soft(tone(np.geomspace(freq, freq * up, n)) * decay(n, time), 0.004, 0.02)


def sung(x, *notes):
    """Sings a held note as a phrase: (seconds, pitch) for every note, with the glide of a voice between them."""
    way = np.concatenate([np.full(length(seconds), pitch) for seconds, pitch in notes])
    glide = np.hanning(length(0.11))
    way = np.convolve(np.pad(way, len(glide), "edge"), glide / glide.sum(), "same")[len(glide): -len(glide)]
    at = np.cumsum(way)
    return np.interp(at[at < len(x) - 1], np.arange(len(x)), x)


def kompan_sluz_skok(i):
    """It sinks in, lets go, and one drop stays behind."""
    jump = eq(ours("sluz_skok", 0.86, 0.0, 0.2), *WET)
    body = eq(ours("sluz_kropla", 1.1, 0.26, 0.42), *WET)
    drop = ours("sluz_kropla", 0.9, 0.44, 0.52)
    return cut(tail(stack((jump, 0, 0), (body, 0, -5), (bubble(260, 0.05, 3.2), 0.05, -4), (drop, 0.25, -5),
                          (bubble(620, 0.02, 1.8), 0.36, -11)), 0.15, 0.08), 0.52, 0.2)


def kompan_sluz_plask(i):
    splat = eq(ours("sluz_plask", 0.95), *WET)
    drops = [(bubble(f, 0.018, 1.7), at, db) for f, at, db in ((520, 0.27, -8), (760, 0.36, -11), (430, 0.44, -12))]
    return cut(tail(stack((splat, 0, 0), (struck(eq(ours("sluz_klap"), *WET)), 0, -4), (thud(96, 0.05), 0, -4), *drops), 0.15, 0.08), 0.64, 0.25)


def kompan_maluch_radosc(i):
    return cut(tail(eq(ours("maluch_radosc", 1.12), (300, -20), (700, 0), (3000, 1), (9000, -5)), 0.12, 0.07), 0.72, 0.2)


def kompan_maluch_zlosc(i):
    """Hmph: a puff through the nose, and then it says what it thinks of you."""
    snort = eq(noise(0.09), (300, -20), (900, 2), (1700, 6), (3500, 0), (9000, -12)) * shape(length(0.09), 0.012, 0.07)
    grumble = bend(eq(ours("maluch_zlosc", 1.0, 0.0, 0.335), (200, -14), (600, 0), (2500, 2), (8000, -4)), 1.55, 1.2)
    huffs = eq(ours("maluch_zlosc", 1.35, 0.44, 0.71), (200, -14), (600, 0), (2500, 2), (8000, -4))
    return cut(tail(stack((snort, 0, -5), (grumble, 0.05, 0), (huffs, 0.34, -1)), 0.1, 0.06), 0.62, 0.18)


def kompan_golem_krok(i):
    step = eq(ours("golem_krok"), (50, -14), (120, -4), (300, 6), (1000, 12), (4000, 10), (10000, 0))
    return cut(tail(stack((step, 0, 0), (thud(74, 0.075), 0, -1), (snap(1, 0.6, 4), 0, -3),
                          (rubble(1, 0.3, 0.9, 6), 0.08, -11)), 0.2, 0.08), 0.78, 0.35)


def kompan_golem_ryk(i):
    """A mountain that is not happy: a mouth of stone opens and closes."""
    voice = bend(eq(ours("golem_ryk"), (60, -14), (120, -4), (250, 0), (600, 9), (1500, 12), (4000, 6), (9000, -6)), 1.02, 0.82)
    mouth = np.interp(np.arange(len(voice)) / SR, (0, 0.35, 0.8, 1.3), (0, 1, 1, 0))
    voice = eq(voice, (300, 0), (900, -12), (3000, -20)) * (1 - 0.8 * mouth) + eq(voice, (200, -6), (700, 3), (1400, 4), (4000, 0)) * mouth
    stones = eq(piece(take("wyrwanie", 0), 0.1, 1.3, 0.3), (100, -18), (300, 0), (1500, 3), (6000, -8))
    return cut(tail(stack((awake(voice, 0.09), 0, 0), (stones, 0, -11)), 0.3, 0.1), 1.4, 0.3)


def kompan_maszyna_start(i):
    """Wound up, let go: the ticks run together into a whir, and something locks."""
    clock_ = ours("maszyna_start")
    ticks = [piece(clock_, at, at + 0.05, 0.015) for at in (0.095, 0.15, 0.205, 0.28)]
    moments = np.cumsum(np.geomspace(0.125, 0.026, 13))
    teeth = [(stack((eq(ticks[k % 4], (700, -16), (2500, 0), (7000, 0), (12000, -9)), 0, 0),
                    (knock((1180, 2310, 3700), 0.008, 0.06), 0, -5)), at, -4 + 0.2 * k) for k, at in enumerate(moments)]
    wheels = eq(take("arcanum_obrot", 0), (120, -16), (400, 0), (2000, 3), (8000, -4))
    whir = bend(even(wheels)[: length(1.0)], 0.7, 1.5)
    whir = drawn(whir, (0, 0.35, 0.85, 0.97), (0.06, 0.35, 1, 0))
    wind = stack((knock((420, 1010, 1730, 2900), 0.03), 0, 0), (tick(900, 7000, 0.004), 0, 0),
                 (eq(take("vortex_sprezyna", 0), (150, -14), (500, 0), (6000, 0)), 0, -3))
    lock = stack((knock((330, 760, 1290, 2100), 0.03), 0, 0), (tick(600, 5200, 0.005), 0, 0), (thud(120, 0.03), 0, -4))
    return cut(tail(stack((wind[: length(0.3)], 0, -1), *teeth, (whir, 0.08, -7), (lock, 0.93, 0)), 0.12, 0.06), 1.1, 0.12)


def kompan_maszyna_tlok(i):
    """The rod shoots out with all the air behind it, and drops back into its seat."""
    clank = stack((tick(600, 5200, 0.006), 0, 0), (knock((310, 745, 1220, 2050), 0.018), 0, -2), (thud(92, 0.05), 0, 0),
                  (eq(take("arcanum_zapadka", 0), (150, -12), (500, 0), (9000, -6))[: length(0.2)], 0, -3))
    steam = eq(ours("maszyna_tlok"), (300, -14), (1200, 0), (12000, -4))
    steam = drawn(steam, (0, 0.025, 0.3, 0.6), (0.1, 1, 0.75, 0))
    back = stack((tick(500, 4200, 0.005), 0, 0), (knock((410, 930, 1510), 0.012), 0, -3), (thud(120, 0.02), 0, -4))
    return cut(tail(stack((clank, 0, 0), (steam, 0.01, 0), (back, 0.47, -6)), 0.1, 0.04), 0.68, 0.15)


def kompan_krzyk_wojownika(i):
    shout = soft(eq(ours("krzyk_wojownika", 0.96), (100, -14), (250, 0), (1500, 0), (4000, 2), (10000, -3)), 0.012)
    return cut(tail(shout, 0.25, 0.09), 0.72, 0.2)


def kompan_krzyk_wojowniczki(i):
    return cut(tail(eq(ours("krzyk_wojowniczki", 1.0, 0.045), (120, -18), (350, 0), (4000, 1), (10000, -3)), 0.25, 0.09), 0.62, 0.2)


def kompan_smiech_mnicha(i):
    """The voice comes from lower down than its owner is tall."""
    laugh = eq(ours("smiech_mnicha", 0.72), (100, -12), (200, 0), (450, 3), (1500, 0), (5000, 2), (10000, -4))
    return cut(tail(laugh, 0.25, 0.09), 1.32, 0.2)


def kompan_spiew_syreny(i):
    voice = ours("spiew_syreny", 1.0, 0.1)
    phrase = sung(voice, (0.34, 1.0), (0.24, 1.189), (0.42, 1.335), (0.2, 1.189), (0.55, 0.891))
    breath = (0, 0.08, 0.3, 0.36, 0.55, 0.62, 0.95, 1.02, 1.2, 1.5), (0, 1, 0.95, 0.7, 0.95, 0.8, 1, 0.75, 0.8, 0)
    second = sung(voice, (0.34, 1.498), (0.24, 1.782), (0.42, 2.0), (0.2, 1.782), (0.4, 1.335))
    song = stack((drawn(phrase, *breath), 0, 0), (drawn(second, *breath), 0.02, -15))
    return cut(tail(echo(eq(song, (250, -18), (500, 0), (2000, 2), (6000, 4), (12000, -6)), 0.19, 0.4, 3), 0.7, 0.3), 1.8, 0.45)


def kompan_szept(i):
    """Breath with the shape of words and none in it."""
    haa = ours("szept", 1.0, 0.72, 1.3)
    shh = ours("szept", 1.12, 0.2, 0.62)
    breath = take("umbra_szept", 1)[: length(0.7)]
    return cut(tail(stack((haa, 0, 0), (shh, 0.38, -2), (breath, 0.1, -7)), 0.3, 0.1), 0.95, 0.2)


def kompan_chichot_wiedzmy(i):
    return cut(tail(eq(ours("chichot_wiedzmy", 0.97), (250, -18), (600, 0), (3000, 1), (9000, -4)), 0.2, 0.09), 0.92, 0.2)


def kompan_starzec_zaklecie(i):
    """Mmm, with the lips closed, and then the mouth opens and the note wanders like a prayer."""
    hum = eq(ours("starzec_mruczenie", 1.2, 0.05, 0.5), (90, -6), (200, 0), (500, 6), (1200, 9), (3000, 4))
    hum = drawn(hum, (0, 0.05, 0.22, 0.34), (0, 1, 1, 0))
    chant = sung(ours("starzec_zaklecie"), (0.3, 0.94), (0.24, 1.06), (0.62, 0.84))
    return cut(tail(stack((hum, 0, 0), (soft(chant, 0.08, 0.1), 0.22, 0)), 0.4, 0.12), 1.4, 0.3)


def kompan_gniew_wladcy(i):
    rage = eq(ours("gniew_wladcy", 0.86), (80, -12), (200, 0), (700, 2), (2500, 4), (6000, 1))
    chest = eq(ours("gniew_wladcy", 0.66), (60, -10), (150, 0), (700, 2), (2500, 0), (6000, -6))
    return cut(tail(stack((rage, 0, 0), (chest[: len(rage)], 0.012, -8)), 0.3, 0.1), 1.15, 0.25)


# ---------------------------------------------------------------- elements

def gust(seconds, low, high, top=0.14):
    """The air itself: it rushes in, sings higher, and is gone."""
    n = length(seconds)
    first = sweep(noise(seconds), low, high, 0.5, 0.35)
    second = sweep(noise(seconds), high, low, 0.5, 0.8)
    turn = np.linspace(0, 1, n) ** 0.6
    return (first * (1 - turn) + second * turn) * shape(n, top, seconds - top, 0, 1.4)


def dry(count, seconds, lo=1500, hi=9000, bunch=1.2):
    """Leaves, straw and bark: many small brittle ticks of very different strength."""
    return grains(seconds, count, lambda k: tick(lo * sfx.rng.uniform(0.7, 1.4), hi, sfx.rng.uniform(0.0015, 0.006)) * sfx.rng.uniform(0.1, 1) ** 2,
                  bunch)


def kompan_liscie(i):
    leaves = drive(eq(take("eternum_rosnie", 0), (150, -24), (500, 0), (1500, 3), (9000, -2)), 1.6)
    rush = even(take("hanami_rzeka", 0)[length(0.35): length(1.4)])
    rush = drawn(eq(rush, (150, -24), (500, 0), (9000, -2)), (0, 0.1, 0.5, 1.0), (0.1, 1, 0.7, 0))
    first = eq(ours("liscie", 0.9), (150, -20), (500, 0), (2000, 0), (9000, -6))
    return cut(stack((leaves[: length(1.05)], 0, 0), (rush, 0, -1), (first, 0, -9), (gust(1.0, 320, 1100, 0.12), 0, -5)), 1.0, 0.35)


def kompan_pnacza(i):
    """Green wood under load: it slips, holds and slips again, higher the tighter it gets, and its leaves shake."""
    wood = eq(bend(ours("pnacza"), 0.94, 1.12), (70, -14), (180, -3), (500, 2), (1500, 5), (5000, 5), (11000, -2))
    leaves = eq(take("eternum_rosnie", 0), (300, -24), (900, 0), (9000, -3))
    return cut(tail(stack((wood, 0, 0), (leaves[: length(0.95)], 0, -15)), 0.12, 0.05), 0.95, 0.15)


def kompan_drewno_trzask(i):
    trunk = eq(ours("drzewo_pada", 1.1, 0.028), (60, -14), (140, -4), (400, 3), (1500, 4), (6000, 2))[: length(0.3)]
    splinters = eq(ours("drewno_trzask", 0.82, 0.196), (90, -8), (300, 2), (1500, 1), (9000, -2))
    return cut(tail(stack((trunk, 0, 0), (splinters, 0, -1)), 0.2, 0.07), 0.58, 0.3)


def kompan_drzewo_pada(i):
    """The trunk gives way, the crown comes down through the air, and the ground answers."""
    down = 0.95
    crack = eq(ours("drzewo_pada", 1.0, 0.028), (60, -10), (150, 0), (500, 4), (1500, 7), (5000, 5), (11000, -2))
    creak = eq(sfx.creak(0.7, 34, 95), (100, -20), (300, 2), (700, 5), (1500, 3), (5000, -6))
    crown = rise(eq(even(take("eternum_galezie", 0)[length(0.05): length(1.2)]), (200, -14), (700, 0), (2000, 3), (7000, -3),
                    (12000, -10)), down, 0.5, 2.2)
    air = rise(sweep(noise(1.2), 260, 900, 0.6, 1.5), down, 0.3, 2.4)
    ground = stack((thud(62, 0.12), 0, 0), (eq(ours("drewno_trzask", 0.7, 0.196), (70, -8), (200, 3), (800, 3), (5000, 0)), 0.0, -2),
                   (eq(ours("liscie", 0.8), (150, -10), (600, 0), (2000, 3),
                       (9000, -5)), 0, -3), (snap(2, 0.6, 6), 0.02, -6), (dry(50, 0.6), 0.03, -9), (rubble(2, 0.2, 0.9, 8), 0.06, -13))
    return cut(tail(stack((crack[: length(0.95)], 0, -2.5), (creak, 0.1, -10), (crown, 0, -7), (air, 0, -8),
                          (ground, down - 0.01, 2)), 0.25, 0.08), 1.8, 0.35)


def kompan_piasek_podmuch(i):
    sand = eq(ours("piasek_podmuch", 0.85), (150, -10), (500, 0), (1500, 3), (9000, -4))
    sand = drawn(sand, (0, 0.13, 0.3, 0.9), (0.15, 1, 0.55, 0))
    grit = grains(0.9, 240, lambda k: tick(2500, 9000, 0.0014) * sfx.rng.uniform(0.05, 1) ** 2, 1.0) * shape(length(0.9), 0.14, 0.7)
    return cut(stack((sand, 0, 0), (gust(0.95, 500, 2200, 0.13), 0, 1), (grit, 0, -8)), 0.92, 0.3)


def kompan_piasek_zapada(i):
    """It does not fall at once: slide after slide goes down into the hole."""
    slides = (0, 0.05, 0.14, 0.22, 0.34, 0.45, 0.6, 0.72, 1.2), (0.1, 1, 0.6, 0.95, 0.5, 0.8, 0.4, 0.55, 0)
    sand = dull(eq(ours("piasek_zapada", 0.8), (100, -10), (300, 0), (1000, 3), (4000, 0)), 6000, 1000)
    weight = eq(noise(1.2), (30, -30), (90, 0), (220, 4), (420, 0), (900, -16))
    return cut(stack(*[(drawn(x, *slides), at, db) for x, at, db in ((sand, 0, 0), (weight, 0.02, -5))],
                     *[(soft(thud(f, 0.05), 0.006), at, db) for f, at, db in ((84, 0.05, -8), (76, 0.21, -9), (92, 0.45, -12))]), 1.2, 0.3)


def kompan_snieg_podmuch(i):
    snow = eq(ours("snieg_podmuch"), (60, -34), (120, -20), (300, -2), (900, 6), (3000, 10), (8000, 6))
    wind = even(take("hyora_wiatr", 0)[length(0.4): length(1.45)]) * shape(length(1.05), 0.12, 0.85, 0, 1.3)
    whistle = wander(tone(np.interp(clock(0.95), (0, 0.2, 0.95), (900, 1320, 760))), 0.03, 6) * shape(length(0.95), 0.18, 0.7)
    return cut(stack((snow, 0, -2), (eq(wind, (300, -14), (1200, 0), (4000, 0), (9000, -5)), 0, -2), (gust(1.0, 420, 1500, 0.13), 0, 0),
                     (whistle, 0, -17), (glitter(0.8, 26, 5000, 10000, 0.02), 0.05, -17)), 0.98, 0.4)


def kompan_sniezka(i):
    body = band(noise(0.25), 180, 2600) * decay(length(0.25), 0.028)
    splat = eq(struck(ours("sniezka")), (80, -20), (200, 0), (4000, 0), (9000, -10))
    packed = ours("snieg_but", 1.0, 0.055, 0.205)
    crumbs = [(eq(ours("snieg_but", 1.3, start, start + 0.05), (150, -14), (500, 0)), at, db)
              for start, at, db in ((0.29, 0.12, -12), (0.37, 0.19, -14), (0.45, 0.29, -17))]
    return cut(tail(stack((body, 0, 0), (splat, 0, -3), (packed, 0.012, -5), *crumbs), 0.1, 0.04), 0.5, 0.3)


def kompan_kra_peka(i):
    crack = eq(ours("kra_peka"), (80, -8), (200, 0), (1500, 2), (6000, 3))
    grind = eq(take("hyora_lod", 0)[length(0.38): length(1.2)], (150, -20), (500, 0), (2000, 2), (8000, -4)) * shape(length(0.82), 0.05, 0.7)
    splash = eq(take("nereus_chlust", 0), (100, -12), (400, 0), (3000, 0), (9000, -8))
    return cut(tail(stack((crack, 0, 0), (thud(86, 0.06), 0, -5), (crack[: length(0.12)], 0.24, -7), (grind, 0.12, -9),
                          (splash[: length(0.75)], 0.4, -7)), 0.2, 0.08), 1.12, 0.3)


def kompan_babelki(i):
    rising = eq(ours("babelki", 1.08, 0.0, 0.76), (90, -30), (250, 0), (700, 5), (2500, 6), (8000, -6))
    small = [(bubble(f, 0.02, 1.7), at, db) for f, at, db in zip(sfx.rng.uniform(620, 1250, 9),
                                                                 np.linspace(0.05, 0.72, 9) + sfx.rng.uniform(-0.02, 0.02, 9), sfx.rng.uniform(-12,
                                                                         -7, 9))]
    return cut(tail(stack((rising, 0, 0), *small), 0.15, 0.07), 0.88, 0.2)


def kompan_babel_peka(i):
    pop = eq(ours("babel_peka", 0.94, 0.061), (100, -14), (300, 0), (900, 3), (4000, 4))
    skin = stack((tick(1200, 7500, 0.0035), 0, 0), (bubble(330, 0.035, 2.4), 0, 2))
    drops = [(bubble(f, 0.014, 1.6), at, db) for f, at, db in ((900, 0.17, -12), (1240, 0.235, -15), (760, 0.3, -17))]
    return cut(tail(stack((pop, 0, 0), (skin, 0, -5), *drops), 0.2, 0.09), 0.5, 0.3)


def kompan_gejzer(i):
    jet = eq(take("nereus_gejzer", 1), (25, -60), (60, -12), (150, 0), (600, 3), (3000, 2), (9000, -2))
    roar = eq(ours("gejzer"), (25, -60), (60, -18), (150, -6), (500, 2), (2000, 6), (7000, 5))
    steam = band(noise(1.15), 2500, 9000) * shape(length(1.15), 0.05, 0.95, 0.1, 1.5)
    return cut(tail(stack((jet, 0, 0), (roar, 0, -4), (steam, 0.02, -14), (thud(80, 0.08), 0, -6),
                          (bubble(210, 0.05, 2.6), 0, -8)), 0.2, 0.07), 1.2, 0.35)


def kompan_muszla(i):
    """Two heavy lids meet; the hollow between them says how big it is."""
    lids = eq(struck(ours("muszla", 0.74)), *SHELL)[: length(0.3)]
    clap = eq(struck(ours("muszla_klap", 0.8)), *SHELL)[: length(0.3)]
    hollow = knock((228, 396, 655, 1040), 0.045, 0.35)
    wet = eq(struck(ours("sluz_plask", 1.2)), *WET)[: length(0.14)]
    return cut(tail(stack((tick(700, 5200, 0.004), 0, -3), (lids, 0, -3), (clap, 0, 0), (hollow, 0, -1), (thud(100, 0.05), 0, -3),
                          (wet * decay(len(wet), 0.05), 0.012, -8)), 0.2, 0.1), 0.54, 0.35)


def kompan_zarodniki_puf(i):
    puff = ours("zarodniki_puf", 0.76, 0.035)
    cap = soft(band(noise(0.2), 140, 900) * decay(length(0.2), 0.035), 0.012)
    dust = band(noise(0.5), 2200, 7500) * shape(length(0.5), 0.08, 0.4)
    return cut(stack((eq(puff, (80, -20), (250, 0), (1200, -1), (5000, 2)), 0, 0), (cap, 0, -7), (dust, 0.03, -19)), 0.6, 0.3)


def kompan_grzyb_boing(i):
    return cut(tail(stack((eq(ours("grzyb_boing", 0.92), (100, -8), (300, 2), (1500, 0), (5000, 2)), 0, 0),
                          (thud(140, 0.03), 0, -8)), 0.15, 0.06), 0.62, 0.3)


def kompan_mikstura(i):
    glass = ours("mikstura", 1.0, 0.013)
    shards = take("hyora_odlamki", 0)[length(0.18): length(0.6)]
    fizz = grains(0.75, 210, lambda k: bubble(sfx.rng.uniform(900, 3600), 0.005, 1.5) * sfx.rng.uniform(0.1, 1) ** 2, 1.0)
    fizz = fizz * shape(length(0.75), 0.18, 0.5)
    foam = eq(noise(0.75), (800, -24), (2500, -2), (6000, 0), (11000, -4)) * shape(length(0.75), 0.15, 0.55)
    return cut(stack((glass, 0, 0), (shards, 0.02, -8), (fizz, 0.19, -7), (foam, 0.14, -15)), 0.95, 0.25)


def kompan_lawa_chlup(i):
    plop = eq(drive(ours("lawa_chlup", 0.9, 0.03), 2.8), (60, -18), (200, -6), (600, 7), (2000, 12), (6000, 6))
    pool = eq(drive(take("draven_lawa", 0), 1.6), (60, -16), (200, -2), (700, 7), (2500, 6))
    sizzle = eq(ours("lawa_syk"), (300, -18), (1200, 0), (4000, 2), (10000, -5))
    return cut(stack((plop, 0, 0), (pool[: length(0.8)], 0.1, -7), (sizzle, 0.07, -15)), 0.9, 0.3)


def kompan_erupcja(i):
    burst = eq(ours("erupcja"), (50, -16), (120, -6), (300, 4), (1000, 13), (4000, 15), (10000, 8))
    bang = eq(take("wybuch_maly", 1), (50, -12), (120, -2), (400, 6), (1500, 12), (6000, 10))
    stones = [(eq(snap(k % 3, 0.9 + 0.07 * k, 4), *STONE), at, db) for k,
              (at, db) in enumerate(((0.34, -10), (0.52, -9), (0.66, -12), (0.83, -11), (0.97, -14)))]
    return cut(tail(stack((burst, 0, 0), (bang, 0, -3), (eq(fire(1.3, 1, 0.9), *FLAME), 0.03, -7), *stones,
                          (embers(1.0, 40), 0.15, -14)), 0.25, 0.07), 1.42, 0.4)


def kompan_para_syk(i):
    """A kettle the size of a cauldron: steam, and in it the whistle."""
    whistle = ours("para_syk", 1.5, 0.2, 1.24)
    steam = eq(ours("maszyna_tlok", 1.0, 0.0, 0.8), (400, -18), (1500, 0), (6000, 0), (12000, -6))
    steam = drawn(steam, (0, 0.05, 0.5, 0.76), (0.2, 1, 0.8, 0))
    return cut(tail(stack((whistle, 0, 0), (steam, 0, -7)), 0.15, 0.06), 0.82, 0.2)


def kompan_grad(i):
    """Every hailstone is one small hard blow, and there are far too many of them."""
    def hailstone(k):
        return stack((tick(1300, 8000, 0.0018), 0, 0), (knock((sfx.rng.uniform(1300, 2900), sfx.rng.uniform(3300, 5200)), 0.007, 0.05), 0,
                                                        -3)) * sfx.rng.uniform(0.15, 1) ** 1.5

    ice = pitched(take("crimson_krople", 0), 0.9)
    return cut(stack((ours("grad", 0.8), 0, 0), (ours("grad_dach", 1.15), 0, -2), (grains(0.85, 240, hailstone, 1.2), 0, -4),
                     (ice, 0.1, -12)), 0.95, 0.35)


def kompan_iskra(i):
    """The current jumps the gap and snarls until it finds nothing more to burn."""
    snarl = (ours("iskra", 1.0, 0.0, 0.5), ours("iskra", 1.12, 0.12, 0.6))[i]
    snarl = drawn(snarl, ((0, 0.2, 0.3, 0.5), (0, 0.15, 0.26, 0.42))[i], (1, 0.85, 0.3, 0))
    crack = ours("iskra_luk", (0.9, 1.0)[i])[: length(0.12)]
    return cut(tail(stack((snarl, 0, 0), (crack, 0, (-9, -6)[i])), 0.12, 0.04), 0.5, 0.15)


def kompan_grzmot_krotki(i):
    """The sky tears right overhead, and what rolls away behind it never keeps the same strength."""
    air = (50, -10), (120, -2), (300, 2), (900, 7), (3000, 9), (8000, 8)

    def rolling(x, steps, least):
        return x * np.interp(np.arange(len(x)), np.linspace(0, len(x), steps),
                             np.concatenate([[1], np.linspace(1, 0.1, steps - 1) * sfx.rng.uniform(least, 1, steps - 1)]))

    near = rolling(eq(ours("grzmot_krotki"), *air), 24, 0.3)
    next_ = rolling(eq(ours("grzmot_daleki"), *air), 18, 0.25)
    far = eq(take("raigen_grzmot", 0), (50, -8), (150, 0), (400, 6), (1500, 12), (4000, 10))[: length(1.5)]
    return cut(tail(stack((near, 0, 0), (next_, 0.12, -3), (far, 0.03, -5)), 0.4, 0.12), 1.5, 0.4)


# ---------------------------------------------------------------- things

def kompan_kowadlo(i):
    hit = eq(ours("kowadlo", 0.96, 0.066), (60, -18), (150, -6), (500, 0), (2000, 2), (9000, -3))
    ping = eq(ours("kowadlo_brzek", 0.82), (400, -18), (1500, 0), (12000, -4))
    steel = eq(take("kowadlo", 0), (100, -18), (400, 0), (3000, 0), (10000, -6))
    return cut(stack((tick(900, 9000, 0.004), 0, -3), (hit, 0, 0), (ping, 0, -5), (steel[: length(0.8)], 0, -5), (thud(112, 0.04), 0, -7)), 0.86, 0.5)


def kompan_bambus(i):
    """Two hollow poles: both answer, one a little lower, and they touch once more."""
    def clack(size):
        return stack((tick(900, 6500, 0.0028), 0, -2), (knock((702 * size, 1390 * size, 2240 * size, 3420 * size), 0.034, 0.25), 0, 0),
                     (band(noise(0.05), 500, 2600) * decay(length(0.05), 0.007), 0, -3))

    body = eq(struck(take("hanami_dzwonki", 0)), (200, -14), (600, 2), (2500, 0), (9000, -8))[: length(0.12)]
    return cut(tail(stack((clack(1.0), 0, 0), (clack(0.84), 0.011, -2), (body, 0, -5), (clack(1.05), 0.105, -9),
                          (clack(0.86), 0.112, -11)), 0.25, 0.1), 0.52, 0.4)


def kompan_gong(i):
    bronze = eq(ours("gong"), (60, -10), (150, -4), (400, 0), (1000, 5), (2500, 7), (6000, 4))
    shimmer = ring(1.5, [(f, 0.75 ** k) for k, f in enumerate((1130, 1465, 1890, 2470, 3160, 4040))], 0.75) * np.interp(clock(1.5), (0, 0.09, 1.5),
            (0.2, 1, 0.6))
    return cut(stack((bronze, 0, 0), (shimmer, 0, -19)), 1.55, 0.45)


def kompan_dzwon(i):
    """The recording is a small bell; played lower, with the notes a big one has under its own, it hangs in a tower."""
    note = 375
    bell = eq(ours("dzwon", 0.6), (200, -8), (500, 0), (3000, 2))
    under = ring(1.6, [(note, 1), (note / 2, 0.6), (note * 1.19, 0.6), (note * 1.5, 0.3), (note * 2, 0.5)], 1.0)
    return cut(stack((bell, 0, 0), (under, 0, -5)), 1.55, 0.45)


def kompan_dzwoneczki(i):
    shaken = eq(ours("dzwoneczki", 0.6), (800, -20), (2000, 0), (6000, 0), (13000, -8))
    bells = [(ring(0.5, [(f, 1), (f * 2.76, 0.45), (f * 5.4, 0.15)], 0.13), at, db)
             for f, at, db in ((2350, 0, 0), (3140, 0.045, -2), (2790, 0.1, -1), (3730, 0.17, -3), (2350, 0.23, -4), (3140, 0.31, -6),
                               (4180, 0.38, -8))]
    return cut(stack((shaken, 0, 0), (stack(*bells), 0, -4)), 0.9, 0.4)


def kompan_wachlarz(i):
    """The folds run past each other, the paper goes tight, and the air it moved arrives."""
    folds = eq(take("hanami_platki", 0), (30, -60), (200, 0))[: length(0.3)]
    paper = eq(ours("wachlarz", 1.0, 0.235), (60, -20), (200, -4), (500, 0), (1500, 2))
    breeze = sweep(noise(0.45), 420, 1300, 0.55, 0.5) * shape(length(0.45), 0.09, 0.34)
    return cut(stack((folds, 0, -4), (paper, 0, 0), (breeze, 0.1, -9)), 0.62, 0.2)


def kompan_luk_strzal(i):
    twang = eq(ours("luk_cieciwa"), (70, -16), (150, -6), (400, 3), (900, 4), (4000, 2))
    release = eq(ours("luk_strzal"), (100, -10), (300, 0), (9000, -2))[: length(0.11)]
    arrow = ours("swist", 1.25)
    away = sweep(noise(0.34), 3600, 1300, 0.35, 0.8) * shape(length(0.34), 0.03, 0.28)
    return cut(tail(stack((release, 0, 0), (twang, 0, -2), (arrow, 0.035, -4), (away, 0.03, -8)), 0.12, 0.05), 0.55, 0.35)


def kompan_kusza_strzal(i):
    """A trigger, a short thick string, a wooden stock: harder than a bow and over at once."""
    lock = eq(struck(ours("kusza_strzal")), (80, -10), (250, 0), (900, 2), (6000, 2))
    stock = eq(struck(ours("kusza_loze")), (70, -10), (200, 0), (700, 3), (4000, 3))
    string = tone(np.interp(clock(0.3), (0, 0.3), (236, 205))) * decay(length(0.3), 0.05)
    bolt = at_peak(ours("swist", 1.45), 0.05)
    return cut(tail(stack((lock, 0, 0), (stock, 0.004, -1), (overtones(string, 3), 0.004, -8), (knock((385, 820, 1460), 0.022), 0, -5),
                          (bolt, 0, -7)), 0.15, 0.07), 0.5, 0.35)


def kompan_lancuch(i):
    """It runs out link after link until there is no more of it."""
    links = ours("lancuch", 0.55, 0.02)
    runs = drawn(links, (0, 0.05, 0.56, 0.61, 1.0), (1.6, 1.2, 1, 0.5, 0.35))
    jerk = piece(links, 0.33, 0.62, 0.22)
    return cut(stack((runs, 0, 0), (jerk, 0.6, 1), (thud(115, 0.04), 0.6, -6), (tick(600, 4200, 0.007), 0.6, -6)), 1.0, 0.2)


def kompan_krysztal_dzwiek(i):
    glass = eq(ours("krysztal_dzwiek", 0.46), (500, -24), (1500, 0), (6000, 0), (12000, -6))
    chime = ring(1.3, [(2217, 1), (3322, 0.4), (4986, 0.45), (7480, 0.2), (9310, 0.1)], 0.55)
    second = ring(1.2, [(3322, 1), (6640, 0.3), (8870, 0.15)], 0.4)
    return cut(tail(stack((chime, 0, 0), (glass, 0, -5), (second, 0.07, -8), (tick(3500, 12000, 0.002), 0, -10),
                          (glitter(0.8, 14, 5200, 9500, 0.06), 0.05, -17)), 0.4, 0.1), 1.2, 0.55)


def kompan_krysztal_peka(i):
    shatter = eq(ours("krysztal_peka", 0.8), (300, -14), (1200, 0), (9000, 0))
    split = stack((tick(1100, 9500, 0.006), 0, 0), (ring(0.4, [(1660, 1), (2790, 0.8), (4310, 0.5), (6120, 0.3)], 0.07), 0, -3))
    shards = grains(0.6, 26, lambda k: ring(0.12, [(sfx.rng.uniform(2300, 6800), 1),
                                                   (sfx.rng.uniform(5000, 9500), 0.4)], 0.025) * sfx.rng.uniform(0.15, 1), 1.5)
    return cut(tail(stack((split, 0, 0), (shatter, 0, 0), (shards, 0.03, -8)), 0.2, 0.06), 0.85, 0.35)


def kompan_beben(i):
    """The skin is what a phone can play, the barrel is what a speaker adds."""
    n = length(0.9)
    barrel = tone(66 * (1 + 0.35 * np.exp(-np.arange(n) / SR / 0.03))) * decay(n, 0.2)
    skin = ring(0.6, [(f, a) for f, a in ((132, 1), (210, 0.9), (282, 0.7), (350, 0.6), (437, 0.45), (590, 0.3), (742, 0.2))], 0.14)
    slap = band(noise(0.12), 350, 2800) * decay(length(0.12), 0.016)
    recorded = overtones(eq(ours("beben"), (30, -20), (60, -4), (120, 0), (400, 6)), 2.5)
    return cut(tail(stack((overtones(barrel, 2.6), 0, -2), (recorded, 0, -6), (skin, 0, 0), (slap, 0, 1),
                          (tick(700, 5200, 0.004), 0, -5)), 0.35, 0.12), 0.95, 0.45)


# ---------------------------------------------------------------- space

def kompan_portal(i):
    """The air starts to turn, and the turning opens."""
    n = length(1.3)
    t = clock(1.3)[:n]
    turning = 2 * np.pi * np.cumsum(np.interp(t, (0, 1.3), (5.5, 11))) / SR
    ring_ = sweep(noise(1.3), 380, 1500, 0.4, 0.7)[:n] * (0.5 + 0.5 * np.sin(turning))
    ring_ = ring_ + sweep(noise(1.3), 900, 3400, 0.4, 0.7)[:n] * (0.5 + 0.5 * np.sin(turning + 2.1))
    hum = overtones(sum(tone(np.interp(t, (0, 0.25, 1.3), (f * 0.75, f, f * 1.04))) for f in (110, 165.5, 221)) * (0.7 + 0.3 * np.sin(turning)), 1.8)
    veil = eq(ours("portal", 0.62), (200, -18), (700, 0), (3000, 2), (9000, -8))
    opening = eq(take("astra_otwarcie", 0), (150, -18), (500, 0), (3000, 0), (9000, -5))
    env = shape(n, 0.09, 0.85, 0.36, 1.4)
    return cut(tail(stack((ring_ * env, 0, 0), (hum * env, 0, -5), (veil, 0, -6), (opening[: length(1.2)], 0, -8),
                          (glitter(1.0, 34, 3600, 8200, 0.03), 0.1, -15)), 0.3, 0.1), 1.3, 0.35)


def kompan_grawitacja(i):
    """Space gets heavy, everything leans in, and the pull lets go without a sound."""
    end = 1.04
    n = length(end)
    t = clock(end)[:n]
    drop = stack((thud(70, 0.09), 0, 0), (overtones(tone(np.geomspace(190, 62, length(0.4))) * decay(length(0.4), 0.13), 2.4), 0, 0))
    wobble = 1 + 0.05 * np.sin(2 * np.pi * np.cumsum(np.interp(t, (0, end), (4, 13))) / SR)
    drone = overtones(tone(np.interp(t, (0, 0.2, end), (150, 92, 176)) * wobble), 3.0)
    air = sweep(noise(end), 260, 1900, 0.45, 1.8)[:n]
    pull = np.interp(t, (0, 0.12, 0.3, 0.9, end - 0.02, end), (0.55, 0.6, 0.42, 0.95, 1, 0))
    recorded = eq(drive(ours("grawitacja", 1.0, 0.0, 0.985), 3), (50, -14), (120, -2), (400, 6), (1500, 14))
    return cut(tail(stack((drop, 0, 0), (drone * pull, 0, -2), (air * pull ** 2, 0, -2), (recorded, end - 0.985, -4)), 0.12, 0.05), 1.15, 0.1)


def kompan_laser(i):
    """It comes from very high up, so it is thin, and it sings while the ground under it boils."""
    n = length(0.95)
    t = clock(0.95)[:n]
    line = sum(a * tone(np.interp(t, (0, 0.05, 0.95), (2700, 1240, 1180)) * h) for h, a in ((1, 1), (1.5, 0.5), (2, 0.45), (3, 0.25)))
    line = line * (0.7 + 0.3 * np.sign(np.sin(2 * np.pi * 92 * t)))
    boil = band(noise(0.95), 900, 5200)[:n] * np.interp(t, np.linspace(0, 0.95, 110), sfx.rng.uniform(0.1, 1, 110))
    beam = eq(ours("laser", 0.6), (400, -14), (1200, 0), (5000, -3), (12000, -14))
    env = shape(n, 0.004, 0.55, 0.35)
    return cut(tail(stack((line * env, 0, 0), (boil * env, 0, -4), (beam, 0, -7)), 0.2, 0.07), 0.98, 0.25)


def kompan_kosmos_szum(i):
    veil = eq(ours("kosmos_szum", 0.62, 0.08), (300, -20), (900, -2), (2500, 2), (7000, 0), (12000, -8))
    dust = eq(take("astra_pyl", 0), (300, -20), (1000, 0), (4000, 0), (12000, -6))
    n = length(1.3)
    far = sum(tone(np.full(n, f)) * (0.5 + 0.5 * np.sin(2 * np.pi * (rate * clock(1.3)[:n] + f % 1)))
              for f, rate in ((784.3, 0.9), (1174.8, 1.3), (1568.4, 1.7), (2349.7, 2.3)))
    env = shape(n, 0.16, 0.85, 0.25, 1.3)
    return cut(tail(stack((veil[:n], 0, 0), (dust[: length(1.2)], 0, -5), (far * env, 0, -14),
                          (glitter(1.15, 46, 2600, 7600, 0.09, 1.0), 0.02, -9)), 0.4, 0.15), 1.3, 0.4)


# ---------------------------------------------------------------- blows

def kompan_swist(i):
    air = at_peak(eq(ours("swist", (1.12, 0.86)[i]), (150, -14), (500, 0), (2500, 3), (9000, 0)), 0.08)
    blade = at_peak(eq(take("solaris_swist", i), (100, -20), (400, -2), (1500, 2), (8000, 0)), 0.08)
    whoosh = rise(sweep(noise(0.4), (620, 480)[i], (3300, 2500)[i], 0.45, 0.35), 0.08, 0.28, 1.6)
    return cut(stack((air, 0, 0), (blade, 0, -2), (whoosh, 0, 0)), 0.5, 0.5)


def kompan_skok(i):
    """A rustle of cloth, and the air on the way up."""
    cloth = at_peak(eq(ours("skok", 1.0, 0.1), (60, -26), (120, -14), (300, 0), (1000, 9), (4000, 12), (10000, 8)), 0.1)
    air = at_peak(eq(take("solaris_swist", 2), (100, -20), (400, 0), (8000, -4)), 0.12)
    up = rise(sweep(noise(0.5), 300, 2400, 0.45, 0.8), 0.12, 0.5, 1.1)
    return cut(stack((up, 0, 0), (air, 0, -4), (cloth, 0, -9)), 0.52, 0.4)


def kompan_cios_piesc(i):
    """Knuckles, skin, and the body behind it."""
    smack = eq(struck((ours("cios_piesc"), ours("cios_worek", 0.9))[i]), (60, -10), (150, 0), (500, 3), (2000, 9), (6000, 6))
    body = eq(struck(pitched(take("feral_cios", 0), (1.0, 0.86)[i])), (60, -12), (150, -2), (500, 3), (2000, 6), (7000, 0))
    skin = band(noise(0.08), (700, 550)[i], (5200, 4200)[i]) * decay(length(0.08), (0.009, 0.012)[i])
    return cut(tail(stack((skin, 0, (-1, 1)[i]), (smack, 0, 0), (body[: length(0.4)], 0, -2),
                          (thud((104, 92)[i], 0.045), 0, (-2, -4)[i])), 0.15, 0.06), 0.5, 0.45)


def kompan_ciecie(i):
    cut_ = eq(ours("ciecie", (0.92, 0.85)[i], k=i), (150, -16), (600, 0), (2500, 2), (12000, -5))
    cut_ = drawn(cut_, (0, 0.12, 0.45), (1, 1, 0.1))
    steel = ring(0.5, [(f * (1, 0.89)[i], a) for f, a in ((2480, 1), (3910, 0.7), (5630, 0.45), (7350, 0.25))], 0.14)
    edge = rise(sweep(noise(0.3), 1500, 6500, 0.4, 0.4), 0.03, 0.2, 1.0)
    return cut(tail(stack((tick(1800, 11000, 0.003), 0, -3), (cut_, 0, 0), (edge, 0, -5), (steel, 0.012, -11)), 0.12, 0.05), 0.52, 0.45)


# When a swing has to be loudest, or when the great moment comes in a sound that has one later than its start.
SWINGS = {"kompan_skrzydla": 0.12, "kompan_swist": 0.08, "kompan_skok": 0.1, "kompan_drzewo_pada": 0.95}
FILES = {kompan_wilk_klapniecie: 1, kompan_wilk_wycie: 1, kompan_pies_warkot: 1, kompan_lis_skowyt: 1, kompan_kot_syk: 1, kompan_lew_ryk: 1,
         kompan_niedzwiedz_ryk: 1, kompan_kon_rzenie: 1, kompan_kopyta: 1, kompan_sowa_huk: 1, kompan_kruk_krakanie: 1, kompan_orzel_krzyk: 1,
         kompan_zuraw_klekot: 1, kompan_nietoperz_pisk: 1, kompan_skrzydla: 1, kompan_skrzydla_male: 1, kompan_smok_ryk: 1,
         kompan_smok_kichniecie: 1, kompan_waz_syk: 1, kompan_zaba_kum: 1, kompan_zaba_jezyk: 1, kompan_foka_ryk: 1, kompan_wieloryb_spiew: 1,
         kompan_kogut_pianie: 1, kompan_owca_beczenie: 1,
         kompan_wydra_pisk: 1, kompan_owad_bzyk: 1, kompan_owad_roj: 1, kompan_zadlo: 1, kompan_szczypce: 1, kompan_pajak_syk: 1, kompan_siec: 1,
         kompan_pancerz_toczenie: 1, kompan_pancerz_uderzenie: 1, kompan_sluz_skok: 1, kompan_sluz_plask: 1, kompan_maluch_radosc: 1,
         kompan_maluch_zlosc: 1, kompan_golem_krok: 1, kompan_golem_ryk: 1, kompan_maszyna_start: 1, kompan_maszyna_tlok: 1,
         kompan_krzyk_wojownika: 1, kompan_krzyk_wojowniczki: 1, kompan_smiech_mnicha: 1, kompan_spiew_syreny: 1, kompan_szept: 1,
         kompan_chichot_wiedzmy: 1, kompan_starzec_zaklecie: 1, kompan_gniew_wladcy: 1, kompan_liscie: 1, kompan_pnacza: 1, kompan_drewno_trzask: 1,
         kompan_drzewo_pada: 1, kompan_piasek_podmuch: 1, kompan_piasek_zapada: 1, kompan_snieg_podmuch: 1, kompan_sniezka: 1, kompan_kra_peka: 1,
         kompan_babelki: 1, kompan_babel_peka: 1, kompan_gejzer: 1, kompan_muszla: 1, kompan_zarodniki_puf: 1, kompan_grzyb_boing: 1,
         kompan_mikstura: 1, kompan_lawa_chlup: 1, kompan_erupcja: 1, kompan_para_syk: 1, kompan_grad: 1, kompan_iskra: 2, kompan_grzmot_krotki: 1,
         kompan_kowadlo: 1, kompan_bambus: 1, kompan_gong: 1, kompan_dzwon: 1, kompan_dzwoneczki: 1, kompan_wachlarz: 1, kompan_luk_strzal: 1,
         kompan_kusza_strzal: 1, kompan_lancuch: 1, kompan_krysztal_dzwiek: 1, kompan_krysztal_peka: 1, kompan_beben: 1, kompan_portal: 1,
         kompan_grawitacja: 1, kompan_laser: 1, kompan_kosmos_szum: 1, kompan_swist: 2, kompan_skok: 1, kompan_cios_piesc: 2, kompan_ciecie: 2}
