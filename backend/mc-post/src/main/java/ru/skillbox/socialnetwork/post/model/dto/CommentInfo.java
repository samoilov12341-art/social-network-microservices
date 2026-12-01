package ru.skillbox.socialnetwork.post.model.dto;

import lombok.Data;

@Data
public class CommentInfo {

    private Long likeAmount;
    private Long commentsCount;
    private Boolean myLike;
    private String imagePath;
}
