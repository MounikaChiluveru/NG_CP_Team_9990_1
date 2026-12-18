package com.kindlink.controller;

import com.kindlink.dto.AssistantDtos.AssistantQueryRequest;
import com.kindlink.dto.AssistantDtos.AssistantResponse;
import com.kindlink.entity.User;
import com.kindlink.service.AssistantService;
import com.kindlink.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistantService;
    private final AuthService authService;

    public AssistantController(AssistantService assistantService, AuthService authService) {
        this.assistantService = assistantService;
        this.authService = authService;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        boolean configured = assistantService.isAiConfigured();
        return ResponseEntity.ok(Map.of(
                "aiConfigured", configured,
                "mode", configured ? "AI" : "FAQ_FALLBACK"
        ));
    }

    @PostMapping("/ask")
    public ResponseEntity<AssistantResponse> ask(
            @Valid @RequestBody AssistantQueryRequest request,
            Authentication auth) {
        User user = auth != null ? authService.getUserByEmail(auth.getName()) : null;
        return ResponseEntity.ok(assistantService.ask(request.getQuestion(), user));
    }
}
