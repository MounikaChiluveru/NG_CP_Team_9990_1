package com.kindlink.service;

import com.kindlink.dto.ChatDtos.*;
import com.kindlink.entity.ChatMessage;
import com.kindlink.entity.User;
import com.kindlink.entity.UserBlock;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.ChatMessageRepository;
import com.kindlink.repository.UserBlockRepository;
import com.kindlink.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class ChatService {

    private final ChatMessageRepository messageRepository;
    private final UserBlockRepository blockRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    public ChatService(ChatMessageRepository messageRepository,
                       UserBlockRepository blockRepository,
                       UserRepository userRepository,
                       FileStorageService fileStorageService,
                       NotificationService notificationService) {
        this.messageRepository = messageRepository;
        this.blockRepository = blockRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<ConversationSummaryDto> getConversations(User me) {
        List<ChatMessage> all = messageRepository.findAllForUser(me.getId());
        Map<Long, ConversationSummaryDto> ordered = new LinkedHashMap<>();

        for (ChatMessage m : all) {
            User partner = m.getSender().getId().equals(me.getId()) ? m.getRecipient() : m.getSender();
            if (!ordered.containsKey(partner.getId())) {
                ConversationSummaryDto sum = new ConversationSummaryDto();
                sum.setPartnerId(partner.getId());
                sum.setPartnerName(partner.getFullName());
                if (partner.getProfile() != null) {
                    sum.setPartnerAvatarUrl(partner.getProfile().getAvatarUrl());
                }
                sum.setPartnerRole(partner.getRole().getName().name());
                String preview = (m.getContent() != null && !m.getContent().isBlank())
                        ? m.getContent()
                        : (m.getAttachmentUrl() != null ? "[Image Attachment]" : "");
                sum.setLastMessage(preview);
                sum.setLastMessageAt(m.getCreatedAt() != null ? m.getCreatedAt().toString() : "");
                sum.setUnreadCount(messageRepository.countBySenderIdAndRecipientIdAndReadFalse(partner.getId(), me.getId()));
                sum.setBlockedByMe(blockRepository.existsByBlockerIdAndBlockedId(me.getId(), partner.getId()));
                sum.setBlockedMe(blockRepository.existsByBlockerIdAndBlockedId(partner.getId(), me.getId()));
                ordered.put(partner.getId(), sum);
            }
        }
        return new ArrayList<>(ordered.values());
    }

    @Transactional
    public List<ChatMessageResponse> getConversationWith(User me, Long partnerId) {
        if (me.getId().equals(partnerId)) {
            throw new BadRequestException("Cannot open a chat conversation with yourself.");
        }
        userRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Recipient user not found."));

        List<ChatMessage> messages = messageRepository.findConversation(me.getId(), partnerId);
        List<ChatMessage> unreadToMark = new ArrayList<>();
        for (ChatMessage m : messages) {
            if (m.getRecipient().getId().equals(me.getId()) && !m.isRead()) {
                m.setRead(true);
                unreadToMark.add(m);
            }
        }
        if (!unreadToMark.isEmpty()) {
            messageRepository.saveAll(unreadToMark);
        }
        return messages.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ConversationSummaryDto getPartnerHeader(User me, Long partnerId) {
        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        ConversationSummaryDto dto = new ConversationSummaryDto();
        dto.setPartnerId(partner.getId());
        dto.setPartnerName(partner.getFullName());
        if (partner.getProfile() != null) {
            dto.setPartnerAvatarUrl(partner.getProfile().getAvatarUrl());
        }
        dto.setPartnerRole(partner.getRole().getName().name());
        dto.setBlockedByMe(blockRepository.existsByBlockerIdAndBlockedId(me.getId(), partnerId));
        dto.setBlockedMe(blockRepository.existsByBlockerIdAndBlockedId(partnerId, me.getId()));
        return dto;
    }

    @Transactional
    public ChatMessageResponse sendMessage(User sender, Long recipientId, SendMessageRequest req, MultipartFile attachment) {
        if (sender.getId().equals(recipientId)) {
            throw new BadRequestException("You cannot send a message to yourself.");
        }
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("Recipient user not found."));
        if (!recipient.isActive()) {
            throw new BadRequestException("This account is currently suspended.");
        }
        if (blockRepository.existsByBlockerIdAndBlockedId(recipientId, sender.getId())) {
            throw new UnauthorizedException("You cannot message this user because they have blocked you.");
        }
        if (blockRepository.existsByBlockerIdAndBlockedId(sender.getId(), recipientId)) {
            throw new BadRequestException("Unblock this user before sending them a message.");
        }

        String text = req != null && req.getContent() != null ? req.getContent().trim() : "";
        boolean hasFile = attachment != null && !attachment.isEmpty();
        if (text.isEmpty() && !hasFile) {
            throw new BadRequestException("Please enter a message or attach an image.");
        }

        ChatMessage msg = new ChatMessage();
        msg.setSender(sender);
        msg.setRecipient(recipient);
        msg.setContent(text);
        if (hasFile) {
            msg.setAttachmentUrl(fileStorageService.storeImage(attachment, "chat"));
        }
        if (req != null) {
            msg.setContextType(req.getContextType());
            msg.setContextId(req.getContextId());
        }
        msg.setRead(false);
        msg = messageRepository.save(msg);

        String snippet = !text.isEmpty()
                ? (text.length() > 90 ? text.substring(0, 90) + "..." : text)
                : "Sent an image attachment";
        notificationService.notify(
                recipient,
                sender,
                "New Message from " + sender.getFullName(),
                snippet,
                "CHAT_MESSAGE",
                "CHAT",
                sender.getId()
        );

        return toDto(msg);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return messageRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public void blockUser(User blocker, Long targetUserId) {
        if (blocker.getId().equals(targetUserId)) {
            throw new BadRequestException("You cannot block yourself.");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!blockRepository.existsByBlockerIdAndBlockedId(blocker.getId(), targetUserId)) {
            UserBlock block = new UserBlock();
            block.setBlocker(blocker);
            block.setBlocked(target);
            blockRepository.save(block);
        }
    }

    @Transactional
    public void unblockUser(User blocker, Long targetUserId) {
        blockRepository.findByBlockerIdAndBlockedId(blocker.getId(), targetUserId)
                .ifPresent(blockRepository::delete);
    }

    public ChatMessageResponse toDto(ChatMessage m) {
        ChatMessageResponse dto = new ChatMessageResponse();
        dto.setId(m.getId());
        dto.setSenderId(m.getSender().getId());
        dto.setSenderName(m.getSender().getFullName());
        if (m.getSender().getProfile() != null) {
            dto.setSenderAvatarUrl(m.getSender().getProfile().getAvatarUrl());
        }
        dto.setRecipientId(m.getRecipient().getId());
        dto.setRecipientName(m.getRecipient().getFullName());
        if (m.getRecipient().getProfile() != null) {
            dto.setRecipientAvatarUrl(m.getRecipient().getProfile().getAvatarUrl());
        }
        dto.setContent(m.getContent());
        dto.setAttachmentUrl(m.getAttachmentUrl());
        dto.setContextType(m.getContextType());
        dto.setContextId(m.getContextId());
        dto.setRead(m.isRead());
        dto.setCreatedAt(m.getCreatedAt() != null ? m.getCreatedAt().toString() : "");
        return dto;
    }
}
