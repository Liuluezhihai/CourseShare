# 部署说明

## 环境

- JDK 17
- Maven 3.9+
- Node.js 20+
- MySQL 8
- Tomcat 10.1

## 数据库

```sql
SOURCE sql/schema.sql;
SOURCE sql/data.sql;
SOURCE sql/seed-long-articles.sql;
SOURCE sql/seed-demo-volume.sql;
```

已有数据库升级时执行：

```sql
SOURCE sql/migration-interactions.sql;
SOURCE sql/migration-learning.sql;
SOURCE sql/migration-rankings-recommendations.sql;
```

初始化账号密码均为 `password`：

| 账号 | 角色 |
|---|---|
| admin | ADMIN |
| auditor | AUDITOR |
| author | AUTHOR |
| student | USER |

## 后端配置

复制：

```text
backend/src/main/resources/application-local.properties.example
→ backend/src/main/resources/application-local.properties
```

修改数据库口令、附件目录和安全 Cookie。外部附件目录不得位于 Tomcat Web 应用目录中。

## 开发启动

在 IDEA 中配置 Tomcat 10.1，部署 `backend/target/course-share` 或 WAR，上下文路径设置为 `/course-share`。

```powershell
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`。

## 生产打包

```powershell
.\scripts\build.ps1
```

脚本依次：

1. 安装前端依赖并构建。
2. Maven 生成 WAR。
3. 使用 JDK `jar` 将前端产物更新进 WAR。

输出：

```text
backend/target/course-share.war
```

将 WAR 放入 Tomcat `webapps`，启动后访问：

```text
http://localhost:8080/course-share/
```

前端生产构建默认基路径为 `/course-share/`，与 WAR 上下文一致。如果修改 WAR 名称或上下文路径，请在构建前同步修改 `frontend/.env.production` 中的 `VITE_BASE_PATH`。

## 外置配置

生产环境应通过 JVM 系统属性覆盖敏感配置：

```text
-Djdbc.password=实际数据库口令
-Dstorage.root=D:/CourseShareData/uploads
-Dcourseshare.secure-cookie=true
```

Spring 的属性占位符可使用 JVM 系统属性覆盖默认值。使用 HTTPS 时必须开启 secure cookie。

## Embeddings 与 Qdrant

推荐向量属于可重建旁路索引，MySQL 始终是资源发布状态的事实来源。未配置 AI 或 Qdrant 时，榜单、发现页和资源发布仍可正常工作。

```properties
ai.base-url=http://localhost:11434/v1
ai.api-key=
ai.embedding-model=bge-m3
ai.embedding-dimensions=1024
ai.connect-timeout-ms=3000
ai.request-timeout-ms=15000

qdrant.enabled=true
qdrant.url=http://localhost:6333
qdrant.api-key=
qdrant.collection=courseshare_resources
qdrant.top-k=60
qdrant.connect-timeout-ms=3000
qdrant.request-timeout-ms=10000
```

Qdrant 独立部署示例：

```powershell
docker run -d --name courseshare-qdrant `
  -p 6333:6333 `
  -v courseshare-qdrant-data:/qdrant/storage `
  qdrant/qdrant
```

`ai.base-url` 应指向 OpenAI 兼容 API 的 `/v1` 根路径。Embeddings 模型、维度和 Qdrant Collection 必须一致；维度变化时重建入口会重建 Collection。

完成配置后，以管理员身份调用 `POST /api/admin/recommendations/rebuild-embeddings`，或在“推荐索引”页面点击“重建全部向量”。重建异步执行，可通过同页面或 `GET /api/admin/recommendations/status` 查看进度。

## 检查清单

- 数据库脚本无报错，十七张表存在；包含学习中心、每日指标和资源向量状态表。
- 已有数据库按顺序执行学习中心与榜单/推荐迁移，再启动新版 WAR。
- 附件目录可写，且不在 Web 根目录下。
- `/api/categories/tree` 返回 200。
- admin 可以登录并看到完整后台。
- author 可以创建、编辑和提交资源。
- auditor 可以审核、驳回、批量发布和下架。
- 门户只显示已发布且分类启用的资源。
- 下载要求登录，下载后计数增加。
- 收藏、评价和评价点赞要求登录，未登录用户仍可浏览评价。
- 发现页的最新、综合热门、高分和评价获赞榜均可分页访问。
- 学习记录可创建、筛选、修正时长和保存私有笔记。
- 详情页前台停留每 30 秒累计一次，单次超过 60 秒由服务端拒绝。
- 计划可排序资源、勾选完成、自动结束和归档；资源下架后计划项仍保留标题。
- `/rankings` 的四个维度和三个时间窗口可切换，近期浏览/下载从指标功能上线后开始统计。
- `/discover` 在配置 AI/Qdrant 时返回语义推荐，未登录或外部服务故障时自动回退。
- 已发布资源审核通过后异步生成向量，下架或删除后异步移除向量。
- 管理员“推荐索引”页面可查看同步数量、失败数量和重建进度。
- 个人资料页“我的评价”只显示当前用户的数据。
- 浏览历史刷新后保留，退出登录不会清除。
- `/api/admin/logs` 中存在成功和失败操作记录。
- 前端刷新深层路由不会 404。

