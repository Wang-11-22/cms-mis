package com.lab.cms.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.auth.entity.SysPermission;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 权限点数据访问。
 */
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 查询某角色下的权限编码（角色 → 权限）。
     *
     * @param roleId 角色 ID
     * @return 权限编码列表
     */
    List<String> selectPermCodesByRoleId(@Param("roleId") Long roleId);
}