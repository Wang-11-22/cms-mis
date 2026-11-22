# 团队分工与计划（cms-mis）

> 面向人和 AI 共同使用。任何 AI 会话在改代码前，先读本文件与 `AGENTS.md`，确认自己负责的模块边界。

## 一、项目

《JAVA框架技术（一）》课程设计 · 企业级 CMS 内容管理系统，基于实验二 SSM 整合升级。
技术栈：**JDK 21 + Spring 5.3.31 + Spring MVC + MyBatis-Plus 3.5.5 + MySQL 8 + Tomcat 9（war）**，
前端 **Vue 3 + Vite + Element Plus + Pinia + Vue Router + axios**，构建产物打入 war 同源部署。
**严禁引入 Spring Boot / Spring Security / JPA**，三框架必须手写整合。

规模：13 张表、约 45 个接口、7 个前端页面。
交付：2026-12-05 前提交（代码 12-03 冻结）。

## 二、分工

| 学号 | 姓名 | 角色 | 负责模块 | 代码目录 |
|---|---|---|---|---|
| 20241884 | 王傲天 | 组长 | 架构、13 表设计、公共机制、用户与角色管理、操作日志、附件上传、统计接口、前端工程基建、部署交付 | `config/`、`common/`、`log/`、`auth/user`、`web/attachment`、`frontend/` 基建、`sql/` |
| 20241881 | 马孜彧 | 组员 | 认证与授权：注册、登录、退出、登录拦截器、`@RequirePermission` + AOP 权限校验、登录日志 | `auth/login`、`auth/aspect` |
| 20241882 | 聂文韬 | 组员 | 内容域：分类、标签、文章 CRUD、审核状态机与审核历史、评论管理、分页检索 | `content/`、`views/CategoryList.vue`、`TagList.vue`、`ArticleEdit.vue` |
| 20241883 | 任俊涛 | 组员 | 进阶与联调：N+1 优化、文章列表页、审核页、日志页、评论页、ApiFox 用例、测试用例、部署验证 | `views/ArticleList.vue`、`ReviewList.vue`、`LogList.vue`、`docs/api/` |

## 三、数据库（13 张表）

```
权限：sys_user / sys_role / sys_permission / sys_user_role / sys_role_permission
内容：cms_category / cms_article / cms_tag / cms_article_tag / cms_article_audit / cms_comment
其他：sys_attachment / sys_oper_log
```

## 四、时间线（2026-11-23 至 12-04）

| 日期 | 王傲天 | 马孜彧 | 聂文韬 | 任俊涛 |
|---|---|---|---|---|
| 11-23 | 用户与角色接口；标签 DDL（已完成） | 登录拦截器 | 分类接口、标签接口 | ApiFox 用例、评论表梳理 |
| 11-24 | 前端基建①（Vite/路由/axios/布局） | AOP 权限切面 | 文章 CRUD、标签绑定 | 文章列表页 |
| 11-25 | 前端基建②（登录页/菜单权限） | 权限数据与 403 联调 | 分页检索、按标签筛选 | 日志页、上传组件 |
| 11-26 | 用户管理页、附件上传接口 | 登录日志、会话超时 | 审核状态机与审核历史 | 审核页 |
| 11-27 | 操作日志切面与查询接口 | 修 bug、越权测试 | 评论接口（树形/审核） | N+1 优化、仪表盘 |
| 11-28 | 统计接口、打包部署 | 联调支持 | 分类页、文章编辑页 | 评论页、ApiFox 全量 |
| 11-29 | 跨模块联调（401/403/上传/异常） | 修 bug | 修 bug | 部署验证 |
| 11-30 | 接口收口、错误码统一 | 补测试 | 页面优化 | 测试用例 20 条 |
| 12-01 | 仪表盘页、接口文档导出 | 修 bug | 修 bug | 回归测试 |
| 12-02 | 全量自测 + 集中修复 | 半天修复 | 半天修复 | 半天修复 |
| 12-03 | 代码冻结、打包交付 | 停手 | 停手 | 停手 |
| 12-04 | 打印评分表、电子版提交、纸质交班长 | — | — | — |

## 五、分支模型（四人各一条长期分支）

**main 是集成分支，任何人不直接在上面开发。**

| 人 | 长期分支 | 说明 |
|---|---|---|
| 王傲天 | `feat/base` | 架构、公共机制、用户管理、日志、附件、前端基建 |
| 马孜彧 | `feat/auth-login` | 认证、拦截器、AOP 权限 |
| 聂文韬 | `feat/content` | 分类、标签、文章、审核、评论 |
| 任俊涛 | `feat/frontend` | 页面、N+1、ApiFox、测试 |

### 日常规则

1. 每天在自己分支上 `git pull`（拉 main）后开发，写完直接 `git push`，**不需要等 PR**
2. 提交信息：`feat(模块): 做了什么` / `fix(模块): 修了什么`
3. 提交前 `mvn -q compile` 必须通过
4. 只用 force push 推**自己的**分支，公共分支和 main 一律禁止

### 合并到 main 的四个检查点

| 检查点 | 时间 | 合并内容 |
|---|---|---|
| C1 | 11-24 晚 | 各人第一版功能（登录、分类、前端骨架） |
| C2 | 11-29 晚 | 内容域、权限、页面主体 |
| C3 | 12-01 晚 | 剩余功能与收口 |
| C4 | 12-03 | 冻结，只打 tag、打包交付 |

**合并方式：组长在 GitHub 上开 PR 合并，选 `Create a merge commit`，不要 Squash。**

> 为什么不能只在最后合并一次：四个人两周不合并，冲突会集中在最后一天爆发，
> 一旦解不完就没有可交付版本。四个检查点是"最少的同步次数"，不是额外负担。
## 六、每日节奏

1. 开工前 `git pull --rebase origin main`
2. 只改自己负责的目录，跨包改动先在群里沟通
3. 提交前 `mvn -q compile` 必须通过
4. 每晚 22:00 前 push，并说明：今天做了什么、明天做什么、卡在哪
5. 阻塞超过 2 小时上报组长

## 七、前端约定

- 技术栈固定 **Vue 3 + Vite + Element Plus + Pinia + Vue Router + axios**，不得引入其他 UI 库
- 页面统一用 `AppLayout`（侧边栏 + 顶栏），菜单按权限渲染
- 所有请求走 `src/api/request.js` 的 axios 实例，401 跳登录、403 提示无权限
- 富文本用 **wangEditor 5**（本地包，不用 CDN）
- 构建：`npm run build` 输出到 `src/main/webapp`，随 war 部署