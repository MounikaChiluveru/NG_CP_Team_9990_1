package com.kindlink.controller;

import com.kindlink.dto.SkillDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.SkillExchangeService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/skills")
public class SkillExchangeController {

    private final SkillExchangeService skillService;
    private final AuthService authService;

    public SkillExchangeController(SkillExchangeService skillService, AuthService authService) {
        this.skillService = skillService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<SkillResponse>> listAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String teachingMode,
            Authentication auth) {
        Long viewerId = auth != null ? authService.getUserByEmail(auth.getName()).getId() : null;
        return ResponseEntity.ok(skillService.searchSkills(keyword, category, teachingMode, viewerId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SkillResponse> getOne(@PathVariable Long id, Authentication auth) {
        Long viewerId = auth != null ? authService.getUserByEmail(auth.getName()).getId() : null;
        return ResponseEntity.ok(skillService.getSkillById(id, viewerId));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<SkillResponse>> mySkills(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.getMySkills(user.getId()));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SkillResponse> createSkillJson(
            Authentication auth,
            @Valid @RequestBody CreateSkillRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.createSkill(user, request));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SkillResponse> createSkillMultipart(
            Authentication auth,
            @RequestPart("data") @Valid CreateSkillRequest request,
            @RequestPart(value = "video", required = false) MultipartFile video,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.createSkill(user, request, video, thumbnail));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SkillResponse> updateSkillJson(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody CreateSkillRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.updateSkill(id, user, request, null, null));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SkillResponse> updateSkillMultipart(
            @PathVariable Long id,
            Authentication auth,
            @RequestPart("data") @Valid CreateSkillRequest request,
            @RequestPart(value = "video", required = false) MultipartFile video,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.updateSkill(id, user, request, video, thumbnail));
    }

    @PatchMapping("/{id}/video-visibility")
    public ResponseEntity<SkillResponse> toggleVideoVisibility(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.toggleVideoVisibility(id, user));
    }

    @DeleteMapping("/{id}/video")
    public ResponseEntity<SkillResponse> removeVideo(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.removeVideo(id, user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deactivateSkill(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        skillService.deactivateSkill(id, user);
        return ResponseEntity.ok(Map.of("message", "Skill listing removed."));
    }

    @PostMapping("/{id}/request")
    public ResponseEntity<SkillExchangeResponse> requestSession(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody CreateSkillExchangeRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.requestSession(id, user, request));
    }

    @GetMapping("/exchanges/learning")
    public ResponseEntity<List<SkillExchangeResponse>> myLearning(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.getMyLearningRequests(user.getId()));
    }

    @GetMapping("/exchanges/teaching")
    public ResponseEntity<List<SkillExchangeResponse>> incomingTeaching(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.getIncomingRequests(user.getId()));
    }

    @PostMapping("/exchanges/{exchangeId}/accept")
    public ResponseEntity<SkillExchangeResponse> accept(
            @PathVariable Long exchangeId,
            Authentication auth,
            @RequestBody(required = false) ScheduleSessionRequest scheduleReq) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.acceptRequest(exchangeId, user, scheduleReq));
    }

    @PostMapping("/exchanges/{exchangeId}/reject")
    public ResponseEntity<SkillExchangeResponse> reject(@PathVariable Long exchangeId, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.rejectRequest(exchangeId, user));
    }

    @PostMapping("/exchanges/{exchangeId}/mark-done")
    public ResponseEntity<SkillExchangeResponse> markDone(@PathVariable Long exchangeId, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.markTeacherDone(exchangeId, user));
    }

    @PostMapping("/exchanges/{exchangeId}/confirm")
    public ResponseEntity<SkillExchangeResponse> confirmCompleted(@PathVariable Long exchangeId, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(skillService.confirmCompleted(exchangeId, user));
    }
}
