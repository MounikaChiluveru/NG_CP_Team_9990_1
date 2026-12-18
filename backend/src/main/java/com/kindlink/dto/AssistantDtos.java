package com.kindlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class AssistantDtos {

    public static class AssistantQueryRequest {
        @NotBlank(message = "Please enter a question or prompt.")
        @Size(max = 800, message = "Question cannot exceed 800 characters.")
        private String question;

        public String getQuestion() { return question; }
        public void setQuestion(String question) { this.question = question; }
    }

    public static class AssistantResponse {
        private String mode; // AI or FAQ_FALLBACK
        private String reply;
        private String suggestedCategory;
        private String draftedTitle;
        private String draftedDescription;
        private String suggestedPageUrl;
        private List<String> quickPrompts;
        private boolean requiresConfirmation;

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public String getReply() { return reply; }
        public void setReply(String reply) { this.reply = reply; }
        public String getSuggestedCategory() { return suggestedCategory; }
        public void setSuggestedCategory(String suggestedCategory) { this.suggestedCategory = suggestedCategory; }
        public String getDraftedTitle() { return draftedTitle; }
        public void setDraftedTitle(String draftedTitle) { this.draftedTitle = draftedTitle; }
        public String getDraftedDescription() { return draftedDescription; }
        public void setDraftedDescription(String draftedDescription) { this.draftedDescription = draftedDescription; }
        public String getSuggestedPageUrl() { return suggestedPageUrl; }
        public void setSuggestedPageUrl(String suggestedPageUrl) { this.suggestedPageUrl = suggestedPageUrl; }
        public List<String> getQuickPrompts() { return quickPrompts; }
        public void setQuickPrompts(List<String> quickPrompts) { this.quickPrompts = quickPrompts; }
        public boolean isRequiresConfirmation() { return requiresConfirmation; }
        public void setRequiresConfirmation(boolean requiresConfirmation) { this.requiresConfirmation = requiresConfirmation; }
    }
}
