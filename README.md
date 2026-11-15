# cms-mis · 企业级 CMS 内容管理系统

《JAVA框架技术（一）》课程设计项目。题目为“基于实验二 SSM 整合升级 · 企业级 CMS 内容管理系统”，
在实验二的 SSM 整合经验基础上**重新实现**，覆盖用户权限、内容分类、文章审核、操作日志与进阶数据访问。

## 技术栈

| 层 | 选型 |
|---|---|
| 构建 / 部署 | Maven（war）+ 外部 Tomcat 9 |
| 后端 | Spring 5.3.31 + Spring MVC + MyBatis-Plus 3.5.5 |
| 数据库 | MySQL 8.0（utf8mb4） |
| 前端 | Vue 3 + Vite + Element Plus（构建产物随 war 同源部署） |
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
| 20241884 | 王傲天 | 组长 | 工程架构、数据库设计、公共机制、操作日志、设计图、文档统稿、仓库管理 | `config/`、`common/`、`log/`、`sql/`、`docs/` |
| 20241881 | 马孜彧 | 组员 | 认证与权限（RBAC、登录拦截、AOP 权限校验） | `auth/` |
| 20241882 | 聂文韬 | 组员 | 内容域（分类树、文章管理、审核流、分页检索） | `content/` |
| 20241883 | 任俊涛 | 组员 | 进阶与联调（N+1 优化、前端页面、ApiFox、测试用例、部署） | `web/`、`frontend/`、`docs/api/` |

## 开发约定

提交代码前请阅读 [AGENTS.md](AGENTS.md)：包结构、命名规范、统一返回体、禁止事项。
设计文档与电子报告随项目电子版单独提交，`docs/` 目录不入库。

## 构建

```bash
mvn clean package
```

产物：`target/cms-mis.war`。

## 部署（Tomcat 9）

1. 将 `target/cms-mis.war` 复制到 `%CATALINA_HOME%\webapps\`
2. 启动 Tomcat：`bin\startup.bat`
3. 访问 `http://localhost:8080/cms-mis/`

> 本地数据库口令写在 `src/main/resources/jdbc.properties`（已被 `.gitignore` 排除），
> 参考 `jdbc.properties.example` 复制后填写。