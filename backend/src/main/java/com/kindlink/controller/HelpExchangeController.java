package com.kindlink.controller;

import com.kindlink.dto.HelpDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.HelpExchangeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/help-requests")
public class HelpExchangeController {

    private final HelpExchangeService helpService;
    private final AuthService authService;

    public HelpExchangeController(HelpExchangeService helpService, AuthService authService) {
        this.helpService = helpService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<HelpRequestResponse>> listAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority) {
        return ResponseEntity.ok(helpService.search(keyword, category, status, priority));
    }

    @GetMapping("/{id}")
    public ResponseEntity<HelpRequestResponse> getOne(@PathVariable Long id, Authentication auth) {
        Long viewerId = auth != null ? authService.getUserByEmail(auth.getName()).getId() : null;
        return ResponseEntity.ok(helpService.getById(id, viewerId));
    }

    @PostMapping
    public ResponseEntity<HelpRequestResponse> create(
            Authentication auth,
            @Valid @RequestBody CreateHelpRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.createRequest(user, request));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<HelpRequestResponse>> myRequests(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.getMyRequests(user.getId()));
    }

    @GetMapping("/assigned")
    public ResponseEntity<List<HelpRequestResponse>> assignedToMe(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.getAssignedToMe(user.getId()));
    }

    @GetMapping("/my-applications")
    public ResponseEntity<List<VolunteerApplicationResponse>> myApplications(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.getMyApplications(user.getId()));
    }

    @PostMapping("/{id}/apply")
    public ResponseEntity<VolunteerApplicationResponse> apply(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody(required = false) ApplyHelpRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.applyToHelp(id, user, request));
    }

    @PostMapping("/{id}/applications/{appId}/accept")
    public ResponseEntity<HelpRequestResponse> acceptApplication(
            @PathVariable Long id,
            @PathVariable Long appId,
            Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.acceptApplication(id, appId, user));
    }

    @PostMapping("/{id}/applications/{appId}/reject")
    public ResponseEntity<Map<String, String>> rejectApplication(
            @PathVariable Long id,
            @PathVariable Long appId,
            Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        helpService.rejectApplication(id, appId, user);
        return ResponseEntity.ok(Map.of("message", "Application declined."));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<HelpRequestResponse> startProgress(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.startProgress(id, user));
    }

    @PostMapping("/{id}/mark-done")
    public ResponseEntity<HelpRequestResponse> markDone(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.markVolunteerDone(id, user));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<HelpRequestResponse> confirmCompletion(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.confirmCompletion(id, user));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<HelpRequestResponse> cancel(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.cancelRequest(id, user));
    }
}
