package com.socialnetwork.mc_account.kafka.consumer;

import com.socialnetwork.mc_account.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.UserChangeEvent;
import ru.skillbox.socialnetwork.common.kafka.UserRegisteredEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountConsumerService {

    private final AccountService accountService;

    @KafkaListener(
            topics = "user-registered",
            groupId = "mc-account",
            containerFactory = "userRegisteredKafkaListenerContainerFactory"
    )
    public void handleUserRegistered(UserRegisteredEvent event) {
        log.info("Received user registered event for userId: {}",
                event == null ? null : event.userId());

        accountService.handleUserRegistered(event);
    }

    @KafkaListener(
            topics = "user-changed",
            groupId = "mc-account",
            containerFactory = "userChangeKafkaListenerContainerFactory"
    )
    public void handleUserChanged(UserChangeEvent event) {
        log.info("Received user change event for userId: {}",
                event == null ? null : event.userId());

        accountService.handleUserChanged(event);
    }
}