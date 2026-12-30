"""The voices of the boats (Java: lowisko/Engine.java): engines, steam, wind in the sails and the water along the hull.

Each of them is one short run that the game starts again and again. A run repeats after a whole number of ticks (RUNS), and its file
is JOIN longer: the end of one run fades under the start of the next, and as both play the same there, nobody hears where they meet.
The plugin plays a run faster and higher the faster the boat goes, and always so that it ends on a tick.

lowisko_sfx.py writes the files; everything here is computed from a fixed seed, there are no recordings.
"""
import numpy as np

SR = 44100
TAU = 2 * np.pi
JOIN = .2

# Ticks after which each of them repeats at its own speed; the same numbers as in Engine.java.
RUNS = {"ponton": 15, "skuter": 15, "motorowka": 15, "diesel": 18, "para": 24, "sruba": 30, "zagle": 60, "kadlub": 40}


class Ring:
    """One run: a line of samples whose end is joined to its beginning, so that all in it repeats by construction."""

    def __init__(self, name, r):
        self.r = r
        self.seconds = RUNS[name] / 20
        self.n = int(round(self.seconds * SR))

    def folded(self, line, kernel):
        return np.fft.irfft(np.fft.rfft(line) * np.fft.rfft(kernel, self.n), self.n)

    def beats(self, count, uneven=0., rough=0., pattern=(1.,)):
        """So many strokes at even distances; ``uneven`` moves them by a part of that distance, ``rough`` changes how hard they are."""
        line = np.zeros(self.n)
        for i in range(count):
            at = (i + .5 + uneven * self.r.standard_normal()) * self.n / count
            low = int(np.floor(at))
            hard = pattern[i % len(pattern)] * (1 + rough * self.r.standard_normal())
            line[low % self.n] += hard * (1 - at + low)
            line[(low + 1) % self.n] += hard * (at - low)
        return line

    def rings(self, beats, *tones):
        """Every stroke lets some pipes ring: (Hz, seconds until it has died to a third, how loud)."""
        t = np.arange(min(self.n, int(.4 * SR))) / SR
        kernel = sum(loud * np.sin(TAU * f * t) * np.exp(-t / fall) for f, fall, loud in tones)
        return self.folded(beats, kernel)

    def noise(self, low, high, steep=2):
        """Endless noise between two pitches, as loud on the whole as a sine of 1."""
        f = np.fft.rfftfreq(self.n, 1 / SR)
        gain = 1 / np.sqrt(1 + (low / np.maximum(f, 1e-9)) ** (2 * steep)) / np.sqrt(1 + (f / high) ** (2 * steep))
        x = np.fft.irfft(np.fft.rfft(self.r.standard_normal(self.n)) * gain, self.n)
        return x / np.sqrt(np.mean(x * x))

    def puffs(self, beats, rise, fall, low, high):
        """Every stroke blows some noise."""
        t = np.arange(min(self.n, int(6 * fall * SR))) / SR
        return self.folded(beats, (1 - np.exp(-t / rise)) * np.exp(-t / fall)) * self.noise(low, high)

    def waves(self, fast, deep):
        """Slowly louder and softer around 1, up to so many times in a run."""
        t = np.arange(self.n) / self.n
        x = sum(self.r.uniform(.5, 1) * np.sin(TAU * (k * t + self.r.random())) for k in range(1, fast + 1))
        return 1 + deep * x / np.abs(x).max()

    def hum(self, times, *louds):
        """A tone that swings so many times in a run, with its overtones."""
        t = np.arange(self.n) / self.n
        return sum(loud * np.sin(TAU * times * (k + 1) * t + k) for k, loud in enumerate(louds))

    def band(self, x, low, high, steep=2):
        f = np.fft.rfftfreq(self.n, 1 / SR)
        gain = 1 / np.sqrt(1 + (low / np.maximum(f, 1e-9)) ** (2 * steep)) / np.sqrt(1 + (f / high) ** (2 * steep))
        return np.fft.irfft(np.fft.rfft(x) * gain, self.n)


def level(x):
    return x / np.sqrt(np.mean(x * x))


def dinghy(s):
    """A small outboard: thin, quick and nasal, half of it under water."""
    beats = s.beats(54, .05, .16, (1., .82))
    x = level(s.rings(beats, (185, .010, 1.), (410, .007, .9), (930, .003, .7)))
    x += .5 * level(s.puffs(beats, .001, .004, 500, 3200))
    x = np.tanh(1.5 * x * s.waves(9, .3))
    return s.band(x, 130, 4200) + .10 * s.noise(700, 3000)


def scooter(s):
    """High revs, a turbine that whistles a little, and the jet of water behind it."""
    beats = s.beats(90, .03, .12, (1., .86, .93))
    x = level(s.rings(beats, (240, .008, 1.), (520, .006, .9), (1150, .0025, .6)))
    x += .35 * level(s.puffs(beats, .0008, .003, 800, 4000))
    x = np.tanh(1.7 * x * s.waves(7, .16))
    return s.band(x, 160, 5200) + .055 * s.hum(720, 1., .35) + .20 * s.noise(1100, 5200) * s.waves(6, .25)


def speedboat(s):
    """Eight cylinders that do not fire evenly: this is what growls."""
    beats = s.beats(48, .03, .10, (1., .62, .95, .5, 1.08, .74, .56, .9))
    x = level(s.rings(beats, (98, .024, 1.), (205, .013, 1.), (430, .007, .75), (900, .003, .4)))
    x += .45 * level(s.puffs(beats, .001, .008, 300, 2200))
    x = np.tanh(2.1 * x * s.waves(6, .18))
    return s.band(x, 75, 3600) + .09 * s.noise(500, 2600)


def diesel(s):
    """An old cutter: tuk, tuk, tuk, tuk."""
    beats = s.beats(8, .012, .05, (1., .84, .95, .78))
    x = s.rings(beats, (72, .050, 1.), (150, .034, 1.), (330, .014, .8), (790, .005, .7), (1650, .0025, .4))
    x = x / np.abs(x).max()
    puff = s.puffs(beats, .006, .036, 220, 1100)
    x += .55 * puff / np.abs(puff).max()
    x = np.tanh(1.6 * x)
    return s.band(x, 60, 3000) + .035 * s.noise(120, 700) * s.waves(5, .3)


def steam(s):
    """Tsch, tsch, tsch, tsch: the first of four is the hardest, and the paddles beat the water."""
    beats = s.beats(4, .008, .03, (1., .66, .8, .62))
    puff = s.puffs(beats, .014, .085, 380, 2600)
    x = puff / np.abs(puff).max()
    thud = s.rings(beats, (82, .060, 1.), (170, .040, .8), (300, .02, .4))
    x += .5 * thud / np.abs(thud).max()
    paddles = s.puffs(s.beats(8, .05, .2), .03, .06, 250, 1500)
    x += .22 * paddles / np.abs(paddles).max()
    return s.band(np.tanh(1.3 * x), 60, 3400) + .03 * s.noise(200, 1200)


def screw(s):
    """The submarine: a soft electric hum and the blades of a slow screw."""
    x = s.hum(165, 1., .55, .5, .22, .16) * s.waves(4, .12)
    blades = s.puffs(s.beats(9, .02, .1, (1., .8, .9)), .03, .05, 160, 900)
    x = .5 * level(x) + .55 * level(blades)
    return s.band(x, 80, 2200) + .05 * s.noise(300, 1200)


def sails(s):
    """Wind that leans into the canvas; now and then the cloth beats once."""
    gusts = s.waves(5, .42)
    x = s.noise(190, 720) * gusts + .30 * s.noise(700, 2100) * gusts ** 2
    line = np.zeros(s.n)
    for at, hard in ((.13, 1.), (.19, .55), (.61, .8)):
        line[int(at * s.n)] = hard
    cloth = s.puffs(line, .006, .05, 110, 760)
    return x + 1.5 * cloth / np.abs(cloth).max()


def hull(s):
    """Water that runs along the planks and closes behind them."""
    x = s.noise(320, 1500) * s.waves(9, .4) + .5 * s.noise(1400, 4200) * s.waves(14, .55)
    t = np.arange(int(.09 * SR)) / SR
    drops = np.zeros(s.n)
    for _ in range(20):
        low = s.r.uniform(380, 900)
        drop = np.sin(TAU * np.cumsum(low * (1 + 6 * t)) / SR) * np.exp(-t * 55) * np.minimum(1, t / .002)
        at = s.r.integers(s.n)
        drops[(at + np.arange(len(t))) % s.n] += s.r.uniform(.4, 1) * drop
    return x + 1.1 * drops


MAKERS = {"ponton": dinghy, "skuter": scooter, "motorowka": speedboat, "diesel": diesel, "para": steam, "sruba": screw, "zagle": sails,
          "kadlub": hull}


def run(name, r):
    """The file of one voice: a run and the beginning of the next one, that fades out while the next one fades in."""
    x = MAKERS[name](Ring(name, r))
    join = int(JOIN * SR)
    x = np.concatenate([x, x[:join]])
    fade = np.sin(np.linspace(0, np.pi / 2, join)) ** 2
    x[:join] *= fade
    x[-join:] *= fade[::-1]
    return x
