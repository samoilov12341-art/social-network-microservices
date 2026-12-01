package com.example.dialog.exeption;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class BadRequest extends DialogException {
    public BadRequest(CodeError code) {
        super(HttpStatus.BAD_REQUEST, code);
    }
}
