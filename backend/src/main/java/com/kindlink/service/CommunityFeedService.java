package com.kindlink.service;

import com.kindlink.entity.*;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.exception.UnauthorizedException;
import com.kindlink.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CommunityFeedService {

    private static final Set<String> VALID_POST_CATS = Set.of(
            "HELP_COMPLETED", "SKILL_TAUGHT", "SKILL_LEARNED", "RESOURCE_SHARED", "COMMUNITY_STORY"
    );

    private final CommunityPostRepository postRepository;
    private final SavedListingRepository savedRepository;
    private final HelpRequestRepository helpRepository;
    private final SkillRepository skillRepository;
    private final SkillExchangeRequestRepository skillExchangeRepository;
    private final ResourceListingRepository resourceRepository;
    private final BorrowingRequestRepository borrowingRepository;
    private final UserRepository userRepository;
    private final CreditWalletRepository walletRepository;

    public CommunityFeedService(CommunityPostRepository postRepository,
                                SavedListingRepository savedRepository,
                                HelpRequestRepository helpRepository,
                                SkillRepository skillRepository,
                                SkillExchangeRequestRepository skillExchangeRepository,
                                ResourceListingRepository resourceRepository,
                                BorrowingRequestRepository borrowingRepository,
                                UserRepository userRepository,
                                CreditWalletRepository walletRepository) {
        this.postRepository = postRepository;
        this.savedRepository = savedRepository;
        this.helpRepository = helpRepository;
        this.skillRepository = skillRepository;
        this.skillExchangeRepository = skillExchangeRepository;
        this.resourceRepository = resourceRepository;
        this.borrowingRepository = borrowingRepository;
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPublicPosts() {
        return postRepository.findByVisibleTrueOrderByCreatedAtDesc().stream()
                .map(this::toPostMap)
                .toList();
    }

    @Transactional
    public Map<String, Object> createPost(User author, String category, String title, String content) {
        String cat = category != null ? category.trim().toUpperCase() : "COMMUNITY_STORY";
        if (!VALID_POST_CATS.contains(cat)) {
            throw new BadRequestException("Invalid community post category.");
        }
        if (title == null || title.trim().length() < 3) {
            throw new BadRequestException("Title must be at least 3 characters.");
        }
        if (content == null || content.trim().length() < 10) {
            throw new BadRequestException("Update content must be at least 10 characters.");
        }

        CommunityPost post = new CommunityPost();
        post.setAuthor(author);
        post.setCategory(cat);
        post.setTitle(title.trim());
        post.setContent(content.trim());
        post.setVisible(true);
        return toPostMap(postRepository.save(post));
    }

    @Transactional
    public void deletePost(Long postId, User actor) {
        CommunityPost post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Community post not found."));
        boolean isAdmin = "ADMIN".equals(actor.getRole().getName().name());
        if (!post.getAuthor().getId().equals(actor.getId()) && !isAdmin) {
            throw new UnauthorizedException("You can only delete your own community posts.");
        }
        post.setVisible(false);
        postRepository.save(post);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getVerifiedImpact() {
        Map<String, Object> impact = new LinkedHashMap<>();
        impact.put("helpCompleted", helpRepository.countByStatus("COMPLETED"));
        impact.put("skillsShared", skillExchangeRepository.countByStatus("COMPLETED"));
        impact.put("resourcesExchanged", borrowingRepository.countByStatus("RETURNED"));
        impact.put("totalMembers", userRepository.count());
        impact.put("activeMembers", userRepository.countByActiveTrue());
        Long earned = walletRepository.sumTotalEarnedCredits();
        Long spent = walletRepository.sumTotalSpentCredits();
        impact.put("creditsEarned", earned != null ? earned : 0L);
        impact.put("creditsSpent", spent != null ? spent : 0L);
        impact.put("communityStories", postRepository.findByVisibleTrueOrderByCreatedAtDesc().size());
        return impact;
    }

    @Transactional
    public Map<String, Object> toggleBookmark(User user, String listingType, Long listingId) {
        String type = listingType != null ? listingType.trim().toUpperCase() : "";
        if (!"HELP".equals(type) && !"SKILL".equals(type) && !"RESOURCE".equals(type)) {
            throw new BadRequestException("Listing type must be HELP, SKILL, or RESOURCE.");
        }
        Optional<SavedListing> existing = savedRepository.findByUserIdAndListingTypeAndListingId(user.getId(), type, listingId);
        if (existing.isPresent()) {
            savedRepository.delete(existing.get());
            return Map.of("saved", false, "listingType", type, "listingId", listingId);
        }
        SavedListing sl = new SavedListing();
        sl.setUser(user);
        sl.setListingType(type);
        sl.setListingId(listingId);
        savedRepository.save(sl);
        return Map.of("saved", true, "listingType", type, "listingId", listingId);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyBookmarks(Long userId) {
        List<SavedListing> saved = savedRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (SavedListing s : saved) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", s.getId());
            item.put("listingType", s.getListingType());
            item.put("listingId", s.getListingId());
            item.put("savedAt", s.getCreatedAt() != null ? s.getCreatedAt().toString() : "");
            if ("HELP".equals(s.getListingType())) {
                helpRepository.findById(s.getListingId()).ifPresent(h -> {
                    item.put("title", h.getTitle());
                    item.put("subtitle", h.getCategory() + " • " + h.getLocation());
                    item.put("url", "./help.html");
                });
            } else if ("SKILL".equals(s.getListingType())) {
                skillRepository.findById(s.getListingId()).ifPresent(sk -> {
                    item.put("title", sk.getTitle());
                    item.put("subtitle", sk.getCategory() + " • " + sk.getTeachingMode());
                    item.put("url", "./skills.html");
                });
            } else if ("RESOURCE".equals(s.getListingType())) {
                resourceRepository.findById(s.getListingId()).ifPresent(r -> {
                    item.put("title", r.getTitle());
                    item.put("subtitle", r.getCategory() + " • " + r.getLocation());
                    item.put("url", "./resources.html");
                });
            }
            out.add(item);
        }
        return out;
    }

    private Map<String, Object> toPostMap(CommunityPost p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId());
        map.put("authorId", p.getAuthor().getId());
        map.put("authorName", p.getAuthor().getFullName());
        map.put("authorAvatarUrl", p.getAuthor().getProfile() != null ? p.getAuthor().getProfile().getAvatarUrl() : null);
        map.put("category", p.getCategory());
        map.put("title", p.getTitle());
        map.put("content", p.getContent());
        map.put("createdAt", p.getCreatedAt() != null ? p.getCreatedAt().toString() : "");
        return map;
    }
}
