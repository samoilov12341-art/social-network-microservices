package com.friendships.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Unauthorized extends FriendException {
    public Unauthorized(CodeError code) {
        super(HttpStatus.UNAUTHORIZED, code);
    }
}
