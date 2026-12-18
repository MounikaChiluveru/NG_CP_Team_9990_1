package com.kindlink;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kindlink.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KindLinkIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletService walletService;

    private String registerAndGetToken(String name, String email, String role) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "email", email,
                                "password", "Test@123",
                                "role", role,
                                "location", "Campus North"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.creditBalance").value(25))
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void fullWorkflow_HelpSkillResourceCreditsAdminAndReviews() throws Exception {
        // 1. Register two users & verify starter credits = 25
        String aliceToken = registerAndGetToken("Alice Test", "alice.test@kindlink.org", "USER");
        String bobToken = registerAndGetToken("Bob Volunteer", "bob.test@kindlink.org", "VOLUNTEER");
        String adminToken = loginAndGetToken("admin@kindlink.org", "Admin@123");

        // 2. Role permission check: normal user cannot access /api/admin/stats
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden());

        // 3. Help Exchange: Alice posts (-5 => 20 -> PENDING_REVIEW), Admin approves (-> OPEN without extra charge), Bob applies, Alice accepts, Bob marks done, Alice confirms (+10 to Bob => 35)
        MvcResult helpRes = mockMvc.perform(post("/api/help-requests")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Carry study boxes upstairs",
                                "description", "Need help moving three medium boxes to the 2nd floor.",
                                "category", "Home & Garden",
                                "location", "Campus North",
                                "priority", "MEDIUM"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andReturn();
        long helpId = objectMapper.readTree(helpRes.getResponse().getContentAsString()).get("id").asLong();

        // Pending request cannot accept volunteer applications or allow non-admin approval
        mockMvc.perform(post("/api/help-requests/" + helpId + "/apply")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Early apply"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/help-requests/" + helpId + "/approve")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/help-requests/" + helpId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.adminDecision").value("APPROVED"));

        MvcResult appRes = mockMvc.perform(post("/api/help-requests/" + helpId + "/apply")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Happy to help!"))))
                .andExpect(status().isOk())
                .andReturn();
        long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/help-requests/" + helpId + "/applications/" + appId + "/accept")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(post("/api/help-requests/" + helpId + "/mark-done")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/help-requests/" + helpId + "/confirm")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Duplicate confirm must fail
        mockMvc.perform(post("/api/help-requests/" + helpId + "/confirm")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isBadRequest());

        // Verify balances: Alice = 20, Bob = 35
        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20));
        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(35));

        // 4. Review allowed only after completion
        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "exchangeType", "HELP",
                                "exchangeId", helpId,
                                "rating", 5,
                                "comment", "Super punctual and helpful!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5));

        // 5. Skill Exchange: Bob offers skill, Alice books (-10 => 10), Bob accepts, Alice confirms (+15 to Bob => 50)
        MvcResult skillRes = mockMvc.perform(post("/api/skills")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Photoshop Basics",
                                "category", "Design & Creative",
                                "proficiencyLevel", "ADVANCED",
                                "description", "Learn photo retouching and poster layout from scratch."
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long skillId = objectMapper.readTree(skillRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult sxRes = mockMvc.perform(post("/api/skills/" + skillId + "/request")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scheduledDate", "Sunday 3 PM",
                                "message", "Would love to learn poster design"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long sxId = objectMapper.readTree(sxRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/skills/exchanges/" + sxId + "/accept")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("scheduledDate", "Sunday 3 PM"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        mockMvc.perform(post("/api/skills/exchanges/" + sxId + "/confirm")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 6. Resource Exchange: Bob lists item, Alice borrows (-5 => 5), Bob approves, Alice marks returned, Bob confirms return (+10 to Bob => 60)
        MvcResult resCreated = mockMvc.perform(post("/api/resources")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Scientific Calculator",
                                "category", "Educational Materials",
                                "itemCondition", "GOOD",
                                "location", "Campus North",
                                "description", "Casio FX-991EX in great working condition."
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long resourceId = objectMapper.readTree(resCreated.getResponse().getContentAsString()).get("id").asLong();

        MvcResult borrowRes = mockMvc.perform(post("/api/resources/" + resourceId + "/borrow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "expectedReturnDate", LocalDate.now().plusDays(3).toString(),
                                "message", "Need for midterms"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long borrowId = objectMapper.readTree(borrowRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/resources/borrowings/" + borrowId + "/approve")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BORROWED"));

        mockMvc.perform(post("/api/resources/borrowings/" + borrowId + "/mark-returned")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURN_PENDING"));

        mockMvc.perform(post("/api/resources/borrowings/" + borrowId + "/confirm-return")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"));

        // Verify final wallets & duplicate idempotency guard
        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(5));

        MvcResult bobWalletRes = mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(60))
                .andReturn();
        JsonNode bobWallet = objectMapper.readTree(bobWalletRes.getResponse().getContentAsString());
        long bobId = bobWallet.get("transactions").get(0).get("userId").asLong();

        // Direct duplicate earnCredits with same idempotencyKey must be ignored
        walletService.earnCredits(bobId, 10, "Duplicate test", "HELP_REQUEST", helpId, "HELP_REWARD_" + helpId);
        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + bobToken))
                .andExpect(jsonPath("$.balance").value(60));

        // 7. Admin stats & dashboard check
        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedExchanges").value(3));

        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditBalance").value(5));

        assertThat(bobWallet.get("totalEarned").asInt()).isEqualTo(60);
    }

    @Test
    void frontendPagesAndAssetsLoad() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        mockMvc.perform(get("/index.html")).andExpect(status().isOk());
        mockMvc.perform(get("/login.html")).andExpect(status().isOk());
        mockMvc.perform(get("/register.html")).andExpect(status().isOk());
        mockMvc.perform(get("/dashboard.html")).andExpect(status().isOk());
        mockMvc.perform(get("/help.html")).andExpect(status().isOk());
        mockMvc.perform(get("/skills.html")).andExpect(status().isOk());
        mockMvc.perform(get("/resources.html")).andExpect(status().isOk());
        mockMvc.perform(get("/wallet.html")).andExpect(status().isOk());
        mockMvc.perform(get("/profile.html")).andExpect(status().isOk());
        mockMvc.perform(get("/messages.html")).andExpect(status().isOk());
        mockMvc.perform(get("/admin.html")).andExpect(status().isOk());
        mockMvc.perform(get("/css/style.css")).andExpect(status().isOk());
        mockMvc.perform(get("/css/auth.css")).andExpect(status().isOk());
        mockMvc.perform(get("/css/dashboard.css")).andExpect(status().isOk());
        mockMvc.perform(get("/js/main.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/auth.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/messages.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/voice-search.js")).andExpect(status().isOk());
        mockMvc.perform(get("/assets/images/kindlink-logo.svg")).andExpect(status().isOk());
        mockMvc.perform(get("/assets/images/default-avatar.svg")).andExpect(status().isOk());
    }

    @Test
    void profilesAvatarsSkillVideosOnlineOfflineAndPrivateChatWork() throws Exception {
        String teacherToken = registerAndGetToken("Priya Mentor", "priya.video@kindlink.org", "USER");
        String learnerToken = registerAndGetToken("Sam Learner", "sam.chat@kindlink.org", "USER");

        // 1. Profile upgrade: username, languages, skillsCanTeach, availability, avatar upload & remove
        MvcResult profRes = mockMvc.perform(put("/api/users/profile")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "priya_mentor",
                                "languages", "English, Hindi",
                                "skillsCanTeach", "Java, Spring Boot",
                                "availability", "Weekends 10 AM - 2 PM",
                                "bio", "Software engineer mentoring beginners"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("priya_mentor"))
                .andExpect(jsonPath("$.languages").value("English, Hindi"))
                .andExpect(jsonPath("$.skillsCanTeach").value("Java, Spring Boot"))
                .andReturn();
        long teacherId = objectMapper.readTree(profRes.getResponse().getContentAsString()).get("userId").asLong();

        MockMultipartFile avatarFile = new MockMultipartFile("file", "avatar.png", "image/png", new byte[]{1, 2, 3, 4});
        mockMvc.perform(multipart("/api/users/profile/avatar")
                        .file(avatarFile)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarUrl").isNotEmpty());

        mockMvc.perform(delete("/api/users/profile/avatar")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarUrl").isEmpty());

        // 2. Skill Video Showcase & Online/Offline teaching mode
        String skillJson = objectMapper.writeValueAsString(Map.of(
                "title", "Spring Boot Video Crash Course",
                "category", "Programming & Tech",
                "proficiencyLevel", "ADVANCED",
                "description", "Watch my short demo and book an online mentoring session.",
                "teachingMode", "ONLINE",
                "teachingLanguage", "English",
                "sessionDuration", "45 mins",
                "videoTitle", "REST Controller Demo"
        ));
        MockMultipartFile dataPart = new MockMultipartFile("data", "", "application/json", skillJson.getBytes());
        MockMultipartFile videoPart = new MockMultipartFile("video", "demo.mp4", "video/mp4", new byte[]{0, 0, 0, 24, 102, 116, 121, 112});

        MvcResult createdSkill = mockMvc.perform(multipart("/api/skills")
                        .file(dataPart)
                        .file(videoPart)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teachingMode").value("ONLINE"))
                .andExpect(jsonPath("$.videoUrl").isNotEmpty())
                .andReturn();
        long videoSkillId = objectMapper.readTree(createdSkill.getResponse().getContentAsString()).get("id").asLong();

        // Filter by ONLINE finds it; filter by OFFLINE excludes it
        mockMvc.perform(get("/api/skills?teachingMode=ONLINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + videoSkillId + ")]").exists());
        mockMvc.perform(get("/api/skills?teachingMode=OFFLINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + videoSkillId + ")]").doesNotExist());

        // Learner cannot book OFFLINE on an ONLINE-only skill
        mockMvc.perform(post("/api/skills/" + videoSkillId + "/request")
                        .header("Authorization", "Bearer " + learnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "preferredMode", "OFFLINE",
                                "scheduledDate", "Monday 6 PM",
                                "message", "Can we meet?"
                        ))))
                .andExpect(status().isBadRequest());

        // Toggle video visibility off -> learner cannot see videoUrl, owner still can
        mockMvc.perform(patch("/api/skills/" + videoSkillId + "/video-visibility")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoVisible").value(false));
        mockMvc.perform(get("/api/skills/" + videoSkillId)
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoUrl").isEmpty());
        mockMvc.perform(get("/api/skills/" + videoSkillId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoUrl").isNotEmpty());

        // Remove video cleanly
        mockMvc.perform(delete("/api/skills/" + videoSkillId + "/video")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoUrl").isEmpty());

        // 3. Private Chat: send text + image, unread count, read clears unread, block prevents messaging
        mockMvc.perform(post("/api/chat/messages/" + teacherId)
                        .header("Authorization", "Bearer " + learnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "Hi Priya, excited for our online Java session!",
                                "contextType", "SKILL",
                                "contextId", videoSkillId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Hi Priya, excited for our online Java session!"));

        mockMvc.perform(get("/api/chat/unread-count")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        MvcResult learnerProf = mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer " + learnerToken))
                .andReturn();
        long learnerId = objectMapper.readTree(learnerProf.getResponse().getContentAsString()).get("userId").asLong();

        // Teacher opens conversation -> marks message read -> unread count becomes 0
        mockMvc.perform(get("/api/chat/messages/" + learnerId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Hi Priya, excited for our online Java session!"));
        mockMvc.perform(get("/api/chat/unread-count")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        // Block prevents learner from messaging teacher
        mockMvc.perform(post("/api/chat/block/" + learnerId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/chat/messages/" + teacherId)
                        .header("Authorization", "Bearer " + learnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Blocked check"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void newModules_CertificatesMultiPhotosComplaintsAssistantCallsCommunityBookmarks() throws Exception {
        String u1Token = registerAndGetToken("User One", "u1.new@kindlink.org", "USER");
        String u2Token = registerAndGetToken("User Two", "u2.new@kindlink.org", "VOLUNTEER");
        String outsiderToken = registerAndGetToken("Outsider", "u3.out@kindlink.org", "USER");
        String adminToken = loginAndGetToken("admin@kindlink.org", "Admin@123");

        // New frontend pages load cleanly
        mockMvc.perform(get("/complaints.html")).andExpect(status().isOk());
        mockMvc.perform(get("/community.html")).andExpect(status().isOk());
        mockMvc.perform(get("/js/complaints.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/community.js")).andExpect(status().isOk());

        // 1. Profile portfolio & certificate upload/remove
        mockMvc.perform(put("/api/users/profile")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "experience", "4 years Java mentoring",
                                "portfolioSummary", "Led 10+ coding workshops"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.experience").value("4 years Java mentoring"));

        MockMultipartFile certFile = new MockMultipartFile("file", "cert.png", "image/png", new byte[]{1, 2, 3, 4});
        mockMvc.perform(multipart("/api/users/profile/certificate")
                        .file(certFile)
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateUrl").isNotEmpty());
        mockMvc.perform(delete("/api/users/profile/certificate")
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateUrl").isEmpty());

        // 2. Resource multi-photo upload, RESERVED status, and photo delete
        String resJson = objectMapper.writeValueAsString(Map.of(
                "title", "Camping Tent",
                "category", "Sports Equipment",
                "itemCondition", "LIKE_NEW",
                "borrowingDurationDays", 5,
                "specialInstructions", "Air dry before returning",
                "location", "Lakeside"
        ));
        // Note: description is @NotBlank @Size(min=10)
        String validResJson = objectMapper.writeValueAsString(Map.of(
                "title", "Camping Tent",
                "category", "Sports Equipment",
                "itemCondition", "LIKE_NEW",
                "borrowingDurationDays", 5,
                "specialInstructions", "Air dry before returning",
                "location", "Lakeside",
                "description", "Two-person waterproof camping tent with poles and stakes."
        ));
        MockMultipartFile resData = new MockMultipartFile("data", "", "application/json", validResJson.getBytes());
        MockMultipartFile img1 = new MockMultipartFile("images", "p1.png", "image/png", new byte[]{1, 2, 3});
        MockMultipartFile img2 = new MockMultipartFile("images", "p2.jpg", "image/jpeg", new byte[]{4, 5, 6});

        MvcResult resCreated = mockMvc.perform(multipart("/api/resources")
                        .file(resData).file(img1).file(img2)
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images.length()").value(2))
                .andExpect(jsonPath("$.resourceStatus").value("AVAILABLE"))
                .andReturn();
        JsonNode resNode = objectMapper.readTree(resCreated.getResponse().getContentAsString());
        long resourceId = resNode.get("id").asLong();
        long firstImgId = resNode.get("images").get(0).get("id").asLong();

        mockMvc.perform(delete("/api/resources/" + resourceId + "/images/" + firstImgId)
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images.length()").value(1));

        // Borrow request sets RESERVED status
        MvcResult borrowRes = mockMvc.perform(post("/api/resources/" + resourceId + "/borrow")
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "expectedReturnDate", LocalDate.now().plusDays(2).toString(),
                                "message", "Weekend trip"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long borrowId = objectMapper.readTree(borrowRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/resources/" + resourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceStatus").value("RESERVED"));

        // 3. Audio Call signaling gated to accepted exchanges only
        mockMvc.perform(post("/api/calls/start")
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "exchangeType", "RESOURCE",
                                "exchangeId", borrowId
                        ))))
                .andExpect(status().isBadRequest()); // Not approved yet!

        mockMvc.perform(post("/api/resources/borrowings/" + borrowId + "/approve")
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preLendCondition").value("LIKE_NEW"))
                .andExpect(jsonPath("$.ownerHandoverConfirmed").value(true));

        // Borrower confirms physical handover with condition note
        mockMvc.perform(post("/api/resources/borrowings/" + borrowId + "/confirm-handover")
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("conditionNote", "Clean and complete with all stakes."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.borrowerHandoverConfirmed").value(true));

        // Prohibited motor vehicle / high-value item blocked by Trust & Safety filter
        String blockedVehicleJson = objectMapper.writeValueAsString(Map.of(
                "title", "Sedan Car for Weekend Travel",
                "category", "Household Tools",
                "itemCondition", "GOOD",
                "borrowingDurationDays", 3,
                "location", "Downtown",
                "description", "Personal family car available for weekend road trips."
        ));
        mockMvc.perform(post("/api/resources")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(blockedVehicleJson))
                .andExpect(status().isBadRequest());

        MvcResult callRes = mockMvc.perform(post("/api/calls/start")
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "exchangeType", "RESOURCE",
                                "exchangeId", borrowId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RINGING"))
                .andReturn();
        long callId = objectMapper.readTree(callRes.getResponse().getContentAsString()).get("id").asLong();

        // Outsider cannot read or answer the call
        mockMvc.perform(get("/api/calls/" + callId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/calls/" + callId + "/offer")
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("sdp", "{\"type\":\"offer\",\"sdp\":\"v=0\"}"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/calls/" + callId + "/answer")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("sdp", "{\"type\":\"answer\",\"sdp\":\"v=0\"}"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(post("/api/calls/" + callId + "/end")
                        .header("Authorization", "Bearer " + u2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENDED"));

        // 4. Complaints: outsider blocked, participant submits & admin resolves
        mockMvc.perform(post("/api/complaints")
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "exchangeType", "RESOURCE",
                                "exchangeId", borrowId,
                                "category", "DAMAGED_RESOURCE",
                                "description", "Outsider attempting to complain on another exchange."
                        ))))
                .andExpect(status().isForbidden());

        MvcResult cmpRes = mockMvc.perform(post("/api/complaints")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "exchangeType", "RESOURCE",
                                "exchangeId", borrowId,
                                "category", "MISCOMMUNICATION",
                                "description", "Pickup timing changed last minute without notice."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        long cmpId = objectMapper.readTree(cmpRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/admin/complaints/" + cmpId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "RESOLVED",
                                "adminNote", "Mediated pickup schedule.",
                                "suspendAgainstUser", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.statusHistory").value(org.hamcrest.Matchers.containsString("RESOLVED")));

        mockMvc.perform(get("/api/admin/safety-alerts").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        mockMvc.perform(get("/api/admin/safety-alerts").header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/listings").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resources").isArray());
        mockMvc.perform(get("/api/admin/exchanges").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.borrowingExchanges").isArray());

        // 5. Hybrid AI Assistant (Visitor & Authenticated)
        mockMvc.perform(get("/api/assistant/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("FAQ_FALLBACK"));

        mockMvc.perform(post("/api/assistant/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("question", "Help me draft a help request for laptop wifi repair"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.draftedTitle").isNotEmpty())
                .andExpect(jsonPath("$.requiresConfirmation").value(true));

        // 6. Community Feed, Impact & Bookmarks
        mockMvc.perform(post("/api/community/posts")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "category", "COMMUNITY_STORY",
                                "title", "Friendly neighborhood resource sharing!",
                                "content", "Lent my camping tent smoothly through KindLink."
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/community/impact"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.communityStories").value(1));

        mockMvc.perform(post("/api/community/bookmarks/toggle")
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "listingType", "RESOURCE",
                                "listingId", resourceId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));

        mockMvc.perform(get("/api/community/bookmarks")
                        .header("Authorization", "Bearer " + u2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Camping Tent"));
    }

    @Test
    void helpRequestModeration_ValidationUrgentSortingAndRejectRefund() throws Exception {
        String requesterToken = registerAndGetToken("Moderation User", "moduser.test@kindlink.org", "USER");
        String otherToken = registerAndGetToken("Other Viewer", "other.viewer@kindlink.org", "USER");
        String adminToken = loginAndGetToken("admin@kindlink.org", "Admin@123");

        // 1. Reject clearly irrelevant request ("I want a girlfriend")
        mockMvc.perform(post("/api/help-requests")
                        .header("Authorization", "Bearer " + requesterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "I want a girlfriend",
                                "description", "Looking for a girlfriend around campus for dating.",
                                "category", "Elder & Pet Care",
                                "location", "Campus North",
                                "priority", "MEDIUM"
                        ))))
                .andExpect(status().isBadRequest());

        // 2. Reject invalid / non-existent category
        mockMvc.perform(post("/api/help-requests")
                        .header("Authorization", "Bearer " + requesterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Carry study boxes",
                                "description", "Need help moving study materials upstairs safely.",
                                "category", "Invalid Fake Category",
                                "location", "Campus North",
                                "priority", "MEDIUM"
                        ))))
                .andExpect(status().isBadRequest());

        // 3. Submit LOW/MEDIUM request then URGENT request (both valid => PENDING_REVIEW)
        MvcResult normalRes = mockMvc.perform(post("/api/help-requests")
                        .header("Authorization", "Bearer " + requesterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Assemble bookshelf in dorm",
                                "description", "Need a quick hand holding shelf panels steady for 20 minutes.",
                                "category", "Home & Garden",
                                "location", "North Hall",
                                "priority", "LOW"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andReturn();
        long normalId = objectMapper.readTree(normalRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult urgentRes = mockMvc.perform(post("/api/help-requests")
                        .header("Authorization", "Bearer " + requesterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Urgent pharmacy pickup needed",
                                "description", "Need prescription medicine picked up from campus pharmacy before 6 PM.",
                                "category", "Grocery & Errands",
                                "location", "North Hall",
                                "priority", "URGENT"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andReturn();
        long urgentId = objectMapper.readTree(urgentRes.getResponse().getContentAsString()).get("id").asLong();

        // Wallet deducted once per request (25 - 5 - 5 = 15)
        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(15));

        // 4. Pending requests do NOT appear in public list or single-get for other users
        mockMvc.perform(get("/api/help-requests?keyword=pharmacy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/help-requests/" + urgentId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        // Requester can track in /mine
        mockMvc.perform(get("/api/help-requests/mine")
                        .header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 5. Admin Pending Queue sorts URGENT first + Admin notifications received without duplicates
        mockMvc.perform(get("/api/admin/help-requests/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(urgentId))
                .andExpect(jsonPath("$.items[0].priority").value("URGENT"));

        // Verify admin notification exists once per pending request (no duplicates)
        MvcResult adminNotifRes = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminNotifs = objectMapper.readTree(adminNotifRes.getResponse().getContentAsString());
        long urgentNotifCount = 0;
        for (JsonNode n : adminNotifs) {
            if ("HELP_PENDING_REVIEW".equals(n.get("notificationType").asText()) && n.get("referenceId").asLong() == urgentId) {
                urgentNotifCount++;
            }
        }
        assertThat(urgentNotifCount).isEqualTo(1L);

        // 6. Rejection requires reason; rejecting refunds credits & keeps request private
        mockMvc.perform(post("/api/admin/help-requests/" + normalId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", ""))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/help-requests/" + normalId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Unclear meeting time and scope; please clarify."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Unclear meeting time and scope; please clarify."));

        // Refunded +5 => balance 20; rejected request still hidden publicly
        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20));

        mockMvc.perform(get("/api/help-requests?keyword=bookshelf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        // 7. Approve urgent request -> becomes OPEN without charging credits again (balance stays 20)
        mockMvc.perform(post("/api/admin/help-requests/" + urgentId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        mockMvc.perform(get("/api/help-requests?keyword=pharmacy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(urgentId));

        mockMvc.perform(get("/api/wallet").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20));
    }
}
