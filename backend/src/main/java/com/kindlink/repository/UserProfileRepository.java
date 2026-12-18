package com.kindlink.repository;

import com.kindlink.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {
    Optional<UserProfile> findByUserId(Long userId);
    boolean existsByUsernameIgnoreCaseAndUserIdNot(String username, Long userId);
}
