package com.lab.cms.auth.user.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import com.lab.cms.common.constant.PasswordPolicy;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 重置密码参数。
 */
@Data
public class ResetPasswordDTO {

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度 8-32")
    @Pattern(regexp = PasswordPolicy.REGEXP, message = PasswordPolicy.MESSAGE)
    private String newPassword;
}