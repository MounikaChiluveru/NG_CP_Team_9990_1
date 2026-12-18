package com.kindlink.repository;

import com.kindlink.entity.CommunityPost;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CommunityPostRepository extends JpaRepository<CommunityPost, Long> {
    List<CommunityPost> findByVisibleTrueOrderByCreatedAtDesc();
}
