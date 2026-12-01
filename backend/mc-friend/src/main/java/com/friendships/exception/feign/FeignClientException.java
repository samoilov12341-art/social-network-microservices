package com.friendships.exception.feign;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class FeignClientException extends RuntimeException {

    private final HttpStatus status;

    public FeignClientException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}
