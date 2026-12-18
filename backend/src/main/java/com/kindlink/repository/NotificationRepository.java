package com.kindlink.repository;

import com.kindlink.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndReadFalse(Long userId);
    boolean existsByUserIdAndNotificationTypeAndReferenceTypeAndReferenceId(
            Long userId, String notificationType, String referenceType, Long referenceId);
}
