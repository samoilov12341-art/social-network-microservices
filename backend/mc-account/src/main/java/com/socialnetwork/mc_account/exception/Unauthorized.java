package com.socialnetwork.mc_account.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Unauthorized extends AccountException {
    public Unauthorized(CodeError code) {
        super(HttpStatus.UNAUTHORIZED, code);
    }
}
