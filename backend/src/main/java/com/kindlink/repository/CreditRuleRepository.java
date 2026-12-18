package com.kindlink.repository;

import com.kindlink.entity.CreditRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CreditRuleRepository extends JpaRepository<CreditRule, Long> {
    Optional<CreditRule> findByRuleKey(String ruleKey);
}
