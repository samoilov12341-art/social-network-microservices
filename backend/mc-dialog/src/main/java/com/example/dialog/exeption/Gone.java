package com.example.dialog.exeption;

import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

public class Gone extends DialogException {
    public Gone(CodeError code) {
        super(HttpStatus.GONE, code);
    }
}
