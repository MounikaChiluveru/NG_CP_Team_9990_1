package com.kindlink.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "borrowing_requests")
public class BorrowingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id", nullable = false)
    private ResourceListing resource;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id", nullable = false)
    private User borrower;

    @Column(length = 500)
    private String message;

    @Column(name = "expected_return_date", nullable = false)
    private LocalDate expectedReturnDate;

    @Column(nullable = false, length = 25)
    private String status = "PENDING"; // PENDING, APPROVED, BORROWED, RETURN_PENDING, RETURNED, REJECTED, CANCELLED

    @Column(name = "credit_cost", nullable = false)
    private int creditCost = 5;

    @Column(name = "credit_reward", nullable = false)
    private int creditReward = 10;

    @Column(name = "borrower_returned", nullable = false)
    private boolean borrowerReturned = false;

    @Column(name = "owner_confirmed_return", nullable = false)
    private boolean ownerConfirmedReturn = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "pre_lend_condition", length = 30)
    private String preLendCondition;

    @Column(name = "handover_condition_note", length = 400)
    private String handoverConditionNote;

    @Column(name = "owner_handover_confirmed")
    private Boolean ownerHandoverConfirmed = false;

    @Column(name = "borrower_handover_confirmed")
    private Boolean borrowerHandoverConfirmed = false;

    @Column(name = "handed_over_at")
    private LocalDateTime handedOverAt;

    @Column(name = "return_condition_note", length = 400)
    private String returnConditionNote;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ResourceListing getResource() { return resource; }
    public void setResource(ResourceListing resource) { this.resource = resource; }

    public User getBorrower() { return borrower; }
    public void setBorrower(User borrower) { this.borrower = borrower; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDate getExpectedReturnDate() { return expectedReturnDate; }
    public void setExpectedReturnDate(LocalDate expectedReturnDate) { this.expectedReturnDate = expectedReturnDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getCreditCost() { return creditCost; }
    public void setCreditCost(int creditCost) { this.creditCost = creditCost; }

    public int getCreditReward() { return creditReward; }
    public void setCreditReward(int creditReward) { this.creditReward = creditReward; }

    public boolean isBorrowerReturned() { return borrowerReturned; }
    public void setBorrowerReturned(boolean borrowerReturned) { this.borrowerReturned = borrowerReturned; }

    public boolean isOwnerConfirmedReturn() { return ownerConfirmedReturn; }
    public void setOwnerConfirmedReturn(boolean ownerConfirmedReturn) { this.ownerConfirmedReturn = ownerConfirmedReturn; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReturnedAt() { return returnedAt; }
    public void setReturnedAt(LocalDateTime returnedAt) { this.returnedAt = returnedAt; }

    public String getPreLendCondition() { return preLendCondition; }
    public void setPreLendCondition(String preLendCondition) { this.preLendCondition = preLendCondition; }
    public String getHandoverConditionNote() { return handoverConditionNote; }
    public void setHandoverConditionNote(String handoverConditionNote) { this.handoverConditionNote = handoverConditionNote; }
    public Boolean getOwnerHandoverConfirmed() { return ownerHandoverConfirmed; }
    public void setOwnerHandoverConfirmed(Boolean ownerHandoverConfirmed) { this.ownerHandoverConfirmed = ownerHandoverConfirmed; }
    public Boolean getBorrowerHandoverConfirmed() { return borrowerHandoverConfirmed; }
    public void setBorrowerHandoverConfirmed(Boolean borrowerHandoverConfirmed) { this.borrowerHandoverConfirmed = borrowerHandoverConfirmed; }
    public LocalDateTime getHandedOverAt() { return handedOverAt; }
    public void setHandedOverAt(LocalDateTime handedOverAt) { this.handedOverAt = handedOverAt; }
    public String getReturnConditionNote() { return returnConditionNote; }
    public void setReturnConditionNote(String returnConditionNote) { this.returnConditionNote = returnConditionNote; }
}
