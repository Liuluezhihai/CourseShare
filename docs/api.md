# CourseShare API 说明

## 通用约定

- 基础路径：`/api`
- 请求和响应字符集：UTF-8
- 登录态：HttpOnly Session Cookie `CS_SESSION`
- 修改类请求可携带 `Origin`，服务端执行同源校验。
- 每次 API 响应包含 `X-Request-Id` 响应头。
- 统一响应：`code`、`message`、`data`、`requestId`。
- 204 响应无响应体。
- 时间格式：ISO 8601，例如 `2026-11-21T10:30:00`。

## 认证

### POST `/auth/register`

```json
{
  "username": "learner01",
  "password": "password123",
  "nickname": "学习者",
  "email": "learner@example.com",
  "enableAuthor": true
}
```

公开接口，返回 201。`enableAuthor` 为可选字段；注册时选择分享资源会同时开通创作功能。

### POST `/auth/author/enable`

需要登录。为当前账号开通创作功能，可重复调用，返回更新后的当前用户信息。

### POST `/auth/login`

```json
{
  "username": "admin",
  "password": "password"
}
```

返回当前用户、角色和权限。登录成功后轮换 Session。

### POST `/auth/logout`

需要登录，返回 204。

### GET `/auth/me`

需要登录，返回当前用户、角色和权限。

## 分类

### GET `/categories/tree`

公开返回启用分类树。

### GET `/admin/categories/tree`

权限：`category:manage`。包含停用分类和已发布资源数。

### POST `/admin/categories`

权限：`category:manage`。

```json
{
  "parentId": null,
  "name": "算法与数据结构",
  "description": "算法学习资料",
  "sortOrder": 50,
  "status": 1
}
```

### PUT `/admin/categories/{id}`

编辑名称、说明、排序、状态或移动父分类，必须携带当前 `version`。

### PATCH `/admin/categories/{id}/status`

```json
{
  "status": 0,
  "version": 3
}
```

停用分类会级联停用所有后代。

### DELETE `/admin/categories/{id}`

分类必须没有子分类和未删除资源，成功返回 204。

## 资源

### GET `/resources`

公开资源分页，参数：

| 参数 | 说明 |
|---|---|
| `keyword` | 标题或摘要模糊搜索 |
| `categoryId` | 分类，包含后代 |
| `authorId` | 作者筛选 |
| `page` | 默认 1 |
| `size` | 默认 10，最大 100 |
| `sortBy` | `publishedAt`、`viewCount`、`downloadCount` |
| `sortDirection` | `desc` 或 `asc` |

### GET `/resources/{id}`

公开资源详情，成功后原子增加浏览数。

### GET `/resources/{id}/download`

权限：`resource:download`。资源必须已发布且分类启用。

### GET `/admin/resources/{id}/download`

权限：`resource:audit:list`。审核员可下载任意未删除资源的附件，便于审核待发布内容。

## 作者资源

### GET `/author/resources`

查询当前作者资源，支持 `keyword`、`status`、`categoryId`、分页和排序。

### POST `/author/resources`

`multipart/form-data`：

- `data`：`application/json` 的 `ResourceSaveRequest`
- `file`：可选附件

```text
data={"title":"Spring 笔记","summary":"请求链路","content":"# 内容","categoryId":6}
```

### PUT `/author/resources/{id}`

格式同创建，`data` 必须携带 `version`。仅草稿、驳回和下架状态可编辑。

### POST `/author/resources/{id}/submit`

```json
{ "version": 2 }
```

### POST `/author/resources/{id}/withdraw`

仅待审核资源可撤回，body 为 `{ "version": 2 }`。

### POST `/author/resources/{id}/offline`

仅已发布资源可下架，body 为 `{ "version": 2 }`。

### DELETE `/author/resources/{id}`

仅草稿、驳回和下架状态可删除。

## 管理员资源审核

### GET `/admin/resources`

权限：`resource:audit:list`。在公开查询参数基础上增加 `status`、`dateFrom`、`dateTo`。

### GET `/admin/resources/{id}`

权限：`resource:audit:list`。返回审核详情。

### POST `/admin/resources/{id}/approve`

```json
{ "version": 1 }
```

### POST `/admin/resources/{id}/reject`

```json
{
  "version": 1,
  "remark": "请补充附件和章节说明"
}
```

### POST `/admin/resources/batch-publish`

```json
{
  "items": [
    { "id": 11, "version": 2 },
    { "id": 12, "version": 4 }
  ]
}
```

所有资源必须存在、待审核且版本一致，否则整批事务回滚。

### POST `/admin/resources/{id}/offline`

Body 为 `{ "version": 2 }`。

### DELETE `/admin/resources/{id}`

仅草稿、驳回和下架状态可删除，返回 204。

## 用户与角色

### GET `/admin/users`

参数：`keyword`、`status`、`page`、`size`。

### GET `/admin/roles`

返回启用角色选项。

### PUT `/admin/users/{id}/roles`

```json
{
  "roleCodes": ["USER", "AUTHOR"]
}
```

不能移除当前账号或系统中最后一个管理员。

### PATCH `/admin/users/{id}/status`

```json
{ "status": 0 }
```

不能停用当前登录账号或最后一个管理员。

## 日志

### GET `/admin/logs`

权限：`log:view`。参数：`keyword`、`module`、`userId`、`success`、`dateFrom`、`dateTo`、`page`、`size`。

## 收藏

### PUT `/resources/{id}/favorite`

权限：登录用户。幂等收藏已发布资源。

### DELETE `/resources/{id}/favorite`

权限：登录用户。幂等取消收藏。

### GET `/me/favorites`

权限：登录用户。参数：`page`、`size`。只返回仍处于发布状态且分类启用的资源。

### GET `/me/favorite-ids`

权限：登录用户。返回当前账号收藏的资源 ID 数组。

## 评价与点赞

### GET `/resources/{id}/reviews`

公开分页列表，参数：`page`、`size`。返回 `reviews` 分页结果、`averageScore`、`ratingCount` 和当前登录用户的 `mine`。管理员查看时同时返回隐藏评价，普通用户只看到公开评价。

### PUT `/resources/{id}/review`

权限：登录用户。

```json
{
  "score": 5,
  "content": "章节清晰，示例完整。"
}
```

`score` 必填且为 1–5；`content` 可选，最多 500 字。同一用户再次提交会更新原评价。作者不能评价自己的资源。

### DELETE `/resources/{id}/review`

权限：登录用户。删除自己的评价及其点赞。

### PUT `/reviews/{id}/like`

权限：登录用户。幂等点赞；可以点赞自己的评价，隐藏评价不可点赞。

### DELETE `/reviews/{id}/like`

权限：登录用户。幂等取消点赞。

### GET `/me/reviews`

权限：登录用户。分页返回自己的全部评价，包括隐藏评价和资源当前状态。

### PATCH `/admin/reviews/{id}/visibility`

权限：`review:moderate`。

```json
{ "visible": false }
```

## 发现

### GET `/discover/resources`

公开接口。参数：`sort`、`page`、`size`。

| sort | 排序方式 |
|---|---|
| `latest` | 发布时间倒序 |
| `popular` | 综合浏览、下载、收藏、评分人数和评价点赞数 |
| `rating` | 公开评价平均分倒序，仅返回至少一条评价的资源 |
| `likes` | 公开评价点赞总数倒序，仅返回至少一个点赞的资源 |

返回 `DiscoverResourceVO`，包含平均分、评分人数、收藏数、评价获赞数和综合热度。

## 全站榜单

### GET `/rankings`

公开接口。参数：

| 参数 | 可选值 | 默认值 |
|---|---|---|
| `dimension` | `popular`、`downloads`、`favorites`、`rating` | `popular` |
| `window` | `7d`、`30d`、`all` | `30d` |
| `page` / `size` | 分页参数 | `1` / `10` |

返回分页榜单，记录额外包含 `rank`、时间窗口指标、`rankingScore`、`rankingReason` 和 `window`。

- 综合热度：浏览 + 5×下载 + 10×收藏 + 8×评分人数 + 2×评价获赞。
- 下载维度：近期使用每日指标，全部时间使用资源累计下载数。
- 收藏和评分：按记录 `created_at` 过滤时间窗口。
- 近期浏览和下载从每日指标功能上线后开始统计，升级前的数据无法回溯到具体日期。

## 个性化推荐

### GET `/recommendations`

可选登录，参数 `page`、`size`。返回：

```json
{
  "resources": {
    "records": [],
    "total": 2,
    "page": 1,
    "size": 12,
    "pages": 1
  },
  "mode": "semantic",
  "personalized": true,
  "message": "根据最近 30 天的学习与收藏行为生成个性化推荐"
}
```

模式：

- `semantic`：最近 20 条行为生成兴趣向量，从 Qdrant 召回候选，按 70% 语义相似度、20% 综合质量、10% 新鲜度排序。
- `fallback`：AI 或 Qdrant 不可用、兴趣向量不足时，按近期分类兴趣、热度和评分回退。
- `guest`：游客使用通用质量与新鲜度推荐。

所有候选都会回到 MySQL 校验资源已发布、未删除、分类启用，并排除账号已在学习、已完成以及已加入进行中计划的资源。语义推荐首位候选同分类最多两条。

## 推荐向量管理

### POST `/admin/recommendations/rebuild-embeddings`

权限：`recommendation:rebuild`。异步重建全部已发布资源的 Embeddings 和 Qdrant 索引。模型或维度不一致时会重建 Collection。

### GET `/admin/recommendations/status`

权限：`recommendation:rebuild`。返回 AI/Qdrant 配置状态、已发布总数、同步/待处理/失败数量、模型、维度、Collection 和重建进度。

## 我的学习

以下接口均要求登录。学习笔记只返回给记录所有者，学习接口不写入操作日志，避免私有笔记进入审计参数。

### GET `/me/learning/summary`

返回累计学习秒数、想学习/在学习/已完成数量，以及进行中计划数量。

### GET `/me/learning/resources`

分页参数：`status`（1 想学习、2 在学习、3 已完成）、`keyword`、`page`、`size`。返回资源信息、学习状态、累计秒数、笔记摘要、最近学习时间和资源当前是否可学习。

### GET `/me/learning/{resourceId}`

返回完整学习记录，包括完整私有笔记。没有记录时返回 404。

### PUT `/me/learning/{resourceId}`

不存在记录时可用于首次创建；新记录使用 `version: 0`。

```json
{
  "status": 2,
  "learningSeconds": 1200,
  "note": "# 复习重点\n\n这里是只有本人可见的 Markdown 笔记。",
  "version": 3
}
```

- 状态：1 想学习、2 在学习、3 已完成。
- `learningSeconds` 是修正后的累计总秒数，不是增量。
- `note` 最长 20,000 字符；传空字符串可清空。
- 资源下架后不能增加学习时长、切换状态或重新完成，只能查看笔记和下调已有学习时长。
- 标记完成会同步当前账号所有进行中计划中的对应计划项。

### POST `/me/learning/{resourceId}/heartbeat`

```json
{ "seconds": 30 }
```

仅登录用户可调用。单次允许 1–60 秒，服务端按增量原子累加。前端应每 30 秒发送一次，并且只在详情页位于前台时发送；首次有效心跳会自动把“想学习”记录转为“在学习”。

### DELETE `/me/learning/{resourceId}`

清除本人对应资源的学习时长和笔记。计划项仍保留。

## 学习计划

计划状态：1 进行中、2 已完成、3 已归档。计划项全部完成时自动转为已完成；向已完成计划加入新资源时自动恢复进行中。归档通过 DELETE 实现，保留计划、顺序和下架资源标题快照。

### GET `/me/plans`

分页参数：`status`、`page`、`size`。返回计划名称、目标日期、状态、版本、完成数、总数、进度和逾期状态。

### POST `/me/plans`

```json
{ "name": "一周掌握 Spring MVC", "targetDate": "2026-12-31" }
```

### GET `/me/plans/{planId}`

返回计划详情和按顺序排列的计划项。计划项包含当前可用性；资源下架后标题使用加入计划时的快照。

### PUT `/me/plans/{planId}`

```json
{
  "name": "一周掌握 Spring MVC",
  "targetDate": "2026-12-31",
  "status": 1,
  "version": 4
}
```

### DELETE `/me/plans/{planId}`

归档本人计划，幂等。

### PUT `/me/plans/{planId}/items`

按数组顺序替换计划资源，保留仍在列表中的已完成项。

```json
{ "resourceIds": [12, 7, 19], "version": 2 }
```

### PATCH `/me/plans/{planId}/items/{resourceId}`

```json
{ "completed": true, "version": 3 }
```

勾选完成会同步资源学习状态为已完成；取消完成会把资源恢复为在学习。已下架资源可以取消完成，但不能重新勾选完成。

### POST `/me/plans/{planId}/encouragement`

第一阶段返回服务端本地模板文案，不调用外部 AI。后续 AI 阶段可复用同一接口增加缓存和模型回退。

## 错误码

| HTTP | code | 场景 |
|---|---|---|
| 400 | `VALIDATION_ERROR` | 参数或状态字段不合法 |
| 400 | `FILE_REJECTED` | 附件类型、大小或路径不合法 |
| 401 | `UNAUTHORIZED` | 未登录或登录失效 |
| 403 | `FORBIDDEN` | 无权限、归属不符或账号停用 |
| 404 | `NOT_FOUND` | 用户、分类、资源或附件不存在 |
| 409 | `STATE_CONFLICT` | 当前状态不允许操作 |
| 409 | `VERSION_CONFLICT` | 数据已被其他操作修改 |
| 409 | `DATA_CONFLICT` | 唯一键或引用约束冲突 |
| 500 | `INTERNAL_ERROR` | 未预期系统异常 |

