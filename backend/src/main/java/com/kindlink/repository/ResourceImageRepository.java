package com.kindlink.repository;

import com.kindlink.entity.ResourceImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResourceImageRepository extends JpaRepository<ResourceImage, Long> {
    List<ResourceImage> findByResourceIdOrderByDisplayOrderAscIdAsc(Long resourceId);
}
