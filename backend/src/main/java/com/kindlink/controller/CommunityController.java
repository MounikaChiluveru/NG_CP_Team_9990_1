package com.kindlink.controller;

import com.kindlink.dto.CommunityDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CommunityController {

    private final NotificationService notificationService;
    private final ReviewAndReportService reviewAndReportService;
    private final AdminAndDashboardService adminService;
    private final AuthService authService;

    public CommunityController(NotificationService notificationService,
                               ReviewAndReportService reviewAndReportService,
                               AdminAndDashboardService adminService,
                               AuthService authService) {
        this.notificationService = notificationService;
        this.reviewAndReportService = reviewAndReportService;
        this.adminService = adminService;
        this.authService = authService;
    }

    @GetMapping("/public/stats")
    public ResponseEntity<AdminStatsResponse> getPublicCommunityStats() {
        return ResponseEntity.ok(adminService.getAdminStats());
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDto>> getCategories(@RequestParam(required = false) String moduleType) {
        return ResponseEntity.ok(adminService.getCategories(moduleType));
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> getNotifications(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(notificationService.getUserNotifications(user.getId()));
    }

    @GetMapping("/notifications/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(Map.of("count", notificationService.getUnreadCount(user.getId())));
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, String>> markRead(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        notificationService.markAsRead(id, user.getId());
        return ResponseEntity.ok(Map.of("message", "Marked as read."));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Map<String, String>> markAllRead(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        notificationService.markAllAsRead(user.getId());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read."));
    }

    @PostMapping("/reviews")
    public ResponseEntity<ReviewResponse> createReview(
            Authentication auth,
            @Valid @RequestBody CreateReviewRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(reviewAndReportService.submitReview(user, request));
    }

    @GetMapping("/reviews/user/{userId}")
    public ResponseEntity<List<ReviewResponse>> getReviewsForUser(@PathVariable Long userId) {
        return ResponseEntity.ok(reviewAndReportService.getReviewsForUser(userId));
    }

    @PostMapping("/reports")
    public ResponseEntity<ReportResponse> submitReport(
            Authentication auth,
            @Valid @RequestBody CreateReportRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(reviewAndReportService.submitReport(user, request));
    }
}
