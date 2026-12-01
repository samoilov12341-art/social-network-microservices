package ru.skillbox.socialnetwork.post.kafka.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.CommentEvent;
import ru.skillbox.socialnetwork.common.kafka.PostEvent;

import java.util.concurrent.ExecutionException;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationProducerService {

    private static final String POST_TOPIC = "post-events";
    private static final String COMMENT_TOPIC = "comment-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendPostEvent(PostEvent event) {
        sendAndWait(POST_TOPIC, event.postId().toString(), event);
    }

    public void sendCommentEvent(CommentEvent event) {
        sendAndWait(COMMENT_TOPIC, event.postId().toString(), event);
    }

    private void sendAndWait(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, event).get();
            log.debug("Kafka event successfully delivered. Topic={}, key={}", topic, key);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Interrupted while waiting for Kafka confirmation. Topic=" + topic, e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "Kafka delivery failed. Topic=" + topic, e.getCause() != null ? e.getCause() : e);
        }
    }
}
