package ru.skillbox.socialnetwork.post.model.request;

import lombok.Data;

import java.util.UUID;

@Data
public class CommentSearchRequest {

    private UUID postId;
    private UUID parentCommentId;
    private Long likeAmount;
    private Long commentsCount;
    private Boolean isBlocked;
    private Boolean isDeleted;
    private Boolean myLike;
    private String commentText;
    private String imagePath;
    private String commentType;
}
