package com.kindlink.dto;

import jakarta.validation.constraints.Min;
import java.util.List;

public class WalletDtos {

    public static class CreditTransactionResponse {
        private Long id;
        private Long userId;
        private String userName;
        private String transactionType;
        private int amount;
        private int balanceAfter;
        private String description;
        private String referenceType;
        private Long referenceId;
        private String createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        public String getTransactionType() { return transactionType; }
        public void setTransactionType(String transactionType) { this.transactionType = transactionType; }
        public int getAmount() { return amount; }
        public void setAmount(int amount) { this.amount = amount; }
        public int getBalanceAfter() { return balanceAfter; }
        public void setBalanceAfter(int balanceAfter) { this.balanceAfter = balanceAfter; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getReferenceType() { return referenceType; }
        public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
        public Long getReferenceId() { return referenceId; }
        public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class CreditRuleDto {
        private Long id;
        private String ruleKey;
        private String label;
        @Min(value = 0, message = "Credit amount must be 0 or greater")
        private int creditAmount;
        private String description;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getRuleKey() { return ruleKey; }
        public void setRuleKey(String ruleKey) { this.ruleKey = ruleKey; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public int getCreditAmount() { return creditAmount; }
        public void setCreditAmount(int creditAmount) { this.creditAmount = creditAmount; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class WalletResponse {
        private int balance;
        private int totalEarned;
        private int totalSpent;
        private List<CreditTransactionResponse> transactions;
        private List<CreditRuleDto> rules;

        public int getBalance() { return balance; }
        public void setBalance(int balance) { this.balance = balance; }
        public int getTotalEarned() { return totalEarned; }
        public void setTotalEarned(int totalEarned) { this.totalEarned = totalEarned; }
        public int getTotalSpent() { return totalSpent; }
        public void setTotalSpent(int totalSpent) { this.totalSpent = totalSpent; }
        public List<CreditTransactionResponse> getTransactions() { return transactions; }
        public void setTransactions(List<CreditTransactionResponse> transactions) { this.transactions = transactions; }
        public List<CreditRuleDto> getRules() { return rules; }
        public void setRules(List<CreditRuleDto> rules) { this.rules = rules; }
    }
}
