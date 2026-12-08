package com.zapas.service;

import com.zapas.config.AppProperties;
import com.zapas.repo.PushRepository;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Реальная отправка через библиотеку web-push (VAPID + шифрование полезной нагрузки). */
@Component
public class WebPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(WebPushSender.class);

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private final PushKeys keys;
    private final AppProperties props;
    private volatile PushService service;

    public WebPushSender(PushKeys keys, AppProperties props) {
        this.keys = keys;
        this.props = props;
    }

    @Override
    public Result send(PushRepository.Sub s, String payloadJson) {
        try {
            Notification n = new Notification(s.endpoint(), s.p256dh(), s.auth(),
                    payloadJson.getBytes(StandardCharsets.UTF_8));
            HttpResponse r = service().send(n);
            int code = r.getStatusLine().getStatusCode();
            if (code >= 200 && code < 300) return Result.OK;
            if (code == 404 || code == 410) return Result.GONE;   // подписка отозвана
            log.warn("Push-сервис ответил {} для {}", code, host(s.endpoint()));
            return Result.FAILED;
        } catch (Exception e) {
            log.warn("Не удалось отправить push на {}: {}", host(s.endpoint()), e.toString());
            return Result.FAILED;
        }
    }

    private PushService service() throws Exception {
        PushService p = service;
        if (p == null) {
            PushRepository.Keys k = keys.get();
            p = new PushService(k.publicKey(), k.privateKey(), props.pushSubjectOrDefault());
            service = p;
        }
        return p;
    }

    private static String host(String endpoint) {
        try {
            return java.net.URI.create(endpoint).getHost();
        } catch (RuntimeException e) {
            return "?";
        }
    }
}
