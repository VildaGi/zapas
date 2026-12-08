package com.zapas.web;

import com.zapas.context.CurrentContext;
import com.zapas.service.HouseholdService;
import com.zapas.service.InvitationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/invitations")
public class InvitationController {

    private final InvitationService invitations;
    private final HouseholdService households;
    private final CurrentContext ctx;

    public InvitationController(InvitationService invitations, HouseholdService households, CurrentContext ctx) {
        this.invitations = invitations;
        this.households = households;
        this.ctx = ctx;
    }

    /** Одноразовая ссылка-приглашение в текущий дом, действует 7 дней. */
    @PostMapping
    public Dto.Invitation create(HttpServletRequest req) {
        String token = invitations.create();
        String url = ServletUriComponentsBuilder.fromContextPath(req).path("/invite/" + token).build().toUriString();
        return new Dto.Invitation(token, url);
    }

    /** Принять приглашение; в ответ — обновлённый профиль (новый дом уже активен). */
    @PostMapping("/{token}/accept")
    public Dto.Me accept(@PathVariable String token) {
        invitations.accept(token);
        var u = ctx.user();
        return new Dto.Me(u.userId(), u.email(), households.refsFor(u.userId()), households.householdOf(u.userId()));
    }
}
