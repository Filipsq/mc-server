package pl.mchosting.server.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * A data file of the game itself (NBT): the save of a player or what plugins keep on a world. Reads
 * the whole file and writes it back byte for byte, except for what was changed in {@link #root}. The
 * full reset needs it because Paper's API only reaches players who are online.
 */
final class NbtFile {

    static final byte BYTE = 1;
    static final byte SHORT = 2;
    static final byte INT = 3;
    static final byte LONG = 4;
    static final byte FLOAT = 5;
    static final byte DOUBLE = 6;
    static final byte BYTES = 7;
    static final byte TEXT = 8;
    static final byte LIST = 9;
    static final byte COMPOUND = 10;
    static final byte INTS = 11;
    static final byte LONGS = 12;

    /** The game's own limit is 512 levels. */
    private static final int DEEPEST = 512;

    /** One value; {@code value} is the matching Java type, numbers other than texts as raw bits. */
    record Tag(byte type, Object value) {

        static Tag text(String text) {
            return new Tag(TEXT, text);
        }

        @SuppressWarnings("unchecked")
        Map<String, Tag> compound() {
            if (type != COMPOUND) {
                throw new IllegalStateException("not a compound but type " + type);
            }
            return (Map<String, Tag>) value;
        }
    }

    private record Elements(byte type, List<Tag> values) {}

    private final boolean packed;
    private final String name;
    private final Tag root;

    private NbtFile(boolean packed, String name, Tag root) {
        this.packed = packed;
        this.name = name;
        this.root = root;
    }

    /** The values of the file; changes in the map are written by {@link #write}. */
    Map<String, Tag> root() {
        return root.compound();
    }

    /** @throws IOException when it is not a whole, valid file */
    static NbtFile read(byte[] file) throws IOException {
        boolean packed = file.length > 2 && (file[0] & 0xFF) == 0x1F && (file[1] & 0xFF) == 0x8B;
        byte[] plain = file;
        if (packed) {
            try (GZIPInputStream unpacked = new GZIPInputStream(new ByteArrayInputStream(file))) {
                plain = unpacked.readAllBytes();
            }
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(plain));
        byte type = in.readByte();
        if (type != COMPOUND) {
            throw new IOException("not an NBT compound but type " + type);
        }
        String name = in.readUTF();
        Tag root = value(in, type, 0);
        if (in.available() > 0) {
            throw new IOException(in.available() + " bytes after the end of the data");
        }
        NbtFile read = new NbtFile(packed, name, root);
        if (!Arrays.equals(read.plain(), plain)) {
            throw new IOException("would not be written back the way it was");
        }
        return read;
    }

    /** The whole file, packed the way it was. */
    byte[] write() throws IOException {
        if (!packed) {
            return plain();
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(bytes)) {
            out.write(plain());
        }
        return bytes.toByteArray();
    }

    private byte[] plain() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(root.type());
            out.writeUTF(name);
            value(out, root);
        }
        return bytes.toByteArray();
    }

    private static Tag value(DataInputStream in, byte type, int depth) throws IOException {
        if (depth > DEEPEST) {
            throw new IOException("too many levels");
        }
        return new Tag(
                type,
                switch (type) {
                    case BYTE -> in.readByte();
                    case SHORT -> in.readShort();
                    case INT, FLOAT -> in.readInt();
                    case LONG, DOUBLE -> in.readLong();
                    case BYTES -> in.readNBytes(length(in, 1));
                    case TEXT -> in.readUTF();
                    case INTS -> in.readNBytes(4 * length(in, 4));
                    case LONGS -> in.readNBytes(8 * length(in, 8));
                    case LIST -> {
                        byte elements = in.readByte();
                        int count = length(in, elements == 0 ? 0 : 1);
                        List<Tag> values = new ArrayList<>();
                        for (int i = 0; i < count && elements != 0; i++) {
                            values.add(value(in, elements, depth + 1));
                        }
                        if (elements == 0 && count > 0) {
                            throw new IOException("a list of nothing");
                        }
                        yield new Elements(elements, values);
                    }
                    case COMPOUND -> {
                        Map<String, Tag> values = new LinkedHashMap<>();
                        for (byte next = in.readByte(); next != 0; next = in.readByte()) {
                            String key = in.readUTF();
                            if (values.put(key, value(in, next, depth + 1)) != null) {
                                throw new IOException("two values of " + key);
                            }
                        }
                        yield values;
                    }
                    default -> throw new IOException("unknown type " + type);
                });
    }

    /** How many elements follow, checked against what is left, so a damaged file cannot ask for gigabytes. */
    private static int length(DataInputStream in, int size) throws IOException {
        int count = in.readInt();
        if (count < 0 || (long) count * size > in.available()) {
            throw new IOException("a length of " + count + " with " + in.available() + " bytes left");
        }
        return count;
    }

    private static void value(DataOutputStream out, Tag tag) throws IOException {
        switch (tag.type()) {
            case BYTE -> out.writeByte((Byte) tag.value());
            case SHORT -> out.writeShort((Short) tag.value());
            case INT, FLOAT -> out.writeInt((Integer) tag.value());
            case LONG, DOUBLE -> out.writeLong((Long) tag.value());
            case BYTES -> array(out, tag, 1);
            case TEXT -> out.writeUTF((String) tag.value());
            case INTS -> array(out, tag, 4);
            case LONGS -> array(out, tag, 8);
            case LIST -> {
                Elements list = (Elements) tag.value();
                out.writeByte(list.type());
                out.writeInt(list.values().size());
                for (Tag element : list.values()) {
                    value(out, element);
                }
            }
            case COMPOUND -> {
                for (Map.Entry<String, Tag> entry : tag.compound().entrySet()) {
                    out.writeByte(entry.getValue().type());
                    out.writeUTF(entry.getKey());
                    value(out, entry.getValue());
                }
                out.writeByte(0);
            }
            default -> throw new IOException("unknown type " + tag.type());
        }
    }

    private static void array(DataOutputStream out, Tag tag, int size) throws IOException {
        byte[] raw = (byte[]) tag.value();
        out.writeInt(raw.length / size);
        out.write(raw);
    }
}
