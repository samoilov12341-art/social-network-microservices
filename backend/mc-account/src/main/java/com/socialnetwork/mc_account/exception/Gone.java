package com.socialnetwork.mc_account.exception;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Gone extends AccountException {
    public Gone(CodeError code) {
        super(HttpStatus.GONE, code);
    }
}
