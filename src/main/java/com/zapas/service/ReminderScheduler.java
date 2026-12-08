package com.zapas.service;

import com.zapas.config.AppProperties;
import com.zapas.repo.HouseholdRepository;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Раз в минуту: проверяет напоминания во всех домах (не ждёт, пока кто-то откроет приложение)
 * и отправляет накопившиеся push. Если приложений несколько, дубли исключает условное обновление
 * notified_at в ReminderService.
 */
@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final AppProperties props;
    private final HouseholdRepository households;
    private final AppClock clock;
    private final ReminderService reminders;
    private final NotificationService notifications;

    public ReminderScheduler(AppProperties props, HouseholdRepository households, AppClock clock,
                             ReminderService reminders, NotificationService notifications) {
        this.props = props;
        this.households = households;
        this.clock = clock;
        this.reminders = reminders;
        this.notifications = notifications;
    }

    @Scheduled(initialDelay = 30_000, fixedDelay = 60_000)
    public void tick() {
        if (!props.schedulerOn()) return;
        runOnce();
    }

    /** Вынесено отдельно, чтобы можно было вызвать из теста. */
    public void runOnce() {
        for (UUID h : households.idsWithActiveStock()) {
            try {
                reminders.check(h, clock.now(h), null);
            } catch (RuntimeException e) {
                log.warn("Проверка напоминаний для дома {} не удалась: {}", h, e.toString());
            }
        }
        try {
            notifications.dispatch(Instant.now());
        } catch (RuntimeException e) {
            log.warn("Отправка уведомлений не удалась: {}", e.toString());
        }
    }
}
