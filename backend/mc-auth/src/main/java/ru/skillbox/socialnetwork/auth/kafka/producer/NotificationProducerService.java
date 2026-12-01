package ru.skillbox.socialnetwork.auth.kafka.producer;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.RecoveryEvent;
import ru.skillbox.socialnetwork.common.kafka.enums.RecoveryEventType;

@Service
@RequiredArgsConstructor
public class NotificationProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendRecoveryOrChangeEvent(String email, String link, RecoveryEventType type) {
        RecoveryEvent event = new RecoveryEvent(
                email,
                type,
                link);
        kafkaTemplate.send("auth-event", event);
    }

    public void sendEmailVerificationEvent(String email, String link) {
        RecoveryEvent event = new RecoveryEvent(
                email,
                RecoveryEventType.EMAIL_VERIFICATION_CONFIRMATION,
                link);
        kafkaTemplate.send("auth-event", event);
    }
}
