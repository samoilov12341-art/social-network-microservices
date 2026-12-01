package com.example.notification.sse;

import com.example.notification.dto.ProfileSubscriptionResponse;
import com.example.notification.security.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import ru.skillbox.socialnetwork.common.kafka.NotificationEvent;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Slf4j
public class SseService {

    private final SseSessionContainer sessionContainer;

    public SseEmitter openSession() {
        UUID userId = SecurityUtils.getCurrentUserId();

        SseEmitter emitter = new SseEmitter(0L);
        sessionContainer.add(userId, emitter);

        emitter.onCompletion(() -> sessionContainer.remove(userId, emitter));
        emitter.onTimeout(() -> sessionContainer.remove(userId, emitter));
        emitter.onError(error -> sessionContainer.remove(userId, emitter));

        return emitter;
    }

    public void send(UUID userId, NotificationEvent event) {
        Set<SseEmitter> userEmitters = sessionContainer.get(userId);

        if (userEmitters == null) {
            return;
        }

        for (SseEmitter emitter : userEmitters) {
            try {
                emitter.send(SseEmitter.event().name("notification").data(event));
            } catch (IOException e) {
                userEmitters.remove(emitter);
            }
        }
    }

    public UUID subscribeToProfile(UUID profileId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        UUID subscriptionId = UUID.randomUUID();

        sessionContainer.addProfileSubscription(
                profileId,
                subscriptionId,
                userId
        );
        log.info("[SSE PROFILE] User {} subscribed to profile {}", userId, profileId);

        return subscriptionId;
    }

    public List<ProfileSubscriptionResponse> subscribeToProfiles(List<UUID> profileIds) {
        if (profileIds == null || profileIds.isEmpty()) {
            return List.of();
        }

        return profileIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(profileId -> new ProfileSubscriptionResponse(
                        profileId,
                        subscribeToProfile(profileId)
                ))
                .toList();
    }

    public void unsubscribeFromProfile(UUID profileId, UUID subscriptionId) {
        UUID userId = SecurityUtils.getCurrentUserId();

        sessionContainer.removeProfileSubscription(
                profileId,
                subscriptionId,
                userId
        );
        log.info("[SSE PROFILE] User {} unsubscribed from profile {}", userId, profileId);
    }

    public void sendToProfileSubscribers(
            UUID profileId,
            Function<UUID, NotificationEvent> eventFactory
    ) {
        Set<UUID> subscribers =
                sessionContainer.getProfileSubscribers(profileId);

        if (subscribers.isEmpty()) {
            return;
        }

        for (UUID subscriberId : subscribers) {
            NotificationEvent event = eventFactory.apply(subscriberId);
            send(subscriberId, event);
        }
    }
}
