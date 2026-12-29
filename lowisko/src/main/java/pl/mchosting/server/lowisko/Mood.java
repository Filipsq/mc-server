package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The light, the weather and the sounds of every part of the sea. All of it is only for the one player who is there:
 * while it is evening in the port, somebody else sees the northern lights in the fjord.
 */
final class Mood implements Part {

    /** Who has come this far within a tick did not sail; their day changes at once. */
    private static final double JUMP = 40;

    /** Ticks between two sounds of a place, at least and at most. */
    private static final int QUIET = 90;

    private static final int LONG_QUIET = 260;

    /** The same for our own sounds, which last up to seven seconds: never two of them at once. */
    private static final int CALM = 240;

    private static final int LONG_CALM = 700;

    /** During a fight a place is silent; so many ticks later it is asked again. */
    private static final int AFTER = 40;

    /** From here on the smoke of the volcano can be seen. */
    private static final double SMOKE = 330;

    private static final class Sky {
        private int time;
        private double x;
        private double z;
        private boolean rain;
        private int sound = QUIET;
        private int flash = LONG_QUIET;
    }

    /** A sound of the game that belongs to a place, played softly. */
    private record Voice(Sound sound, float volume, float low, float high) {}

    private static final Map<Climate, Voice[]> VOICES = Map.of(
            Climate.WIECZOR,
            new Voice[] {
                new Voice(Sound.BLOCK_FIREFLY_BUSH_IDLE, 0.3f, 0.8f, 1.1f),
                new Voice(Sound.ENTITY_BOAT_PADDLE_WATER, 0.12f, 0.6f, 0.8f),
                new Voice(Sound.BLOCK_BELL_USE, 0.05f, 0.5f, 0.55f)
            },
            Climate.POLUDNIE,
            new Voice[] {
                new Voice(Sound.ENTITY_PARROT_AMBIENT, 0.14f, 0.8f, 1.2f),
                new Voice(Sound.ENTITY_DOLPHIN_AMBIENT_WATER, 0.16f, 0.9f, 1.1f)
            },
            Climate.ZORZA,
            new Voice[] {
                new Voice(Sound.ENTITY_BREEZE_IDLE_AIR, 0.22f, 0.5f, 0.7f),
                new Voice(Sound.ENTITY_BREEZE_IDLE_AIR, 0.16f, 0.5f, 0.6f),
                new Voice(Sound.BLOCK_GLASS_BREAK, 0.1f, 0.5f, 0.6f)
            },
            Climate.POZOGA,
            new Voice[] {
                new Voice(Sound.BLOCK_LAVA_AMBIENT, 0.3f, 0.6f, 0.9f),
                new Voice(Sound.BLOCK_LAVA_POP, 0.25f, 0.6f, 1f),
                new Voice(Sound.ENTITY_GENERIC_EXPLODE, 0.07f, 0.5f, 0.5f)
            },
            Climate.SZTORM,
            new Voice[] {
                new Voice(Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.25f, 0.5f, 0.8f),
                new Voice(Sound.AMBIENT_UNDERWATER_LOOP_ADDITIONS_RARE, 0.25f, 0.7f, 1f),
                new Voice(Sound.BLOCK_BELL_RESONATE, 0.12f, 0.5f, 0.6f)
            },
            Climate.OTCHLAN,
            new Voice[] {
                new Voice(Sound.AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE, 0.35f, 0.5f, 0.7f),
                new Voice(Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.2f, 0.5f, 0.6f)
            });

    private final LowiskoPlugin game;
    private final Map<UUID, Sky> skies = new HashMap<>();
    private Aurora aurora;
    private double crater;
    private int ticks;

    Mood(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World world) {
        aurora = new Aurora(world);
        crater = Sea.floor(Island.WULKAN.x, Island.WULKAN.z) + 3;
    }

    @Override
    public void join(Player player, Journal journal) {
        Sky sky = new Sky();
        arrive(player, sky);
        skies.put(player.getUniqueId(), sky);
    }

    private void arrive(Player player, Sky sky) {
        Climate climate = climate(player);
        sky.time = climate.time;
        player.setPlayerTime(sky.time, false);
        rain(player, sky, climate.rain);
        sky.x = player.getX();
        sky.z = player.getZ();
    }

    private Climate climate(Player player) {
        long second = Math.floorDiv(game.occasions().clock(), 1000L);
        return Climate.of(player.getX(), player.getZ(), Almanac.next(second), second);
    }

    private static void rain(Player player, Sky sky, boolean rain) {
        sky.rain = rain;
        player.setPlayerWeather(rain ? WeatherType.DOWNFALL : WeatherType.CLEAR);
    }

    @Override
    public void tick() {
        ticks++;
        if (aurora != null) {
            aurora.tick();
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        Sky sky = skies.get(player.getUniqueId());
        if (sky == null || !game.isHere(player.getWorld())) {
            return;
        }
        if (Math.hypot(player.getX() - sky.x, player.getZ() - sky.z) > JUMP) {
            arrive(player, sky);
        }
        sky.x = player.getX();
        sky.z = player.getZ();
        Climate climate = climate(player);
        if (sky.time != climate.time) {
            sky.time = Climate.step(sky.time, climate.time);
            if (climate == Climate.GWIAZDY) {
                // The night falls three times as fast, so that nobody misses the first stars.
                sky.time = Climate.step(Climate.step(sky.time, climate.time), climate.time);
            }
            player.setPlayerTime(sky.time, false);
        }
        if (sky.rain != climate.rain) {
            rain(player, sky, climate.rain);
        }
        air(player, climate);
        smoke(player);
        if (--sky.sound <= 0) {
            if (game.angler(player).filter(Angler::busy).isPresent()) {
                // The ears belong to the fish now.
                sky.sound = AFTER;
            } else if (Sounds.far(player, climate)) {
                sky.sound = random(CALM, LONG_CALM);
            } else {
                sky.sound = random(QUIET, LONG_QUIET);
                voice(player, climate);
            }
        }
        if (climate.rain && --sky.flash <= 0) {
            sky.flash = random(QUIET * 2, LONG_QUIET * 2);
            lightning(player);
        }
    }

    /** A few light things in the air around the player; nobody else gets them. */
    private void air(Player player, Climate climate) {
        Location at = player.getLocation();
        switch (climate) {
            case WIECZOR -> {
                if (ticks % 14 == 0 && Sea.floor(at.getBlockX(), at.getBlockZ()) > Harbour.SEA) {
                    player.spawnParticle(Particle.FIREFLY, at.add(0, 1.5, 0), 1, 7, 1.5, 7, 0);
                }
            }
            case POLUDNIE -> {
                if (ticks % 5 == 0) {
                    glitter(player, at);
                }
            }
            case ZORZA -> {
                if (ticks % 2 == 0) {
                    player.spawnParticle(Particle.SNOWFLAKE, at.add(0, 5, 0), 3, 9, 3.5, 9, 0.015);
                }
            }
            case POZOGA -> {
                if (ticks % 4 == 0) {
                    player.spawnParticle(Particle.SMALL_FLAME, at.add(0, 3, 0), 1, 9, 3, 9, 0.012);
                }
                if (ticks % 3 == 0) {
                    player.spawnParticle(Particle.WHITE_ASH, at.add(0, 2, 0), 4, 9, 4, 9, 0);
                }
            }
            case GWIAZDY -> {
                if (ticks % 9 == 0) {
                    player.spawnParticle(Particle.END_ROD, at.add(0, 4, 0), 1, 10, 3, 10, 0.004);
                }
            }
            case SZTORM, OTCHLAN -> {
                if (ticks % 12 == 0) {
                    ghost(player, at);
                }
            }
        }
    }

    /** The sun on the waves. */
    private static void glitter(Player player, Location at) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double x = at.getX() + random.nextDouble(-18, 18);
        double z = at.getZ() + random.nextDouble(-18, 18);
        if (Sea.floor((int) Math.floor(x), (int) Math.floor(z)) < Harbour.SEA) {
            player.spawnParticle(Particle.WAX_OFF, x, Harbour.SEA + 1.02, z, 1, 0.2, 0, 0.2, 0);
        }
    }

    /** Something pale that rises out of the deep. */
    private static void ghost(Player player, Location at) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double x = at.getX() + random.nextDouble(-14, 14);
        double z = at.getZ() + random.nextDouble(-14, 14);
        if (Sea.floor((int) Math.floor(x), (int) Math.floor(z)) < Harbour.SEA - 3) {
            player.spawnParticle(Particle.SOUL, x, Harbour.SEA + 0.9, z, 1, 0.3, 0, 0.3, 0.02);
        }
    }

    /** The smoke over the volcano, to be seen long before the mountain itself. */
    private void smoke(Player player) {
        if (ticks % 4 != 0 || Island.WULKAN.away(player.getX(), player.getZ()) > SMOKE) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // A count of nothing makes the three numbers after it the way the smoke goes.
        player.spawnParticle(
                Particle.CAMPFIRE_SIGNAL_SMOKE,
                Island.WULKAN.x + random.nextDouble(-5, 5),
                crater,
                Island.WULKAN.z + random.nextDouble(-5, 5),
                0,
                0.02,
                0.16,
                -0.03,
                1,
                null,
                true);
    }

    private static void voice(Player player, Climate climate) {
        Voice[] voices = VOICES.get(climate);
        if (voices == null) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Voice voice = voices[random.nextInt(voices.length)];
        float pitch = voice.low + random.nextFloat() * (voice.high - voice.low);
        Location from = player.getLocation().add(random.nextDouble(-6, 6), 2, random.nextDouble(-6, 6));
        player.playSound(from, voice.sound, SoundCategory.AMBIENT, voice.volume, pitch);
    }

    /** A flash of lightning far out at sea; it hurts nobody and burns nothing. */
    private static void lightning(Player player) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(Math.PI * 2);
        double away = random.nextDouble(55, 85);
        Location at = player.getLocation().add(Math.cos(angle) * away, 0, Math.sin(angle) * away);
        at.setY(Harbour.SEA + 1);
        if (at.isChunkLoaded()
                && Sea.open(at.getX(), at.getZ()) | Sea.floor(at.getBlockX(), at.getBlockZ()) < Harbour.SEA) {
            player.getWorld().strikeLightningEffect(at);
        }
    }

    private static int random(int from, int to) {
        return ThreadLocalRandom.current().nextInt(from, to);
    }

    /** The hub has its own day and its own weather. */
    @Override
    public void leave(Player player) {
        if (skies.remove(player.getUniqueId()) != null) {
            player.resetPlayerTime();
            player.resetPlayerWeather();
        }
    }

    @Override
    public void close() {
        if (aurora != null) {
            aurora.close();
        }
    }
}
