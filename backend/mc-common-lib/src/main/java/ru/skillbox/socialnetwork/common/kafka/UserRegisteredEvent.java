package ru.skillbox.socialnetwork.common.kafka;

import java.util.UUID;

public record UserRegisteredEvent(UUID userId,
                                  String email,
                                  String firstName,
                                  String lastName)
{}
