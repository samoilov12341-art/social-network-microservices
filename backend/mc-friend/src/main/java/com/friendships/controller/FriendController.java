package com.friendships.controller;

import com.friendships.dto.AccountSearchRequest;
import com.friendships.service.FriendService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.common.kafka.enums.FriendEventType;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/friends")
@RequiredArgsConstructor
public class FriendController {
    private final FriendService friendService;

    @GetMapping
    public ResponseEntity<PageFriendDto> findAllPersons(
            @ModelAttribute AccountSearchRequest request,
            @PageableDefault Pageable pageable,
            @RequestParam(name = "statusCode", required = false) FriendDto.StatusCodeEnum status) {
        return ResponseEntity.ok(friendService.findAllPersonsByFilter(request, pageable, status));
    }

    @GetMapping("/relationshipStatus/{userId}")
    public ResponseEntity<FriendDto.StatusCodeEnum> findFriendShipsById(@PathVariable UUID userId) {
        return ResponseEntity.ok(friendService.findFriendShipsById(userId));
    }

    @GetMapping("/blockedMe")
    public ResponseEntity<Set<UUID>> getUsersWhoBlockedMe() {
        return ResponseEntity.ok(friendService.findIdsBlockedMe());
    }

    @GetMapping("/recommendations")
    public ResponseEntity<PageRecommendationFriendsDto> recommendations(
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(friendService.getRecommendationFriends(pageable));
    }

    @GetMapping("/friendId")
    public ResponseEntity<List<UUID>> friendIds() {
        return ResponseEntity.ok(friendService.getFriends());
    }

    @GetMapping("/friendId/post/{userId}")
    public ResponseEntity<List<UUID>> findFriendsIds(@PathVariable UUID userId) {
        return ResponseEntity.ok(friendService.getAllFriendIdsByUserId(userId));
    }

    @GetMapping("/count")
    public ResponseEntity<Integer> friendRequestCounter() {
        return ResponseEntity.ok(friendService.getCountAllFriends());
    }

    @GetMapping("/blockFriendId")
    public ResponseEntity<List<UUID>> getBlockedFriends() {
        return ResponseEntity.ok(friendService.getBlockedFriends());
    }

    @GetMapping("/checkBlocked/{userId}")
    public ResponseEntity<CheckBlockedDto> getStatusCodeBlocked(@PathVariable UUID userId) {
        return ResponseEntity.ok(friendService.checkBlocked(userId));
    }

    @DeleteMapping("/{uuid}/{type}")
    public ResponseEntity<Message> delete(@PathVariable UUID uuid, @PathVariable FriendEventType type) {
        return ResponseEntity.ok(friendService.deleteFriendById(uuid, type));
    }

    @PutMapping("/{uuid}/approve")
    public ResponseEntity<Message> approve(@PathVariable UUID uuid) {
        return ResponseEntity.ok(friendService.approve(uuid));
    }

    @PutMapping("/block/{uuid}")
    public ResponseEntity<Message> block(@PathVariable UUID uuid) {
        return ResponseEntity.ok(friendService.block(uuid));
    }

    @PutMapping("/unblock/{uuid}")
    public ResponseEntity<Message> unblock(@PathVariable UUID uuid) {
        return ResponseEntity.ok(friendService.unblock(uuid));
    }

    @PostMapping("/{uuid}/request")
    public ResponseEntity<Message> request(@PathVariable UUID uuid) {
        return ResponseEntity.ok(friendService.friendRequest(uuid));
    }

    @PostMapping("/subscribe/{uuid}")
    public ResponseEntity<Message> subscribe(@PathVariable UUID uuid) {
        return ResponseEntity.ok(friendService.subscribe(uuid));
    }
}
