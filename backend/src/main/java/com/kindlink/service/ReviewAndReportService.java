package com.kindlink.service;

import com.kindlink.dto.CommunityDtos.*;
import com.kindlink.entity.*;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewAndReportService {

    private final ReviewRepository reviewRepository;
    private final ReportRepository reportRepository;
    private final HelpRequestRepository helpRequestRepository;
    private final SkillExchangeRequestRepository skillExchangeRepository;
    private final BorrowingRequestRepository borrowingRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;

    public ReviewAndReportService(ReviewRepository reviewRepository,
                                  ReportRepository reportRepository,
                                  HelpRequestRepository helpRequestRepository,
                                  SkillExchangeRequestRepository skillExchangeRepository,
                                  BorrowingRequestRepository borrowingRepository,
                                  UserRepository userRepository,
                                  UserProfileRepository profileRepository) {
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
        this.helpRequestRepository = helpRequestRepository;
        this.skillExchangeRepository = skillExchangeRepository;
        this.borrowingRepository = borrowingRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public ReviewResponse submitReview(User reviewer, CreateReviewRequest req) {
        String type = req.getExchangeType().trim().toUpperCase();
        if (reviewRepository.existsByReviewerIdAndExchangeTypeAndExchangeId(reviewer.getId(), type, req.getExchangeId())) {
            throw new BadRequestException("You have already submitted feedback for this exchange.");
        }

        User targetUser = resolveCompletedExchangePartner(reviewer.getId(), type, req.getExchangeId());

        Review review = new Review();
        review.setReviewer(reviewer);
        review.setTargetUser(targetUser);
        review.setExchangeType(type);
        review.setExchangeId(req.getExchangeId());
        review.setRating(req.getRating());
        review.setComment(req.getComment() != null ? req.getComment().trim() : null);
        review = reviewRepository.save(review);

        recalculateUserRating(targetUser.getId());
        return toReviewDto(review);
    }

    private User resolveCompletedExchangePartner(Long reviewerId, String type, Long exchangeId) {
        switch (type) {
            case "HELP" -> {
                HelpRequest hr = helpRequestRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Help request not found."));
                if (!"COMPLETED".equals(hr.getStatus())) {
                    throw new BadRequestException("Reviews are only allowed after a help request is completed.");
                }
                if (hr.getRequester().getId().equals(reviewerId) && hr.getAssignedVolunteer() != null) {
                    return hr.getAssignedVolunteer();
                } else if (hr.getAssignedVolunteer() != null && hr.getAssignedVolunteer().getId().equals(reviewerId)) {
                    return hr.getRequester();
                }
                throw new UnauthorizedException("Only participants of this completed help exchange can leave a review.");
            }
            case "SKILL" -> {
                SkillExchangeRequest sx = skillExchangeRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Skill exchange not found."));
                if (!"COMPLETED".equals(sx.getStatus())) {
                    throw new BadRequestException("Reviews are only allowed after a skill session is completed.");
                }
                if (sx.getLearner().getId().equals(reviewerId)) {
                    return sx.getSkill().getTeacher();
                } else if (sx.getSkill().getTeacher().getId().equals(reviewerId)) {
                    return sx.getLearner();
                }
                throw new UnauthorizedException("Only participants of this completed skill session can leave a review.");
            }
            case "RESOURCE" -> {
                BorrowingRequest br = borrowingRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Borrowing record not found."));
                if (!"RETURNED".equals(br.getStatus())) {
                    throw new BadRequestException("Reviews are only allowed after the borrowed resource is returned.");
                }
                if (br.getBorrower().getId().equals(reviewerId)) {
                    return br.getResource().getOwner();
                } else if (br.getResource().getOwner().getId().equals(reviewerId)) {
                    return br.getBorrower();
                }
                throw new UnauthorizedException("Only participants of this resource exchange can leave a review.");
            }
            default -> throw new BadRequestException("Invalid exchange type. Use HELP, SKILL, or RESOURCE.");
        }
    }

    private void recalculateUserRating(Long userId) {
        List<Review> reviews = reviewRepository.findByTargetUserIdOrderByCreatedAtDesc(userId);
        profileRepository.findByUserId(userId).ifPresent(profile -> {
            int count = reviews.size();
            double avg = count == 0 ? 0.0 : reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
            profile.setTotalReviews(count);
            profile.setAverageRating(Math.round(avg * 10.0) / 10.0);
            profileRepository.save(profile);
        });
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsForUser(Long userId) {
        return reviewRepository.findByTargetUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toReviewDto)
                .toList();
    }

    @Transactional
    public ReportResponse submitReport(User reporter, CreateReportRequest req) {
        Report report = new Report();
        report.setReporter(reporter);
        report.setTargetType(req.getTargetType().toUpperCase());
        report.setTargetId(req.getTargetId());
        report.setReason(req.getReason().trim());
        report.setStatus("OPEN");
        if (req.getReportedUserId() != null) {
            User reported = userRepository.findById(req.getReportedUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Reported user not found."));
            report.setReportedUser(reported);
        }
        report = reportRepository.save(report);
        return toReportDto(report);
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> getAllReports() {
        return reportRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toReportDto)
                .toList();
    }

    @Transactional
    public ReportResponse resolveReport(Long reportId, ResolveReportRequest req) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        String status = req.getStatus().trim().toUpperCase();
        if (!"REVIEWED".equals(status) && !"DISMISSED".equals(status)) {
            throw new BadRequestException("Report status must be REVIEWED or DISMISSED.");
        }
        report.setStatus(status);
        report.setAdminNote(req.getAdminNote() != null ? req.getAdminNote().trim() : null);
        report.setResolvedAt(LocalDateTime.now());
        if (req.isSuspendReportedUser() && report.getReportedUser() != null) {
            User reported = report.getReportedUser();
            if (!"ADMIN".equals(reported.getRole().getName().name())) {
                reported.setActive(false);
                userRepository.save(reported);
            }
        }
        return toReportDto(reportRepository.save(report));
    }

    public ReviewResponse toReviewDto(Review r) {
        ReviewResponse dto = new ReviewResponse();
        dto.setId(r.getId());
        dto.setReviewerId(r.getReviewer().getId());
        dto.setReviewerName(r.getReviewer().getFullName());
        dto.setTargetUserId(r.getTargetUser().getId());
        dto.setTargetUserName(r.getTargetUser().getFullName());
        dto.setExchangeType(r.getExchangeType());
        dto.setExchangeId(r.getExchangeId());
        dto.setRating(r.getRating());
        dto.setComment(r.getComment());
        dto.setCreatedAt(r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");
        return dto;
    }

    public ReportResponse toReportDto(Report r) {
        ReportResponse dto = new ReportResponse();
        dto.setId(r.getId());
        dto.setReporterId(r.getReporter().getId());
        dto.setReporterName(r.getReporter().getFullName());
        if (r.getReportedUser() != null) {
            dto.setReportedUserId(r.getReportedUser().getId());
            dto.setReportedUserName(r.getReportedUser().getFullName());
        }
        dto.setTargetType(r.getTargetType());
        dto.setTargetId(r.getTargetId());
        dto.setReason(r.getReason());
        dto.setStatus(r.getStatus());
        dto.setAdminNote(r.getAdminNote());
        dto.setCreatedAt(r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");
        return dto;
    }
}
