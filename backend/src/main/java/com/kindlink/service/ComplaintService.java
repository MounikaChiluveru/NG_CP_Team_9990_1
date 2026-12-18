package com.kindlink.service;

import com.kindlink.dto.ComplaintDtos.*;
import com.kindlink.entity.*;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ComplaintService {

    private static final Set<String> VALID_CATEGORIES = Set.of(
            "DAMAGED_RESOURCE",
            "MISSING_OR_UNRETURNED_RESOURCE",
            "INCONVENIENCE",
            "MISCOMMUNICATION",
            "INAPPROPRIATE_BEHAVIOUR",
            "OTHER"
    );

    private final ComplaintRepository complaintRepository;
    private final HelpRequestRepository helpRequestRepository;
    private final SkillExchangeRequestRepository skillExchangeRepository;
    private final BorrowingRequestRepository borrowingRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public ComplaintService(ComplaintRepository complaintRepository,
                            HelpRequestRepository helpRequestRepository,
                            SkillExchangeRequestRepository skillExchangeRepository,
                            BorrowingRequestRepository borrowingRepository,
                            UserRepository userRepository,
                            FileStorageService fileStorageService,
                            NotificationService notificationService) {
        this.complaintRepository = complaintRepository;
        this.helpRequestRepository = helpRequestRepository;
        this.skillExchangeRepository = skillExchangeRepository;
        this.borrowingRepository = borrowingRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ComplaintResponse submitComplaint(User complainant, CreateComplaintRequest dto, MultipartFile evidenceFile) {
        String type = dto.getExchangeType().trim().toUpperCase();
        String category = dto.getCategory().trim().toUpperCase();
        if (!VALID_CATEGORIES.contains(category)) {
            throw new BadRequestException("Invalid complaint category.");
        }

        User partner = resolveAuthorizedPartner(complainant.getId(), type, dto.getExchangeId());

        Complaint c = new Complaint();
        c.setTrackingId("CMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        c.setComplainant(complainant);
        c.setAgainstUser(partner);
        c.setExchangeType(type);
        c.setExchangeId(dto.getExchangeId());
        c.setCategory(category);
        c.setDescription(dto.getDescription().trim());
        c.setStatus("PENDING");
        c.setStatusHistory("[" + LocalDateTime.now().withNano(0) + "] PENDING — Submitted by " + complainant.getFullName() + " (" + category + ")");
        if (evidenceFile != null && !evidenceFile.isEmpty()) {
            c.setEvidenceUrl(fileStorageService.storeImage(evidenceFile, "complaints"));
        }
        c = complaintRepository.save(c);

        notificationService.notify(
                complainant,
                null,
                "Complaint Submitted (" + c.getTrackingId() + ")",
                "Your complaint for " + type + " #" + dto.getExchangeId() + " has been logged and is pending admin review.",
                "COMPLAINT_SUBMITTED",
                "COMPLAINT",
                c.getId()
        );

        return toDto(c);
    }

    private User resolveAuthorizedPartner(Long userId, String type, Long exchangeId) {
        switch (type) {
            case "HELP" -> {
                HelpRequest hr = helpRequestRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Help exchange not found."));
                if (hr.getAssignedVolunteer() == null) {
                    throw new BadRequestException("Exchange complaints can only be filed after a volunteer has been accepted for the help request.");
                }
                if (hr.getRequester().getId().equals(userId)) {
                    return hr.getAssignedVolunteer();
                } else if (hr.getAssignedVolunteer().getId().equals(userId)) {
                    return hr.getRequester();
                }
                throw new UnauthorizedException("You can only file complaints for Help exchanges you participate in.");
            }
            case "SKILL" -> {
                SkillExchangeRequest sx = skillExchangeRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Skill exchange not found."));
                if (sx.getLearner().getId().equals(userId)) {
                    return sx.getSkill().getTeacher();
                } else if (sx.getSkill().getTeacher().getId().equals(userId)) {
                    return sx.getLearner();
                }
                throw new UnauthorizedException("You can only file complaints for Skill exchanges you participate in.");
            }
            case "RESOURCE" -> {
                BorrowingRequest br = borrowingRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Resource borrowing exchange not found."));
                if (br.getBorrower().getId().equals(userId)) {
                    return br.getResource().getOwner();
                } else if (br.getResource().getOwner().getId().equals(userId)) {
                    return br.getBorrower();
                }
                throw new UnauthorizedException("You can only file complaints for Resource exchanges you participate in.");
            }
            default -> throw new BadRequestException("Exchange type must be HELP, SKILL, or RESOURCE.");
        }
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getMyComplaints(Long userId) {
        return complaintRepository.findByComplainantIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ComplaintResponse getComplaint(Long id, User viewer) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        boolean isAdmin = "ADMIN".equals(viewer.getRole().getName().name());
        if (!c.getComplainant().getId().equals(viewer.getId()) && !isAdmin) {
            throw new UnauthorizedException("You are not authorized to view this private complaint.");
        }
        return toDto(c);
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getAllComplaints() {
        return complaintRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ComplaintResponse reviewComplaint(Long id, ReviewComplaintRequest req, User admin) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        String status = req.getStatus().trim().toUpperCase();
        if (!"UNDER_REVIEW".equals(status) && !"RESOLVED".equals(status) && !"REJECTED".equals(status)) {
            throw new BadRequestException("Complaint status must be UNDER_REVIEW, RESOLVED, or REJECTED.");
        }
        c.setStatus(status);
        c.setAdminNote(req.getAdminNote() != null ? req.getAdminNote().trim() : null);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        if ("RESOLVED".equals(status) || "REJECTED".equals(status)) {
            c.setResolvedAt(now);
        }
        String baseHist = c.getStatusHistory() != null && !c.getStatusHistory().isBlank()
                ? c.getStatusHistory()
                : "[" + (c.getCreatedAt() != null ? c.getCreatedAt().withNano(0) : now) + "] PENDING — Submitted by " + c.getComplainant().getFullName();
        String entry = "[" + now + "] " + status + " by Admin " + admin.getFullName()
                + (c.getAdminNote() != null && !c.getAdminNote().isBlank() ? " — Note: " + c.getAdminNote() : "");
        c.setStatusHistory(baseHist + "\n" + entry);
        if (req.isSuspendAgainstUser() && c.getAgainstUser() != null) {
            User target = c.getAgainstUser();
            if (!"ADMIN".equals(target.getRole().getName().name())) {
                target.setActive(false);
                userRepository.save(target);
            }
        }
        c = complaintRepository.save(c);

        notificationService.notify(
                c.getComplainant(),
                admin,
                "Complaint Status Updated (" + c.getTrackingId() + ")",
                "Your complaint status is now " + status + (c.getAdminNote() != null ? ": " + c.getAdminNote() : "."),
                "COMPLAINT_UPDATED",
                "COMPLAINT",
                c.getId()
        );

        return toDto(c);
    }

    public ComplaintResponse toDto(Complaint c) {
        ComplaintResponse dto = new ComplaintResponse();
        dto.setId(c.getId());
        dto.setTrackingId(c.getTrackingId());
        dto.setComplainantId(c.getComplainant().getId());
        dto.setComplainantName(c.getComplainant().getFullName());
        if (c.getAgainstUser() != null) {
            dto.setAgainstUserId(c.getAgainstUser().getId());
            dto.setAgainstUserName(c.getAgainstUser().getFullName());
        }
        dto.setExchangeType(c.getExchangeType());
        dto.setExchangeId(c.getExchangeId());
        dto.setCategory(c.getCategory());
        dto.setDescription(c.getDescription());
        dto.setEvidenceUrl(c.getEvidenceUrl());
        dto.setStatus(c.getStatus());
        dto.setAdminNote(c.getAdminNote());
        dto.setStatusHistory(c.getStatusHistory() != null && !c.getStatusHistory().isBlank()
                ? c.getStatusHistory()
                : "[" + (c.getCreatedAt() != null ? c.getCreatedAt().withNano(0) : "") + "] PENDING — Submitted by " + c.getComplainant().getFullName());
        dto.setCreatedAt(c.getCreatedAt() != null ? c.getCreatedAt().toString() : "");
        dto.setResolvedAt(c.getResolvedAt() != null ? c.getResolvedAt().toString() : null);
        return dto;
    }
}
