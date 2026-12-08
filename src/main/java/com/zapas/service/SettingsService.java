package com.zapas.service;

import com.zapas.config.AppProperties;
import com.zapas.context.CurrentContext;
import com.zapas.domain.PushEndpoints;
import com.zapas.domain.UserSettings;
import com.zapas.repo.PushRepository;
import com.zapas.repo.SettingsRepository;
import com.zapas.web.Dto;
import com.zapas.web.Requests;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {

    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    private final CurrentContext ctx;
    private final SettingsRepository settings;
    private final PushRepository push;
    private final PushKeys keys;
    private final AppProperties props;

    public SettingsService(CurrentContext ctx, SettingsRepository settings, PushRepository push, PushKeys keys,
                           AppProperties props) {
        this.ctx = ctx;
        this.settings = settings;
        this.push = push;
        this.keys = keys;
        this.props = props;
    }

    @Transactional
    public Dto.Settings get() {
        return toDto(ctx.userId());
    }

    @Transactional
    public Dto.Settings patch(Requests.SettingsPatch p) {
        UUID u = ctx.userId();
        UserSettings cur = settings.find(u);
        UserSettings next = new UserSettings(
                p.notifEnabled() != null ? p.notifEnabled() : cur.notifEnabled(),
                p.dailyLimit() != null ? p.dailyLimit() : cur.dailyLimit(),
                p.quietStart() != null ? parse(p.quietStart()) : cur.quietStart(),
                p.quietEnd() != null ? parse(p.quietEnd()) : cur.quietEnd(),
                p.timezone() != null ? validZone(p.timezone()) : cur.timezone(),
                cur.activeHouseholdId());
        settings.save(u, next);
        return toDto(u);
    }

    @Transactional
    public void subscribe(Requests.PushSubscription s, String userAgent) {
        if (!PushEndpoints.isAllowed(s.endpoint())) {
            throw new IllegalArgumentException("Этот push-сервис не поддерживается");
        }
        push.upsert(ctx.userId(), s.endpoint(), s.keys().p256dh(), s.keys().auth(),
                userAgent == null ? null : userAgent.substring(0, Math.min(userAgent.length(), 300)));
    }

    @Transactional
    public void unsubscribe(String endpoint) {
        push.delete(ctx.userId(), endpoint);
    }

    public String publicKey() {
        return keys.get().publicKey();
    }

    private Dto.Settings toDto(UUID userId) {
        UserSettings s = settings.find(userId);
        return new Dto.Settings(s.notifEnabled(), s.dailyLimit(),
                s.quietStart().format(HHMM), s.quietEnd().format(HHMM), s.timezone(),
                push.hasSubscription(userId), keys.get().publicKey(), props.defaultCurrency());
    }

    private static LocalTime parse(String hhmm) {
        return LocalTime.parse(hhmm, HHMM);
    }

    private static String validZone(String tz) {
        try {
            return ZoneId.of(tz).getId();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Неизвестный часовой пояс: " + tz);
        }
    }
}
