package pl.mchosting.server.legendy;

/**
 * Adds a share to whole numbers and keeps what rounding cuts off for the next one: five percent of a blow of ten is one
 * point with every second blow, not nothing. Pure.
 */
final class Carry {
    private double left;

    int add(int value, double share) {
        left += value * share;
        int whole = (int) left;
        left -= whole;
        return value + whole;
    }
}
