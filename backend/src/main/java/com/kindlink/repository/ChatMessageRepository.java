package com.kindlink.repository;

import com.kindlink.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
        SELECT m FROM ChatMessage m
        WHERE (m.sender.id = :u1 AND m.recipient.id = :u2)
           OR (m.sender.id = :u2 AND m.recipient.id = :u1)
        ORDER BY m.createdAt ASC
    """)
    List<ChatMessage> findConversation(@Param("u1") Long userId1, @Param("u2") Long userId2);

    @Query("""
        SELECT m FROM ChatMessage m
        WHERE m.sender.id = :userId OR m.recipient.id = :userId
        ORDER BY m.createdAt DESC
    """)
    List<ChatMessage> findAllForUser(@Param("userId") Long userId);

    long countByRecipientIdAndReadFalse(Long recipientId);

    long countBySenderIdAndRecipientIdAndReadFalse(Long senderId, Long recipientId);
}
