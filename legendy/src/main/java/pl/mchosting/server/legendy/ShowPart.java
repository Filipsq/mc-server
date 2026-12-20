package pl.mchosting.server.legendy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * One item display of a Colosseum showpiece (Aurelion, the guardians): its model {@code mchosting:legendy/<model>},
 * where its pivot is (blocks from the lobby centre) and how it is turned and scaled around the pivot. The model looks
 * at -z after the turn, the way item displays show our models.
 */
record ShowPart(String model, Vector3d position, Quaternionf rotation, float scale) {}
