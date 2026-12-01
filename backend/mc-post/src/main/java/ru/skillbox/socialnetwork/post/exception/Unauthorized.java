package ru.skillbox.socialnetwork.post.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Unauthorized extends PostException {
    public Unauthorized(CodeError code) {
        super(HttpStatus.UNAUTHORIZED, code);
    }
}
