package com.kindlink.repository;

import com.kindlink.entity.BorrowingRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BorrowingRequestRepository extends JpaRepository<BorrowingRequest, Long> {
    List<BorrowingRequest> findByBorrowerIdOrderByCreatedAtDesc(Long borrowerId);
    List<BorrowingRequest> findByResourceOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<BorrowingRequest> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
