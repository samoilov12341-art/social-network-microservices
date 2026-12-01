package com.example.notification.dto;

import java.util.UUID;

public record ProfileSubscriptionResponse(
        UUID profileId,
        UUID subscriptionId
) {}
