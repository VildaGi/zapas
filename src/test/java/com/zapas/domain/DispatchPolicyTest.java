package com.zapas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.zapas.domain.DispatchPolicy.Decision;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class DispatchPolicyTest {

    private static UserSettings settings(boolean enabled, int limit) {
        return new UserSettings(enabled, limit, LocalTime.of(22, 0), LocalTime.of(8, 0), "Europe/Riga", null);
    }

    private static ZonedDateTime at(String time) {
        return ZonedDateTime.of(2026, 12, 6, Integer.parseInt(time.substring(0, 2)),
                Integer.parseInt(time.substring(3)), 0, 0, ZoneId.of("Europe/Riga"));
    }

    @Test
    void disabledOrNoSubscriptionsDropsWithoutTouchingDb() {
        AtomicBoolean queried = new AtomicBoolean();
        assertEquals(Decision.DROP, DispatchPolicy.decide(settings(false, 5), true, at("12:00"), () -> { queried.set(true); return 0; }));
        assertEquals(Decision.DROP, DispatchPolicy.decide(settings(true, 5), false, at("12:00"), () -> { queried.set(true); return 0; }));
        assertFalse(queried.get());
    }

    @Test
    void quietHoursWait() {
        assertEquals(Decision.WAIT, DispatchPolicy.decide(settings(true, 5), true, at("23:15"), () -> 0));
        assertEquals(Decision.WAIT, DispatchPolicy.decide(settings(true, 5), true, at("03:00"), () -> 0));
    }

    @Test
    void dailyLimitWaits() {
        assertEquals(Decision.SEND, DispatchPolicy.decide(settings(true, 2), true, at("12:00"), () -> 1));
        assertEquals(Decision.WAIT, DispatchPolicy.decide(settings(true, 2), true, at("12:00"), () -> 2));
        assertEquals(Decision.WAIT, DispatchPolicy.decide(settings(true, 2), true, at("12:00"), () -> 7));
    }

    @Test
    void sendsOutsideQuietHoursUnderLimit() {
        assertEquals(Decision.SEND, DispatchPolicy.decide(settings(true, 5), true, at("09:00"), () -> 0));
    }
}
