USE courseshare;

START TRANSACTION;

-- 20 users: creator01..creator10 also receive AUTHOR; learner01..learner10 are learners.
INSERT INTO sys_user (
    id, username, password_hash, nickname, email, status, created_at, updated_at, deleted
) VALUES
    (6,  'creator01', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '林澈',  'creator01@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 120 DAY), CURRENT_TIMESTAMP(3), 0),
    (7,  'creator02', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '周宁',  'creator02@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 115 DAY), CURRENT_TIMESTAMP(3), 0),
    (8,  'creator03', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '许言',  'creator03@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 110 DAY), CURRENT_TIMESTAMP(3), 0),
    (9,  'creator04', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '沈舟',  'creator04@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 105 DAY), CURRENT_TIMESTAMP(3), 0),
    (10, 'creator05', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '顾远',  'creator05@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 100 DAY), CURRENT_TIMESTAMP(3), 0),
    (11, 'creator06', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '程微',  'creator06@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 95 DAY), CURRENT_TIMESTAMP(3), 0),
    (12, 'creator07', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '陆遥',  'creator07@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 90 DAY), CURRENT_TIMESTAMP(3), 0),
    (13, 'creator08', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '唐序',  'creator08@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 85 DAY), CURRENT_TIMESTAMP(3), 0),
    (14, 'creator09', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '韩青',  'creator09@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 80 DAY), CURRENT_TIMESTAMP(3), 0),
    (15, 'creator10', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '叶川',  'creator10@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 75 DAY), CURRENT_TIMESTAMP(3), 0),
    (16, 'learner01', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '陈雨',  'learner01@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 68 DAY), CURRENT_TIMESTAMP(3), 0),
    (17, 'learner02', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '苏禾',  'learner02@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 63 DAY), CURRENT_TIMESTAMP(3), 0),
    (18, 'learner03', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '吴桐',  'learner03@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 58 DAY), CURRENT_TIMESTAMP(3), 0),
    (19, 'learner04', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '郑南',  'learner04@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 53 DAY), CURRENT_TIMESTAMP(3), 0),
    (20, 'learner05', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '何夕',  'learner05@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 48 DAY), CURRENT_TIMESTAMP(3), 0),
    (21, 'learner06', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '孟川',  'learner06@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 43 DAY), CURRENT_TIMESTAMP(3), 0),
    (22, 'learner07', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '罗星',  'learner07@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 38 DAY), CURRENT_TIMESTAMP(3), 0),
    (23, 'learner08', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '夏然',  'learner08@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 33 DAY), CURRENT_TIMESTAMP(3), 0),
    (24, 'learner09', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '秦墨',  'learner09@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 28 DAY), CURRENT_TIMESTAMP(3), 0),
    (25, 'learner10', '$2a$10$Kgh4nvqquOnxS/lqZZQ6DeJCbbVRvHlohTYNDNNh1y8rd/T73LNiy', '孟夏',  'learner10@courseshare.local', 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 23 DAY), CURRENT_TIMESTAMP(3), 0)
ON DUPLICATE KEY UPDATE
    nickname = VALUES(nickname),
    email = VALUES(email),
    status = VALUES(status),
    deleted = VALUES(deleted),
    updated_at = CURRENT_TIMESTAMP(3);

INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT id, 1 FROM sys_user WHERE id BETWEEN 6 AND 25;

INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT id, 2 FROM sys_user WHERE id BETWEEN 6 AND 15;

DROP TEMPORARY TABLE IF EXISTS tmp_demo_resource;
CREATE TEMPORARY TABLE tmp_demo_resource (
    id BIGINT UNSIGNED PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    category_id BIGINT UNSIGNED NOT NULL,
    author_id BIGINT UNSIGNED NOT NULL,
    status TINYINT NOT NULL,
    seq INT NOT NULL
);

INSERT INTO tmp_demo_resource (id, title, summary, category_id, author_id, status, seq) VALUES
    (10, 'Java 泛型与类型擦除实践', '理解泛型边界、通配符和类型擦除，避免集合转换中的运行时问题。', 5, 6, 2, 1),
    (11, 'JVM 类加载机制与双亲委派', '从加载、链接到初始化，分析类加载器协作与常见冲突。', 5, 7, 2, 2),
    (12, 'Java Stream 数据处理与性能边界', '掌握 Stream 的惰性执行、短路操作和并行流适用条件。', 5, 8, 2, 3),
    (13, 'Spring Bean 生命周期完整梳理', '梳理实例化、依赖注入、初始化、代理和应用关闭阶段。', 6, 9, 2, 4),
    (14, 'Spring 事务传播行为实战', '通过嵌套调用案例理解 REQUIRED、REQUIRES_NEW 和事务边界。', 6, 10, 2, 5),
    (15, 'Spring Security 会话与权限校验', '设计登录会话、角色权限和接口级授权校验。', 6, 11, 2, 6),
    (16, 'MySQL 执行计划逐列解读', '从 type、key、rows 和 Extra 判断查询瓶颈。', 8, 12, 2, 7),
    (17, 'MySQL 事务隔离级别与异常', '分析脏读、不可重复读、幻读和 MVCC 可见性。', 8, 13, 2, 8),
    (18, 'MySQL 行锁、间隙锁与死锁排查', '理解 InnoDB 锁粒度并建立稳定的死锁排查流程。', 8, 14, 2, 9),
    (19, 'Vue 3 组件通信模式选择', '比较 props、emits、provide/inject 和 Pinia 的适用场景。', 7, 15, 2, 10),
    (20, 'Vue Router 鉴权与路由守卫', '实现登录校验、权限路由和未授权跳转。', 7, 6, 2, 11),
    (21, 'Vite 构建性能优化清单', '从依赖预构建、代码分割和产物分析降低构建与加载成本。', 3, 7, 2, 12),
    (22, 'TypeScript 类型守卫与边界建模', '使用联合类型、判别字段和类型守卫减少运行时错误。', 3, 8, 2, 13),
    (23, 'Docker 多阶段构建 Java WAR', '通过多阶段镜像减少运行体积并规范配置注入。', 4, 9, 2, 14),
    (24, 'Tomcat 线程池与连接参数调优', '理解 maxThreads、acceptCount 和连接超时的关系。', 4, 10, 2, 15),
    (25, 'Redis 缓存穿透与热点键治理', '处理空值缓存、互斥重建和热点键过期问题。', 2, 11, 2, 16),
    (26, 'REST API 资源建模与错误码设计', '建立稳定的 URL、HTTP 状态码和统一错误响应。', 4, 12, 2, 17),
    (27, 'MyBatis 动态 SQL 与分页实践', '安全组织动态条件、批量更新和分页查询。', 6, 13, 2, 18),
    (28, 'JUnit 与 Mockito 服务层测试', '用最小依赖验证服务状态机、异常和边界条件。', 5, 14, 2, 19),
    (29, 'Web 系统性能压测入门', '设计压测场景并正确理解吞吐量、延迟和错误率。', 4, 15, 2, 20),
    (30, '前后端统一响应与异常处理', '设计可追踪的响应结构和用户可理解的错误信息。', 3, 6, 2, 21),
    (31, '数据库索引选择性与统计信息', '用真实数据分布判断索引收益和统计信息偏差。', 8, 7, 2, 22),
    (32, 'Java 集合框架常见陷阱', '比较 List、Set、Map 的复杂度、顺序和并发特性。', 5, 8, 2, 23),
    (33, 'Spring AOP 代理与切面顺序', '理解 JDK/CGLIB 代理、切点匹配和通知执行顺序。', 6, 9, 2, 24),
    (34, 'Vue 表单状态与自动保存', '设计表单校验、脏状态、版本冲突和防抖自动保存。', 7, 10, 2, 25),
    (35, 'Kubernetes 应用部署基础', '认识 Pod、Deployment、Service 和配置挂载。', 4, 11, 1, 26),
    (36, '服务网格流量治理入门', '了解超时、重试、熔断和灰度流量控制。', 4, 12, 1, 27),
    (37, 'WebSocket 实时通知设计', '设计连接管理、消息格式、断线重连和鉴权。', 3, 13, 1, 28),
    (38, '数据库迁移脚本安全实践', '通过幂等、校验和备份降低结构迁移风险。', 8, 14, 1, 29),
    (39, 'AI 应用中的提示词安全边界', '识别提示词注入、数据隔离和输出校验风险。', 4, 15, 1, 30);

INSERT INTO cms_article (
    id, title, summary, content, category_id, author_id, status,
    audit_by, audit_at, audit_remark, published_at,
    view_count, download_count, version, created_at, updated_at, deleted
)
SELECT
    r.id,
    r.title,
    r.summary,
    CONCAT(
        '# ', r.title, '\n\n',
        '## 导读\n\n', r.summary,
        '\n\n## 学习目标\n\n',
        '完成本文阅读后，应能解释核心概念、识别常见错误，并能够在一个小型项目中完成实践。建议先阅读概念部分，再运行示例，最后用自己的语言整理一份复习提纲。',
        '\n\n## 核心内容\n\n',
        CASE r.category_id
            WHEN 5 THEN '本文从 Java 语言模型出发，讨论对象生命周期、类型系统、集合选择和错误处理。示例重点关注边界输入、复杂度以及调试时如何缩小问题范围。'
            WHEN 6 THEN '本文围绕 Spring 容器、代理、事务和 Web 请求链路展开。阅读时要注意框架生成的代理对象与原始对象之间的区别，并明确事务边界位于哪一层。'
            WHEN 7 THEN '本文从组件状态、响应式依赖和渲染流程分析前端设计。优先保证数据流单向清晰，再考虑性能优化和组件复用。'
            WHEN 8 THEN '本文从 MySQL 的执行、索引和锁机制解释数据库行为。排查问题时先获取执行计划与真实数据规模，不要只根据 SQL 外观猜测。'
            WHEN 3 THEN '本文关注浏览器、构建工具和类型系统之间的协作。复杂页面应拆分状态所有权，并对用户输入和第三方内容进行安全处理。'
            WHEN 4 THEN '本文讨论部署单元、运行配置和故障排查。先确认进程、端口和依赖，再沿日志与请求 ID 定位具体失败阶段。'
            WHEN 2 THEN '本文围绕数据一致性、缓存策略和恢复能力展开。缓存属于可重建数据，任何缓存故障都不应破坏业务事实来源。'
            ELSE '本文通过概念、示例和检查清单建立可复用的工程方法。重点不是记住结论，而是理解为什么在当前约束下选择该方案。'
        END,
        '\n\n## 实践步骤\n\n',
        '1. 准备最小可复现环境，记录版本和关键配置。\n',
        '2. 先验证正常路径，再分别验证空数据、边界值和失败路径。\n',
        '3. 使用日志和请求 ID 观察执行顺序，不要只看最终错误。\n',
        '4. 将修复前后的指标或行为记录下来，形成可回归的验证用例。\n',
        '\n## 常见误区\n\n',
        '- 只修改表面结果，没有定位真正失败的数据或状态。\n',
        '- 忽略并发、版本冲突和超时，导致测试环境正常而生产异常。\n',
        '- 把外部服务的临时故障直接扩散为整个业务不可用。\n',
        '- 没有限制输入长度和执行成本，形成潜在资源消耗风险。\n',
        '\n## 自测问题\n\n',
        '1. 这个方案解决的核心问题是什么？\n',
        '2. 哪些条件变化后，当前方案需要重新评估？\n',
        '3. 如何判断失败发生在输入、业务状态还是外部依赖？\n',
        '4. 如果数据量增长十倍，最先出现的瓶颈在哪里？\n',
        '\n## 小结\n\n',
        '围绕明确边界建立实现与验证闭环。先保证正确性和可恢复性，再根据真实指标做性能优化。'
    ),
    r.category_id,
    r.author_id,
    r.status,
    CASE WHEN r.status = 2 THEN 2 ELSE NULL END,
    CASE WHEN r.status = 2 THEN DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL (38 - r.id) DAY) ELSE NULL END,
    CASE WHEN r.status = 2 THEN '' ELSE NULL END,
    CASE WHEN r.status = 2 THEN DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL (38 - r.id) DAY) ELSE NULL END,
    42 + r.seq * 13,
    5 + MOD(r.seq * 7, 43),
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL (45 - r.seq) DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL MOD(r.seq, 6) DAY),
    0
FROM tmp_demo_resource r
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    summary = VALUES(summary),
    content = VALUES(content),
    category_id = VALUES(category_id),
    author_id = VALUES(author_id),
    status = VALUES(status),
    audit_by = VALUES(audit_by),
    audit_at = VALUES(audit_at),
    audit_remark = VALUES(audit_remark),
    published_at = VALUES(published_at),
    view_count = VALUES(view_count),
    download_count = VALUES(download_count),
    updated_at = VALUES(updated_at),
    deleted = 0;

-- Ensure every existing resource has between 2 and 8 distinct reviews.
DROP TEMPORARY TABLE IF EXISTS tmp_review_counts;
CREATE TEMPORARY TABLE tmp_review_counts AS
SELECT
    a.id AS resource_id,
    a.author_id,
    2 + MOD(a.id, 7) AS target_count,
    COUNT(r.id) AS existing_count
FROM cms_article a
LEFT JOIN cms_resource_review r ON r.resource_id = a.id
WHERE a.deleted = 0
GROUP BY a.id, a.author_id;

INSERT IGNORE INTO cms_resource_review (
    resource_id, user_id, score, content, status, like_count, created_at, updated_at
)
SELECT
    plan.resource_id,
    plan.user_id,
    2 + MOD(plan.resource_id + plan.user_id, 4),
    CASE MOD(plan.resource_id + plan.user_id, 6)
        WHEN 0 THEN '结构清楚，示例和边界说明比较完整。'
        WHEN 1 THEN '适合复习，读完能快速建立整体框架。'
        WHEN 2 THEN '内容实用，希望后续增加更多失败案例分析。'
        WHEN 3 THEN '章节安排合理，重点部分值得反复阅读。'
        WHEN 4 THEN '示例可操作，解决了我之前的几个疑问。'
        ELSE '整体质量不错，部分概念可以再补充图示。'
    END,
    1,
    MOD(plan.resource_id * plan.user_id, 18),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL MOD(plan.resource_id * 3 + plan.user_id, 60) DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL MOD(plan.resource_id + plan.user_id, 20) DAY)
FROM (
    SELECT
        c.resource_id,
        u.id AS user_id,
        c.existing_count,
        c.target_count,
        ROW_NUMBER() OVER (
            PARTITION BY c.resource_id
            ORDER BY MOD(c.resource_id * 31 + u.id, 97), u.id
        ) AS candidate_rank
    FROM tmp_review_counts c
    INNER JOIN sys_user u
        ON u.id <> c.author_id
       AND u.status = 1
       AND u.deleted = 0
    LEFT JOIN cms_resource_review existing
        ON existing.resource_id = c.resource_id
       AND existing.user_id = u.id
    WHERE existing.user_id IS NULL
) plan
WHERE plan.candidate_rank <= GREATEST(0, plan.target_count - plan.existing_count);

-- Popularity data for rankings.
INSERT IGNORE INTO cms_resource_favorite (user_id, resource_id, created_at)
SELECT u.id, a.id, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL MOD(a.id + u.id, 35) DAY)
FROM cms_article a
INNER JOIN sys_user u ON u.id BETWEEN 4 AND 25
WHERE a.status = 2
  AND a.deleted = 0
  AND MOD(a.id * 7 + u.id, 23) = 0;

INSERT IGNORE INTO cms_resource_favorite (user_id, resource_id, created_at)
SELECT 5, id, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL MOD(id, 12) DAY)
FROM cms_article
WHERE id IN (10, 13, 16, 19, 24, 27, 31)
  AND status = 2
  AND deleted = 0;

DROP TEMPORARY TABLE IF EXISTS tmp_days;
CREATE TEMPORARY TABLE tmp_days (day_offset INT PRIMARY KEY);
INSERT INTO tmp_days (day_offset)
WITH RECURSIVE days AS (
    SELECT 0 AS day_offset
    UNION ALL
    SELECT day_offset + 1 FROM days WHERE day_offset < 29
)
SELECT day_offset FROM days;

INSERT INTO cms_resource_daily_metric (
    resource_id, metric_date, view_count, download_count, created_at, updated_at
)
SELECT
    a.id,
    DATE_SUB(CURRENT_DATE, INTERVAL d.day_offset DAY),
    2 + MOD(a.id * 9 + d.day_offset * 5, 37),
    MOD(a.id * 3 + d.day_offset * 7, 11),
    CURRENT_TIMESTAMP(3),
    CURRENT_TIMESTAMP(3)
FROM cms_article a
CROSS JOIN tmp_days d
WHERE a.status = 2
  AND a.deleted = 0
  AND a.id BETWEEN 10 AND 34
ON DUPLICATE KEY UPDATE
    view_count = GREATEST(cms_resource_daily_metric.view_count, VALUES(view_count)),
    download_count = GREATEST(cms_resource_daily_metric.download_count, VALUES(download_count)),
    updated_at = CURRENT_TIMESTAMP(3);

-- lisi learning records.
INSERT INTO user_resource_learning (
    user_id, resource_id, status, learning_seconds, note,
    last_studied_at, completed_at, version, created_at, updated_at
) VALUES
    (5, 10, 2, 1860, '# Java 泛型笔记\n\n重点复习类型擦除和通配符边界。', DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY), NULL, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 8 DAY), CURRENT_TIMESTAMP(3)),
    (5, 11, 1, 0, '准备从类加载器开始阅读。', NULL, NULL, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 7 DAY), CURRENT_TIMESTAMP(3)),
    (5, 12, 3, 4280, '# Stream 总结\n\n惰性执行和短路操作是关键。', DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY), DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY), 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 20 DAY), CURRENT_TIMESTAMP(3)),
    (5, 13, 2, 2450, 'Bean 生命周期与事务代理的关系还需要复习。', DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 2 DAY), NULL, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 15 DAY), CURRENT_TIMESTAMP(3)),
    (5, 14, 1, 0, '计划周末完成事务传播案例。', NULL, NULL, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 3 DAY), CURRENT_TIMESTAMP(3)),
    (5, 15, 3, 3760, '会话与权限校验流程已经整理。', DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 6 DAY), DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 6 DAY), 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 22 DAY), CURRENT_TIMESTAMP(3)),
    (5, 16, 2, 1520, '继续练习执行计划的 type 和 Extra 判断。', DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY), NULL, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 5 DAY), CURRENT_TIMESTAMP(3))
ON DUPLICATE KEY UPDATE
    status = VALUES(status),
    learning_seconds = VALUES(learning_seconds),
    note = VALUES(note),
    last_studied_at = VALUES(last_studied_at),
    completed_at = VALUES(completed_at),
    updated_at = CURRENT_TIMESTAMP(3);

INSERT IGNORE INTO user_resource_activity (
    user_id, resource_id, action_type, activity_date, created_at
)
SELECT 5, 10, 'VIEW', DATE_SUB(CURRENT_DATE, INTERVAL n DAY), DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL n DAY)
FROM (SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4) d
UNION ALL
SELECT 5, 10, 'FAVORITE', CURRENT_DATE, CURRENT_TIMESTAMP(3)
UNION ALL
SELECT 5, 12, 'COMPLETE', DATE_SUB(CURRENT_DATE, INTERVAL 4 DAY), DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY)
UNION ALL
SELECT 5, 13, 'VIEW', DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 2 DAY)
UNION ALL
SELECT 5, 16, 'VIEW', DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY);

INSERT IGNORE INTO user_resource_activity (
    user_id, resource_id, action_type, activity_date, created_at
)
SELECT
    u.id,
    a.id,
    CASE MOD(a.id + u.id, 4)
        WHEN 0 THEN 'VIEW'
        WHEN 1 THEN 'DOWNLOAD'
        WHEN 2 THEN 'FAVORITE'
        ELSE 'VIEW'
    END,
    DATE_SUB(CURRENT_DATE, INTERVAL MOD(a.id + u.id, 28) DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL MOD(a.id + u.id, 28) DAY)
FROM cms_article a
INNER JOIN sys_user u ON u.id BETWEEN 4 AND 25
WHERE a.status = 2
  AND a.deleted = 0
  AND MOD(a.id * 5 + u.id, 19) = 0;

-- lisi plans: one active, one completed.
INSERT INTO learning_plan (
    id, user_id, name, target_date, status, version, created_at, updated_at
) VALUES
    (3, 5, 'Java 与 Spring 进阶计划', DATE_ADD(CURRENT_DATE, INTERVAL 14 DAY), 1, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 7 DAY), CURRENT_TIMESTAMP(3)),
    (4, 5, '数据库基础复习计划', DATE_SUB(CURRENT_DATE, INTERVAL 3 DAY), 2, 0, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 30 DAY), CURRENT_TIMESTAMP(3))
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    target_date = VALUES(target_date),
    status = VALUES(status),
    updated_at = CURRENT_TIMESTAMP(3);

DELETE FROM learning_plan_item WHERE plan_id IN (3, 4);

INSERT INTO learning_plan_item (
    plan_id, resource_id, resource_title_snapshot, sort_order,
    completed, completed_at, created_at, updated_at
)
SELECT 3, a.id, a.title, 0, 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 2 DAY), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 10
UNION ALL
SELECT 3, a.id, a.title, 1, 0, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 11
UNION ALL
SELECT 3, a.id, a.title, 2, 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 12
UNION ALL
SELECT 3, a.id, a.title, 3, 0, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 13
UNION ALL
SELECT 4, a.id, a.title, 0, 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 12 DAY), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 16
UNION ALL
SELECT 4, a.id, a.title, 1, 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 8 DAY), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 17
UNION ALL
SELECT 4, a.id, a.title, 2, 1, DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 5 DAY), CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
FROM cms_article a WHERE a.id = 18;

COMMIT;
