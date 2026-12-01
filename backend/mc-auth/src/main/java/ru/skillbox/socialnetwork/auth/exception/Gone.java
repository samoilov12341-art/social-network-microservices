package ru.skillbox.socialnetwork.auth.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Gone extends AuthException {
    public Gone(CodeError code) {
        super(HttpStatus.GONE, code);
    }
}
