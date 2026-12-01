package ru.skillbox.socialnetwork.common.kafka;

import java.util.UUID;

public record UserDeletedEvent(UUID userId,
                               String email)
{}
