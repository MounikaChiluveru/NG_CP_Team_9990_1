package com.kindlink.controller;

import com.kindlink.dto.AuthDtos.UserSummaryDto;
import com.kindlink.dto.CommunityDtos.*;
import com.kindlink.dto.ComplaintDtos.ComplaintResponse;
import com.kindlink.dto.ComplaintDtos.ReviewComplaintRequest;
import com.kindlink.dto.HelpDtos.AdminRejectHelpRequest;
import com.kindlink.dto.HelpDtos.HelpRequestResponse;
import com.kindlink.dto.WalletDtos.CreditRuleDto;
import com.kindlink.dto.WalletDtos.CreditTransactionResponse;
import com.kindlink.entity.User;
import com.kindlink.service.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminAndDashboardService adminService;
    private final ReviewAndReportService reportService;
    private final ComplaintService complaintService;
    private final HelpExchangeService helpService;
    private final WalletService walletService;
    private final AuthService authService;

    public AdminController(AdminAndDashboardService adminService,
                           ReviewAndReportService reportService,
                           ComplaintService complaintService,
                           HelpExchangeService helpService,
                           WalletService walletService,
                           AuthService authService) {
        this.adminService = adminService;
        this.reportService = reportService;
        this.complaintService = complaintService;
        this.helpService = helpService;
        this.walletService = walletService;
        this.authService = authService;
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> getStats() {
        return ResponseEntity.ok(adminService.getAdminStats());
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserSummaryDto>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @PatchMapping("/users/{id}/toggle-active")
    public ResponseEntity<UserSummaryDto> toggleUserActive(@PathVariable Long id, Authentication auth) {
        User admin = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(adminService.toggleUserActive(id, admin));
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<CreditTransactionResponse>> getRecentTransactions() {
        return ResponseEntity.ok(adminService.getRecentPlatformTransactions());
    }

    @GetMapping("/credit-rules")
    public ResponseEntity<List<CreditRuleDto>> getCreditRules() {
        return ResponseEntity.ok(walletService.getAllRules());
    }

    @PutMapping("/credit-rules/{id}")
    public ResponseEntity<CreditRuleDto> updateCreditRule(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> body) {
        Integer amount = body.get("creditAmount");
        if (amount == null) {
            amount = 0;
        }
        return ResponseEntity.ok(walletService.updateRule(id, amount));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDto>> getAllCategories() {
        return ResponseEntity.ok(adminService.getCategories(null));
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDto> createCategory(@Valid @RequestBody CategoryDto dto) {
        return ResponseEntity.ok(adminService.createCategory(dto));
    }

    @PatchMapping("/categories/{id}/toggle")
    public ResponseEntity<CategoryDto> toggleCategory(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.toggleCategory(id));
    }

    @GetMapping("/reports")
    public ResponseEntity<List<ReportResponse>> getReports() {
        return ResponseEntity.ok(reportService.getAllReports());
    }

    @PostMapping("/reports/{id}/resolve")
    public ResponseEntity<ReportResponse> resolveReport(
            @PathVariable Long id,
            @Valid @RequestBody ResolveReportRequest req) {
        return ResponseEntity.ok(reportService.resolveReport(id, req));
    }

    @GetMapping("/complaints")
    public ResponseEntity<List<ComplaintResponse>> getComplaints() {
        return ResponseEntity.ok(complaintService.getAllComplaints());
    }

    @PostMapping("/complaints/{id}/review")
    public ResponseEntity<ComplaintResponse> reviewComplaint(
            @PathVariable Long id,
            @Valid @RequestBody ReviewComplaintRequest req,
            Authentication auth) {
        User admin = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(complaintService.reviewComplaint(id, req, admin));
    }

    @GetMapping("/listings")
    public ResponseEntity<Map<String, Object>> getAllListings() {
        return ResponseEntity.ok(adminService.getAllListingsForAdmin());
    }

    @PatchMapping("/listings/help/{id}/cancel")
    public ResponseEntity<Map<String, String>> cancelHelpListing(@PathVariable Long id, Authentication auth) {
        User admin = authService.getUserByEmail(auth.getName());
        helpService.cancelRequest(id, admin);
        return ResponseEntity.ok(Map.of("message", "Help listing cancelled."));
    }

    @PatchMapping("/listings/skill/{id}/toggle")
    public ResponseEntity<Map<String, String>> toggleSkillListing(@PathVariable Long id) {
        adminService.toggleSkillActive(id);
        return ResponseEntity.ok(Map.of("message", "Skill listing visibility toggled."));
    }

    @PatchMapping("/listings/resource/{id}/toggle")
    public ResponseEntity<Map<String, String>> toggleResourceListing(@PathVariable Long id) {
        adminService.toggleResourceActive(id);
        return ResponseEntity.ok(Map.of("message", "Resource listing visibility toggled."));
    }

    @GetMapping("/exchanges")
    public ResponseEntity<Map<String, Object>> getAllExchanges() {
        return ResponseEntity.ok(adminService.getAllExchangesForAdmin());
    }

    @GetMapping("/safety-alerts")
    public ResponseEntity<List<Map<String, Object>>> getSafetyAlerts() {
        return ResponseEntity.ok(adminService.getSafetyAlerts());
    }

    @GetMapping("/help-requests/pending")
    public ResponseEntity<Map<String, Object>> getPendingHelpRequests() {
        List<HelpRequestResponse> items = helpService.getPendingReviewRequests();
        long urgentCount = items.stream().filter(h -> "URGENT".equalsIgnoreCase(h.getPriority())).count();
        return ResponseEntity.ok(Map.of(
                "items", items,
                "totalPending", items.size(),
                "urgentCount", urgentCount
        ));
    }

    @PostMapping("/help-requests/{id}/approve")
    public ResponseEntity<HelpRequestResponse> approveHelpRequest(@PathVariable Long id, Authentication auth) {
        User admin = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.approvePendingRequest(id, admin));
    }

    @PostMapping("/help-requests/{id}/reject")
    public ResponseEntity<HelpRequestResponse> rejectHelpRequest(
            @PathVariable Long id,
            @Valid @RequestBody AdminRejectHelpRequest req,
            Authentication auth) {
        User admin = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(helpService.rejectPendingRequest(id, admin, req.getReason()));
    }
}
