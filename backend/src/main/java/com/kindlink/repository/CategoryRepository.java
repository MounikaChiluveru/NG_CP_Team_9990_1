package com.kindlink.repository;

import com.kindlink.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByModuleTypeAndActiveTrueOrderByNameAsc(String moduleType);
    List<Category> findAllByOrderByModuleTypeAscNameAsc();
    Optional<Category> findByNameIgnoreCaseAndModuleTypeIgnoreCase(String name, String moduleType);
}
