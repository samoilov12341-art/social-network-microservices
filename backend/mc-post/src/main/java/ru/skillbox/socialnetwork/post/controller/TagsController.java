package ru.skillbox.socialnetwork.post.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.TagDto;
import ru.skillbox.socialnetwork.post.service.PostService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tag")
@RequiredArgsConstructor
public class TagsController {

    private final PostService postService;

    @GetMapping
    public ResponseEntity<List<TagDto>> getTag(@RequestParam("name") String name) {
        return ResponseEntity.ok(postService.findTagByName(name));
    }
}
