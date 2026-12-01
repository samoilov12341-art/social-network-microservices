package ru.skillbox.socialnetwork.post.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.post.model.request.CommentSearchRequest;
import ru.skillbox.socialnetwork.post.model.request.PostsSearchRequest;
import ru.skillbox.socialnetwork.post.service.CommentService;
import ru.skillbox.socialnetwork.post.service.PostService;
import ru.skillbox.socialnetwork.post.service.ReactionService;

import java.util.UUID;


@RestController
@RequestMapping("/api/v1/post")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final CommentService commentService;
    private final ReactionService reactionService;

    @GetMapping
    public ResponseEntity<PagePostDto> findAllPosts(
            @ModelAttribute PostsSearchRequest request,
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(postService.findAllPosts(request, pageable));
    }

    @PutMapping
    public ResponseEntity<Void> updatePost(@RequestBody PostDto postDto) {
        postService.updatePost(postDto);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<Void> createPost(@RequestBody PostDto postDto) {
        postService.createPost(postDto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/{id}/comment/{commentId}")
    public ResponseEntity<Void> updateCommentFromPost(
            @PathVariable UUID id,
            @PathVariable UUID commentId,
            @RequestBody CommentDto commentDto) {
        commentService.updateComment(id, commentId, commentDto);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @DeleteMapping("/{id}/comment/{commentId}")
    public ResponseEntity<Void> deleteCommentFromPost(@PathVariable UUID id, @PathVariable UUID commentId) {
        commentService.deleteComment(id, commentId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<ReactionDto> createReactionInPost(
            @PathVariable UUID postId,
            @RequestBody RequestReactionDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reactionService.createReactionInPost(postId, request));
    }

    @DeleteMapping("/{postId}/like")
    public ResponseEntity<Void> deleteReactionFromPost(@PathVariable UUID postId) {
        reactionService.deleteReactionFromPost(postId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping("/{id}/comment")
    public ResponseEntity<PageCommentDto> findAllCommentsToPost(
            @PathVariable UUID id,
            @ModelAttribute CommentSearchRequest request,
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(commentService.findAllComments(id, request, pageable));
    }

    @PostMapping("/{id}/comment")
    public ResponseEntity<Void> createdCommentInPost(
            @PathVariable UUID id,
            @RequestBody CommentDto commentDto) {
        commentService.createComment(id, commentDto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/{id}/comment/{commentId}/like")
    public ResponseEntity<Void> createdReactionInComment(
            @PathVariable UUID id,
            @PathVariable UUID commentId) {
        reactionService.createdReactionInComment(id, commentId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{id}/comment/{commentId}/like")
    public ResponseEntity<Void> deleteReactionFromComment(
            @PathVariable UUID id,
            @PathVariable UUID commentId) {
        reactionService.deleteReactionFromComment(id, commentId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostDto> getPost(@PathVariable UUID id) {
        return ResponseEntity.ok(postService.getPost(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable UUID id) {
        postService.deletePost(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/comment/{commentId}/subcomment")
    public ResponseEntity<PageCommentDto> findAllSubcomments(
            @PathVariable UUID id,
            @PathVariable UUID commentId,
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(commentService.findAllSubcomments(id, commentId, pageable));
    }
}
