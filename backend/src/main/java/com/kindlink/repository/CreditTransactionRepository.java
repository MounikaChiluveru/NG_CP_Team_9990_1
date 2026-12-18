package com.kindlink.repository;

import com.kindlink.entity.CreditTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CreditTransactionRepository extends JpaRepository<CreditTransaction, Long> {
    List<CreditTransaction> findByWalletUserIdOrderByCreatedAtDesc(Long userId);
    List<CreditTransaction> findTop50ByOrderByCreatedAtDesc();
    boolean existsByIdempotencyKey(String idempotencyKey);
}
