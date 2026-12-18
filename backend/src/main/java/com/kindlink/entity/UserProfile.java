package com.kindlink.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 600)
    private String bio;

    @Column(length = 120)
    private String location;

    @Column(length = 30)
    private String phone;

    @Column(name = "avatar_url", length = 255)
    private String avatarUrl;

    @Column(unique = true, length = 60)
    private String username;

    @Column(length = 255)
    private String languages;

    @Column(name = "skills_can_teach", length = 500)
    private String skillsCanTeach;

    @Column(length = 200)
    private String availability;

    @Column(length = 255)
    private String experience;

    @Column(name = "portfolio_summary", length = 1000)
    private String portfolioSummary;

    @Column(name = "certificate_url", length = 255)
    private String certificateUrl;

    @Column(name = "volunteer_enabled", nullable = false)
    private boolean volunteerEnabled = true;

    @Column(name = "skills_wanted", length = 500)
    private String skillsWanted;

    @Column(name = "average_rating", nullable = false)
    private double averageRating = 0.0;

    @Column(name = "total_reviews", nullable = false)
    private int totalReviews = 0;

    @Column(name = "completed_contributions", nullable = false)
    private int completedContributions = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getLanguages() { return languages; }
    public void setLanguages(String languages) { this.languages = languages; }

    public String getSkillsCanTeach() { return skillsCanTeach; }
    public void setSkillsCanTeach(String skillsCanTeach) { this.skillsCanTeach = skillsCanTeach; }

    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }

    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }

    public String getPortfolioSummary() { return portfolioSummary; }
    public void setPortfolioSummary(String portfolioSummary) { this.portfolioSummary = portfolioSummary; }

    public String getCertificateUrl() { return certificateUrl; }
    public void setCertificateUrl(String certificateUrl) { this.certificateUrl = certificateUrl; }

    public boolean isVolunteerEnabled() { return volunteerEnabled; }
    public void setVolunteerEnabled(boolean volunteerEnabled) { this.volunteerEnabled = volunteerEnabled; }

    public String getSkillsWanted() { return skillsWanted; }
    public void setSkillsWanted(String skillsWanted) { this.skillsWanted = skillsWanted; }

    public double getAverageRating() { return averageRating; }
    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }

    public int getTotalReviews() { return totalReviews; }
    public void setTotalReviews(int totalReviews) { this.totalReviews = totalReviews; }

    public int getCompletedContributions() { return completedContributions; }
    public void setCompletedContributions(int completedContributions) { this.completedContributions = completedContributions; }
}
