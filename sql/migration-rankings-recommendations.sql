USE courseshare;

CREATE TABLE IF NOT EXISTS cms_resource_daily_metric (
    resource_id BIGINT UNSIGNED NOT NULL,
    metric_date DATE NOT NULL,
    view_count BIGINT UNSIGNED NOT NULL DEFAULT 0,
    download_count BIGINT UNSIGNED NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (resource_id, metric_date),
    KEY idx_daily_metric_date (metric_date, resource_id),
    CONSTRAINT fk_daily_metric_resource FOREIGN KEY (resource_id) REFERENCES cms_article (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS cms_resource_embedding (
    resource_id BIGINT UNSIGNED NOT NULL,
    content_hash CHAR(64) NOT NULL,
    embedding_model VARCHAR(100) NOT NULL,
    dimensions INT UNSIGNED NOT NULL,
    qdrant_collection VARCHAR(100) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    error_message VARCHAR(500) NULL,
    last_attempt_at DATETIME(3) NULL,
    synced_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (resource_id),
    KEY idx_embedding_status (status, updated_at),
    KEY idx_embedding_model (embedding_model, dimensions),
    CONSTRAINT fk_embedding_resource FOREIGN KEY (resource_id) REFERENCES cms_article (id) ON DELETE CASCADE,
    CONSTRAINT chk_embedding_status CHECK (status IN ('PENDING', 'SYNCED', 'FAILED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

INSERT INTO sys_permission (
    id,
    code,
    name,
    module,
    http_method,
    path,
    description,
    status
) VALUES (
    17,
    'recommendation:rebuild',
    '重建推荐向量',
    'recommendation',
    'POST',
    '/api/admin/recommendations/rebuild-embeddings',
    '重建资源的 Embeddings 与 Qdrant 索引',
    1
)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    module = VALUES(module),
    http_method = VALUES(http_method),
    path = VALUES(path),
    description = VALUES(description),
    status = VALUES(status);

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
INNER JOIN sys_permission p ON p.code = 'recommendation:rebuild'
WHERE r.code = 'ADMIN';
