package com.kindlink.service;

import com.kindlink.dto.SkillDtos.*;
import com.kindlink.entity.Skill;
import com.kindlink.entity.SkillExchangeRequest;
import com.kindlink.entity.User;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.SkillExchangeRequestRepository;
import com.kindlink.repository.SkillRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SkillExchangeService {

    private final SkillRepository skillRepository;
    private final SkillExchangeRequestRepository exchangeRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final ProfileService profileService;
    private final FileStorageService fileStorageService;

    @Value("${kindlink.credits.skill-book-cost:10}")
    private int defaultBookCost;

    @Value("${kindlink.credits.skill-complete-reward:15}")
    private int defaultCompleteReward;

    public SkillExchangeService(SkillRepository skillRepository,
                                SkillExchangeRequestRepository exchangeRepository,
                                WalletService walletService,
                                NotificationService notificationService,
                                ProfileService profileService,
                                FileStorageService fileStorageService) {
        this.skillRepository = skillRepository;
        this.exchangeRepository = exchangeRepository;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.profileService = profileService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public SkillResponse createSkill(User teacher, CreateSkillRequest dto) {
        return createSkill(teacher, dto, null, null);
    }

    @Transactional
    public SkillResponse createSkill(User teacher, CreateSkillRequest dto, MultipartFile videoFile, MultipartFile thumbnailFile) {
        Skill skill = new Skill();
        skill.setTeacher(teacher);
        applySkillFields(skill, dto);
        if (videoFile != null && !videoFile.isEmpty()) {
            skill.setVideoUrl(fileStorageService.storeVideo(videoFile, "videos"));
        }
        if (thumbnailFile != null && !thumbnailFile.isEmpty()) {
            skill.setVideoThumbnailUrl(fileStorageService.storeImage(thumbnailFile, "thumbnails"));
        }
        skill.setActive(true);
        skill = skillRepository.save(skill);
        return toSkillDto(skill, teacher.getId());
    }

    @Transactional
    public SkillResponse updateSkill(Long skillId, User teacher, CreateSkillRequest dto, MultipartFile videoFile, MultipartFile thumbnailFile) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        if (!skill.getTeacher().getId().equals(teacher.getId())) {
            throw new UnauthorizedException("Only the skill owner can edit this listing.");
        }
        applySkillFields(skill, dto);
        if (videoFile != null && !videoFile.isEmpty()) {
            String oldVideo = skill.getVideoUrl();
            skill.setVideoUrl(fileStorageService.storeVideo(videoFile, "videos"));
            fileStorageService.deleteLocalUpload(oldVideo);
        }
        if (thumbnailFile != null && !thumbnailFile.isEmpty()) {
            String oldThumb = skill.getVideoThumbnailUrl();
            skill.setVideoThumbnailUrl(fileStorageService.storeImage(thumbnailFile, "thumbnails"));
            fileStorageService.deleteLocalUpload(oldThumb);
        }
        skill = skillRepository.save(skill);
        return toSkillDto(skill, teacher.getId());
    }

    @Transactional
    public SkillResponse toggleVideoVisibility(Long skillId, User teacher) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        if (!skill.getTeacher().getId().equals(teacher.getId())) {
            throw new UnauthorizedException("Only the skill owner can change video visibility.");
        }
        skill.setVideoVisible(!skill.isVideoVisible());
        return toSkillDto(skillRepository.save(skill), teacher.getId());
    }

    @Transactional
    public SkillResponse removeVideo(Long skillId, User teacher) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        if (!skill.getTeacher().getId().equals(teacher.getId())) {
            throw new UnauthorizedException("Only the skill owner can remove this video.");
        }
        fileStorageService.deleteLocalUpload(skill.getVideoUrl());
        fileStorageService.deleteLocalUpload(skill.getVideoThumbnailUrl());
        skill.setVideoUrl(null);
        skill.setVideoThumbnailUrl(null);
        skill.setVideoTitle(null);
        return toSkillDto(skillRepository.save(skill), teacher.getId());
    }

    private void applySkillFields(Skill skill, CreateSkillRequest dto) {
        skill.setTitle(dto.getTitle().trim());
        skill.setCategory(dto.getCategory().trim());
        skill.setProficiencyLevel(dto.getProficiencyLevel() != null ? dto.getProficiencyLevel().toUpperCase() : "INTERMEDIATE");
        skill.setDescription(dto.getDescription().trim());
        skill.setSkillsWantedInReturn(dto.getSkillsWantedInReturn() != null ? dto.getSkillsWantedInReturn().trim() : null);
        skill.setAvailability(dto.getAvailability() != null && !dto.getAvailability().isBlank() ? dto.getAvailability().trim() : "Flexible");
        skill.setTeachingMode(normalizeTeachingMode(dto.getTeachingMode()));
        skill.setTeachingLanguage(dto.getTeachingLanguage() != null && !dto.getTeachingLanguage().isBlank() ? dto.getTeachingLanguage().trim() : "English");
        skill.setSessionDuration(dto.getSessionDuration() != null && !dto.getSessionDuration().isBlank() ? dto.getSessionDuration().trim() : "60 mins");
        skill.setVideoTitle(dto.getVideoTitle() != null && !dto.getVideoTitle().isBlank() ? dto.getVideoTitle().trim() : null);
        if (dto.getVideoVisible() != null) {
            skill.setVideoVisible(dto.getVideoVisible());
        }
    }

    private String normalizeTeachingMode(String mode) {
        if (mode == null || mode.isBlank()) return "BOTH";
        String upper = mode.trim().toUpperCase();
        if (!"ONLINE".equals(upper) && !"OFFLINE".equals(upper) && !"BOTH".equals(upper)) {
            throw new BadRequestException("Teaching mode must be ONLINE, OFFLINE, or BOTH.");
        }
        return upper;
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> searchSkills(String keyword, String category) {
        return searchSkills(keyword, category, null, null);
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> searchSkills(String keyword, String category, String teachingMode, Long viewerId) {
        String normalizedMode = (teachingMode != null && !teachingMode.isBlank()) ? teachingMode.trim().toUpperCase() : null;
        return skillRepository.searchSkills(keyword, category, normalizedMode)
                .stream()
                .map(s -> toSkillDto(s, viewerId))
                .toList();
    }

    @Transactional(readOnly = true)
    public SkillResponse getSkillById(Long id, Long viewerId) {
        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        return toSkillDto(skill, viewerId);
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> getMySkills(Long teacherId) {
        return skillRepository.findByTeacherIdOrderByCreatedAtDesc(teacherId)
                .stream()
                .map(s -> toSkillDto(s, teacherId))
                .toList();
    }

    @Transactional
    public void deactivateSkill(Long skillId, User actor) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found."));
        boolean isAdmin = "ADMIN".equals(actor.getRole().getName().name());
        if (!skill.getTeacher().getId().equals(actor.getId()) && !isAdmin) {
            throw new UnauthorizedException("You can only remove your own skill listings.");
        }
        skill.setActive(false);
        skillRepository.save(skill);
    }

    @Transactional
    public SkillExchangeResponse requestSession(Long skillId, User learner, CreateSkillExchangeRequest dto) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        if (!skill.isActive()) {
            throw new BadRequestException("This skill listing is no longer active.");
        }
        if (skill.getTeacher().getId().equals(learner.getId())) {
            throw new BadRequestException("You cannot request a learning session for your own skill.");
        }

        String preferredMode = dto.getPreferredMode() != null && !dto.getPreferredMode().isBlank()
                ? dto.getPreferredMode().trim().toUpperCase()
                : ("OFFLINE".equals(skill.getTeachingMode()) ? "OFFLINE" : "ONLINE");
        if (!"ONLINE".equals(preferredMode) && !"OFFLINE".equals(preferredMode)) {
            throw new BadRequestException("Preferred learning mode must be ONLINE or OFFLINE.");
        }
        if ("ONLINE".equals(skill.getTeachingMode()) && "OFFLINE".equals(preferredMode)) {
            throw new BadRequestException("This teacher only offers ONLINE sessions for this skill.");
        }
        if ("OFFLINE".equals(skill.getTeachingMode()) && "ONLINE".equals(preferredMode)) {
            throw new BadRequestException("This teacher only offers OFFLINE sessions for this skill.");
        }

        int cost = walletService.getRuleAmount(WalletService.RULE_SKILL_BOOK_COST, defaultBookCost);
        int reward = walletService.getRuleAmount(WalletService.RULE_SKILL_COMPLETE_REWARD, defaultCompleteReward);

        SkillExchangeRequest ex = new SkillExchangeRequest();
        ex.setSkill(skill);
        ex.setLearner(learner);
        ex.setOfferedSkillNote(dto.getOfferedSkillNote() != null ? dto.getOfferedSkillNote().trim() : null);
        ex.setMessage(dto.getMessage() != null ? dto.getMessage().trim() : "I would love to learn this skill!");
        ex.setScheduledDate(dto.getScheduledDate() != null ? dto.getScheduledDate().trim() : null);
        ex.setPreferredMode(preferredMode);
        ex.setStatus("PENDING");
        ex.setCreditCost(cost);
        ex.setCreditReward(reward);
        ex = exchangeRepository.save(ex);

        walletService.spendCredits(
                learner.getId(),
                cost,
                "Booked skill session (" + preferredMode + "): " + skill.getTitle(),
                "SKILL_EXCHANGE",
                ex.getId(),
                "SKILL_BOOK_" + ex.getId()
        );

        notificationService.notify(
                skill.getTeacher(),
                learner,
                "New Skill Exchange Invitation",
                learner.getFullName() + " requested a " + preferredMode + " session for \"" + skill.getTitle() + "\".",
                "SKILL_REQUESTED",
                "SKILL_EXCHANGE",
                ex.getId()
        );

        return toExchangeDto(ex);
    }

    @Transactional(readOnly = true)
    public List<SkillExchangeResponse> getMyLearningRequests(Long learnerId) {
        return exchangeRepository.findByLearnerIdOrderByCreatedAtDesc(learnerId)
                .stream()
                .map(this::toExchangeDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SkillExchangeResponse> getIncomingRequests(Long teacherId) {
        return exchangeRepository.findBySkillTeacherIdOrderByCreatedAtDesc(teacherId)
                .stream()
                .map(this::toExchangeDto)
                .toList();
    }

    @Transactional
    public SkillExchangeResponse acceptRequest(Long exchangeId, User teacher, ScheduleSessionRequest scheduleReq) {
        SkillExchangeRequest ex = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill exchange request not found."));
        if (!ex.getSkill().getTeacher().getId().equals(teacher.getId())) {
            throw new UnauthorizedException("Only the skill teacher can accept this request.");
        }
        if (!"PENDING".equals(ex.getStatus()) && !"ACCEPTED".equals(ex.getStatus())) {
            throw new BadRequestException("Request is not in a pending state.");
        }

        if (scheduleReq != null && scheduleReq.getScheduledDate() != null && !scheduleReq.getScheduledDate().isBlank()) {
            ex.setScheduledDate(scheduleReq.getScheduledDate().trim());
            ex.setStatus("SCHEDULED");
        } else if (ex.getScheduledDate() != null && !ex.getScheduledDate().isBlank()) {
            ex.setStatus("SCHEDULED");
        } else {
            ex.setStatus("ACCEPTED");
        }
        ex = exchangeRepository.save(ex);

        notificationService.notify(
                ex.getLearner(),
                teacher,
                "Skill Session Accepted!",
                teacher.getFullName() + " accepted your " + ex.getPreferredMode() + " request for \"" + ex.getSkill().getTitle() + "\""
                        + (ex.getScheduledDate() != null ? " (Scheduled: " + ex.getScheduledDate() + ")" : "."),
                "SKILL_ACCEPTED",
                "SKILL_EXCHANGE",
                ex.getId()
        );

        return toExchangeDto(ex);
    }

    @Transactional
    public SkillExchangeResponse rejectRequest(Long exchangeId, User teacher) {
        SkillExchangeRequest ex = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill exchange request not found."));
        if (!ex.getSkill().getTeacher().getId().equals(teacher.getId())) {
            throw new UnauthorizedException("Only the skill teacher can reject this request.");
        }
        if (!"PENDING".equals(ex.getStatus())) {
            throw new BadRequestException("Only pending requests can be rejected.");
        }
        ex.setStatus("REJECTED");
        ex = exchangeRepository.save(ex);

        walletService.refundCredits(
                ex.getLearner().getId(),
                ex.getCreditCost(),
                "Refund for declined skill session: " + ex.getSkill().getTitle(),
                "SKILL_EXCHANGE",
                ex.getId(),
                "SKILL_REFUND_" + ex.getId()
        );

        notificationService.notify(
                ex.getLearner(),
                teacher,
                "Skill Session Declined",
                teacher.getFullName() + " declined your request for \"" + ex.getSkill().getTitle() + "\". Credits refunded.",
                "SKILL_REJECTED",
                "SKILL_EXCHANGE",
                ex.getId()
        );

        return toExchangeDto(ex);
    }

    @Transactional
    public SkillExchangeResponse markTeacherDone(Long exchangeId, User teacher) {
        SkillExchangeRequest ex = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill exchange request not found."));
        if (!ex.getSkill().getTeacher().getId().equals(teacher.getId())) {
            throw new UnauthorizedException("Only the teacher can mark the session taught.");
        }
        if (!"ACCEPTED".equals(ex.getStatus()) && !"SCHEDULED".equals(ex.getStatus())) {
            throw new BadRequestException("Session must be accepted or scheduled first.");
        }
        ex.setTeacherMarkedDone(true);
        ex = exchangeRepository.save(ex);

        notificationService.notify(
                ex.getLearner(),
                teacher,
                "Confirm Skill Session Completion",
                teacher.getFullName() + " marked \"" + ex.getSkill().getTitle() + "\" as completed. Please confirm!",
                "SKILL_MARKED_DONE",
                "SKILL_EXCHANGE",
                ex.getId()
        );

        return toExchangeDto(ex);
    }

    @Transactional
    public SkillExchangeResponse confirmCompleted(Long exchangeId, User learner) {
        SkillExchangeRequest ex = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill exchange request not found."));
        if (!ex.getLearner().getId().equals(learner.getId())) {
            throw new UnauthorizedException("Only the learner can confirm session completion.");
        }
        if (!"ACCEPTED".equals(ex.getStatus()) && !"SCHEDULED".equals(ex.getStatus())) {
            throw new BadRequestException("Session cannot be confirmed in its current state.");
        }
        if ("COMPLETED".equals(ex.getStatus()) || ex.isLearnerConfirmed()) {
            throw new BadRequestException("Session is already confirmed completed.");
        }

        ex.setTeacherMarkedDone(true);
        ex.setLearnerConfirmed(true);
        ex.setStatus("COMPLETED");
        ex.setCompletedAt(LocalDateTime.now());
        ex = exchangeRepository.save(ex);

        User teacher = ex.getSkill().getTeacher();
        walletService.earnCredits(
                teacher.getId(),
                ex.getCreditReward(),
                "Taught skill session: " + ex.getSkill().getTitle(),
                "SKILL_EXCHANGE",
                ex.getId(),
                "SKILL_REWARD_" + ex.getId()
        );
        profileService.incrementContributions(teacher.getId());

        notificationService.notify(
                teacher,
                learner,
                "Skill Exchange Completed!",
                learner.getFullName() + " confirmed completion of \"" + ex.getSkill().getTitle() + "\".",
                "SKILL_COMPLETED",
                "SKILL_EXCHANGE",
                ex.getId()
        );

        return toExchangeDto(ex);
    }

    public SkillResponse toSkillDto(Skill s) {
        return toSkillDto(s, null);
    }

    public SkillResponse toSkillDto(Skill s, Long viewerId) {
        SkillResponse dto = new SkillResponse();
        dto.setId(s.getId());
        dto.setTeacherId(s.getTeacher().getId());
        dto.setTeacherName(s.getTeacher().getFullName());
        if (s.getTeacher().getProfile() != null) {
            dto.setTeacherAvatarUrl(s.getTeacher().getProfile().getAvatarUrl());
            dto.setTeacherRating(s.getTeacher().getProfile().getAverageRating());
            dto.setTeacherLocation(s.getTeacher().getProfile().getLocation());
        }
        dto.setTitle(s.getTitle());
        dto.setCategory(s.getCategory());
        dto.setProficiencyLevel(s.getProficiencyLevel());
        dto.setDescription(s.getDescription());
        dto.setSkillsWantedInReturn(s.getSkillsWantedInReturn());
        dto.setAvailability(s.getAvailability());
        dto.setTeachingMode(s.getTeachingMode());
        dto.setTeachingLanguage(s.getTeachingLanguage());
        dto.setSessionDuration(s.getSessionDuration());
        dto.setVideoVisible(s.isVideoVisible());
        boolean isOwner = viewerId != null && s.getTeacher().getId().equals(viewerId);
        if (s.isVideoVisible() || isOwner) {
            dto.setVideoTitle(s.getVideoTitle());
            dto.setVideoUrl(s.getVideoUrl());
            dto.setVideoThumbnailUrl(s.getVideoThumbnailUrl());
        }
        dto.setActive(s.isActive());
        dto.setCreatedAt(s.getCreatedAt() != null ? s.getCreatedAt().toString() : "");
        return dto;
    }

    public SkillExchangeResponse toExchangeDto(SkillExchangeRequest ex) {
        SkillExchangeResponse dto = new SkillExchangeResponse();
        dto.setId(ex.getId());
        dto.setSkillId(ex.getSkill().getId());
        dto.setSkillTitle(ex.getSkill().getTitle());
        dto.setSkillCategory(ex.getSkill().getCategory());
        dto.setTeacherId(ex.getSkill().getTeacher().getId());
        dto.setTeacherName(ex.getSkill().getTeacher().getFullName());
        if (ex.getSkill().getTeacher().getProfile() != null) {
            dto.setTeacherAvatarUrl(ex.getSkill().getTeacher().getProfile().getAvatarUrl());
        }
        dto.setLearnerId(ex.getLearner().getId());
        dto.setLearnerName(ex.getLearner().getFullName());
        if (ex.getLearner().getProfile() != null) {
            dto.setLearnerAvatarUrl(ex.getLearner().getProfile().getAvatarUrl());
        }
        dto.setOfferedSkillNote(ex.getOfferedSkillNote());
        dto.setMessage(ex.getMessage());
        dto.setScheduledDate(ex.getScheduledDate());
        dto.setPreferredMode(ex.getPreferredMode());
        dto.setStatus(ex.getStatus());
        dto.setCreditCost(ex.getCreditCost());
        dto.setCreditReward(ex.getCreditReward());
        dto.setLearnerConfirmed(ex.isLearnerConfirmed());
        dto.setTeacherMarkedDone(ex.isTeacherMarkedDone());
        dto.setCreatedAt(ex.getCreatedAt() != null ? ex.getCreatedAt().toString() : "");
        dto.setCompletedAt(ex.getCompletedAt() != null ? ex.getCompletedAt().toString() : null);
        return dto;
    }
}
