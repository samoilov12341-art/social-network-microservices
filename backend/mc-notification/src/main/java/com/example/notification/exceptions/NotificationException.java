package com.example.notification.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class NotificationException extends RuntimeException {

    private final HttpStatus status;
    private final CodeError code;

    public NotificationException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
