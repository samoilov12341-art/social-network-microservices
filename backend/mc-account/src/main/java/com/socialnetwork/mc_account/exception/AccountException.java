package com.socialnetwork.mc_account.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

@Getter
public class AccountException extends RuntimeException {

    private final HttpStatus status;
    private final CodeError code;

    public AccountException(HttpStatus status, CodeError code) {
        this.status = status;
        this.code = code;
    }
}
