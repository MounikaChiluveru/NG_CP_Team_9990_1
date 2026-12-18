package com.kindlink.controller;

import com.kindlink.dto.CommunityDtos.DashboardResponse;
import com.kindlink.dto.ProfileDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AdminAndDashboardService;
import com.kindlink.service.AuthService;
import com.kindlink.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class UserController {

    private final AuthService authService;
    private final ProfileService profileService;
    private final AdminAndDashboardService dashboardService;

    public UserController(AuthService authService,
                          ProfileService profileService,
                          AdminAndDashboardService dashboardService) {
        this.authService = authService;
        this.profileService = profileService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(dashboardService.getUserDashboard(user));
    }

    @GetMapping("/users/profile")
    public ResponseEntity<ProfileResponse> getMyProfile(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.getProfile(user.getId(), true));
    }

    @GetMapping("/users/{id}/profile")
    public ResponseEntity<ProfileResponse> getPublicProfile(@PathVariable Long id) {
        return ResponseEntity.ok(profileService.getProfile(id, false));
    }

    @PutMapping("/users/profile")
    public ResponseEntity<ProfileResponse> updateProfile(
            Authentication auth,
            @Valid @RequestBody UpdateProfileRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.updateProfile(user, request));
    }

    @PostMapping("/users/profile/avatar")
    public ResponseEntity<ProfileResponse> uploadAvatar(
            Authentication auth,
            @RequestParam("file") MultipartFile file) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.updateAvatar(user, file));
    }

    @DeleteMapping("/users/profile/avatar")
    public ResponseEntity<ProfileResponse> removeAvatar(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.removeAvatar(user));
    }

    @PostMapping("/users/profile/certificate")
    public ResponseEntity<ProfileResponse> uploadCertificate(
            Authentication auth,
            @RequestParam("file") MultipartFile file) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.updateCertificate(user, file));
    }

    @DeleteMapping("/users/profile/certificate")
    public ResponseEntity<ProfileResponse> removeCertificate(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.removeCertificate(user));
    }
}
