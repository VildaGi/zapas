package com.zapas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

class SuggestionTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    /** Покупки с заданными интервалами в днях, от новой к старой. */
    private static List<Instant> bought(int... gapsNewestFirst) {
        java.util.ArrayList<Instant> l = new java.util.ArrayList<>();
        Instant t = NOW;
        l.add(t);
        for (int g : gapsNewestFirst) {
            t = t.minus(g, ChronoUnit.DAYS);
            l.add(t);
        }
        return l;
    }

    @Test
    void needsAtLeastThreePurchases() {
        assertNull(Suggestion.compute(null, 30, null));
        assertNull(Suggestion.compute(bought(), 30, null));
        assertNull(Suggestion.compute(bought(14), 30, null));
    }

    @Test
    void suggestsMedianOfIntervals() {
        assertEquals(Integer.valueOf(14), Suggestion.compute(bought(14, 13, 15), 30, null));
        assertEquals(Integer.valueOf(14), Suggestion.compute(bought(14, 14), 30, null));
    }

    @Test
    void usesOnlyThreeMostRecentIntervals() {
        // старые интервалы по 60 дней не должны влиять
        assertEquals(Integer.valueOf(10), Suggestion.compute(bought(10, 10, 10, 60, 60), 30, null));
    }

    @Test
    void noSuggestionWhenCloseToCurrentTotal() {
        assertNull(Suggestion.compute(bought(29, 31), 30, null));
        assertNull(Suggestion.compute(bought(14, 14), 15, null));   // разница в 1 день
    }

    @Test
    void ignoresSameDayPurchases() {
        List<Instant> dup = List.of(NOW, NOW.minus(1, ChronoUnit.HOURS), NOW.minus(14, ChronoUnit.DAYS));
        assertNull(Suggestion.compute(dup, 30, null));   // после отбрасывания остался один интервал
    }

    @Test
    void dismissedValueIsNotSuggestedAgain() {
        assertNull(Suggestion.compute(bought(14, 14), 30, 14));
        assertEquals(Integer.valueOf(14), Suggestion.compute(bought(14, 14), 30, 10));
    }

    @Test
    void neverSuggestsLessThanOneDay() {
        List<Instant> fast = List.of(NOW, NOW.minus(25, ChronoUnit.HOURS), NOW.minus(50, ChronoUnit.HOURS));
        assertEquals(Integer.valueOf(1), Suggestion.compute(fast, 30, null));
    }
}
