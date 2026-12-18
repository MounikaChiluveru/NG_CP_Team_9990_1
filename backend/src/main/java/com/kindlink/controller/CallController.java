package com.kindlink.controller;

import com.kindlink.dto.CallDtos.*;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.CallService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/calls")
public class CallController {

    private final CallService callService;
    private final AuthService authService;

    public CallController(CallService callService, AuthService authService) {
        this.callService = callService;
        this.authService = authService;
    }

    @PostMapping("/start")
    public ResponseEntity<CallSessionResponse> startCall(
            Authentication auth,
            @Valid @RequestBody StartCallRequest request) {
        User caller = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.startCall(caller, request.getExchangeType(), request.getExchangeId()));
    }

    @GetMapping("/incoming")
    public ResponseEntity<List<CallSessionResponse>> incoming(Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.getIncomingCalls(me.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CallSessionResponse> getCall(@PathVariable Long id, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.getCall(id, me));
    }

    @PostMapping("/{id}/offer")
    public ResponseEntity<CallSessionResponse> postOffer(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody SdpPayload payload) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.postOffer(id, me, payload.getSdp()));
    }

    @PostMapping("/{id}/answer")
    public ResponseEntity<CallSessionResponse> answer(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody SdpPayload payload) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.answerCall(id, me, payload.getSdp()));
    }

    @PostMapping("/{id}/ice")
    public ResponseEntity<CallSessionResponse> addIce(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody IcePayload payload) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.addIceCandidate(id, me, payload.getCandidateJson()));
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<CallSessionResponse> decline(@PathVariable Long id, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.declineCall(id, me));
    }

    @PostMapping("/{id}/end")
    public ResponseEntity<CallSessionResponse> end(@PathVariable Long id, Authentication auth) {
        User me = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(callService.endCall(id, me));
    }
}
