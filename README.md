# cms-mis · 企业级 CMS 内容管理系统

《JAVA 框架技术（一）》课程设计项目：基于 SSM 整合实现的企业级内容管理系统，覆盖用户与权限、分类与标签、文章审核、评论、附件、操作日志和统计。

## 技术栈

| 层 | 选型 |
|---|---|
| 构建 / 部署 | Maven（war）+ 外部 Tomcat 9 |
| 后端 | Spring 5.3.31 + Spring MVC + MyBatis-Plus 3.5.5 |
| 数据库 | MySQL 8.0（utf8mb4） |
| 连接池 | Druid |
| 前端 | Vue 3 + Vite + Element Plus + Pinia + Vue Router，构建产物随 war 同源部署 |
| 其他 | Jackson、Hibernate Validator、Logback、Lombok |

> 课程要求：使用 SSM 手写整合，不使用 Spring Boot。

## 环境要求

| 组件 | 版本 |
|---|---|
| JDK | 21 |
| Maven | 3.8+ |
| MySQL | 8.0 |
| Tomcat | 9.0（需支持 JDK 21） |
| Node.js | 18+（仅重新构建前端时需要） |

## 目录结构

```text
cms-mis
├─ pom.xml
├─ src/main/java/com/lab/cms/
│  ├─ config/        Spring、Spring MVC、MyBatis-Plus 配置
│  ├─ common/        统一返回、错误码、全局异常、校验、工具类
│  ├─ auth/          用户、角色、权限、登录、AOP 权限校验
│  ├─ content/       分类、文章、标签、审核、评论
│  ├─ log/           操作日志注解、切面、查询
│  ├─ attachment/    附件上传、下载、删除
│  └─ stats/         工作台统计
├─ src/main/resources/     Mapper XML、日志配置、数据源配置
├─ src/main/webapp/        前端构建产物与 WEB-INF
└─ frontend/               Vue 3 源码
```

数据库建表与初始化脚本见交付包 `02-数据库脚本`。

## 小组分工

| 学号 | 姓名 | 负责内容 |
|---|---|---|
| 20241884 | 王傲天（组长） | 工程架构、13 张表设计、公共机制、用户管理、操作日志、附件、统计、前端基建、部署与文档 |
| 20241881 | 马孜彧 | 注册登录、会话与登录拦截、`@RequirePermission` 权限切面、角色与权限 |
| 20241882 | 聂文韬 | 分类、标签、文章管理、审核状态机、分类页与文章编辑页 |
| 20241883 | 任俊涛 | 评论、列表与日志页面、N+1 优化、接口用例与部署验证 |

## 数据库初始化

先创建数据库：

```sql
CREATE DATABASE ssm_cms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

再执行交付包中的脚本：

```text
02-数据库脚本/schema.sql
02-数据库脚本/data.sql
```

## 数据源配置

源码只提供模板 `src/main/resources/jdbc.properties.example`，复制为同目录的 `jdbc.properties` 后填写本机信息：

```properties
jdbc.driver=com.mysql.cj.jdbc.Driver
jdbc.url=jdbc:mysql://localhost:3306/ssm_cms?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=你的数据库密码
```

`jdbc.properties` 已在 `.gitignore` 中排除，不要提交真实密码。

## 构建

```bash
mvn clean package -DskipTests
```

产物：`target/cms-mis.war`。

### 前端构建（可选）

前端源码在 `frontend`，构建产物直接输出到 `src/main/webapp`：

```bash
cd frontend
npm install
npm run build
```

构建后重新执行 `mvn package`。

## 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `Admin@2026` | 管理员，全部权限 |
| `editor` | `Editor@2026` | 内容编辑 |
| `auditor` | `Auditor@2026` | 内容审核、日志查看 |

数据库只保存 `SHA-256(salt + 明文)`，不保存明文密码。

## 部署到 Tomcat 9

1. `mvn clean package -DskipTests` 得到 `target/cms-mis.war`；
2. 把 war 复制到 `%CATALINA_HOME%\webapps\`；
3. 启动 Tomcat，访问 `http://localhost:8080/cms-mis/`；如果重命名为 `ROOT.war`，访问 `http://localhost:8080/`；
4. 前端接口使用相对路径 `./api`，部署在根上下文或 `/cms-mis` 都可以。

IDEA 本地运行时，Deployment 选择 `cms-mis:war exploded`，Application context 填 `/` 或 `/cms-mis` 均可。

## 附件目录

默认保存到当前用户主目录下的 `cms-mis-upload`：

```text
C:\Users\你的用户名\cms-mis-upload\年\月\日\UUID.ext
```

可以在 `jdbc.properties` 中增加 `upload.dir=自定义绝对路径` 覆盖，数据库只保存相对路径。

## 接口清单

完整接口列表见 `API.md`，包含路径、权限码与是否记录操作日志。
