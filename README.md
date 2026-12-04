# cms-mis · 企业级 CMS 内容管理系统

《JAVA框架技术（一）》课程设计项目。题目为“基于实验二 SSM 整合升级 · 企业级 CMS 内容管理系统”，
在实验二的 SSM 整合经验基础上**重新实现**，覆盖用户权限、内容分类、文章审核、操作日志与进阶数据访问。

## 技术栈

| 层 | 选型 |
|---|---|
| 构建 / 部署 | Maven（war）+ 外部 Tomcat 9 |
| 后端 | Spring 5.3.31 + Spring MVC + MyBatis-Plus 3.5.5 |
| 数据库 | MySQL 8.0（utf8mb4） |
| 前端 | Vue 3 + Vite + Element Plus + Pinia + Vue Router（构建产物随 war 同源部署） |
| 其他 | Druid、Jackson、Hibernate Validator、Logback、Lombok |

> 课程要求：必须使用 SSM 手写整合，不得使用 Spring Boot。

## 环境要求

| 组件 | 版本 |
|---|---|
| JDK | 21 |
| Maven | 3.8+ |
| MySQL | 8.0 |
| Tomcat | 9.0.85+（需支持 JDK 21） |
| Node.js | 18+（仅前端构建需要） |

## 目录结构

```text
cms-mis
├─ pom.xml
├─ sql/                         建表与初始化脚本（待补充）
├─ src/main/java/com/lab/cms/
│  ├─ config/                   Spring / Spring MVC / MyBatis-Plus 配置
│  ├─ common/                   统一返回、错误码、全局异常、校验
│  ├─ auth/                     用户、角色、权限、登录、AOP 权限校验
│  ├─ content/                  分类、文章、审核流
│  ├─ log/                      操作日志切面
│  └─ web/                      页面与接口控制器
├─ src/main/resources/          日志、数据源配置
├─ src/main/webapp/             前端构建产物与 WEB-INF
└─ frontend/                    Vue 3 源码（待补充）
```

## 小组分工

| 学号 | 姓名 | 角色 | 负责模块 | 主要目录 |
|---|---|---|---|---|
| 20241884 | 王傲天 | 组长 | 工程架构、8 表设计、公共机制（统一返回/异常/校验）、操作日志切面与日志查询、**用户与角色管理**、前端工程基建、设计图、文档统稿、仓库与交付 | `config/`、`common/`、`log/`、`auth/user`、`frontend/`（基建）、`sql/`、`docs/` |
| 20241881 | 马孜彧 | 组员 | 认证与授权：注册/登录/退出、登录拦截器、`@RequirePermission` + AOP 权限校验 | `auth/login`、`auth/aspect` |
| 20241882 | 聂文韬 | 组员 | 内容域：多级分类、文章管理、审核状态机、分页多条件检索，及分类页与文章编辑页 | `content/`、`views/CategoryList.vue`、`views/ArticleEdit.vue` |
| 20241883 | 任俊涛 | 组员 | 进阶与联调：N+1 优化、文章列表页与日志页、ApiFox 用例、测试用例、部署验证 | `views/ArticleList.vue`、`views/LogList.vue`、`docs/api/` |

> 分工原则：横切公共能力（配置、公共机制、日志、用户与角色、前端基建、交付）由组长承担；
> 业务域（认证授权、内容管理）由组员按模块独立完成。前端采用「组长搭骨架、组员填页面」。

## 分支与提交约定

> 说明：当前仓库为 GitHub 免费账号下的私有仓库，平台不支持分支保护强制（Ruleset / Classic 均需 Pro/Team）。
> 因此以下规则由组内约定执行，合并权由组长把关。

| 规则 | 内容 |
|---|---|
| 分支命名 | `feat/<模块>-<功能>`，例如 `feat/auth-login`、`feat/content-audit` |
| 主干 | `main` 只接受 Pull Request 合并，**任何人不得直接 push** |
| 合并权 | 仅组长（王傲天）审核并合并 PR |
| 禁止 | 禁止 `git push -f`、`git reset --hard` 到公共分支 |
| 提交信息 | `feat(模块): 做了什么` / `fix(模块): 修了什么` / `docs:` / `chore:` |
| 频率 | 每日至少一次 push，禁止攒到最后集中提交 |

误推 main 的补救：使用 `git revert <commit>` 生成反向提交，**不要**用 `push -f` 抹掉历史。

## 开发约定

提交代码前请阅读 [AGENTS.md](AGENTS.md)：包结构、命名规范、统一返回体、禁止事项。
设计文档与电子报告随项目电子版单独提交，`docs/` 目录不入库。

## 数据库初始化

```bash
mysql -uroot -p < sql/schema.sql
mysql -uroot -p < sql/data.sql
```

演示账号：`admin/Admin@2026`（管理员）、`editor/Editor@2026`（编辑）、`auditor/Auditor@2026`（审核员），密码均满足 8-32 位且包含字母、数字与符号。
密码以 `SHA-256(salt + 明文)` 存储，数据库中不保存明文。

## 构建

```bash
mvn clean package
```

产物：`target/cms-mis.war`。

### 前端构建

前端产物直接输出到 `src/main/webapp`，随 war 一起打包，不需要单独拷贝：

```bash
cd frontend
npm install          # 首次
npm run build        # 先清空 assets 再构建
```

开发调试用 `npm run dev`（端口 5173，`/api` 代理到 8080），改代码热更新。

## 接口清单

完整接口列表见 [API.md](API.md)（由代码扫描生成，共 58 个接口，含路径、权限码与是否记录操作日志）。
## 演示账号

数据库初始化后可直接登录（库中只存 SHA-256(salt+明文)，不存明文）：

| 账号 | 密码 | 角色 | 可见菜单 |
|---|---|---|---|
| admin | `Admin@2026` | 管理员 | 工作台、文章管理、分类与标签、审核管理、用户管理、日志管理 |
| editor | `Editor@2026` | 编辑 | 工作台、文章管理、分类与标签 |
| auditor | `Auditor@2026` | 审核员 | 工作台、审核管理、日志管理 |

## 登录与权限

- 登录态存服务端 `HttpSession`，前端只用 `localStorage` 保存姓名、角色与权限码用于展示
- 后端 `LoginInterceptor` 拦截 `/api/**`，未登录返回 `{"code":401,...}`；登录、注册、健康检查放行
- 接口级权限由 `@RequirePermission` + AOP 切面校验；菜单与按钮为展示控制，不是安全边界
- 前端路由守卫在 `router/index.js` 的 `AUTH_ENABLED`；越权访问会被拦回工作台

## 部署（Tomcat 9）

本项目统一按**根上下文 `/`** 部署，访问路径为 `http://localhost:8080/`。

### IDEA 本地运行

1. Run/Debug Configurations 中选择 Tomcat 9
2. `Deployment` 标签添加 `cms-mis:war exploded`
3. `Application context` 填 `/`
4. 启动后访问 `http://localhost:8080/`

### 手动部署到独立 Tomcat

1. `mvn clean package` 得到 `target/cms-mis.war`
2. **将 war 重命名为 `ROOT.war`**，复制到 `%CATALINA_HOME%\webapps\`（覆盖原有的 ROOT）
3. `bin\startup.bat` 启动
4. 访问 `http://localhost:8080/`

> 重命名是为了让上下文保持为 `/`，与 IDEA 中的运行配置一致；
> 若不改名，应用会被部署到 `/cms-mis`，前端接口路径与静态资源路径都会失配。

> 本地数据库口令写在 `src/main/resources/jdbc.properties`（已被 `.gitignore` 排除），
> 参考 `jdbc.properties.example` 复制后填写。