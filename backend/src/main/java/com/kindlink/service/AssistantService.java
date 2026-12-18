package com.kindlink.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kindlink.dto.AssistantDtos.AssistantResponse;
import com.kindlink.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class AssistantService {

    private static final List<String> DEFAULT_PROMPTS = List.of(
            "How do KindCredits work?",
            "How do I upload a skill demo video?",
            "Help me draft a help request for laptop Wi-Fi repair",
            "How do Online & Offline skill sessions work?",
            "How do I report an issue or file a complaint?"
    );

    @Value("${kindlink.ai.api-key:}")
    private String aiApiKey;

    @Value("${kindlink.ai.endpoint:https://api.openai.com/v1/chat/completions}")
    private String aiEndpoint;

    @Value("${kindlink.ai.model:gpt-4o-mini}")
    private String aiModel;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public AssistantService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean isAiConfigured() {
        return aiApiKey != null && !aiApiKey.isBlank();
    }

    public AssistantResponse ask(String question, User authenticatedUser) {
        String q = question.trim();
        if (isAiConfigured()) {
            try {
                String aiReply = callExternalAi(q, authenticatedUser);
                if (aiReply != null && !aiReply.isBlank()) {
                    AssistantResponse res = buildFallbackResponse(q, authenticatedUser);
                    res.setMode("AI");
                    res.setReply(aiReply);
                    return res;
                }
            } catch (Exception ignored) {
                // Fall back honestly to FAQ mode when external AI call fails
            }
        }
        return buildFallbackResponse(q, authenticatedUser);
    }

    private String callExternalAi(String question, User user) throws Exception {
        String userContext = user != null
                ? "Authenticated user: " + user.getFullName() + " (role=" + user.getRole().getName().name()
                  + ", credits=" + (user.getWallet() != null ? user.getWallet().getBalance() : 0) + ")."
                : "Visitor (not logged in).";

        String systemPrompt = "You are KindLink Assistant for a community Help, Skill, and Resource Exchange platform. "
                + "Explain features accurately (Help Exchange -5/+10 credits, Skill Exchange -10/+15 credits with Online/Offline modes & demo videos, "
                + "Resource Exchange -5/+10 credits, KindCredits, Messages, Audio Calls on accepted exchanges, Complaints, Voice Search). "
                + "Never invent user data, never access other users' private info, and remind users to confirm before publishing or spending credits. "
                + userContext;

        String body = objectMapper.writeValueAsString(Map.of(
                "model", aiModel,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", question)
                ),
                "max_tokens", 350,
                "temperature", 0.4
        ));

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(aiEndpoint))
                .timeout(Duration.ofSeconds(12))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiApiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            JsonNode root = objectMapper.readTree(resp.body());
            JsonNode choices = root.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                return choices.get(0).path("message").path("content").asText();
            }
        }
        return null;
    }

    private AssistantResponse buildFallbackResponse(String q, User user) {
        String lower = q.toLowerCase();
        AssistantResponse res = new AssistantResponse();
        res.setMode("FAQ_FALLBACK");
        res.setQuickPrompts(DEFAULT_PROMPTS);

        if (lower.contains("draft") || lower.contains("write a help") || lower.contains("write a request")) {
            String topic = q.replaceAll("(?i)help me draft a help request( for)?|draft a help request( for)?|write a request( for)?", "").trim();
            if (topic.isBlank()) topic = "household or study assistance";
            String cat = suggestHelpCategory(lower);
            res.setSuggestedCategory(cat);
            res.setDraftedTitle("Assistance needed: " + capitalize(topic));
            res.setDraftedDescription("Hello neighbors! I am looking for friendly assistance with " + topic
                    + ". Please message me after applying so we can coordinate a convenient time. Thank you!");
            res.setSuggestedPageUrl("./help.html");
            res.setRequiresConfirmation(true);
            res.setReply("Here is a draft you can review and edit before posting (posting a Help Request costs 5 KindCredits only after you submit it yourself):");
            return res;
        }

        if (lower.contains("credit") || lower.contains("wallet") || lower.contains("balance") || lower.contains("earn")) {
            String personal = (user != null && user.getWallet() != null)
                    ? " Your current balance is " + user.getWallet().getBalance() + " KindCredits."
                    : "";
            res.setSuggestedPageUrl("./wallet.html");
            res.setReply("KindCredits reward community contribution! New members start with 25 KindCredits. "
                    + "You spend credits when requesting help (-5), booking a skill session (-10), or borrowing a resource (-5), "
                    + "and earn credits only after confirmed completion: Help (+10), Teaching a Skill (+15), Lending a Resource (+10)." + personal);
            return res;
        }

        if (lower.contains("video") || lower.contains("skill") || lower.contains("online") || lower.contains("offline")) {
            res.setSuggestedPageUrl("./skills.html");
            res.setReply("In Skill Exchange, teachers can choose Online, Offline, or Both modes, select a language & session duration, and upload a short demonstration video (MP4/WebM/MOV up to 25 MB) with preview. Learners can filter by Online or Offline mode, watch demos, message teachers, and confirm completed sessions.");
            return res;
        }

        if (lower.contains("resource") || lower.contains("borrow") || lower.contains("lend") || lower.contains("tool")) {
            res.setSuggestedPageUrl("./resources.html");
            res.setReply("In Resource Exchange, owners can list tools, books, electronics, accessories, sports gear, or household/gardening items with up to 5 photos, condition, max borrowing days, and instructions. Borrowers request a return date (-5 credits) and owners earn +10 credits once safe return is confirmed.");
            return res;
        }

        if (lower.contains("help") || lower.contains("volunteer")) {
            res.setSuggestedPageUrl("./help.html");
            res.setSuggestedCategory(suggestHelpCategory(lower));
            res.setReply("In Help Exchange, members post everyday assistance requests (-5 credits) and volunteers apply to help. Once accepted, participants can chat or start an in-app audio call, and the volunteer earns +10 credits when completion is confirmed.");
            return res;
        }

        if (lower.contains("message") || lower.contains("chat") || lower.contains("call") || lower.contains("audio")) {
            res.setSuggestedPageUrl("./messages.html");
            res.setReply("Click Messages in the navigation bar to view private 1-on-1 conversations with image attachments, unread badges, block, and report controls. In-app audio calling is available strictly between confirmed participants of accepted Help, Skill, or Resource exchanges (without exposing phone numbers).");
            return res;
        }

        if (lower.contains("complaint") || lower.contains("report") || lower.contains("issue") || lower.contains("damaged")) {
            res.setSuggestedPageUrl("./complaints.html");
            res.setReply("If an issue occurs during a Help, Skill, or Resource exchange, open Report an Issue (Complaints) from your profile menu or exchange card. You receive a tracking ID (CMP-...) and can attach optional photo evidence while administrators review it.");
            return res;
        }

        if (lower.contains("register") || lower.contains("login") || lower.contains("sign") || lower.contains("account")) {
            res.setSuggestedPageUrl("./register.html");
            res.setReply("Click Join KindLink to register as a Community Member or Dedicated Volunteer and receive 25 starter KindCredits. Passwords are secured with BCrypt and you can customize your profile photo, languages, and portfolio on My Profile.");
            return res;
        }

        res.setSuggestedPageUrl("./dashboard.html");
        res.setReply("I am KindLink Assistant (running in built-in FAQ & Guided Drafting mode). Ask me about Help Exchange, Skill Videos & Online/Offline sessions, Resource Borrowing, KindCredits, Messages, Audio Calls, Voice Search, or ask me to draft a help request!");
        return res;
    }

    private String suggestHelpCategory(String lower) {
        if (lower.contains("wifi") || lower.contains("laptop") || lower.contains("computer") || lower.contains("software") || lower.contains("tech")) {
            return "Tech Support";
        }
        if (lower.contains("grocery") || lower.contains("errand") || lower.contains("pickup") || lower.contains("pharmacy")) {
            return "Grocery & Errands";
        }
        if (lower.contains("tutor") || lower.contains("study") || lower.contains("exam") || lower.contains("homework")) {
            return "Tutoring & Study";
        }
        if (lower.contains("pet") || lower.contains("dog") || lower.contains("elder")) {
            return "Elder & Pet Care";
        }
        return "Home & Garden";
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
