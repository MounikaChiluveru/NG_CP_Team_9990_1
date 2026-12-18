package com.kindlink.repository;

import com.kindlink.entity.ResourceListing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ResourceListingRepository extends JpaRepository<ResourceListing, Long> {
    List<ResourceListing> findByActiveTrueOrderByCreatedAtDesc();
    List<ResourceListing> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    long countByActiveTrue();

    @Query("""
        SELECT r FROM ResourceListing r
        WHERE r.active = true
          AND (:category IS NULL OR :category = '' OR LOWER(r.category) = LOWER(:category))
          AND (:availableOnly IS NULL OR :availableOnly = false OR r.available = true)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(r.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(r.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(r.location) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY r.createdAt DESC
    """)
    List<ResourceListing> searchResources(
        @Param("keyword") String keyword,
        @Param("category") String category,
        @Param("availableOnly") Boolean availableOnly
    );
}
