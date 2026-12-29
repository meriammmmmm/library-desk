package tn.horizon.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class LoanRulesTest {

    @Test
    void bookIsDueAfterThreeWeeks() {
        assertEquals(LocalDate.of(2027, 1, 25),
                LoanRules.dueDate(ItemType.BOOK, LocalDate.of(2027, 1, 4)));
    }

    @Test
    void dueDateCrossesTheEndOfFebruaryInALeapYear() {
        assertEquals(LocalDate.of(2028, 3, 2),
                LoanRules.dueDate(ItemType.DVD, LocalDate.of(2028, 2, 24)));
    }

    @Test
    void returnedOnTimeCostsNothing() {
        assertEquals(0, LoanRules.fineCents(ItemType.BOOK, 0));
    }

    @Test
    void fineDependsOnTheType() {
        assertEquals(200, LoanRules.fineCents(ItemType.BOOK, 10));
        assertEquals(100, LoanRules.fineCents(ItemType.MAGAZINE, 10));
        assertEquals(500, LoanRules.fineCents(ItemType.DVD, 10));
    }

    @Test
    void fineStopsAtTheMaximum() {
        assertEquals(1000, LoanRules.fineCents(ItemType.DVD, 20));
        assertEquals(1000, LoanRules.fineCents(ItemType.DVD, 21));
        assertEquals(1000, LoanRules.fineCents(ItemType.DVD, Integer.MAX_VALUE));
    }

    @Test
    void negativeDaysAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> LoanRules.fineCents(ItemType.BOOK, -1));
    }

    @Test
    void memberIsBlockedAtFiveLoans() {
        assertTrue(LoanRules.canBorrow(4, 0));
        assertFalse(LoanRules.canBorrow(5, 0));
    }

    @Test
    void memberIsBlockedAtFiveOfUnpaidFines() {
        assertTrue(LoanRules.canBorrow(0, 499));
        assertFalse(LoanRules.canBorrow(0, 500));
    }

    @Test
    void centsAreShownWithTwoDecimals() {
        assertEquals("0.05", LoanRules.formatCents(5));
        assertEquals("10.00", LoanRules.formatCents(1000));
    }

    @Test
    void typeIsReadInAnyCase() {
        assertEquals(ItemType.BOOK, ItemType.parse("Book"));
        assertThrows(IllegalArgumentException.class, () -> ItemType.parse("car"));
    }
}
