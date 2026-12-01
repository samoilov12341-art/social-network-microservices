package ru.skillbox.socialnetwork.post.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "mc-friend")
public interface FriendFeignClient {

    @GetMapping("/api/v1/friends/friendId")
    List<UUID> getFriends();

    @GetMapping("/api/v1/friends/friendId/post/{userId}")
    List<UUID> findFriendsIds(@PathVariable UUID userId);
}
