package ru.skillbox.socialnetwork.auth.mapper.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.auth.entity.User;
import ru.skillbox.socialnetwork.auth.mapper.UserMapper;
import ru.skillbox.socialnetwork.common.dto.RegistrationDto;

@Component
@RequiredArgsConstructor
public class UserMapperImpl implements UserMapper {

    private final PasswordEncoder passwordEncoder;

    @Override
    public User toEntity(RegistrationDto dto) {
        return User.builder()
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword1()))
                .build();
    }
}