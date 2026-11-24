package com.lab.cms.auth.role.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 角色保存参数（新增与编辑共用）。
 */
@Data
public class RoleSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 编辑时必填，新增时忽略 */
    private Long id;

    @NotBlank(message = "角色编码不能为空")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,49}$",
            message = "角色编码必须为大写字母开头，仅含大写字母、数字与下划线")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称不能超过 50 个字符")
    private String roleName;

    @Size(max = 200, message = "描述不能超过 200 个字符")
    private String description;

    /** 1 启用 / 0 停用，缺省按启用处理 */
    private Integer status;

    @NotEmpty(message = "请至少选择一个权限点")
    private List<Long> permissionIds;
}
