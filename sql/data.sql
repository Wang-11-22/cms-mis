-- ============================================================
-- cms-mis 初始化数据
-- 执行：mysql -uroot -p < sql/data.sql
-- 演示账号：admin/admin123  editor/editor123  auditor/audit123
-- 密码存储：SHA-256(salt + 明文) 的十六进制小写
-- ============================================================
USE ssm_cms;

SET NAMES utf8mb4;

-- 角色
INSERT INTO sys_role (id, role_code, role_name, description) VALUES
(1, 'ADMIN',   '管理员',  '拥有全部权限'),
(2, 'EDITOR',  '编辑',    '负责内容创建与发布'),
(3, 'AUDITOR', '审核员',  '负责内容审核与日志查看');

-- 权限点
INSERT INTO sys_permission (id, perm_code, perm_name, module) VALUES
(1, 'article:add',     '新增文章', '内容管理'),
(2, 'article:edit',    '编辑文章', '内容管理'),
(3, 'article:publish', '发布文章', '内容管理'),
(4, 'article:audit',   '审核文章', '内容管理'),
(5, 'article:delete',  '删除文章', '内容管理'),
(6, 'category:manage', '分类管理', '内容管理'),
(7, 'log:view',        '日志查看', '系统管理'),
(8, 'user:manage',     '用户管理', '系统管理');

-- 用户（密码 = SHA-256(salt+明文)）
INSERT INTO sys_user (id, username, password, salt, real_name, email, status) VALUES
(1, 'admin',   '6f3addecb8ed328b7dab6f9faa6596381d9811f4ddea7f4941c5e72b37f53871', 'cms2026a', '系统管理员', 'admin@cms.local',   1),
(2, 'editor',  'b63578fd6b9e7889f09f534622f711e687377d30c7c710552e834a2ec656f6c6', 'cms2026e', '内容编辑',   'editor@cms.local',  1),
(3, 'auditor', 'a9d5bf7a8ecccc20ceae54d71d2849f9d431290bf3c403d7423c784bb796c027', 'cms2026u', '内容审核',   'auditor@cms.local', 1);

-- 用户-角色
INSERT INTO sys_user_role (user_id, role_id) VALUES (1,1),(2,2),(3,3);

-- 角色-权限
INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),
(2,1),(2,2),(2,3),(2,6),
(3,4),(3,7);

-- 分类（两级）
INSERT INTO cms_category (id, parent_id, name, code, sort, status) VALUES
(1, 0, '新闻中心', 'news',        1, 1),
(2, 1, '公司新闻', 'news-company',1, 1),
(3, 1, '行业动态', 'news-industry',2, 1),
(4, 0, '技术文档', 'tech',        2, 1),
(5, 4, '后端开发', 'tech-backend',1, 1),
(6, 4, '前端开发', 'tech-frontend',2, 1);

-- 文章（不同状态，便于演示审核流）
INSERT INTO cms_article (id, title, summary, content, category_id, author_id, status, publish_time) VALUES
(1, 'CMS 系统上线公告', '内容管理平台正式启用', '这是第一篇已发布文章，用于验证列表与详情。', 2, 2, 2, NOW()),
(2, '关于内容审核流程的说明', '待审核状态示例', '本文处于待审核状态，用于演示审核通过。', 3, 2, 1, NULL),
(3, '草稿：Spring 事务实践', '草稿状态示例', '这是一篇草稿，用于演示提交审核。', 5, 2, 0, NULL);