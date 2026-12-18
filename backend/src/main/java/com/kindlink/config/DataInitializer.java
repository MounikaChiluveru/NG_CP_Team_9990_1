package com.kindlink.config;

import com.kindlink.entity.*;
import com.kindlink.repository.*;
import com.kindlink.service.WalletService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedKindLinkData(
            RoleRepository roleRepository,
            UserRepository userRepository,
            UserProfileRepository profileRepository,
            CategoryRepository categoryRepository,
            CreditRuleRepository ruleRepository,
            HelpRequestRepository helpRequestRepository,
            SkillRepository skillRepository,
            ResourceListingRepository resourceRepository,
            WalletService walletService,
            PasswordEncoder passwordEncoder) {
        return args -> seed(
                roleRepository, userRepository, profileRepository,
                categoryRepository, ruleRepository, helpRequestRepository,
                skillRepository, resourceRepository, walletService, passwordEncoder
        );
    }

    @Transactional
    void seed(RoleRepository roleRepository,
              UserRepository userRepository,
              UserProfileRepository profileRepository,
              CategoryRepository categoryRepository,
              CreditRuleRepository ruleRepository,
              HelpRequestRepository helpRequestRepository,
              SkillRepository skillRepository,
              ResourceListingRepository resourceRepository,
              WalletService walletService,
              PasswordEncoder passwordEncoder) {

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.USER)));
        Role volunteerRole = roleRepository.findByName(RoleName.VOLUNTEER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.VOLUNTEER)));
        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ADMIN)));

        // Seed Credit Rules if missing
        seedRule(ruleRepository, WalletService.RULE_STARTER_BALANCE, "New Member Starter Bonus", 25, "Starter KindCredits awarded upon registration");
        seedRule(ruleRepository, WalletService.RULE_HELP_REQUEST_COST, "Post a Help Request", 5, "Credits spent when posting a community help request");
        seedRule(ruleRepository, WalletService.RULE_HELP_COMPLETE_REWARD, "Complete a Help Request", 10, "Credits earned by volunteer after requester confirms completion");
        seedRule(ruleRepository, WalletService.RULE_SKILL_BOOK_COST, "Book a Skill Session", 10, "Credits spent by learner when requesting a skill session");
        seedRule(ruleRepository, WalletService.RULE_SKILL_COMPLETE_REWARD, "Teach a Skill Session", 15, "Credits earned by teacher after session completion");
        seedRule(ruleRepository, WalletService.RULE_RESOURCE_BORROW_COST, "Borrow a Resource", 5, "Credits spent when submitting a borrowing request");
        seedRule(ruleRepository, WalletService.RULE_RESOURCE_LEND_REWARD, "Lend a Resource", 10, "Credits earned by owner after safe return confirmation");

        // Safe non-destructive backfill for existing Skill rows upgraded with online/offline fields
        List<Skill> existingSkills = skillRepository.findAll();
        boolean skillsUpdated = false;
        for (Skill s : existingSkills) {
            if (s.getTeachingMode() == null || s.getTeachingMode().isBlank()) {
                s.setTeachingMode("BOTH");
                skillsUpdated = true;
            }
            if (s.getTeachingLanguage() == null || s.getTeachingLanguage().isBlank()) {
                s.setTeachingLanguage("English");
                skillsUpdated = true;
            }
            if (s.getSessionDuration() == null || s.getSessionDuration().isBlank()) {
                s.setSessionDuration("60 mins");
                skillsUpdated = true;
            }
        }
        if (skillsUpdated) {
            skillRepository.saveAll(existingSkills);
        }

        // Safe non-destructive backfill for existing ResourceListing rows
        List<ResourceListing> existingResources = resourceRepository.findAll();
        boolean resUpdated = false;
        for (ResourceListing r : existingResources) {
            if (r.getResourceStatus() == null || r.getResourceStatus().isBlank()) {
                r.setResourceStatus(r.isAvailable() ? "AVAILABLE" : "BORROWED");
                resUpdated = true;
            }
            if (r.getBorrowingDurationDays() == null) {
                r.setBorrowingDurationDays(7);
                resUpdated = true;
            }
        }
        if (resUpdated) {
            resourceRepository.saveAll(existingResources);
        }

        // Ensure default Help, Skill, and Resource categories exist additively without touching existing ones
        seedCategoryIfMissing(categoryRepository, "Grocery & Errands", "HELP", "Shopping, pharmacy pickup, and local errands");
        seedCategoryIfMissing(categoryRepository, "Home & Garden", "HELP", "Minor repairs, gardening, moving assistance");
        seedCategoryIfMissing(categoryRepository, "Tech Support", "HELP", "Device setup, Wi-Fi troubleshooting, software help");
        seedCategoryIfMissing(categoryRepository, "Tutoring & Study", "HELP", "Homework support and exam preparation");
        seedCategoryIfMissing(categoryRepository, "Elder & Pet Care", "HELP", "Companionship, dog walking, check-ins");

        seedCategoryIfMissing(categoryRepository, "Programming & Tech", "SKILL", "Java, Python, Web Dev, Data Science");
        seedCategoryIfMissing(categoryRepository, "Design & Creative", "SKILL", "Graphic design, UI/UX, photography, video editing");
        seedCategoryIfMissing(categoryRepository, "Languages", "SKILL", "English, Spanish, French, communication coaching");
        seedCategoryIfMissing(categoryRepository, "Music & Arts", "SKILL", "Guitar, piano, sketching, crafts");
        seedCategoryIfMissing(categoryRepository, "Career & Finance", "SKILL", "Resume review, interview prep, budgeting");

        seedCategoryIfMissing(categoryRepository, "Books", "RESOURCE", "Textbooks, novels, study guides");
        seedCategoryIfMissing(categoryRepository, "Electronics", "RESOURCE", "Projectors, multimeters, cameras, accessories");
        seedCategoryIfMissing(categoryRepository, "Educational Materials", "RESOURCE", "Calculators, lab kits, drawing boards");
        seedCategoryIfMissing(categoryRepository, "Sports Equipment", "RESOURCE", "Badminton rackets, yoga mats, camping gear");
        seedCategoryIfMissing(categoryRepository, "Household Tools", "RESOURCE", "Power drills, ladders, toolkits, gardening tools");
        seedCategoryIfMissing(categoryRepository, "Other Resources", "RESOURCE", "Miscellaneous community-shared items");
        seedCategoryIfMissing(categoryRepository, "Accessories", "RESOURCE", "Chargers, adapters, bags, and small accessories");
        seedCategoryIfMissing(categoryRepository, "Household Items", "RESOURCE", "Kitchen appliances, small furniture, storage items");
        seedCategoryIfMissing(categoryRepository, "Gardening Tools", "RESOURCE", "Pruners, watering cans, spades, and garden gear");

        // Seed Demo Users & Sample Listings only when no users exist
        if (userRepository.count() == 0) {
            User admin = createSeedUser(
                    userRepository, profileRepository, walletService, passwordEncoder,
                    "Aarav Mehta (Admin)", "admin@kindlink.org", "Admin@123", adminRole,
                    "Central Campus", "Platform administrator ensuring safe and fair community exchanges.", "Community Moderation"
            );

            User aanya = createSeedUser(
                    userRepository, profileRepository, walletService, passwordEncoder,
                    "Aanya Sharma", "aanya@kindlink.org", "User@123", userRole,
                    "Greenwood District", "Computer science senior happy to teach Java and borrow design books.", "UI/UX Design, Guitar"
            );

            User rohan = createSeedUser(
                    userRepository, profileRepository, walletService, passwordEncoder,
                    "Rohan Verma", "rohan@kindlink.org", "User@123", volunteerRole,
                    "Maple Avenue", "Active neighborhood volunteer and graphic designer.", "Java Programming, Photography"
            );

            User priya = createSeedUser(
                    userRepository, profileRepository, walletService, passwordEncoder,
                    "Priya Nair", "priya@kindlink.org", "User@123", userRole,
                    "Lakeside Block", "DIY enthusiast sharing household tools and gardening help.", "Spanish Conversation"
            );

            // Sample Help Requests
            HelpRequest h1 = new HelpRequest();
            h1.setRequester(aanya);
            h1.setTitle("Help assembling a study desk");
            h1.setDescription("Need an extra pair of hands for 45 minutes this weekend to assemble a flat-pack wooden study desk. Tools are available.");
            h1.setCategory("Home & Garden");
            h1.setLocation("Greenwood District");
            h1.setPriority("MEDIUM");
            h1.setStatus("OPEN");
            h1.setCreditCost(5);
            h1.setCreditReward(10);

            HelpRequest h2 = new HelpRequest();
            h2.setRequester(priya);
            h2.setTitle("Laptop Wi-Fi driver troubleshooting");
            h2.setDescription("My Windows laptop keeps disconnecting from home Wi-Fi after a recent update. Looking for someone tech-savvy to help diagnose.");
            h2.setCategory("Tech Support");
            h2.setLocation("Lakeside Block");
            h2.setPriority("HIGH");
            h2.setStatus("OPEN");
            h2.setCreditCost(5);
            h2.setCreditReward(10);

            HelpRequest h3 = new HelpRequest();
            h3.setRequester(admin);
            h3.setTitle("Grocery pickup for senior neighbor");
            h3.setDescription("Looking for a volunteer to pick up a small bag of fresh produce from FreshMart and deliver it two blocks away.");
            h3.setCategory("Grocery & Errands");
            h3.setLocation("Central Campus");
            h3.setPriority("URGENT");
            h3.setStatus("OPEN");
            h3.setCreditCost(5);
            h3.setCreditReward(10);

            helpRequestRepository.saveAll(List.of(h1, h2, h3));

            // Sample Skills
            Skill s1 = new Skill();
            s1.setTeacher(aanya);
            s1.setTitle("Core Java & Spring Boot Fundamentals");
            s1.setCategory("Programming & Tech");
            s1.setProficiencyLevel("ADVANCED");
            s1.setDescription("Hands-on 1-on-1 session covering OOP in Java, REST APIs with Spring Boot, and JPA database integration.");
            s1.setSkillsWantedInReturn("Figma UI Design or Acoustic Guitar");
            s1.setAvailability("Weekends 10 AM - 4 PM");

            Skill s2 = new Skill();
            s2.setTeacher(rohan);
            s2.setTitle("Graphic Design & Brand Posters in Figma");
            s2.setCategory("Design & Creative");
            s2.setProficiencyLevel("EXPERT");
            s2.setDescription("Learn layout hierarchy, typography, and color harmony to design clean posters and modern web mockups.");
            s2.setSkillsWantedInReturn("Java Backend Basics");
            s2.setAvailability("Tue & Thu Evenings");

            Skill s3 = new Skill();
            s3.setTeacher(priya);
            s3.setTitle("Urban Balcony Gardening & Composting");
            s3.setCategory("Music & Arts");
            s3.setProficiencyLevel("INTERMEDIATE");
            s3.setDescription("Practical beginner workshop on growing herbs, soil mixes, and zero-waste kitchen composting.");
            s3.setSkillsWantedInReturn("Conversational Spanish");
            s3.setAvailability("Saturday Mornings");

            skillRepository.saveAll(List.of(s1, s2, s3));

            // Sample Resource Listings
            ResourceListing r1 = new ResourceListing();
            r1.setOwner(priya);
            r1.setTitle("Bosch Cordless Power Drill & Bit Set");
            r1.setDescription("18V cordless drill with full set of wood and masonry drill bits plus charger. Great for quick home projects.");
            r1.setCategory("Household Tools");
            r1.setItemCondition("LIKE_NEW");
            r1.setLocation("Lakeside Block");
            r1.setAvailable(true);

            ResourceListing r2 = new ResourceListing();
            r2.setOwner(aanya);
            r2.setTitle("Clean Code & Effective Java Book Bundle");
            r2.setDescription("Two essential software engineering reference books in crisp condition, available for 2-week student loans.");
            r2.setCategory("Books");
            r2.setItemCondition("GOOD");
            r2.setLocation("Greenwood District");
            r2.setAvailable(true);

            ResourceListing r3 = new ResourceListing();
            r3.setOwner(rohan);
            r3.setTitle("Portable LED Mini Projector");
            r3.setDescription("Compact 1080p HDMI/USB projector suitable for study group presentations or backyard movie night.");
            r3.setCategory("Electronics");
            r3.setItemCondition("LIKE_NEW");
            r3.setLocation("Maple Avenue");
            r3.setAvailable(true);

            resourceRepository.saveAll(List.of(r1, r2, r3));
        }
    }

    private void seedCategoryIfMissing(CategoryRepository repo, String name, String moduleType, String desc) {
        if (repo.findByNameIgnoreCaseAndModuleTypeIgnoreCase(name, moduleType).isEmpty()) {
            repo.save(new Category(name, moduleType, desc));
        }
    }

    private void seedRule(CreditRuleRepository repo, String key, String label, int amount, String desc) {
        if (repo.findByRuleKey(key).isEmpty()) {
            repo.save(new CreditRule(key, label, amount, desc));
        }
    }

    private User createSeedUser(UserRepository userRepo,
                                UserProfileRepository profileRepo,
                                WalletService walletService,
                                PasswordEncoder encoder,
                                String fullName,
                                String email,
                                String rawPassword,
                                Role role,
                                String location,
                                String bio,
                                String skillsWanted) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(rawPassword));
        u.setRole(role);
        u.setActive(true);
        u = userRepo.save(u);

        UserProfile p = new UserProfile();
        p.setUser(u);
        p.setLocation(location);
        p.setBio(bio);
        p.setSkillsWanted(skillsWanted);
        p.setVolunteerEnabled(true);
        p = profileRepo.save(p);
        u.setProfile(p);

        u.setWallet(walletService.initializeWallet(u));
        return u;
    }
}
