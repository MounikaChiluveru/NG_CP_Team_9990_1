# KindLink — Database Documentation (`kindlink_db`)

Database Engine: **MySQL 8.x** (`utf8mb4_unicode_ci`)  
Schema Reference & Additive Migration Script: [database/schema.sql](file:///c:/Users/chvin/OneDrive/Desktop/project/database/schema.sql)  
JPA Strategy: `spring.jpa.hibernate.ddl-auto=update` (preserves existing tables and records).

---

## 1. Core Tables & Relationships

| # | Table Name | Primary Key | Foreign Keys & Relationships | Purpose |
| :- | :--- | :--- | :--- | :--- |
| 1 | `roles` | `id` | 1:N → `users.role_id` | Stores `USER`, `VOLUNTEER`, `ADMIN`. |
| 2 | `users` | `id` | `role_id` → `roles.id` | Accounts (`full_name`, `email` unique, `password_hash` BCrypt, `active`). |
| 3 | `user_profiles` | `id` | `user_id` → `users.id` (1:1 unique) | `username` (unique), `bio`, `location`, `phone`, `avatar_url`, `languages`, `skills_can_teach`, `skills_wanted`, `availability`, `experience`, `portfolio_summary`, `certificate_url`, ratings & contribution counts. |
| 4 | `categories` | `id` | Unique `(name, module_type)` | Configurable categories for `HELP`, `SKILL`, `RESOURCE`. |
| 5 | `credit_rules` | `id` | `rule_key` unique | Admin-editable KindCredits reward/cost rules. |
| 6 | `credit_wallets` | `id` | `user_id` → `users.id` (1:1 unique) | `balance`, `total_earned`, `total_spent`, optimistic `version`. |
| 7 | `credit_transactions` | `id` | `wallet_id` → `credit_wallets.id` | Permanent ledger with `amount`, `balance_after`, `idempotency_key` (unique). |
| 8 | `help_requests` | `id` | `requester_id`, `assigned_volunteer_id`, `reviewed_by_id` → `users.id` | Help Exchange requests, admin approval workflow (`PENDING_REVIEW`→`OPEN`/`REJECTED`→`COMPLETED`), `admin_decision`, `rejection_reason`, `reviewed_by_id`, `reviewed_at`. |
| 9 | `volunteer_applications` | `id` | `help_request_id` → `help_requests.id`, `volunteer_id` → `users.id` | Volunteer applications (unique per request+volunteer). |
| 10 | `skills` | `id` | `teacher_id` → `users.id` | Skill offerings with `teaching_mode` (`ONLINE`/`OFFLINE`/`BOTH`), `teaching_language`, `session_duration`, `video_title`, `video_url`, `video_thumbnail_url`, `video_visible`. |
| 11 | `skill_exchange_requests` | `id` | `skill_id` → `skills.id`, `learner_id` → `users.id` | Booked skill sessions with `preferred_mode` (`ONLINE`/`OFFLINE`), schedule, confirmation flags. |
| 12 | `resource_listings` | `id` | `owner_id` → `users.id` | Shared tools/resources (`item_condition`, `borrowing_duration_days`, `special_instructions`, `resource_status`, `available`). |
| 13 | `resource_images` | `id` | `resource_id` → `resource_listings.id` | Multiple photo URLs per resource (`display_order`). |
| 14 | `borrowing_requests` | `id` | `resource_id` → `resource_listings.id`, `borrower_id` → `users.id` | Borrowing workflow, expected return date, pre-lend condition snapshot (`pre_lend_condition`), mutual handover confirmations (`owner_handover_confirmed`, `borrower_handover_confirmed`, `handed_over_at`), condition notes, and return confirmations. |
| 15 | `notifications` | `id` | `user_id` → `users.id` | In-app notifications (`actor_avatar_url`, `is_read`, `reference_type`, `reference_id`). |
| 16 | `reviews` | `id` | `reviewer_id`, `target_user_id` → `users.id` | Ratings (`1–5`) & written feedback; unique `(reviewer_id, exchange_type, exchange_id)`. |
| 17 | `reports` | `id` | `reporter_id`, `reported_user_id` → `users.id` | User/listing/community moderation reports. |
| 18 | `chat_messages` | `id` | `sender_id`, `recipient_id` → `users.id` | 1-on-1 private chat text, optional `attachment_url`, `is_read`. |
| 19 | `user_blocks` | `id` | `blocker_id`, `blocked_id` → `users.id` | Unique `(blocker_id, blocked_id)` chat block rules. |
| 20 | `complaints` | `id` | `complainant_id`, `against_user_id` → `users.id` | Exchange-scoped complaints (`tracking_id` unique, category, evidence photo, admin resolution, append-only `status_history` audit trail). |
| 21 | `call_sessions` | `id` | `caller_id`, `callee_id` → `users.id` | WebRTC audio-only SDP/ICE signaling per accepted exchange. |
| 22 | `community_posts` | `id` | `author_id` → `users.id` | Public community updates shared voluntarily by members. |
| 23 | `saved_listings` | `id` | `user_id` → `users.id` | Bookmarked Help/Skill/Resource items; unique `(user_id, listing_type, listing_id)`. |

---

## 2. Safe Migration Instructions (No Data Loss)

1. Always back up `kindlink_db` first:
   ```powershell
   mysqldump -u root -p --databases kindlink_db --single-transaction > kindlink_backup.sql
   ```
2. Keep `spring.jpa.hibernate.ddl-auto=update` in `backend/src/main/resources/application.properties`. Never use `create` or `create-drop` on production or populated databases.
3. On startup, `DataInitializer` backfills nullable/legacy fields (such as `skills.teaching_mode`, `resource_listings.resource_status`) without touching existing balances, users, or completed transactions.
