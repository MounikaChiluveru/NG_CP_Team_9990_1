package com.kindlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SkillDtos {

    public static class CreateSkillRequest {
        @NotBlank(message = "Skill title is required")
        @Size(min = 2, max = 120, message = "Title must be between 2 and 120 characters")
        private String title;

        @NotBlank(message = "Category is required")
        private String category;

        private String proficiencyLevel = "INTERMEDIATE";

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 2000, message = "Description must be at least 10 characters")
        private String description;

        private String skillsWantedInReturn;
        private String availability;
        private String teachingMode = "BOTH"; // ONLINE, OFFLINE, BOTH
        private String teachingLanguage = "English";
        private String sessionDuration = "60 mins";
        private String videoTitle;
        private Boolean videoVisible = true;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getProficiencyLevel() { return proficiencyLevel; }
        public void setProficiencyLevel(String proficiencyLevel) { this.proficiencyLevel = proficiencyLevel; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSkillsWantedInReturn() { return skillsWantedInReturn; }
        public void setSkillsWantedInReturn(String skillsWantedInReturn) { this.skillsWantedInReturn = skillsWantedInReturn; }
        public String getAvailability() { return availability; }
        public void setAvailability(String availability) { this.availability = availability; }
        public String getTeachingMode() { return teachingMode; }
        public void setTeachingMode(String teachingMode) { this.teachingMode = teachingMode; }
        public String getTeachingLanguage() { return teachingLanguage; }
        public void setTeachingLanguage(String teachingLanguage) { this.teachingLanguage = teachingLanguage; }
        public String getSessionDuration() { return sessionDuration; }
        public void setSessionDuration(String sessionDuration) { this.sessionDuration = sessionDuration; }
        public String getVideoTitle() { return videoTitle; }
        public void setVideoTitle(String videoTitle) { this.videoTitle = videoTitle; }
        public Boolean getVideoVisible() { return videoVisible; }
        public void setVideoVisible(Boolean videoVisible) { this.videoVisible = videoVisible; }
    }

    public static class SkillResponse {
        private Long id;
        private Long teacherId;
        private String teacherName;
        private String teacherAvatarUrl;
        private double teacherRating;
        private String teacherLocation;
        private String title;
        private String category;
        private String proficiencyLevel;
        private String description;
        private String skillsWantedInReturn;
        private String availability;
        private String teachingMode;
        private String teachingLanguage;
        private String sessionDuration;
        private String videoTitle;
        private String videoUrl;
        private String videoThumbnailUrl;
        private boolean videoVisible;
        private boolean active;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getTeacherId() { return teacherId; }
        public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
        public String getTeacherName() { return teacherName; }
        public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
        public String getTeacherAvatarUrl() { return teacherAvatarUrl; }
        public void setTeacherAvatarUrl(String teacherAvatarUrl) { this.teacherAvatarUrl = teacherAvatarUrl; }
        public double getTeacherRating() { return teacherRating; }
        public void setTeacherRating(double teacherRating) { this.teacherRating = teacherRating; }
        public String getTeacherLocation() { return teacherLocation; }
        public void setTeacherLocation(String teacherLocation) { this.teacherLocation = teacherLocation; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getProficiencyLevel() { return proficiencyLevel; }
        public void setProficiencyLevel(String proficiencyLevel) { this.proficiencyLevel = proficiencyLevel; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSkillsWantedInReturn() { return skillsWantedInReturn; }
        public void setSkillsWantedInReturn(String skillsWantedInReturn) { this.skillsWantedInReturn = skillsWantedInReturn; }
        public String getAvailability() { return availability; }
        public void setAvailability(String availability) { this.availability = availability; }
        public String getTeachingMode() { return teachingMode; }
        public void setTeachingMode(String teachingMode) { this.teachingMode = teachingMode; }
        public String getTeachingLanguage() { return teachingLanguage; }
        public void setTeachingLanguage(String teachingLanguage) { this.teachingLanguage = teachingLanguage; }
        public String getSessionDuration() { return sessionDuration; }
        public void setSessionDuration(String sessionDuration) { this.sessionDuration = sessionDuration; }
        public String getVideoTitle() { return videoTitle; }
        public void setVideoTitle(String videoTitle) { this.videoTitle = videoTitle; }
        public String getVideoUrl() { return videoUrl; }
        public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
        public String getVideoThumbnailUrl() { return videoThumbnailUrl; }
        public void setVideoThumbnailUrl(String videoThumbnailUrl) { this.videoThumbnailUrl = videoThumbnailUrl; }
        public boolean isVideoVisible() { return videoVisible; }
        public void setVideoVisible(boolean videoVisible) { this.videoVisible = videoVisible; }
        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateSkillExchangeRequest {
        private String offeredSkillNote;

        @Size(max = 500, message = "Message cannot exceed 500 characters")
        private String message;

        private String scheduledDate;
        private String preferredMode = "ONLINE"; // ONLINE or OFFLINE

        public String getOfferedSkillNote() { return offeredSkillNote; }
        public void setOfferedSkillNote(String offeredSkillNote) { this.offeredSkillNote = offeredSkillNote; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getScheduledDate() { return scheduledDate; }
        public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }
        public String getPreferredMode() { return preferredMode; }
        public void setPreferredMode(String preferredMode) { this.preferredMode = preferredMode; }
    }

    public static class ScheduleSessionRequest {
        @NotBlank(message = "Scheduled date/time is required")
        private String scheduledDate;

        public String getScheduledDate() { return scheduledDate; }
        public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }
    }

    public static class SkillExchangeResponse {
        private Long id;
        private Long skillId;
        private String skillTitle;
        private String skillCategory;
        private Long teacherId;
        private String teacherName;
        private String teacherAvatarUrl;
        private Long learnerId;
        private String learnerName;
        private String learnerAvatarUrl;
        private String offeredSkillNote;
        private String message;
        private String scheduledDate;
        private String preferredMode;
        private String status;
        private int creditCost;
        private int creditReward;
        private boolean learnerConfirmed;
        private boolean teacherMarkedDone;
        private String createdAt;
        private String completedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getSkillId() { return skillId; }
        public void setSkillId(Long skillId) { this.skillId = skillId; }
        public String getSkillTitle() { return skillTitle; }
        public void setSkillTitle(String skillTitle) { this.skillTitle = skillTitle; }
        public String getSkillCategory() { return skillCategory; }
        public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }
        public Long getTeacherId() { return teacherId; }
        public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
        public String getTeacherName() { return teacherName; }
        public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
        public String getTeacherAvatarUrl() { return teacherAvatarUrl; }
        public void setTeacherAvatarUrl(String teacherAvatarUrl) { this.teacherAvatarUrl = teacherAvatarUrl; }
        public Long getLearnerId() { return learnerId; }
        public void setLearnerId(Long learnerId) { this.learnerId = learnerId; }
        public String getLearnerName() { return learnerName; }
        public void setLearnerName(String learnerName) { this.learnerName = learnerName; }
        public String getLearnerAvatarUrl() { return learnerAvatarUrl; }
        public void setLearnerAvatarUrl(String learnerAvatarUrl) { this.learnerAvatarUrl = learnerAvatarUrl; }
        public String getOfferedSkillNote() { return offeredSkillNote; }
        public void setOfferedSkillNote(String offeredSkillNote) { this.offeredSkillNote = offeredSkillNote; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getScheduledDate() { return scheduledDate; }
        public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }
        public String getPreferredMode() { return preferredMode; }
        public void setPreferredMode(String preferredMode) { this.preferredMode = preferredMode; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public int getCreditCost() { return creditCost; }
        public void setCreditCost(int creditCost) { this.creditCost = creditCost; }
        public int getCreditReward() { return creditReward; }
        public void setCreditReward(int creditReward) { this.creditReward = creditReward; }
        public boolean isLearnerConfirmed() { return learnerConfirmed; }
        public void setLearnerConfirmed(boolean learnerConfirmed) { this.learnerConfirmed = learnerConfirmed; }
        public boolean isTeacherMarkedDone() { return teacherMarkedDone; }
        public void setTeacherMarkedDone(boolean teacherMarkedDone) { this.teacherMarkedDone = teacherMarkedDone; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getCompletedAt() { return completedAt; }
        public void setCompletedAt(String completedAt) { this.completedAt = completedAt; }
    }
}
