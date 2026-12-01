package com.example.notification.sse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SseSessionContainer {

    private final Map<UUID, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final Map<UUID, Map<UUID, UUID>> profileSubscriptions = new ConcurrentHashMap<>();

    public void add(UUID userId, SseEmitter emitter) {
        emitters.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet())
                .add(emitter);
    }

    public void remove(UUID userId, SseEmitter emitter) {
        Set<SseEmitter> userEmitters = emitters.get(userId);
        if (userEmitters == null) {
            return;
        }
        userEmitters.remove(emitter);
        if (userEmitters.isEmpty()) {
            emitters.remove(userId);
        }
    }

    public Set<SseEmitter> get(UUID userId) {
        return emitters.get(userId);
    }

    public void addProfileSubscription(
            UUID profileId,
            UUID subscriptionId,
            UUID userId
    ) {
        profileSubscriptions.compute(profileId, (id, subscriptions) -> {
            if (subscriptions == null) {
                subscriptions = new ConcurrentHashMap<>();
            }

            subscriptions.put(subscriptionId, userId);
            return subscriptions;
        });
    }

    public void removeProfileSubscription(
            UUID profileId,
            UUID subscriptionId,
            UUID userId
    ) {
        profileSubscriptions.computeIfPresent(profileId, (id, subscriptions) -> {
            subscriptions.remove(subscriptionId, userId);

            return subscriptions.isEmpty() ? null : subscriptions;
        });
    }

    public Set<UUID> getProfileSubscribers(UUID profileId) {
        Map<UUID, UUID> subscriptions = profileSubscriptions.get(profileId);

        if (subscriptions == null) {
            return Set.of();
        }

        return Set.copyOf(subscriptions.values());
    }
}