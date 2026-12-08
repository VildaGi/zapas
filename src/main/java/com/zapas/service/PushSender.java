package com.zapas.service;

import com.zapas.repo.PushRepository;

/** Отправка одного push-сообщения. Отдельный интерфейс, чтобы логику очереди можно было проверять без сети. */
public interface PushSender {

    enum Result { OK, GONE, FAILED }

    Result send(PushRepository.Sub subscription, String payloadJson);
}
