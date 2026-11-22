package com.lab.cms.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.auth.entity.SysRole;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色数据访问。
 */
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询某用户拥有的角色（用户 → 角色）。
     *
     * @param userId 用户 ID
     * @return 角色列表
     */
    List<SysRole> selectByUserId(@Param("userId") Long userId);
}