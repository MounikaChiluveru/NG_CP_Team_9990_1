package com.kindlink.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "call_sessions", indexes = {
    @Index(name = "idx_call_callee_status", columnList = "callee_id, status")
})
public class CallSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caller_id", nullable = false)
    private User caller;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "callee_id", nullable = false)
    private User callee;

    @Column(name = "exchange_type", nullable = false, length = 30)
    private String exchangeType; // HELP, SKILL, RESOURCE

    @Column(name = "exchange_id", nullable = false)
    private Long exchangeId;

    @Column(nullable = false, length = 20)
    private String status = "RINGING"; // RINGING, ACTIVE, DECLINED, ENDED

    @Column(name = "offer_sdp", columnDefinition = "TEXT")
    private String offerSdp;

    @Column(name = "answer_sdp", columnDefinition = "TEXT")
    private String answerSdp;

    @Column(name = "caller_ice", columnDefinition = "TEXT")
    private String callerIce = "[]";

    @Column(name = "callee_ice", columnDefinition = "TEXT")
    private String calleeIce = "[]";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getCaller() { return caller; }
    public void setCaller(User caller) { this.caller = caller; }

    public User getCallee() { return callee; }
    public void setCallee(User callee) { this.callee = callee; }

    public String getExchangeType() { return exchangeType; }
    public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }

    public Long getExchangeId() { return exchangeId; }
    public void setExchangeId(Long exchangeId) { this.exchangeId = exchangeId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOfferSdp() { return offerSdp; }
    public void setOfferSdp(String offerSdp) { this.offerSdp = offerSdp; }

    public String getAnswerSdp() { return answerSdp; }
    public void setAnswerSdp(String answerSdp) { this.answerSdp = answerSdp; }

    public String getCallerIce() { return callerIce; }
    public void setCallerIce(String callerIce) { this.callerIce = callerIce; }

    public String getCalleeIce() { return calleeIce; }
    public void setCalleeIce(String calleeIce) { this.calleeIce = calleeIce; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getEndedAt() { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
}
