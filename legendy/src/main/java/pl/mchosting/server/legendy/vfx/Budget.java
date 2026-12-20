package pl.mchosting.server.legendy.vfx;

/**
 * Keeps one player's effects within limits: a cap on live effect models and a particle allowance that refills
 * every tick. When the cap is reached, new decorative layers are skipped; damage is never affected.
 */
public final class Budget {
    /** Particles a player may cause per tick at full quality. */
    public static final int PARTICLES_PER_TICK = 60;
    /** Unused particle allowance carries over up to this many ticks, so bursts still look full. */
    public static final int BURST_TICKS = 6;

    private int displays;
    private double particles = PARTICLES_PER_TICK * BURST_TICKS;

    /** Refills the particle allowance; call once per tick. */
    public void tick() {
        particles = Math.min(PARTICLES_PER_TICK * BURST_TICKS, particles + PARTICLES_PER_TICK);
    }

    /** Asks for room for {@code wanted} models; returns how many may be spawned. */
    public int takeDisplays(int wanted, Quality quality) {
        int granted = Math.clamp(quality.displays - displays, 0, wanted);
        displays += granted;
        return granted;
    }

    public void releaseDisplays(int count) {
        displays = Math.max(0, displays - count);
    }

    /** Asks for {@code wanted} particles; returns how many may be spawned (scaled by quality, never negative). */
    public int takeParticles(int wanted, Quality quality) {
        int scaled = (int) Math.round(wanted * quality.particles);
        int granted = (int) Math.min(scaled, particles);
        particles -= granted;
        return granted;
    }

    public int displays() {
        return displays;
    }
}
