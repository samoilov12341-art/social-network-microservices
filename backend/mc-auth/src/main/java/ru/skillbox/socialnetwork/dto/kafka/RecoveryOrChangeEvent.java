package ru.skillbox.socialnetwork.dto.kafka;

import ru.skillbox.socialnetwork.common.kafka.enums.RecoveryEventType;

public record RecoveryOrChangeEvent(
        String email,
        String link,
        RecoveryEventType type
) {
}
