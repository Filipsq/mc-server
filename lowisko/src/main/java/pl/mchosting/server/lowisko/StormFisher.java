package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import pl.mchosting.server.api.Figures;

/** The fisherman at the end of the pier: he wakes the angler up and buys the first fish on the spot. */
final class StormFisher {

    static final double X = -39.7;
    static final double Z = 2.2;

    /** A little smaller than behind his counter, or he would hide half of the sea from so near. */
    private static final float SIZE = 0.88f;

    /** Where his words are over his feet for somebody who lies on the planks. */
    private static final double WORDS = 2.08;

    /** So far before him, or his hat would cover them. */
    private static final double BEFORE = 0.55;

    /** How long he is silent after his words, so that they can be read. */
    private static final int READ = 38;

    private final Plugin plugin;
    private final Player player;
    private final Location feet;
    /** Where they are for somebody who stands and looks at the sea: between him and the sun. */
    private static final float SIDE_YAW = 78;

    private static final float SIDE_PITCH = -1;
    private static final double SIDE = 3.2;

    private final Speech shout;
    private final Speech talk;

    /** The one of both that he uses now. */
    private Speech speech;

    private Figures.Figure figure;
    private Interaction box;
    private int silent;

    StormFisher(Plugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        World world = player.getWorld();
        this.feet = new Location(world, X, Harbour.DECK + 1, Z);
        feet.setDirection(new Vector(Harbour.START_X - X, 0, Harbour.START_Z - Z));
        this.shout = new Speech(plugin, player, 0.78f, 0.6f);
        this.talk = new Speech(plugin, player, 0.7f, 0.6f);
        this.speech = shout;
        Figures figures = plugin.getServer().getServicesManager().load(Figures.class);
        if (figures != null) {
            figure = figures.place(
                            "las/kupiec",
                            new Figures.Place(world.getUID(), feet.getX(), feet.getY(), feet.getZ(), feet.getYaw()),
                            Figures.Style.of(SIZE))
                    .orElse(null);
        }
    }

    /** Over his head, to somebody who lies before him. */
    void shouts(String words) {
        say(shout, feet.clone().add(feet.getDirection().multiply(BEFORE)).add(0, WORDS, 0), words);
    }

    /** Beside him, to somebody who stands at the end of the pier. */
    void says(String words) {
        Location eyes = new Location(
                feet.getWorld(), Harbour.START_X, feet.getY() + 1.62, Harbour.START_Z, SIDE_YAW, SIDE_PITCH);
        say(talk, eyes.add(eyes.getDirection().multiply(SIDE)), words);
    }

    private void say(Speech how, Location at, String words) {
        speech.hush();
        speech = how;
        speech.say(at, words);
        silent = 0;
        player.playSound(feet, Sound.ENTITY_VILLAGER_AMBIENT, SoundCategory.VOICE, 0.5f, 0.75f);
    }

    /** One tick; what he has said stays for a while. */
    void tick() {
        speech.tick();
        if (speech.said() && ++silent == READ) {
            speech.hush();
        }
    }

    /** Whether all of his words can be read. */
    boolean said() {
        return speech.said();
    }

    /** Whether he has nothing to say and what he said is gone. */
    boolean silent() {
        return speech.said() && silent >= READ;
    }

    /** From now on a click at him means something. */
    void listens() {
        if (box == null) {
            box = feet.getWorld().spawn(feet, Interaction.class, one -> {
                one.setPersistent(false);
                one.setVisibleByDefault(false);
                one.setInteractionWidth(1.6f);
                one.setInteractionHeight(2.4f);
                one.setResponsive(true);
            });
            player.showEntity(plugin, box);
        }
    }

    /** Whether the player has clicked at him, with any button. */
    boolean clicked() {
        return box != null && (box.getLastInteraction() != null || box.getLastAttack() != null);
    }

    /** No click at him means anything any more. */
    void deaf() {
        if (box != null) {
            box.remove();
            box = null;
        }
    }

    /** Whether the player looks more or less at him. */
    boolean seen() {
        Vector way = feet.toVector()
                .add(new Vector(0, 1.3, 0))
                .subtract(player.getEyeLocation().toVector());
        return way.length() < 8 && way.angle(player.getEyeLocation().getDirection()) < 0.6;
    }

    void remove() {
        speech.hush();
        if (figure != null) {
            figure.remove();
            figure = null;
        }
        deaf();
    }
}
