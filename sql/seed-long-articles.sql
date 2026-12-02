USE courseshare;

INSERT INTO cms_article (
    id,
    title,
    summary,
    content,
    category_id,
    author_id,
    status,
    audit_by,
    audit_at,
    published_at,
    view_count,
    download_count,
    version,
    created_at,
    updated_at,
    deleted
) VALUES
(
    4,
    'Spring MVC 请求处理全链路深度解析',
    '从 DispatcherServlet、HandlerMapping、参数解析、返回值处理到异常解析，完整梳理 Spring MVC 一次请求经过的核心组件与扩展点。',
    '# Spring MVC 请求处理全链路深度解析

## 1. 从一个 HTTP 请求开始

浏览器发出请求后，Tomcat 先完成连接管理、协议解析和 Filter Chain 执行，然后才进入 Spring MVC 的 DispatcherServlet。理解这条边界很重要，因为很多看似属于 Controller 的问题，实际上发生在 Filter、编码、会话或容器线程池阶段。

DispatcherServlet 是整个 MVC 请求链路的前置调度器。它不会直接执行业务逻辑，而是依次查找处理器、准备上下文、调用处理器、解析返回值并处理异常。

```java
protected void doDispatch(HttpServletRequest request, HttpServletResponse response) {
    HandlerExecutionChain chain = getHandler(request);
    HandlerAdapter adapter = getHandlerAdapter(chain.getHandler());
    ModelAndView modelAndView = adapter.handle(request, response, chain.getHandler());
    processDispatchResult(request, response, modelAndView, null);
}
```

上面的代码省略了异步请求、跨域和异常分支，但它展示了最核心的职责分工。

## 2. HandlerMapping 如何找到 Controller

启动阶段，Spring 会扫描带 `@Controller` 或 `@RestController` 的 Bean，读取 `@RequestMapping` 及其派生注解，生成 RequestMappingInfo。运行时，每个请求都会与这些映射条件进行匹配，包括路径、HTTP 方法、参数、请求头和 Content-Type。

一个常见的排查误区是只检查路径是否相同。实际匹配还受请求方法影响。例如同一个 `/api/resources` 路径允许 GET 和 POST，分别对应查询和创建。如果客户端用 POST 请求查询接口，即使路径完全一致，也会得到 405。

路径变量和通配符也会参与映射优先级。更具体的静态路径通常优先于变量路径。定义接口时应避免两个模式在语义上重叠，否则后续增加参数或特殊路径时容易产生歧义。

## 3. HandlerAdapter 与参数解析

找到 Controller 方法后，HandlerAdapter 负责调用方法。`@RequestParam`、`@PathVariable`、`@RequestBody`、`@ModelAttribute` 等注解都由不同的 HandlerMethodArgumentResolver 处理。

JSON 请求体在进入 Controller 之前已经被 Jackson 反序列化。字段类型不匹配、未知枚举值或格式错误的日期会在这里失败。因此应把参数校验与业务状态校验分开：

- 参数是否为空、长度是否越界、格式是否正确，属于输入校验。
- 资源是否存在、当前状态是否允许操作，属于业务约束。
- 数据版本是否过期，属于并发校验。

使用 Bean Validation 可以让输入错误稳定返回 400，而业务冲突通常返回 404、403 或 409。统一区分这些错误后，前端才能准确处理。

## 4. Controller、Service 和事务边界

Controller 应负责协议适配，包括读取当前用户、调用 Service、转换响应。Service 负责事务、归属校验、状态机和持久化。Mapper 只负责 SQL 与数据映射。

事务不应依赖 Controller 捕获异常后再手工回滚。更可靠的方式是在 Service 方法上声明事务，让异常穿过事务代理边界。对于文件上传这类数据库之外的状态，还需要在事务提交后清理旧文件，并在回滚时删除新文件。

```java
@Transactional
public void approve(Long resourceId, Integer version) {
    Resource resource = requirePending(resourceId, version);
    resource.publish();
}
```

这里的 `requirePending` 应同时检查资源是否存在、状态是否为待审核、版本是否一致。仅依赖前端传来的 version 不足以保护数据，服务端必须再次核对。

## 5. 返回值解析与统一响应

`@ResponseBody` 的返回值会经过 HttpMessageConverter。对于 JSON 接口，Jackson 会把对象转换为 JSON。统一响应结构通常包含业务状态码、消息、数据和请求 ID。

请求 ID 的价值在于联调排查。用户报告一次失败请求时，可以从前端错误信息或响应头拿到请求 ID，再在服务端日志中定位完整链路。日志中不能记录密码、令牌和私有笔记，也不能把整个请求体无差别写入数据库。

## 6. 异常处理的层次

Spring MVC 的异常处理通常分为以下几层：

1. Filter 层处理跨域、编码、会话和安全过滤。
2. 参数解析与校验阶段产生 400。
3. Controller 或 Service 抛出的业务异常映射为 403、404、409。
4. 未预期异常记录堆栈并返回 500。

`@RestControllerAdvice` 适合把异常转换为稳定的协议响应。但不要用它吞掉异常。日志中应保留请求方法、URI、请求 ID 和异常堆栈，响应中只提供用户可理解的信息。

## 7. 异步与流式响应

大文件下载或长时间计算不能无限占用 Servlet 请求线程。Spring MVC 支持 `Callable`、`DeferredResult`、`ResponseBodyEmitter` 和 `StreamingResponseBody` 等异步返回方式。

附件下载使用 StreamingResponseBody 时，文件流复制结束后再增加下载计数更接近真实行为。连接中断时不一定能完成计数更新，因此下载指标天然存在少量误差，不应把它当作财务级数据。

## 8. 常见问题定位顺序

遇到请求失败时，建议按以下顺序定位：

- 查看请求是否到达应用。
- 检查 Filter 是否提前返回。
- 检查请求方法、路径和 Content-Type。
- 检查 JSON 是否成功反序列化。
- 检查当前用户和权限。
- 检查 Service 的状态与版本校验。
- 检查 SQL 条件是否匹配。
- 最后检查响应序列化和前端处理。

把排查顺序固定下来，可以避免一开始就修改 Controller 或 SQL。绝大多数问题都能通过请求 ID、访问日志、应用日志和数据库状态在较短时间内定位。

## 9. 小结

Spring MVC 的请求链路看似组件很多，但核心目标始终是：把 HTTP 协议转换成明确的业务调用，再把业务结果转换成稳定的响应。只要分清容器、过滤器、参数解析、事务、业务状态和序列化的边界，复杂问题就能被拆解成可验证的小问题。',
    6,
    3,
    2,
    2,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 6 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 6 DAY),
    186,
    27,
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 8 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 2 DAY),
    0
),
(
    5,
    'MySQL 8 慢查询诊断与联合索引实战',
    '用 EXPLAIN ANALYZE、联合索引顺序、覆盖索引和分页优化定位慢查询，并说明执行计划中最容易误判的细节。',
    '# MySQL 8 慢查询诊断与联合索引实战

## 1. 先确认慢在哪里

优化查询前，必须先拿到可重复的 SQL、真实参数、表规模和执行耗时。没有这些信息，只凭 SQL 外观调整索引很容易误判。

建议同时记录：

- SQL 文本与参数类型。
- 返回行数和结果集大小。
- 执行频率和峰谷分布。
- `EXPLAIN ANALYZE` 的实际耗时。
- 当前索引、表大小和统计信息更新时间。

`EXPLAIN` 展示优化器计划，`EXPLAIN ANALYZE` 会实际执行查询并给出每个节点的真实耗时。对生产查询使用时，应先确认查询没有写操作，并设置合理的超时。

## 2. 联合索引的最左前缀

联合索引 `(status, category_id, published_at)` 能支持：

- `status`
- `status + category_id`
- `status + category_id + published_at`

它不能高效支持只按 `published_at` 查询，也不能跳过 `category_id` 只使用第一列和第三列。设计索引时，应按照“等值条件 → 范围条件 → 排序字段”的常见顺序评估，但最终仍要结合真实数据分布。

```sql
SELECT id, title, published_at
FROM cms_article
WHERE status = 2
  AND category_id = 6
ORDER BY published_at DESC
LIMIT 20;
```

如果绝大多数资源都已发布，`status` 的选择性可能很低。此时 `category_id` 和 `published_at` 的顺序更重要。索引不是列越多越好，维护成本和写放大同样需要计算。

## 3. 覆盖索引减少回表

当查询需要的字段都包含在索引中，优化器可以使用覆盖索引，避免回到聚簇索引读取整行。例如列表接口只返回标题、摘要、发布时间和版本时，可以评估把常用展示字段放入联合索引。

但覆盖索引会增加索引体积。将长篇正文放入索引没有意义，而且会显著拖慢写入。正确做法是拆分列表查询和详情查询，让列表只读取必要字段。

## 4. LIKE 查询的边界

`LIKE CONCAT(''%'', keyword, ''%'')` 无法有效使用普通 B+Tree 前缀索引。轻微数据量下通常可以接受，但数据增长后需要评估全文索引、搜索引擎或分词方案。

用户输入进入 LIKE 前必须转义 `%`、`_` 和反斜杠，否则普通字符会变成通配符。转义解决的是语义正确性，不等同于性能优化。

## 5. 分页为什么越翻越慢

`LIMIT 100000, 20` 需要扫描并丢弃前十万行。深分页可以使用基于游标的分页，例如记录上一页最后的发布时间和 ID：

```sql
SELECT id, title, published_at
FROM cms_article
WHERE status = 2
  AND (published_at, id) < (?, ?)
ORDER BY published_at DESC, id DESC
LIMIT 20;
```

这种方式的稳定排序要求使用唯一或近似唯一的游标组合。只使用发布时间可能因为同一时间多条记录而重复或遗漏。

## 6. 统计信息与执行计划变化

优化器会根据统计信息估算行数。大批量导入、频繁删除或数据分布变化后，估算可能失真。可以检查 `ANALYZE TABLE` 的结果，但不要在生产高峰随意执行。

同一条 SQL 在不同参数下可能选择不同计划。只测试一个分类、一个状态或一个极端关键字不足以代表全部情况。应选择高、中、低选择性的参数分别验证。

## 7. N+1 问题

列表页先查询文章，再对每篇文章查询作者和分类，会形成 N+1。更合适的方式是一次主查询通过 JOIN 或聚合子查询取得展示字段。

聚合子查询也要控制规模。收藏数、评分和评价点赞可以分别预聚合后关联，避免一条 SQL 中出现多层相关子查询。实际系统中还可以把热点统计数据异步写入每日指标表。

## 8. 写入与事务

索引会提升读性能，但每次 INSERT、UPDATE、DELETE 都需要维护索引。对写多读少的表，应减少冗余索引并监控慢写。

事务应尽量短。把外部 HTTP 调用、文件复制和大循环放在事务中，会长期持有锁并占用连接池。资源发布后再同步向量属于提交后的旁路任务，不应让外部服务故障回滚业务发布。

## 9. 验证优化结果

优化至少比较以下指标：

- 平均与 P95 响应时间。
- 扫描行数与返回行数比例。
- InnoDB 缓冲池命中情况。
- 临时表和文件排序次数。
- 写入延迟与索引体积。

单次执行变快不代表整体改善，应使用相同数据和并发模型重复测试。最终目标是让高频查询稳定、可预测，并让慢查询能够在监控中及时发现。',
    8,
    3,
    2,
    2,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 5 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 5 DAY),
    241,
    38,
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 7 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY),
    0
),
(
    6,
    'Java 并发编程：线程池、锁与虚拟线程',
    '从线程安全、任务边界、线程池参数、锁竞争到虚拟线程，建立面向真实业务的 Java 并发设计方法。',
    '# Java 并发编程：线程池、锁与虚拟线程

## 1. 并发的本质是共享状态

线程数量本身不是问题，多个线程访问同一份可变状态并且至少有一个线程写入，才需要重点处理同步。设计并发程序时，第一步不是加锁，而是判断状态是否需要共享。

常见做法包括：

- 使用不可变对象。
- 让状态只在单个线程内使用。
- 通过消息传递替代共享写入。
- 使用数据库事务维护持久化状态。
- 最后才考虑细粒度锁或无锁结构。

## 2. 线程池不是越大越好

线程池需要根据任务类型设置。CPU 密集型任务的并行度通常接近处理器数量，I/O 密集型任务可以适当增加线程，但必须考虑下游数据库、HTTP 服务和内存限制。

```java
ExecutorService executor = Executors.newFixedThreadPool(
    8,
    runnable -> {
        Thread thread = new Thread(runnable, "worker");
        thread.setDaemon(true);
        return thread;
    }
);
```

固定线程池方便验证，但生产系统还需要有界队列、拒绝策略、任务耗时监控和优雅关闭。无界队列会把流量压力从线程不足转化为内存堆积，最终更难恢复。

## 3. 提交任务后仍要处理失败

`submit` 返回 Future 时，任务异常会被封装在 Future 中。如果调用方从不读取结果，异常可能被悄悄忽略。推荐同时记录任务日志，或在 Future 上统一处理异常。

事务提交后异步同步内容索引是典型场景。数据库提交是业务成功条件，索引同步是旁路工作。旁路任务失败应记录状态并提供重建入口，而不是让用户看到发布失败。

## 4. 锁的范围与顺序

`synchronized` 和 `ReentrantLock` 都能保护临界区。要关注锁保护的资源范围，而不是简单扩大同步块。多个锁同时存在时，应统一获取顺序，避免线程 A 等待 B，线程 B 又等待 A。

数据库行锁也有类似问题。两个事务以不同顺序更新多行，可能产生死锁。批量操作可以按主键排序后执行，并尽量缩短事务。

## 5. 乐观锁与悲观锁

悲观锁适合冲突概率高且业务必须串行的情况。乐观锁通过 version 条件更新，适合冲突较少、希望减少数据库锁等待的场景。

```sql
UPDATE cms_article
SET title = ?, version = version + 1
WHERE id = ?
  AND version = ?;
```

如果影响行数为零，应返回版本冲突，而不是把失败当成成功。前端收到冲突后应刷新最新数据，再让用户决定是否覆盖。

## 6. CompletableFuture 的组合边界

CompletableFuture 能组合异步任务，但不应滥用。多个任务共享同一个线程池时，长任务可能饿死其他任务。需要为不同类型工作拆分线程池，并明确超时。

对于短生命周期的请求任务，异步化只有在确实释放请求线程或并行调用多个独立依赖时才有收益。把单线程逻辑改成一连串异步回调，通常只会增加理解成本。

## 7. 虚拟线程适合什么

虚拟线程显著降低了阻塞式并发的线程成本，适合大量 I/O 等待型任务。但它不会让数据库连接池变大，也不会让下游服务获得更多容量。

如果任务需要获取有限的数据库连接，创建再多虚拟线程也只能排队。正确做法仍然是控制连接池和下游并发，设置超时与限流。

CPU 密集型计算也不会因为虚拟线程变快。此时吞吐量仍受处理器核心数限制。

## 8. 可观测性

并发问题往往难以复现，因此需要记录线程名、任务类型、等待时间、执行时间和失败原因。对于线程池，应观察：

- 活跃线程数。
- 队列长度。
- 拒绝任务数。
- 任务执行分位数。
- 关闭时是否等待完成。

日志不要打印每个任务的完整参数，尤其不能包含敏感信息。

## 9. 小结

可靠的并发设计从限制共享状态开始，再考虑任务边界、资源上限和失败恢复。线程池、锁和虚拟线程都是工具，不是目标。最终评价标准是系统在高负载下是否可预测、可观测且能够安全恢复。',
    5,
    3,
    2,
    2,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY),
    173,
    21,
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 6 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY),
    0
),
(
    7,
    'Vue 3 响应式状态与大型组件拆分指南',
    '围绕 ref、reactive、computed、watch、Pinia 与组件边界，说明 Vue 3 页面如何保持可维护和高性能。',
    '# Vue 3 响应式状态与大型组件拆分指南

## 1. 先定义状态所有权

一个状态应该只有一个明确所有者。页面局部筛选属于页面，账号信息属于全局 Store，资源表单属于表单组件。把所有状态都放入 Pinia 会让作用域失控。

判断状态归属时可以问三个问题：

- 谁负责修改它。
- 哪些组件需要读取它。
- 页面刷新后是否还需要恢复。

服务器状态应优先通过接口重新获取，不要在前端复制多份事实。前端 Store 更适合保存会话、收藏集合和短期交互状态。

## 2. ref 与 reactive 的边界

`ref` 适合单个值和可整体替换的对象。`reactive` 适合结构稳定的对象。解构 reactive 对象可能丢失响应性，跨模块传递时更容易产生误解。

在大型页面中，可以使用多个职责清晰的 ref，而不是构造一个巨大的响应式对象。状态拆小后，computed 的依赖也更明确。

## 3. computed 只表达派生关系

computed 不应执行网络请求，也不应修改其他状态。它只根据现有状态生成结果，例如分页文本、筛选后的列表和表单是否可提交。

```ts
const visibleResources = computed(() =>
  resources.value.filter(item => item.status === selectedStatus.value)
)
```

如果 computed 中开始调用接口，说明它已经承担了副作用，应改成显式 action 或 watch。

## 4. watch 的使用条件

watch 适合同步外部系统，例如更新 URL、保存本地草稿或重新请求服务端数据。不要用 watch 在多个状态之间循环修改，否则很容易出现死循环和重复请求。

异步 watch 需要处理竞态。用户快速切换筛选条件时，旧请求可能晚于新请求返回。可以为请求编号，或者取消旧请求，只接受最新结果。

## 5. 组件拆分

组件拆分应以职责为核心，而不是按代码行数机械拆分。一个资源卡片通常负责展示、收藏和跳转。复杂编辑页面可以拆成基础信息、正文编辑、附件和操作区。

组件通信优先使用清晰的 props 与 emits。跨多层组件传递相同状态时，再考虑 provide/inject 或 Store，避免把所有状态塞进事件总线。

## 6. 表单与校验

表单需要区分输入值、展示值和服务端值。例如学习时长在界面中以分钟显示，服务端以秒保存。转换逻辑应集中管理，避免在多个组件中重复四舍五入。

自动保存要处理版本冲突。保存成功后必须更新本地 version，否则下一次保存会持续失败。关闭弹窗时可以选择等待最后一次保存完成，或明确提示用户存在未保存内容。

## 7. Markdown 与安全

Markdown 渲染必须经过 DOMPurify。即使配置不允许原始 HTML，也不应直接把第三方内容交给 v-html。

长文档编辑可以按标题生成目录和稳定块 ID。引用系统应通过块 ID 定位原文，而不是让模型自行拼接标题。

## 8. 性能

大型列表首先关注请求分页和渲染数量。虚拟列表只在确有大量同屏元素时使用。图片应设置尺寸并避免布局抖动。

组件频繁重建时，先检查 key 是否稳定、状态是否被错误提升。盲目使用 keep-alive 会保留不再需要的数据，增加内存占用。

## 9. 测试策略

类型检查可以提前发现接口字段和组件事件错误。组件测试适合验证交互，端到端检查适合验证登录、保存和分页等真实流程。

还要检查空数据、网络失败、权限不足和长内容边界。一个页面在正常数据下漂亮，不代表在异常场景下可用。

## 10. 小结

Vue 3 的响应式能力很强，但可维护性来自明确的状态所有权、单向数据流和稳定组件边界。把状态、请求、派生值和安全渲染分层，页面才能随着功能增长保持清晰。',
    7,
    3,
    2,
    2,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 3 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 3 DAY),
    132,
    16,
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 5 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY),
    0
),
(
    8,
    'Tomcat 与 Docker 部署故障排查手册',
    '整理 Java WAR 应用、Tomcat、Docker、数据库和外部服务在部署阶段最常见的问题与排查路径。',
    '# Tomcat 与 Docker 部署故障排查手册

## 1. 先区分构建失败与运行失败

构建失败通常来自编译、依赖、前端类型检查或资源打包。运行失败则可能来自端口、数据库、环境配置、容器网络和应用初始化。

部署前应确认：

- WAR 是否包含最新前端资源。
- 配置文件是否打入正确位置。
- Java 版本是否与编译目标一致。
- Tomcat 是否为 Servlet 6 兼容版本。
- 数据库迁移是否已执行。

## 2. 端口占用

Tomcat 无法启动时，先检查 8080、8005、8009 等端口。Docker Desktop 会把容器端口转发到 Windows，因此常见现象是应用端口被其他容器或另一个 Tomcat 占用。

```powershell
netstat -ano | Select-String ":8080"
```

不要直接结束未知进程。先确认进程路径、启动时间和端口映射，再决定停止容器还是更换端口。

## 3. 容器运行但端口不可达

容器显示 Up 不代表服务已完成初始化。需要检查：

- 容器内进程是否监听目标端口。
- 端口是否发布到宿主机。
- 应用是否绑定到 127.0.0.1 而不是 0.0.0.0。
- 防火墙是否阻止访问。
- 健康检查是否通过。

```powershell
docker ps
docker logs container-name
docker exec container-name curl http://127.0.0.1:port/
```

## 4. 数据库连接

数据库连接失败通常表现为应用启动时报驱动、时区、认证或网络错误。容器中的 localhost 指向容器自身，不能直接访问宿主机数据库。需要改用 Docker 网络服务名或 `host.docker.internal`。

连接池耗尽与数据库不可用不同。前者连接能建立但等待时间变长，后者通常直接超时。排查时要查看连接池活跃数、等待队列和最长事务。

## 5. 外部服务旁路

推荐向量、对象存储和第三方 API 都属于旁路依赖。它们不可用时，基础页面应继续工作。旁路同步应放在数据库提交后，并记录失败状态。

不要因为 Qdrant 暂时不可用就回滚资源发布。管理员应能通过重建入口恢复向量，用户则继续使用规则回退。

## 6. 配置优先级

配置可能来自默认属性、本地属性、系统属性和环境变量。排查时不要只看单个文件，要确认最终生效值。

敏感密钥不应写入可提交的默认配置文件。可以使用本地未跟踪文件或部署环境变量，并确保日志不打印完整配置。

## 7. 前端资源与上下文路径

WAR 部署在 `/course-share` 时，Vite 的 base 路径、API baseURL 和 Vue Router history 必须与上下文一致。前端资源路径正确但 API 返回 404，通常说明代理或上下文配置不一致。

刷新深层路由 404 说明服务器没有把前端路由回退到 index.html。API 路径和静态资源路径不能被 SPA 回退规则误拦截。

## 8. 日志与请求 ID

统一请求 ID 能把网关日志、应用日志、操作日志和用户反馈关联起来。排查时先找到第一次异常，而不是只查看最后的 500。

异常日志应包含堆栈，但用户响应不应包含 SQL、文件路径或内部类名。敏感参数需要在日志序列化阶段脱敏。

## 9. 部署检查顺序

推荐按以下顺序验证：

1. 容器状态与端口。
2. 首页和静态资源。
3. 数据库连接与迁移。
4. 登录和权限。
5. 核心业务接口。
6. 外部旁路服务。
7. 管理端重建与恢复。

每一步使用独立的最小请求，避免多个问题叠加。确认底层正常后，再测试完整业务流程。

## 10. 回滚与恢复

部署前应准备可回滚的 WAR、数据库备份和外部服务数据备份。回滚应用不等于回滚数据库，结构变更需要单独评估兼容性。

旁路索引可以重建，因此应优先通过重建恢复，而不是手工修改向量文件。业务事实始终以 MySQL 为准。

## 11. 小结

稳定的部署流程来自明确的检查顺序和可观察状态。先确认进程和网络，再确认配置与数据库，最后验证外部服务。这样可以把模糊的“页面打不开”快速缩小到具体层次。',
    4,
    3,
    2,
    2,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 2 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 2 DAY),
    109,
    12,
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 4 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY),
    0
),
(
    9,
    'Redis 缓存设计、一致性与故障降级',
    '从缓存键、过期策略、穿透、击穿、雪崩到数据库一致性，设计可恢复的 Redis 缓存层。',
    '# Redis 缓存设计、一致性与故障降级

## 1. 缓存不是业务事实来源

Redis 适合保存热点数据、短期会话、限流计数和可重建结果。MySQL 仍然是账号、资源状态和评价的唯一事实来源。缓存丢失后系统应能够恢复，而不是永久丢数据。

设计缓存前，先明确：

- 数据是否允许短期不一致。
- 缓存重建成本。
- 数据更新频率。
- 失效后是否会压垮数据库。

## 2. 缓存键设计

缓存键应包含业务域、对象 ID 和必要版本。禁止把用户输入的整段文本无限制拼入键名。

```text
courseshare:resource:detail:{id}:v{version}
```

带版本键可以在资源更新后自然切换到新值，但必须设置过期时间，避免旧版本长期堆积。

## 3. 缓存穿透

大量请求不存在的 ID 会绕过缓存，直接查询数据库。可以缓存短时间的空结果，或使用布隆过滤器提前拦截。

空值缓存时间不能太长，否则资源刚发布后仍可能返回不存在。需要在发布、审核和下架流程中主动删除相关键。

## 4. 缓存击穿

热点键过期瞬间，大量请求同时回源。常见处理方式是互斥重建、逻辑过期或本地短暂合并请求。

分布式锁能限制回源数量，但需要设置超时和持有者校验。不能因为一个请求阻塞就让所有用户无限等待。

## 5. 缓存雪崩

大量键在同一时间过期，会把流量集中到数据库。应在基础过期时间上加入随机抖动，并做好数据库限流与熔断。

缓存服务整体不可用时，应用应快速降级。数据库查询可能需要更严格的超时和最大返回数量，避免缓存故障引起数据库级联故障。

## 6. 更新与删除

常见策略是数据库更新成功后删除缓存，而不是先删除再更新数据库。并发读写仍可能产生旧值回填，因此可以使用延迟双删、版本键或订阅变更事件。

无论使用哪种策略，都要接受短时间不一致。需要强一致的金额、库存等数据不应只依赖普通缓存。

## 7. 序列化

JSON 可读性好，但体积较大。二进制协议性能更高，但升级兼容更难。缓存对象应避免使用不稳定序列化格式，并明确字段版本。

大对象拆分存储。把整页 HTML、用户行为和全部评论放在一个键里，会放大更新冲突和网络传输成本。

## 8. 限流与幂等

Redis 原子操作可以实现固定窗口和滑动窗口限流。限流键必须包含用户、接口和时间范围，并在过期后自动清理。

幂等写入可以使用 `SETNX` 或唯一约束。分布式锁只保证同一时间只有一个执行者，不自动保证业务操作只成功一次。

## 9. 监控

需要观察命中率、内存、淘汰次数、慢命令、连接数和主从延迟。命中率突然下降可能意味着键设计变化或版本升级后读不到旧缓存。

不要只关注 Redis CPU。高延迟可能来自大键、阻塞命令或网络。生产环境应禁用高风险命令，并限制单次批量操作规模。

## 10. 小结

好的缓存层首先是可丢弃、可重建和可降级的。明确事实来源、失效策略、并发重建和故障边界后，Redis 才能稳定地提升性能，而不是引入新的数据风险。',
    1,
    3,
    2,
    2,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY),
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 1 DAY),
    87,
    9,
    0,
    DATE_SUB(CURRENT_TIMESTAMP(3), INTERVAL 3 DAY),
    CURRENT_TIMESTAMP(3),
    0
)
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    summary = VALUES(summary),
    content = VALUES(content),
    category_id = VALUES(category_id),
    author_id = VALUES(author_id),
    status = VALUES(status),
    audit_by = VALUES(audit_by),
    audit_at = VALUES(audit_at),
    published_at = VALUES(published_at),
    view_count = VALUES(view_count),
    download_count = VALUES(download_count),
    updated_at = VALUES(updated_at),
    deleted = VALUES(deleted);
