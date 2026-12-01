package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Forbidden extends AuthException {
    public Forbidden(CodeError code) {
        super(HttpStatus.FORBIDDEN, code);
    }
}
