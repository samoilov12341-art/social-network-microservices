package ru.skillbox.socialnetwork.common.kafka;

import java.util.UUID;

public record UserChangeEvent(UUID userId,
                              String email) {
}
