package com.zapas.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zapas.domain.DispatchPolicy;
import com.zapas.domain.UserSettings;
import com.zapas.repo.NotificationRepository;
import com.zapas.repo.PushRepository;
import com.zapas.repo.SettingsRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Отправляет накопившиеся уведомления с учётом настроек каждого пользователя: включены ли уведомления,
 * тихие часы (по его часовому поясу) и лимит push-сообщений в сутки. Все уведомления, которые можно
 * отправить сейчас, уходят одним сообщением и считаются за один push.
 * Не транзакционный: сетевые вызовы не должны держать соединение с БД.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final Duration MAX_AGE = Duration.ofHours(24);
    private static final int NAMES_IN_BODY = 3;

    private final NotificationRepository notifications;
    private final SettingsRepository settings;
    private final PushRepository push;
    private final PushSender sender;
    private final ObjectMapper mapper;

    public NotificationService(NotificationRepository notifications, SettingsRepository settings,
                               PushRepository push, PushSender sender, ObjectMapper mapper) {
        this.notifications = notifications;
        this.settings = settings;
        this.push = push;
        this.sender = sender;
        this.mapper = mapper;
    }

    public void dispatch(Instant now) {
        notifications.dropOlderThan(now.minus(MAX_AGE));
        for (UUID userId : notifications.usersWithPending()) {
            try {
                dispatchUser(userId, now);
            } catch (RuntimeException e) {
                log.warn("Ошибка отправки уведомлений пользователю {}: {}", userId, e.toString());
            }
        }
    }

    private void dispatchUser(UUID userId, Instant now) {
        List<NotificationRepository.Pending> pending = notifications.pendingFor(userId);
        if (pending.isEmpty()) return;
        List<UUID> ids = pending.stream().map(NotificationRepository.Pending::id).toList();

        UserSettings s = settings.find(userId);
        List<PushRepository.Sub> subs = push.subscriptions(userId);
        ZonedDateTime local = now.atZone(s.zone());
        Instant dayStart = local.toLocalDate().atStartOfDay(s.zone()).toInstant();

        switch (DispatchPolicy.decide(s, !subs.isEmpty(), local, () -> notifications.sentPushesSince(userId, dayStart))) {
            case DROP -> {
                // Некому или не нужно слать: пользователь увидит напоминание в самом приложении
                notifications.markDropped(ids);
                return;
            }
            case WAIT -> {
                return;   // тихие часы или лимит на сегодня: подождём
            }
            case SEND -> { }
        }

        String payload = payload(pending.stream().map(NotificationRepository.Pending::itemName).toList());
        boolean delivered = false;
        List<PushRepository.Sub> gone = new ArrayList<>();
        for (PushRepository.Sub sub : subs) {
            PushSender.Result r = sender.send(sub, payload);
            if (r == PushSender.Result.OK) delivered = true;
            if (r == PushSender.Result.GONE) gone.add(sub);
        }
        gone.forEach(g -> push.deleteById(g.id()));

        if (delivered) {
            notifications.markSent(ids, now);
        } else if (gone.size() == subs.size()) {
            notifications.markDropped(ids);   // все подписки отозваны
        }
        // иначе временный сбой: попробуем на следующем проходе
    }

    String payload(List<String> names) {
        try {
            return mapper.writeValueAsString(Map.of(
                    "title", "Запас: заканчивается",
                    "body", body(names),
                    "url", "/",
                    "tag", "zapas-reminder"));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    static String body(List<String> names) {
        if (names.size() <= NAMES_IN_BODY) return "Пора пополнить: " + String.join(", ", names);
        return "Пора пополнить: " + String.join(", ", names.subList(0, NAMES_IN_BODY))
                + " и ещё " + (names.size() - NAMES_IN_BODY);
    }
}
