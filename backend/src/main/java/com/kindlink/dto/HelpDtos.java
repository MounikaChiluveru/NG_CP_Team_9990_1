package com.kindlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class HelpDtos {

    public static class CreateHelpRequest {
        @NotBlank(message = "Title is required")
        @Size(min = 4, max = 150, message = "Title must be between 4 and 150 characters")
        private String title;

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 2000, message = "Description must be at least 10 characters")
        private String description;

        @NotBlank(message = "Category is required")
        private String category;

        @NotBlank(message = "Location is required")
        private String location;

        private String priority = "MEDIUM";

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
    }

    public static class ApplyHelpRequest {
        @Size(max = 500, message = "Message cannot exceed 500 characters")
        private String message;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class VolunteerApplicationResponse {
        private Long id;
        private Long helpRequestId;
        private Long volunteerId;
        private String volunteerName;
        private String volunteerAvatarUrl;
        private double volunteerRating;
        private String message;
        private String status;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getHelpRequestId() { return helpRequestId; }
        public void setHelpRequestId(Long helpRequestId) { this.helpRequestId = helpRequestId; }
        public Long getVolunteerId() { return volunteerId; }
        public void setVolunteerId(Long volunteerId) { this.volunteerId = volunteerId; }
        public String getVolunteerName() { return volunteerName; }
        public void setVolunteerName(String volunteerName) { this.volunteerName = volunteerName; }
        public String getVolunteerAvatarUrl() { return volunteerAvatarUrl; }
        public void setVolunteerAvatarUrl(String volunteerAvatarUrl) { this.volunteerAvatarUrl = volunteerAvatarUrl; }
        public double getVolunteerRating() { return volunteerRating; }
        public void setVolunteerRating(double volunteerRating) { this.volunteerRating = volunteerRating; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class AdminRejectHelpRequest {
        @NotBlank(message = "A clear rejection reason is required.")
        @Size(min = 5, max = 500, message = "Rejection reason must be between 5 and 500 characters.")
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class HelpRequestResponse {
        private Long id;
        private Long requesterId;
        private String requesterName;
        private String requesterAvatarUrl;
        private Long assignedVolunteerId;
        private String assignedVolunteerName;
        private String assignedVolunteerAvatarUrl;
        private String title;
        private String description;
        private String category;
        private String location;
        private String priority;
        private String status;
        private int creditCost;
        private int creditReward;
        private boolean requesterConfirmed;
        private boolean volunteerMarkedDone;
        private String createdAt;
        private String completedAt;
        private int applicationCount;
        private List<VolunteerApplicationResponse> applications;
        private String adminDecision;
        private String rejectionReason;
        private String reviewedByName;
        private String reviewedAt;
        private long waitingMinutes;
        private String waitingLabel;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getRequesterId() { return requesterId; }
        public void setRequesterId(Long requesterId) { this.requesterId = requesterId; }
        public String getRequesterName() { return requesterName; }
        public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
        public String getRequesterAvatarUrl() { return requesterAvatarUrl; }
        public void setRequesterAvatarUrl(String requesterAvatarUrl) { this.requesterAvatarUrl = requesterAvatarUrl; }
        public Long getAssignedVolunteerId() { return assignedVolunteerId; }
        public void setAssignedVolunteerId(Long assignedVolunteerId) { this.assignedVolunteerId = assignedVolunteerId; }
        public String getAssignedVolunteerName() { return assignedVolunteerName; }
        public void setAssignedVolunteerName(String assignedVolunteerName) { this.assignedVolunteerName = assignedVolunteerName; }
        public String getAssignedVolunteerAvatarUrl() { return assignedVolunteerAvatarUrl; }
        public void setAssignedVolunteerAvatarUrl(String assignedVolunteerAvatarUrl) { this.assignedVolunteerAvatarUrl = assignedVolunteerAvatarUrl; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public int getCreditCost() { return creditCost; }
        public void setCreditCost(int creditCost) { this.creditCost = creditCost; }
        public int getCreditReward() { return creditReward; }
        public void setCreditReward(int creditReward) { this.creditReward = creditReward; }
        public boolean isRequesterConfirmed() { return requesterConfirmed; }
        public void setRequesterConfirmed(boolean requesterConfirmed) { this.requesterConfirmed = requesterConfirmed; }
        public boolean isVolunteerMarkedDone() { return volunteerMarkedDone; }
        public void setVolunteerMarkedDone(boolean volunteerMarkedDone) { this.volunteerMarkedDone = volunteerMarkedDone; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getCompletedAt() { return completedAt; }
        public void setCompletedAt(String completedAt) { this.completedAt = completedAt; }
        public int getApplicationCount() { return applicationCount; }
        public void setApplicationCount(int applicationCount) { this.applicationCount = applicationCount; }
        public List<VolunteerApplicationResponse> getApplications() { return applications; }
        public void setApplications(List<VolunteerApplicationResponse> applications) { this.applications = applications; }
        public String getAdminDecision() { return adminDecision; }
        public void setAdminDecision(String adminDecision) { this.adminDecision = adminDecision; }
        public String getRejectionReason() { return rejectionReason; }
        public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
        public String getReviewedByName() { return reviewedByName; }
        public void setReviewedByName(String reviewedByName) { this.reviewedByName = reviewedByName; }
        public String getReviewedAt() { return reviewedAt; }
        public void setReviewedAt(String reviewedAt) { this.reviewedAt = reviewedAt; }
        public long getWaitingMinutes() { return waitingMinutes; }
        public void setWaitingMinutes(long waitingMinutes) { this.waitingMinutes = waitingMinutes; }
        public String getWaitingLabel() { return waitingLabel; }
        public void setWaitingLabel(String waitingLabel) { this.waitingLabel = waitingLabel; }
    }
}
