package com.lab.cms.auth.user.controller;

import com.lab.cms.auth.user.dto.ResetPasswordDTO;
import com.lab.cms.auth.user.dto.UserCreateDTO;
import com.lab.cms.auth.user.dto.UserQueryDTO;
import com.lab.cms.auth.user.dto.UserUpdateDTO;
import com.lab.cms.auth.user.service.UserService;
import com.lab.cms.auth.user.vo.UserVO;
import com.lab.cms.common.PageResult;
import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.common.Result;
import com.lab.cms.log.annotation.OperLog;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

/**
 * 用户管理接口。
 * <p>类级权限：所有接口都需要 user:manage，由 PermissionAspect 统一校验。</p>
 * <p>共 7 个接口：分页、详情、新增、编辑、启停、重置密码、删除（实际是禁用）；
 * 写操作统一由 {@code @OperLog} 记录到 sys_oper_log。</p>
 */
@Validated
@RestController
@RequestMapping("/api/users")
@RequirePermission(PermConstants.USER_MANAGE)
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** 分页查询：关键字同时匹配用户名/真实姓名，status 可选，按 id 倒序 */
    @GetMapping
    public Result<PageResult<UserVO>> page(@Valid UserQueryDTO query) {
        return Result.ok(userService.page(query));
    }

    /** 详情：id 不存在时由 Service 抛 404 */
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id) {
        return Result.ok(userService.detail(id));
    }

    /** 新增：DTO 校验 + 密码策略，写操作由 @OperLog 记录 */
    @PostMapping
    @OperLog(module = "用户管理", operation = "新增用户")
    public Result<Long> create(@Valid @RequestBody UserCreateDTO dto) {
        return Result.ok(userService.create(dto));
    }

    /** 编辑 */
    @PutMapping("/{id}")
    @OperLog(module = "用户管理", operation = "编辑用户")
    public Result<Void> update(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id,
                               @Valid @RequestBody UserUpdateDTO dto) {
        userService.update(id, dto);
        return Result.ok();
    }

    /** 启用/禁用：只改 status，不物理删除账号 */
    @PutMapping("/{id}/status")
    @OperLog(module = "用户管理", operation = "启停用户")
    public Result<Void> changeStatus(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id,
                                     @RequestParam @Min(value = 0, message = "状态只能是 0 或 1")
                                     @Max(value = 1, message = "状态只能是 0 或 1") Integer status) {
        userService.changeStatus(id, status);
        return Result.ok();
    }

    /** 重置密码：管理员只提供新密码，不需要旧密码；recordParams=false 避免密码进日志 */
    @PutMapping("/{id}/password")
    @OperLog(module = "用户管理", operation = "重置密码", recordParams = false)
    public Result<Void> resetPassword(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id,
                                      @Valid @RequestBody ResetPasswordDTO dto) {
        userService.resetPassword(id, dto);
        return Result.ok();
    }

    /** 删除：逻辑删除（deleted=1），数据保留，查询自动过滤；admin 账号不可删除 */
    @DeleteMapping("/{id}")
    @OperLog(module = "用户管理", operation = "删除用户")
    public Result<Void> delete(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id) {
        userService.delete(id);
        return Result.ok();
    }
}