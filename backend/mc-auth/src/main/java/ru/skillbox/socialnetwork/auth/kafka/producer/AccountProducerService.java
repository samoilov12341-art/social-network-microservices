package ru.skillbox.socialnetwork.auth.kafka.producer;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.UserChangeEvent;
import ru.skillbox.socialnetwork.common.kafka.UserRegisteredEvent;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendUserRegistered(UUID userId, String email, String firstName, String lastName) {
        UserRegisteredEvent event = new UserRegisteredEvent(
                userId,
                email,
                firstName,
                lastName);
        kafkaTemplate.send("user-registered", userId.toString(), event);
    }

    public void sendUserChanged(UUID userId, String email) {
        UserChangeEvent event = new UserChangeEvent(
                userId,
                email);
        kafkaTemplate.send("user-changed", userId.toString(), event);
    }
}
