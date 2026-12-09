# 接口清单

> 由代码扫描生成，共 58 个接口。

## 附件管理（AttachmentController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| POST | `/api/attachments` | upload | 登录即可 | ✅ |
| GET | `/api/attachments/{id}` | detail | 登录即可 | — |
| GET | `/api/attachments` | list | 登录即可 | — |
| GET | `/api/attachments/{id}/download` | download | 登录即可 | — |
| DELETE | `/api/attachments/{id}` | delete | 登录即可 | ✅ |

## 认证（AuthController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| POST | `/api/auth/login` | login | 无需登录 | — |
| POST | `/api/auth/register` | register | 无需登录 | — |
| POST | `/api/auth/logout` | logout | 登录即可 | — |
| GET | `/api/auth/me` | me | 登录即可 | — |
| GET | `/api/auth/permissions` | permissions | 登录即可 | — |

## 角色管理（RoleManageController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/auth/roles` | list | 登录即可 | — |
| GET | `/api/auth/roles/{id}` | detail | 登录即可 | — |
| POST | `/api/auth/roles` | create | 登录即可 | — |
| PUT | `/api/auth/roles/{id}` | update | 登录即可 | — |
| DELETE | `/api/auth/roles/{id}` | delete | 登录即可 | — |
| GET | `/api/auth/roles/permissions` | permissions | 登录即可 | — |

## 用户管理（UserController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/users` | page | 登录即可 | — |
| GET | `/api/users/{id}` | detail | 登录即可 | — |
| POST | `/api/users` | create | 登录即可 | ✅ |
| PUT | `/api/users/{id}` | update | 登录即可 | ✅ |
| PUT | `/api/users/{id}/status` | changeStatus | 登录即可 | ✅ |
| PUT | `/api/users/{id}/password` | resetPassword | 登录即可 | ✅ |
| DELETE | `/api/users/{id}` | delete（逻辑删除） | 登录即可 | ✅ |

## 文章管理（ArticleController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/content/articles` | page | 登录即可 | — |
| GET | `/api/content/articles/{id}` | detail | 登录即可 | — |
| POST | `/api/content/articles` | create | `article:add` | — |
| PUT | `/api/content/articles/{id}` | update | `article:edit` | — |
| DELETE | `/api/content/articles/{id}` | delete | `article:delete` | ✅ |
| POST | `/api/content/articles/{id}/submit` | submit | `article:publish` | ✅ |
| POST | `/api/content/articles/{id}/approve` | approve | `article:audit` | ✅ |
| POST | `/api/content/articles/{id}/reject` | reject | `article:audit` | ✅ |
| POST | `/api/content/articles/{id}/offline` | offline | `article:publish` | ✅ |
| GET | `/api/content/articles/{id}/audits` | auditTimeline | 登录即可 | — |
| GET | `/api/content/articles/{id}/tags` | tagsOfArticle | 登录即可 | — |
| PUT | `/api/content/articles/{id}/tags` | replaceTags | `article:edit` | — |

## 分类管理（CategoryController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/content/categories/tree` | tree | 登录即可 | — |
| GET | `/api/content/categories/{id}` | detail | 登录即可 | — |
| POST | `/api/content/categories` | create | `category:manage` | ✅ |
| PUT | `/api/content/categories/{id}` | update | `category:manage` | ✅ |
| DELETE | `/api/content/categories/{id}` | delete | `category:manage` | ✅ |

## 标签管理（TagController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/content/tags` | list | 登录即可 | — |
| POST | `/api/content/tags` | create | `category:manage` | ✅ |
| PUT | `/api/content/tags/{id}` | update | `category:manage` | ✅ |
| DELETE | `/api/content/tags/{id}` | delete | `category:manage` | ✅ |
| GET | `/api/content/tags/article/{articleId}` | tagsOfArticle | 登录即可 | — |

## 操作日志（OperLogController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/logs` | page | `log:view` | — |
| GET | `/api/logs/modules` | modules | `log:view` | — |

## 工作台统计（StatsController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/stats/overview` | overview | 登录即可 | — |

## 评论管理（CommentController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| POST | `/api/comment` | create | 登录即可 | — |
| GET | `/api/comment/tree` | tree | 登录即可 | — |
| GET | `/api/comment/page` | page | `article:audit` | — |
| GET | `/api/comment/count` | count | 登录即可 | — |
| GET | `/api/comment/{id:\\d+}` | detail | 登录即可 | — |
| PUT | `/api/comment/{id:\\d+}/audit` | audit | `article:audit` | ✅ |
| DELETE | `/api/comment/{id:\\d+}` | delete | `article:delete` | ✅ |
| POST | `/api/comment/{id:\\d+}/like` | like | 登录即可 | — |

## 自检（HelloController）

| 方法 | 路径 | 方法名 | 权限 | 操作日志 |
|---|---|---|---|---|
| GET | `/api/hello` | hello | 无需登录 | — |
| GET | `/api/ping/db` | pingDb | 无需登录 | — |
