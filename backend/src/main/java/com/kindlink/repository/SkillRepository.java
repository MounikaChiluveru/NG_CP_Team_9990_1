package com.kindlink.repository;

import com.kindlink.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    List<Skill> findByActiveTrueOrderByCreatedAtDesc();
    List<Skill> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);

    @Query("""
        SELECT s FROM Skill s
        WHERE s.active = true
          AND (:category IS NULL OR :category = '' OR LOWER(s.category) = LOWER(:category))
          AND (:teachingMode IS NULL OR :teachingMode = '' OR
               (:teachingMode = 'ONLINE' AND COALESCE(NULLIF(s.teachingMode, ''), 'BOTH') IN ('ONLINE', 'BOTH')) OR
               (:teachingMode = 'OFFLINE' AND COALESCE(NULLIF(s.teachingMode, ''), 'BOTH') IN ('OFFLINE', 'BOTH')) OR
               (:teachingMode = 'BOTH' AND COALESCE(NULLIF(s.teachingMode, ''), 'BOTH') = 'BOTH'))
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(s.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(COALESCE(s.videoTitle, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(COALESCE(s.teachingLanguage, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(COALESCE(s.skillsWantedInReturn, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY s.createdAt DESC
    """)
    List<Skill> searchSkills(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("teachingMode") String teachingMode
    );
}
