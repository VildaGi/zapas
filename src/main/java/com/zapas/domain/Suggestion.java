package com.zapas.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Подсказка «уточнить срок»: сколько на самом деле хватает товара, судя по интервалам между покупками.
 */
public final class Suggestion {

    private static final int MAX_INTERVALS = 3;
    private static final int MIN_INTERVALS = 2;   // то есть минимум 3 покупки
    private static final int MAX_DAYS = 3650;

    private Suggestion() {}

    /**
     * @param purchasesNewestFirst даты покупок товара, от новой к старой
     * @param currentTotal         текущий срок, дней
     * @param dismissed            значение, которое пользователь уже отклонил (или null)
     * @return предлагаемый срок в днях или null, если предлагать нечего
     */
    public static Integer compute(List<Instant> purchasesNewestFirst, int currentTotal, Integer dismissed) {
        if (purchasesNewestFirst == null || purchasesNewestFirst.size() < MIN_INTERVALS + 1) return null;

        List<Double> intervals = new ArrayList<>();
        for (int i = 0; i + 1 < purchasesNewestFirst.size() && intervals.size() < MAX_INTERVALS; i++) {
            double days = Duration.between(purchasesNewestFirst.get(i + 1), purchasesNewestFirst.get(i))
                    .toMinutes() / 1440.0;
            if (days >= 1.0) intervals.add(days);   // покупки в один день (двойной клик) не считаем
        }
        if (intervals.size() < MIN_INTERVALS) return null;

        Collections.sort(intervals);
        int n = intervals.size();
        double median = n % 2 == 1 ? intervals.get(n / 2) : (intervals.get(n / 2 - 1) + intervals.get(n / 2)) / 2;
        int suggested = (int) Math.max(1, Math.min(MAX_DAYS, Math.round(median)));

        if (Math.abs(suggested - currentTotal) < Math.max(2, Math.round(currentTotal * 0.1))) return null;
        if (dismissed != null && dismissed == suggested) return null;
        return suggested;
    }
}
