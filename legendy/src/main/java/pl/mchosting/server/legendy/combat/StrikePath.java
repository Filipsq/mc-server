package pl.mchosting.server.legendy.combat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** A single contact can consist of several strokes. Overlaps never award a second hit. */
public enum StrikePath {
    CLASSIC,
    LEFT,
    RIGHT,
    NEEDLE,
    FORK,
    TALON,
    HAMMER,
    SWEEP,
    SCISSORS,
    HOOK,
    WINGS,
    RIPPLE,
    GATE,
    BLAZE,
    LANCE,
    FAN,
    QUAKE,
    FANG,
    SURGE,
    WHIP,
    COMET,
    TWINS,
    CRACK,
    CROSS,
    FLOWER,
    SPIRAL,
    STARS,
    TIDE,
    VORTEX,
    SEAL,
    CLOCK,
    ECLIPSE,
    ORBIT,
    BARRAGE,
    PRISM,
    HOURGLASS,
    PETALS,
    CAGE,
    NOVA,
    ROAR,
    REAP,
    FLURRY,
    WHEEL,
    RAIN,
    RIFT,
    PILLARS,
    JAWS,
    LASH;

    public enum Kind {
        LINE,
        CONE,
        DISC
    }

    public record Zone(Kind kind, Vec start, Vec facing, double reach, double breadth) {
        List<Integer> find(List<Targeting.Body> bodies) {
            return switch (kind) {
                case LINE -> Targeting.line(start, facing, reach, breadth, bodies);
                case CONE -> Targeting.cone(start, facing, reach, breadth, bodies);
                case DISC -> Targeting.circle(start, reach, bodies);
            };
        }

        /** Points on the actual path, for the contact flash. */
        public Vec point(double t) {
            return switch (kind) {
                case LINE -> start.add(facing.mul(reach * t));
                case CONE -> start.add(facing.turn((t - .5) * breadth).mul(reach));
                case DISC -> start.add(facing.turn(360 * t).mul(reach));
            };
        }
    }

    public static List<Integer> resolve(List<Zone> zones, List<Targeting.Body> bodies) {
        var unique = new LinkedHashSet<Integer>();
        for (Zone z : zones) unique.addAll(z.find(bodies));
        return List.copyOf(unique);
    }

    private static Zone line(Vec from, Vec dir, double len, double width) {
        return new Zone(Kind.LINE, from, dir, len, width);
    }

    private static Zone disc(Vec from, double radius) {
        return new Zone(Kind.DISC, from, Vec.ofYaw(0), radius, 0);
    }

    private static Zone arc(Vec from, Vec dir, double len, double angle) {
        return new Zone(Kind.CONE, from, dir, len, angle);
    }

    /** Source and facing for directional strikes. Centre is the locked aim spot or the caster for fields. */
    public List<Zone> zones(Move move, Vec source, Vec facing, Vec center, int index, double pulse) {
        Vec f = facing.flat().unit(), side = f.turn(90);
        double range = move.range() * pulse;
        double width = Math.max(1.7, move.width());
        double radius = move.radius() * pulse;
        double phase = move.hits() == 1 ? 1 : (double) index / (move.hits() - 1);
        double sign = index % 2 == 0 ? 1 : -1;
        double turn = index * 137.5;
        var out = new ArrayList<Zone>(6);
        switch (this) {
            case CLASSIC -> throw new IllegalStateException("Use the shape's own resolver");
            case LEFT, RIGHT -> out.add(arc(source, f.turn(this == LEFT ? -22 : 22), range, move.angle()));
            case NEEDLE -> {
                out.add(line(source, f, range, width));
                out.add(disc(source.add(f.mul(range * .78)), range * .29));
            }
            case FORK, TALON, FAN -> {
                double angle = this == FORK ? 23 : this == TALON ? 37 : 12 + phase * 25;
                for (int i = -1; i <= 1; i++)
                    out.add(line(source, f.turn(i * angle), range, i == 0 ? width : width * .75));
            }
            case HAMMER -> {
                out.add(disc(source.add(f.mul(range * .52)), range * .54));
                out.add(line(source, f, range, width));
            }
            case SWEEP -> out.add(arc(source, f.turn(30 * sign), range, 205));
            case SCISSORS -> {
                out.add(line(source, f, range, width * .85));
                for (int i : new int[] {-1, 1})
                    out.add(line(source.add(side.mul(i * range * .3)), f.turn(-i * 30), range, width));
            }
            case HOOK -> {
                out.add(arc(source, f, range, move.angle()));
                out.add(disc(source.add(side.mul(-range * .55)), range * .53));
            }
            case WINGS -> {
                out.add(arc(source, f, range, 85));
                for (int i : new int[] {-1, 1})
                    out.add(disc(source.add(f.turn(i * 63).mul(range * .6)), range * .44));
            }
            case GATE -> {
                out.add(line(source, f, range, width));
                out.add(line(source.add(f.mul(range * .75)).sub(side.mul(range * .32)), side, range * .64, width));
            }
            case BLAZE -> {
                out.add(arc(source, f, range, 75));
                out.add(disc(source.add(f.mul(range * .75)), range * .43));
            }
            case LANCE -> {
                out.add(line(source, f, range, width));
                out.add(arc(source, f, range * .45, 150));
            }
            case FANG, FLURRY -> {
                out.add(line(source.add(side.mul(sign * .45)), f.turn(-sign * 12), range, width));
                if (this == FLURRY) out.add(arc(source, f.turn(sign * 24), range * .9, 105));
            }
            case SURGE -> {
                out.add(line(source, f, range, width));
                out.add(disc(source.add(f.mul(range)), width));
            }
            case WHIP -> out.add(arc(source, f.turn(65 * phase - 33), range, 105));
            case COMET -> {
                out.add(line(source, f, range, width));
                out.add(disc(source.add(f.mul(range * .68)), range * .47));
            }
            case CRACK -> {
                out.add(line(source, f, range, width));
                for (int i : new int[] {-1, 1})
                    out.add(line(source.add(f.mul(range * .35)), f.turn(36 * i), range * .65, width * .8));
            }
            case TIDE -> {
                out.add(line(source, f, range, width * .62));
                out.add(line(source.add(f.mul(range * .8)).sub(side.mul(width * .65)), side, width * 1.3, range * .4));
            }
            case PRISM -> {
                out.add(line(source, f, range, width));
                out.add(line(source, f.turn(sign * (8 + phase * 18)), range, width * .85));
            }
            case JAWS -> {
                out.add(arc(source, f, range, 30 + phase * 60));
                out.add(line(source, f, range, width));
            }
            case LASH -> out.add(arc(source, f.turn(sign * 20), range, move.angle() + 20));
            case RIPPLE -> out.add(disc(center, radius * (.5 + .5 * phase)));
            case QUAKE -> {
                out.add(disc(center, radius * .68));
                for (int i = 0; i < 4; i++) out.add(line(center, f.turn(i * 90 + index * 45), radius, radius * .5));
            }
            case CROSS, CLOCK, RIFT, HOURGLASS -> {
                double angle = switch (this) {
                    case CLOCK -> index * 36;
                    case RIFT -> 45 * sign;
                    case HOURGLASS -> index % 2 == 0 ? 45 : 0;
                    default -> 0;
                };
                for (int i = 0; i < (this == RIFT ? 1 : 2); i++) {
                    Vec ray = f.turn(angle + 90 * i);
                    out.add(line(center.sub(ray.mul(radius)), ray, radius * 2, radius * .68));
                }
                out.add(disc(center, radius * .47));
            }
            case TWINS, ECLIPSE -> {
                double shift = this == TWINS ? .42 : .5 * (1 - phase);
                for (int i : new int[] {-1, 1})
                    out.add(disc(center.add(side.mul(radius * shift * i)), radius * (1 - shift)));
            }
            case FLOWER, STARS, SEAL, CAGE, PETALS -> {
                int count = switch (this) {
                    case STARS -> 5;
                    case SEAL -> 3;
                    case CAGE -> 4;
                    default -> 2;
                };
                out.add(disc(center, radius * (this == FLOWER ? .68 : .52)));
                for (int i = 0; i < count; i++) {
                    Vec ray = f.turn(index * 31 + i * 360. / count);
                    if (this == CAGE) out.add(line(center, ray, radius, radius * .45));
                    else out.add(disc(center.add(ray.mul(radius * .64)), radius * .37));
                }
            }
            case SPIRAL, ORBIT, VORTEX, RAIN, BARRAGE, PILLARS -> {
                double offset = switch (this) {
                    case SPIRAL -> .45 * phase;
                    case ORBIT -> .48;
                    case VORTEX -> .45 * (1 - phase);
                    case RAIN -> .32;
                    case BARRAGE -> .25;
                    default -> .4;
                };
                Vec drift = switch (this) {
                    case BARRAGE -> side.mul(sign);
                    case PILLARS -> f.mul(2 * phase - 1);
                    case RAIN -> f.turn(turn);
                    default -> f.turn(index * 60);
                };
                out.add(disc(center.add(drift.mul(radius * offset)), radius * (1 - offset)));
            }
            case NOVA -> out.add(disc(center, radius * (index % 2 == 0 ? 1 : .68)));
            case ROAR -> {
                out.add(disc(center, radius * .6));
                out.add(arc(center, f, radius, 135));
            }
            case REAP -> {
                out.add(disc(center, radius * .72));
                out.add(arc(center, f.turn(180), radius, 200));
            }
            case WHEEL -> {
                out.add(disc(center, radius * .65));
                out.add(arc(center, f.turn(index * 120), radius, 150));
            }
        }
        return out;
    }
}
