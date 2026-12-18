package com.kindlink.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class CommunityDtos {

    public static class NotificationResponse {
        private Long id;
        private String title;
        private String message;
        private String notificationType;
        private String referenceType;
        private Long referenceId;
        private String actorAvatarUrl;
        private boolean read;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getNotificationType() { return notificationType; }
        public void setNotificationType(String notificationType) { this.notificationType = notificationType; }
        public String getReferenceType() { return referenceType; }
        public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
        public Long getReferenceId() { return referenceId; }
        public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }
        public String getActorAvatarUrl() { return actorAvatarUrl; }
        public void setActorAvatarUrl(String actorAvatarUrl) { this.actorAvatarUrl = actorAvatarUrl; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateReviewRequest {
        @NotBlank(message = "Exchange type is required")
        private String exchangeType; // HELP, SKILL, RESOURCE

        @NotNull(message = "Exchange ID is required")
        private Long exchangeId;

        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        private int rating;

        @Size(max = 600, message = "Review comment cannot exceed 600 characters")
        private String comment;

        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public Long getExchangeId() { return exchangeId; }
        public void setExchangeId(Long exchangeId) { this.exchangeId = exchangeId; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class ReviewResponse {
        private Long id;
        private Long reviewerId;
        private String reviewerName;
        private Long targetUserId;
        private String targetUserName;
        private String exchangeType;
        private Long exchangeId;
        private int rating;
        private String comment;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getReviewerId() { return reviewerId; }
        public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
        public String getReviewerName() { return reviewerName; }
        public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
        public Long getTargetUserId() { return targetUserId; }
        public void setTargetUserId(Long targetUserId) { this.targetUserId = targetUserId; }
        public String getTargetUserName() { return targetUserName; }
        public void setTargetUserName(String targetUserName) { this.targetUserName = targetUserName; }
        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public Long getExchangeId() { return exchangeId; }
        public void setExchangeId(Long exchangeId) { this.exchangeId = exchangeId; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateReportRequest {
        @NotBlank(message = "Target type is required")
        private String targetType;

        @NotNull(message = "Target ID is required")
        private Long targetId;

        private Long reportedUserId;

        @NotBlank(message = "Reason is required")
        @Size(min = 5, max = 500, message = "Reason must be between 5 and 500 characters")
        private String reason;

        public String getTargetType() { return targetType; }
        public void setTargetType(String targetType) { this.targetType = targetType; }
        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }
        public Long getReportedUserId() { return reportedUserId; }
        public void setReportedUserId(Long reportedUserId) { this.reportedUserId = reportedUserId; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class ResolveReportRequest {
        @NotBlank(message = "Status is required")
        private String status; // REVIEWED or DISMISSED
        private String adminNote;
        private boolean suspendReportedUser;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getAdminNote() { return adminNote; }
        public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
        public boolean isSuspendReportedUser() { return suspendReportedUser; }
        public void setSuspendReportedUser(boolean suspendReportedUser) { this.suspendReportedUser = suspendReportedUser; }
    }

    public static class ReportResponse {
        private Long id;
        private Long reporterId;
        private String reporterName;
        private Long reportedUserId;
        private String reportedUserName;
        private String targetType;
        private Long targetId;
        private String reason;
        private String status;
        private String adminNote;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getReporterId() { return reporterId; }
        public void setReporterId(Long reporterId) { this.reporterId = reporterId; }
        public String getReporterName() { return reporterName; }
        public void setReporterName(String reporterName) { this.reporterName = reporterName; }
        public Long getReportedUserId() { return reportedUserId; }
        public void setReportedUserId(Long reportedUserId) { this.reportedUserId = reportedUserId; }
        public String getReportedUserName() { return reportedUserName; }
        public void setReportedUserName(String reportedUserName) { this.reportedUserName = reportedUserName; }
        public String getTargetType() { return targetType; }
        public void setTargetType(String targetType) { this.targetType = targetType; }
        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getAdminNote() { return adminNote; }
        public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class CategoryDto {
        private Long id;
        @NotBlank(message = "Category name is required")
        private String name;
        @NotBlank(message = "Module type is required")
        private String moduleType;
        private String description;
        private boolean active = true;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getModuleType() { return moduleType; }
        public void setModuleType(String moduleType) { this.moduleType = moduleType; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
    }

    public static class AdminStatsResponse {
        private long totalUsers;
        private long activeUsers;
        private long totalHelpRequests;
        private long pendingHelpRequests;
        private long completedExchanges;
        private long totalSkillSessions;
        private long totalResourceListings;
        private long openReports;
        private long totalCreditsDistributed;

        public long getTotalUsers() { return totalUsers; }
        public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
        public long getActiveUsers() { return activeUsers; }
        public void setActiveUsers(long activeUsers) { this.activeUsers = activeUsers; }
        public long getTotalHelpRequests() { return totalHelpRequests; }
        public void setTotalHelpRequests(long totalHelpRequests) { this.totalHelpRequests = totalHelpRequests; }
        public long getPendingHelpRequests() { return pendingHelpRequests; }
        public void setPendingHelpRequests(long pendingHelpRequests) { this.pendingHelpRequests = pendingHelpRequests; }
        public long getCompletedExchanges() { return completedExchanges; }
        public void setCompletedExchanges(long completedExchanges) { this.completedExchanges = completedExchanges; }
        public long getTotalSkillSessions() { return totalSkillSessions; }
        public void setTotalSkillSessions(long totalSkillSessions) { this.totalSkillSessions = totalSkillSessions; }
        public long getTotalResourceListings() { return totalResourceListings; }
        public void setTotalResourceListings(long totalResourceListings) { this.totalResourceListings = totalResourceListings; }
        public long getOpenReports() { return openReports; }
        public void setOpenReports(long openReports) { this.openReports = openReports; }
        public long getTotalCreditsDistributed() { return totalCreditsDistributed; }
        public void setTotalCreditsDistributed(long totalCreditsDistributed) { this.totalCreditsDistributed = totalCreditsDistributed; }
    }

    public static class DashboardResponse {
        private ProfileDtos.ProfileResponse profile;
        private int creditBalance;
        private int totalEarned;
        private int totalSpent;
        private long unreadNotifications;
        private List<HelpDtos.HelpRequestResponse> myHelpRequests;
        private List<HelpDtos.HelpRequestResponse> volunteerAssignments;
        private List<HelpDtos.VolunteerApplicationResponse> myApplications;
        private List<SkillDtos.SkillExchangeResponse> skillExchanges;
        private List<ResourceDtos.BorrowRequestResponse> borrowingActivities;
        private List<WalletDtos.CreditTransactionResponse> recentTransactions;
        private List<NotificationResponse> recentNotifications;
        private List<HelpDtos.HelpRequestResponse> recommendedHelp;
        private List<SkillDtos.SkillResponse> recommendedSkills;
        private List<ResourceDtos.ResourceResponse> recommendedResources;

        public ProfileDtos.ProfileResponse getProfile() { return profile; }
        public void setProfile(ProfileDtos.ProfileResponse profile) { this.profile = profile; }
        public int getCreditBalance() { return creditBalance; }
        public void setCreditBalance(int creditBalance) { this.creditBalance = creditBalance; }
        public int getTotalEarned() { return totalEarned; }
        public void setTotalEarned(int totalEarned) { this.totalEarned = totalEarned; }
        public int getTotalSpent() { return totalSpent; }
        public void setTotalSpent(int totalSpent) { this.totalSpent = totalSpent; }
        public long getUnreadNotifications() { return unreadNotifications; }
        public void setUnreadNotifications(long unreadNotifications) { this.unreadNotifications = unreadNotifications; }
        public List<HelpDtos.HelpRequestResponse> getMyHelpRequests() { return myHelpRequests; }
        public void setMyHelpRequests(List<HelpDtos.HelpRequestResponse> myHelpRequests) { this.myHelpRequests = myHelpRequests; }
        public List<HelpDtos.HelpRequestResponse> getVolunteerAssignments() { return volunteerAssignments; }
        public void setVolunteerAssignments(List<HelpDtos.HelpRequestResponse> volunteerAssignments) { this.volunteerAssignments = volunteerAssignments; }
        public List<HelpDtos.VolunteerApplicationResponse> getMyApplications() { return myApplications; }
        public void setMyApplications(List<HelpDtos.VolunteerApplicationResponse> myApplications) { this.myApplications = myApplications; }
        public List<SkillDtos.SkillExchangeResponse> getSkillExchanges() { return skillExchanges; }
        public void setSkillExchanges(List<SkillDtos.SkillExchangeResponse> skillExchanges) { this.skillExchanges = skillExchanges; }
        public List<ResourceDtos.BorrowRequestResponse> getBorrowingActivities() { return borrowingActivities; }
        public void setBorrowingActivities(List<ResourceDtos.BorrowRequestResponse> borrowingActivities) { this.borrowingActivities = borrowingActivities; }
        public List<WalletDtos.CreditTransactionResponse> getRecentTransactions() { return recentTransactions; }
        public void setRecentTransactions(List<WalletDtos.CreditTransactionResponse> recentTransactions) { this.recentTransactions = recentTransactions; }
        public List<NotificationResponse> getRecentNotifications() { return recentNotifications; }
        public void setRecentNotifications(List<NotificationResponse> recentNotifications) { this.recentNotifications = recentNotifications; }
        public List<HelpDtos.HelpRequestResponse> getRecommendedHelp() { return recommendedHelp; }
        public void setRecommendedHelp(List<HelpDtos.HelpRequestResponse> recommendedHelp) { this.recommendedHelp = recommendedHelp; }
        public List<SkillDtos.SkillResponse> getRecommendedSkills() { return recommendedSkills; }
        public void setRecommendedSkills(List<SkillDtos.SkillResponse> recommendedSkills) { this.recommendedSkills = recommendedSkills; }
        public List<ResourceDtos.ResourceResponse> getRecommendedResources() { return recommendedResources; }
        public void setRecommendedResources(List<ResourceDtos.ResourceResponse> recommendedResources) { this.recommendedResources = recommendedResources; }
    }
}
