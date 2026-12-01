package com.friendships.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.skillbox.socialnetwork.common.dto.FriendDto;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "friend_ships",
        uniqueConstraints = @UniqueConstraint(columnNames = {"src_person_id", "dst_person_id"})
)
public class FriendShip {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "src_person_id", nullable = false)
    private UUID srcPersonId; //accountId

    @Column(name = "dst_person_id", nullable = false)
    private UUID dstPersonId;  //friendAccountId

    @Enumerated(EnumType.STRING)
    @Column(name = "status_code", nullable = false)
    private FriendDto.StatusCodeEnum statusCode;

}
