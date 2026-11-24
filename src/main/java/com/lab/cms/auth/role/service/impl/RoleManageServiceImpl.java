package com.lab.cms.auth.role.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.auth.entity.SysPermission;
import com.lab.cms.auth.entity.SysRole;
import com.lab.cms.auth.mapper.SysPermissionMapper;
import com.lab.cms.auth.mapper.role.RoleManageMapper;
import com.lab.cms.auth.role.dto.RoleSaveDTO;
import com.lab.cms.auth.role.dto.RoleVO;
import com.lab.cms.auth.role.service.RoleManageService;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色与权限配置实现。
 * <p>关键约束：</p>
 * <ul>
 *   <li>角色编码唯一，且创建后允许改名不影响权限；</li>
 *   <li>编辑权限集合时先清后插，避免差量计算遗漏；</li>
 *   <li>仍有用户引用的角色禁止删除，避免出现“无角色用户”；</li>
 *   <li>权限 ID 必须先校验存在，防止插入脏关联被外键拒绝后回滚整笔事务。</li>
 * </ul>
 */
@Service
public class RoleManageServiceImpl implements RoleManageService {

    private static final Logger log = LoggerFactory.getLogger(RoleManageServiceImpl.class);

    private static final int STATUS_ENABLED = 1;

    private final RoleManageMapper roleManageMapper;
    private final SysPermissionMapper permissionMapper;

    public RoleManageServiceImpl(RoleManageMapper roleManageMapper, SysPermissionMapper permissionMapper) {
        this.roleManageMapper = roleManageMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<RoleVO> listRoles() {
        List<SysRole> roles = roleManageMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
        Map<Long, Long> userCounts = countUsersPerRole();

        List<RoleVO> result = new ArrayList<>(roles.size());
        for (SysRole role : roles) {
            RoleVO vo = toVO(role);
            vo.setPermissionIds(roleManageMapper.selectPermIdsByRoleId(role.getId()));
            vo.setUserCount(userCounts.getOrDefault(role.getId(), 0L));
            result.add(vo);
        }
        return result;
    }

    @Override
    public RoleVO getRole(Long id) {
        SysRole role = roleManageMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        RoleVO vo = toVO(role);
        vo.setPermissionIds(roleManageMapper.selectPermIdsByRoleId(id));
        vo.setUserCount(countUsersPerRole().getOrDefault(id, 0L));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRole(RoleSaveDTO dto) {
        String roleCode = dto.getRoleCode().trim();
        ensureCodeUnique(roleCode, null);
        List<Long> permIds = ensurePermissionsExist(dto.getPermissionIds());

        SysRole role = new SysRole();
        role.setRoleCode(roleCode);
        role.setRoleName(dto.getRoleName().trim());
        role.setDescription(trimToNull(dto.getDescription()));
        role.setStatus(dto.getStatus() == null ? STATUS_ENABLED : dto.getStatus());
        roleManageMapper.insert(role);

        for (Long permId : permIds) {
            roleManageMapper.insertRolePermission(role.getId(), permId);
        }
        log.info("新增角色: code={}, name={}, 权限数={}", roleCode, role.getRoleName(), permIds.size());
        return role.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(RoleSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "角色 ID 不能为空");
        }
        SysRole existing = roleManageMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        String roleCode = dto.getRoleCode().trim();
        ensureCodeUnique(roleCode, dto.getId());
        List<Long> permIds = ensurePermissionsExist(dto.getPermissionIds());

        SysRole role = new SysRole();
        role.setId(dto.getId());
        role.setRoleCode(roleCode);
        role.setRoleName(dto.getRoleName().trim());
        role.setDescription(trimToNull(dto.getDescription()));
        role.setStatus(dto.getStatus() == null ? existing.getStatus() : dto.getStatus());
        roleManageMapper.updateById(role);

        // 先清后插：权限集合整体重设，避免比对差量时漏删
        roleManageMapper.deleteRolePermissions(dto.getId());
        for (Long permId : permIds) {
            roleManageMapper.insertRolePermission(dto.getId(), permId);
        }
        log.info("编辑角色: id={}, code={}, 权限数={}", dto.getId(), roleCode, permIds.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id) {
        SysRole role = roleManageMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        long userCount = roleManageMapper.countUsersByRoleId(id);
        if (userCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "该角色下仍有 " + userCount + " 个用户，请先调整用户角色");
        }
        // sys_role_permission 有 ON DELETE CASCADE，删角色即可连带清理
        roleManageMapper.deleteById(id);
        log.info("删除角色: id={}, code={}", id, role.getRoleCode());
    }

    /**
     * 角色编码唯一性校验。excludeId 用于编辑时排除自身。
     */
    private void ensureCodeUnique(String roleCode, Long excludeId) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode);
        if (excludeId != null) {
            wrapper.ne(SysRole::getId, excludeId);
        }
        Long count = roleManageMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "角色编码 " + roleCode + " 已存在");
        }
    }

    /**
     * 校验权限 ID 均存在并去重，返回去重后的有序列表。
     */
    private List<Long> ensurePermissionsExist(List<Long> permissionIds) {
        Set<Long> distinct = new HashSet<>(permissionIds);
        List<SysPermission> found = permissionMapper.selectBatchIds(distinct);
        Set<Long> foundIds = found.stream().map(SysPermission::getId).collect(Collectors.toSet());
        if (foundIds.size() != distinct.size()) {
            Set<Long> missing = new HashSet<>(distinct);
            missing.removeAll(foundIds);
            throw new BusinessException(ErrorCode.PARAM_ERROR, "权限点不存在：" + missing);
        }
        return distinct.stream().sorted().collect(Collectors.toList());
    }

    private Map<Long, Long> countUsersPerRole() {
        List<Map<String, Object>> rows = roleManageMapper.countUsersPerRole();
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object roleId = row.get("roleId");
            Object count = row.get("userCount");
            if (roleId != null && count != null) {
                counts.put(((Number) roleId).longValue(), ((Number) count).longValue());
            }
        }
        return counts;
    }

    private static RoleVO toVO(SysRole role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setRoleCode(role.getRoleCode());
        vo.setRoleName(role.getRoleName());
        vo.setDescription(role.getDescription());
        vo.setStatus(role.getStatus());
        return vo;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
