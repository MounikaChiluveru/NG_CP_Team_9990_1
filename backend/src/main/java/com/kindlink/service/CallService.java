package com.kindlink.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kindlink.dto.CallDtos.CallSessionResponse;
import com.kindlink.entity.*;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CallService {

    private final CallSessionRepository callRepository;
    private final HelpRequestRepository helpRequestRepository;
    private final SkillExchangeRequestRepository skillExchangeRepository;
    private final BorrowingRequestRepository borrowingRepository;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public CallService(CallSessionRepository callRepository,
                       HelpRequestRepository helpRequestRepository,
                       SkillExchangeRequestRepository skillExchangeRepository,
                       BorrowingRequestRepository borrowingRepository,
                       NotificationService notificationService,
                       ObjectMapper objectMapper) {
        this.callRepository = callRepository;
        this.helpRequestRepository = helpRequestRepository;
        this.skillExchangeRepository = skillExchangeRepository;
        this.borrowingRepository = borrowingRepository;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CallSessionResponse startCall(User caller, String exchangeType, Long exchangeId) {
        String type = exchangeType.trim().toUpperCase();
        User callee = resolveAcceptedExchangePartner(caller.getId(), type, exchangeId);

        CallSession session = new CallSession();
        session.setCaller(caller);
        session.setCallee(callee);
        session.setExchangeType(type);
        session.setExchangeId(exchangeId);
        session.setStatus("RINGING");
        session = callRepository.save(session);

        notificationService.notify(
                callee,
                caller,
                "Incoming Audio Call",
                caller.getFullName() + " is calling you regarding " + type + " #" + exchangeId + ".",
                "INCOMING_AUDIO_CALL",
                "CALL",
                session.getId()
        );

        return toDto(session);
    }

    private User resolveAcceptedExchangePartner(Long callerId, String type, Long exchangeId) {
        switch (type) {
            case "HELP" -> {
                HelpRequest hr = helpRequestRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Help exchange not found."));
                if (!"ACCEPTED".equals(hr.getStatus()) && !"IN_PROGRESS".equals(hr.getStatus()) && !"COMPLETED".equals(hr.getStatus())) {
                    throw new BadRequestException("Audio calling is available only after a volunteer has been accepted.");
                }
                if (hr.getRequester().getId().equals(callerId) && hr.getAssignedVolunteer() != null) {
                    return hr.getAssignedVolunteer();
                } else if (hr.getAssignedVolunteer() != null && hr.getAssignedVolunteer().getId().equals(callerId)) {
                    return hr.getRequester();
                }
                throw new UnauthorizedException("Only confirmed Help exchange participants can start an audio call.");
            }
            case "SKILL" -> {
                SkillExchangeRequest sx = skillExchangeRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Skill exchange not found."));
                if (!"ACCEPTED".equals(sx.getStatus()) && !"SCHEDULED".equals(sx.getStatus()) && !"COMPLETED".equals(sx.getStatus())) {
                    throw new BadRequestException("Audio calling is available only after the skill session is accepted.");
                }
                if (sx.getLearner().getId().equals(callerId)) {
                    return sx.getSkill().getTeacher();
                } else if (sx.getSkill().getTeacher().getId().equals(callerId)) {
                    return sx.getLearner();
                }
                throw new UnauthorizedException("Only confirmed Skill exchange participants can start an audio call.");
            }
            case "RESOURCE" -> {
                BorrowingRequest br = borrowingRepository.findById(exchangeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Borrowing record not found."));
                if (!"APPROVED".equals(br.getStatus()) && !"BORROWED".equals(br.getStatus())
                        && !"RETURN_PENDING".equals(br.getStatus()) && !"RETURNED".equals(br.getStatus())) {
                    throw new BadRequestException("Audio calling is available only after the borrowing request is approved.");
                }
                if (br.getBorrower().getId().equals(callerId)) {
                    return br.getResource().getOwner();
                } else if (br.getResource().getOwner().getId().equals(callerId)) {
                    return br.getBorrower();
                }
                throw new UnauthorizedException("Only confirmed Resource exchange participants can start an audio call.");
            }
            default -> throw new BadRequestException("Exchange type must be HELP, SKILL, or RESOURCE.");
        }
    }

    @Transactional(readOnly = true)
    public List<CallSessionResponse> getIncomingCalls(Long userId) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(3);
        return callRepository.findByCalleeIdAndStatusOrderByCreatedAtDesc(userId, "RINGING")
                .stream()
                .filter(c -> c.getCreatedAt() != null && c.getCreatedAt().isAfter(cutoff))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public CallSessionResponse getCall(Long callId, User viewer) {
        CallSession session = getAuthorizedSession(callId, viewer.getId());
        return toDto(session);
    }

    @Transactional
    public CallSessionResponse postOffer(Long callId, User caller, String sdp) {
        CallSession session = getAuthorizedSession(callId, caller.getId());
        if (!session.getCaller().getId().equals(caller.getId())) {
            throw new UnauthorizedException("Only the caller can post the SDP offer.");
        }
        session.setOfferSdp(sdp);
        return toDto(callRepository.save(session));
    }

    @Transactional
    public CallSessionResponse answerCall(Long callId, User callee, String sdp) {
        CallSession session = getAuthorizedSession(callId, callee.getId());
        if (!session.getCallee().getId().equals(callee.getId())) {
            throw new UnauthorizedException("Only the callee can answer this call.");
        }
        session.setAnswerSdp(sdp);
        session.setStatus("ACTIVE");
        return toDto(callRepository.save(session));
    }

    @Transactional
    public CallSessionResponse addIceCandidate(Long callId, User participant, String candidateJson) {
        CallSession session = getAuthorizedSession(callId, participant.getId());
        boolean isCaller = session.getCaller().getId().equals(participant.getId());
        String existing = isCaller ? session.getCallerIce() : session.getCalleeIce();
        try {
            List<String> list = existing != null && !existing.isBlank()
                    ? objectMapper.readValue(existing, new TypeReference<List<String>>() {})
                    : new ArrayList<>();
            list.add(candidateJson);
            String updated = objectMapper.writeValueAsString(list);
            if (isCaller) session.setCallerIce(updated);
            else session.setCalleeIce(updated);
        } catch (Exception ex) {
            throw new BadRequestException("Invalid ICE candidate format.");
        }
        return toDto(callRepository.save(session));
    }

    @Transactional
    public CallSessionResponse declineCall(Long callId, User callee) {
        CallSession session = getAuthorizedSession(callId, callee.getId());
        if (!session.getCallee().getId().equals(callee.getId())) {
            throw new UnauthorizedException("Only the callee can decline this call.");
        }
        session.setStatus("DECLINED");
        session.setEndedAt(LocalDateTime.now());
        return toDto(callRepository.save(session));
    }

    @Transactional
    public CallSessionResponse endCall(Long callId, User participant) {
        CallSession session = getAuthorizedSession(callId, participant.getId());
        session.setStatus("ENDED");
        session.setEndedAt(LocalDateTime.now());
        return toDto(callRepository.save(session));
    }

    private CallSession getAuthorizedSession(Long callId, Long userId) {
        CallSession session = callRepository.findById(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call session not found."));
        if (!session.getCaller().getId().equals(userId) && !session.getCallee().getId().equals(userId)) {
            throw new UnauthorizedException("You are not a participant of this call.");
        }
        return session;
    }

    private CallSessionResponse toDto(CallSession c) {
        CallSessionResponse dto = new CallSessionResponse();
        dto.setId(c.getId());
        dto.setCallerId(c.getCaller().getId());
        dto.setCallerName(c.getCaller().getFullName());
        if (c.getCaller().getProfile() != null) {
            dto.setCallerAvatarUrl(c.getCaller().getProfile().getAvatarUrl());
        }
        dto.setCalleeId(c.getCallee().getId());
        dto.setCalleeName(c.getCallee().getFullName());
        if (c.getCallee().getProfile() != null) {
            dto.setCalleeAvatarUrl(c.getCallee().getProfile().getAvatarUrl());
        }
        dto.setExchangeType(c.getExchangeType());
        dto.setExchangeId(c.getExchangeId());
        dto.setStatus(c.getStatus());
        dto.setOfferSdp(c.getOfferSdp());
        dto.setAnswerSdp(c.getAnswerSdp());
        dto.setCallerIce(c.getCallerIce());
        dto.setCalleeIce(c.getCalleeIce());
        dto.setCreatedAt(c.getCreatedAt() != null ? c.getCreatedAt().toString() : "");
        return dto;
    }
}
