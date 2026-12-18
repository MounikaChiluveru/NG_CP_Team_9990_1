package com.kindlink.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "skills", indexes = {
    @Index(name = "idx_skill_category", columnList = "category")
})
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "proficiency_level", nullable = false, length = 30)
    private String proficiencyLevel = "INTERMEDIATE"; // BEGINNER, INTERMEDIATE, ADVANCED, EXPERT

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "skills_wanted_in_return", length = 255)
    private String skillsWantedInReturn;

    @Column(length = 120)
    private String availability;

    @Column(name = "teaching_mode", nullable = false, length = 20)
    private String teachingMode = "BOTH"; // ONLINE, OFFLINE, BOTH

    @Column(name = "teaching_language", length = 80)
    private String teachingLanguage = "English";

    @Column(name = "session_duration", length = 60)
    private String sessionDuration = "60 mins";

    @Column(name = "video_title", length = 140)
    private String videoTitle;

    @Column(name = "video_url", length = 255)
    private String videoUrl;

    @Column(name = "video_thumbnail_url", length = 255)
    private String videoThumbnailUrl;

    @Column(name = "video_visible", nullable = false)
    private boolean videoVisible = true;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getTeacher() { return teacher; }
    public void setTeacher(User teacher) { this.teacher = teacher; }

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

    public LocalDateTime getCreatedAt() { return createdAt; }
}
