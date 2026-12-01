package ru.skillbox.socialnetwork.auth.mapper;

import ru.skillbox.socialnetwork.auth.entity.User;
import ru.skillbox.socialnetwork.common.dto.RegistrationDto;

public interface UserMapper {

    User toEntity(RegistrationDto dto);
}
