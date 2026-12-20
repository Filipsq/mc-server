package pl.mchosting.server.legendy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.joml.Matrix4f;

/**
 * Not a test: prints showpiece poses as JSON for resourcepack/showpieces_preview.py, so the preview pictures show
 * exactly what the plugin computes. Run with the test classpath: {@code ShowpieceDump <out.json> dragon|guardians}.
 */
final class ShowpieceDump {
    private ShowpieceDump() {}

    static String matrix(double x, double y, double z, org.joml.Quaternionf rotation, float scale) {
        Matrix4f m = new Matrix4f()
                .translate((float) x, (float) y, (float) z)
                .rotate(rotation)
                .scale(scale);
        StringBuilder out = new StringBuilder("[");
        for (int row = 0; row < 4; row++)
            for (int col = 0; col < 4; col++) {
                if (row + col > 0) out.append(',');
                out.append(m.get(col, row));
            }
        return out.append(']').toString();
    }

    static String dragonFrame(AurelionFlight flight, double t) {
        StringBuilder out = new StringBuilder("[");
        List<AurelionFlight.Placement> pose = flight.pose(t);
        for (int i = 0; i < pose.size(); i++) {
            var p = pose.get(i);
            if (i > 0) out.append(",\n");
            out.append("{\"model\":\"mchosting:item/legendy/aurelion/")
                    .append(p.model())
                    .append("\",\"matrix\":")
                    .append(matrix(p.position().x, p.position().y, p.position().z, p.rotation(), p.scale()))
                    .append('}');
        }
        return out.append(']').toString();
    }

    public static void main(String[] args) throws IOException {
        Skyline sky = Skyline.lobby();
        StringBuilder out = new StringBuilder("{");
        if (args[1].equals("dragon")) {
            AurelionFlight flight = new AurelionFlight(sky);
            out.append("\"length\":").append(flight.length());
            out.append(",\"body\":").append(flight.bodyLength());
            out.append(",\"path\":[");
            for (int i = 0; i < 600; i++) {
                var p = flight.point(flight.length() * i / 600);
                if (i > 0) out.append(',');
                out.append('[')
                        .append(p.x)
                        .append(',')
                        .append(p.y)
                        .append(',')
                        .append(p.z)
                        .append(']');
            }
            out.append("],\"frames\":{");
            for (int i = 2; i < args.length; i++) {
                double t = Double.parseDouble(args[i]);
                if (i > 2) out.append(",\n");
                out.append('"').append(args[i]).append("\":").append(dragonFrame(flight, t));
            }
            out.append('}');
        } else {
            out.append("\"frames\":{");
            for (int i = 2; i < args.length; i++) {
                double t = Double.parseDouble(args[i]);
                if (i > 2) out.append(",\n");
                out.append('"').append(args[i]).append("\":").append("[]");
            }
            out.append('}');
        }
        out.append(",\"wall\":[")
                .append(sky.wallRadius())
                .append(',')
                .append(sky.wallHeight())
                .append("]");
        out.append(",\"bastions\":[");
        for (int i = 0; i < sky.bastions().size(); i++) {
            var b = sky.bastions().get(i);
            if (i > 0) out.append(',');
            out.append('[')
                    .append(b.x())
                    .append(',')
                    .append(b.y())
                    .append(',')
                    .append(b.z())
                    .append(']');
        }
        out.append("]}");
        Files.writeString(Path.of(args[0]), out);
    }
}
