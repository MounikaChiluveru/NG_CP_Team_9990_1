package com.kindlink.dto;

import jakarta.validation.constraints.Size;

public class ProfileDtos {

    public static class UpdateProfileRequest {
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        private String fullName;

        @Size(max = 60, message = "Username cannot exceed 60 characters")
        private String username;

        @Size(max = 600, message = "Bio cannot exceed 600 characters")
        private String bio;

        @Size(max = 120, message = "Location cannot exceed 120 characters")
        private String location;

        @Size(max = 30, message = "Phone cannot exceed 30 characters")
        private String phone;

        private Boolean volunteerEnabled;

        @Size(max = 500, message = "Skills you can teach cannot exceed 500 characters")
        private String skillsCanTeach;

        @Size(max = 500, message = "Skills wanted cannot exceed 500 characters")
        private String skillsWanted;

        @Size(max = 255, message = "Languages cannot exceed 255 characters")
        private String languages;

        @Size(max = 200, message = "Availability cannot exceed 200 characters")
        private String availability;

        @Size(max = 255, message = "Experience cannot exceed 255 characters")
        private String experience;

        @Size(max = 1000, message = "Portfolio summary cannot exceed 1000 characters")
        private String portfolioSummary;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getBio() { return bio; }
        public void setBio(String bio) { this.bio = bio; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Boolean getVolunteerEnabled() { return volunteerEnabled; }
        public void setVolunteerEnabled(Boolean volunteerEnabled) { this.volunteerEnabled = volunteerEnabled; }
        public String getSkillsCanTeach() { return skillsCanTeach; }
        public void setSkillsCanTeach(String skillsCanTeach) { this.skillsCanTeach = skillsCanTeach; }
        public String getSkillsWanted() { return skillsWanted; }
        public void setSkillsWanted(String skillsWanted) { this.skillsWanted = skillsWanted; }
        public String getLanguages() { return languages; }
        public void setLanguages(String languages) { this.languages = languages; }
        public String getAvailability() { return availability; }
        public void setAvailability(String availability) { this.availability = availability; }
        public String getExperience() { return experience; }
        public void setExperience(String experience) { this.experience = experience; }
        public String getPortfolioSummary() { return portfolioSummary; }
        public void setPortfolioSummary(String portfolioSummary) { this.portfolioSummary = portfolioSummary; }
    }

    public static class ProfileResponse {
        private Long userId;
        private String fullName;
        private String username;
        private String email;
        private String role;
        private String bio;
        private String location;
        private String phone;
        private String avatarUrl;
        private boolean volunteerEnabled;
        private String skillsCanTeach;
        private String skillsWanted;
        private String languages;
        private String availability;
        private String experience;
        private String portfolioSummary;
        private String certificateUrl;
        private double averageRating;
        private int totalReviews;
        private int completedContributions;
        private int creditBalance;
        private String joinedAt;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getBio() { return bio; }
        public void setBio(String bio) { this.bio = bio; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAvatarUrl() { return avatarUrl; }
        public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
        public boolean isVolunteerEnabled() { return volunteerEnabled; }
        public void setVolunteerEnabled(boolean volunteerEnabled) { this.volunteerEnabled = volunteerEnabled; }
        public String getSkillsCanTeach() { return skillsCanTeach; }
        public void setSkillsCanTeach(String skillsCanTeach) { this.skillsCanTeach = skillsCanTeach; }
        public String getSkillsWanted() { return skillsWanted; }
        public void setSkillsWanted(String skillsWanted) { this.skillsWanted = skillsWanted; }
        public String getLanguages() { return languages; }
        public void setLanguages(String languages) { this.languages = languages; }
        public String getAvailability() { return availability; }
        public void setAvailability(String availability) { this.availability = availability; }
        public String getExperience() { return experience; }
        public void setExperience(String experience) { this.experience = experience; }
        public String getPortfolioSummary() { return portfolioSummary; }
        public void setPortfolioSummary(String portfolioSummary) { this.portfolioSummary = portfolioSummary; }
        public String getCertificateUrl() { return certificateUrl; }
        public void setCertificateUrl(String certificateUrl) { this.certificateUrl = certificateUrl; }
        public double getAverageRating() { return averageRating; }
        public void setAverageRating(double averageRating) { this.averageRating = averageRating; }
        public int getTotalReviews() { return totalReviews; }
        public void setTotalReviews(int totalReviews) { this.totalReviews = totalReviews; }
        public int getCompletedContributions() { return completedContributions; }
        public void setCompletedContributions(int completedContributions) { this.completedContributions = completedContributions; }
        public int getCreditBalance() { return creditBalance; }
        public void setCreditBalance(int creditBalance) { this.creditBalance = creditBalance; }
        public String getJoinedAt() { return joinedAt; }
        public void setJoinedAt(String joinedAt) { this.joinedAt = joinedAt; }
    }
}
