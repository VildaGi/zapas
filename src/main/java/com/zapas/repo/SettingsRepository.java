package com.zapas.repo;

import com.zapas.domain.UserSettings;
import java.time.LocalTime;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SettingsRepository {

    private final JdbcClient jdbc;

    public SettingsRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Настройки пользователя; строка создаётся со значениями по умолчанию при первом обращении. */
    public UserSettings find(UUID userId) {
        jdbc.sql("insert into user_settings(user_id) values (:u) on conflict (user_id) do nothing")
                .param("u", userId).update();
        return jdbc.sql("""
                select notif_enabled, daily_limit, quiet_start, quiet_end, timezone, active_household_id
                  from user_settings where user_id = :u
                """)
                .param("u", userId)
                .query((rs, i) -> new UserSettings(
                        rs.getBoolean("notif_enabled"),
                        rs.getInt("daily_limit"),
                        rs.getObject("quiet_start", LocalTime.class),
                        rs.getObject("quiet_end", LocalTime.class),
                        rs.getString("timezone"),
                        rs.getObject("active_household_id", UUID.class)))
                .single();
    }

    public void save(UUID userId, UserSettings s) {
        jdbc.sql("""
                update user_settings
                   set notif_enabled = :en, daily_limit = :lim, quiet_start = :qs, quiet_end = :qe,
                       timezone = :tz, updated_at = now()
                 where user_id = :u
                """)
                .param("en", s.notifEnabled()).param("lim", s.dailyLimit())
                .param("qs", s.quietStart()).param("qe", s.quietEnd())
                .param("tz", s.timezone()).param("u", userId)
                .update();
    }

    public void setActiveHousehold(UUID userId, UUID householdId) {
        jdbc.sql("""
                insert into user_settings(user_id, active_household_id) values (:u, :h)
                on conflict (user_id) do update set active_household_id = excluded.active_household_id,
                                                    updated_at = now()
                """)
                .param("u", userId).param("h", householdId).update();
    }
}
