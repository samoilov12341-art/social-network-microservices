package com.socialnetwork.mc_account.security;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "mc-auth")
public interface AuthFeignClient {

    @GetMapping("/api/v1/auth/validate")
    Boolean validate(@RequestHeader("Authorization") String authorizationHeader);
}