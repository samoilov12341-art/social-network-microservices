package ru.skillbox.socialnetwork.auth.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class AuthException extends RuntimeException {

    private final HttpStatus status;
    private final CodeError code;

    public AuthException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
