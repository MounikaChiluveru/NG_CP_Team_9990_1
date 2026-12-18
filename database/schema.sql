-- KindLink MySQL Database Schema Reference
-- Note: Spring Boot JPA (ddl-auto=update) also creates and updates tables automatically.
-- Run this script in MySQL Workbench if you want to initialize the database manually first.

CREATE DATABASE IF NOT EXISTS kindlink_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE kindlink_db;

CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id),
    INDEX idx_users_email (email),
    INDEX idx_users_active (active)
);

CREATE TABLE IF NOT EXISTS user_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    bio VARCHAR(600),
    location VARCHAR(120),
    phone VARCHAR(30),
    avatar_url VARCHAR(255),
    username VARCHAR(60) UNIQUE,
    languages VARCHAR(255),
    skills_can_teach VARCHAR(500),
    availability VARCHAR(200),
    experience VARCHAR(255),
    portfolio_summary VARCHAR(1000),
    certificate_url VARCHAR(255),
    volunteer_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    skills_wanted VARCHAR(500),
    average_rating DOUBLE NOT NULL DEFAULT 0.0,
    total_reviews INT NOT NULL DEFAULT 0,
    completed_contributions INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    module_type VARCHAR(30) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_category_name_module (name, module_type)
);

CREATE TABLE IF NOT EXISTS credit_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_key VARCHAR(60) NOT NULL UNIQUE,
    label VARCHAR(120) NOT NULL,
    credit_amount INT NOT NULL,
    description VARCHAR(255),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS credit_wallets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    balance INT NOT NULL DEFAULT 25,
    total_earned INT NOT NULL DEFAULT 25,
    total_spent INT NOT NULL DEFAULT 0,
    version BIGINT DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_wallet_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS credit_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    transaction_type VARCHAR(30) NOT NULL,
    amount INT NOT NULL,
    balance_after INT NOT NULL,
    description VARCHAR(255) NOT NULL,
    reference_type VARCHAR(40) NOT NULL,
    reference_id BIGINT NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tx_wallet FOREIGN KEY (wallet_id) REFERENCES credit_wallets(id) ON DELETE CASCADE,
    INDEX idx_tx_wallet_created (wallet_id, created_at)
);

CREATE TABLE IF NOT EXISTS help_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requester_id BIGINT NOT NULL,
    assigned_volunteer_id BIGINT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(80) NOT NULL,
    location VARCHAR(120) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING_REVIEW',
    admin_decision VARCHAR(20),
    rejection_reason VARCHAR(500),
    reviewed_by_id BIGINT NULL,
    reviewed_at TIMESTAMP NULL,
    credit_cost INT NOT NULL DEFAULT 5,
    credit_reward INT NOT NULL DEFAULT 10,
    requester_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    volunteer_marked_done BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_help_requester FOREIGN KEY (requester_id) REFERENCES users(id),
    CONSTRAINT fk_help_volunteer FOREIGN KEY (assigned_volunteer_id) REFERENCES users(id),
    CONSTRAINT fk_help_reviewer FOREIGN KEY (reviewed_by_id) REFERENCES users(id),
    INDEX idx_help_status (status),
    INDEX idx_help_category (category)
);

CREATE TABLE IF NOT EXISTS volunteer_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    help_request_id BIGINT NOT NULL,
    volunteer_id BIGINT NOT NULL,
    message VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_app_request FOREIGN KEY (help_request_id) REFERENCES help_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_volunteer FOREIGN KEY (volunteer_id) REFERENCES users(id),
    UNIQUE KEY uk_request_volunteer (help_request_id, volunteer_id)
);

CREATE TABLE IF NOT EXISTS skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    teacher_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    proficiency_level VARCHAR(30) NOT NULL,
    description TEXT NOT NULL,
    skills_wanted_in_return VARCHAR(255),
    availability VARCHAR(120),
    teaching_mode VARCHAR(20) NOT NULL DEFAULT 'BOTH',
    teaching_language VARCHAR(80) DEFAULT 'English',
    session_duration VARCHAR(60) DEFAULT '60 mins',
    video_title VARCHAR(140),
    video_url VARCHAR(255),
    video_thumbnail_url VARCHAR(255),
    video_visible BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_skill_teacher FOREIGN KEY (teacher_id) REFERENCES users(id),
    INDEX idx_skill_category (category)
);

CREATE TABLE IF NOT EXISTS skill_exchange_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    skill_id BIGINT NOT NULL,
    learner_id BIGINT NOT NULL,
    offered_skill_note VARCHAR(255),
    message VARCHAR(500),
    scheduled_date VARCHAR(60),
    preferred_mode VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
    credit_cost INT NOT NULL DEFAULT 10,
    credit_reward INT NOT NULL DEFAULT 15,
    learner_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    teacher_marked_done BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_skill_req_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE,
    CONSTRAINT fk_skill_req_learner FOREIGN KEY (learner_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS resource_listings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    title VARCHAR(140) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(80) NOT NULL,
    item_condition VARCHAR(30) NOT NULL,
    location VARCHAR(120) NOT NULL,
    image_url VARCHAR(255),
    borrowing_duration_days INT DEFAULT 7,
    special_instructions VARCHAR(500),
    resource_status VARCHAR(25) DEFAULT 'AVAILABLE',
    available BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_res_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    INDEX idx_res_category (category),
    INDEX idx_res_available (available)
);

CREATE TABLE IF NOT EXISTS resource_images (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resource_id BIGINT NOT NULL,
    image_url VARCHAR(255) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_res_img_res FOREIGN KEY (resource_id) REFERENCES resource_listings(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS borrowing_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resource_id BIGINT NOT NULL,
    borrower_id BIGINT NOT NULL,
    message VARCHAR(500),
    expected_return_date DATE NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
    credit_cost INT NOT NULL DEFAULT 5,
    credit_reward INT NOT NULL DEFAULT 10,
    borrower_returned BOOLEAN NOT NULL DEFAULT FALSE,
    owner_confirmed_return BOOLEAN NOT NULL DEFAULT FALSE,
    pre_lend_condition VARCHAR(30),
    handover_condition_note VARCHAR(400),
    owner_handover_confirmed BOOLEAN DEFAULT FALSE,
    borrower_handover_confirmed BOOLEAN DEFAULT FALSE,
    handed_over_at TIMESTAMP NULL,
    return_condition_note VARCHAR(400),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    returned_at TIMESTAMP NULL,
    CONSTRAINT fk_borrow_resource FOREIGN KEY (resource_id) REFERENCES resource_listings(id) ON DELETE CASCADE,
    CONSTRAINT fk_borrow_user FOREIGN KEY (borrower_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(140) NOT NULL,
    message VARCHAR(400) NOT NULL,
    notification_type VARCHAR(40) NOT NULL,
    reference_type VARCHAR(40),
    reference_id BIGINT,
    actor_avatar_url VARCHAR(255),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notif_user_read (user_id, is_read)
);

CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reviewer_id BIGINT NOT NULL,
    target_user_id BIGINT NOT NULL,
    exchange_type VARCHAR(30) NOT NULL,
    exchange_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(600),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rev_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(id),
    CONSTRAINT fk_rev_target FOREIGN KEY (target_user_id) REFERENCES users(id),
    UNIQUE KEY uk_review_once (reviewer_id, exchange_type, exchange_id)
);

CREATE TABLE IF NOT EXISTS reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id BIGINT NOT NULL,
    reported_user_id BIGINT NULL,
    target_type VARCHAR(40) NOT NULL,
    target_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'OPEN',
    admin_note VARCHAR(400),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL,
    CONSTRAINT fk_rep_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_rep_reported FOREIGN KEY (reported_user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    content VARCHAR(1500),
    attachment_url VARCHAR(255),
    context_type VARCHAR(40),
    context_id BIGINT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_sender FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_recipient FOREIGN KEY (recipient_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_chat_pair_created (sender_id, recipient_id, created_at),
    INDEX idx_chat_recipient_read (recipient_id, is_read)
);

CREATE TABLE IF NOT EXISTS user_blocks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    blocker_id BIGINT NOT NULL,
    blocked_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_block_blocker FOREIGN KEY (blocker_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_block_blocked FOREIGN KEY (blocked_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_blocker_blocked (blocker_id, blocked_id)
);

CREATE TABLE IF NOT EXISTS complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tracking_id VARCHAR(40) NOT NULL UNIQUE,
    complainant_id BIGINT NOT NULL,
    against_user_id BIGINT NULL,
    exchange_type VARCHAR(30) NOT NULL,
    exchange_id BIGINT NOT NULL,
    category VARCHAR(60) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    evidence_url VARCHAR(255),
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
    admin_note VARCHAR(600),
    status_history TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL,
    CONSTRAINT fk_cmp_complainant FOREIGN KEY (complainant_id) REFERENCES users(id),
    CONSTRAINT fk_cmp_against FOREIGN KEY (against_user_id) REFERENCES users(id),
    INDEX idx_complaint_user (complainant_id),
    INDEX idx_complaint_status (status)
);

CREATE TABLE IF NOT EXISTS call_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    caller_id BIGINT NOT NULL,
    callee_id BIGINT NOT NULL,
    exchange_type VARCHAR(30) NOT NULL,
    exchange_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RINGING',
    offer_sdp TEXT,
    answer_sdp TEXT,
    caller_ice TEXT,
    callee_ice TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP NULL,
    CONSTRAINT fk_call_caller FOREIGN KEY (caller_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_call_callee FOREIGN KEY (callee_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_call_callee_status (callee_id, status)
);

CREATE TABLE IF NOT EXISTS community_posts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'COMMUNITY_STORY',
    title VARCHAR(140) NOT NULL,
    content VARCHAR(1000) NOT NULL,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_post_author FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS saved_listings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    listing_type VARCHAR(30) NOT NULL,
    listing_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_saved_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_saved_listing (user_id, listing_type, listing_id)
);
