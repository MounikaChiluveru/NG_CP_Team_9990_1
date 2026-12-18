package com.kindlink.repository;

import com.kindlink.entity.SkillExchangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SkillExchangeRequestRepository extends JpaRepository<SkillExchangeRequest, Long> {
    List<SkillExchangeRequest> findByLearnerIdOrderByCreatedAtDesc(Long learnerId);
    List<SkillExchangeRequest> findBySkillTeacherIdOrderByCreatedAtDesc(Long teacherId);
    List<SkillExchangeRequest> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
