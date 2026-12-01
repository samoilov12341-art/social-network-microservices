package ru.skillbox.socialnetwork.auth.kafka.consumer;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.auth.service.AuthService;
import ru.skillbox.socialnetwork.common.kafka.UserDeletedEvent;

@Service
@RequiredArgsConstructor
public class AccountConsumerService {

    private final AuthService authService;

    @KafkaListener(
            topics = "user-deleted",
            groupId = "mc-auth",
            containerFactory = "userDeletedEventConcurrentKafkaListenerContainerFactory")
    public void handleUserDeleted(UserDeletedEvent event) {
        authService.deleteUser(event.userId());
    }
}
