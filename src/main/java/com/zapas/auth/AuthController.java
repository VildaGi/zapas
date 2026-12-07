package com.zapas.auth;

import com.zapas.config.AppProperties;
import com.zapas.context.CurrentContext;
import com.zapas.service.HouseholdService;
import com.zapas.web.Dto;
import com.zapas.web.Requests;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record Credentials(String email, String password) {}

    private final AuthService auth;
    private final AppProperties props;
    private final CurrentContext ctx;
    private final HouseholdService households;

    public AuthController(AuthService auth, AppProperties props, CurrentContext ctx, HouseholdService households) {
        this.auth = auth;
        this.props = props;
        this.ctx = ctx;
        this.households = households;
    }

    @PostMapping("/register")
    public ResponseEntity<Dto.Me> register(@RequestBody Credentials body, HttpServletRequest req) {
        return withSession(auth.register(body.email(), body.password(), req.getRemoteAddr()), req);
    }

    @PostMapping("/login")
    public ResponseEntity<Dto.Me> login(@RequestBody Credentials body, HttpServletRequest req) {
        return withSession(auth.login(body.email(), body.password(), req.getRemoteAddr()), req);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest req) {
        auth.logout(SessionCookie.read(req));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, SessionCookie.clear(req))
                .cacheControl(CacheControl.noStore())
                .build();
    }

    /** Кто я, в каких домах состою и какой дом активен (требует входа — проверяет AuthInterceptor). */
    @GetMapping("/me")
    public Dto.Me me() {
        var u = ctx.user();
        return me(u.userId(), u.email(), u.householdId());
    }

    /** Переключение активного дома: только на тот, где пользователь состоит. */
    @PatchMapping("/me")
    public Dto.Me switchHousehold(@Valid @RequestBody Requests.ActiveHousehold body) {
        var u = ctx.user();
        households.setActive(u.userId(), body.activeHouseholdId());
        return me(u.userId(), u.email(), body.activeHouseholdId());
    }

    private Dto.Me me(UUID userId, String email, UUID activeHouseholdId) {
        return new Dto.Me(userId, email, households.refsFor(userId), activeHouseholdId);
    }

    private ResponseEntity<Dto.Me> withSession(AuthService.Session s, HttpServletRequest req) {
        long maxAge = Duration.ofDays(props.sessionDaysOrDefault()).toSeconds();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, SessionCookie.set(s.token(), maxAge, req))
                .cacheControl(CacheControl.noStore())
                .body(me(s.userId(), s.email(), households.householdOf(s.userId())));
    }
}
