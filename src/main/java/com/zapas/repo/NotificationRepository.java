package com.zapas.repo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

    public record Pending(UUID id, String itemName) {}

    private final JdbcClient jdbc;

    public NotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insertPending(UUID userId, UUID householdId, UUID stockItemId, String itemName) {
        jdbc.sql("""
                insert into notifications(user_id, household_id, stock_item_id, item_name)
                values (:u, :h, :s, :n)
                """)
                .param("u", userId).param("h", householdId).param("s", stockItemId).param("n", itemName)
                .update();
    }

    public List<UUID> usersWithPending() {
        return jdbc.sql("select distinct user_id from notifications where status = 'pending'")
                .query(UUID.class).list();
    }

    public List<Pending> pendingFor(UUID userId) {
        return jdbc.sql("""
                select id, item_name from notifications
                 where user_id = :u and status = 'pending' order by created_at, id
                """)
                .param("u", userId)
                .query((rs, i) -> new Pending(rs.getObject("id", UUID.class), rs.getString("item_name")))
                .list();
    }

    public void markSent(List<UUID> ids, Instant at) {
        for (UUID id : ids) {
            jdbc.sql("update notifications set status = 'sent', sent_at = :at where id = :id")
                    .param("at", Db.ts(at)).param("id", id).update();
        }
    }

    public void markDropped(List<UUID> ids) {
        for (UUID id : ids) {
            jdbc.sql("update notifications set status = 'dropped' where id = :id").param("id", id).update();
        }
    }

    /** Устаревшие неотправленные уведомления теряют смысл: товар давно докупили. */
    public int dropOlderThan(Instant cutoff) {
        return jdbc.sql("update notifications set status = 'dropped' where status = 'pending' and created_at < :c")
                .param("c", Db.ts(cutoff)).update();
    }

    /** Сколько push-сообщений (пачек) отправлено пользователю с указанного момента. */
    public int sentPushesSince(UUID userId, Instant since) {
        return jdbc.sql("""
                select count(distinct sent_at) from notifications
                 where user_id = :u and status = 'sent' and sent_at >= :s
                """)
                .param("u", userId).param("s", Db.ts(since))
                .query(Integer.class).single();
    }
}
