package com.friendships.mapper.impl;

import com.friendships.dto.WeightedCandidate;
import com.friendships.entity.FriendShip;
import com.friendships.mapper.FriendMapper;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.*;

import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class FriendMapperImpl implements FriendMapper {

    @Override
    public FriendDto toFriendDto(FriendShip fs, AccountDto account) {
        FriendDto friendDto = new FriendDto();
        friendDto.setStatusCode(fs.getStatusCode());
        friendDto.setFriendId(fs.getDstPersonId());
        friendDto.setBirthDate(account.getBirthDate() == null
                ? null
                : account.getBirthDate().atStartOfDay().atOffset(ZoneOffset.UTC));
        friendDto.setCity(account.getCity());
        friendDto.setCountry(account.getCountry());
        friendDto.setFirstName(account.getFirstName());
        friendDto.setLastName(account.getLastName());
        friendDto.setIsOnline(account.getIsOnline());
        friendDto.setPhoto(account.getPhoto());

        return friendDto;
    }

    @Override
    public RecommendationFriendsDto toRecommendationDto(AccountDto account) {
        RecommendationFriendsDto recommendationDto = new RecommendationFriendsDto();
        recommendationDto.setFirstName(account.getFirstName());
        recommendationDto.setLastName(account.getLastName());
        recommendationDto.setCity(account.getCity());
        recommendationDto.setCountry(account.getCountry());
        recommendationDto.setFriendId(account.getId());
        recommendationDto.setPhoto(account.getPhoto());

        return recommendationDto;
    }

    @Override
    public PageFriendDto toPageFriendDto(List<FriendShip> friends, PageAccountDto pageAccountDto) {

        Map<UUID, FriendShip> friendShipMap = friends.isEmpty()
                ? Map.of()
                : friends.stream()
                .collect(Collectors.toMap(FriendShip::getDstPersonId, friend -> friend));

        List<FriendDto> accountDtos = pageAccountDto.getContent() == null
                ? List.of()
                : pageAccountDto.getContent()
                .stream()
                .map(accountDto -> {
                    FriendShip friendShip = friendShipMap.get(accountDto.getId());
                    return toFriendDto(friendShip, accountDto);
                })
                .toList();

        PageFriendDto pageFriendDto = new PageFriendDto();
        pageFriendDto.setTotalElements(pageAccountDto.getTotalElements());
        pageFriendDto.setTotalPages(pageAccountDto.getTotalPages());
        pageFriendDto.setSize(pageAccountDto.getSize());
        pageFriendDto.setContent(accountDtos);
        pageFriendDto.setNumber(pageAccountDto.getNumber());
        pageFriendDto.setSort(pageAccountDto.getSort());
        pageFriendDto.setFirst(pageAccountDto.getFirst());
        pageFriendDto.setLast(pageAccountDto.getLast());
        pageFriendDto.setNumberOfElements(pageAccountDto.getNumberOfElements());
        pageFriendDto.setPageable(pageAccountDto.getPageable());
        pageFriendDto.setEmpty(pageAccountDto.getEmpty());

        return pageFriendDto;
    }

    @Override
    public PageFriendDto toEmptyPageFriendDto(Pageable pageable) {
        SortObject sort = new SortObject();
        sort.setEmpty(pageable.getSort().isEmpty());
        sort.setSorted(pageable.getSort().isSorted());
        sort.setUnsorted(pageable.getSort().isUnsorted());

        PageableObject pageableObject = new PageableObject();
        pageableObject.setOffset(pageable.getOffset());
        pageableObject.setSort(sort);
        pageableObject.setPageSize(pageable.getPageSize());
        pageableObject.setPaged(pageable.isPaged());
        pageableObject.setPageNumber(pageable.getPageNumber());
        pageableObject.setUnpaged(pageable.isUnpaged());

        PageFriendDto pageFriendDto = new PageFriendDto();
        pageFriendDto.setTotalElements(0L);
        pageFriendDto.setTotalPages(0);
        pageFriendDto.setSize(pageable.getPageSize());
        pageFriendDto.setContent(List.of());
        pageFriendDto.setNumber(pageable.getPageNumber());
        pageFriendDto.setSort(sort);
        pageFriendDto.setNumberOfElements(0);
        pageFriendDto.setFirst(pageable.getPageNumber() == 0);
        pageFriendDto.setPageable(pageableObject);
        pageFriendDto.setLast(true);
        pageFriendDto.setEmpty(true);

        return pageFriendDto;
    }

    @Override
    public PageRecommendationFriendsDto toPageRecommendationDto(
            List<WeightedCandidate> page,
            Integer totalElements,
            Pageable pageable) {

        List<RecommendationFriendsDto> recommendationFriends = page.stream()
                .map(candidate -> toRecommendationDto(candidate.account()))
                .toList();
        PageableObject pageableObject = toPageableObject(pageable);

        PageRecommendationFriendsDto pageRecommendationDto = new PageRecommendationFriendsDto();
        pageRecommendationDto.setTotalElements(Long.valueOf(totalElements));

        int totalPages = (int) Math.ceil((double) totalElements / pageable.getPageSize());
        pageRecommendationDto.setTotalPages(totalPages);

        pageRecommendationDto.setSize(pageable.getPageSize());
        pageRecommendationDto.setContent(recommendationFriends);
        pageRecommendationDto.setNumber(pageable.getPageNumber());
        pageRecommendationDto.setSort(pageableObject.getSort());
        pageRecommendationDto.setFirst(pageable.getPageNumber() == 0);
        pageRecommendationDto.setLast(pageable.getPageNumber() >= totalPages - 1);
        pageRecommendationDto.setNumberOfElements(recommendationFriends.size());
        pageRecommendationDto.setPageable(pageableObject);
        pageRecommendationDto.setEmpty(recommendationFriends.isEmpty());

        return pageRecommendationDto;
    }

    private PageableObject toPageableObject(Pageable pageable) {

        Sort sort = pageable.getSort();

        SortObject sortObject = new SortObject();
        sortObject.setEmpty(sort.isEmpty());
        sortObject.setSorted(sort.isSorted());
        sortObject.setUnsorted(sort.isUnsorted());

        PageableObject pageableObject = new PageableObject();
        pageableObject.setOffset(pageable.getOffset());
        pageableObject.setSort(sortObject);
        pageableObject.setPageSize(pageable.getPageSize());
        pageableObject.setPaged(pageable.isPaged());
        pageableObject.setPageNumber(pageable.getPageNumber());
        pageableObject.setUnpaged(pageable.isUnpaged());

        return pageableObject;
    }
}
