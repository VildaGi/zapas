package com.zapas.web;

import com.zapas.service.SettingsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Настройки уведомлений и подписки на push. */
@RestController
@RequestMapping("/api")
public class SettingsController {

    private final SettingsService settings;

    public SettingsController(SettingsService settings) {
        this.settings = settings;
    }

    @GetMapping("/settings")
    public Dto.Settings get() {
        return settings.get();
    }

    @PatchMapping("/settings")
    public Dto.Settings patch(@Valid @RequestBody Requests.SettingsPatch body) {
        return settings.patch(body);
    }

    @GetMapping("/push/public-key")
    public Map<String, String> publicKey() {
        return Map.of("publicKey", settings.publicKey());
    }

    @PostMapping("/push/subscribe")
    public ResponseEntity<Void> subscribe(@Valid @RequestBody Requests.PushSubscription body,
                                          HttpServletRequest req) {
        settings.subscribe(body, req.getHeader("User-Agent"));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/push/unsubscribe")
    public ResponseEntity<Void> unsubscribe(@Valid @RequestBody Requests.PushUnsubscribe body) {
        settings.unsubscribe(body.endpoint());
        return ResponseEntity.noContent().build();
    }
}
