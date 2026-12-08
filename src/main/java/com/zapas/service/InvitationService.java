package com.zapas.service;

import com.zapas.config.AppProperties;
import com.zapas.context.CurrentContext;
import com.zapas.domain.NotFoundException;
import com.zapas.repo.HouseholdRepository;
import com.zapas.repo.InvitationRepository;
import com.zapas.repo.SettingsRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Приглашение в общий дом: одноразовая ссылка на 7 дней. В БД хранится только SHA-256 токена. */
@Service
public class InvitationService {

    private static final Duration TTL = Duration.ofDays(7);

    private final CurrentContext ctx;
    private final InvitationRepository invitations;
    private final HouseholdRepository households;
    private final SettingsRepository settings;
    private final SecureRandom random = new SecureRandom();

    public InvitationService(CurrentContext ctx, InvitationRepository invitations, HouseholdRepository households,
                             SettingsRepository settings, AppProperties props) {
        this.ctx = ctx;
        this.invitations = invitations;
        this.households = households;
        this.settings = settings;
    }

    /** Создаёт приглашение в текущий (активный) дом и возвращает токен. */
    @Transactional
    public String create() {
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        invitations.insert(ctx.householdId(), ctx.userId(), hash(token), Instant.now().plus(TTL));
        return token;
    }

    /** Принимает приглашение: пользователь становится участником дома и этот дом делается активным. */
    @Transactional
    public void accept(String token) {
        var inv = invitations.findPending(hash(token))
                .filter(i -> i.expiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new NotFoundException("Приглашение недействительно или истекло"));
        UUID userId = ctx.userId();
        if (households.isMember(inv.householdId(), userId)) {
            throw new IllegalArgumentException("Вы уже состоите в этом доме");   // приглашение не сгорает
        }
        if (!invitations.markAccepted(inv.id(), userId)) {
            throw new NotFoundException("Приглашение уже использовано");
        }
        households.addMember(inv.householdId(), userId, inv.role());
        settings.setActiveHousehold(userId, inv.householdId());
    }

    static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
