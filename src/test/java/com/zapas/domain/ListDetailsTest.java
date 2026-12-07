package com.zapas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ListDetailsTest {

    @Test
    void emptyInputGivesDefaults() {
        ListDetails d = ListDetails.normalize(null, null, "  ", null, " ");
        assertNull(d.quantity());
        assertNull(d.note());
        assertNull(d.price());
        assertNull(d.store());
        assertEquals("шт", d.unit());
    }

    @Test
    void trimsTextAndKeepsValidValues() {
        ListDetails d = ListDetails.normalize(new BigDecimal("1.5"), " кг ", " зелёные ",
                new BigDecimal("2.99"), " Lidl ");
        assertEquals(new BigDecimal("1.5"), d.quantity());
        assertEquals("кг", d.unit());
        assertEquals("зелёные", d.note());
        assertEquals(new BigDecimal("2.99"), d.price());
        assertEquals("Lidl", d.store());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> ListDetails.normalize(BigDecimal.ZERO, "шт", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> ListDetails.normalize(null, "бочка", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> ListDetails.normalize(null, "шт", "x".repeat(201), null, null));
        assertThrows(IllegalArgumentException.class, () -> ListDetails.normalize(null, "шт", null, new BigDecimal("-1"), null));
        assertThrows(IllegalArgumentException.class, () -> ListDetails.normalize(null, "шт", null, null, "x".repeat(101)));
    }
}
