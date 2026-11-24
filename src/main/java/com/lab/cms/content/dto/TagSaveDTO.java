package com.lab.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 标签保存参数（新增与编辑共用）。
 */
@Data
public class TagSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 编辑时必填，新增时忽略 */
    private Long id;

    @NotBlank(message = "标签名不能为空")
    @Size(max = 32, message = "标签名不能超过 32 个字符")
    private String name;

    /** 展示颜色，需为 #RRGGBB 十六进制 */
    @Pattern(regexp = "^$|^#[0-9A-Fa-f]{6}$", message = "颜色格式应为 #RRGGBB，如 #409EFF")
    private String color;

    /** 1 启用 / 0 停用，缺省按启用处理 */
    private Integer status;
}
