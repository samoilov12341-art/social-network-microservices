package com.example.notification.repository;

import com.example.notification.entity.NotificationSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationSettingsRepository extends JpaRepository<NotificationSettingsEntity, UUID> {

    @Query("""
    SELECT n
    FROM NotificationSettingsEntity n
    WHERE n.userId IN :receivers
    """)
    List<NotificationSettingsEntity> findAllSettingsInUsers(@Param("receivers") List<UUID> receivers);

    Optional<NotificationSettingsEntity> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}
