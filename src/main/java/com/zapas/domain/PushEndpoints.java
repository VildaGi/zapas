package com.zapas.domain;

import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * Сервер сам отправляет запросы на endpoint подписки, поэтому разрешаем только известные push-сервисы браузеров.
 * Иначе любой пользователь мог бы заставить сервер обращаться к произвольным адресам (SSRF).
 */
public final class PushEndpoints {

    private static final List<String> HOSTS = List.of(
            "fcm.googleapis.com",                // Chrome, Edge, Opera, Samsung, Android
            "updates.push.services.mozilla.com", // Firefox
            "web.push.apple.com",                // Safari
            "push.apple.com");

    private static final List<String> SUFFIXES = List.of(
            ".push.services.mozilla.com",
            ".push.apple.com",
            ".notify.windows.com");              // Edge (старые версии)

    private PushEndpoints() {}

    public static boolean isAllowed(String endpoint) {
        if (endpoint == null || endpoint.length() > 2048) return false;
        try {
            URI u = URI.create(endpoint);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getUserInfo() != null) return false;
            if (u.getPort() != -1 && u.getPort() != 443) return false;
            String host = u.getHost();
            if (host == null) return false;
            host = host.toLowerCase(Locale.ROOT);
            if (HOSTS.contains(host)) return true;
            for (String s : SUFFIXES) {
                if (host.endsWith(s)) return true;
            }
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
