package com.kindlink.service;

import com.kindlink.dto.HelpDtos.*;
import com.kindlink.entity.Category;
import com.kindlink.entity.HelpRequest;
import com.kindlink.entity.RoleName;
import com.kindlink.entity.User;
import com.kindlink.entity.VolunteerApplication;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.CategoryRepository;
import com.kindlink.repository.HelpRequestRepository;
import com.kindlink.repository.UserRepository;
import com.kindlink.repository.VolunteerApplicationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class HelpExchangeService {

    private static final Set<String> VALID_PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH", "URGENT");

    private static final Pattern IRRELEVANT_REQUEST_PATTERN = Pattern.compile(
            "(?:\\bi\\s+want\\s+a\\s+(?:girlfriend|boyfriend|date|wife|husband)\\b|\\blooking\\s+for\\s+(?:a\\s+)?(?:girlfriend|boyfriend|dating|hookup|romantic\\s+partner)\\b|\\bneed\\s+a\\s+(?:girlfriend|boyfriend)\\b|\\bbe\\s+my\\s+(?:girlfriend|boyfriend)\\b|\\bfind\\s+(?:me\\s+)?a\\s+date\\b|\\b(?:escort|hookup|casino|crypto\\s+giveaway|buy\\s+followers|hack\\s+(?:account|instagram|password)|cheat\\s+on\\s+exam|write\\s+my\\s+exam)\\b)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern REPEATED_GARBAGE_PATTERN = Pattern.compile("^(.)\\1{4,}$");

    private final HelpRequestRepository helpRequestRepository;
    private final VolunteerApplicationRepository applicationRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final ProfileService profileService;

    @Value("${kindlink.credits.help-request-cost:5}")
    private int defaultRequestCost;

    @Value("${kindlink.credits.help-complete-reward:10}")
    private int defaultCompleteReward;

    public HelpExchangeService(HelpRequestRepository helpRequestRepository,
                               VolunteerApplicationRepository applicationRepository,
                               CategoryRepository categoryRepository,
                               UserRepository userRepository,
                               WalletService walletService,
                               NotificationService notificationService,
                               ProfileService profileService) {
        this.helpRequestRepository = helpRequestRepository;
        this.applicationRepository = applicationRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.profileService = profileService;
    }

    private void validateNewHelpRequest(CreateHelpRequest dto) {
        String title = dto.getTitle() != null ? dto.getTitle().trim() : "";
        String desc = dto.getDescription() != null ? dto.getDescription().trim() : "";
        String loc = dto.getLocation() != null ? dto.getLocation().trim() : "";
        String catName = dto.getCategory() != null ? dto.getCategory().trim() : "";
        String priority = dto.getPriority() != null && !dto.getPriority().isBlank()
                ? dto.getPriority().trim().toUpperCase() : "MEDIUM";

        if (title.length() < 4 || desc.length() < 10 || loc.length() < 2) {
            throw new BadRequestException("Please provide a clear title (at least 4 characters), detailed description (at least 10 characters), and approximate location.");
        }
        if (REPEATED_GARBAGE_PATTERN.matcher(title.replaceAll("\\s+", "")).matches()
                || REPEATED_GARBAGE_PATTERN.matcher(desc.replaceAll("\\s+", "")).matches()) {
            throw new BadRequestException("Please describe your help request clearly in plain words so volunteers and admins can understand how to assist you.");
        }
        if (!VALID_PRIORITIES.contains(priority)) {
            throw new BadRequestException("Priority must be LOW, MEDIUM, HIGH, or URGENT.");
        }
        Optional<Category> cat = categoryRepository.findByNameIgnoreCaseAndModuleTypeIgnoreCase(catName, "HELP");
        if (cat.isEmpty() || !cat.get().isActive()) {
            throw new BadRequestException("Please select a valid active community Help category (for example: Grocery & Errands, Home & Garden, Tech Support, Tutoring & Study, or Elder & Pet Care).");
        }
        String combined = title + " " + desc;
        if (IRRELEVANT_REQUEST_PATTERN.matcher(combined).find()) {
            throw new BadRequestException("KindLink Help Exchange is strictly for practical community help (errands, repairs, tech support, tutoring, or care). Personal relationship requests, spam, or unrelated posts cannot be submitted.");
        }
    }

    @Transactional
    public HelpRequestResponse createRequest(User requester, CreateHelpRequest dto) {
        validateNewHelpRequest(dto);

        int cost = walletService.getRuleAmount(WalletService.RULE_HELP_REQUEST_COST, defaultRequestCost);
        int reward = walletService.getRuleAmount(WalletService.RULE_HELP_COMPLETE_REWARD, defaultCompleteReward);

        String priority = dto.getPriority() != null && !dto.getPriority().isBlank()
                ? dto.getPriority().trim().toUpperCase() : "MEDIUM";

        HelpRequest req = new HelpRequest();
        req.setRequester(requester);
        req.setTitle(dto.getTitle().trim());
        req.setDescription(dto.getDescription().trim());
        req.setCategory(dto.getCategory().trim());
        req.setLocation(dto.getLocation().trim());
        req.setPriority(priority);
        req.setStatus("PENDING_REVIEW");
        req.setAdminDecision("PENDING");
        req.setCreditCost(cost);
        req.setCreditReward(reward);
        req = helpRequestRepository.save(req);

        walletService.spendCredits(
                requester.getId(),
                cost,
                "Posted help request (pending admin review): " + req.getTitle(),
                "HELP_REQUEST",
                req.getId(),
                "HELP_POST_" + req.getId()
        );

        boolean isUrgent = "URGENT".equals(priority);
        for (User admin : userRepository.findByRoleName(RoleName.ADMIN)) {
            if (admin.isActive()) {
                notificationService.notifyUnique(
                        admin,
                        requester,
                        (isUrgent ? "[URGENT] " : "") + "Help Request Pending Approval",
                        requester.getFullName() + " submitted \"" + req.getTitle() + "\" (" + req.getCategory() + ", " + priority + ").",
                        "HELP_PENDING_REVIEW",
                        "HELP_REQUEST",
                        req.getId()
                );
            }
        }

        notificationService.notifyUnique(
                requester,
                null,
                "Help Request Submitted for Admin Approval",
                "\"" + req.getTitle() + "\" is pending administrator approval before appearing publicly. Approval may take a little time.",
                "HELP_SUBMITTED_REVIEW",
                "HELP_REQUEST",
                req.getId()
        );

        return toDto(req, false);
    }

    @Transactional(readOnly = true)
    public List<HelpRequestResponse> search(String keyword, String category, String status, String priority) {
        return helpRequestRepository.searchRequests(keyword, category, status, priority)
                .stream()
                .map(r -> toDto(r, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public HelpRequestResponse getById(Long id, Long viewerId) {
        HelpRequest req = helpRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        boolean restricted = "PENDING_REVIEW".equals(req.getStatus()) || "REJECTED".equals(req.getStatus());
        boolean isRequester = viewerId != null && req.getRequester().getId().equals(viewerId);
        boolean isAdmin = viewerId != null && userRepository.findById(viewerId)
                .map(u -> "ADMIN".equals(u.getRole().getName().name()))
                .orElse(false);
        if (restricted && !isRequester && !isAdmin) {
            throw new UnauthorizedException("This help request is not publicly available.");
        }
        return toDto(req, isRequester);
    }

    @Transactional(readOnly = true)
    public List<HelpRequestResponse> getMyRequests(Long userId) {
        return helpRequestRepository.findByRequesterIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(r -> toDto(r, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HelpRequestResponse> getAssignedToMe(Long volunteerId) {
        return helpRequestRepository.findByAssignedVolunteerIdOrderByCreatedAtDesc(volunteerId)
                .stream()
                .map(r -> toDto(r, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VolunteerApplicationResponse> getMyApplications(Long volunteerId) {
        return applicationRepository.findByVolunteerIdOrderByCreatedAtDesc(volunteerId)
                .stream()
                .map(this::toAppDto)
                .toList();
    }

    @Transactional
    public VolunteerApplicationResponse applyToHelp(Long helpRequestId, User volunteer, ApplyHelpRequest dto) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));

        if (req.getRequester().getId().equals(volunteer.getId())) {
            throw new BadRequestException("You cannot apply to your own help request.");
        }
        if ("PENDING_REVIEW".equals(req.getStatus())) {
            throw new BadRequestException("This help request is pending administrator approval and cannot receive applications yet.");
        }
        if (!"OPEN".equals(req.getStatus()) && !"PENDING".equals(req.getStatus())) {
            throw new BadRequestException("This help request is no longer accepting applications.");
        }
        if (applicationRepository.existsByHelpRequestIdAndVolunteerId(helpRequestId, volunteer.getId())) {
            throw new BadRequestException("You have already applied to this help request.");
        }

        VolunteerApplication app = new VolunteerApplication();
        app.setHelpRequest(req);
        app.setVolunteer(volunteer);
        app.setMessage(dto != null && dto.getMessage() != null ? dto.getMessage().trim() : "I would like to help!");
        app.setStatus("PENDING");
        app = applicationRepository.save(app);

        if ("OPEN".equals(req.getStatus())) {
            req.setStatus("PENDING");
            helpRequestRepository.save(req);
        }

        notificationService.notify(
                req.getRequester(),
                volunteer,
                "New Volunteer Application",
                volunteer.getFullName() + " offered to help with \"" + req.getTitle() + "\".",
                "VOLUNTEER_APPLIED",
                "HELP_REQUEST",
                req.getId()
        );

        return toAppDto(app);
    }

    @Transactional
    public HelpRequestResponse acceptApplication(Long helpRequestId, Long applicationId, User requester) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        if (!req.getRequester().getId().equals(requester.getId())) {
            throw new UnauthorizedException("Only the requester can accept volunteer applications.");
        }
        if (!"OPEN".equals(req.getStatus()) && !"PENDING".equals(req.getStatus())) {
            throw new BadRequestException("A volunteer has already been assigned or request is closed.");
        }

        VolunteerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        if (!app.getHelpRequest().getId().equals(helpRequestId)) {
            throw new BadRequestException("Application does not belong to this help request.");
        }

        app.setStatus("ACCEPTED");
        applicationRepository.save(app);

        // Reject other pending applications
        List<VolunteerApplication> others = applicationRepository.findByHelpRequestIdOrderByCreatedAtDesc(helpRequestId);
        for (VolunteerApplication other : others) {
            if (!other.getId().equals(applicationId) && "PENDING".equals(other.getStatus())) {
                other.setStatus("REJECTED");
                applicationRepository.save(other);
                notificationService.notify(
                        other.getVolunteer(),
                        "Application Update",
                        "Another volunteer was selected for \"" + req.getTitle() + "\".",
                        "APPLICATION_REJECTED",
                        "HELP_REQUEST",
                        req.getId()
                );
            }
        }

        req.setAssignedVolunteer(app.getVolunteer());
        req.setStatus("ACCEPTED");
        req = helpRequestRepository.save(req);

        notificationService.notify(
                app.getVolunteer(),
                requester,
                "Volunteer Application Accepted!",
                "You were selected to help with \"" + req.getTitle() + "\".",
                "APPLICATION_ACCEPTED",
                "HELP_REQUEST",
                req.getId()
        );

        return toDto(req, true);
    }

    @Transactional
    public void rejectApplication(Long helpRequestId, Long applicationId, User requester) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        if (!req.getRequester().getId().equals(requester.getId())) {
            throw new UnauthorizedException("Only the requester can reject applications.");
        }
        VolunteerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        if (!app.getHelpRequest().getId().equals(helpRequestId)) {
            throw new BadRequestException("Application does not belong to this help request.");
        }
        app.setStatus("REJECTED");
        applicationRepository.save(app);

        notificationService.notify(
                app.getVolunteer(),
                "Application Declined",
                "Your application for \"" + req.getTitle() + "\" was not selected.",
                "APPLICATION_REJECTED",
                "HELP_REQUEST",
                req.getId()
        );
    }

    @Transactional
    public HelpRequestResponse startProgress(Long helpRequestId, User actor) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        boolean isVolunteer = req.getAssignedVolunteer() != null && req.getAssignedVolunteer().getId().equals(actor.getId());
        boolean isRequester = req.getRequester().getId().equals(actor.getId());
        if (!isVolunteer && !isRequester) {
            throw new UnauthorizedException("Only assigned participants can update progress.");
        }
        if (!"ACCEPTED".equals(req.getStatus())) {
            throw new BadRequestException("Request must be in ACCEPTED state to mark In Progress.");
        }
        req.setStatus("IN_PROGRESS");
        req = helpRequestRepository.save(req);

        notificationService.notify(
                isVolunteer ? req.getRequester() : req.getAssignedVolunteer(),
                "Help Request In Progress",
                "\"" + req.getTitle() + "\" is now in progress.",
                "HELP_IN_PROGRESS",
                "HELP_REQUEST",
                req.getId()
        );
        return toDto(req, isRequester);
    }

    @Transactional
    public HelpRequestResponse markVolunteerDone(Long helpRequestId, User volunteer) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        if (req.getAssignedVolunteer() == null || !req.getAssignedVolunteer().getId().equals(volunteer.getId())) {
            throw new UnauthorizedException("Only the assigned volunteer can mark this task completed.");
        }
        if (!"ACCEPTED".equals(req.getStatus()) && !"IN_PROGRESS".equals(req.getStatus())) {
            throw new BadRequestException("Request is not currently active.");
        }
        req.setVolunteerMarkedDone(true);
        req.setStatus("IN_PROGRESS");
        req = helpRequestRepository.save(req);

        notificationService.notify(
                req.getRequester(),
                volunteer,
                "Completion Ready for Confirmation",
                volunteer.getFullName() + " marked \"" + req.getTitle() + "\" as completed. Please confirm to award KindCredits.",
                "HELP_MARKED_DONE",
                "HELP_REQUEST",
                req.getId()
        );
        return toDto(req, false);
    }

    @Transactional
    public HelpRequestResponse confirmCompletion(Long helpRequestId, User requester) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        if (!req.getRequester().getId().equals(requester.getId())) {
            throw new UnauthorizedException("Only the requester can confirm completion.");
        }
        if (req.getAssignedVolunteer() == null) {
            throw new BadRequestException("No volunteer is assigned to this request.");
        }
        if ("COMPLETED".equals(req.getStatus()) || req.isRequesterConfirmed()) {
            throw new BadRequestException("This help request has already been confirmed completed.");
        }

        req.setVolunteerMarkedDone(true);
        req.setRequesterConfirmed(true);
        req.setStatus("COMPLETED");
        req.setCompletedAt(LocalDateTime.now());
        req = helpRequestRepository.save(req);

        User volunteer = req.getAssignedVolunteer();
        walletService.earnCredits(
                volunteer.getId(),
                req.getCreditReward(),
                "Completed help request: " + req.getTitle(),
                "HELP_REQUEST",
                req.getId(),
                "HELP_REWARD_" + req.getId()
        );
        profileService.incrementContributions(volunteer.getId());

        notificationService.notify(
                volunteer,
                requester,
                "Help Exchange Completed!",
                requester.getFullName() + " confirmed completion of \"" + req.getTitle() + "\".",
                "HELP_COMPLETED",
                "HELP_REQUEST",
                req.getId()
        );

        return toDto(req, true);
    }

    @Transactional
    public HelpRequestResponse cancelRequest(Long helpRequestId, User actor) {
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        boolean isAdmin = "ADMIN".equals(actor.getRole().getName().name());
        if (!req.getRequester().getId().equals(actor.getId()) && !isAdmin) {
            throw new UnauthorizedException("Only the requester or admin can cancel this request.");
        }
        if ("COMPLETED".equals(req.getStatus()) || "CANCELLED".equals(req.getStatus()) || "REJECTED".equals(req.getStatus())) {
            throw new BadRequestException("Completed, rejected, or already cancelled requests cannot be cancelled.");
        }

        boolean refundEligible = "PENDING_REVIEW".equals(req.getStatus())
                || "OPEN".equals(req.getStatus())
                || "PENDING".equals(req.getStatus());
        req.setStatus("CANCELLED");
        req = helpRequestRepository.save(req);

        if (refundEligible) {
            walletService.refundCredits(
                    req.getRequester().getId(),
                    req.getCreditCost(),
                    "Refund for cancelled help request: " + req.getTitle(),
                    "HELP_REQUEST",
                    req.getId(),
                    "HELP_REFUND_" + req.getId()
            );
        }

        return toDto(req, true);
    }

    @Transactional(readOnly = true)
    public List<HelpRequestResponse> getPendingReviewRequests() {
        return helpRequestRepository.findPendingReviewUrgentFirst()
                .stream()
                .map(r -> toDto(r, false))
                .toList();
    }

    @Transactional
    public HelpRequestResponse approvePendingRequest(Long helpRequestId, User admin) {
        if (admin == null || !"ADMIN".equals(admin.getRole().getName().name())) {
            throw new UnauthorizedException("Only administrators can approve help requests.");
        }
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        if (!"PENDING_REVIEW".equals(req.getStatus())) {
            throw new BadRequestException("Only pending help requests can be approved (current status: " + req.getStatus() + ").");
        }

        req.setStatus("OPEN");
        req.setAdminDecision("APPROVED");
        req.setRejectionReason(null);
        req.setReviewedBy(admin);
        req.setReviewedAt(LocalDateTime.now());
        req = helpRequestRepository.save(req);

        notificationService.notifyUnique(
                req.getRequester(),
                admin,
                "Help Request Approved!",
                "Your help request \"" + req.getTitle() + "\" has been approved by an administrator and is now visible to volunteers.",
                "HELP_APPROVED",
                "HELP_REQUEST",
                req.getId()
        );
        return toDto(req, false);
    }

    @Transactional
    public HelpRequestResponse rejectPendingRequest(Long helpRequestId, User admin, String reason) {
        if (admin == null || !"ADMIN".equals(admin.getRole().getName().name())) {
            throw new UnauthorizedException("Only administrators can reject help requests.");
        }
        if (reason == null || reason.trim().length() < 5) {
            throw new BadRequestException("Please provide a rejection reason (at least 5 characters).");
        }
        HelpRequest req = helpRequestRepository.findById(helpRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
        if (!"PENDING_REVIEW".equals(req.getStatus())) {
            throw new BadRequestException("Only pending help requests can be rejected (current status: " + req.getStatus() + ").");
        }

        req.setStatus("REJECTED");
        req.setAdminDecision("REJECTED");
        req.setRejectionReason(reason.trim());
        req.setReviewedBy(admin);
        req.setReviewedAt(LocalDateTime.now());
        req = helpRequestRepository.save(req);

        walletService.refundCredits(
                req.getRequester().getId(),
                req.getCreditCost(),
                "Refund for rejected help request: " + req.getTitle(),
                "HELP_REQUEST",
                req.getId(),
                "HELP_REJECT_REFUND_" + req.getId()
        );

        notificationService.notifyUnique(
                req.getRequester(),
                admin,
                "Help Request Not Approved",
                "Your help request \"" + req.getTitle() + "\" was rejected: " + req.getRejectionReason()
                        + ". Your " + req.getCreditCost() + " KindCredits have been refunded.",
                "HELP_REJECTED",
                "HELP_REQUEST",
                req.getId()
        );
        return toDto(req, false);
    }

    public HelpRequestResponse toDto(HelpRequest r, boolean includeApps) {
        HelpRequestResponse dto = new HelpRequestResponse();
        dto.setId(r.getId());
        dto.setRequesterId(r.getRequester().getId());
        dto.setRequesterName(r.getRequester().getFullName());
        if (r.getRequester().getProfile() != null) {
            dto.setRequesterAvatarUrl(r.getRequester().getProfile().getAvatarUrl());
        }
        if (r.getAssignedVolunteer() != null) {
            dto.setAssignedVolunteerId(r.getAssignedVolunteer().getId());
            dto.setAssignedVolunteerName(r.getAssignedVolunteer().getFullName());
            if (r.getAssignedVolunteer().getProfile() != null) {
                dto.setAssignedVolunteerAvatarUrl(r.getAssignedVolunteer().getProfile().getAvatarUrl());
            }
        }
        dto.setTitle(r.getTitle());
        dto.setDescription(r.getDescription());
        dto.setCategory(r.getCategory());
        dto.setLocation(r.getLocation());
        dto.setPriority(r.getPriority());
        dto.setStatus(r.getStatus());
        dto.setCreditCost(r.getCreditCost());
        dto.setCreditReward(r.getCreditReward());
        dto.setRequesterConfirmed(r.isRequesterConfirmed());
        dto.setVolunteerMarkedDone(r.isVolunteerMarkedDone());
        dto.setCreatedAt(r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");
        dto.setCompletedAt(r.getCompletedAt() != null ? r.getCompletedAt().toString() : null);
        dto.setAdminDecision(r.getAdminDecision());
        dto.setRejectionReason(r.getRejectionReason());
        if (r.getReviewedBy() != null) {
            dto.setReviewedByName(r.getReviewedBy().getFullName());
        }
        dto.setReviewedAt(r.getReviewedAt() != null ? r.getReviewedAt().toString() : null);
        long waitMins = r.getCreatedAt() != null ? Math.max(0, Duration.between(r.getCreatedAt(), LocalDateTime.now()).toMinutes()) : 0;
        dto.setWaitingMinutes(waitMins);
        if (waitMins < 1) {
            dto.setWaitingLabel("< 1 min");
        } else if (waitMins < 60) {
            dto.setWaitingLabel(waitMins + " min" + (waitMins == 1 ? "" : "s"));
        } else {
            long hrs = waitMins / 60;
            dto.setWaitingLabel(hrs + " hr" + (hrs == 1 ? "" : "s"));
        }

        List<VolunteerApplication> apps = applicationRepository.findByHelpRequestIdOrderByCreatedAtDesc(r.getId());
        dto.setApplicationCount(apps.size());
        if (includeApps) {
            dto.setApplications(apps.stream().map(this::toAppDto).toList());
        }
        return dto;
    }

    public VolunteerApplicationResponse toAppDto(VolunteerApplication a) {
        VolunteerApplicationResponse dto = new VolunteerApplicationResponse();
        dto.setId(a.getId());
        dto.setHelpRequestId(a.getHelpRequest().getId());
        dto.setVolunteerId(a.getVolunteer().getId());
        dto.setVolunteerName(a.getVolunteer().getFullName());
        if (a.getVolunteer().getProfile() != null) {
            dto.setVolunteerAvatarUrl(a.getVolunteer().getProfile().getAvatarUrl());
            dto.setVolunteerRating(a.getVolunteer().getProfile().getAverageRating());
        }
        dto.setMessage(a.getMessage());
        dto.setStatus(a.getStatus());
        dto.setCreatedAt(a.getCreatedAt() != null ? a.getCreatedAt().toString() : "");
        return dto;
    }
}
