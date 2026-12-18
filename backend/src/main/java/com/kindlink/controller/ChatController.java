package com.kindlink.controller;

import com.kindlink.dto.ChatDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final AuthService authService;

    public ChatController(ChatService chatService, AuthService authService) {
        this.chatService = chatService;
        this.authService = authService;
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationSummaryDto>> getConversations(Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(chatService.getConversations(me));
    }

    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<ConversationSummaryDto> getPartnerInfo(@PathVariable Long partnerId, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(chatService.getPartnerHeader(me, partnerId));
    }

    @GetMapping("/messages/{partnerId}")
    public ResponseEntity<List<ChatMessageResponse>> getMessages(@PathVariable Long partnerId, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(chatService.getConversationWith(me, partnerId));
    }

    @PostMapping(value = "/messages/{partnerId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatMessageResponse> sendJson(
            @PathVariable Long partnerId,
            Authentication auth,
            @Valid @RequestBody SendMessageRequest request) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(chatService.sendMessage(me, partnerId, request, null));
    }

    @PostMapping(value = "/messages/{partnerId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ChatMessageResponse> sendMultipart(
            @PathVariable Long partnerId,
            Authentication auth,
            @RequestPart(value = "data", required = false) @Valid SendMessageRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(chatService.sendMessage(me, partnerId, request, image));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(Map.of("count", chatService.getUnreadCount(me.getId())));
    }

    @PostMapping("/block/{userId}")
    public ResponseEntity<Map<String, String>> blockUser(@PathVariable Long userId, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        chatService.blockUser(me, userId);
        return ResponseEntity.ok(Map.of("message", "User blocked."));
    }

    @DeleteMapping("/block/{userId}")
    public ResponseEntity<Map<String, String>> unblockUser(@PathVariable Long userId, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        chatService.unblockUser(me, userId);
        return ResponseEntity.ok(Map.of("message", "User unblocked."));
    }
}
