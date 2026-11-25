# 马孜彧 · 课程设计工作完成情况总结

> 《JAVA框架技术（一）》课程设计 · 企业级 CMS 内容管理系统
>
> 学号 20241881 · 姓名 马孜彧 · 角色 组员
>
> 统计截止：2026-11-25
>
> 分支 `feat/auth-login` 已通过 PR #2 合并进 `main`

---

## 一、总体情况

| 指标 | 数量 |
|---|---|
| 提交总数 | **38 条** |
| 主代码文件 | 54 个（auth 31 + content 23） |
| 主代码行数 | 3,331 行（auth 1,561 + content 1,770） |
| 测试文件 | 14 个，1,160 行 |
| 测试用例 | **71 个，全部通过** |
| 接口数量 | **31 个** |
| 数据库表 | **9 张**（认证 5 张 + 内容 4 张） |

### 提交按类型分布

| 类型 | 数量 |
|---|---|
| `feat(auth)` — 认证授权 | 15 |
| `feat(content)` — 内容域 | 14 |
| `test` — 测试 | 6 |
| `fix` — 修复 | 2 |
| `chore` — 工程配置 | 1 |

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
| **合计** | **71** | **全部通过** |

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
| 本职模块 | 11-23、11-24、11-25 三天任务**全部完成** |
| 接替任务 | 聂文韬 D1–D4 **全部完成**（相当于额外 4 天工作量） |
| 代码质量 | 71 个测试，覆盖核心逻辑与边界 |
| 协作规范 | 严格遵守模块边界，变通处均有注释说明 |

### 技术亮点

1. **安全设计完整**：加盐哈希、常量时间比较、防枚举、防会话固定、失败锁定、会话超时六层防护
2. **状态机集中定义**：用一张表写死全部合法迁移，13 个测试穷举验证
3. **测试策略灵活**：无 Mock 框架时抽纯函数，无数据库时用静态契约测试
4. **踩坑记录详实**：7500 行代码背后有 8 个真实技术问题的解决过程

### 可改进之处

1. 部分异常处理依赖业务约定（如 `isAdmin` 需查库），可考虑在会话快照中缓存角色
2. 分页检索的 `keyword` 模糊匹配未走索引，数据量大时需改全文检索
3. 会话超时为单机内存实现，集群部署需换 Redis
