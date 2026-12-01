package ru.skillbox.socialnetwork.post.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class PostException extends RuntimeException {

    private final HttpStatus status;
    private final CodeError code;

    public PostException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
