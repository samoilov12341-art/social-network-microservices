package com.socialnetwork.mc_account.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class BadRequest extends AccountException {
    public BadRequest(CodeError code) {
        super(HttpStatus.BAD_REQUEST, code);
    }
}
