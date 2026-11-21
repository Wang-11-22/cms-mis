-- ============================================================
-- cms-mis 数据库结构（8 张表）
-- 执行：mysql -uroot -p < sql/schema.sql
-- ============================================================
CREATE DATABASE IF NOT EXISTS ssm_cms
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE ssm_cms;

SET NAMES utf8mb4;

DROP TABLE IF EXISTS sys_oper_log;
DROP TABLE IF EXISTS cms_article;
DROP TABLE IF EXISTS cms_category;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

-- 1. 用户
CREATE TABLE sys_user (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username        VARCHAR(50)     NOT NULL                COMMENT '登录名',
    password        CHAR(64)        NOT NULL                COMMENT 'SHA-256(salt+明文) 十六进制',
    salt            VARCHAR(32)     NOT NULL                COMMENT '密码盐',
    real_name       VARCHAR(50)     NOT NULL                COMMENT '真实姓名',
    email           VARCHAR(100)             DEFAULT NULL   COMMENT '邮箱',
    phone           VARCHAR(20)              DEFAULT NULL   COMMENT '手机号',
    status          TINYINT         NOT NULL DEFAULT 1      COMMENT '1 启用 / 0 禁用',
    last_login_time DATETIME                 DEFAULT NULL   COMMENT '最后登录时间',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 角色
CREATE TABLE sys_role (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    role_code   VARCHAR(50)     NOT NULL COMMENT '角色编码，如 ADMIN',
    role_name   VARCHAR(50)     NOT NULL COMMENT '角色名称',
    description VARCHAR(200)             DEFAULT NULL,
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 禁用',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 3. 权限点
CREATE TABLE sys_permission (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    perm_code   VARCHAR(64)     NOT NULL COMMENT '权限编码，如 article:audit',
    perm_name   VARCHAR(64)     NOT NULL COMMENT '权限名称',
    module      VARCHAR(32)     NOT NULL COMMENT '所属模块',
    description VARCHAR(200)             DEFAULT NULL,
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_code (perm_code),
    KEY idx_perm_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点表';

-- 4. 用户-角色
CREATE TABLE sys_user_role (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED NOT NULL,
    role_id     BIGINT UNSIGNED NOT NULL,
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_ur_role (role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 5. 角色-权限
CREATE TABLE sys_role_permission (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    role_id     BIGINT UNSIGNED NOT NULL,
    perm_id     BIGINT UNSIGNED NOT NULL,
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_perm (role_id, perm_id),
    KEY idx_rp_perm (perm_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- 6. 分类（多级，自关联；根节点 parent_id = 0，故不建自引用外键）
CREATE TABLE cms_category (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父分类，0 表示根节点',
    name        VARCHAR(64)     NOT NULL COMMENT '分类名称',
    code        VARCHAR(64)     NOT NULL COMMENT '分类编码',
    sort        INT             NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_code (code),
    KEY idx_category_parent (parent_id, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容分类表';

-- 7. 文章
CREATE TABLE cms_article (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    title         VARCHAR(200)    NOT NULL COMMENT '标题',
    summary       VARCHAR(500)             DEFAULT NULL COMMENT '摘要',
    content       MEDIUMTEXT               COMMENT '正文',
    category_id   BIGINT UNSIGNED NOT NULL COMMENT '分类',
    author_id     BIGINT UNSIGNED NOT NULL COMMENT '作者',
    status        TINYINT         NOT NULL DEFAULT 0 COMMENT '0 草稿 / 1 待审 / 2 已发布 / 3 已下架',
    view_count    INT             NOT NULL DEFAULT 0,
    publish_time  DATETIME                 DEFAULT NULL,
    audit_by      BIGINT UNSIGNED          DEFAULT NULL COMMENT '审核人',
    audit_time    DATETIME                 DEFAULT NULL,
    audit_remark  VARCHAR(200)             DEFAULT NULL COMMENT '审核意见',
    deleted       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：1 已删除',
    version       INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_article_status (status, deleted),
    KEY idx_article_category (category_id),
    KEY idx_article_author (author_id),
    KEY idx_article_publish (publish_time),
    CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES cms_category (id),
    CONSTRAINT fk_article_author FOREIGN KEY (author_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章表';

-- 8. 操作日志
CREATE TABLE sys_oper_log (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED          DEFAULT NULL,
    username    VARCHAR(50)              DEFAULT NULL,
    module      VARCHAR(32)     NOT NULL COMMENT '模块，如 文章管理',
    operation   VARCHAR(64)     NOT NULL COMMENT '操作，如 发布文章',
    method      VARCHAR(200)             DEFAULT NULL COMMENT '类名.方法名',
    request_uri VARCHAR(200)             DEFAULT NULL,
    params      TEXT                     COMMENT '请求参数（脱敏后）',
    ip          VARCHAR(64)              DEFAULT NULL,
    cost_ms     BIGINT                   DEFAULT NULL COMMENT '耗时（毫秒）',
    success     TINYINT         NOT NULL DEFAULT 1 COMMENT '1 成功 / 0 失败',
    error_msg   VARCHAR(500)             DEFAULT NULL,
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_log_create (create_time),
    KEY idx_log_username (username),
    KEY idx_log_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';