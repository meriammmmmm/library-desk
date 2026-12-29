package tn.horizon.library;

import java.util.Locale;

/** What the library lends. Each type has its own loan period and daily fine. */
public enum ItemType {
    BOOK(21, 20),
    MAGAZINE(7, 10),
    DVD(7, 50);

    private final int loanDays;
    private final int centsPerDay;

    ItemType(int loanDays, int centsPerDay) {
        this.loanDays = loanDays;
        this.centsPerDay = centsPerDay;
    }

    public int loanDays() {
        return loanDays;
    }

    public int centsPerDay() {
        return centsPerDay;
    }

    /** Reads a type written in any case, for example "book". */
    public static ItemType parse(String text) {
        try {
            return valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown type: " + text);
        }
    }
}
