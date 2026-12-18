package com.kindlink.service;

import com.kindlink.dto.ResourceDtos.*;
import com.kindlink.entity.BorrowingRequest;
import com.kindlink.entity.ResourceImage;
import com.kindlink.entity.ResourceListing;
import com.kindlink.entity.User;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.BorrowingRequestRepository;
import com.kindlink.repository.ResourceImageRepository;
import com.kindlink.repository.ResourceListingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class ResourceExchangeService {

    private static final Pattern PROHIBITED_ITEM_PATTERN = Pattern.compile(
            "\\b(car|sedan|suv|motorcycle|motorbike|scooter|moped|automobile|motor vehicle|two-wheeler|truck|van|firearm|weapon|passport|credit card|gold bullion)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final ResourceListingRepository resourceRepository;
    private final ResourceImageRepository resourceImageRepository;
    private final BorrowingRequestRepository borrowingRepository;
    private final FileStorageService fileStorageService;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final ProfileService profileService;

    @Value("${kindlink.credits.resource-borrow-cost:5}")
    private int defaultBorrowCost;

    @Value("${kindlink.credits.resource-lend-reward:10}")
    private int defaultLendReward;

    public ResourceExchangeService(ResourceListingRepository resourceRepository,
                                   ResourceImageRepository resourceImageRepository,
                                   BorrowingRequestRepository borrowingRepository,
                                   FileStorageService fileStorageService,
                                   WalletService walletService,
                                   NotificationService notificationService,
                                   ProfileService profileService) {
        this.resourceRepository = resourceRepository;
        this.resourceImageRepository = resourceImageRepository;
        this.borrowingRepository = borrowingRepository;
        this.fileStorageService = fileStorageService;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.profileService = profileService;
    }

    @Transactional
    public ResourceResponse createResource(User owner, CreateResourceRequest dto, MultipartFile imageFile) {
        List<MultipartFile> list = (imageFile != null && !imageFile.isEmpty()) ? List.of(imageFile) : List.of();
        return createResource(owner, dto, list);
    }

    @Transactional
    public ResourceResponse createResource(User owner, CreateResourceRequest dto, List<MultipartFile> imageFiles) {
        ResourceListing res = new ResourceListing();
        res.setOwner(owner);
        applyFields(res, dto);
        res.setAvailable(true);
        res.setResourceStatus("AVAILABLE");
        res.setActive(true);
        res = resourceRepository.save(res);

        saveNewImages(res, imageFiles);
        return toResourceDto(resourceRepository.save(res));
    }

    @Transactional
    public ResourceResponse updateResource(Long resourceId, User owner, CreateResourceRequest dto, List<MultipartFile> newImages) {
        ResourceListing res = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource listing not found."));
        if (!res.getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedException("Only the owner can edit this resource.");
        }
        applyFields(res, dto);
        saveNewImages(res, newImages);
        return toResourceDto(resourceRepository.save(res));
    }

    @Transactional
    public ResourceResponse removeResourceImage(Long resourceId, Long imageId, User owner) {
        ResourceListing res = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource listing not found."));
        if (!res.getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedException("Only the owner can remove resource images.");
        }
        ResourceImage img = resourceImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found."));
        if (!img.getResource().getId().equals(resourceId)) {
            throw new BadRequestException("Image does not belong to this resource.");
        }
        String url = img.getImageUrl();
        resourceImageRepository.delete(img);
        fileStorageService.deleteLocalUpload(url);

        List<ResourceImage> remaining = resourceImageRepository.findByResourceIdOrderByDisplayOrderAscIdAsc(resourceId);
        res.setImageUrl(remaining.isEmpty() ? null : remaining.get(0).getImageUrl());
        return toResourceDto(resourceRepository.save(res));
    }

    private void applyFields(ResourceListing res, CreateResourceRequest dto) {
        String combined = (dto.getTitle() + " " + dto.getDescription()).trim();
        if (PROHIBITED_ITEM_PATTERN.matcher(combined).find()) {
            throw new BadRequestException("Motor vehicles, weapons, identity documents, and high-value luxury valuables are not permitted on KindLink without manual verification.");
        }
        res.setTitle(dto.getTitle().trim());
        res.setDescription(dto.getDescription().trim());
        res.setCategory(dto.getCategory().trim());
        res.setItemCondition(dto.getItemCondition() != null ? dto.getItemCondition().toUpperCase() : "GOOD");
        res.setLocation(dto.getLocation().trim());
        int dur = dto.getBorrowingDurationDays() != null && dto.getBorrowingDurationDays() > 0
                ? Math.min(dto.getBorrowingDurationDays(), 90)
                : 7;
        res.setBorrowingDurationDays(dur);
        res.setSpecialInstructions(dto.getSpecialInstructions() != null ? dto.getSpecialInstructions().trim() : null);
    }

    private void saveNewImages(ResourceListing res, List<MultipartFile> imageFiles) {
        if (imageFiles == null || imageFiles.isEmpty()) return;
        List<ResourceImage> existing = resourceImageRepository.findByResourceIdOrderByDisplayOrderAscIdAsc(res.getId());
        int order = existing.size();
        for (MultipartFile f : imageFiles) {
            if (f != null && !f.isEmpty()) {
                if (order >= 5) {
                    throw new BadRequestException("You can attach up to 5 photos per resource.");
                }
                String url = fileStorageService.storeImage(f, "resources");
                ResourceImage ri = new ResourceImage();
                ri.setResource(res);
                ri.setImageUrl(url);
                ri.setDisplayOrder(order++);
                resourceImageRepository.save(ri);
                if (res.getImageUrl() == null || res.getImageUrl().isBlank()) {
                    res.setImageUrl(url);
                }
            }
        }
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> searchResources(String keyword, String category, Boolean availableOnly) {
        return resourceRepository.searchResources(keyword, category, availableOnly)
                .stream()
                .map(this::toResourceDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceResponse getById(Long id) {
        ResourceListing res = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource listing not found."));
        return toResourceDto(res);
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> getMyListings(Long ownerId) {
        return resourceRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(this::toResourceDto)
                .toList();
    }

    @Transactional
    public ResourceResponse toggleAvailability(Long resourceId, User owner) {
        ResourceListing res = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource listing not found."));
        if (!res.getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedException("Only the owner can change resource availability.");
        }
        res.setAvailable(!res.isAvailable());
        res.setResourceStatus(res.isAvailable() ? "AVAILABLE" : "RESERVED");
        return toResourceDto(resourceRepository.save(res));
    }

    @Transactional
    public void deactivateResource(Long resourceId, User actor) {
        ResourceListing res = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource listing not found."));
        boolean isAdmin = "ADMIN".equals(actor.getRole().getName().name());
        if (!res.getOwner().getId().equals(actor.getId()) && !isAdmin) {
            throw new UnauthorizedException("You cannot remove another user's resource.");
        }
        res.setActive(false);
        res.setAvailable(false);
        resourceRepository.save(res);
    }

    @Transactional
    public BorrowRequestResponse requestBorrow(Long resourceId, User borrower, CreateBorrowRequest dto) {
        ResourceListing res = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource listing not found."));
        if (!res.isActive() || !res.isAvailable()) {
            throw new BadRequestException("This resource is currently unavailable for borrowing.");
        }
        if (res.getOwner().getId().equals(borrower.getId())) {
            throw new BadRequestException("You cannot borrow your own listed resource.");
        }
        if (dto.getExpectedReturnDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Expected return date cannot be in the past.");
        }

        int cost = walletService.getRuleAmount(WalletService.RULE_RESOURCE_BORROW_COST, defaultBorrowCost);
        int reward = walletService.getRuleAmount(WalletService.RULE_RESOURCE_LEND_REWARD, defaultLendReward);

        BorrowingRequest req = new BorrowingRequest();
        req.setResource(res);
        req.setBorrower(borrower);
        req.setMessage(dto.getMessage() != null ? dto.getMessage().trim() : "I would like to borrow this item.");
        req.setExpectedReturnDate(dto.getExpectedReturnDate());
        req.setStatus("PENDING");
        req.setCreditCost(cost);
        req.setCreditReward(reward);
        req = borrowingRepository.save(req);

        res.setResourceStatus("RESERVED");
        resourceRepository.save(res);

        walletService.spendCredits(
                borrower.getId(),
                cost,
                "Requested to borrow: " + res.getTitle(),
                "BORROW_REQUEST",
                req.getId(),
                "BORROW_REQ_" + req.getId()
        );

        notificationService.notify(
                res.getOwner(),
                borrower,
                "New Borrowing Request",
                borrower.getFullName() + " requested to borrow \"" + res.getTitle() + "\" until " + dto.getExpectedReturnDate() + ".",
                "BORROW_REQUESTED",
                "BORROW_REQUEST",
                req.getId()
        );

        return toBorrowDto(req);
    }

    @Transactional(readOnly = true)
    public List<BorrowRequestResponse> getMyBorrowings(Long borrowerId) {
        return borrowingRepository.findByBorrowerIdOrderByCreatedAtDesc(borrowerId)
                .stream()
                .map(this::toBorrowDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BorrowRequestResponse> getIncomingBorrowRequests(Long ownerId) {
        return borrowingRepository.findByResourceOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(this::toBorrowDto)
                .toList();
    }

    @Transactional
    public BorrowRequestResponse approveBorrow(Long borrowId, User owner) {
        BorrowingRequest req = borrowingRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing request not found."));
        if (!req.getResource().getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedException("Only the owner can approve borrowing requests.");
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new BadRequestException("Only pending borrowing requests can be approved.");
        }
        ResourceListing res = req.getResource();
        if (!res.isAvailable()) {
            throw new BadRequestException("This resource is currently checked out to someone else.");
        }

        res.setAvailable(false);
        res.setResourceStatus("BORROWED");
        resourceRepository.save(res);

        req.setStatus("BORROWED");
        req.setPreLendCondition(res.getItemCondition());
        req.setOwnerHandoverConfirmed(true);
        req = borrowingRepository.save(req);

        notificationService.notify(
                req.getBorrower(),
                owner,
                "Borrowing Request Approved!",
                owner.getFullName() + " approved your request for \"" + res.getTitle()
                        + "\" (Recorded condition: " + res.getItemCondition() + "). Confirm handover when you pick it up. Expected return: "
                        + req.getExpectedReturnDate(),
                "BORROW_APPROVED",
                "BORROW_REQUEST",
                req.getId()
        );

        return toBorrowDto(req);
    }

    @Transactional
    public BorrowRequestResponse confirmHandoverByBorrower(Long borrowId, User borrower, String conditionNote) {
        BorrowingRequest req = borrowingRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing request not found."));
        if (!req.getBorrower().getId().equals(borrower.getId())) {
            throw new UnauthorizedException("Only the borrower can confirm pickup handover.");
        }
        if (!"BORROWED".equals(req.getStatus())) {
            throw new BadRequestException("Handover confirmation is only allowed after owner approval.");
        }
        if (Boolean.TRUE.equals(req.getBorrowerHandoverConfirmed())) {
            throw new BadRequestException("Handover has already been confirmed.");
        }
        req.setBorrowerHandoverConfirmed(true);
        req.setHandedOverAt(LocalDateTime.now());
        if (conditionNote != null && !conditionNote.isBlank()) {
            req.setHandoverConditionNote(conditionNote.trim());
        } else if (req.getHandoverConditionNote() == null) {
            req.setHandoverConditionNote("Agreed condition at pickup: " + (req.getPreLendCondition() != null ? req.getPreLendCondition() : req.getResource().getItemCondition()));
        }
        req = borrowingRepository.save(req);

        notificationService.notify(
                req.getResource().getOwner(),
                borrower,
                "Resource Handover Confirmed",
                borrower.getFullName() + " confirmed pickup of \"" + req.getResource().getTitle() + "\".",
                "BORROW_HANDOVER_CONFIRMED",
                "BORROW_REQUEST",
                req.getId()
        );
        return toBorrowDto(req);
    }

    @Transactional
    public BorrowRequestResponse rejectBorrow(Long borrowId, User owner) {
        BorrowingRequest req = borrowingRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing request not found."));
        if (!req.getResource().getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedException("Only the owner can reject borrowing requests.");
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new BadRequestException("Only pending requests can be rejected.");
        }
        req.setStatus("REJECTED");
        req = borrowingRepository.save(req);

        ResourceListing res = req.getResource();
        if (res.isAvailable()) {
            res.setResourceStatus("AVAILABLE");
            resourceRepository.save(res);
        }

        walletService.refundCredits(
                req.getBorrower().getId(),
                req.getCreditCost(),
                "Refund for declined borrowing request: " + res.getTitle(),
                "BORROW_REQUEST",
                req.getId(),
                "BORROW_REFUND_" + req.getId()
        );

        notificationService.notify(
                req.getBorrower(),
                owner,
                "Borrowing Request Declined",
                owner.getFullName() + " declined your request for \"" + res.getTitle() + "\". Credits refunded.",
                "BORROW_REJECTED",
                "BORROW_REQUEST",
                req.getId()
        );

        return toBorrowDto(req);
    }

    @Transactional
    public BorrowRequestResponse markReturnedByBorrower(Long borrowId, User borrower) {
        return markReturnedByBorrower(borrowId, borrower, null);
    }

    @Transactional
    public BorrowRequestResponse markReturnedByBorrower(Long borrowId, User borrower, String returnNote) {
        BorrowingRequest req = borrowingRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing request not found."));
        if (!req.getBorrower().getId().equals(borrower.getId())) {
            throw new UnauthorizedException("Only the borrower can mark this item returned.");
        }
        if (!"BORROWED".equals(req.getStatus()) && !"APPROVED".equals(req.getStatus())) {
            throw new BadRequestException("Item is not currently borrowed.");
        }
        req.setBorrowerReturned(true);
        req.setStatus("RETURN_PENDING");
        if (returnNote != null && !returnNote.isBlank()) {
            req.setReturnConditionNote(returnNote.trim());
        }
        req = borrowingRepository.save(req);

        notificationService.notify(
                req.getResource().getOwner(),
                borrower,
                "Resource Return Pending Confirmation",
                borrower.getFullName() + " marked \"" + req.getResource().getTitle() + "\" as returned. Please inspect and confirm receipt.",
                "BORROW_RETURN_PENDING",
                "BORROW_REQUEST",
                req.getId()
        );
        return toBorrowDto(req);
    }

    @Transactional
    public BorrowRequestResponse confirmReturnByOwner(Long borrowId, User owner) {
        return confirmReturnByOwner(borrowId, owner, null);
    }

    @Transactional
    public BorrowRequestResponse confirmReturnByOwner(Long borrowId, User owner, String returnNote) {
        BorrowingRequest req = borrowingRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing request not found."));
        if (!req.getResource().getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedException("Only the resource owner can confirm the return.");
        }
        if ("RETURNED".equals(req.getStatus()) || req.isOwnerConfirmedReturn()) {
            throw new BadRequestException("Return has already been confirmed.");
        }
        if (!"BORROWED".equals(req.getStatus()) && !"RETURN_PENDING".equals(req.getStatus())) {
            throw new BadRequestException("Cannot confirm return for a request in state: " + req.getStatus());
        }

        req.setBorrowerReturned(true);
        req.setOwnerConfirmedReturn(true);
        req.setStatus("RETURNED");
        req.setReturnedAt(LocalDateTime.now());
        if (returnNote != null && !returnNote.isBlank()) {
            req.setReturnConditionNote(returnNote.trim());
        }
        req = borrowingRepository.save(req);

        ResourceListing res = req.getResource();
        res.setAvailable(true);
        res.setResourceStatus("AVAILABLE");
        resourceRepository.save(res);

        walletService.earnCredits(
                owner.getId(),
                req.getCreditReward(),
                "Successfully lent resource: " + res.getTitle(),
                "BORROW_REQUEST",
                req.getId(),
                "BORROW_REWARD_" + req.getId()
        );
        profileService.incrementContributions(owner.getId());

        notificationService.notify(
                req.getBorrower(),
                owner,
                "Resource Return Confirmed",
                owner.getFullName() + " confirmed safe return of \"" + res.getTitle() + "\". Thank you!",
                "BORROW_RETURNED",
                "BORROW_REQUEST",
                req.getId()
        );

        return toBorrowDto(req);
    }

    @Transactional
    public int sendDueReturnReminders(Long userId) {
        List<BorrowingRequest> borrowed = borrowingRepository.findByBorrowerIdOrderByCreatedAtDesc(userId);
        int sent = 0;
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        for (BorrowingRequest b : borrowed) {
            if ("BORROWED".equals(b.getStatus()) && b.getExpectedReturnDate() != null && !b.getExpectedReturnDate().isAfter(tomorrow)) {
                boolean isOverdue = b.getExpectedReturnDate().isBefore(today);
                boolean created = notificationService.notifyUnique(
                        b.getBorrower(),
                        b.getResource().getOwner(),
                        (isOverdue ? "OVERDUE Return Reminder: " : "Return Reminder: ") + b.getResource().getTitle(),
                        "Please return \"" + b.getResource().getTitle() + "\" (expected " + b.getExpectedReturnDate() + ").",
                        "RETURN_REMINDER",
                        "BORROW_REQUEST",
                        b.getId()
                );
                if (created) sent++;
            }
        }
        List<BorrowingRequest> lent = borrowingRepository.findByResourceOwnerIdOrderByCreatedAtDesc(userId);
        for (BorrowingRequest b : lent) {
            if ("BORROWED".equals(b.getStatus()) && b.getExpectedReturnDate() != null && b.getExpectedReturnDate().isBefore(today)) {
                boolean created = notificationService.notifyUnique(
                        b.getResource().getOwner(),
                        b.getBorrower(),
                        "Overdue Lent Resource: " + b.getResource().getTitle(),
                        b.getBorrower().getFullName() + " has not marked \"" + b.getResource().getTitle()
                                + "\" returned yet (due " + b.getExpectedReturnDate() + "). You can message them or file a complaint if unreturned.",
                        "OVERDUE_OWNER_ALERT",
                        "BORROW_REQUEST",
                        b.getId()
                );
                if (created) sent++;
            }
        }
        return sent;
    }

    public ResourceResponse toResourceDto(ResourceListing r) {
        ResourceResponse dto = new ResourceResponse();
        dto.setId(r.getId());
        dto.setOwnerId(r.getOwner().getId());
        dto.setOwnerName(r.getOwner().getFullName());
        if (r.getOwner().getProfile() != null) {
            dto.setOwnerAvatarUrl(r.getOwner().getProfile().getAvatarUrl());
            dto.setOwnerRating(r.getOwner().getProfile().getAverageRating());
        }
        dto.setTitle(r.getTitle());
        dto.setDescription(r.getDescription());
        dto.setCategory(r.getCategory());
        dto.setItemCondition(r.getItemCondition());
        dto.setLocation(r.getLocation());
        dto.setBorrowingDurationDays(r.getBorrowingDurationDays() != null ? r.getBorrowingDurationDays() : 7);
        dto.setSpecialInstructions(r.getSpecialInstructions());
        dto.setResourceStatus(r.getResourceStatus() != null ? r.getResourceStatus() : (r.isAvailable() ? "AVAILABLE" : "BORROWED"));
        dto.setAvailable(r.isAvailable());
        dto.setActive(r.isActive());

        List<ResourceImageDto> imgs = new ArrayList<>();
        List<ResourceImage> dbImgs = resourceImageRepository.findByResourceIdOrderByDisplayOrderAscIdAsc(r.getId());
        for (ResourceImage ri : dbImgs) {
            imgs.add(new ResourceImageDto(ri.getId(), ri.getImageUrl()));
        }
        if (imgs.isEmpty() && r.getImageUrl() != null && !r.getImageUrl().isBlank()) {
            imgs.add(new ResourceImageDto(null, r.getImageUrl()));
        }
        dto.setImages(imgs);
        dto.setImageUrl(!imgs.isEmpty() ? imgs.get(0).getImageUrl() : r.getImageUrl());
        dto.setCreatedAt(r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");
        return dto;
    }

    public BorrowRequestResponse toBorrowDto(BorrowingRequest b) {
        BorrowRequestResponse dto = new BorrowRequestResponse();
        dto.setId(b.getId());
        dto.setResourceId(b.getResource().getId());
        dto.setResourceTitle(b.getResource().getTitle());
        dto.setResourceCategory(b.getResource().getCategory());
        dto.setResourceImageUrl(b.getResource().getImageUrl());
        dto.setOwnerId(b.getResource().getOwner().getId());
        dto.setOwnerName(b.getResource().getOwner().getFullName());
        if (b.getResource().getOwner().getProfile() != null) {
            dto.setOwnerAvatarUrl(b.getResource().getOwner().getProfile().getAvatarUrl());
        }
        dto.setBorrowerId(b.getBorrower().getId());
        dto.setBorrowerName(b.getBorrower().getFullName());
        if (b.getBorrower().getProfile() != null) {
            dto.setBorrowerAvatarUrl(b.getBorrower().getProfile().getAvatarUrl());
        }
        dto.setMessage(b.getMessage());
        dto.setExpectedReturnDate(b.getExpectedReturnDate() != null ? b.getExpectedReturnDate().toString() : "");
        dto.setStatus(b.getStatus());
        boolean isActiveLoan = "BORROWED".equals(b.getStatus()) || "RETURN_PENDING".equals(b.getStatus());
        dto.setOverdue(isActiveLoan && b.getExpectedReturnDate() != null && b.getExpectedReturnDate().isBefore(LocalDate.now()));
        dto.setCreditCost(b.getCreditCost());
        dto.setCreditReward(b.getCreditReward());
        dto.setBorrowerReturned(b.isBorrowerReturned());
        dto.setOwnerConfirmedReturn(b.isOwnerConfirmedReturn());
        dto.setPreLendCondition(b.getPreLendCondition() != null ? b.getPreLendCondition() : b.getResource().getItemCondition());
        dto.setHandoverConditionNote(b.getHandoverConditionNote());
        dto.setOwnerHandoverConfirmed(Boolean.TRUE.equals(b.getOwnerHandoverConfirmed()));
        dto.setBorrowerHandoverConfirmed(Boolean.TRUE.equals(b.getBorrowerHandoverConfirmed()));
        dto.setHandedOverAt(b.getHandedOverAt() != null ? b.getHandedOverAt().toString() : null);
        dto.setReturnConditionNote(b.getReturnConditionNote());
        dto.setCreatedAt(b.getCreatedAt() != null ? b.getCreatedAt().toString() : "");
        dto.setReturnedAt(b.getReturnedAt() != null ? b.getReturnedAt().toString() : null);
        return dto;
    }
}
