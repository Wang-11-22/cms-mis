# 开发环境准备

本文档只说明本地把项目跑起来所需的步骤，不包含任何仓库地址、账号或密钥。

## 1. 安装软件

| 软件 | 版本 |
|---|---|
| JDK | 21 |
| Maven | 3.8+ |
| MySQL | 8.0 |
| Tomcat | 9.0（支持 JDK 21） |
| Node.js（可选，重新构建前端时需要） | 18+ |

## 2. 初始化数据库

```sql
CREATE DATABASE ssm_cms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

依次执行交付包 `02-数据库脚本` 中的 `schema.sql`、`data.sql`。

## 3. 配置数据源

把 `src/main/resources/jdbc.properties.example` 复制为同目录的 `jdbc.properties`，填写本机 MySQL 账号密码：

```properties
jdbc.username=root
jdbc.password=你的密码
```

模板中的 URL 已带 `allowPublicKeyRetrieval=true`，可避免 MySQL 8 的 `Public Key Retrieval is not allowed`。

## 4. 启动

```bash
mvn clean package -DskipTests
```

把 `target/cms-mis.war` 放入 Tomcat 的 `webapps`，启动后访问：

```text
http://localhost:8080/cms-mis/
```

也可以直接在 IDEA 中配置 Tomcat 9，Deployment 选择 `cms-mis:war exploded`，Application context 填 `/cms-mis` 或 `/`。

## 5. 常见问题

| 现象 | 处理 |
|---|---|
| 启动报缺少 `jdbc.properties` | 按第 3 步复制模板并填写 |
| 登录 500，日志有 `Public Key Retrieval is not allowed` | 确认 URL 带 `allowPublicKeyRetrieval=true` |
| 页面能开但接口 404 | 检查 Application context 与访问路径是否一致 |
| 上传失败 | 确认 `upload.dir` 指向可写目录，默认在用户主目录下 |
