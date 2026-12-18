# KindLink — Technical Documentation

## 1. System Architecture

KindLink follows a clean, decoupled **REST API + Static SPA-style Multi-Page Frontend** architecture:

```text
[ Browser (HTML5 + CSS3 + Bootstrap 5 + Vanilla JS) ]
        |  Fetch API (JWT Bearer Token) + Web Speech API + WebRTC Audio
        v
[ Spring Boot 3.3.5 Embedded Tomcat (:8080) ]
  ├── SecurityConfig (Stateless JWT + BCrypt + Role-Based Access)
  ├── WebConfig (Serves ../frontend/ + /uploads/** + / -> /index.html)
  ├── Controller Layer (/api/** REST endpoints + Bean Validation)
  ├── Service Layer (@Transactional business logic & KindCredits ledger)
  ├── Repository Layer (Spring Data JPA / Hibernate)
  └── Exception Layer (GlobalExceptionHandler -> uniform JSON errors)
        |
        v
[ MySQL 8 Database (kindlink_db) ] + [ Local Upload Storage (uploads/) ]
```

---

## 2. Backend Package Structure (`backend/src/main/java/com/kindlink/`)

- **`config/`**
  - `SecurityConfig`: Stateless session policy, CORS config, BCryptPasswordEncoder, role rules (`/api/admin/**` requires `ROLE_ADMIN`; static frontend, `/api/auth/register|login`, `/api/assistant/**`, and public GET endpoints are permitted; all mutations require valid JWT).
  - `WebConfig`: Forwards `/` to `/index.html` and maps `/uploads/**` to local filesystem `kindlink.upload.dir`.
  - `DataInitializer`: Seeds `USER`, `VOLUNTEER`, `ADMIN` roles, default KindCredits rules, categories across Help/Skill/Resource, demo accounts, and non-destructive schema backfills on startup.
- **`security/`**: `JwtUtil`, `JwtAuthenticationFilter`, `CustomUserDetailsService`.
- **`entity/` & `repository/`**: 23 JPA entities and repositories mapped to MySQL tables (Users, Profiles, Help, Skills, Resources, ResourceImages, KindCredits Wallets/Transactions/Rules, Notifications, Reviews, Reports, ChatMessages, UserBlocks, Complaints, CallSessions, CommunityPosts, SavedListings).
- **`dto/`**: Request/response DTOs with Jakarta Bean Validation annotations (`@NotBlank`, `@Size`, `@Email`, `@Min`, `@Max`).
- **`service/`**:
  - `AuthService`, `ProfileService`, `FileStorageService`
  - `HelpExchangeService`, `SkillExchangeService`, `ResourceExchangeService`
  - `WalletService` (pessimistic write lock + `idempotencyKey` duplicate guard)
  - `NotificationService`, `ReviewAndReportService`, `ComplaintService`, `AdminAndDashboardService`
  - `ChatService` (1-on-1 messaging, unread tracking, attachments, user blocking)
  - `CallService` (participant-only WebRTC audio SDP/ICE signaling)
  - `AssistantService` (optional OpenAI-compatible HTTP client via `java.net.http.HttpClient` + built-in FAQ & guided-drafting fallback)
  - `CommunityFeedService` (public stories, verified impact queries, bookmarks)
- **`controller/`**: `AuthController`, `UserController`, `HelpExchangeController`, `SkillExchangeController`, `ResourceExchangeController`, `WalletController`, `CommunityController`, `AdminController` (user/category/credit-rule management, pending Help approval/rejection `GET /api/admin/help-requests/pending`, `POST /api/admin/help-requests/{id}/approve|reject`, complaint review, report resolution, listing/exchange monitoring, `GET /api/admin/safety-alerts`), `ChatController`, `ComplaintController`, `CallController`, `AssistantController`, `CommunityFeedController`.

---

## 3. Frontend Structure (`frontend/`)

- **Pages**: `index.html`, `login.html`, `register.html`, `dashboard.html`, `help.html`, `skills.html`, `resources.html`, `wallet.html`, `profile.html`, `messages.html`, `complaints.html`, `community.html`, `admin.html`.
- **Stylesheets (`frontend/css/`)**: `style.css` (sage green `#5c7a67`, warm cream `#f7f3ea`, white `#ffffff`, muted teal `#45827c`, forest `#243b2f`), `auth.css`, `dashboard.css`.
- **JavaScript Modules (`frontend/js/`)**:
  - `main.js`: Central `apiFetch()` wrapper, JWT storage (`localStorage`), shared navbar/footer, notification dropdown, public profile modal (`openUserProfileModal`), bookmark helper, **KindLink Assistant** widget, and **WebRTC Audio Call** controller.
  - `voice-search.js`: Web Speech API (`SpeechRecognition` / `webkitSpeechRecognition`) integration with click-to-listen, stop control, editable transcript, and text-search fallback.
  - Page controllers: `auth.js`, `dashboard.js`, `help.js`, `skills.js`, `resources.js`, `wallet.js`, `profile.js`, `messages.js`, `complaints.js`, `community.js`, `admin.js`.

---

## 4. Key Architectural Workflows

### KindCredits Security & Refund Workflow
1. All credit calculations run strictly server-side using `credit_rules` values configured by administrators (`WalletService`).
2. `CreditWalletRepository.findByUserIdForUpdate` acquires a `PESSIMISTIC_WRITE` database row lock inside `@Transactional`.
3. `InsufficientCreditsException` (`HTTP 402`) blocks negative balances before deduction.
4. Every ledger entry carries a unique `idempotency_key` (e.g., `HELP_REWARD_<id>`), preventing duplicate payouts or refunds.
5. **Cancellation & Refund Behavior (Verified):**
   - `HelpExchangeService.cancelRequest`: refunds `-5` (`HELP_REFUND_<id>`) when cancelled in `PENDING_REVIEW`, `OPEN`, or `PENDING` state. Cancelling after volunteer acceptance (`ACCEPTED` / `IN_PROGRESS`) does **not** refund credits automatically (protecting committed volunteers).
   - `HelpExchangeService.rejectPendingRequest`: refunds `-5` (`HELP_REJECT_REFUND_<id>`) when an admin rejects a `PENDING_REVIEW` request with a required reason. No credits are deducted again upon Admin approval.
   - `SkillExchangeService.rejectRequest`: refunds `-10` (`SKILL_REFUND_<id>`) when the teacher declines a `PENDING` request.
   - `ResourceExchangeService.rejectBorrow`: refunds `-5` (`BORROW_REFUND_<id>`) when the owner declines a `PENDING` borrow request.
   - *Limitation / Deferred:* There is currently no learner/borrower self-cancellation endpoint or automated escrow/dispute reversal; admin investigation handles disputed credits manually.

### Trust, Safety, Handover, Approval & Complaint Accountability
- **Help Request Validation & Admin Approval (`HelpExchangeService`, `AdminController`):**
  - Submitted requests are validated server-side against active `HELP` categories, minimum length/clarity rules, valid priorities (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), and non-spam/practical-help relevance rules before saving as `PENDING_REVIEW` (`adminDecision = PENDING`).
  - `PENDING_REVIEW` and `REJECTED` requests are excluded from public `GET /api/help-requests` searches, blocked from non-requester/non-admin single-item lookups (`403`), and blocked from volunteer applications.
  - Active admins receive duplicate-safe `HELP_PENDING_REVIEW` notifications (`NotificationService.notifyUnique`). The Admin **Pending Requests** queue orders `URGENT` requests first, then older submissions, showing waiting time labels.
  - Approving transitions the request to `OPEN` without re-charging credits (`adminDecision = APPROVED`, `reviewedBy`, `reviewedAt`). Rejecting requires a 5–500 character reason, moves the request to `REJECTED`, keeps it private, and issues an idempotent KindCredits refund (`HELP_REJECT_REFUND_<id>`).
- **Exchange Safety Guidelines (`help.html`, `skills.html`, `resources.html`, `admin.js`):**
  - Visible collapsible Safety Guidelines banners on all three exchange pages plus an **Admin Safety Review Checklist** on `admin.html`. Guidelines explicitly state they promote awareness rather than providing guarantees or insurance.
- **Resource Handover & Return Protection (`ResourceExchangeService`):**
  - Pre-lend item condition (`NEW`, `LIKE_NEW`, `GOOD`, `FAIR`) and `ownerHandoverConfirmed` are snapshotted onto `borrowing_requests` upon approval.
  - Borrowers confirm physical receipt via `POST /api/resources/borrowings/{borrowId}/confirm-handover` (`borrowerHandoverConfirmed`, optional `handoverConditionNote`, `handedOverAt`).
  - Both return actions (`mark-returned` and `confirm-return`) support optional condition notes (`returnConditionNote`). `sendDueReturnReminders` dispatches both borrower due reminders (`RETURN_REMINDER`) and owner overdue alerts (`OVERDUE_OWNER_ALERT`).
  - Whole-word safety filter blocks prohibited motor vehicles, weapons, identity documents, and high-value valuables in the prototype.
- **Privacy Controls (`ProfileService` + UI):** `email` and `phone` are omitted (`null`) on public profile endpoints; Help, Resource, and Profile forms instruct members to enter approximate neighborhoods or public pickup spots only.
- **Complaint Audit Trail & Safety Watchlist (`ComplaintService`, `AdminAndDashboardService`):**
  - Complaints require an active/matched exchange participant (`HELP` complaints require `assignedVolunteer != null`), store permanent append-only `status_history` audit entries (`PENDING` → `UNDER_REVIEW` → `RESOLVED` / `REJECTED`), and never presume guilt or auto-suspend users before admin review.
  - `GET /api/admin/safety-alerts` surfaces read-only flags (`MULTIPLE_OPEN_DISPUTES`, `OVERDUE_RESOURCE_LOAN`) in the Admin **Safety Watchlist** tab (`autoPenaltyApplied: false`) for human review.

### File Uploads & Media Validation
- Images (`avatars`, `resources`, `chat`, `complaints`, `thumbnails`): validated by MIME type & extension (`PNG`, `JPG`, `JPEG`, `WEBP`), max `5 MB`.
- Certificates (`certificates`): `PNG`, `JPG`, `JPEG`, `WEBP`, `PDF`, max `5 MB`.
- Skill Demonstration Videos (`videos`): `MP4`, `WEBM`, `MOV`, max `25 MB` (stored on disk under `uploads/videos/`, metadata/URL stored in MySQL `skills`).

### Hybrid AI Assistant
- Reads `kindlink.ai.api-key` (`KINDLINK_AI_API_KEY` env var) on the backend only—never exposed to frontend code.
- If no API key is configured or the external API fails, seamlessly falls back to `FAQ_FALLBACK` mode providing platform guidance, category suggestions, and editable help-request drafts requiring explicit user confirmation before submission.

### Audio-Only WebRTC Calling
- Signalling (`RINGING` -> `ACTIVE` -> `ENDED`/`DECLINED`) is stored in `call_sessions` and strictly gated by `CallService` to confirmed participants of accepted `HELP`, `SKILL`, or `RESOURCE` exchanges.
- Uses `navigator.mediaDevices.getUserMedia({ audio: true, video: false })` and `RTCPeerConnection` with public STUN (`stun:stun.l.google.com:19302`). Phone numbers are never exposed and audio is never recorded. Strict enterprise/symmetric NAT firewalls may require adding a TURN server; Private Messaging remains available as an immediate fallback.
