package com.zapas.repo;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class InvitationRepository {

    public record Invitation(UUID id, UUID householdId, String role, Instant expiresAt) {}

    private final JdbcClient jdbc;

    public InvitationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID householdId, UUID invitedBy, String tokenHash, Instant expiresAt) {
        jdbc.sql("""
                insert into household_invitations(household_id, invited_by, token_hash, expires_at)
                values (:h, :u, :t, :x)
                """)
                .param("h", householdId).param("u", invitedBy).param("t", tokenHash).param("x", Db.ts(expiresAt))
                .update();
    }

    public Optional<Invitation> findPending(String tokenHash) {
        return jdbc.sql("""
                select id, household_id, role, expires_at from household_invitations
                 where token_hash = :t and status = 'pending'
                """)
                .param("t", tokenHash)
                .query((rs, i) -> new Invitation(
                        rs.getObject("id", UUID.class),
                        rs.getObject("household_id", UUID.class),
                        rs.getString("role"),
                        Db.instant(rs.getObject("expires_at", OffsetDateTime.class))))
                .optional();
    }

    /** Приглашение одноразовое: выигрывает только первый, кто его принял. */
    public boolean markAccepted(UUID id, UUID userId) {
        return jdbc.sql("""
                update household_invitations
                   set status = 'accepted', accepted_by = :u, accepted_at = now()
                 where id = :id and status = 'pending'
                """)
                .param("u", userId).param("id", id).update() == 1;
    }
}
