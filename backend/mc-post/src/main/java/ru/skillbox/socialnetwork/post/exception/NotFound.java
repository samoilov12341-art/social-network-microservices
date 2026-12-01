package ru.skillbox.socialnetwork.post.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class NotFound extends PostException {
    public NotFound(CodeError code) {
        super(HttpStatus.NOT_FOUND, code);
    }
}
