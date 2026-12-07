package com.zapas.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Ответы API. Имена полей совпадают с объектом S, который использует фронт. */
public final class Dto {

    private Dto() {}

    /**
     * total — «срок, дней», start — момент начала отсчёта (epoch ms), thr — порог напоминания, дней.
     * lastPurchasedAt — дата последней покупки (epoch ms) или null; suggested — предлагаемый срок по истории покупок
     * или null; lastPrice — цена прошлой покупки или null.
     */
    public record Item(UUID id, String name, int total, long start, int thr, boolean notified,
                       Long lastPurchasedAt, Integer suggested, BigDecimal lastPrice) {}

    /** from: manual | reminder | sudden; quantity и note могут быть null (не указаны). */
    public record ListEntry(UUID id, String name, boolean done, UUID itemId, String from,
                            BigDecimal quantity, String unit, String note,
                            BigDecimal price, String store, BigDecimal lastPrice) {}

    public record Surprise(String name, long at) {}

    /** Дом для переключателя; name уже содержит владельца, если дом чужой. */
    public record HouseholdRef(UUID id, String name) {}

    public record Me(UUID id, String email, List<HouseholdRef> households, UUID activeHouseholdId) {}

    /** Ключи в snake_case: так их ждёт фронт. */
    public record Settings(
            @JsonProperty("notif_enabled") boolean notifEnabled,
            @JsonProperty("daily_limit") int dailyLimit,
            @JsonProperty("quiet_start") String quietStart,
            @JsonProperty("quiet_end") String quietEnd,
            String timezone,
            @JsonProperty("push_subscribed") boolean pushSubscribed,
            @JsonProperty("push_public_key") String pushPublicKey,
            String currency) {}

    public record Purchase(UUID id, String name, BigDecimal quantity, String unit, BigDecimal price,
                           String currency, String store, long at, String buyer, String source) {}

    public record PurchasePage(List<Purchase> items, boolean hasMore) {}

    public record Invitation(String token, String url) {}

    public record Log(List<Surprise> surprise, int reminders, int prevented) {}

    /** fresh — товары, по которым напоминание сработало именно в этом запросе (для Notification). */
    public record State(int offset, List<Item> items, List<ListEntry> list, Log log, List<String> fresh) {}
}
