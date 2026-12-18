package com.kindlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CallDtos {

    public static class StartCallRequest {
        @NotBlank(message = "Exchange type is required")
        private String exchangeType;

        @NotNull(message = "Exchange ID is required")
        private Long exchangeId;

        public String getExchangeType() { return exchangeType; }
        public void setExchangeType(String exchangeType) { this.exchangeType = exchangeType; }
        public Long getExchangeId() { return exchangeId; }
        public void setExchangeId(Long exchangeId) { this.exchangeId = exchangeId; }
    }

    public static class SdpPayload {
        @NotBlank(message = "SDP is required")
        private String sdp;

        public String getSdp() { return sdp; }
        public void setSdp(String sdp) { this.sdp = sdp; }
    }

    public static class IcePayload {
        @NotBlank(message = "ICE candidate is required")
        private String candidateJson;

        public String getCandidateJson() { return candidateJson; }
        public void setCandidateJson(String candidateJson) { this.candidateJson = candidateJson; }
    }

    public static class CallSessionResponse {
        private Long id;
        private Long callerId;
        private String callerName;
        private String callerAvatarUrl;
        private Long calleeId;
        private String calleeName;
        private String calleeAvatarUrl;
        private String exchangeType;
        private Long exchangeId;
        private String status;
        private String offerSdp;
        private String answerSdp;
        private String callerIce;
        private String calleeIce;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getCallerId() { return callerId; }
        public void setCallerId(Long callerId) { this.callerId = callerId; }
        public String getCallerName() { return callerName; }
        public void setCallerName(String callerName) { this.callerName = callerName; }
        public String getCallerAvatarUrl() { return callerAvatarUrl; }
        public void setCallerAvatarUrl(String callerAvatarUrl) { this.callerAvatarUrl = callerAvatarUrl; }
        public Long getCalleeId() { return calleeId; }
        public void setCalleeId(Long calleeId) { this.calleeId = calleeId; }
        public String getCalleeName() { return calleeName; }
        public void setCalleeName(String calleeName) { this.calleeName = calleeName; }
        public String getCalleeAvatarUrl() { return calleeAvatarUrl; }
        public void setCalleeAvatarUrl(String calleeAvatarUrl) { this.calleeAvatarUrl = calleeAvatarUrl; }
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
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }
}
