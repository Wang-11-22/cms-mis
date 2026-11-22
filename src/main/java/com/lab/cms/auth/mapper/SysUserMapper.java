package com.lab.cms.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.auth.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户数据访问。通用 CRUD 由 BaseMapper 提供，复杂查询写在 SysUserMapper.xml。
 */
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 查询某用户拥有的全部权限编码（用户 → 角色 → 权限）。
     *
     * @param userId 用户 ID
     * @return 权限编码列表，去重
     */
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);
}