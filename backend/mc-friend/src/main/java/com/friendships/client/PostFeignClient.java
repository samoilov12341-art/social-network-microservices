package com.friendships.client;

import com.friendships.configuration.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "mc-post", configuration = FeignConfig.class)
public interface PostFeignClient {

    @GetMapping("/api/v1/post")
    List<UUID> getPostsIdsByUsersIds(@RequestBody Long id);

}
