package com.friendships.dto;

import ru.skillbox.socialnetwork.common.dto.AccountDto;

public record WeightedCandidate(AccountDto account, Integer weight) {
}
