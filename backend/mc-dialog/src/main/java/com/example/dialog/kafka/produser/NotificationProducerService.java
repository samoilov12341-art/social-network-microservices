package com.example.dialog.kafka.produser;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.DialogEvent;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendMessageEvent(
            UUID eventId,
            UUID senderId,
            UUID recipientId,
            UUID dialogId,
            UUID messageId,
            String preview,
            LocalDateTime createAt) {

        DialogEvent event = new DialogEvent(
                eventId,
                senderId,
                recipientId,
                dialogId,
                messageId,
                preview,
                createAt);
        kafkaTemplate.send("dialog-events", event);
    }
}
