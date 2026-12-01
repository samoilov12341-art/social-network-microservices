package com.friendships.exception.feign;

import lombok.Data;
import org.springframework.http.HttpStatus;

@Data
public class ErrorFeignResponse {

    private final HttpStatus status;
    private final String message;
}
