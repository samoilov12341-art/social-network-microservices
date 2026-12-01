package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Conflict extends AuthException {
    public Conflict(CodeError code) {
        super(HttpStatus.CONFLICT, code);
    }
}
