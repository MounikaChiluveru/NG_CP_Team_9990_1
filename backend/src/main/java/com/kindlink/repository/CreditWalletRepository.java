package com.kindlink.repository;

import com.kindlink.entity.CreditWallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CreditWalletRepository extends JpaRepository<CreditWallet, Long> {
    Optional<CreditWallet> findByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM CreditWallet w WHERE w.user.id = :userId")
    Optional<CreditWallet> findByUserIdForUpdate(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(w.totalEarned), 0) FROM CreditWallet w")
    Long sumTotalEarnedCredits();

    @Query("SELECT COALESCE(SUM(w.totalSpent), 0) FROM CreditWallet w")
    Long sumTotalSpentCredits();
}
