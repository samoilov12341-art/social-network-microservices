package com.example.notification.exceptions;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class NotFound extends NotificationException {
    public NotFound(CodeError code) {
        super(HttpStatus.NOT_FOUND, code);
    }
}
