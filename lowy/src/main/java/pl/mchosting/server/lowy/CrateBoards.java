package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/**
 * Shows the {@link CrateBoard} of a crate on the square to every hunter who looks at it: for them alone the crate opens,
 * and its rewards stand over it. A click opens the window of the crates, from as far as the board is there. Main thread
 * only.
 */
final class CrateBoards {

    /** From here a hunter sees the board, in blocks from the middle of the crate. */
    private static final double NEAR = 10;
    /** Who stands beside or behind the crate does not. */
    private static final float BEFORE = 1.5f;
    /** And who stands more aside than this for every block before it: the posts of its bay would hide the board. */
    private static final float ASIDE = 1.35f;

    private static final int CHECK_TICKS = 2;
    /** So many checks in a row the hunter looks at the crate before it opens, and away from it before it closes. */
    private static final int SURE = 2;

    private static final int GONE = 4;
    /** Ticks. */
    private static final float OPENS = 11;

    private static final float CLOSES = 5;
    /** The board covers this part of the view around its middle, in degrees. */
    private static final double BOARD_ASIDE = 29;

    private static final double BOARD_UP = 19;
    /** The crate itself: half as wide and as deep, and as high. */
    private static final Vector CHEST =
            new Vector(CrateDraw.CHEST * .47, CrateDraw.CHEST * .9 + .4, CrateDraw.CHEST * .42);

    /** While the hunter walks, things glide a little longer than until the next picture, so that they never stop. */
    private static final int WALK_GLIDE = CHECK_TICKS + 1;

    private static final float STILL = .01f;

    private final Plugin plugin;
    private final HuntGame game;
    private final McoinShop shop;
    private final Map<UUID, Look> looks = new HashMap<>();
    private int tick;

    CrateBoards(Plugin plugin, HuntGame game, McoinShop shop) {
        this.plugin = plugin;
        this.game = game;
        this.shop = shop;
    }

    /** The crate whose board a hunter sees now. */
    Optional<CrateStands.Stand> seen(Player player) {
        Look look = looks.get(player.getUniqueId());
        return look == null || !look.shown() || look.leaves ? Optional.empty() : Optional.of(look.stand);
    }

    /** Takes the board away at once. */
    void close(Player player) {
        Look look = looks.remove(player.getUniqueId());
        if (look != null) {
            look.gone();
        }
    }

    void closeAll() {
        looks.values().forEach(Look::gone);
        looks.clear();
    }

    /** Every tick. */
    void tick() {
        if (!CrateShow.available(plugin.getServer())) {
            return;
        }
        boolean check = ++tick % CHECK_TICKS == 0;
        if (check) {
            for (Player player : game.hunters()) {
                looks.computeIfAbsent(player.getUniqueId(), id -> new Look(player));
            }
        }
        looks.values().removeIf(look -> !look.step(check));
    }

    /** Whether the eyes of the hunter are free for a board. */
    private boolean free(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isInvisible()
                && !game.isAiming(player)
                && !game.isTraining(player)
                && !game.watching(player);
    }

    /** What one hunter looks at. */
    private final class Look {

        private final Player player;
        private CrateStands.Stand stand;
        private CrateStands stands;
        /** Checks in a row that saw something new. */
        private int seen;

        private CrateDisplays stage;
        private CrateDraw draw;
        private CrateBoard board;
        private float open;
        private boolean leaves;
        /** How high the crate was when it began to open. */
        private float lifted;

        private Vector3f eye = new Vector3f();

        Look(Player player) {
            this.player = player;
        }

        boolean shown() {
            return stage != null;
        }

        /** False once there is nothing to do for this hunter any more. */
        boolean step(boolean check) {
            if (!player.isOnline() || !game.playing(player) || shown() && !stand.valid()) {
                gone();
                return false;
            }
            if (check) {
                check();
            }
            if (!shown()) {
                return seen > 0;
            }
            if (leaves) {
                open -= 1 / CLOSES;
                if (open <= 0) {
                    gone();
                    return false;
                }
                paint(2);
            } else if (open < 1) {
                open = Math.min(1, open + 1 / OPENS);
                paint(2);
            } else if (check) {
                Vector3f before = eye;
                if (!before.equals(eye(), STILL) || renewed()) {
                    paint(WALK_GLIDE);
                } else {
                    stage.reveal();
                }
            }
            return true;
        }

        private void check() {
            Optional<CrateStands> near = free(player) ? game.crateStands(player) : Optional.empty();
            if (shown()) {
                boolean still = near.isPresent() && looksAt(stand, true);
                seen = still ? 0 : seen + 1;
                leaves = leaves || seen >= GONE || near.isEmpty();
                return;
            }
            Optional<CrateStands.Stand> found =
                    near.flatMap(all -> all.near(player.getEyeLocation(), NEAR)).filter(at -> looksAt(at, false));
            if (found.isEmpty()) {
                seen = 0;
                return;
            }
            seen = found.get().equals(stand) ? seen + 1 : 1;
            stand = found.get();
            stands = near.get();
            if (seen >= SURE) {
                begin();
            }
        }

        /** Whether the hunter looks at the crate, or with {@code board} at the board over it. */
        private boolean looksAt(CrateStands.Stand at, boolean board) {
            Location eyes = player.getEyeLocation();
            Vector3f from = CrateDisplays.local(at.ground(), eyes);
            float margin = board ? 1 : 0;
            if (from.z < BEFORE || Math.abs(from.x) > ASIDE * from.z + margin || from.length() > NEAR + margin) {
                return false;
            }
            Vector3f ahead = eyes.getDirection().toVector3f().rotateY((float)
                    Math.toRadians(at.ground().getYaw()));
            if (board) {
                double aside = Math.toDegrees(Math.atan2(-from.x, from.z) - Math.atan2(ahead.x, -ahead.z));
                double up = Math.toDegrees(Math.asin(Math.clamp(ahead.y, -1, 1))) - CrateBoard.UP;
                if (Math.abs(Math.IEEEremainder(aside, 360)) < BOARD_ASIDE && Math.abs(up) < BOARD_UP) {
                    return true;
                }
            }
            if (!hits(from, ahead)) {
                return false;
            }
            return board || inSight(eyes, at);
        }

        private boolean inSight(Location eyes, CrateStands.Stand at) {
            Vector way = at.ground()
                    .toVector()
                    .add(new Vector(0, CHEST.getY() / 2, 0))
                    .subtract(eyes.toVector());
            double far = way.length() - CrateDraw.CHEST / 2;
            RayTraceResult wall =
                    far <= 0 ? null : eyes.getWorld().rayTraceBlocks(eyes, way, far, FluidCollisionMode.NEVER, true);
            return wall == null;
        }

        private void begin() {
            seen = 0;
            open = 0;
            leaves = false;
            lifted = stands.lift();
            stage = new CrateDisplays(plugin, player, stand.ground());
            draw = new CrateDraw(stage, stand.crate());
            board = null;
            eye();
            renewed();
            paint(0);
            parts(false);
            stage.sound("tablica", .5f, 1);
        }

        private Vector3f eye() {
            eye = CrateDisplays.local(stand.ground(), player.getEyeLocation());
            return eye;
        }

        /** Whether the words on the board had to change, like after a key was found. */
        private boolean renewed() {
            Optional<CrateBoard> now = game.hunter(player).flatMap(hunter -> shop.board(hunter, stand.crate()));
            if (now.isEmpty() || now.get().equals(board)) {
                return false;
            }
            board = now.get();
            return true;
        }

        private void paint(int glide) {
            if (board == null) {
                leaves = true;
                return;
            }
            eye();
            stage.begin(glide);
            board.draw(draw, eye, open, leaves ? stands.goal() * (1 - open) : lifted * (1 - open));
            stage.end();
        }

        /** The crate that everybody sees goes away for this hunter while they have their own, and comes back. */
        private void parts(boolean visible) {
            for (Entity part : stand.parts()) {
                if (!part.isValid() || !player.isOnline()) {
                    continue;
                }
                if (visible) {
                    player.showEntity(plugin, part);
                } else {
                    player.hideEntity(plugin, part);
                }
            }
        }

        private void gone() {
            if (!shown()) {
                return;
            }
            stage.clear();
            stage = null;
            if (plugin.isEnabled()) {
                parts(true);
            }
        }
    }

    /** Whether a look from {@code from} goes through the crate, both as {@link CratePose} counts places. */
    static boolean hits(Vector3f from, Vector3f ahead) {
        float[] start = {from.x, from.y, from.z};
        float[] way = {ahead.x, ahead.y, ahead.z};
        double[] low = {-CHEST.getX(), -.2, -CHEST.getZ()};
        double[] high = {CHEST.getX(), CHEST.getY(), CHEST.getZ()};
        double enters = 0;
        double exits = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(way[i]) < 1e-6) {
                if (start[i] < low[i] || start[i] > high[i]) {
                    return false;
                }
                continue;
            }
            double a = (low[i] - start[i]) / way[i];
            double b = (high[i] - start[i]) / way[i];
            enters = Math.max(enters, Math.min(a, b));
            exits = Math.min(exits, Math.max(a, b));
        }
        return enters <= exits;
    }
}
