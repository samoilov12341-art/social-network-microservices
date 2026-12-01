package ru.skillbox.socialnetwork.common.kafka;

import java.util.UUID;

public record UserBlockedEvent(UUID userId,
                               String email,
                               String reason)
{}
