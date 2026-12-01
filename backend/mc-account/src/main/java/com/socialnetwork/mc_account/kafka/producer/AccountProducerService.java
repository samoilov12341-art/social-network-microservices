package com.socialnetwork.mc_account.kafka.producer;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.UserDeletedEvent;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendUserDelete(UUID userId, String email) {
        UserDeletedEvent event = new UserDeletedEvent(
                userId,
                email);
        kafkaTemplate.send("user-deleted", userId.toString(), event);
    }
}
