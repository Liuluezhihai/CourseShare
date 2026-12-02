# 构建与联调验证记录

验证日期：2026-11-21

## 后端

```text
mvn -q test
Tests run: 17, Failures: 0, Errors: 0
```

覆盖：

- 草稿提交审核。
- 非作者操作被拒绝。
- 过期版本冲突。
- 审核通过写入发布字段。
- 分类第四级限制。
- 停用父分类下禁止创建启用子分类。
- MockMvc 统一响应。
- 收藏幂等写入。
- 作者禁止自评、用户可以自赞。
- 重复点赞不会重复累加计数。
- 无评价时评分摘要返回默认值。
- 发现页非法排序参数回退到综合热门。
- 交互 Mapper XML 与发现页聚合语句可被 MyBatis 正确解析。

```text
mvn -q package
BUILD SUCCESS
```

生成 `backend/target/course-share.war`。

## 前端

```text
npm run build
vue-tsc --noEmit
vite build
```

构建成功。Element Plus 采用按需组件加载。

```text
npm audit --audit-level=moderate
found 0 vulnerabilities
```

## Tomcat 部署

使用临时 Tomcat 10.1.62 部署最终 WAR：

| 请求 | 结果 |
|---|---|
| `/course-share/` | 200 |
| `/course-share/index.html` | 200 |
| `/course-share/resources/1` | 200 |
| `/course-share/admin/logs` | 200 |
| `/course-share/favicon.svg` | 200 |

Vue history 模式的深链接回退正常。

最终生产构建的静态资源、API 基路径和 Router 基路径均为 `/course-share/`，与 WAR 上下文一致。

## 隔离数据库联调

使用临时 MySQL 8.0.45 导入 `schema.sql` 和 `data.sql`：

- 4 个用户。
- 4 个角色。
- 16 项权限。
- 11 张业务与权限数据表。
- 2 条示例资源。

真实 API 链路结果：

| 步骤 | 结果 |
|---|---|
| 作者登录 | 200，角色 AUTHOR |
| 草稿提交审核 | 200 |
| 管理员登录 | 200，角色 ADMIN |
| 审核通过 | 200 |
| 公开详情 | 状态 2，已发布 |
| 数据库复核 | `status=2, audit_by=1` |
| 操作日志 | 成功写入 |
| Markdown 附件上传 | 成功 |
| 登录下载 | 5,155 字节 |
| 下载计数 | 1 |
| 收藏写入与幂等取消 | 服务测试与临时库约束验证通过 |
| 评价创建、修改、隐藏与恢复 | 服务测试与 Mapper 解析通过 |
| 发现页聚合与隐藏评价排除 | 临时库 SQL 验证通过 |

验证结束后已关闭 Tomcat 和 MySQL，并删除系统临时目录中的隔离数据。

## 学习中心第一阶段（2026-11-26）

### 自动化与构建

```text
mvn -q test
Tests run: 23, Failures: 0, Errors: 0

npm run build
vue-tsc --noEmit
vite build
BUILD SUCCESS
```

新增覆盖：

- 60 秒心跳增量与 61 秒服务端拒绝。
- 手动标记完成同步进行中计划。
- 资源下架后禁止增加学习时长或重新完成。
- 计划项完成同步资源学习状态并触发计划重算。
- 学习记录、计划和活动 Mapper XML 可被 MyBatis 解析。

### 隔离 MySQL

使用独立临时 MySQL 8.0.45 数据库导入新版 `schema.sql`、`data.sql` 和 `migration-learning.sql`：

- 15 张表创建成功，其中 4 张为学习中心表。
- 两次 30/15 秒增量结果为 `learning_seconds=45` 且状态为在学习。
- 计划项全部完成后计划状态自动更新为已完成。
- 验证完成后删除临时数据库，未修改现有 `courseshare` 数据。

### 真实 API 链路

使用临时 Tomcat 10.1.52、独立端口和独立数据库部署最终 WAR。以下步骤均通过：

| 步骤 | 结果 |
|---|---|
| student 登录 | 200 |
| 学习概览 | 200 |
| 首次创建学习记录 | 200，状态在学习 |
| 60 秒心跳 | 200，累计准确增加 60 秒 |
| 61 秒心跳 | 400，服务端上限生效 |
| 手动修正时长与私有笔记 | 200，笔记原样保存 |
| 创建计划 | 201 |
| 替换并排序计划资源 | 200，顺序和数量正确 |
| 完成计划项 | 200，资源学习状态同步，进度 50% |
| 完成另一资源 | 200，反向同步计划项 |
| 计划全部完成 | 自动转为已完成，进度 100% |
| 本地鼓励回退 | 200 |
| admin 读取 student 学习记录 | 404，账号隔离生效 |
| 管理员下架资源 | 200 |
| 下架后读取计划 | 200，计划项保留标题并标记不可学习 |
| 取消已完成计划项 | 200，计划恢复进行中 |
| 下架资源重新完成 | 409，被服务端拒绝 |

活动行为记录验证到 `ADD_TO_PLAN`、`COMPLETE` 和 `VIEW`。

### 浏览器渲染检查

使用 Edge Headless 分别以 1440px 桌面宽度和 390px 移动宽度渲染最终前端：

- 登录后“我的学习”清晰显示 4 个概览指标、最近学习和进行中计划。
- 桌面计划弹窗宽 780px，移动端宽 367px，均无横向溢出。
- 计划详情弹窗可加载 2 个已选资源、完成状态与本地鼓励入口。
- 笔记弹窗同时提供编辑/预览标签，显示自动保存状态。
- 资源详情显示学习卡片与 3 个状态操作，页面无横向溢出。

验证结束后已关闭临时 Tomcat 并清理临时部署目录。

## 榜单与语义推荐（2026-11-26）

### 自动化与构建

```text
mvn -q test
Tests run: 28, Failures: 0, Errors: 0
npm run build
vue-tsc --noEmit
vite build
BUILD SUCCESS
```

新增覆盖：

- 非法榜单参数回退到综合热度/近 30 天，并生成排名和推荐理由。
- 游客规则推荐与登录用户 Qdrant 故障回退。
- OpenAI 兼容 Embeddings 响应解析与维度校验。
- 资源发布、每日浏览指标和推荐向量状态 Mapper 解析。

### 隔离 MySQL 与外部服务模拟

- 独立 MySQL 8.0.45 数据库成功创建 17 张表。
- `migration-rankings-recommendations.sql` 重复执行通过。
- 使用本地模拟 OpenAI Embeddings/Qdrant 服务验证真实 HTTP 契约。

### 真实 API 链路

| 步骤 | 结果 |
|---|---|
| 综合热度 7 天榜单 | 200，返回排名、近期指标和理由 |
| 下载 7 天/全部时间 | 200，近期指标与累计下载正确切换 |
| 收藏 7 天榜单 | 200，目标资源近期收藏数为 1 |
| 评分 7 天榜单 | 200，仅返回有公开评分的资源 |
| 游客推荐 | 200，模式 `guest`，返回通用候选 |
| 登录用户语义推荐 | 200，模式 `semantic` |
| 语义推荐排除在学习资源 | 成功，候选仅返回另一份资源 |
| 推荐理由 | 返回“与最近学习的《Spring MVC…》语义相关” |
| 管理员重建全部向量 | 200，2 条资源全部 `SYNCED` |
| Qdrant 内资源向量 | 2 个 point，维度均为 4 |
| 资源下架 | 200，异步删除对应 point |
| 资源重新提交并审核 | 200，异步重新写入对应 point |
| 停止 Qdrant 后登录推荐 | 200，模式 `fallback` |
| 游客回退 SQL | 200，修复无登录用户时兴趣聚合列缺失 |

### 浏览器渲染检查

使用 Edge Headless 检查最终页面：

- `/rankings` 桌面端加载 2 条排名、默认综合热度和 7 天窗口，无横向溢出。
- `/discover` 正常显示模式卡片、推荐理由和候选卡片。
- `/admin/recommendations` 显示 4 个状态指标和“重建全部向量”按钮。
- 390px 移动端榜单项宽 347px，无横向溢出。
- `/rankings`、`/discover` 与 `/admin/recommendations` 深链接均可加载。

## 未在当前机器执行

本机未对现有业务数据库执行覆盖式初始化；建表、种子数据、增量升级和聚合查询均在独立临时 MySQL 8 数据库中验证。生产部署时仍需要按 `docs/deployment.md` 设置实际数据库账号与附件目录。

