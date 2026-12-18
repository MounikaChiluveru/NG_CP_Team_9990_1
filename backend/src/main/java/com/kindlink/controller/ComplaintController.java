package com.kindlink.controller;

import com.kindlink.dto.ComplaintDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final AuthService authService;

    public ComplaintController(ComplaintService complaintService, AuthService authService) {
        this.complaintService = complaintService;
        this.authService = authService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ComplaintResponse> submitJson(
            Authentication auth,
            @Valid @RequestBody CreateComplaintRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(complaintService.submitComplaint(user, request, null));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ComplaintResponse> submitMultipart(
            Authentication auth,
            @RequestPart("data") @Valid CreateComplaintRequest request,
            @RequestPart(value = "evidence", required = false) MultipartFile evidence) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(complaintService.submitComplaint(user, request, evidence));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ComplaintResponse>> myComplaints(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(complaintService.getMyComplaints(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ComplaintResponse> getOne(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(complaintService.getComplaint(id, user));
    }
}
