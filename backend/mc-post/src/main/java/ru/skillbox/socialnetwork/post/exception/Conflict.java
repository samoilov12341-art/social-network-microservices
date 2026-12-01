package ru.skillbox.socialnetwork.post.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Conflict extends PostException {
    public Conflict(CodeError code) {
        super(HttpStatus.CONFLICT, code);
    }
}
