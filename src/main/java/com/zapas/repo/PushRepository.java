package com.zapas.repo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PushRepository {

    public record Sub(UUID id, String endpoint, String p256dh, String auth) {}

    public record Keys(String publicKey, String privateKey) {}

    private final JdbcClient jdbc;

    public PushRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void upsert(UUID userId, String endpoint, String p256dh, String auth, String userAgent) {
        jdbc.sql("""
                insert into push_subscriptions(user_id, endpoint, p256dh, auth, user_agent)
                values (:u, :e, :p, :a, :ua)
                on conflict (endpoint) do update
                   set user_id = excluded.user_id, p256dh = excluded.p256dh,
                       auth = excluded.auth, user_agent = excluded.user_agent
                """)
                .param("u", userId).param("e", endpoint).param("p", p256dh)
                .param("a", auth).param("ua", userAgent)
                .update();
    }

    public void delete(UUID userId, String endpoint) {
        jdbc.sql("delete from push_subscriptions where user_id = :u and endpoint = :e")
                .param("u", userId).param("e", endpoint).update();
    }

    /** Подписка отозвана push-сервисом (404/410): удаляем независимо от владельца. */
    public void deleteById(UUID id) {
        jdbc.sql("delete from push_subscriptions where id = :id").param("id", id).update();
    }

    public List<Sub> subscriptions(UUID userId) {
        return jdbc.sql("select id, endpoint, p256dh, auth from push_subscriptions where user_id = :u order by created_at")
                .param("u", userId)
                .query((rs, i) -> new Sub(rs.getObject("id", UUID.class), rs.getString("endpoint"),
                        rs.getString("p256dh"), rs.getString("auth")))
                .list();
    }

    public boolean hasSubscription(UUID userId) {
        return jdbc.sql("select exists(select 1 from push_subscriptions where user_id = :u)")
                .param("u", userId).query(Boolean.class).single();
    }

    public Optional<Keys> loadKeys() {
        return jdbc.sql("select public_key, private_key from push_config where id = 1")
                .query((rs, i) -> new Keys(rs.getString("public_key"), rs.getString("private_key")))
                .optional();
    }

    public void saveKeys(Keys k) {
        jdbc.sql("insert into push_config(id, public_key, private_key) values (1, :pub, :priv) on conflict (id) do nothing")
                .param("pub", k.publicKey()).param("priv", k.privateKey()).update();
    }
}
