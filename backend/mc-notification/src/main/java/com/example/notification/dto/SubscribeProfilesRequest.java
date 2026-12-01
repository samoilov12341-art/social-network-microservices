package com.example.notification.dto;

import java.util.List;
import java.util.UUID;

public record SubscribeProfilesRequest(
        List<UUID> profileIds
) {}
