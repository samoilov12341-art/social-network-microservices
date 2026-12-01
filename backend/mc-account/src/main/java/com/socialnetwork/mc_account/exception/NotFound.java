package com.socialnetwork.mc_account.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class NotFound extends AccountException {
    public NotFound(CodeError code) {
        super(HttpStatus.NOT_FOUND, code);
    }
}
