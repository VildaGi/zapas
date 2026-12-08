package com.zapas.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PushEndpointsTest {

    @Test
    void allowsKnownBrowserPushServices() {
        assertTrue(PushEndpoints.isAllowed("https://fcm.googleapis.com/fcm/send/abc"));
        assertTrue(PushEndpoints.isAllowed("https://updates.push.services.mozilla.com/wpush/v2/abc"));
        assertTrue(PushEndpoints.isAllowed("https://web.push.apple.com/abc"));
        assertTrue(PushEndpoints.isAllowed("https://db5p.notify.windows.com/?token=abc"));
    }

    @Test
    void rejectsEverythingElse() {
        assertFalse(PushEndpoints.isAllowed(null));
        assertFalse(PushEndpoints.isAllowed("http://fcm.googleapis.com/fcm/send/abc"));          // не https
        assertFalse(PushEndpoints.isAllowed("https://169.254.169.254/latest/meta-data"));         // адрес метаданных облака
        assertFalse(PushEndpoints.isAllowed("https://localhost/x"));
        assertFalse(PushEndpoints.isAllowed("https://10.0.0.5/x"));
        assertFalse(PushEndpoints.isAllowed("https://evil.example.com/fcm.googleapis.com"));
        assertFalse(PushEndpoints.isAllowed("https://fcm.googleapis.com.evil.com/x"));            // подмена суффиксом
        assertFalse(PushEndpoints.isAllowed("https://evil.com@fcm.googleapis.com/x"));            // userinfo
        assertFalse(PushEndpoints.isAllowed("https://fcm.googleapis.com:8443/x"));                // нестандартный порт
        assertFalse(PushEndpoints.isAllowed("not a url"));
        assertFalse(PushEndpoints.isAllowed("https://fcm.googleapis.com/" + "a".repeat(2100)));
    }
}
