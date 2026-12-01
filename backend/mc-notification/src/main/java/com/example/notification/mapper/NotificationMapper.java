package com.example.notification.mapper;

import com.example.notification.entity.NotificationEntity;
import ru.skillbox.socialnetwork.common.dto.NotificationDataRs;

import java.time.ZoneOffset;

public class NotificationMapper {

    public static NotificationDataRs toDataRs(NotificationEntity entity) {
        NotificationDataRs rs = new NotificationDataRs();

        rs.setId(entity.getId());
        rs.setAuthorId(entity.getAuthorId());
        rs.setContent(entity.getContent());
        rs.setNotificationType(NotificationDataRs.NotificationTypeEnum.fromValue(entity.getNotificationType().name()));
        rs.setSentTime(entity.getCreatedAt().atOffset(ZoneOffset.UTC));
        rs.setIsRead(entity.getIsRead());
        rs.setTargetId(entity.getTargetId());

        return rs;
    }
}
