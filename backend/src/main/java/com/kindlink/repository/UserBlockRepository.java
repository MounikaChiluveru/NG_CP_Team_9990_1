package com.kindlink.repository;

import com.kindlink.entity.UserBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserBlockRepository extends JpaRepository<UserBlock, Long> {
    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
    Optional<UserBlock> findByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
}
