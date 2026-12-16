package pl.mchosting.server.smecz;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Only the last uninterrupted possession can earn credit for the point. */
final class TeamPlay {
    private record Touch(UUID player, ShotKind kind) {}

    private int side = -1;
    private Touch first;
    private Touch previous;
    private Touch last;

    void touch(UUID player, int team, ShotKind kind) {
        if (side != team || kind.isServe() || kind == ShotKind.BLOCK) {
            previous = null;
            last = null;
        }
        side = team;
        first = previous;
        previous = last;
        last = new Touch(player, kind);
    }

    record Credit(UUID assistant, Set<UUID> combo) {}

    Credit credit(UUID scorer, int winner) {
        if (side != winner
                || previous == null
                || previous.kind() != ShotKind.SET
                || !last.player().equals(scorer)
                || previous.player().equals(scorer)
                || (last.kind() != ShotKind.SPIKE && last.kind() != ShotKind.QUICK && last.kind() != ShotKind.HIT)) {
            return new Credit(null, Set.of());
        }
        Set<UUID> combo = new HashSet<>();
        if (first != null
                && !first.player().equals(previous.player())
                && (first.kind() == ShotKind.DIG || first.kind() == ShotKind.SET || first.kind() == ShotKind.HIT)
                && last.kind() != ShotKind.HIT) {
            combo.add(first.player());
            combo.add(previous.player());
            combo.add(scorer);
        }
        return new Credit(previous.player(), Set.copyOf(combo));
    }

    static boolean perfect(double verticalSpeed, double distance) {
        return Math.abs(verticalSpeed) <= 0.15 && distance <= 2.5;
    }
}
