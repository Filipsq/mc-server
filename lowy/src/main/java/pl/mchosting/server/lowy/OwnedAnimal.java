package pl.mchosting.server.lowy;

/**
 * An animal a player owns. {@code id} is only valid while the player is online. {@code section}
 * is the part of a divided pen the owner chose for it (1 to {@link Plot#SECTIONS}), or 0 for any.
 */
record OwnedAnimal(long id, Specimen specimen, boolean placed, int section) {

    OwnedAnimal(long id, Specimen specimen, boolean placed) {
        this(id, specimen, placed, 0);
    }

    OwnedAnimal withPlaced(boolean value) {
        return new OwnedAnimal(id, specimen, value, section);
    }

    OwnedAnimal withSection(int value) {
        return new OwnedAnimal(id, specimen, placed, value);
    }
}
