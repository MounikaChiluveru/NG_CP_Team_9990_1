package com.kindlink.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "skill_exchange_requests")
public class SkillExchangeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private User learner;

    @Column(name = "offered_skill_note", length = 255)
    private String offeredSkillNote;

    @Column(length = 500)
    private String message;

    @Column(name = "scheduled_date", length = 60)
    private String scheduledDate;

    @Column(name = "preferred_mode", nullable = false, length = 20)
    private String preferredMode = "ONLINE"; // ONLINE, OFFLINE

    @Column(nullable = false, length = 25)
    private String status = "PENDING"; // PENDING, ACCEPTED, SCHEDULED, COMPLETED, REJECTED, CANCELLED

    @Column(name = "credit_cost", nullable = false)
    private int creditCost = 10;

    @Column(name = "credit_reward", nullable = false)
    private int creditReward = 15;

    @Column(name = "learner_confirmed", nullable = false)
    private boolean learnerConfirmed = false;

    @Column(name = "teacher_marked_done", nullable = false)
    private boolean teacherMarkedDone = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }

    public User getLearner() { return learner; }
    public void setLearner(User learner) { this.learner = learner; }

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

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
