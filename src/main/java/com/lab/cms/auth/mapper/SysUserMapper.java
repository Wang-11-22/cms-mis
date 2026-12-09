package com.lab.cms.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.auth.entity.SysUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Update;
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

    /**
     * 写入用户-角色关联（注册时分配默认角色）。
     * <p>sys_user_role 无对应实体，此处直接用 SQL 插入，避免为单表关联新增实体类。</p>
     *
     * @param userId 用户 ID
     * @param roleId 角色 ID
     * @return 影响行数
     */
    @Insert("INSERT INTO sys_user_role (user_id, role_id) VALUES (#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    /**
     * 逻辑删除：把 deleted 置为 id，而不是固定的 1。
     * <p>唯一索引是 (username, deleted)，用 id 作为删除标记可以让同名账号被删除多次也不冲突。</p>
     */
    @Update("UPDATE sys_user SET deleted = id WHERE id = #{id} AND deleted = 0")
    int logicDeleteById(@Param("id") Long id);
}