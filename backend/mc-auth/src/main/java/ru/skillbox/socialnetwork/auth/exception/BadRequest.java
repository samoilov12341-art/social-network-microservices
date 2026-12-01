package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class BadRequest extends AuthException {
    public BadRequest(CodeError code) {
        super(HttpStatus.BAD_REQUEST, code);
    }
}
