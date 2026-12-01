package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Unauthorized extends AuthException {
    public Unauthorized(CodeError code) {
        super(HttpStatus.UNAUTHORIZED, code);
    }
}
