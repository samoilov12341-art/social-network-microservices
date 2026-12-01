package com.friendships.dto;

import lombok.Data;
import ru.skillbox.socialnetwork.common.dto.FriendDto;

import java.util.List;
import java.util.UUID;

@Data
public class FriendSearchRequest {

    private List<UUID> ids;
    private FriendDto.StatusCodeEnum status;
}
