package com.kindlink.controller;

import com.kindlink.dto.ResourceDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.ResourceExchangeService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceExchangeController {

    private final ResourceExchangeService resourceService;
    private final AuthService authService;

    public ResourceExchangeController(ResourceExchangeService resourceService, AuthService authService) {
        this.resourceService = resourceService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<ResourceResponse>> listAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean availableOnly) {
        return ResponseEntity.ok(resourceService.searchResources(keyword, category, availableOnly));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceResponse> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(resourceService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ResourceResponse>> myListings(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.getMyListings(user.getId()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResourceResponse> createWithImages(
            Authentication auth,
            @RequestPart("data") @Valid CreateResourceRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images,
            @RequestPart(value = "image", required = false) MultipartFile singleImage) {
        User user = authService.getUserByEmail(auth.getName());
        List<MultipartFile> all = new ArrayList<>();
        if (images != null) all.addAll(images);
        if (singleImage != null && !singleImage.isEmpty()) all.add(singleImage);
        return ResponseEntity.ok(resourceService.createResource(user, request, all));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResourceResponse> createJson(
            Authentication auth,
            @Valid @RequestBody CreateResourceRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.createResource(user, request, List.of()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResourceResponse> updateWithImages(
            @PathVariable Long id,
            Authentication auth,
            @RequestPart("data") @Valid CreateResourceRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.updateResource(id, user, request, images));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResourceResponse> updateJson(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody CreateResourceRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.updateResource(id, user, request, List.of()));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<ResourceResponse> deleteImage(
            @PathVariable Long id,
            @PathVariable Long imageId,
            Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.removeResourceImage(id, imageId, user));
    }

    @PatchMapping("/{id}/toggle-availability")
    public ResponseEntity<ResourceResponse> toggleAvailability(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.toggleAvailability(id, user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        resourceService.deactivateResource(id, user);
        return ResponseEntity.ok(Map.of("message", "Resource listing removed."));
    }

    @PostMapping("/{id}/borrow")
    public ResponseEntity<BorrowRequestResponse> requestBorrow(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody CreateBorrowRequest request) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.requestBorrow(id, user, request));
    }

    @GetMapping("/borrowings/mine")
    public ResponseEntity<List<BorrowRequestResponse>> myBorrowings(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        resourceService.sendDueReturnReminders(user.getId());
        return ResponseEntity.ok(resourceService.getMyBorrowings(user.getId()));
    }

    @GetMapping("/borrowings/incoming")
    public ResponseEntity<List<BorrowRequestResponse>> incomingBorrowRequests(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.getIncomingBorrowRequests(user.getId()));
    }

    @PostMapping("/borrowings/{borrowId}/approve")
    public ResponseEntity<BorrowRequestResponse> approve(@PathVariable Long borrowId, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.approveBorrow(borrowId, user));
    }

    @PostMapping("/borrowings/{borrowId}/reject")
    public ResponseEntity<BorrowRequestResponse> reject(@PathVariable Long borrowId, Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(resourceService.rejectBorrow(borrowId, user));
    }

    @PostMapping("/borrowings/{borrowId}/confirm-handover")
    public ResponseEntity<BorrowRequestResponse> confirmHandover(
            @PathVariable Long borrowId,
            @RequestBody(required = false) HandoverConfirmRequest body,
            Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        String note = body != null ? body.getConditionNote() : null;
        return ResponseEntity.ok(resourceService.confirmHandoverByBorrower(borrowId, user, note));
    }

    @PostMapping("/borrowings/{borrowId}/mark-returned")
    public ResponseEntity<BorrowRequestResponse> markReturned(
            @PathVariable Long borrowId,
            @RequestBody(required = false) HandoverConfirmRequest body,
            Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        String note = body != null ? body.getConditionNote() : null;
        return ResponseEntity.ok(resourceService.markReturnedByBorrower(borrowId, user, note));
    }

    @PostMapping("/borrowings/{borrowId}/confirm-return")
    public ResponseEntity<BorrowRequestResponse> confirmReturn(
            @PathVariable Long borrowId,
            @RequestBody(required = false) HandoverConfirmRequest body,
            Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        String note = body != null ? body.getConditionNote() : null;
        return ResponseEntity.ok(resourceService.confirmReturnByOwner(borrowId, user, note));
    }
}
