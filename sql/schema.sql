-- =============================================================================
-- SkillSwap - Student Skill Exchange Platform
-- MySQL Database Schema (6 Normalized Tables)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS skillswap_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE skillswap_db;

-- 1. Students Table
CREATE TABLE IF NOT EXISTS students (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id   VARCHAR(32)  NOT NULL UNIQUE,
    name         VARCHAR(120) NOT NULL,
    email        VARCHAR(150) NOT NULL UNIQUE,
    password     VARCHAR(255) NOT NULL,
    department   VARCHAR(100) NOT NULL,
    semester     INT          NOT NULL,
    description  TEXT,
    avg_rating   DOUBLE       NOT NULL DEFAULT 0.0,
    review_count INT          NOT NULL DEFAULT 0,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (semester BETWEEN 1 AND 8),
    CHECK (avg_rating BETWEEN 0.0 AND 5.0)
);

-- 2. Skills Catalogue Table
CREATE TABLE IF NOT EXISTS skills (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    skill_name  VARCHAR(100) NOT NULL UNIQUE,
    category    VARCHAR(60)  NOT NULL DEFAULT 'General',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Student-Skills Join Table (TEACH vs LEARN)
CREATE TABLE IF NOT EXISTS student_skills (
    student_db_id BIGINT NOT NULL,
    skill_id      BIGINT NOT NULL,
    skill_type    ENUM('TEACH', 'LEARN') NOT NULL,
    PRIMARY KEY (student_db_id, skill_id, skill_type),
    CONSTRAINT fk_ss_student FOREIGN KEY (student_db_id)
        REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_ss_skill FOREIGN KEY (skill_id)
        REFERENCES skills(id) ON DELETE CASCADE
);

-- 4. Exchange Requests Table
CREATE TABLE IF NOT EXISTS exchange_requests (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id          BIGINT NOT NULL,
    receiver_id        BIGINT NOT NULL,
    offered_skill_id   BIGINT NOT NULL,
    requested_skill_id BIGINT NOT NULL,
    message            TEXT,
    status             ENUM('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'COMPLETED')
                       NOT NULL DEFAULT 'PENDING',
    priority_level     INT NOT NULL DEFAULT 1,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_req_sender    FOREIGN KEY (sender_id)          REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_req_receiver  FOREIGN KEY (receiver_id)        REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_req_offered   FOREIGN KEY (offered_skill_id)   REFERENCES skills(id)   ON DELETE CASCADE,
    CONSTRAINT fk_req_requested FOREIGN KEY (requested_skill_id) REFERENCES skills(id)   ON DELETE CASCADE,
    CONSTRAINT chk_not_self     CHECK (sender_id <> receiver_id)
);

-- 5. Exchange Sessions Table (Scheduled after request acceptance)
CREATE TABLE IF NOT EXISTS exchange_sessions (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    exchange_request_id BIGINT       NOT NULL UNIQUE,
    mentor_id           BIGINT       NOT NULL,
    learner_id          BIGINT       NOT NULL,
    skill_id            BIGINT       NOT NULL,
    topic               VARCHAR(200) NOT NULL,
    scheduled_time      VARCHAR(80)  NOT NULL,
    duration_minutes    INT          NOT NULL DEFAULT 60,
    meeting_mode        VARCHAR(80)  NOT NULL DEFAULT 'Campus Library / Online',
    notes               TEXT,
    status              ENUM('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')
                        NOT NULL DEFAULT 'SCHEDULED',
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sess_req     FOREIGN KEY (exchange_request_id) REFERENCES exchange_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_sess_mentor  FOREIGN KEY (mentor_id)           REFERENCES students(id)          ON DELETE CASCADE,
    CONSTRAINT fk_sess_learner FOREIGN KEY (learner_id)          REFERENCES students(id)          ON DELETE CASCADE,
    CONSTRAINT fk_sess_skill   FOREIGN KEY (skill_id)            REFERENCES skills(id)            ON DELETE CASCADE
);

-- 6. Feedback & Ratings Table
CREATE TABLE IF NOT EXISTS feedback (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    exchange_request_id BIGINT NOT NULL,
    reviewer_id         BIGINT NOT NULL,
    reviewed_student_id BIGINT NOT NULL,
    teaching_rating     INT    NOT NULL,
    overall_rating      INT    NOT NULL,
    comment             TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_feedback_once (exchange_request_id, reviewer_id),
    CONSTRAINT fk_fb_req      FOREIGN KEY (exchange_request_id) REFERENCES exchange_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_fb_reviewer FOREIGN KEY (reviewer_id)         REFERENCES students(id)          ON DELETE CASCADE,
    CONSTRAINT fk_fb_reviewed FOREIGN KEY (reviewed_student_id) REFERENCES students(id)          ON DELETE CASCADE,
    CONSTRAINT chk_teaching_r CHECK (teaching_rating BETWEEN 1 AND 5),
    CONSTRAINT chk_overall_r  CHECK (overall_rating  BETWEEN 1 AND 5)
);

