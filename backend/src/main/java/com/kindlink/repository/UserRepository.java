package com.kindlink.repository;

import com.kindlink.entity.RoleName;
import com.kindlink.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByActiveTrue();
    List<User> findByRoleName(RoleName roleName);
}
