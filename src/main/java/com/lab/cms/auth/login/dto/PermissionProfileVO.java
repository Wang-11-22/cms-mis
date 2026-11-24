package com.lab.cms.auth.login.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

/**
 * 当前用户的权限档案：权限编码 + 按模块分组的权限点元数据。
 * <p>与 {@link LoginUserVO} 的差别：LoginUserVO 给人看（姓名、角色），
 * 本对象给前端路由与菜单用（哪些菜单能进、哪些按钮能点）。</p>
 * <p>前端应只用本对象控制「显示」，真正的鉴权仍在后端切面，
 * 不得在 JSP 或前端代码里写死权限判断替代后端校验。</p>
 */
@Data
public class PermissionProfileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前用户拥有的权限编码，便于前端 hasPerm('article:audit') 判断 */
    private Set<String> codes;

    /** 按模块分组的权限点，供菜单渲染；只含当前用户实际拥有的 */
    private List<ModuleGroup> modules;

    /**
     * 同一模块下的权限点集合。
     */
    @Data
    public static class ModuleGroup implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 模块名，如 内容管理、系统管理 */
        private String module;

        /** 该模块下用户拥有的权限点 */
        private List<PermissionItem> permissions;
    }

    /**
     * 单个权限点。
     */
    @Data
    public static class PermissionItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private String permCode;

        private String permName;
    }
}
