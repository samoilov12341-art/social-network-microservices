package com.friendships.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class FriendException extends RuntimeException{

    private final HttpStatus status;
    private final CodeError code;

    public FriendException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
