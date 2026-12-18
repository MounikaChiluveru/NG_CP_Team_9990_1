package com.kindlink.repository;

import com.kindlink.entity.SavedListing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SavedListingRepository extends JpaRepository<SavedListing, Long> {
    List<SavedListing> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<SavedListing> findByUserIdAndListingTypeAndListingId(Long userId, String listingType, Long listingId);
}
