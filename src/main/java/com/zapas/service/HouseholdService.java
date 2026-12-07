package com.zapas.service;

import com.zapas.domain.NotFoundException;
import com.zapas.repo.HouseholdRepository;
import com.zapas.repo.SettingsRepository;
import com.zapas.web.Dto;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HouseholdService {

    private final HouseholdRepository households;
    private final SettingsRepository settings;

    public HouseholdService(HouseholdRepository households, SettingsRepository settings) {
        this.households = households;
        this.settings = settings;
    }

    /** Находит домохозяйство пользователя или создаёт «Мой дом». */
    @Transactional
    public UUID ensureFor(UUID userId) {
        households.ensureProfile(userId);
        return households.findByUser(userId).orElseGet(() -> households.create("Мой дом", userId));
    }

    /** Дом, с которым пользователь работает сейчас (активный, а если его нет, самый ранний). */
    @Transactional
    public UUID householdOf(UUID userId) {
        return households.findByUser(userId).orElseGet(() -> ensureFor(userId));
    }

    /** Все дома пользователя для переключателя. Чужие дома подписываются владельцем. */
    @Transactional(readOnly = true)
    public List<Dto.HouseholdRef> refsFor(UUID userId) {
        return households.listForUser(userId).stream()
                .map(h -> new Dto.HouseholdRef(h.id(),
                        h.createdBy().equals(userId) ? h.name() : h.name() + " (" + h.creatorEmail() + ")"))
                .toList();
    }

    /** Переключение дома; только на тот, где пользователь состоит. */
    @Transactional
    public void setActive(UUID userId, UUID householdId) {
        if (householdId == null || !households.isMember(householdId, userId)) {
            throw new NotFoundException("Дом не найден");
        }
        settings.setActiveHousehold(userId, householdId);
    }
}
