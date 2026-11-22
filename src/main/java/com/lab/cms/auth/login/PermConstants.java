package com.lab.cms.auth.login;

/**
 * 权限编码常量。与 sql/data.sql 中 sys_permission.perm_code 保持一致，
 * 供 {@link com.lab.cms.auth.aspect.RequirePermission} 使用，避免各处硬编码字符串拼错。
 */
public final class PermConstants {

    public static final String ARTICLE_ADD = "article:add";
    public static final String ARTICLE_EDIT = "article:edit";
    public static final String ARTICLE_PUBLISH = "article:publish";
    public static final String ARTICLE_AUDIT = "article:audit";
    public static final String ARTICLE_DELETE = "article:delete";
    public static final String CATEGORY_MANAGE = "category:manage";
    public static final String LOG_VIEW = "log:view";
    public static final String USER_MANAGE = "user:manage";

    private PermConstants() {
    }
}
