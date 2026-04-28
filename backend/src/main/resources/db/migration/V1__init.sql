-- ===== user_account =====
CREATE TABLE user_account (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    email         VARCHAR(128) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    status        VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    role          VARCHAR(16)  NOT NULL DEFAULT 'USER',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== user_profile =====
CREATE TABLE user_profile (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL UNIQUE,
    full_name  VARCHAR(128),
    avatar     VARCHAR(255),
    phone      VARCHAR(32),
    bio        VARCHAR(512),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES user_account(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== user_login (login history) =====
CREATE TABLE user_login (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    login_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ip         VARCHAR(64),
    user_agent VARCHAR(512),
    success    TINYINT(1)   NOT NULL DEFAULT 1,
    token_id   VARCHAR(64),
    INDEX idx_login_user (user_id),
    INDEX idx_login_time (login_time),
    CONSTRAINT fk_login_user FOREIGN KEY (user_id) REFERENCES user_account(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== task (sample CRUD entity) =====
CREATE TABLE task (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    status      VARCHAR(16)  NOT NULL DEFAULT 'TODO',
    assignee_id BIGINT,
    due_date    DATE,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_task_status (status),
    INDEX idx_task_assignee (assignee_id),
    CONSTRAINT fk_task_assignee FOREIGN KEY (assignee_id) REFERENCES user_account(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== seed: admin / admin123 (BCrypt hash below) =====
INSERT INTO user_account (username, email, password_hash, status, role)
VALUES ('admin', 'admin@example.com',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5nVlqWgS5eOQGE0a8JY3g7s0WxDUK',
        'ACTIVE', 'ADMIN');

INSERT INTO user_profile (user_id, full_name, bio)
VALUES ((SELECT id FROM user_account WHERE username='admin'),
        'Administrator', 'Default admin account. Change the password after first login.');

INSERT INTO task (title, description, status, assignee_id, due_date)
VALUES
 ('Welcome task', 'This is a sample task. Edit or delete it.', 'TODO',
  (SELECT id FROM user_account WHERE username='admin'), CURRENT_DATE + INTERVAL 7 DAY),
 ('Try the agent chat', 'Open the Agent Chat page and say hello.', 'DOING',
  (SELECT id FROM user_account WHERE username='admin'), CURRENT_DATE + INTERVAL 3 DAY);
