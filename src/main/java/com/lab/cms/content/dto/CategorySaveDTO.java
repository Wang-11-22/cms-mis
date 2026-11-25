package com.lab.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 分类保存参数（新增与编辑共用）。
 */
@Data
public class CategorySaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 编辑时必填，新增时忽略 */
    private Long id;

    /** 父分类 ID，0 或 null 表示根节点 */
    private Long parentId;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称不能超过 64 个字符")
    private String name;

    @NotBlank(message = "分类编码不能为空")
    @Pattern(regexp = "^[a-z0-9][a-z0-9-]{0,63}$",
            message = "分类编码只能用小写字母、数字与连字符，且以字母或数字开头")
    private String code;

    /** 排序值，缺省 0 */
    private Integer sort;

    /** 1 启用 / 0 停用，缺省按启用处理 */
    private Integer status;
}
