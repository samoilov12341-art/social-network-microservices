package com.example.dialog.client;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.UUID;

@FeignClient(name = "mc-account")
public interface AccountFeignClient {

    @GetMapping("/api/v1/account/isDeleted/{id}")
    Boolean accountIsDeleted(
            @PathVariable("id") UUID userId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    );
}
