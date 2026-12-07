package com.zapas.domain;

import java.math.BigDecimal;
import java.util.Set;

/** Количество, единица, заметка, цена и магазин позиции списка (всё необязательно, кроме единицы по умолчанию). */
public record ListDetails(BigDecimal quantity, String unit, String note, BigDecimal price, String store) {

    public static final String DEFAULT_UNIT = "шт";
    public static final Set<String> UNITS = Set.of("шт", "уп.", "кг", "г", "л", "мл");
    public static final ListDetails EMPTY = new ListDetails(null, DEFAULT_UNIT, null, null, null);

    /** Приводит ввод пользователя к виду, который можно сохранить; бросает IllegalArgumentException при ошибке. */
    public static ListDetails normalize(BigDecimal quantity, String unit, String note,
                                        BigDecimal price, String store) {
        if (quantity != null && quantity.signum() <= 0) {
            throw new IllegalArgumentException("Количество должно быть больше нуля");
        }
        if (price != null && price.signum() < 0) {
            throw new IllegalArgumentException("Цена не может быть отрицательной");
        }
        String u = unit == null || unit.isBlank() ? DEFAULT_UNIT : unit.trim();
        if (!UNITS.contains(u)) {
            throw new IllegalArgumentException("Недопустимая единица измерения: " + u);
        }
        String n = blankToNull(note);
        if (n != null && n.length() > 200) {
            throw new IllegalArgumentException("Заметка слишком длинная (не более 200 символов)");
        }
        String s = blankToNull(store);
        if (s != null && s.length() > 100) {
            throw new IllegalArgumentException("Название магазина слишком длинное (не более 100 символов)");
        }
        return new ListDetails(quantity, u, n, price, s);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
