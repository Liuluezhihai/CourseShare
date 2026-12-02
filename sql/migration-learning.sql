USE courseshare;

CREATE TABLE IF NOT EXISTS user_resource_learning (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    resource_id BIGINT UNSIGNED NOT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    learning_seconds BIGINT UNSIGNED NOT NULL DEFAULT 0,
    note MEDIUMTEXT NULL,
    last_studied_at DATETIME(3) NULL,
    completed_at DATETIME(3) NULL,
    version INT UNSIGNED NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_learning_user_resource (user_id, resource_id),
    KEY idx_learning_user_status (user_id, status, updated_at),
    KEY idx_learning_user_recent (user_id, last_studied_at),
    CONSTRAINT fk_learning_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_learning_resource FOREIGN KEY (resource_id) REFERENCES cms_article (id) ON DELETE CASCADE,
    CONSTRAINT chk_learning_status CHECK (status IN (1, 2, 3))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS learning_plan (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    name VARCHAR(100) NOT NULL,
    target_date DATE NULL,
    status TINYINT NOT NULL DEFAULT 1,
    version INT UNSIGNED NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_plan_user_status (user_id, status, updated_at),
    KEY idx_plan_user_target (user_id, target_date),
    CONSTRAINT fk_plan_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT chk_plan_status CHECK (status IN (1, 2, 3))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS learning_plan_item (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    plan_id BIGINT UNSIGNED NOT NULL,
    resource_id BIGINT UNSIGNED NOT NULL,
    resource_title_snapshot VARCHAR(200) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    completed TINYINT NOT NULL DEFAULT 0,
    completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_plan_item_resource (plan_id, resource_id),
    KEY idx_plan_item_order (plan_id, sort_order),
    CONSTRAINT fk_plan_item_plan FOREIGN KEY (plan_id) REFERENCES learning_plan (id) ON DELETE CASCADE,
    CONSTRAINT fk_plan_item_resource FOREIGN KEY (resource_id) REFERENCES cms_article (id) ON DELETE RESTRICT,
    CONSTRAINT chk_plan_item_sort CHECK (sort_order >= 0),
    CONSTRAINT chk_plan_item_completed CHECK (completed IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS user_resource_activity (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    resource_id BIGINT UNSIGNED NOT NULL,
    action_type VARCHAR(20) NOT NULL,
    activity_date DATE NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_daily (user_id, resource_id, action_type, activity_date),
    KEY idx_activity_user_recent (user_id, created_at),
    KEY idx_activity_resource_recent (resource_id, created_at),
    CONSTRAINT fk_activity_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_resource FOREIGN KEY (resource_id) REFERENCES cms_article (id) ON DELETE CASCADE,
    CONSTRAINT chk_activity_type CHECK (
        action_type IN ('VIEW', 'DOWNLOAD', 'FAVORITE', 'ADD_TO_PLAN', 'COMPLETE')
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
