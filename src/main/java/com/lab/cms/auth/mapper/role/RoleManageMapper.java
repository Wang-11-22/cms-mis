package com.lab.cms.auth.mapper.role;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.auth.entity.SysRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色管理的专用数据访问。
 * <p>放在 {@code auth.mapper.role} 下是因为 {@code SpringConfig} 的
 * {@code @MapperScan} 只扫描 {@code com.lab.cms.auth.mapper}；该配置仅组长可改，
 * 故不为新增包去动它。通用的 selectByUserId 仍在
 * {@link com.lab.cms.auth.mapper.SysRoleMapper}，不在此重复。</p>
 */
public interface RoleManageMapper extends BaseMapper<SysRole> {

    /**
     * 查询某角色已分配的权限 ID。
     */
    @Select("SELECT perm_id FROM sys_role_permission WHERE role_id = #{roleId} ORDER BY perm_id")
    List<Long> selectPermIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 统计每个角色下的用户数，返回 role_id → count。
     */
    @Select("SELECT role_id AS roleId, COUNT(*) AS userCount FROM sys_user_role GROUP BY role_id")
    List<java.util.Map<String, Object>> countUsersPerRole();

    /**
     * 清空某角色的全部权限，用于编辑时整体重设。
     */
    @Delete("DELETE FROM sys_role_permission WHERE role_id = #{roleId}")
    int deleteRolePermissions(@Param("roleId") Long roleId);

    /**
     * 为角色追加一条权限关联。
     */
    @Insert("INSERT INTO sys_role_permission (role_id, perm_id) VALUES (#{roleId}, #{permId})")
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permId") Long permId);

    /**
     * 统计使用该角色的用户数，删除角色前用于拦截。
     */
    @Select("SELECT COUNT(*) FROM sys_user_role WHERE role_id = #{roleId}")
    long countUsersByRoleId(@Param("roleId") Long roleId);
}
