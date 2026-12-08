package com.zapas.domain;

import java.time.LocalTime;

public final class QuietHours {

    private QuietHours() {}

    /** Попадает ли время в тихие часы [start, end). Окно может переходить через полночь; start == end — тихих часов нет. */
    public static boolean contains(LocalTime now, LocalTime start, LocalTime end) {
        if (start.equals(end)) return false;
        if (start.isBefore(end)) return !now.isBefore(start) && now.isBefore(end);
        return !now.isBefore(start) || now.isBefore(end);
    }
}
