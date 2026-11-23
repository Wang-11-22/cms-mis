package com.lab.cms.auth.role.controller;

import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.auth.entity.SysPermission;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.auth.mapper.SysPermissionMapper;
import com.lab.cms.auth.role.dto.RoleSaveDTO;
import com.lab.cms.auth.role.dto.RoleVO;
import com.lab.cms.auth.role.service.RoleManageService;
import com.lab.cms.common.Result;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 角色与权限配置接口。全部要求 {@code user:manage} 权限。
 * <p>权限点清单单独提供，供前端角色编辑页渲染勾选框。</p>
 */
@RestController
@RequestMapping("/api/auth/roles")
@RequirePermission(PermConstants.USER_MANAGE)
public class RoleManageController {

    private final RoleManageService roleManageService;
    private final SysPermissionMapper permissionMapper;

    public RoleManageController(RoleManageService roleManageService, SysPermissionMapper permissionMapper) {
        this.roleManageService = roleManageService;
        this.permissionMapper = permissionMapper;
    }

    /** 角色列表 */
    @GetMapping
    public Result<List<RoleVO>> list() {
        return Result.ok(roleManageService.listRoles());
    }

    /** 角色详情，含已分配权限 */
    @GetMapping("/{id}")
    public Result<RoleVO> detail(@PathVariable Long id) {
        return Result.ok(roleManageService.getRole(id));
    }

    /** 新增角色 */
    @PostMapping
    public Result<Long> create(@Valid @RequestBody RoleSaveDTO dto) {
        dto.setId(null);
        return Result.ok(roleManageService.createRole(dto));
    }

    /** 编辑角色与权限集合 */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleSaveDTO dto) {
        dto.setId(id);
        roleManageService.updateRole(dto);
        return Result.ok();
    }

    /** 删除角色；仍有用户使用时返回 409 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roleManageService.deleteRole(id);
        return Result.ok();
    }

    /**
     * 全部权限点清单，供角色编辑页渲染勾选框。
     * 放在本控制器下而非独立接口，避免再占一个通用路径。
     */
    @GetMapping("/permissions")
    public Result<List<SysPermission>> permissions() {
        return Result.ok(permissionMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysPermission>()
                        .orderByAsc(SysPermission::getModule)
                        .orderByAsc(SysPermission::getId)));
    }
}
