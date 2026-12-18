package com.kindlink.service;

import com.kindlink.dto.AuthDtos.UserSummaryDto;
import com.kindlink.dto.CommunityDtos.*;
import com.kindlink.dto.WalletDtos.CreditTransactionResponse;
import com.kindlink.entity.Category;
import com.kindlink.entity.User;
import com.kindlink.exception.BadRequestException;
import com.kindlink.exception.ResourceNotFoundException;
import com.kindlink.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminAndDashboardService {

    private final UserRepository userRepository;
    private final HelpRequestRepository helpRequestRepository;
    private final SkillRepository skillRepository;
    private final SkillExchangeRequestRepository skillExchangeRepository;
    private final ResourceListingRepository resourceRepository;
    private final BorrowingRequestRepository borrowingRepository;
    private final CreditWalletRepository walletRepository;
    private final CreditTransactionRepository transactionRepository;
    private final ReportRepository reportRepository;
    private final ComplaintRepository complaintRepository;
    private final CategoryRepository categoryRepository;

    private final AuthService authService;
    private final ProfileService profileService;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final HelpExchangeService helpService;
    private final SkillExchangeService skillService;
    private final ResourceExchangeService resourceService;

    public AdminAndDashboardService(UserRepository userRepository,
                                    HelpRequestRepository helpRequestRepository,
                                    SkillRepository skillRepository,
                                    SkillExchangeRequestRepository skillExchangeRepository,
                                    ResourceListingRepository resourceRepository,
                                    BorrowingRequestRepository borrowingRepository,
                                    CreditWalletRepository walletRepository,
                                    CreditTransactionRepository transactionRepository,
                                    ReportRepository reportRepository,
                                    ComplaintRepository complaintRepository,
                                    CategoryRepository categoryRepository,
                                    AuthService authService,
                                    ProfileService profileService,
                                    WalletService walletService,
                                    NotificationService notificationService,
                                    HelpExchangeService helpService,
                                    SkillExchangeService skillService,
                                    ResourceExchangeService resourceService) {
        this.userRepository = userRepository;
        this.helpRequestRepository = helpRequestRepository;
        this.skillRepository = skillRepository;
        this.skillExchangeRepository = skillExchangeRepository;
        this.resourceRepository = resourceRepository;
        this.borrowingRepository = borrowingRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.reportRepository = reportRepository;
        this.complaintRepository = complaintRepository;
        this.categoryRepository = categoryRepository;
        this.authService = authService;
        this.profileService = profileService;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.helpService = helpService;
        this.skillService = skillService;
        this.resourceService = resourceService;
    }

    @Transactional
    public DashboardResponse getUserDashboard(User user) {
        resourceService.sendDueReturnReminders(user.getId());
        DashboardResponse dash = new DashboardResponse();
        dash.setProfile(profileService.getProfile(user.getId(), true));

        var wallet = walletService.getWalletSummary(user.getId());
        dash.setCreditBalance(wallet.getBalance());
        dash.setTotalEarned(wallet.getTotalEarned());
        dash.setTotalSpent(wallet.getTotalSpent());
        dash.setRecentTransactions(wallet.getTransactions().stream().limit(6).toList());

        dash.setUnreadNotifications(notificationService.getUnreadCount(user.getId()));
        dash.setRecentNotifications(notificationService.getUserNotifications(user.getId()).stream().limit(6).toList());

        dash.setMyHelpRequests(helpService.getMyRequests(user.getId()));
        dash.setVolunteerAssignments(helpService.getAssignedToMe(user.getId()));
        dash.setMyApplications(helpService.getMyApplications(user.getId()));

        List<com.kindlink.dto.SkillDtos.SkillExchangeResponse> skills = new ArrayList<>();
        skills.addAll(skillService.getMyLearningRequests(user.getId()));
        skills.addAll(skillService.getIncomingRequests(user.getId()));
        dash.setSkillExchanges(skills);

        List<com.kindlink.dto.ResourceDtos.BorrowRequestResponse> borrows = new ArrayList<>();
        borrows.addAll(resourceService.getMyBorrowings(user.getId()));
        borrows.addAll(resourceService.getIncomingBorrowRequests(user.getId()));
        dash.setBorrowingActivities(borrows);

        dash.setRecommendedHelp(helpService.search(null, null, "OPEN", null).stream()
                .filter(h -> !h.getRequesterId().equals(user.getId()))
                .limit(4).toList());
        dash.setRecommendedSkills(skillService.searchSkills(null, null).stream()
                .filter(s -> !s.getTeacherId().equals(user.getId()))
                .limit(4).toList());
        dash.setRecommendedResources(resourceService.searchResources(null, null, true).stream()
                .filter(r -> !r.getOwnerId().equals(user.getId()))
                .limit(4).toList());

        return dash;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getAdminStats() {
        AdminStatsResponse stats = new AdminStatsResponse();
        stats.setTotalUsers(userRepository.count());
        stats.setActiveUsers(userRepository.countByActiveTrue());
        stats.setTotalHelpRequests(helpRequestRepository.count());
        stats.setPendingHelpRequests(
                helpRequestRepository.countByStatus("OPEN") + helpRequestRepository.countByStatus("PENDING")
        );
        long completedHelp = helpRequestRepository.countByStatus("COMPLETED");
        long completedSkills = skillExchangeRepository.countByStatus("COMPLETED");
        long returnedBorrows = borrowingRepository.countByStatus("RETURNED");
        stats.setCompletedExchanges(completedHelp + completedSkills + returnedBorrows);
        stats.setTotalSkillSessions(skillExchangeRepository.count());
        stats.setTotalResourceListings(resourceRepository.countByActiveTrue());
        stats.setOpenReports(reportRepository.countByStatus("OPEN"));
        Long sumCredits = walletRepository.sumTotalEarnedCredits();
        stats.setTotalCreditsDistributed(sumCredits != null ? sumCredits : 0L);
        return stats;
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(authService::toUserSummary)
                .toList();
    }

    @Transactional
    public UserSummaryDto toggleUserActive(Long userId, User admin) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (target.getId().equals(admin.getId())) {
            throw new BadRequestException("You cannot suspend your own admin account.");
        }
        target.setActive(!target.isActive());
        target = userRepository.save(target);
        return authService.toUserSummary(target);
    }

    @Transactional(readOnly = true)
    public List<CreditTransactionResponse> getRecentPlatformTransactions() {
        return transactionRepository.findTop50ByOrderByCreatedAtDesc()
                .stream()
                .map(walletService::toTransactionDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> getCategories(String moduleType) {
        List<Category> cats = (moduleType != null && !moduleType.isBlank())
                ? categoryRepository.findByModuleTypeAndActiveTrueOrderByNameAsc(moduleType.toUpperCase())
                : categoryRepository.findAllByOrderByModuleTypeAscNameAsc();
        return cats.stream().map(this::toCategoryDto).toList();
    }

    @Transactional
    public CategoryDto createCategory(CategoryDto dto) {
        String mod = dto.getModuleType().trim().toUpperCase();
        if (!"HELP".equals(mod) && !"SKILL".equals(mod) && !"RESOURCE".equals(mod)) {
            throw new BadRequestException("Module type must be HELP, SKILL, or RESOURCE.");
        }
        if (categoryRepository.findByNameIgnoreCaseAndModuleTypeIgnoreCase(dto.getName().trim(), mod).isPresent()) {
            throw new BadRequestException("Category already exists for this module.");
        }
        Category c = new Category(dto.getName().trim(), mod, dto.getDescription());
        return toCategoryDto(categoryRepository.save(c));
    }

    @Transactional
    public CategoryDto toggleCategory(Long id) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        c.setActive(!c.isActive());
        return toCategoryDto(categoryRepository.save(c));
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getAllListingsForAdmin() {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("helpRequests", helpRequestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(h -> helpService.toDto(h, false)).toList());
        map.put("skills", skillRepository.findAll().stream()
                .map(s -> skillService.toSkillDto(s, null)).toList());
        map.put("resources", resourceRepository.findAll().stream()
                .map(resourceService::toResourceDto).toList());
        return map;
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getAllExchangesForAdmin() {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("helpExchanges", helpRequestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(h -> helpService.toDto(h, false)).toList());
        map.put("skillExchanges", skillExchangeRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(skillService::toExchangeDto).toList());
        map.put("borrowingExchanges", borrowingRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(resourceService::toBorrowDto).toList());
        return map;
    }

    @Transactional(readOnly = true)
    public List<java.util.Map<String, Object>> getSafetyAlerts() {
        List<java.util.Map<String, Object>> alerts = new ArrayList<>();
        java.util.Map<Long, Integer> issueCountByUser = new java.util.HashMap<>();
        java.util.Map<Long, String> userNames = new java.util.HashMap<>();

        for (com.kindlink.entity.Complaint c : complaintRepository.findAllByOrderByCreatedAtDesc()) {
            if (("PENDING".equals(c.getStatus()) || "UNDER_REVIEW".equals(c.getStatus())) && c.getAgainstUser() != null) {
                Long uid = c.getAgainstUser().getId();
                issueCountByUser.put(uid, issueCountByUser.getOrDefault(uid, 0) + 1);
                userNames.put(uid, c.getAgainstUser().getFullName() + " (" + c.getAgainstUser().getEmail() + ")");
            }
        }
        for (com.kindlink.entity.Report r : reportRepository.findAllByOrderByCreatedAtDesc()) {
            if ("OPEN".equals(r.getStatus()) && r.getReportedUser() != null) {
                Long uid = r.getReportedUser().getId();
                issueCountByUser.put(uid, issueCountByUser.getOrDefault(uid, 0) + 1);
                userNames.put(uid, r.getReportedUser().getFullName() + " (" + r.getReportedUser().getEmail() + ")");
            }
        }
        for (var entry : issueCountByUser.entrySet()) {
            if (entry.getValue() >= 2) {
                java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
                item.put("alertType", "MULTIPLE_OPEN_DISPUTES");
                item.put("severity", "HIGH");
                item.put("summary", userNames.get(entry.getKey()) + " has " + entry.getValue() + " open complaints/reports awaiting review.");
                item.put("autoPenaltyApplied", false);
                alerts.add(item);
            }
        }

        java.time.LocalDate today = java.time.LocalDate.now();
        for (com.kindlink.entity.BorrowingRequest b : borrowingRepository.findAllByOrderByCreatedAtDesc()) {
            boolean activeLoan = "BORROWED".equals(b.getStatus()) || "RETURN_PENDING".equals(b.getStatus());
            if (activeLoan && b.getExpectedReturnDate() != null && b.getExpectedReturnDate().isBefore(today)) {
                java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
                item.put("alertType", "OVERDUE_RESOURCE_LOAN");
                item.put("severity", "MEDIUM");
                item.put("summary", "Borrow #" + b.getId() + " (\"" + b.getResource().getTitle() + "\") by "
                        + b.getBorrower().getFullName() + " was due " + b.getExpectedReturnDate() + ".");
                item.put("autoPenaltyApplied", false);
                alerts.add(item);
            }
        }
        return alerts;
    }

    @Transactional
    public void toggleSkillActive(Long skillId) {
        com.kindlink.entity.Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found."));
        skill.setActive(!skill.isActive());
        skillRepository.save(skill);
    }

    @Transactional
    public void toggleResourceActive(Long resourceId) {
        com.kindlink.entity.ResourceListing res = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found."));
        res.setActive(!res.isActive());
        resourceRepository.save(res);
    }

    private CategoryDto toCategoryDto(Category c) {
        CategoryDto dto = new CategoryDto();
        dto.setId(c.getId());
        dto.setName(c.getName());
        dto.setModuleType(c.getModuleType());
        dto.setDescription(c.getDescription());
        dto.setActive(c.isActive());
        return dto;
    }
}
