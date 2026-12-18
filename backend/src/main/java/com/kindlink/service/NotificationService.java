package com.kindlink.service;

import com.kindlink.dto.CommunityDtos.NotificationResponse;
import com.kindlink.entity.Notification;
import com.kindlink.entity.User;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(User user, String title, String message, String type, String refType, Long refId) {
        notify(user, null, title, message, type, refType, refId);
    }

    @Transactional
    public void notify(User user, User actor, String title, String message, String type, String refType, Long refId) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(type);
        notification.setReferenceType(refType);
        notification.setReferenceId(refId);
        if (actor != null && actor.getProfile() != null) {
            notification.setActorAvatarUrl(actor.getProfile().getAvatarUrl());
        } else if (user.getProfile() != null) {
            notification.setActorAvatarUrl(user.getProfile().getAvatarUrl());
        }
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Transactional
    public boolean notifyUnique(User user, User actor, String title, String message, String type, String refType, Long refId) {
        boolean alreadyExists = notificationRepository.existsByUserIdAndNotificationTypeAndReferenceTypeAndReferenceId(
                user.getId(), type, refType, refId);
        if (alreadyExists) {
            return false;
        }
        notify(user, actor, title, message, type, refType, refId);
        return true;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("Cannot modify another user's notification.");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.saveAll(list);
    }

    public NotificationResponse toDto(Notification n) {
        NotificationResponse dto = new NotificationResponse();
        dto.setId(n.getId());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setNotificationType(n.getNotificationType());
        dto.setReferenceType(n.getReferenceType());
        dto.setReferenceId(n.getReferenceId());
        dto.setActorAvatarUrl(n.getActorAvatarUrl());
        dto.setRead(n.isRead());
        dto.setCreatedAt(n.getCreatedAt() != null ? n.getCreatedAt().toString() : "");
        return dto;
    }
}
