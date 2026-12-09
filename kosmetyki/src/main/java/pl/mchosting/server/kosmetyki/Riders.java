package pl.mchosting.server.kosmetyki;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Server;
import org.bukkit.entity.Player;

/**
 * Seats cosmetics on a player in the players' games only: the server sends "these entities ride
 * this player" to each viewer, but on the server nothing rides anyone. The game then moves the
 * cosmetic together with the player, so it never falls behind, and other plugins can still
 * teleport the player (a real passenger would stop teleports to another world).
 *
 * <p>Paper has no API for this, so the packet is made with reflection on the server's own
 * classes. If that ever fails (a Minecraft update renamed something), {@link #works()} turns false
 * and the cosmetics go back to following the player.
 */
final class Riders {

    private final Logger logger;
    private final Object codec;
    private final Method decode;
    private final Constructor<?> bufferWrapper;
    private final Method newBuffer;
    private final Method writeVarInt;
    private final Method writeVarIntArray;
    private final Class<?> packetType;
    private Method getHandle;
    private Field connection;
    private Method send;
    private boolean works = true;

    private Riders(Logger logger, ClassLoader loader) throws ReflectiveOperationException {
        this.logger = logger;
        Class<?> packet =
                Class.forName("net.minecraft.network.protocol.game.ClientboundSetPassengersPacket", true, loader);
        codec = packet.getField("STREAM_CODEC").get(null);
        decode = Class.forName("net.minecraft.network.codec.StreamDecoder", true, loader)
                .getMethod("decode", Object.class);
        Class<?> friendly = Class.forName("net.minecraft.network.FriendlyByteBuf", true, loader);
        Class<?> byteBuf = Class.forName("io.netty.buffer.ByteBuf", true, loader);
        bufferWrapper = friendly.getConstructor(byteBuf);
        newBuffer = Class.forName("io.netty.buffer.Unpooled", true, loader).getMethod("buffer");
        writeVarInt = friendly.getMethod("writeVarInt", int.class);
        writeVarIntArray = friendly.getMethod("writeVarIntArray", int[].class);
        packetType = Class.forName("net.minecraft.network.protocol.Packet", true, loader);
        packet(0, new int[0]);
    }

    /** Null (with a warning) if this server's classes do not look as expected. */
    static Riders create(Server server, Logger logger) {
        try {
            return new Riders(logger, server.getClass().getClassLoader());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            logger.log(Level.WARNING, "Kosmetyki nie mogą jechać na graczu, będą za nim lecieć", e);
            return null;
        }
    }

    boolean works() {
        return works;
    }

    /** Tells {@code viewer}'s game that {@code riders} (entity ids) ride the entity {@code vehicle}. */
    void show(Player viewer, int vehicle, int[] riders) {
        if (!works) {
            return;
        }
        try {
            Object handle = handle(viewer);
            Object conn = connectionOf(handle);
            if (conn == null) {
                return;
            }
            sendMethod(conn).invoke(conn, packet(vehicle, riders));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            works = false;
            logger.log(Level.WARNING, "Kosmetyki nie mogą jechać na graczu, będą za nim lecieć", e);
        }
    }

    private Object packet(int vehicle, int[] riders) throws ReflectiveOperationException {
        Object buffer = bufferWrapper.newInstance(newBuffer.invoke(null));
        writeVarInt.invoke(buffer, vehicle);
        writeVarIntArray.invoke(buffer, (Object) riders);
        return decode.invoke(codec, buffer);
    }

    private Object handle(Player player) throws ReflectiveOperationException {
        if (getHandle == null) {
            getHandle = player.getClass().getMethod("getHandle");
        }
        return getHandle.invoke(player);
    }

    private Object connectionOf(Object handle) throws ReflectiveOperationException {
        if (connection == null) {
            connection = handle.getClass().getField("connection");
        }
        return connection.get(handle);
    }

    private Method sendMethod(Object conn) throws ReflectiveOperationException {
        if (send == null) {
            send = conn.getClass().getMethod("send", packetType);
        }
        return send;
    }
}
