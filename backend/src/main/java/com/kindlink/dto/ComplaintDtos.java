package com.kindlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ComplaintDtos {

    public static class CreateComplaintRequest {
        @NotBlank(message = "Exchange type is required (HELP, SKILL, RESOURCE)")
        private String exchangeType;

        @NotNull(message = "Exchange ID is required")
        private Long exchangeId;

        @NotBlank(message = "Complaint category is required")
        private String category;

        @NotBlank(message = "Complaint description is required")
        @Size(min = 10, max = 1000, message = "Description must be between 10 and 1000 characters")
        private String description;

        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public Long getExchangeId() { return exchangeId; }
        public void setExchangeId(Long exchangeId) { this.exchangeId = exchangeId; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ReviewComplaintRequest {
        @NotBlank(message = "Status is required")
        private String status; // UNDER_REVIEW, RESOLVED, REJECTED

        @Size(max = 600, message = "Admin note cannot exceed 600 characters")
        private String adminNote;

        private boolean suspendAgainstUser;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getAdminNote() { return adminNote; }
        public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
        public boolean isSuspendAgainstUser() { return suspendAgainstUser; }
        public void setSuspendAgainstUser(boolean suspendAgainstUser) { this.suspendAgainstUser = suspendAgainstUser; }
    }

    public static class ComplaintResponse {
        private Long id;
        private String trackingId;
        private Long complainantId;
        private String complainantName;
        private Long againstUserId;
        private String againstUserName;
        private String exchangeType;
        private Long exchangeId;
        private String category;
        private String description;
        private String evidenceUrl;
        private String status;
        private String adminNote;
        private String statusHistory;
        private String createdAt;
        private String resolvedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTrackingId() { return trackingId; }
        public void setTrackingId(String trackingId) { this.trackingId = trackingId; }
        public Long getComplainantId() { return complainantId; }
        public void setComplainantId(Long complainantId) { this.complainantId = complainantId; }
        public String getComplainantName() { return complainantName; }
        public void setComplainantName(String complainantName) { this.complainantName = complainantName; }
        public Long getAgainstUserId() { return againstUserId; }
        public void setAgainstUserId(Long againstUserId) { this.againstUserId = againstUserId; }
        public String getAgainstUserName() { return againstUserName; }
        public void setAgainstUserName(String againstUserName) { this.againstUserName = againstUserName; }
        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public Long getExchangeId() { return exchangeId; }
        public void setExchangeId(Long exchangeId) { this.exchangeId = exchangeId; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getEvidenceUrl() { return evidenceUrl; }
        public void setEvidenceUrl(String evidenceUrl) { this.evidenceUrl = evidenceUrl; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getAdminNote() { return adminNote; }
        public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
        public String getStatusHistory() { return statusHistory; }
        public void setStatusHistory(String statusHistory) { this.statusHistory = statusHistory; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(String resolvedAt) { this.resolvedAt = resolvedAt; }
    }
}
