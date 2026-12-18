package com.kindlink.service;

import com.kindlink.dto.WalletDtos.CreditRuleDto;
import com.kindlink.dto.WalletDtos.CreditTransactionResponse;
import com.kindlink.dto.WalletDtos.WalletResponse;
import com.kindlink.entity.CreditRule;
import com.kindlink.entity.CreditTransaction;
import com.kindlink.entity.CreditWallet;
import com.kindlink.entity.User;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.InsufficientCreditsException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.repository.CreditRuleRepository;
import com.kindlink.repository.CreditTransactionRepository;
import com.kindlink.repository.CreditWalletRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WalletService {

    public static final String RULE_STARTER_BALANCE = "STARTER_BALANCE";
    public static final String RULE_HELP_REQUEST_COST = "HELP_REQUEST_COST";
    public static final String RULE_HELP_COMPLETE_REWARD = "HELP_COMPLETE_REWARD";
    public static final String RULE_SKILL_BOOK_COST = "SKILL_BOOK_COST";
    public static final String RULE_SKILL_COMPLETE_REWARD = "SKILL_COMPLETE_REWARD";
    public static final String RULE_RESOURCE_BORROW_COST = "RESOURCE_BORROW_COST";
    public static final String RULE_RESOURCE_LEND_REWARD = "RESOURCE_LEND_REWARD";

    private final CreditWalletRepository walletRepository;
    private final CreditTransactionRepository transactionRepository;
    private final CreditRuleRepository ruleRepository;
    private final NotificationService notificationService;

    @Value("${kindlink.credits.starter-balance:25}")
    private int defaultStarterBalance;

    public WalletService(CreditWalletRepository walletRepository,
                         CreditTransactionRepository transactionRepository,
                         CreditRuleRepository ruleRepository,
                         NotificationService notificationService) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.ruleRepository = ruleRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public CreditWallet initializeWallet(User user) {
        int starter = getRuleAmount(RULE_STARTER_BALANCE, defaultStarterBalance);
        CreditWallet wallet = new CreditWallet();
        wallet.setUser(user);
        wallet.setBalance(starter);
        wallet.setTotalEarned(starter);
        wallet.setTotalSpent(0);
        wallet = walletRepository.save(wallet);

        if (starter > 0) {
            CreditTransaction tx = new CreditTransaction();
            tx.setWallet(wallet);
            tx.setTransactionType("STARTER");
            tx.setAmount(starter);
            tx.setBalanceAfter(starter);
            tx.setDescription("Welcome starter KindCredits bonus");
            tx.setReferenceType("USER_REGISTRATION");
            tx.setReferenceId(user.getId());
            tx.setIdempotencyKey("STARTER_USER_" + user.getId());
            transactionRepository.save(tx);
        }
        return wallet;
    }

    @Transactional(readOnly = true)
    public int getRuleAmount(String ruleKey, int fallback) {
        return ruleRepository.findByRuleKey(ruleKey)
                .map(CreditRule::getCreditAmount)
                .orElse(fallback);
    }

    @Transactional
    public void spendCredits(Long userId, int amount, String description, String refType, Long refId, String idempotencyKey) {
        if (amount <= 0) {
            return;
        }
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            return; // Duplicate transaction prevented
        }

        CreditWallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit wallet not found for user."));

        if (wallet.getBalance() < amount) {
            throw new InsufficientCreditsException(
                    "Insufficient KindCredits. Required: " + amount + ", Available: " + wallet.getBalance()
                            + ". Earn more credits by helping others, teaching skills, or lending resources!");
        }

        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setTotalSpent(wallet.getTotalSpent() + amount);
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setTransactionType("SPEND");
        tx.setAmount(-amount);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setDescription(description);
        tx.setReferenceType(refType);
        tx.setReferenceId(refId);
        tx.setIdempotencyKey(idempotencyKey);
        transactionRepository.save(tx);

        notificationService.notify(
                wallet.getUser(),
                "KindCredits Deducted (-" + amount + ")",
                description + ". New balance: " + wallet.getBalance() + " KindCredits.",
                "CREDIT_SPENT",
                refType,
                refId
        );
    }

    @Transactional
    public void earnCredits(Long userId, int amount, String description, String refType, Long refId, String idempotencyKey) {
        if (amount <= 0) {
            return;
        }
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            return; // Prevent duplicate reward payouts
        }

        CreditWallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit wallet not found for user."));

        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setTotalEarned(wallet.getTotalEarned() + amount);
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setTransactionType("EARN");
        tx.setAmount(amount);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setDescription(description);
        tx.setReferenceType(refType);
        tx.setReferenceId(refId);
        tx.setIdempotencyKey(idempotencyKey);
        transactionRepository.save(tx);

        notificationService.notify(
                wallet.getUser(),
                "KindCredits Earned (+" + amount + ")",
                description + ". New balance: " + wallet.getBalance() + " KindCredits.",
                "CREDIT_EARNED",
                refType,
                refId
        );
    }

    @Transactional
    public void refundCredits(Long userId, int amount, String description, String refType, Long refId, String idempotencyKey) {
        if (amount <= 0) {
            return;
        }
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            return;
        }

        CreditWallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit wallet not found for user."));

        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setTotalSpent(Math.max(0, wallet.getTotalSpent() - amount));
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setTransactionType("REFUND");
        tx.setAmount(amount);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setDescription(description);
        tx.setReferenceType(refType);
        tx.setReferenceId(refId);
        tx.setIdempotencyKey(idempotencyKey);
        transactionRepository.save(tx);

        notificationService.notify(
                wallet.getUser(),
                "KindCredits Refunded (+" + amount + ")",
                description + ". New balance: " + wallet.getBalance() + " KindCredits.",
                "CREDIT_REFUND",
                refType,
                refId
        );
    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletSummary(Long userId) {
        CreditWallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit wallet not found."));

        WalletResponse res = new WalletResponse();
        res.setBalance(wallet.getBalance());
        res.setTotalEarned(wallet.getTotalEarned());
        res.setTotalSpent(wallet.getTotalSpent());
        res.setTransactions(transactionRepository.findByWalletUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toTransactionDto)
                .toList());
        res.setRules(getAllRules());
        return res;
    }

    @Transactional(readOnly = true)
    public List<CreditRuleDto> getAllRules() {
        return ruleRepository.findAll().stream().map(r -> {
            CreditRuleDto dto = new CreditRuleDto();
            dto.setId(r.getId());
            dto.setRuleKey(r.getRuleKey());
            dto.setLabel(r.getLabel());
            dto.setCreditAmount(r.getCreditAmount());
            dto.setDescription(r.getDescription());
            return dto;
        }).toList();
    }

    @Transactional
    public CreditRuleDto updateRule(Long ruleId, int newAmount) {
        if (newAmount < 0 || newAmount > 1000) {
            throw new BadRequestException("Credit rule amount must be between 0 and 1000.");
        }
        CreditRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit rule not found."));
        rule.setCreditAmount(newAmount);
        rule = ruleRepository.save(rule);

        CreditRuleDto dto = new CreditRuleDto();
        dto.setId(rule.getId());
        dto.setRuleKey(rule.getRuleKey());
        dto.setLabel(rule.getLabel());
        dto.setCreditAmount(rule.getCreditAmount());
        dto.setDescription(rule.getDescription());
        return dto;
    }

    public CreditTransactionResponse toTransactionDto(CreditTransaction tx) {
        CreditTransactionResponse dto = new CreditTransactionResponse();
        dto.setId(tx.getId());
        dto.setUserId(tx.getWallet().getUser().getId());
        dto.setUserName(tx.getWallet().getUser().getFullName());
        dto.setTransactionType(tx.getTransactionType());
        dto.setAmount(tx.getAmount());
        dto.setBalanceAfter(tx.getBalanceAfter());
        dto.setDescription(tx.getDescription());
        dto.setReferenceType(tx.getReferenceType());
        dto.setReferenceId(tx.getReferenceId());
        dto.setCreatedAt(tx.getCreatedAt() != null ? tx.getCreatedAt().toString() : "");
        return dto;
    }
}
