package com.example.notification.mapper;

import com.example.notification.entity.NotificationSettingsEntity;
import ru.skillbox.socialnetwork.common.dto.CreateSettingsResponse;
import ru.skillbox.socialnetwork.common.dto.NotificationSettingsDto;
import ru.skillbox.socialnetwork.common.dto.SettingsDto;
import ru.skillbox.socialnetwork.common.dto.SettingsResponse;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static ru.skillbox.socialnetwork.common.dto.SettingsResponse.NotificationTypeEnum.*;


public class NotificationSettingsMapper {

    public static NotificationSettingsDto toDto(NotificationSettingsEntity entity) {

        List<SettingsResponse> data = new ArrayList<>();

        data.add(new SettingsResponse()
                .notificationType(FRIEND_REQUEST)
                .enable(entity.getFriendRequest()));

        data.add(new SettingsResponse()
                .notificationType(FRIEND_BIRTHDAY)
                .enable(entity.getFriendBirthday()));

        data.add(new SettingsResponse()
                .notificationType(POST_COMMENT)
                .enable(entity.getPostComment()));

        data.add(new SettingsResponse()
                .notificationType(COMMENT_COMMENT)
                .enable(entity.getCommentComment()));

        data.add(new SettingsResponse()
                .notificationType(POST)
                .enable(entity.getPost()));

        data.add(new SettingsResponse()
                .notificationType(MESSAGE)
                .enable(entity.getMessage()));

        data.add(new SettingsResponse()
                .notificationType(SEND_EMAIL_MESSAGE)
                .enable(entity.getSendEmailMessage()));

        return new NotificationSettingsDto()
                .userId(entity.getUserId())
                .time(OffsetDateTime.now())
                .data(data);
    }


    public static NotificationSettingsEntity toEntity(UUID userId) {
        return NotificationSettingsEntity.builder()
                .userId(userId)
                .build();
    }

    public static CreateSettingsResponse toCreateResponse(NotificationSettingsEntity entity) {

        CreateSettingsResponse rs = new CreateSettingsResponse();

        rs.setId(entity.getId());
        rs.setUserId(entity.getUserId());

        rs.setFriendRequest(entity.getFriendRequest());
        rs.setFriendBirthday(entity.getFriendBirthday());
        rs.setPostComment(entity.getPostComment());
        rs.setCommentComment(entity.getCommentComment());
        rs.setPost(entity.getPost());
        rs.setMessage(entity.getMessage());
        rs.setSendEmailMessage(entity.getSendEmailMessage());

        return rs;
    }
}
