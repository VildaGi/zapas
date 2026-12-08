package com.zapas.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class QuietHoursTest {

    private static LocalTime t(String s) {
        return LocalTime.parse(s);
    }

    @Test
    void overnightWindow() {
        LocalTime start = t("22:00"), end = t("08:00");
        assertTrue(QuietHours.contains(t("23:30"), start, end));
        assertTrue(QuietHours.contains(t("00:00"), start, end));
        assertTrue(QuietHours.contains(t("07:59"), start, end));
        assertFalse(QuietHours.contains(t("08:00"), start, end));   // конец не включён
        assertFalse(QuietHours.contains(t("12:00"), start, end));
        assertTrue(QuietHours.contains(t("22:00"), start, end));    // начало включено
    }

    @Test
    void sameDayWindow() {
        assertTrue(QuietHours.contains(t("13:00"), t("12:00"), t("14:00")));
        assertFalse(QuietHours.contains(t("14:00"), t("12:00"), t("14:00")));
        assertFalse(QuietHours.contains(t("11:59"), t("12:00"), t("14:00")));
    }

    @Test
    void equalBoundsMeanNoQuietHours() {
        assertFalse(QuietHours.contains(t("03:00"), t("00:00"), t("00:00")));
    }
}
