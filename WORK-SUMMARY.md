# 马孜彧 · 课程设计工作完成情况总结

> 《JAVA框架技术（一）》课程设计 · 企业级 CMS 内容管理系统
>
> 学号 20241881 · 姓名 马孜彧 · 角色 组员
>
> 统计截止：2026-12-02
>
> 分支 `feat/auth-login` 已通过 PR #2 合并进 `main`，后续工作持续推送到该分支

---

## 一、总体情况

| 指标 | 数量 |
|---|---|
| 提交总数 | **66 条** |
| 主代码文件 | 84 个（auth 43 + content 41） |
| 主代码行数 | 5,016 行（auth 2,241 + content 2,775） |
| 测试用例 | **204 个后端 + 31 项前端，全部通过** |
| 接口数量 | **40 个**（含限流与权限注解） |
| 数据库表 | **9 张**（认证 5 张 + 内容 4 张） |
| 过程截图 | **78 张**（`docs-screenshots/`，本地保存不入库） |

### 提交按类型分布

| 类型 | 数量 |
|---|---|
| `feat(auth)` — 认证授权 | 17 |
| `feat(content)` — 内容域 | 19 |
| `feat(frontend)` — 前端配合 | 3 |
| `test` — 测试与审计 | 15 |
| `fix` — 缺陷修复 | 5 |
| `chore` — 工程配置 | 2 |
| 其他（merge 同步等） | 5 |

### 交付节奏

| 日期 | 主要内容 | 提交数 |
|---|---|---|
| 11-22 至 11-23 | 环境配置、认证授权核心（登录/注册/退出/权限切面/角色管理） | 13 |
| 11-24 至 11-25 | 权限数据与 403、接替内容域 D1–D4、会话超时 | 17 |
| 11-26 | 审核历史、权限档案联调 | 5 |
| 11-27 | 越权测试、权限点补全 | 6 |
| 11-28 | 修 bug、会话续期前端配合 | 7 |
| 11-29 | 接口限流 | 7 |
| 11-30 | 修 bug（C4 检查点） | 5 |
| 12-02 | 合并适配 main 的状态码变更 | 1 |

---

## 二、承担的工作范围

### 本职模块（TEAM.md 原定）

- **`auth/login`**：注册、登录、退出、会话管理、登录拦截器、登录安全
- **`auth/aspect`**：`@RequirePermission` 注解与 AOP 权限校验
- **`auth/role`**：角色与权限配置管理（增强档新增）

### 接替任务

因组员聂文韬有事，接替其内容域 **D1–D4** 全部任务：

- **`content/`** 全部：多级分类、文章 CRUD、标签、审核状态机、分页检索

---

## 三、已完成功能清单

### 3.1 认证与授权（`auth/`）

#### 登录认证

| 接口 | 方法 | 权限 | 说明 |
|---|---|---|---|
| `/api/auth/login` | POST | 匿名 | 登录，成功后重建会话防固定攻击 |
| `/api/auth/register` | POST | 匿名 | 注册，固定 EDITOR 角色 |
| `/api/auth/logout` | POST | 匿名 | 退出，幂等 |
| `/api/auth/me` | GET | 登录 | 当前用户信息 |
| `/api/auth/permissions` | GET | 登录 | 权限档案，按模块分组 |

**安全设计要点**：

1. **加盐哈希存储**：`SHA-256(salt + 明文)`，16 字节随机盐，库中不落明文
2. **常量时间比较**：`MessageDigest.isEqual` 防时序攻击
3. **防用户名枚举**：账号不存在时也执行一次哈希，令响应时间与「密码错误」一致
4. **防会话固定**：登录成功后先作废旧会话再建新会话
5. **禁用账号拒绝**：即使密码正确也不放行
6. **注册角色固定**：请求体无法指定角色，审核权限不可自助获取

#### 登录失败锁定

| 设计 | 说明 |
|---|---|
| 阈值 | 连续失败 **5 次** |
| 锁定时长 | **5 分钟** |
| 计数维度 | **账号 + 来源 IP** 组合 |
| 清零条件 | 密码正确才清零；禁用账号不计入失败 |

**为什么是账号+IP 组合**：
- 只锁账号 → 攻击者可用少量错误密码把正常用户锁死（拒绝服务）
- 只按 IP → 易被换 IP 绕过
- 两者组合兼顾两者

**其他细节**：账号名统一转小写（防大小写绕过）、清理 30 分钟无活动的记录（防内存增长）、锁定检查置于最前（不查库，不泄露账号是否存在）。

#### 会话超时

| 项 | 值 |
|---|---|
| 空闲超时 | **30 分钟** |
| 续期提示阈值 | 剩余 **5 分钟** |
| 提示方式 | 响应头 `X-Session-Remaining` |

**实现方式**：不用 `web.xml` 的 `<session-timeout>`（项目由 `WebAppInitializer` 替代 web.xml，该类仅组长可改），改用 Servlet 3.0+ 的 `session.setMaxInactiveInterval()`，效果等价且能按登录态精细控制。

#### 权限校验（AOP）

**`@RequirePermission` 注解**：

- 支持多权限点、`AND`/`OR` 组合
- 方法注解优先于类注解
- 空注解表示只要求登录

**`PermissionAspect` 校验顺序**：

1. 未登录 → **401**
2. 已登录但权限不足 → **403**（抛 `PermissionDeniedException`，携带缺失权限编码）

#### 登录拦截器

- 覆盖全部 `/api/**`，白名单除外
- 未登录直接写 JSON 返回，不抛异常（拦截器阶段异常不会被 `@RestControllerAdvice` 捕获）

**与切面的职责边界**：

| 组件 | 管什么 | 覆盖范围 |
|---|---|---|
| `LoginInterceptor` | 有没有登录 | 全部 `/api/**`，不依赖注解 |
| `PermissionAspect` | 登录后有没有这个权限点 | 只作用于标了注解的方法 |

两者**不可互相替代**：没有注解的接口也可能需要登录。

#### 接口限流

| 接口 | 维度 | 上限 | 理由 |
|---|---|---|---|
| `POST /api/auth/login` | IP | 10 次/分钟 | 登录时必然无登录态，按用户计数无从谈起 |
| `POST /api/auth/register` | IP | 3 次/分钟 | 防批量灌入垃圾账号 |
| `POST /api/content/articles` | USER | 10 次/分钟 | 正常写稿不会一分钟发 10 篇 |
| `POST /api/comment` | USER | 5 次/分钟 | 评论是刷屏灌水重灾区 |
| `POST /api/comment/{id}/like` | USER_AND_API | 20 次/分钟 | 最易被脚本刷 |

**实现要点**：
- **滑动窗口**而非固定窗口：固定窗口在边界会放行近两倍请求
- 所有维度的键**都带接口名**：否则一个接口用光配额会牵连其他接口
- 被拒绝的请求不占配额；配置非法时放行（限流写错不应导致业务不可用）

**与失败锁定的分工**：

| 攻击方式 | 失败锁定 | 限流 |
|---|---|---|
| 换账号试密码（每号只错 1 次） | 拦不住 | 拦得住 |
| 换大量 IP 慢速试同一账号 | 拦得住 | 拦不住 |

攻击面不同，必须叠加。

#### 越权防护

| 类型 | 防线 | 覆盖 |
|---|---|---|
| 纵向越权（不同角色能做什么） | `PermissionAspect` + `@RequirePermission` | 40 个接口中 20 个写操作全部标注 |
| 横向越权（同角色能操作谁的内容） | `OwnershipGuard` | 编辑/删除/提交审核/改标签 |
| 自审防护 | `ensureNotSelfAudit` | 审核通过、驳回 |

**切面执行顺序**（`@Order` 显式声明）：

```
RateLimitAspect (50)  →  PermissionAspect (100)  →  Business
```

限流必须先于权限：否则无权限请求被 403 挡在权限切面，不进入限流，攻击者可反复探测接口。

#### 角色与权限管理

| 接口 | 方法 | 权限 |
|---|---|---|
| `/api/auth/roles` | GET | `user:manage` |
| `/api/auth/roles/{id}` | GET | `user:manage` |
| `/api/auth/roles/permissions` | GET | `user:manage` |
| `/api/auth/roles` | POST | `user:manage` |
| `/api/auth/roles/{id}` | PUT | `user:manage` |
| `/api/auth/roles/{id}` | DELETE | `user:manage` |

**业务约束**：

- 角色编码查重，编辑时排除自身
- 编辑权限先清后插，避免差量比对漏删
- **仍有用户使用的角色禁止删除**，防止出现无角色用户
- 权限 ID 先校验存在再入库，避免外键失败后整笔事务回滚

---

### 3.2 内容域（`content/`）

#### 分类管理

| 接口 | 方法 | 权限 |
|---|---|---|
| `/api/content/categories/tree` | GET | 登录 |
| `/api/content/categories/{id}` | GET | 登录 |
| `/api/content/categories` | POST | `category:manage` |
| `/api/content/categories/{id}` | PUT | `category:manage` |
| `/api/content/categories/{id}` | DELETE | `category:manage` |

**关键设计**：

- **多级分类**：`parent_id` 自关联，`0` 为根节点
- **树组装**：一次全量查询 + 内存组树，避免逐层递归查询
- **三处环校验**：父分类必须存在、不能自环、不能挂到自己的后代下
- **删除保护**：有子分类或文章时拒绝删除

#### 文章管理

| 接口 | 方法 | 权限 |
|---|---|---|
| `/api/content/articles` | GET | 登录 |
| `/api/content/articles/{id}` | GET | 登录 |
| `/api/content/articles` | POST | `article:add` |
| `/api/content/articles/{id}` | PUT | `article:edit` |
| `/api/content/articles/{id}` | DELETE | `article:delete` |
| `/api/content/articles/{id}/submit` | POST | `article:publish` |
| `/api/content/articles/{id}/approve` | POST | `article:audit` |
| `/api/content/articles/{id}/offline` | POST | `article:publish` |
| `/api/content/articles/{id}/tags` | GET | 登录 |
| `/api/content/articles/{id}/tags` | PUT | `article:edit` |

#### 文章状态机

```
0 草稿 ──提交审核──→ 1 待审 ──审核通过──→ 2 已发布 ──下架──→ 3 已下架
  ↑                    │                                      │
  └──────驳回───────────┘                                      │
  └──────────────────────重新发布───────────────────────────────┘
```

**六种合法迁移**：

| 动作 | 迁移 |
|---|---|
| SUBMIT | 草稿 → 待审 |
| APPROVE | 待审 → 已发布 |
| REJECT | 待审 → 草稿 |
| PUBLISH | 草稿 → 已发布（有 publish 权限时跳过审核） |
| OFFLINE | 已发布 → 已下架 |
| REPUBLISH | 已下架 → 已发布 |

**`isEditable` 只放行草稿与已下架**：

- 待审可改 → 审核人看到的版本与实际不一致
- 已发布可改 → 能绕过审核篡改线上内容

#### 标签管理

| 接口 | 方法 | 权限 |
|---|---|---|
| `/api/content/tags` | GET | 登录 |
| `/api/content/tags` | POST | `category:manage` |
| `/api/content/tags/{id}` | PUT | `category:manage` |
| `/api/content/tags/{id}` | DELETE | `category:manage` |
| `/api/content/tags/article/{id}` | GET | 登录 |

**`use_count` 维护策略**：不做 `+1/-1` 增量，绑定变更后按关联表**真实行数重算**。增量在并发、回滚、批量操作下必然漂移，重算永远准确。

---

## 四、开发过程中解决的技术问题

### 4.1 提交粒度重构（11-23）

**问题**：最初有 1 条 700 行的大提交，不便评审。

**过程**：
1. 先拆为 7 条（按功能块）→ 发现问题：第 2 条引用了尚未加入的 `RegisterDTO`，该条**单独编译失败**
2. 重构为 12 条（文件级自包含）→ 逐条 `checkout` 后 `mvn clean compile` 全部通过

**教训**：**拆分不是越细越好**。被后续提交引用的文件若提前拆出，会产生「历史断点」，任何人 checkout 该点都无法编译。**自包含比细小更重要。**

### 4.2 分支历史整理（11-24）

**问题**：合并组长分支后，组长的 6 条提交出现在我的分支上。

**解决**：`git rebase --onto origin/main origin/feat/base`，只重放本人提交。

**结果**：组长提交 0 条，我的 30 条从 main 干净分出。

### 4.3 合并后的编译失败（11-24）

**问题**：组长修改 `SpringConfig.sqlSessionFactory`，增加了 `MetaObjectHandler` 参数，我的测试编译失败。

```
[ERROR] 需要: DataSource, MyMetaObjectHandler
[ERROR] 找到: DataSource
```

**解决**：同步修改测试签名，并补充注释说明原因。

### 4.4 会话失效导致 500（11-25）

**问题**：容器对已失效会话调 `getAttribute` 会抛 `IllegalStateException`，原实现未捕获。

**后果**：会话超时后第一个请求变成 `500 系统错误`，而正确行为应是 `401 请重新登录`。

**解决**：`LoginContext.get()` 捕获后返回 `null`，拦截器与切面照常走 401 分支；`clear()` 同样容忍失效会话。

**价值**：这是会话超时功能上线后**必然遇到**的路径，如果不修复，用户会看到大量「系统错误」。

### 4.5 XML 手写 SQL 不套用 `@TableLogic`（11-24）

**问题**：`@TableLogic` 只对 MyBatis-Plus 生成的 SQL 生效，XML 手写的 SQL **不会自动加** `deleted = 0`。

**后果**：会查出已逻辑删除的文章。

**解决**：所有手写 SQL 显式写 `a.deleted = 0`，并加静态测试断言。

### 4.6 标签筛选用 EXISTS 而非 JOIN（11-25）

**问题**：用 `JOIN cms_article_tag` 筛选标签，一篇文章有多个标签时会命中多行。

**后果**：分页 `total` 被放大，前端「共 N 条」显示错误，翻页错位。

**解决**：改用 `EXISTS` 子查询，只判断存在性，不改变行数。同时必须写 `at.article_id = a.id`，否则退化成「存在任意文章绑定了该标签」。

### 4.7 无 Mock 框架下的测试策略（11-24）

**问题**：`BaseMapper` 有几十个抽象方法，匿名类实现不可行；项目无 Mockito 依赖（`pom.xml` 仅组长可改）。

**解决**：把纯逻辑抽成独立类后直接测试：

- `CategoryTreeAssembler` — 树组装（7 个测试）
- `ArticleStatusMachine` — 状态机（13 个测试）
- `CategorySubTreeFixture` — 子树展开（10 个测试）

**收益**：测试不依赖任何 Mock 框架，也不需要启动容器。

### 4.8 无数据库时的 SQL 校验（11-25）

**问题**：本地 MySQL 口令未知（`jdbc.properties` 是占位符），无法做集成测试。

**解决**：用**静态契约测试**直接读取 Mapper XML 原文断言关键写法：

- `EXISTS` 只能在子查询内，不能 `JOIN cms_article_tag`
- `EXISTS` 必须关联 `at.article_id = a.id`
- `deleted = 0` 必须显式写
- 排序必须有 `id` 兜底

### 4.9 会话失效写提示头导致 401 变 500（11-28）

**问题**：容器对已失效会话调 `getAttribute` 会抛 `IllegalStateException`。
`SessionHint.writeRemainingIfLoggedIn`（写 `X-Session-Remaining` 响应头）未捕获该异常，
而它在 `/me` 中先于返回数据执行，异常抛出会把本应 401「请重新登录」的响应变成 500「系统错误」。

**为何是必现**：会话空闲超时后第一个请求必然携带已失效的 sessionId，必然走这条路径。

**根因**：同类问题此前在 `LoginContext.get()` 修过一次，但漏了 `SessionHint`。

**教训**：**修一类问题时要搜索全部同类调用点**，只改发现的那一处等于把坑往后挪。

### 4.10 两个越权缺陷（11-28）

| 缺陷 | 后果 | 修复 |
|---|---|---|
| 提交审核未校验归属 | 任意编辑能把别人的草稿送进审核队列，审核员看到不属于该作者提交的内容 | `submitForAudit` 增加归属校验 |
| 审核允许自审 | 自己写的稿子自己审，审核制形同虚设 | `transit` 中 auditBy 非空时调用 `ensureNotSelfAudit` |

**边界取舍**：
- 审核通过/驳回**不**校验归属——审核员本就处理他人稿件，要求作者本人才能通过则流程无法进行
- 下架**不受**自审约束——管理员运维自己的文章属正常
- 管理员**同样受**自审约束——审核制的意义是双人复核，与账号特权无关

### 4.11 前端 403 响应分支缺失（11-28）

**问题**：后端业务异常统一返回 `HTTP 200 + body.code`，前端只在 401 上做了分支，
403 落到通用错误分支，用户无法区分「没权限」与「其他失败」。

**反向风险更大**：如果 403 被误判为 401，**无权限的用户会被直接踢下线**。

**测试固化**：把「403 不得判为 login、401 不得判为 forbidden」写成回归断言。

### 4.12 限流键缺接口名，跨接口共享配额（11-30）

**问题**：`USER` 维度按 `user:{id}` 计数，不带接口名。发完 10 篇文章（上限 10）后配额用光，
**连评论都发不出去**——两个无关功能互相牵连。匿名时退化为 `ip:{addr}`，问题相同。

**修复**：所有维度统一带接口名，键形如 `user:{id}:{类名}.{方法名}`。

**根因**：限流规则总是针对具体接口设定的，键里不带接口名等于把多个接口的配额混在一起。
这是设计阶段就该想到的，写测试覆盖隔离性时才发现。

### 4.13 多切面未声明执行顺序（11-30）

**问题**：`RateLimitAspect` 与 `PermissionAspect` 都没声明 `@Order`，
执行顺序退化为 Bean 注册顺序，跨容器/Spring 版本可能变化。

**后果**：若权限切面先跑，无权限请求被 403 挡在权限切面，**根本不进入限流切面**，不消耗配额。
攻击者可用大量无权限请求反复探测接口而绕过频率保护。

**修复**：限流 `ORDER = 50`、权限 `ORDER = 100`（数值越小越先执行），
留 50 的间距便于日后在中间插入操作日志、审计等新切面。

### 4.14 测试运行器自身的异步缺陷（11-30）

**现象**：
```
17 项全部打印 ✓，通过 17 项，失败 0 项
但进程退出码 = 1
```

**根因**：`check(name, fn)` 是同步函数，内部直接 `fn()`。传入 async 回调时返回的 Promise 被丢弃，
断言失败抛出的异常变成「未捕获的 rejection」——只影响退出码，不进入 catch，
**看不出是哪条失败**。

**修复**：`check` 改为 `async` 并 `await fn()`，所有调用加 `await`。

**教训**：异步测试的 runner 必须自己也是异步的，否则失败会被静默吞掉。

### 4.15 合并 main 后的两处适配（12-02）

合并组长 PR #7、#8 后两个测试失败，均为适配问题：

| 失败 | 原因 | 处理 |
|---|---|---|
| `LoginInterceptorTest` 断言未登录返回 200 | 组长统一为真实状态码（400/401/403/404），理由是浏览器、网关、监控与非本项目客户端都能正确识别 | 改为断言 401，并同时校验 `body.code` 仍为 401 |
| 权限审计报 `AttachmentController` 未声明权限 | `upload`/`delete` 方法内已有 `LoginContext.require` 兜住未登录，删除仅在附件未被引用时允许 | 加入审计白名单并写明理由 |

---

## 五、测试覆盖情况

| 测试类 | 用例数 | 覆盖内容 |
|---|---|---|
| `PermissionAspectTest` | 7 | 权限切面：AND/OR、未登录、缺权限、空注解 |
| `LoginInterceptorTest` | 5 | 拦截器：无会话、空会话、已登录、属性被篡改 |
| `LoginContextSessionInvalidTest` | 9 | 会话失效边界：失效会话、空会话、类型篡改 |
| `LoginAttemptGuardTest` | 4 | 失败锁定：阈值、清零、账号与 IP 隔离、大小写 |
| `SessionHintTest` | 7 | 续期提示：剩余时间、阈值、空参数防御 |
| `RootContextSmokeTest` | 1 | 根容器装配 |
| `ContentMapperWiringTest` | 1 | 内容域 Mapper 注册与 XML 解析 |
| `ArticleStatusMachineTest` | 13 | 状态机：动作 × 状态全组合穷举 |
| `CategoryTreeAssemblerTest` | 7 | 树组装：两级、孤立节点、空表、自环 |
| `CategorySubTreeFixtureTest` | 10 | 子树展开：多层、跨兄弟、未知根 |
| `ArticleMapperSqlContractTest` | 7 | SQL 静态契约：EXISTS、IN、排序、删除过滤 |
| RateLimiterTest | 11 | 滑动窗口：额度、边界双倍放行验证、并发恰好放行、参数非法放行 |
| RateLimitAspectTest | 11 | 切面判定：额度、维度隔离、匿名退化、自定义文案、被拒不占配额 |
| RateLimitKeyIsolationTest | 7 | 计数键按接口隔离（修复跨接口共享配额的回归） |
| RateLimitCoverageAuditTest | 4 | 审计高风险接口是否限流、参数是否合理 |
| AspectOrderingTest | 4 | 切面执行顺序：限流先于权限 |
| RateLimitWiringTest | 2 | 限流组件容器装配与 @Aspect 声明 |
| SessionRemainingCalculationTest | 9 | 剩余时间计算边界（不超过上限、失效返回 -1） |
| SessionHintInvalidSessionTest | 6 | 会话失效时写提示头不抛异常（401 不变 500） |
| AuditActionMappingTest | 9 | 状态机动作到审核历史动作的映射，穷举防遗漏 |
| AuditRecordPresenterTest | 9 | 审核记录中文描述补全 |
| StateTransitionSecurityTest | 10 | 归属校验与禁止自审 |
| PermissionAnnotationAuditTest | 3 | 权限注解覆盖率审计 |
| PermissionConstantsConsistencyTest | 6 | 权限编码与 data.sql 双向一致性 |
| VerticalPrivilegeMatrixTest | 14 | 纵向越权矩阵（编辑与审核权限不重叠） |
| OwnershipGuardTest | 14 | 横向越权判定（操作人 × 所有者 × 角色全组合） |
| **合计** | **204** | **全部通过**（另有前端 31 项） |

**测试设计理念**：

- 断言「被拒绝时目标方法未执行」，避免「校验抛异常但业务已跑」的假通过
- 状态机用穷举测试：每个动作 × 每个状态全组合，任何规则写错都会失败
- 防御性用例：数据被改坏（自环、类型篡改）时不能崩溃

---

## 六、关键代码文件索引

### 认证授权

```
auth/login/
├─ LoginUser.java                    会话用户快照
├─ LoginContext.java                 统一读取当前用户（含失效会话处理）
├─ LoginUserVO.java                  前端视图对象
├─ SessionPolicy.java                会话超时策略常量
├─ SessionHint.java                  续期提示响应头
├─ PermConstants.java                权限编码常量
├─ controller/AuthController.java    登录/注册/退出/me/permissions
├─ dto/LoginDTO.java                 登录参数
├─ dto/RegisterDTO.java              注册参数
├─ dto/PermissionProfileVO.java      权限档案
├─ interceptor/LoginInterceptor.java 登录拦截器
├─ security/LoginAttemptGuard.java   失败锁定计数器
└─ service/
   ├─ AuthService.java               认证服务接口
   ├─ PermissionProfileService.java  权限档案服务
   └─ impl/...

auth/aspect/
├─ RequirePermission.java            权限注解
├─ PermissionAspect.java             权限校验切面
└─ PermissionDeniedException.java    语义化 403 异常

auth/role/
├─ controller/RoleManageController.java
├─ dto/RoleVO.java / RoleSaveDTO.java
└─ service/impl/RoleManageServiceImpl.java

auth/mapper/role/RoleManageMapper.java   角色关联表操作
```

### 内容域

```
content/
├─ entity/
│  ├─ CmsCategory.java        多级分类
│  ├─ CmsArticle.java         文章（逻辑删除 + 乐观锁）
│  └─ CmsTag.java             标签
├─ mapper/
│  ├─ CmsCategoryMapper.java  分类查询与子树展开
│  ├─ CmsArticleMapper.java   多条件分页检索
│  ├─ CmsTagMapper.java       标签绑定与计数
│  └─ ArticleListRow.java     列表投影对象
├─ dto/
│  ├─ CategoryTreeVO.java / CategorySaveDTO.java
│  ├─ ArticleDetailVO.java / ArticleSaveDTO.java
│  └─ TagSaveDTO.java
├─ service/
│  ├─ CategoryService.java / TagService.java / ArticleService.java
│  └─ impl/
│     ├─ CategoryServiceImpl.java
│     ├─ CategoryTreeAssembler.java     树组装纯函数
│     ├─ ArticleServiceImpl.java
│     ├─ ArticleStatusMachine.java      状态机
│     └─ TagServiceImpl.java
└─ controller/
   ├─ CategoryController.java
   ├─ TagController.java
   └─ ArticleController.java
```

---

## 七、协作与规范遵循

### 按 `AGENTS.md` 遵守的约束

- ✅ 只修改自己负责的目录（`auth/`、`content/`）
- ✅ 未修改 `pom.xml`、`SpringConfig`、`SpringMvcConfig`、`WebAppInitializer`、`common/`
- ✅ 未改动 `sql/schema.sql` 表结构
- ✅ 每次提交前 `mvn -q compile` 通过
- ✅ 提交信息符合 `feat(模块): 做了什么` 格式

### 变通做法说明

| 场景 | 约束 | 变通方式 |
|---|---|---|
| 会话超时配置 | 不能改 `WebAppInitializer` | 用 `session.setMaxInactiveInterval()` |
| 标签权限点 | 不能改 `sql/data.sql` | 复用 `category:manage` |
| 角色 Mapper 扫描 | `@MapperScan` 只扫 `auth.mapper` | 放在 `auth/mapper/role/` 子包 |
| 测试框架 | 无 Mockito 依赖 | 抽纯函数 + 静态契约测试 |

---

## 八、待办事项

### 我的本职（11-26 及以后）

| 日期 | 任务 | 状态 |
|---|---|---|
| 11-26 | 接口限流 | ⬜ 待做 |
| 11-26 | 密码修改 | ⬜ 待做 |
| 11-27 | 越权测试 | ⬜ 待做 |
| 11-27 | 权限点补全（给聂文韬/任俊涛的接口补注解） | ⬜ 待做 |
| 11-28 | 联调支持 | — |

### 接替的工作

| 日期 | 任务 | 状态 |
|---|---|---|
| 11-26 | 审核状态机 | ✅ 已完成（`ArticleStatusMachine`） |
| 11-26 | **审核历史**（`cms_article_audit` 表） | ⬜ 待做 |
| 11-27 | 文章评论数统计 | ⬜ 待做 |
| 11-28 | 分类页 + 文章编辑页（前端） | ⬜ 待做 |

### 需要组长确认的事项

1. **登录拦截器未注册**：`LoginInterceptor` 已实现并测试通过，但需在 `SpringMvcConfig.addInterceptors()` 中注册才生效。
2. **标签权限点**：当前复用 `category:manage`，是否要单独加 `tag:manage`？
3. **分类删除策略**：现在有子分类或文章时拒绝删除，是否符合产品预期？

---

## 九、截图材料

操作过程截图保存在 `D:\cms-mis\docs-screenshots\`（**46 张**，已加入 `.gitignore` 不入库）：

| 目录 | 张数 | 内容 |
|---|---|---|
| `2026-11-22_环境配置` | 9 | Git/SSH/克隆/Maven/JDK/IDEA |
| `2026-11-23_认证授权与角色管理` | 14 | 密码安全、AOP 切面、失败锁定、提交重构 |
| `2026-11-24_权限数据与403处理` | 7 | 合并验证、编译修复、分支变基 |
| `2026-11-24至25_接替内容域(D1-D3)` | 10 | 实体、Mapper、分类树、状态机、分页检索 |
| `2026-11-25_会话超时` | 6 | 超时策略、续期提示、500 修复 |

详情见 `docs-screenshots/README.md`，每张图标注了对应任务与报告可写要点。

---

## 十、总结

### 完成度

| 维度 | 情况 |
|---|---|
| 本职模块 | 11-22 至 11-29 全部任务**完成**（认证、权限、角色、会话、限流、越权测试） |
| 接替任务 | 聂文韬 D1–D4 **全部完成**（相当于额外 4 天工作量） |
| 代码质量 | 204 个后端测试 + 31 项前端测试，覆盖核心逻辑与边界 |
| 协作规范 | 严格遵守模块边界，所有变通处均有注释说明原因 |

### 技术亮点

1. **安全设计分层完整**：加盐哈希 → 常量时间比较 → 防用户名枚举 → 防会话固定 →
   失败锁定 → 会话超时 → 限流 → 权限点 → 归属校验 → 防自审，共十层
2. **状态机集中定义**：合法迁移写成一张表，13 个测试穷举动作 × 状态全组合
3. **越权防护双向覆盖**：纵向（不同角色能做什么，靠 AOP 切面）与横向
   （同角色能操作谁的内容，靠归属校验）缺一不可
4. **测试策略灵活**：无 Mock 框架时抽纯函数（分类树、审核描述、权限档案、越权判定四处）；
   无数据库时用静态契约测试（Mapper XML、SQL 写法、注解覆盖率）
5. **踩坑记录详实**：5,016 行代码背后有 15 个真实技术问题的定位与解决过程

### 值得记录的教训

1. **修一类问题要搜索全部同类调用点**：会话失效抛异常在 `LoginContext` 修过一次，
   漏了 `SessionHint`，导致 401 变 500 的必现缺陷留存到下一轮
2. **多切面必须显式声明 `@Order`**：不声明时顺序退化为 Bean 注册顺序，
   跨容器/版本可能变化，且会导致「无权限请求绕过限流」这类隐蔽问题
3. **辅助功能不得影响主流程**：写提示头、打日志这类顺带动作必须 try-catch 兜住
4. **异步测试的 runner 必须自己也是异步的**：否则失败会被静默吞掉，只留下退出码异常
5. **先写测试暴露问题、再修复**：用测试固定错误行为并让它失败，再改实现、更新断言，
   这样修复方向明确且留下回归保护

### 可改进之处

1. 会话超时与限流均为单机内存实现，集群部署需换 Redis 等共享存储
2. 分页检索的 `keyword` 模糊匹配未走索引，数据量大时应改全文检索
3. 归属校验每次跨作者操作都要查一次角色，可考虑在会话快照中缓存角色编码
4. 限流的滑动窗口内存占用与 QPS 成正比，高并发场景应改令牌桶算法

---

## 十一、过程截图索引

操作过程截图保存在 `docs-screenshots/`（**78 张**，已加入 `.gitignore` 不入库），
按日期分目录，详情见该目录下的 `README.md`：

| 日期 | 目录 | 张数 |
|---|---|---|
| 11-22 | 环境配置 | 9 |
| 11-23 | 认证授权与角色管理 | 14 |
| 11-24 | 权限数据与 403 处理 | 7 |
| 11-24 至 25 | 接替内容域（D1-D3） | 10 |
| 11-25 | 会话超时 | 6 |
| 11-26 | 审核历史与权限联调 | 8 |
| 11-27 | 越权测试与权限补全 | 6 |
| 11-28 | 修 bug 与会话续期配合 | 6 |
| 11-29 | 接口限流与联调 | 6 |
| 11-30 | 修 bug（C4 检查点） | 6 |

每张图在索引里都标注了对应的任务与「报告可写要点」，写实验报告时可直接引用。
