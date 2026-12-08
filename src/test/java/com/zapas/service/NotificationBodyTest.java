package com.zapas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationBodyTest {

    @Test
    void listsUpToThreeNames() {
        assertEquals("Пора пополнить: Молоко", NotificationService.body(List.of("Молоко")));
        assertEquals("Пора пополнить: Молоко, Хлеб, Яйца", NotificationService.body(List.of("Молоко", "Хлеб", "Яйца")));
    }

    @Test
    void summarisesTheRest() {
        assertEquals("Пора пополнить: Молоко, Хлеб, Яйца и ещё 2",
                NotificationService.body(List.of("Молоко", "Хлеб", "Яйца", "Сыр", "Кофе")));
    }
}
