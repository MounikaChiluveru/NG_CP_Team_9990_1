# KindLink — Testing Report

## 1. Test Environment & Scope

- **Project:** KindLink (`com.kindlink:kindlink-platform:1.0.0`)
- **Runtime:** Java `27.0.1.1`, Spring Boot `3.3.5`, Hibernate `6.5.3.Final`
- **Databases Tested:**
  - Automated integration suite (`@ActiveProfiles("test")`): **H2 in-memory** (`MODE=MySQL`)
  - Live application & persistence verification: **MySQL 8.x** (`kindlink_db` on `localhost:3306`) using packaged JAR (`backend/target/kindlink-platform-1.0.0.jar --server.port=8081`)

---

## 2. Automated Integration Test Suite (Maven Surefire)

Command executed:
```powershell
mvn -f backend/pom.xml test
```
Observed result:
- **Status:** `BUILD SUCCESS` (`Total time: 13.092 s`)
- **Compilation:** `Compiling 98 source files with javac [debug parameters release 17] to target\classes`
- **Repositories Loaded:** `Found 23 JPA repository interfaces`
- **Test Summary (`com.kindlink.KindLinkIntegrationTest`):**
  - `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (`Time elapsed: 8.154 s`)

### Test Cases Executed (`KindLinkIntegrationTest`)
1. `fullWorkflow_HelpSkillResourceCreditsAdminAndReviews`:
   - Verified registration, login, starter wallet balance, Help request creation & volunteer lifecycle + mutual completion + `+10` credit reward, Skill exchange booking & completion, Resource borrowing & return confirmation, Admin stats & role protection (`403` for non-admin), negative-balance protection, duplicate idempotency guard, notifications, and reviews.
2. `frontendPagesAndAssetsLoad`:
   - Verified HTTP `200` delivery of frontend pages and static CSS/JS resources via Spring Boot's resource handler.
3. `profilesAvatarsSkillVideosOnlineOfflineAndPrivateChatWork`:
   - Verified user profile updates (`username`, `languages`, `skillsTaught`, `skillsWanted`), avatar upload (`PNG`/`JPG`/`WEBP`) & removal, skill demonstration video upload (`MP4`) & visibility toggle, `ONLINE`/`OFFLINE`/`BOTH` teaching modes & filter, private 1-on-1 chat messaging, unread count, image attachment, and user blocking.
4. `newModules_CertificatesMultiPhotosComplaintsAssistantCallsCommunityBookmarks`:
   - Verified teaching certificate upload/removal, resource multi-photo upload & per-image deletion & editing, `RESERVED`/`BORROWED`/`AVAILABLE` resource states, exchange-scoped complaints (submission, participant-only authorization, admin resolution), KindLink Assistant status/FAQ fallback/draft generation, audio-only WebRTC call signaling (`start`/`offer`/`answer`/`ice`/`end`, unauthorized caller blocked), Community Feed posts & impact metrics, and Bookmarks toggle.

*(Note: Packaging build `mvn -f backend/pom.xml clean test package -DskipTests=false` also passed and produced `backend/target/kindlink-platform-1.0.0.jar`.)*

---

## 3. Live MySQL (`kindlink_db`) Startup, API & Persistence Verification

Started the packaged executable JAR (`java -jar backend/target/kindlink-platform-1.0.0.jar --server.port=8081`) directly against live MySQL `kindlink_db` (`ddl-auto=update`), probed endpoints, restarted the server process, and verified MySQL persistence.

### Observed Startup & Schema Results
- HikariCP connected cleanly to `kindlink_db` (`Started KindLinkApplication in 5.48 seconds`).
- Verified all **23 tables** exist in `kindlink_db` via `mysql -D kindlink_db -e "SHOW TABLES;"`:
  `borrowing_requests`, `call_sessions`, `categories`, `chat_messages`, `community_posts`, `complaints`, `credit_rules`, `credit_transactions`, `credit_wallets`, `help_requests`, `notifications`, `reports`, `resource_images`, `resource_listings`, `reviews`, `roles`, `saved_listings`, `skill_exchange_requests`, `skills`, `user_blocks`, `user_profiles`, `users`, `volunteer_applications`.
- Existing user accounts and balances were preserved (`aanya@kindlink.org`, role `USER`, `creditBalance = 35`).

### Observed Live Endpoint & Static Asset Checks
- `GET /api/assistant/status` → `200 OK` (`mode=FAQ_FALLBACK, aiConfigured=False`)
- `POST /api/assistant/ask` (`"Help me draft a help request for math tutoring"`) → `200 OK` (`mode=FAQ_FALLBACK`, `requiresConfirmation=True`, `draftedTitle="Assistance needed: Math tutoring"`, `category="Tutoring & Study"`)
- `POST /api/auth/login` (`aanya@kindlink.org`) → `200 OK` (JWT issued, balance `35`)
- `GET /api/help-requests` → `200 OK` (`count=3`)
- `GET /api/skills` → `200 OK` (`count=3`)
- `GET /api/resources` → `200 OK` (`count=4`), `GET /api/resources/4` → `200 OK` (`status=AVAILABLE, images=1`)
- `GET /api/wallet` → `200 OK` (`balance=35`)
- `GET /api/community/impact` → `200 OK` (`helpCompleted=0, skillsShared=0, resourcesExchanged=1, totalMembers=6, creditsEarned=160`)
- `GET /api/community/posts` → `200 OK` (`count=0`)
- `GET /api/complaints/mine` → `200 OK` (`count=0`)
- `GET /api/chat/unread-count` → `200 OK` (`count=0`)
- `GET /api/notifications/unread-count` → `200 OK` (`count=0`)
- `GET /api/calls/incoming` → `200 OK` (`count=0`)
- `POST /api/auth/login` (`admin@kindlink.org`) + `GET /api/admin/complaints`, `/api/admin/listings`, `/api/admin/exchanges` → all `200 OK` (`helps=3, skills=3, resources=4`)
- All 13 HTML pages (`admin.html`, `community.html`, `complaints.html`, `dashboard.html`, `help.html`, `index.html`, `login.html`, `messages.html`, `profile.html`, `register.html`, `resources.html`, `skills.html`, `wallet.html`) returned `HTTP 200`.
- Static HTML local asset link check across all 13 HTML files: **0 missing `./js/...` or `./css/...` references**.

### Restart Persistence Verification (Live MySQL)
1. Toggled a bookmark on skill `id=3` (`POST /api/community/bookmarks/toggle` → `saved=True`).
2. Stopped JVM instance 1 (`PID 22548`) and started a fresh JVM instance 2 (`PID 6876`) against `kindlink_db`.
3. Queried `GET /api/community/bookmarks` on instance 2 → returned `saved` item for skill `id=3` (`persisted=True, count=1`).
4. Cleaned up the test bookmark (`saved=False`) so demo data remained unchanged.

---

## 4. Defects Found & Resolved During Verification

| Issue Observed | Root Cause | Resolution | Verification Status |
| :--- | :--- | :--- | :--- |
| Duplicate `notifyUnique(...)` compilation failure in `NotificationService.java` | Duplicate method overload created during incremental edits | Merged cleanly into one `notifyUnique` implementation preserving all parameters | Resolved (`mvn test` & JAR compile passed) |
| Live test initially sent non-existent `/api/messages/unread-count` & `notifications.html` | Documentation/test script mismatch with actual routes (`/api/chat/unread-count`, notifications inside navbar dropdown) | Aligned test script & docs to actual controller/page routes | Resolved (`200 OK` across all routes) |

---

## 5. Manual Browser Testing Limitations & Untested Interactive Conditions

To remain completely transparent, the following interactive browser behaviors require manual user testing with real hardware or external credentials:
- **Voice Search (`voice-search.js`):** Button visibility on Home, Help, Skills, and Resources pages was verified visually and in the DOM, while live hardware microphone speech-to-text recognition (`SpeechRecognition` / `webkitSpeechRecognition`) and OS permission prompts remain untested with physical audio input.
- **Live Two-Peer WebRTC Audio Streaming (`main.js`):** With Chrome fake media stream flags (`--use-fake-ui-for-media-stream`, `--use-fake-device-for-media-stream`), initiating an audio call on accepted Help request `#4` (`POST /api/calls/start`, modal status `Calling...`, Mute -> `Unmute` toggle, and `End` call) succeeded; however, two-browser live bidirectional audio transport across separate machines/NAT networks remains untested.
- **External AI Provider Mode (`AssistantService`):** Live HTTP call to an external OpenAI-compatible LLM (`KINDLINK_AI_API_KEY` not configured in environment); `FAQ_FALLBACK` mode and guided request drafting were tested live in the browser UI.
- **Mobile Viewport Touch Click-Through:** Desktop (`1440x900`) flows ran live in Chrome; physical mobile device touch testing was not executed.

---

## 6. Live Chrome End-to-End Workflow Execution (`http://localhost:8080` + MySQL `kindlink_db`)

Executed real headless Chromium (Chrome DevTools Protocol, `1440x900`) browser sessions directly against the running KindLink Spring Boot instance on `http://localhost:8080` backed by MySQL `kindlink_db`, preserving all existing user accounts and balances (`admin=25`, `aanya=35`, `rohan=25`, `priya=25`, `Mounika=25`, `Saniya=20`).

### A. Passed Tests (Browser + Backend + MySQL)
1. **Home Page & Voice Search Button (`index.html`):** Verified live stats (`7` members, `4` help requests, `4` resources, `185` credits), preview grid, floating **KindLink Assistant** FAB, and visible `#home-voice-btn` (`01_home_page.png`).
2. **KindLink Assistant (`FAQ_FALLBACK` & Guided Draft):** Clicked `#kl-assistant-fab`, asked *"Help me draft a help request for laptop Wi-Fi repair"*, and verified `Mode: FAQ_FALLBACK`, suggested category `Tech Support`, and *"Review & Open in Help Form (Confirmation Required)"* button (`11_ai_assistant.png`).
3. **User Registration & Starter Wallet (`register.html`):** Registered `maya.patel.1797312297@kindlink.org`, verified redirect to `dashboard.html`, and observed starter wallet balance `25` (`02_register_page.png`).
4. **Create Help Request (`help.html`):** Submitted *"Need volunteer help setting up Python Jupyter notebook"* via UI modal; observed wallet debit from `25` to `20` and persistence after re-login.
5. **Login, Search Filter & Volunteer Application (`login.html`, `help.html`):** Logged in as `rohan@kindlink.org`, filtered Help Exchange by keyword `Jupyter`, located help `#4`, and submitted a volunteer application (`03_login_page.png`).
6. **Volunteer Acceptance & Action Unlocking (`help.html` My Requests):** Logged in as `maya.patel.1797312297@kindlink.org`, accepted Rohan's application, and unlocked **Chat with Participant**, **Audio Call**, and **Report Issue** (`06_help_exchange.png`).
7. **Audio-Only WebRTC Call Modal UI (`klAudioCallModal`):** Clicked **Audio Call** on accepted help `#4` (with Chrome fake mic enabled), verified modal status `Calling...`, verified Mute/Unmute toggle (`Unmute`), and ended the call cleanly (`16_audio_calling_interface.png`).
8. **Exchange-Scoped Complaint Submission (`complaints.html`):** Submitted a `MISCOMMUNICATION` complaint on help `#4`; verified generated tracking ID `CMP-8A162C27` (`PENDING`) persisted in MySQL (`13_complaints_page.png`).
9. **Dashboard, Profile, KindCredits Wallet & Bookmarks (`dashboard.html`, `profile.html`, `wallet.html`, `skills.html`, `resources.html`):** Logged in as `aanya@kindlink.org` (`35` credits untouched), verified Dashboard, Profile, Wallet transaction history (`35` credits), Skill Exchange mode badges (`ONLINE`/`OFFLINE`/`BOTH`), Resource listings, and Bookmark persistence in MySQL (`saved_listings = 2`) across page reloads (`04_user_dashboard.png`, `05_user_profile.png`, `07_skill_exchange.png`, `08_resource_exchange.png`, `09_kindcredits_wallet.png`, `17_dashboard_bookmarks.png`).
10. **Private Messaging & Reload Persistence (`messages.html`):** Opened `messages.html?userId=3` (Rohan Verma), sent *"Hi Rohan! Thanks for helping students in our Greenwood study group."*, reloaded the page, and verified the thread persisted from MySQL `chat_messages` (`10_messages_chat.png`).
11. **Community Feed & Verified Impact (`community.html`):** Published *"Weekend Java & Spring Boot Peer Study Group"*, reloaded `community.html`, and verified persistence alongside live MySQL counters (`12_community_feed_and_impact.png`).
12. **Admin Dashboard & Complaint Moderation (`admin.html`):** Logged in as `admin@kindlink.org` (redirected directly to `admin.html`), verified KPI cards (`7` users, `185` credits) and confirmed complaint `CMP-8A162C27` displayed in the Complaints tab (`14_admin_dashboard_overview.png`, `15_admin_complaints_moderation.png`).

### B. Failed / Minor Issues Observed
1. **`favicon.ico` HTTP 500 Notice:** Headless Chrome console logs and page JS exceptions were **`0`** across tested flows; however, the network monitor recorded **`HTTP 500` on `/favicon.ico`** because `frontend/favicon.ico` is not present and Spring Boot's global exception handler maps missing static resources to `500` instead of `404`.
2. **Test Script Selector Mismatches Resolved During Execution:**
   - Volunteer applications appear under the **My Requests** (`#helpTabs [data-tab="mine"]`) tab and call `decideApplication(...)`.
   - Direct messaging deep-linking uses `?userId=3` (`messages.html?userId=3`).
   - Admin login redirects straight to `admin.html` rather than `dashboard.html`.

### C. Untested Features (Live Hardware / External Keys Required)
- Physical microphone speech capture (`Web Speech API`) against real spoken audio.
- Simultaneous two-browser real-time WebRTC audio playback across two distinct user sessions.
- External LLM provider mode (`KINDLINK_AI_API_KEY` unset; `FAQ_FALLBACK` mode verified).
- Uploading brand-new large demonstration video (`25 MB` MP4) files interactively in the browser modal (verified previously in `KindLinkIntegrationTest`, not re-uploaded in Chrome PPT capture).

---

## 7. Captured Application Screenshots (`docs/screenshots/`)

| Filename | Module / Screen Captured |
| :--- | :--- |
| `01_home_page.png` | Home page, Hero CTA, Search + Voice button, Live Stats, KindLink Assistant FAB |
| `02_register_page.png` | User Registration form (`25` starter KindCredits) |
| `03_login_page.png` | Login page with Sign In form and Demo account controls |
| `04_user_dashboard.png` | User Dashboard (`Aanya Sharma`, `35` Credits, Help/Resources, Notifications) |
| `05_user_profile.png` | User Profile & Teaching Portfolio (`profile.html`) |
| `06_help_exchange.png` | Help Exchange with accepted volunteer & Chat / Audio Call / Report Issue actions |
| `07_skill_exchange.png` | Skill Exchange cards showing Online/Offline modes, filter bar & Request Session |
| `08_resource_exchange.png` | Tool & Resource Exchange cards showing conditions & availability |
| `09_kindcredits_wallet.png` | KindCredits Wallet (`35` balance, transaction history table & platform rules) |
| `10_messages_chat.png` | Private 1-on-1 Messages thread between Aanya Sharma and Rohan Verma |
| `11_ai_assistant.png` | Floating KindLink Assistant modal with guided Help Request draft (`FAQ_FALLBACK`) |
| `12_community_feed_and_impact.png` | Community Feed & Impact Dashboard with verified MySQL metrics and story post |
| `13_complaints_page.png` | Exchange Complaints page showing `CMP-8A162C27` tracking status |
| `14_admin_dashboard_overview.png` | Admin Control Center KPI cards & User Accounts table (`7` users) |
| `15_admin_complaints_moderation.png` | Admin Dashboard Complaints tab displaying live `CMP-8A162C27` review controls |
| `16_audio_calling_interface.png` | Active In-App Audio Call modal (`Rohan Verma`, `Calling...`, Mute/End controls) |
| `17_dashboard_bookmarks.png` | Saved Bookmarks panel on Dashboard (`SKILL` and `RESOURCE` entries persisted) |

---

## 8. Trust & Safety Verification Results

### A. Maven Build & Integration Test Suite (`mvn -f backend/pom.xml clean test package -DskipTests=false`)
- **Result:** `BUILD SUCCESS` (`Total time: 24.013 s`), packaged [kindlink-platform-1.0.0.jar](file:///c:/Users/chvin/OneDrive/Desktop/project/backend/target/kindlink-platform-1.0.0.jar).
- **Compilation:** `Compiling 98 source files with javac [debug parameters release 17] to target\classes`, `Found 23 JPA repository interfaces`.
- **Tests Executed (`com.kindlink.KindLinkIntegrationTest`):** **`Tests run: 4, Failures: 0, Errors: 0, Skipped: 0`** (`Time elapsed: 14.48 s`), including newly verified assertions for:
  - `approveBorrow` recording `preLendCondition="LIKE_NEW"` and `ownerHandoverConfirmed=true`.
  - `POST /api/resources/borrowings/{id}/confirm-handover` setting `borrowerHandoverConfirmed=true`.
  - Prohibited motor-vehicle listing blocked (`HTTP 400 Bad Request`).
  - Complaint `statusHistory` recording `RESOLVED` status transition on admin review.
  - `GET /api/admin/safety-alerts` returning `200 OK` for `ADMIN` and `403 Forbidden` for regular users.

### B. Live MySQL (`kindlink_db`) Verification on Updated JAR (`--server.port=8082`)
- **Schema Migration (`ddl-auto=update`):** `DESCRIBE borrowing_requests` and `DESCRIBE complaints` confirmed all nullable Trust & Safety columns (`pre_lend_condition`, `handover_condition_note`, `owner_handover_confirmed`, `borrower_handover_confirmed`, `handed_over_at`, `return_condition_note`, `status_history`) were added without affecting existing rows.
- **Data & Balance Preservation Verified:** Users `1..7` kept identical balances (`admin=25`, `aanya=35`, `rohan=25`, `priya=25`, `Mounika=25`, `Saniya=20`, `Maya=20`).
- **Endpoint Checks:**
  - Core regression GETs (`helps=4`, `skills=3`, `resources=4`, `wallet=35`, `convos=1`, `incomingBorrows=1`) all passed.
  - Existing borrow `#1` returned backward-compatibly (`preLendCondition=GOOD`).
  - Prohibited motor-vehicle post returned `HTTP 400`.
  - Unmatched Help `#1` complaint blocked with `HTTP 400`; existing `CMP-8A162C27` returned `hasStatusHistory=True`.
  - `GET /api/admin/safety-alerts` returned `200 OK` for admin (`count=0`) and `401` for unauthorized access in HTTP test client (`403` in MockMvc security filter test).
  - Updated `resources.js` (`confirm-handover`) and `complaints.js` (`Audit Timeline`) verified served over HTTP.

### C. Remaining Limitations & Deferred Items
- Interactive browser screenshot capture (`docs/screenshots/`) ran prior to this Trust & Safety update (against the previous running instance on `8080`); the new UI controls (**Confirm Pickup Handover** button, **Audit Timeline**, and Admin **Safety Watchlist** tab) were verified via MockMvc tests, live HTTP static serving, and backend API checks on port `8082`, not re-screenshotted in headless Chrome.
- `KindCredits` post-acceptance Help cancellation intentionally withholds automatic refunds (`refundEligible=false` once `ACCEPTED`/`IN_PROGRESS`) and no automated escrow or dispute-reversal ledger exists (deferred for future policy design).
- Two-user concurrent pickup handover and overdue owner reminder email/notification live triggering via browser UI remain manual interactive verification items.

---

## 9. Consolidated Help Moderation & Safety Guidelines Verification (`mvn -f backend/pom.xml clean test package`)

- **Maven Build & Integration Suite:** Ran `& mvn.cmd -f backend/pom.xml clean test package -DskipTests=false` after all Help Approval, Request Validation, Safety Guidelines, and Schema updates.
- **Result:** `BUILD SUCCESS` (`Total time: 22.449 s`), `Compiling 98 source files with javac [debug parameters release 17]`, `Found 23 JPA repository interfaces`, packaged [kindlink-platform-1.0.0.jar](file:///c:/Users/chvin/OneDrive/Desktop/project/backend/target/kindlink-platform-1.0.0.jar).
- **Surefire Test Summary (`com.kindlink.KindLinkIntegrationTest`):** **`Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`** (`Time elapsed: 12.84 s`), including `helpRequestModeration_ValidationUrgentSortingAndRejectRefund` covering:
  - Irrelevant request rejection (`"I want a girlfriend"` → `400 Bad Request`) and invalid category rejection (`400 Bad Request`).
  - Valid `LOW` and `URGENT` submissions entering `PENDING_REVIEW` while remaining hidden from public `/api/help-requests` search and `403 Forbidden` to other users on direct `GET /api/help-requests/{id}`.
  - Volunteer applications blocked on `PENDING_REVIEW` requests (`400 Bad Request`) and non-admin approval blocked (`403 Forbidden`).
  - Admin pending queue (`GET /api/admin/help-requests/pending`) returning `URGENT` requests first, and duplicate-safe `HELP_PENDING_REVIEW` admin notifications verified (`count = 1`).
  - Rejection requiring a valid reason (`""` → `400 Bad Request`), storing `rejectionReason`, keeping rejected requests private, and refunding `+5` KindCredits; Approval moving the urgent request to `OPEN` without deducting credits a second time.
- **Pending Live Browser & MySQL Run (`verify_consolidated_8082.py`):** Awaiting explicit user approval before running the live headless Chrome + MySQL verification script to capture screenshots `18`–`22` and verify live browser rendering of the Help Approval queue and Safety Guidelines banners.

