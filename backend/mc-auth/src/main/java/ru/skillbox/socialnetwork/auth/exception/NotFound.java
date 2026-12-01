package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class NotFound extends AuthException {
    public NotFound(CodeError code) {
        super(HttpStatus.NOT_FOUND, code);
    }
}
