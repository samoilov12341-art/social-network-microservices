package com.example.notification.controller;

import com.example.notification.dto.ProfileSubscriptionResponse;
import com.example.notification.dto.SubscribeProfilesRequest;
import com.example.notification.sse.SseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationStreamController {

    private final SseService sseService;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return sseService.openSession();
    }

    @PostMapping("/profiles/{profileId}/subscribe")
    public UUID subscribeToProfile(@PathVariable("profileId") UUID profileId) {
        return sseService.subscribeToProfile(profileId);
    }

    @PostMapping("/profiles/subscribe")
    public List<ProfileSubscriptionResponse> subscribeToProfiles(
            @RequestBody SubscribeProfilesRequest request) {
        return sseService.subscribeToProfiles(request.profileIds());
    }

    @DeleteMapping("/profiles/{profileId}/subscribe/{subscriptionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribeFromProfile(
            @PathVariable UUID profileId,
            @PathVariable UUID subscriptionId
    ) {
        sseService.unsubscribeFromProfile(profileId, subscriptionId);
    }
}
