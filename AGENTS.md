# CMS 课设项目约定（所有 AI 会话必须遵守）

## 技术栈

JDK 21 / Spring 5.3.31 / Spring MVC / MyBatis-Plus 3.5.5 / MySQL 8 / Tomcat 9 / war 包。
禁止引入 Spring Boot，禁止新增未经约定的第三方依赖（需要时先找王傲天加进 pom.xml）。

## 包结构

```text
com.lab.cms
├─ config/    配置类（王傲天）
├─ common/    Result、PageResult、ErrorCode、异常、校验（王傲天）
├─ auth/      用户/角色/权限、登录、拦截器、AOP 权限切面（马孜彧）
├─ content/   分类、文章、审核流（聂文韬）
├─ log/       操作日志切面（王傲天）
└─ web/       页面与接口控制器（任俊涛）
```

## 编码约定

- 分层：Controller → Service → Mapper；Controller 只做参数校验与返回包装
- 返回：一律 `Result<T>` / `PageResult<T>`，不直接把 Entity 返回给前端
- 异常：业务错误抛 `BusinessException(ErrorCode.XXX)`，禁止 try-catch 吞异常
- 命名：表前缀 `sys_` / `cms_`；类名 `XxxController` / `XxxService` / `XxxServiceImpl` / `XxxMapper`
- 日志：使用 slf4j，禁止 `System.out.println`
- 密码：加盐哈希存储，禁止明文
- 注释：类与公开方法写清职责；复杂 SQL 在 XML 中注释说明

## 硬性禁止

- 不得修改 `pom.xml`、`config/`、`common/` 下的公共类（仅王傲天可改）
- 不得删除他人模块的文件，不得跨包重构
- 不得执行 `git push -f`、`git reset --hard`，不得对公共分支 rebase
- 不得提交 `target/`、`.idea/`、`jdbc.properties`、`node_modules/`
- 不得在 JSP 或前端代码里写死权限判断替代后端校验

## 提交前自检

1. `mvn -q compile` 通过
2. 只提交本模块相关文件，`git status` 逐项确认
3. 提交信息格式：`feat(模块): 做了什么` / `fix(模块): 修了什么`