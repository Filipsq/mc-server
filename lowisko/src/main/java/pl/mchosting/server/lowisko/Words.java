package pl.mchosting.server.lowisko;

/** Polish words that change with a number: 1 muszelka, 3 muszelki, 12 muszelek. */
final class Words {

    private Words() {}

    static String shells(long count) {
        return Market.number(count) + " " + form(count, "muszelka", "muszelki", "muszelek");
    }

    static String fish(long count) {
        return Market.number(count) + " " + form(count, "ryba", "ryby", "ryb");
    }

    /** What is missing takes another form: 1 muszelki, 2 muszelek, 12 muszelek. */
    static String lacking(long count) {
        return Market.number(count) + (count == 1 ? " muszelki" : " muszelek");
    }

    static String form(long count, String one, String few, String many) {
        long last = count % 10;
        boolean teen = count % 100 >= 12 && count % 100 <= 14;
        return count == 1 ? one : last >= 2 && last <= 4 && !teen ? few : many;
    }
}
