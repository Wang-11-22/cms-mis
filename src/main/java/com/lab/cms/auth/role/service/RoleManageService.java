package com.lab.cms.auth.role.service;

import com.lab.cms.auth.role.dto.RoleSaveDTO;
import com.lab.cms.auth.role.dto.RoleVO;

import java.util.List;

/**
 * 角色与权限配置服务。
 */
public interface RoleManageService {

    /**
     * 角色列表，含权限与用户数。
     */
    List<RoleVO> listRoles();

    /**
     * 按 ID 查角色详情。
     *
     * @throws com.lab.cms.common.BusinessException 不存在时抛 404
     */
    RoleVO getRole(Long id);

    /**
     * 新增角色。
     *
     * @return 新角色 ID
     * @throws com.lab.cms.common.BusinessException 编码重复时抛 409
     */
    Long createRole(RoleSaveDTO dto);

    /**
     * 编辑角色及其权限集合（整体重设）。
     *
     * @throws com.lab.cms.common.BusinessException 角色不存在或编码重复
     */
    void updateRole(RoleSaveDTO dto);

    /**
     * 删除角色。
     *
     * @throws com.lab.cms.common.BusinessException 仍有用户使用该角色时抛 409
     */
    void deleteRole(Long id);
}
