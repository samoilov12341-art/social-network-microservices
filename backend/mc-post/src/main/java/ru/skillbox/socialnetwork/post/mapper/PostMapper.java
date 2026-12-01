package ru.skillbox.socialnetwork.post.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.post.entity.Post;
import ru.skillbox.socialnetwork.post.model.dto.PostInfo;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Component
@RequiredArgsConstructor
public class PostMapper {

    public Post toEntity(PostDto request, UUID authorId) {
        if (request == null) {
            return null;
        }
        return Post.builder()
                .authorId(authorId)
                .title(request.getTitle())
                .postText(request.getPostText())
                .tags(tagsToStrings(request.getTags()))
                .imagePath(request.getImagePath())
                .publishDate(request.getPublishDate() == null
                        ? null
                        : request.getPublishDate().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime())
                .build();
    }

    public PostDto toDto(Post entity, PostInfo postInfo) {
        if (entity == null || postInfo == null) {
            return null;
        }
        PostDto dto = new PostDto();
        dto.setId(entity.getId());
        dto.setAuthorId(entity.getAuthorId());
        dto.setTitle(entity.getTitle());
        dto.setPostText(entity.getPostText());
        dto.setIsDeleted(entity.getIsDeleted());
        dto.setTime(createOffsetDateTime(entity.getCreatedAt()));

        if (entity.getUpdateAt() != null) {
            dto.setTimeChanged(createOffsetDateTime(entity.getUpdateAt()));
        }

        dto.setType(PostDto.TypeEnum.POSTED);
        dto.setIsBlocked(false); //заглушка
        dto.setCommentsCount(postInfo.getCommentsCount());
        dto.setTags(entity.getTags() == null
                        ? Collections.emptyList()
                        : entity.getTags().stream()
                            .map(name -> {
                                TagDto tag = new TagDto();
                                tag.setName(name);
                                return tag;
                            })
                            .toList()
        );
        dto.setLikeAmount(postInfo.getLikeCount());
        dto.setMyReaction(postInfo.getMyReactionType() == null
                ? null
                : postInfo.getMyReactionType().name());
        dto.setMyLike(postInfo.getMyLike());
        dto.setImagePath(entity.getImagePath());
        dto.setPublishDate(entity.getPublishDate() == null
                ? null
                : createOffsetDateTime(entity.getPublishDate()));
        dto.setReactionType(postInfo.getReactionsInfo());

        return dto;
    }

    public List<String> tagsToStrings(List<TagDto> tags) {
        return tags == null ? Collections.emptyList() : tags.stream()
                    .map(TagDto::getName)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(name -> !name.isBlank())
                    .distinct()
                    .toList();
    }

    public PagePostDto toPagePostDto(Page<Post> postPage, Map<UUID, PostInfo> postInfoById) {
        PagePostDto dto = new PagePostDto();
        PageableObject pageableObject = toPageableObject(postPage.getPageable());

        List<PostDto> postsDto = postPage.getContent()
                .stream()
                .map(post -> toDto(post, postInfoById.get(post.getId())))
                .toList();

        dto.setContent(postsDto);
        dto.setTotalElements(postPage.getTotalElements());
        dto.setTotalPages(postPage.getTotalPages());
        dto.setFirst(postPage.isFirst());
        dto.setLast(postPage.isLast());
        dto.setNumber(postPage.getNumber());
        dto.setSize(postPage.getSize());
        dto.setSort(pageableObject.getSort());
        dto.setNumberOfElements(postPage.getNumberOfElements());
        dto.setPageable(pageableObject);
        dto.setEmpty(postPage.getContent().isEmpty());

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
