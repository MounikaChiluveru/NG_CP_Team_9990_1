package com.kindlink.controller;

import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.CommunityFeedService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/community")
public class CommunityFeedController {

    private final CommunityFeedService feedService;
    private final AuthService authService;

    public CommunityFeedController(CommunityFeedService feedService, AuthService authService) {
        this.feedService = feedService;
        this.authService = authService;
    }

    @GetMapping("/posts")
    public ResponseEntity<List<Map<String, Object>>> getPosts() {
        return ResponseEntity.ok(feedService.getPublicPosts());
    }

    @PostMapping("/posts")
    public ResponseEntity<Map<String, Object>> createPost(
            Authentication auth,
            @RequestBody Map<String, String> body) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(feedService.createPost(
                user,
                body.get("category"),
                body.get("title"),
                body.get("content")
        ));
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Map<String, String>> deletePost(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        feedService.deletePost(id, user);
        return ResponseEntity.ok(Map.of("message", "Post removed."));
    }

    @GetMapping("/impact")
    public ResponseEntity<Map<String, Object>> getImpact() {
        return ResponseEntity.ok(feedService.getVerifiedImpact());
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<List<Map<String, Object>>> myBookmarks(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(feedService.getMyBookmarks(user.getId()));
    }

    @PostMapping("/bookmarks/toggle")
    public ResponseEntity<Map<String, Object>> toggleBookmark(
            Authentication auth,
            @RequestBody Map<String, Object> body) {
        User user = authService.getUserByEmail(auth.getName());
        String type = String.valueOf(body.getOrDefault("listingType", ""));
        Long listingId = Long.valueOf(String.valueOf(body.get("listingId")));
        return ResponseEntity.ok(feedService.toggleBookmark(user, type, listingId));
    }
}
