package com.friendships.specifications;

import com.friendships.entity.FriendShip;
import com.friendships.security.SecurityUtils;
import org.springframework.data.jpa.domain.Specification;
import ru.skillbox.socialnetwork.common.dto.FriendDto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class FriendSpecification {

    private static final String SRC_PERSON_ID_FIELD = "srcPersonId";
    private static final String DST_PERSON_ID_FIELD = "dstPersonId";
    private static final String STATUS_CODE_FIELD = "statusCode";

    public static Specification<FriendShip> hasSrcPersonId(UUID srcPersonId) {
        return ((root, query, criteriaBuilder) ->
            srcPersonId == null
                    ? null
                    : criteriaBuilder.equal(root.get(SRC_PERSON_ID_FIELD), srcPersonId)
        );
    }

    public static Specification<FriendShip> hasStatusCode(FriendDto.StatusCodeEnum status) {
        return ((root, query, criteriaBuilder) ->
                status == null
                        ? null
                        : criteriaBuilder.equal(root.get(STATUS_CODE_FIELD), status)
        );
    }

    public static Specification<FriendShip> dstPersonIdIn(List<UUID> ids) {
        return ((root, query, criteriaBuilder) ->
                ids == null || ids.isEmpty()
                        ? null
                        : root.get(DST_PERSON_ID_FIELD).in(ids));
    }

    public static Specification<FriendShip> build(UUID currentUserId, List<UUID> ids, FriendDto.StatusCodeEnum status) {

        List<Specification<FriendShip>> specifications = new ArrayList<>();

        if (currentUserId != null) {
            specifications.add(hasSrcPersonId(currentUserId));
        }
        if (ids != null && !ids.isEmpty()) {
            specifications.add(dstPersonIdIn(ids));
        }
        if (status != null) {
            specifications.add(hasStatusCode(status));
        }

        return specifications.stream()
                .reduce(Specification::and)
                .orElse(null);
    }
}
