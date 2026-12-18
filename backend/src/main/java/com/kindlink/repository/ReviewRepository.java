package com.kindlink.repository;

import com.kindlink.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByTargetUserIdOrderByCreatedAtDesc(Long targetUserId);
    boolean existsByReviewerIdAndExchangeTypeAndExchangeId(Long reviewerId, String exchangeType, Long exchangeId);
}
