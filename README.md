# KindLink — Community-Based Help, Skill & Resource Exchange Platform

KindLink is a responsive Java Full Stack web application built with **Spring Boot 3**, **Spring Security (JWT + BCrypt)**, **Spring Data JPA**, **MySQL**, **HTML5**, **CSS3**, **Vanilla JavaScript**, and **Bootstrap 5**.

---

## 1. Key Features

- **Authentication & User Profiles:** JWT + BCrypt registration/login, role-based access (`USER`, `VOLUNTEER`, `ADMIN`), avatar upload/preview/remove, username, languages, skills taught/wanted, availability, teaching portfolio, and certificates.
- **Help Exchange & Admin Approval:** Request validation (active Help categories, minimum length, anti-spam/irrelevant filtering), `PENDING_REVIEW` moderation queue sorted Urgent-first with waiting times and duplicate-safe Admin notifications, Approve/Reject with required rejection reasons, automatic KindCredits refund on rejection or pre-assignment cancellation, volunteer applications, progress tracking, mutual completion confirmation, reviews, and visible Safety Guidelines.
- **Skill Exchange:** Online/Offline/Both teaching modes, mode filtering, preferred mode booking, teacher-uploaded demonstration videos (`MP4`/`WebM`/`MOV` up to 25 MB) with preview player & owner visibility controls, and completed session reviews.
- **Tool & Resource Exchange:** Multi-photo uploads (up to 5 photos) with preview/edit/delete, conditions (`NEW`, `LIKE_NEW`, `GOOD`, `FAIR`), max borrowing days, special instructions, `AVAILABLE`/`RESERVED`/`BORROWED` status tracking, pre-lend condition snapshot & mutual pickup handover confirmation, return condition notes, overdue alerts/reminders, prohibited-item safety filter, visible Safety Guidelines, and lender rewards (`+10` credits).
- **KindCredits Wallet:** Server-side `@Transactional` ledger with pessimistic row locking, `idempotencyKey` duplicate prevention, negative-balance protection, and admin-configurable rules.
- **Private Messaging & Audio Calling:** Visible `Messages` inbox with unread badges, 1-on-1 chat with image attachments, block/report controls, and participant-only WebRTC audio-only calling on accepted exchanges.
- **Voice Search & Hybrid AI Assistant:** Browser Web Speech API microphone search on Home/Help/Skills/Resources, plus a floating **KindLink Assistant** supporting optional backend AI keys with a built-in FAQ & guided-drafting fallback.
- **Complaints, Admin & Safety Watchlist:** Exchange-scoped complaints with `CMP-...` tracking IDs, evidence photos & append-only `status_history` audit timeline; Admin moderation of pending Help requests, users, complaints, listings, exchanges, categories & credit rules; Admin **Safety Watchlist** & **Safety Review Checklist** (review-only, no automatic penalties); Community Feed, verified Impact Dashboard, and saved Bookmarks.

---

## 2. Prerequisites & Installation

- **Java 17+**
- **Maven 3.8+**
- **MySQL 8.x** running on `localhost:3306`

### Database Configuration
Inspect `backend/src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/kindlink_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
```
Hibernate (`ddl-auto=update`) automatically creates/updates tables in `kindlink_db` while preserving existing records. Schema reference is in `database/schema.sql`.

*(Optional)* To enable external AI mode for KindLink Assistant, set environment variable `KINDLINK_AI_API_KEY` before starting Spring Boot; without it, the assistant runs in built-in FAQ & Guided Drafting mode.

---

## 3. Running & Testing

```powershell
# Run automated integration tests & build executable JAR
mvn -f backend/pom.xml clean test package

# Start Spring Boot (serves REST APIs + frontend/ on http://localhost:8080)
mvn -f backend/pom.xml spring-boot:run
```

Open **http://localhost:8080** in Chrome or Edge.

### Demo Accounts (Seeded on Empty Database)
- **Admin:** `admin@kindlink.org` / `Admin@123`
- **User:** `aanya@kindlink.org` / `User@123`
- **Volunteer:** `rohan@kindlink.org` / `User@123`
- **User:** `priya@kindlink.org` / `User@123`

---

## 4. Documentation Suite

- [Technical Documentation](file:///c:/Users/chvin/OneDrive/Desktop/project/docs/TECHNICAL_DOCUMENTATION.md)
- [Database Documentation](file:///c:/Users/chvin/OneDrive/Desktop/project/docs/DATABASE_DOCUMENTATION.md)
- [User Guide](file:///c:/Users/chvin/OneDrive/Desktop/project/docs/USER_GUIDE.md)
- [Testing Report](file:///c:/Users/chvin/OneDrive/Desktop/project/docs/TESTING_REPORT.md)
- Project Reports: `docs/KindLink_Project_Report.docx` and `docs/KindLink_Project_Report.pdf`

---

## 5. Troubleshooting

- **Port 8080 already in use:** Stop any older Java/Spring Boot process on port 8080 (`netstat -ano | findstr :8080`, then `taskkill /PID <pid> /F`) before starting the updated server.
- **Voice Search unavailable:** Web Speech API (`SpeechRecognition`) requires Chrome or Microsoft Edge; Firefox and unsupported browsers fall back cleanly to normal text search.
- **Audio Call on strict firewalls:** Browser WebRTC works on localhost/LAN via public STUN; restrictive corporate NATs may require configuring a TURN server. Private Messages remain available as a fallback.
