package com.kindlink.dto;

import jakarta.validation.constraints.Size;

public class ChatDtos {

    public static class SendMessageRequest {
        @Size(max = 1500, message = "Message cannot exceed 1500 characters")
        private String content;
        private String contextType;
        private Long contextId;

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getContextType() { return contextType; }
        public void setContextType(String contextType) { this.contextType = contextType; }
        public Long getContextId() { return contextId; }
        public void setContextId(Long contextId) { this.contextId = contextId; }
    }

    public static class ChatMessageResponse {
        private Long id;
        private Long senderId;
        private String senderName;
        private String senderAvatarUrl;
        private Long recipientId;
        private String recipientName;
        private String recipientAvatarUrl;
        private String content;
        private String attachmentUrl;
        private String contextType;
        private Long contextId;
        private boolean read;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }
        public String getSenderAvatarUrl() { return senderAvatarUrl; }
        public void setSenderAvatarUrl(String senderAvatarUrl) { this.senderAvatarUrl = senderAvatarUrl; }
        public Long getRecipientId() { return recipientId; }
        public void setRecipientId(Long recipientId) { this.recipientId = recipientId; }
        public String getRecipientName() { return recipientName; }
        public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
        public String getRecipientAvatarUrl() { return recipientAvatarUrl; }
        public void setRecipientAvatarUrl(String recipientAvatarUrl) { this.recipientAvatarUrl = recipientAvatarUrl; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getAttachmentUrl() { return attachmentUrl; }
        public void setAttachmentUrl(String attachmentUrl) { this.attachmentUrl = attachmentUrl; }
        public String getContextType() { return contextType; }
        public void setContextType(String contextType) { this.contextType = contextType; }
        public Long getContextId() { return contextId; }
        public void setContextId(Long contextId) { this.contextId = contextId; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class ConversationSummaryDto {
        private Long partnerId;
        private String partnerName;
        private String partnerAvatarUrl;
        private String partnerRole;
        private String lastMessage;
        private String lastMessageAt;
        private long unreadCount;
        private boolean blockedByMe;
        private boolean blockedMe;

        public Long getPartnerId() { return partnerId; }
        public void setPartnerId(Long partnerId) { this.partnerId = partnerId; }
        public String getPartnerName() { return partnerName; }
        public void setPartnerName(String partnerName) { this.partnerName = partnerName; }
        public String getPartnerAvatarUrl() { return partnerAvatarUrl; }
        public void setPartnerAvatarUrl(String partnerAvatarUrl) { this.partnerAvatarUrl = partnerAvatarUrl; }
        public String getPartnerRole() { return partnerRole; }
        public void setPartnerRole(String partnerRole) { this.partnerRole = partnerRole; }
        public String getLastMessage() { return lastMessage; }
        public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
        public String getLastMessageAt() { return lastMessageAt; }
        public void setLastMessageAt(String lastMessageAt) { this.lastMessageAt = lastMessageAt; }
        public long getUnreadCount() { return unreadCount; }
        public void setUnreadCount(long unreadCount) { this.unreadCount = unreadCount; }
        public boolean isBlockedByMe() { return blockedByMe; }
        public void setBlockedByMe(boolean blockedByMe) { this.blockedByMe = blockedByMe; }
        public boolean isBlockedMe() { return blockedMe; }
        public void setBlockedMe(boolean blockedMe) { this.blockedMe = blockedMe; }
    }
}
