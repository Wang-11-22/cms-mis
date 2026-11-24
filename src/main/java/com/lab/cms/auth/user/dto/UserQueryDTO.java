package com.lab.cms.auth.user.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

/**
 * 用户分页查询参数。
 */
@Data
public class UserQueryDTO {

    @Min(value = 1, message = "页码必须大于 0")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于 0")
    @Max(value = 100, message = "每页最多 100 条")
    private Integer size = 10;

    /** 用户名或真实姓名，模糊匹配 */
    private String keyword;

    /** 1 启用 / 0 禁用，null 表示不限 */
    private Integer status;
}