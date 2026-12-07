package com.zapas.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public final class Requests {

    private Requests() {}

    public record ItemCreate(
            @NotBlank @Size(max = 200) String name,
            @Min(1) @Max(3650) Integer total,
            @Min(0) @Max(3650) Integer thr) {}

    public record ItemPatch(
            @Size(max = 200) String name,
            @Min(1) @Max(3650) Integer total,
            @Min(0) @Max(3650) Integer thr) {}

    /** Количество, единица и заметка позиции. При PATCH, если объект передан, заменяет все три поля целиком. */
    public record ListDetails(
            @DecimalMax("999999") @Digits(integer = 6, fraction = 3) BigDecimal quantity,
            @Size(max = 10) String unit,
            @Size(max = 200) String note,
            @DecimalMax("9999999") @Digits(integer = 7, fraction = 2) BigDecimal price,
            @Size(max = 100) String store) {}

    public record ListCreate(@NotBlank @Size(max = 200) String name, @Valid ListDetails details) {}

    public record ListPatch(@Size(max = 200) String name, Boolean done, @Valid ListDetails details) {}

    public record LogEvent(@NotBlank String type, UUID itemId, Map<String, Object> properties) {}

    public record TimeShift(@NotNull @Min(-3650) @Max(3650) Integer offset) {}

    private static final String HHMM = "^([01]\\d|2[0-3]):[0-5]\\d$";

    /** Все поля необязательны: меняется только то, что передано. */
    public record SettingsPatch(
            @JsonProperty("notif_enabled") Boolean notifEnabled,
            @JsonProperty("daily_limit") @Min(1) @Max(50) Integer dailyLimit,
            @JsonProperty("quiet_start") @Pattern(regexp = HHMM) String quietStart,
            @JsonProperty("quiet_end") @Pattern(regexp = HHMM) String quietEnd,
            @Size(max = 64) String timezone) {}

    public record PushKeys(@NotBlank @Size(max = 200) String p256dh, @NotBlank @Size(max = 100) String auth) {}

    /** PushSubscription.toJSON() из браузера. */
    public record PushSubscription(@NotBlank @Size(max = 2048) String endpoint, @NotNull @Valid PushKeys keys) {}

    public record PushUnsubscribe(@NotBlank @Size(max = 2048) String endpoint) {}

    public record ActiveHousehold(@NotNull UUID activeHouseholdId) {}
}
