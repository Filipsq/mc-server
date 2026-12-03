package pl.mchosting.server.lowy;

/** An animal a player owns. {@code id} is only valid while the player is online. */
record OwnedAnimal(long id, Specimen specimen, boolean placed) {

    OwnedAnimal withPlaced(boolean value) {
        return new OwnedAnimal(id, specimen, value);
    }
}
