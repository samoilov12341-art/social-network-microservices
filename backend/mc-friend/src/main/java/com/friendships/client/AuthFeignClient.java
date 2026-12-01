package com.friendships.client;

import com.friendships.configuration.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;


@FeignClient(name = "mc-auth", configuration = FeignConfig.class)
public interface AuthFeignClient {

    @GetMapping("/api/v1/auth/validate")
    Boolean validateToken(@RequestHeader("Authorization") String authorizationHeader);
}
