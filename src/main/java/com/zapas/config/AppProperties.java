package com.zapas.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String defaultCurrency, List<String> corsAllowedOrigins, Integer sessionDays,
                            String pushPublicKey, String pushPrivateKey, String pushSubject,
                            Boolean schedulerEnabled) {

    public List<String> corsOrigins() {
        return corsAllowedOrigins == null ? List.of() : corsAllowedOrigins.stream()
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public int sessionDaysOrDefault() {
        return sessionDays == null || sessionDays < 1 ? 30 : sessionDays;
    }

    public boolean hasConfiguredPushKeys() {
        return pushPublicKey != null && !pushPublicKey.isBlank()
                && pushPrivateKey != null && !pushPrivateKey.isBlank();
    }

    public String pushSubjectOrDefault() {
        return pushSubject == null || pushSubject.isBlank() ? "mailto:zapas@example.com" : pushSubject.trim();
    }

    public boolean schedulerOn() {
        return schedulerEnabled == null || schedulerEnabled;
    }
}
