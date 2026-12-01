package com.friendships.kafka.producer;

import com.friendships.kafka.topics.KafkaTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.FriendEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendFriendEvent(FriendEvent event) {
        log.info("Sending friend event to Kafka: {}", event);
        kafkaTemplate.send(KafkaTopics.FRIEND_EVENTS, event);
    }
}


