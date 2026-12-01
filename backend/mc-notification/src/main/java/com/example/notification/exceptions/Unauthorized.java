package com.example.notification.exceptions;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Unauthorized extends NotificationException {
    public Unauthorized(CodeError code) {
        super(HttpStatus.UNAUTHORIZED, code);
    }
}
