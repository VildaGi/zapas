package com.zapas.repo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class HouseholdRepository {

    private final JdbcClient jdbc;

    public HouseholdRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void ensureProfile(UUID userId) {
        jdbc.sql("insert into profiles(id) values (:u) on conflict (id) do nothing")
                .param("u", userId).update();
    }

    public record HouseholdRef(UUID id, String name, UUID createdBy, String creatorEmail) {}

    /** Активный дом пользователя (если он ещё участник), иначе самый ранний из его домов. */
    public Optional<UUID> findByUser(UUID userId) {
        return jdbc.sql("""
                select hm.household_id
                  from household_members hm
                  left join user_settings us on us.user_id = hm.user_id
                 where hm.user_id = :u
                 order by (hm.household_id = us.active_household_id) desc nulls last, hm.joined_at
                 limit 1
                """).param("u", userId).query(UUID.class).optional();
    }

    public List<HouseholdRef> listForUser(UUID userId) {
        return jdbc.sql("""
                select h.id, h.name, h.created_by, u.email as creator_email
                  from household_members hm
                  join households h on h.id = hm.household_id
                  join app_users u on u.id = h.created_by
                 where hm.user_id = :u
                 order by hm.joined_at
                """).param("u", userId)
                .query((rs, i) -> new HouseholdRef(rs.getObject("id", UUID.class), rs.getString("name"),
                        rs.getObject("created_by", UUID.class), rs.getString("creator_email")))
                .list();
    }

    public boolean isMember(UUID householdId, UUID userId) {
        return jdbc.sql("select exists(select 1 from household_members where household_id = :h and user_id = :u)")
                .param("h", householdId).param("u", userId).query(Boolean.class).single();
    }

    public List<UUID> memberIds(UUID householdId) {
        return jdbc.sql("select user_id from household_members where household_id = :h order by joined_at")
                .param("h", householdId).query(UUID.class).list();
    }

    public void addMember(UUID householdId, UUID userId, String role) {
        jdbc.sql("""
                insert into household_members(household_id, user_id, role) values (:h, :u, :r)
                on conflict (household_id, user_id) do nothing
                """).param("h", householdId).param("u", userId).param("r", role).update();
    }

    public UUID ownerOf(UUID householdId) {
        return jdbc.sql("select created_by from households where id = :h")
                .param("h", householdId).query(UUID.class).single();
    }

    /** Дома, в которых есть активные товары: для фоновой проверки напоминаний. */
    public List<UUID> idsWithActiveStock() {
        return jdbc.sql("select distinct household_id from stock_items where is_active")
                .query(UUID.class).list();
    }

    public UUID create(String name, UUID userId) {
        UUID id = jdbc.sql("insert into households(name, created_by) values (:n, :u) returning id")
                .param("n", name).param("u", userId).query(UUID.class).single();
        jdbc.sql("insert into household_members(household_id, user_id, role) values (:h, :u, 'owner')")
                .param("h", id).param("u", userId).update();
        return id;
    }

    public int offsetDays(UUID householdId) {
        return jdbc.sql("select time_offset_days from households where id = :h")
                .param("h", householdId).query(Integer.class).single();
    }

    public void setOffsetDays(UUID householdId, int days) {
        jdbc.sql("update households set time_offset_days = :d, updated_at = now() where id = :h")
                .param("d", days).param("h", householdId).update();
    }

    /** Полная очистка данных домохозяйства (кнопка «Сбросить данные»). */
    public void wipe(UUID h) {
        String[] statements = {
                "delete from notifications where household_id = :h",
                "delete from events where household_id = :h",
                "delete from purchases where household_id = :h",
                "delete from list_items where list_id in (select id from shopping_lists where household_id = :h)",
                "delete from stock_movements where household_id = :h",
                "delete from stock_items where household_id = :h",
                "delete from products where household_id = :h",
                "update households set time_offset_days = 0, updated_at = now() where id = :h"
        };
        for (String sql : statements) {
            jdbc.sql(sql).param("h", h).update();
        }
    }
}
