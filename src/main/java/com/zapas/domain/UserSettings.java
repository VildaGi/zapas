package com.zapas.domain;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

public record UserSettings(boolean notifEnabled, int dailyLimit, LocalTime quietStart, LocalTime quietEnd,
                           String timezone, UUID activeHouseholdId) {

    public ZoneId zone() {
        try {
            return ZoneId.of(timezone);
        } catch (RuntimeException e) {
            return ZoneId.of("UTC");
        }
    }
}
