package com.lab.cms.auth.login;

import lombok.Data;

import java.io.Serializable;

/**
 * 登录成功后返回给前端的用户信息，不含任何凭据字段。
 */
@Data
public class LoginUserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;

    private String username;

    private String realName;

    private String roleCode;

    private String roleName;

    /** 权限编码集合，前端据此控制按钮显示（仅展示用，后端仍会二次校验） */
    private java.util.Set<String> permissions;

    /** 最后登录时间（本次登录前的记录，便于展示“上次登录”） */
    private String lastLoginTime;

    /**
     * 由会话快照构建前端视图对象。
     */
    public static LoginUserVO from(LoginUser loginUser, String lastLoginTime) {
        LoginUserVO vo = new LoginUserVO();
        vo.setUserId(loginUser.getUserId());
        vo.setUsername(loginUser.getUsername());
        vo.setRealName(loginUser.getRealName());
        vo.setRoleCode(loginUser.getRoleCode());
        vo.setRoleName(loginUser.getRoleName());
        vo.setPermissions(loginUser.getPermissionCodes());
        vo.setLastLoginTime(lastLoginTime);
        return vo;
    }
}
