package ru.skillbox.socialnetwork.post.model.request;

import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class PostsSearchRequest {

    private List<String> ids;
    private List<String> accountIds;
    private List<String> blockedIds;
    private Boolean isBlocked;
    private UUID authorId;
    private String title;
    private String postText;
    private Boolean withFriends;
    private Boolean isDeleted;
    private List<String> tags;
}
