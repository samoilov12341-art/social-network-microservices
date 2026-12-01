package com.friendships.mapper;

import com.friendships.dto.WeightedCandidate;
import com.friendships.entity.FriendShip;
import org.springframework.data.domain.Pageable;
import ru.skillbox.socialnetwork.common.dto.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface FriendMapper {

    FriendDto toFriendDto(FriendShip fs, AccountDto account);

    RecommendationFriendsDto toRecommendationDto(AccountDto account);

    PageFriendDto toPageFriendDto(List<FriendShip> friends, PageAccountDto pageAccountDto);

    PageRecommendationFriendsDto toPageRecommendationDto(
            List<WeightedCandidate> page,
            Integer totalElements,
            Pageable pageable);

    PageFriendDto toEmptyPageFriendDto(Pageable pageable);
}
