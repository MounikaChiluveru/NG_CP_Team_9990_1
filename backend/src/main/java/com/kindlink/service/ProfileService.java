package com.kindlink.service;

import com.kindlink.dto.ProfileDtos.ProfileResponse;
import com.kindlink.dto.ProfileDtos.UpdateProfileRequest;
import com.kindlink.entity.User;
import com.kindlink.entity.UserProfile;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.repository.UserProfileRepository;
import com.kindlink.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final FileStorageService fileStorageService;

    public ProfileService(UserRepository userRepository,
                          UserProfileRepository profileRepository,
                          FileStorageService fileStorageService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId, boolean includePrivateFields) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        return toDto(user, profile, includePrivateFields);
    }

    @Transactional
    public ProfileResponse updateProfile(User user, UpdateProfileRequest req) {
        UserProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));

        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            user.setFullName(req.getFullName().trim());
            userRepository.save(user);
        }
        if (req.getUsername() != null) {
            String uname = req.getUsername().trim();
            if (uname.isEmpty()) {
                profile.setUsername(null);
            } else {
                if (!uname.matches("^[a-zA-Z0-9._-]{3,40}$")) {
                    throw new BadRequestException("Username must be 3-40 characters (letters, numbers, ., _, -).");
                }
                if (profileRepository.existsByUsernameIgnoreCaseAndUserIdNot(uname, user.getId())) {
                    throw new BadRequestException("That username is already taken.");
                }
                profile.setUsername(uname);
            }
        }
        if (req.getBio() != null) {
            profile.setBio(req.getBio().trim());
        }
        if (req.getLocation() != null) {
            profile.setLocation(req.getLocation().trim());
        }
        if (req.getPhone() != null) {
            profile.setPhone(req.getPhone().trim());
        }
        if (req.getVolunteerEnabled() != null) {
            profile.setVolunteerEnabled(req.getVolunteerEnabled());
        }
        if (req.getSkillsCanTeach() != null) {
            profile.setSkillsCanTeach(req.getSkillsCanTeach().trim());
        }
        if (req.getSkillsWanted() != null) {
            profile.setSkillsWanted(req.getSkillsWanted().trim());
        }
        if (req.getLanguages() != null) {
            profile.setLanguages(req.getLanguages().trim());
        }
        if (req.getAvailability() != null) {
            profile.setAvailability(req.getAvailability().trim());
        }
        if (req.getExperience() != null) {
            profile.setExperience(req.getExperience().trim());
        }
        if (req.getPortfolioSummary() != null) {
            profile.setPortfolioSummary(req.getPortfolioSummary().trim());
        }

        profile = profileRepository.save(profile);
        return toDto(user, profile, true);
    }

    @Transactional
    public ProfileResponse updateAvatar(User user, MultipartFile file) {
        UserProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        String oldAvatar = profile.getAvatarUrl();
        String avatarUrl = fileStorageService.storeImage(file, "avatars");
        profile.setAvatarUrl(avatarUrl);
        profile = profileRepository.save(profile);
        if (oldAvatar != null && !oldAvatar.equals(avatarUrl)) {
            fileStorageService.deleteLocalUpload(oldAvatar);
        }
        return toDto(user, profile, true);
    }

    @Transactional
    public ProfileResponse removeAvatar(User user) {
        UserProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        String oldAvatar = profile.getAvatarUrl();
        profile.setAvatarUrl(null);
        profile = profileRepository.save(profile);
        fileStorageService.deleteLocalUpload(oldAvatar);
        return toDto(user, profile, true);
    }

    @Transactional
    public ProfileResponse updateCertificate(User user, MultipartFile file) {
        UserProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        String oldCert = profile.getCertificateUrl();
        String certUrl = fileStorageService.storeDocumentOrImage(file, "certificates");
        profile.setCertificateUrl(certUrl);
        profile = profileRepository.save(profile);
        if (oldCert != null && !oldCert.equals(certUrl)) {
            fileStorageService.deleteLocalUpload(oldCert);
        }
        return toDto(user, profile, true);
    }

    @Transactional
    public ProfileResponse removeCertificate(User user) {
        UserProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        String oldCert = profile.getCertificateUrl();
        profile.setCertificateUrl(null);
        profile = profileRepository.save(profile);
        fileStorageService.deleteLocalUpload(oldCert);
        return toDto(user, profile, true);
    }

    @Transactional
    public void incrementContributions(Long userId) {
        profileRepository.findByUserId(userId).ifPresent(p -> {
            p.setCompletedContributions(p.getCompletedContributions() + 1);
            profileRepository.save(p);
        });
    }

    private ProfileResponse toDto(User user, UserProfile p, boolean includePrivate) {
        ProfileResponse dto = new ProfileResponse();
        dto.setUserId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setUsername(p.getUsername());
        dto.setEmail(includePrivate ? user.getEmail() : null);
        dto.setRole(user.getRole().getName().name());
        dto.setBio(p.getBio());
        dto.setLocation(p.getLocation());
        dto.setPhone(includePrivate ? p.getPhone() : null);
        dto.setAvatarUrl(p.getAvatarUrl());
        dto.setVolunteerEnabled(p.isVolunteerEnabled());
        dto.setSkillsCanTeach(p.getSkillsCanTeach());
        dto.setSkillsWanted(p.getSkillsWanted());
        dto.setLanguages(p.getLanguages());
        dto.setAvailability(p.getAvailability());
        dto.setExperience(p.getExperience());
        dto.setPortfolioSummary(p.getPortfolioSummary());
        dto.setCertificateUrl(p.getCertificateUrl());
        dto.setAverageRating(p.getAverageRating());
        dto.setTotalReviews(p.getTotalReviews());
        dto.setCompletedContributions(p.getCompletedContributions());
        dto.setCreditBalance(user.getWallet() != null ? user.getWallet().getBalance() : 0);
        dto.setJoinedAt(user.getCreatedAt() != null ? user.getCreatedAt().toString() : "");
        return dto;
    }
}
