package pl.mchosting.server.kosmetyki;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A display as a player's game draws it. The server sends the start of a move every time it is set, but a pose only when it
 * is another one than before. A game that hears of both glides from what it drew last to the new pose; one that hears of the
 * start alone plays the move it knows from the beginning.
 */
final class DrawnDisplay implements InvocationHandler {

    /** What the server has. */
    private Transformation pose =
            new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1), new Quaternionf());

    private int duration;
    private boolean started;
    private boolean moved;

    /** What the game has: the move it draws, how long it takes, how long it goes on and how far it was in the last frame. */
    private Transformation from = pose;

    private Transformation to = pose;
    private int takes;
    private long since;
    private float progress = 1;

    /** Times it was sent somewhere. */
    private int sent;

    Display display() {
        return (Display) Proxy.newProxyInstance(Display.class.getClassLoader(), new Class<?>[] {Display.class}, this);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
        switch (method.getName()) {
            case "getTransformation" -> {
                return copy(pose);
            }
            case "setTransformation" -> {
                Transformation next = copy((Transformation) args[0]);
                moved |= !next.equals(pose);
                pose = next;
            }
            case "setInterpolationDelay" -> started = true;
            case "setInterpolationDuration" -> duration = (int) args[0];
            default -> throw new UnsupportedOperationException(method.getName());
        }
        return null;
    }

    /** One tick of the game, after it was told what the server changed. */
    void tick() {
        since++;
        if (started) {
            since = 0;
            sent++;
        }
        takes = duration;
        if (moved) {
            from = drawn();
            to = pose;
        }
        started = false;
        moved = false;
    }

    /** Draws a frame, this far into the tick. */
    Transformation frame(float partial) {
        progress = takes == 0 ? 1 : Math.clamp((since + partial) / takes, 0f, 1f);
        return drawn();
    }

    private Transformation drawn() {
        return progress >= 1
                ? to
                : new Transformation(
                        new Vector3f(from.getTranslation()).lerp(to.getTranslation(), progress),
                        new Quaternionf(from.getLeftRotation()).slerp(to.getLeftRotation(), progress),
                        new Vector3f(from.getScale()).lerp(to.getScale(), progress),
                        new Quaternionf(from.getRightRotation()).slerp(to.getRightRotation(), progress));
    }

    int sent() {
        return sent;
    }

    private static Transformation copy(Transformation one) {
        return new Transformation(
                new Vector3f(one.getTranslation()),
                new Quaternionf(one.getLeftRotation()),
                new Vector3f(one.getScale()),
                new Quaternionf(one.getRightRotation()));
    }
}
