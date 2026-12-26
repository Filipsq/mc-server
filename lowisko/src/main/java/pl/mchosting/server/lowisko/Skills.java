package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;

/**
 * The tree of skills: what can be learned, and when. Every level of the angler ({@link Practice}) brings one point and
 * every step of a skill costs one. A skill opens with the first step of the one before it, the top of a branch when the
 * rest of the branch is full, and the crown with all four tops. In the end everything can be learned, so there is no
 * wrong choice and nothing to undo.
 */
final class Skills {

    /** Points for the whole tree. */
    static final int ALL = Arrays.stream(Skill.values()).mapToInt(Skill::most).sum();

    enum Answer {
        DONE,
        /** The skill is full. */
        FULL,
        /** Another one comes first. */
        CLOSED,
        /** No point left. */
        POOR
    }

    private Skills() {}

    /** Points that are not used yet. */
    static int points(Journal journal) {
        return Math.max(0, Math.min(ALL, Practice.level(journal.practice) - 1) - spent(journal));
    }

    static int spent(Journal journal) {
        return journal.skills.values().stream().mapToInt(Integer::intValue).sum();
    }

    static boolean full(Journal journal, Skill skill) {
        return journal.level(skill) >= skill.most();
    }

    /** Whether the skills below this one are learned far enough. */
    static boolean open(Journal journal, Skill skill) {
        return missing(journal, skill).isEmpty();
    }

    /** What has to be learned before this skill: the first ones that are missing. */
    static List<Skill> missing(Journal journal, Skill skill) {
        if (skill.branch.isEmpty()) {
            return Arrays.stream(Branch.values())
                    .map(branch -> branch.skills().getLast())
                    .filter(top -> !full(journal, top))
                    .toList();
        }
        List<Skill> before = skill.branch.get().skills();
        before = before.subList(0, before.indexOf(skill));
        if (skill.top()) {
            return before.stream().filter(each -> !full(journal, each)).toList();
        }
        return before.isEmpty() || journal.level(before.getLast()) > 0 ? List.of() : List.of(before.getLast());
    }

    /** The next step of a skill. */
    static Answer learn(Journal journal, Skill skill) {
        if (full(journal, skill)) {
            return Answer.FULL;
        }
        if (!open(journal, skill)) {
            return Answer.CLOSED;
        }
        if (points(journal) == 0) {
            return Answer.POOR;
        }
        journal.skills.merge(skill, 1, Integer::sum);
        return Answer.DONE;
    }
}
