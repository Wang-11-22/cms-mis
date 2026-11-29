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

    /** 分页查询 */
    @GetMapping
    public Result<PageResult<UserVO>> page(@Valid UserQueryDTO query) {
        return Result.ok(userService.page(query));
    }

    /** 详情 */
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id) {
        return Result.ok(userService.detail(id));
    }

    /** 新增 */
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

    /** 启用 / 禁用 */
    @PutMapping("/{id}/status")
    @OperLog(module = "用户管理", operation = "启停用户")
    public Result<Void> changeStatus(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id,
                                     @RequestParam @Min(value = 0, message = "状态只能是 0 或 1")
                                     @Max(value = 1, message = "状态只能是 0 或 1") Integer status) {
        userService.changeStatus(id, status);
        return Result.ok();
    }

    /** 重置密码 */
    @PutMapping("/{id}/password")
    @OperLog(module = "用户管理", operation = "重置密码", recordParams = false)
    public Result<Void> resetPassword(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id,
                                      @Valid @RequestBody ResetPasswordDTO dto) {
        userService.resetPassword(id, dto);
        return Result.ok();
    }

    /** 禁用（等价删除：sys_user 无 deleted 字段） */
    @DeleteMapping("/{id}")
    @OperLog(module = "用户管理", operation = "禁用用户")
    public Result<Void> disable(@PathVariable @Min(value = 1, message = "用户ID必须大于0") Long id) {
        userService.disable(id);
        return Result.ok();
    }
}