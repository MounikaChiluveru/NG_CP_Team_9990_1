package com.kindlink.service;

import com.kindlink.dto.AuthDtos.*;
import com.kindlink.entity.Role;
import com.kindlink.entity.RoleName;
import com.kindlink.entity.User;
import com.kindlink.entity.UserProfile;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.repository.RoleRepository;
import com.kindlink.repository.UserProfileRepository;
import com.kindlink.repository.UserRepository;
import com.kindlink.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final WalletService walletService;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       UserProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil,
                       WalletService walletService,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.walletService = walletService;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("An account with this email already exists.");
        }

        final RoleName requestedRole = "VOLUNTEER".equalsIgnoreCase(req.getRole())
                ? RoleName.VOLUNTEER
                : RoleName.USER;
        Role role = roleRepository.findByName(requestedRole)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + requestedRole));

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(role);
        user.setActive(true);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setLocation(req.getLocation() != null ? req.getLocation().trim() : "Community Member");
        profile.setVolunteerEnabled(true);
        profile = profileRepository.save(profile);
        user.setProfile(profile);

        var wallet = walletService.initializeWallet(user);
        user.setWallet(wallet);

        notificationService.notify(
                user,
                "Welcome to KindLink!",
                "Your account is ready with " + wallet.getBalance() + " starter KindCredits.",
                "WELCOME",
                "USER",
                user.getId()
        );

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().getName().name());
        return new AuthResponse(token, toUserSummary(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, req.getPassword())
        );

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().getName().name());
        return new AuthResponse(token, toUserSummary(user));
    }

    @Transactional
    public void changePassword(User user, ChangePasswordRequest req) {
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    public UserSummaryDto toUserSummary(User user) {
        UserSummaryDto dto = new UserSummaryDto();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole().getName().name());
        dto.setActive(user.isActive());

        UserProfile p = user.getProfile();
        if (p != null) {
            dto.setAvatarUrl(p.getAvatarUrl());
            dto.setLocation(p.getLocation());
            dto.setAverageRating(p.getAverageRating());
            dto.setTotalReviews(p.getTotalReviews());
            dto.setCompletedContributions(p.getCompletedContributions());
        }
        if (user.getWallet() != null) {
            dto.setCreditBalance(user.getWallet().getBalance());
        }
        return dto;
    }
}
