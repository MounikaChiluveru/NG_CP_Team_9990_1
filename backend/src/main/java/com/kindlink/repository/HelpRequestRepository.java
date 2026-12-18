package com.kindlink.repository;

import com.kindlink.entity.HelpRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface HelpRequestRepository extends JpaRepository<HelpRequest, Long> {
    List<HelpRequest> findAllByOrderByCreatedAtDesc();
    List<HelpRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    List<HelpRequest> findByAssignedVolunteerIdOrderByCreatedAtDesc(Long volunteerId);
    long countByStatus(String status);

    @Query("""
        SELECT h FROM HelpRequest h
        WHERE UPPER(h.status) NOT IN ('PENDING_REVIEW', 'REJECTED')
          AND (:category IS NULL OR :category = '' OR LOWER(h.category) = LOWER(:category))
          AND (:status IS NULL OR :status = '' OR UPPER(h.status) = UPPER(:status))
          AND (:priority IS NULL OR :priority = '' OR UPPER(h.priority) = UPPER(:priority))
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(h.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(h.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(h.location) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY CASE WHEN UPPER(h.priority) = 'URGENT' THEN 0
                      WHEN UPPER(h.priority) = 'HIGH' THEN 1
                      WHEN UPPER(h.priority) = 'MEDIUM' THEN 2
                      ELSE 3 END ASC,
                 h.createdAt DESC
    """)
    List<HelpRequest> searchRequests(
        @Param("keyword") String keyword,
        @Param("category") String category,
        @Param("status") String status,
        @Param("priority") String priority
    );

    @Query("""
        SELECT h FROM HelpRequest h
        WHERE UPPER(h.status) = 'PENDING_REVIEW'
        ORDER BY CASE WHEN UPPER(h.priority) = 'URGENT' THEN 0
                      WHEN UPPER(h.priority) = 'HIGH' THEN 1
                      WHEN UPPER(h.priority) = 'MEDIUM' THEN 2
                      ELSE 3 END ASC,
                 h.createdAt ASC
    """)
    List<HelpRequest> findPendingReviewUrgentFirst();
}
