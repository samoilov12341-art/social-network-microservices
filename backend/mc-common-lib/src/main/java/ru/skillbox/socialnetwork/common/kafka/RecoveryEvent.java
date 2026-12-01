package ru.skillbox.socialnetwork.common.kafka;

import ru.skillbox.socialnetwork.common.kafka.enums.RecoveryEventType;

public record RecoveryEvent(String email,
                            RecoveryEventType type,
                            String link)
{}
