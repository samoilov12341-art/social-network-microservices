package ru.skillbox.socialnetwork.post.kafka.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.UserDeletedEvent;
import ru.skillbox.socialnetwork.post.service.PostService;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountConsumerService {

    private final PostService postService;

    @KafkaListener(
            topics = "user-deleted",
            groupId = "post_id",
            containerFactory = "dialogDeletedKafkaListenerContainerFactory"
    )
    public void handleAccountDeleted(UserDeletedEvent event) {
        if (event == null || event.userId() == null) {
            log.info("Invalid account event: {}", event);
            return;
        }
        log.info("Account {} deleted", event.userId());
        postService.deleteAllPost(event.userId());
    }
}
