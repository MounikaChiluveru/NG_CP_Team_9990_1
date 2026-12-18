package com.kindlink.controller;

import com.kindlink.dto.WalletDtos.WalletResponse;
import com.kindlink.entity.User;
import com.kindlink.service.AuthService;
import com.kindlink.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;
    private final AuthService authService;

    public WalletController(WalletService walletService, AuthService authService) {
        this.walletService = walletService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<WalletResponse> getMyWallet(Authentication auth) {
        User user = authService.getUserByEmail(auth.getName());
        return ResponseEntity.ok(walletService.getWalletSummary(user.getId()));
    }
}
