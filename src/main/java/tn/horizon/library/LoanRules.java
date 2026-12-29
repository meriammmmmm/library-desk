package tn.horizon.library;

import java.time.LocalDate;

/** The rules of the library. No HTTP here, so the rules are easy to unit test. */
public final class LoanRules {
    /** Fines are counted in cents, to avoid rounding errors. */
    static final int MAX_FINE_CENTS = 1000;
    static final int MAX_LOANS = 5;
    static final int BLOCKING_FINE_CENTS = 500;

    private LoanRules() {
    }

    public static LocalDate dueDate(ItemType type, LocalDate borrowedOn) {
        return borrowedOn.plusDays(type.loanDays());
    }

    /** The fine grows every day, but never goes above MAX_FINE_CENTS. */
    public static int fineCents(ItemType type, int daysLate) {
        if (daysLate < 0) {
            throw new IllegalArgumentException("days must be 0 or more");
        }
        long fine = (long) daysLate * type.centsPerDay();
        return (int) Math.min(fine, MAX_FINE_CENTS);
    }

    /** A member can borrow with fewer than 5 loans and less than 5.00 of unpaid fines. */
    public static boolean canBorrow(int currentLoans, int unpaidCents) {
        if (currentLoans < 0 || unpaidCents < 0) {
            throw new IllegalArgumentException("loans and unpaid must be 0 or more");
        }
        return currentLoans < MAX_LOANS && unpaidCents < BLOCKING_FINE_CENTS;
    }

    /** 250 becomes "2.50". */
    public static String formatCents(int cents) {
        return "%d.%02d".formatted(cents / 100, cents % 100);
    }
}
