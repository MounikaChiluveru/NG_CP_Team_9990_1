package com.kindlink.repository;

import com.kindlink.entity.CallSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CallSessionRepository extends JpaRepository<CallSession, Long> {
    List<CallSession> findByCalleeIdAndStatusOrderByCreatedAtDesc(Long calleeId, String status);
}
