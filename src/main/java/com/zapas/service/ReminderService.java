package com.zapas.service;

import com.zapas.domain.StockItem;
import com.zapas.domain.StockMath;
import com.zapas.repo.EventRepository;
import com.zapas.repo.HouseholdRepository;
import com.zapas.repo.ListRepository;
import com.zapas.repo.NotificationRepository;
import com.zapas.repo.StockRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

    private final StockRepository stock;
    private final ListRepository lists;
    private final EventRepository events;
    private final HouseholdRepository households;
    private final NotificationRepository notifications;

    public ReminderService(StockRepository stock, ListRepository lists, EventRepository events,
                           HouseholdRepository households, NotificationRepository notifications) {
        this.stock = stock;
        this.lists = lists;
        this.events = events;
        this.households = households;
        this.notifications = notifications;
    }

    /**
     * Для товаров, у которых запас подходит к концу и напоминание ещё не показывалось: помечаем notified,
     * добавляем позицию в список, пишем событие reminder_shown и ставим в очередь push остальным участникам дома.
     * Вызывается и из запроса пользователя, и из фоновой задачи.
     *
     * @param requesterId кто открыл приложение (он получит названия в ответе и push ему не нужен);
     *                    null, если проверку запустила фоновая задача
     * @return названия товаров, по которым напоминание сработало прямо сейчас
     */
    @Transactional
    public List<String> check(UUID h, Instant now, UUID requesterId) {
        List<String> fresh = new ArrayList<>();
        UUID listId = null;
        UUID actor = null;
        List<UUID> members = null;

        for (StockItem it : stock.findActive(h)) {
            if (it.status(now) == StockMath.Status.OK || it.notifiedAt() != null) continue;
            // Условное обновление: если запрос и фоновая задача сработали одновременно, выигрывает один
            if (stock.markNotified(h, it.id(), now) == 0) continue;

            if (!lists.existsOpenForStock(it.id())) {
                if (actor == null) actor = requesterId != null ? requesterId : households.ownerOf(h);
                if (listId == null) listId = lists.defaultListId(h, actor);
                lists.insert(listId, it.productId(), it.id(), it.name(), "reminder", actor);
            }
            events.insert(h, requesterId, it.id(), null, "reminder_shown", Map.of("name", it.name()), now);
            fresh.add(it.name());

            if (members == null) members = households.memberIds(h);
            for (UUID member : members) {
                if (!member.equals(requesterId)) {
                    notifications.insertPending(member, h, it.id(), it.name());
                }
            }
        }
        return fresh;
    }
}
