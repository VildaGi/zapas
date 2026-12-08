package com.zapas.domain;

import java.time.ZonedDateTime;
import java.util.function.IntSupplier;

/** Решает, что делать с накопившимися уведомлениями пользователя в данный момент. */
public final class DispatchPolicy {

    public enum Decision {
        /** Отправить сейчас. */
        SEND,
        /** Отложить: тихие часы или лимит на сегодня исчерпан. */
        WAIT,
        /** Отбросить: уведомления выключены или нет ни одной подписки (пользователь увидит их в приложении). */
        DROP
    }

    private DispatchPolicy() {}

    /**
     * @param localNow  текущее время в часовом поясе пользователя
     * @param sentToday сколько push уже отправлено сегодня; вызывается только если до этого дошло (это запрос к БД)
     */
    public static Decision decide(UserSettings s, boolean hasSubscriptions, ZonedDateTime localNow,
                                  IntSupplier sentToday) {
        if (!s.notifEnabled() || !hasSubscriptions) return Decision.DROP;
        if (QuietHours.contains(localNow.toLocalTime(), s.quietStart(), s.quietEnd())) return Decision.WAIT;
        if (sentToday.getAsInt() >= s.dailyLimit()) return Decision.WAIT;
        return Decision.SEND;
    }
}
