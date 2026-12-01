package ru.skillbox.socialnetwork.post.mapper;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.CommentDto;
import ru.skillbox.socialnetwork.common.dto.PageCommentDto;
import ru.skillbox.socialnetwork.common.dto.PageableObject;
import ru.skillbox.socialnetwork.common.dto.SortObject;
import ru.skillbox.socialnetwork.post.entity.Comment;
import ru.skillbox.socialnetwork.post.model.dto.CommentInfo;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class CommentMapper {

    public Comment toEntity(CommentDto dto, UUID postId, UUID userId) {
        if (dto == null) {
            return null;
        }
        return Comment.builder()
                .authorId(userId)
                .postId(postId)
                .parentCommentId(dto.getParentId())
                .commentText(dto.getCommentText())
                .build();
    }

    public CommentDto toDto(Comment entity, CommentInfo commentInfo) {
        if (entity == null || commentInfo == null) {
            return new CommentDto();
        }
        CommentDto dto = new CommentDto();
        dto.setId(entity.getId());
        dto.setAuthorId(entity.getAuthorId());
        dto.setParentId(entity.getParentCommentId());
        dto.setPostId(entity.getPostId());
        dto.setCommentText(entity.getCommentText());
        dto.setIsDeleted(entity.getIsDeleted());
        dto.setIsBlocked(false);//заглушка
        dto.setTime(createOffsetDateTime(entity.getCreatedAt()));
        dto.setMyLike(commentInfo.getMyLike());

        dto.setCommentsCount(commentInfo.getCommentsCount());
        dto.setCommentType(entity.getParentCommentId() == null
                ? CommentDto.CommentTypeEnum.POST
                : CommentDto.CommentTypeEnum.COMMENT);
        dto.setImagePath(commentInfo.getImagePath());
        dto.setLikeAmount(commentInfo.getLikeAmount());
        dto.setTimeChanged(entity.getUpdateAt() == null
                ? null
                : createOffsetDateTime(entity.getUpdateAt()));

        return dto;
    }

    public PageCommentDto toPageCommentDto(Page<Comment> commentPage, Map<UUID, CommentInfo> commentInfoById) {
        PageCommentDto dto = new PageCommentDto();
        PageableObject pageableObject = toPageableObject(commentPage.getPageable());

        List<CommentDto> commentsDto = commentPage.getContent()
                .stream()
                .map(comment -> toDto(comment, commentInfoById.get(comment.getId())))
                .toList();

        dto.setContent(commentsDto);
        dto.setTotalElements(commentPage.getTotalElements());
        dto.setTotalPages(commentPage.getTotalPages());
        dto.setFirst(commentPage.isFirst());
        dto.setLast(commentPage.isLast());
        dto.setNumber(commentPage.getNumber());
        dto.setSize(commentPage.getSize());
        dto.setSort(pageableObject.getSort());
        dto.setNumberOfElements(commentPage.getNumberOfElements());
        dto.setPageable(pageableObject);
        dto.setEmpty(commentPage.getContent().isEmpty());

        return dto;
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

    private OffsetDateTime createOffsetDateTime(LocalDateTime time) {
        if (time == null) {
            return null;
        }

        ZoneOffset apiOffset = ZoneOffset.ofHours(3);
        return time.atOffset(ZoneOffset.UTC).withOffsetSameInstant(apiOffset);
    }
}
