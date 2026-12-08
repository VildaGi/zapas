package com.zapas.service;

import com.zapas.config.AppProperties;
import com.zapas.repo.PushRepository;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;
import java.util.Base64;
import org.springframework.stereotype.Component;

/** VAPID-ключи сервера: из настроек, иначе из БД, иначе создаются при первом обращении и сохраняются. */
@Component
public class PushKeys {

    private final AppProperties props;
    private final PushRepository repo;
    private volatile PushRepository.Keys keys;

    public PushKeys(AppProperties props, PushRepository repo) {
        this.props = props;
        this.repo = repo;
    }

    public PushRepository.Keys get() {
        PushRepository.Keys k = keys;
        if (k != null) return k;
        synchronized (this) {
            if (keys == null) keys = load();
            return keys;
        }
    }

    private PushRepository.Keys load() {
        if (props.hasConfiguredPushKeys()) {
            return new PushRepository.Keys(props.pushPublicKey().trim(), props.pushPrivateKey().trim());
        }
        return repo.loadKeys().orElseGet(() -> {
            repo.saveKeys(generate());               // при гонке нескольких инстансов побеждает первый
            return repo.loadKeys().orElseThrow();
        });
    }

    /** Пара ключей P-256 в формате VAPID: публичный — 65 байт (04||X||Y), приватный — 32 байта, base64url без «=». */
    public static PushRepository.Keys generate() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
            g.initialize(new ECGenParameterSpec("secp256r1"));
            KeyPair kp = g.generateKeyPair();
            ECPublicKey pub = (ECPublicKey) kp.getPublic();
            ECPrivateKey priv = (ECPrivateKey) kp.getPrivate();

            byte[] point = new byte[65];
            point[0] = 0x04;
            System.arraycopy(unsigned32(pub.getW().getAffineX()), 0, point, 1, 32);
            System.arraycopy(unsigned32(pub.getW().getAffineY()), 0, point, 33, 32);

            Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
            return new PushRepository.Keys(enc.encodeToString(point), enc.encodeToString(unsigned32(priv.getS())));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Не удалось создать VAPID-ключи", e);
        }
    }

    private static byte[] unsigned32(BigInteger v) {
        byte[] b = v.toByteArray();
        if (b.length == 32) return b;
        if (b.length > 32) return Arrays.copyOfRange(b, b.length - 32, b.length);   // ведущий нулевой байт знака
        byte[] out = new byte[32];
        System.arraycopy(b, 0, out, 32 - b.length, b.length);
        return out;
    }
}
