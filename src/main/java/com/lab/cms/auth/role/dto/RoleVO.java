package com.lab.cms.auth.role.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 角色权限视图对象（列表与详情共用）。
 */
@Data
public class RoleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String roleCode;

    private String roleName;

    private String description;

    /** 1 启用 / 0 停用 */
    private Integer status;

    /** 该角色已分配的权限 ID 列表 */
    private List<Long> permissionIds;

    /** 拥有该角色的用户数 */
    private Long userCount;
}
