package com.example.notification.kafka.producer;


import com.example.notification.kafka.topics.KafkaTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.DialogEvent;
import ru.skillbox.socialnetwork.common.kafka.FriendEvent;
import ru.skillbox.socialnetwork.common.kafka.PostEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendMessageEvent(DialogEvent event) {
        log.info("Send message event: {}", event);
        kafkaTemplate.send(KafkaTopics.DIALOG_EVENTS, event);
    }

    public void sendFriendEvent(FriendEvent event) {
        log.info("Send friend event: {}", event);
        kafkaTemplate.send(KafkaTopics.FRIEND_EVENTS, event);
    }

    public void sendPostEvent(PostEvent event) {
        log.info("Send post event: {}", event);
        kafkaTemplate.send(KafkaTopics.POST_EVENTS, event);
    }
}
