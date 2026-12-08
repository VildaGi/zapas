package com.zapas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.zapas.repo.PushRepository;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class PushKeysTest {

    @Test
    void generatesVapidKeysInExpectedFormat() {
        for (int i = 0; i < 20; i++) {   // ведущие нули в координатах встречаются не всегда
            PushRepository.Keys k = PushKeys.generate();
            byte[] pub = Base64.getUrlDecoder().decode(k.publicKey());
            byte[] priv = Base64.getUrlDecoder().decode(k.privateKey());
            assertEquals(65, pub.length);
            assertEquals(0x04, pub[0]);
            assertEquals(32, priv.length);
            assertEquals(-1, k.publicKey().indexOf('='));
        }
    }

    @Test
    void keysAreDifferentEachTime() {
        assertNotEquals(PushKeys.generate().privateKey(), PushKeys.generate().privateKey());
    }
}
