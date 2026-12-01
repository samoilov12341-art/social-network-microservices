package com.friendships.kafka.consumer;

import com.friendships.service.FriendService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.UserDeletedEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountConsumerService {

    private final FriendService friendService;

    @KafkaListener(
            topics = "user-deleted",
            groupId = "mc-friend",
            containerFactory = "dialogDeletedKafkaListenerContainerFactory"
    )
    public void handleAccountDeleted(UserDeletedEvent event) {
        if (event == null || event.userId() == null) {
            log.info("Invalid account event: {}", event);
            return;
        }
        log.info("Account {} deleted", event.userId());
        friendService.deleteForEveryone(event.userId());
    }
}
