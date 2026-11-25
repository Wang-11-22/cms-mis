package com.lab.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 文章保存参数（新增与编辑共用）。
 * <p>不含 status：状态迁移走专门的提交/审核接口，
 * 否则编辑正文就能把「已发布」改回「草稿」绕过审核流。</p>
 */
@Data
public class ArticleSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 编辑时必填，新增时忽略 */
    private Long id;

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 个字符")
    private String title;

    @Size(max = 500, message = "摘要不能超过 500 个字符")
    private String summary;

    private String content;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    /** 标签 ID 集合，为空表示不设标签 */
    private List<Long> tagIds;

    /**
     * 乐观锁版本号。编辑时由前端回传详情里的版本，用于冲突检测；
     * 新增时忽略。
     */
    private Integer version;
}
