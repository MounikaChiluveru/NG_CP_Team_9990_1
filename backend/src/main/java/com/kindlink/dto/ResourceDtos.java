package com.kindlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class ResourceDtos {

    public static class CreateResourceRequest {
        @NotBlank(message = "Resource title is required")
        @Size(min = 2, max = 140, message = "Title must be between 2 and 140 characters")
        private String title;

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 2000, message = "Description must be at least 10 characters")
        private String description;

        @NotBlank(message = "Category is required")
        private String category;

        private String itemCondition = "GOOD";

        @NotBlank(message = "Location is required")
        private String location;

        private Integer borrowingDurationDays = 7;

        @Size(max = 500, message = "Special instructions cannot exceed 500 characters")
        private String specialInstructions;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getItemCondition() { return itemCondition; }
        public void setItemCondition(String itemCondition) { this.itemCondition = itemCondition; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public Integer getBorrowingDurationDays() { return borrowingDurationDays; }
        public void setBorrowingDurationDays(Integer borrowingDurationDays) { this.borrowingDurationDays = borrowingDurationDays; }
        public String getSpecialInstructions() { return specialInstructions; }
        public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }
    }

    public static class ResourceImageDto {
        private Long id;
        private String imageUrl;

        public ResourceImageDto() {}
        public ResourceImageDto(Long id, String imageUrl) {
            this.id = id;
            this.imageUrl = imageUrl;
        }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    }

    public static class ResourceResponse {
        private Long id;
        private Long ownerId;
        private String ownerName;
        private String ownerAvatarUrl;
        private double ownerRating;
        private String title;
        private String description;
        private String category;
        private String itemCondition;
        private String location;
        private String imageUrl;
        private java.util.List<ResourceImageDto> images;
        private Integer borrowingDurationDays;
        private String specialInstructions;
        private String resourceStatus;
        private boolean available;
        private boolean active;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getOwnerId() { return ownerId; }
        public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public String getOwnerAvatarUrl() { return ownerAvatarUrl; }
        public void setOwnerAvatarUrl(String ownerAvatarUrl) { this.ownerAvatarUrl = ownerAvatarUrl; }
        public double getOwnerRating() { return ownerRating; }
        public void setOwnerRating(double ownerRating) { this.ownerRating = ownerRating; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getItemCondition() { return itemCondition; }
        public void setItemCondition(String itemCondition) { this.itemCondition = itemCondition; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public java.util.List<ResourceImageDto> getImages() { return images; }
        public void setImages(java.util.List<ResourceImageDto> images) { this.images = images; }
        public Integer getBorrowingDurationDays() { return borrowingDurationDays; }
        public void setBorrowingDurationDays(Integer borrowingDurationDays) { this.borrowingDurationDays = borrowingDurationDays; }
        public String getSpecialInstructions() { return specialInstructions; }
        public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }
        public String getResourceStatus() { return resourceStatus; }
        public void setResourceStatus(String resourceStatus) { this.resourceStatus = resourceStatus; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class HandoverConfirmRequest {
        @Size(max = 400, message = "Condition note cannot exceed 400 characters")
        private String conditionNote;

        public String getConditionNote() { return conditionNote; }
        public void setConditionNote(String conditionNote) { this.conditionNote = conditionNote; }
    }

    public static class CreateBorrowRequest {
        @Size(max = 500, message = "Message cannot exceed 500 characters")
        private String message;

        @NotNull(message = "Expected return date is required")
        private LocalDate expectedReturnDate;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public LocalDate getExpectedReturnDate() { return expectedReturnDate; }
        public void setExpectedReturnDate(LocalDate expectedReturnDate) { this.expectedReturnDate = expectedReturnDate; }
    }

    public static class BorrowRequestResponse {
        private Long id;
        private Long resourceId;
        private String resourceTitle;
        private String resourceCategory;
        private String resourceImageUrl;
        private Long ownerId;
        private String ownerName;
        private String ownerAvatarUrl;
        private Long borrowerId;
        private String borrowerName;
        private String borrowerAvatarUrl;
        private String message;
        private String expectedReturnDate;
        private String status;
        private boolean overdue;
        private int creditCost;
        private int creditReward;
        private boolean borrowerReturned;
        private boolean ownerConfirmedReturn;
        private String createdAt;
        private String returnedAt;
        private String preLendCondition;
        private String handoverConditionNote;
        private boolean ownerHandoverConfirmed;
        private boolean borrowerHandoverConfirmed;
        private String handedOverAt;
        private String returnConditionNote;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getResourceId() { return resourceId; }
        public void setResourceId(Long resourceId) { this.resourceId = resourceId; }
        public String getResourceTitle() { return resourceTitle; }
        public void setResourceTitle(String resourceTitle) { this.resourceTitle = resourceTitle; }
        public String getResourceCategory() { return resourceCategory; }
        public void setResourceCategory(String resourceCategory) { this.resourceCategory = resourceCategory; }
        public String getResourceImageUrl() { return resourceImageUrl; }
        public void setResourceImageUrl(String resourceImageUrl) { this.resourceImageUrl = resourceImageUrl; }
        public Long getOwnerId() { return ownerId; }
        public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public String getOwnerAvatarUrl() { return ownerAvatarUrl; }
        public void setOwnerAvatarUrl(String ownerAvatarUrl) { this.ownerAvatarUrl = ownerAvatarUrl; }
        public Long getBorrowerId() { return borrowerId; }
        public void setBorrowerId(Long borrowerId) { this.borrowerId = borrowerId; }
        public String getBorrowerName() { return borrowerName; }
        public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }
        public String getBorrowerAvatarUrl() { return borrowerAvatarUrl; }
        public void setBorrowerAvatarUrl(String borrowerAvatarUrl) { this.borrowerAvatarUrl = borrowerAvatarUrl; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getExpectedReturnDate() { return expectedReturnDate; }
        public void setExpectedReturnDate(String expectedReturnDate) { this.expectedReturnDate = expectedReturnDate; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public boolean isOverdue() { return overdue; }
        public void setOverdue(boolean overdue) { this.overdue = overdue; }
        public int getCreditCost() { return creditCost; }
        public void setCreditCost(int creditCost) { this.creditCost = creditCost; }
        public int getCreditReward() { return creditReward; }
        public void setCreditReward(int creditReward) { this.creditReward = creditReward; }
        public boolean isBorrowerReturned() { return borrowerReturned; }
        public void setBorrowerReturned(boolean borrowerReturned) { this.borrowerReturned = borrowerReturned; }
        public boolean isOwnerConfirmedReturn() { return ownerConfirmedReturn; }
        public void setOwnerConfirmedReturn(boolean ownerConfirmedReturn) { this.ownerConfirmedReturn = ownerConfirmedReturn; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getReturnedAt() { return returnedAt; }
        public void setReturnedAt(String returnedAt) { this.returnedAt = returnedAt; }
        public String getPreLendCondition() { return preLendCondition; }
        public void setPreLendCondition(String preLendCondition) { this.preLendCondition = preLendCondition; }
        public String getHandoverConditionNote() { return handoverConditionNote; }
        public void setHandoverConditionNote(String handoverConditionNote) { this.handoverConditionNote = handoverConditionNote; }
        public boolean isOwnerHandoverConfirmed() { return ownerHandoverConfirmed; }
        public void setOwnerHandoverConfirmed(boolean ownerHandoverConfirmed) { this.ownerHandoverConfirmed = ownerHandoverConfirmed; }
        public boolean isBorrowerHandoverConfirmed() { return borrowerHandoverConfirmed; }
        public void setBorrowerHandoverConfirmed(boolean borrowerHandoverConfirmed) { this.borrowerHandoverConfirmed = borrowerHandoverConfirmed; }
        public String getHandedOverAt() { return handedOverAt; }
        public void setHandedOverAt(String handedOverAt) { this.handedOverAt = handedOverAt; }
        public String getReturnConditionNote() { return returnConditionNote; }
        public void setReturnConditionNote(String returnConditionNote) { this.returnConditionNote = returnConditionNote; }
    }
}
