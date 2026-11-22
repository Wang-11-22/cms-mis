package com.lab.cms.auth.login;

import lombok.Data;

import java.io.Serializable;

/**
 * 会话上下文：登录成功后放入 HttpSession 的用户快照。
 * <p>权限集合在登录时一次性查出并缓存，避免每个请求都做三表连接；
 * 角色或权限变更后由调用方清空会话，令其重新登录生效。</p>
 * <p>只保存展示与鉴权所需字段，不携带密码与盐。</p>
 */
@Data
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** HttpSession 中的属性名，同时也是 AOP 切面与拦截器的读取入口 */
    public static final String SESSION_KEY = "LOGIN_USER";

    private Long userId;

    private String username;

    private String realName;

    /** 角色编码，如 ADMIN / EDITOR / AUDITOR */
    private String roleCode;

    /** 角色名称，如 管理员 */
    private String roleName;

    /** 权限编码集合，如 article:audit */
    private java.util.Set<String> permissionCodes;
}
