package com.lab.cms.content.comment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 发表评论入参。
 * <p>不含 status 字段：新评论由服务端强制置为待审，客户端无法指定审核状态。</p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CommentCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文章 ID，必须存在 */
    @NotNull(message = "文章 ID 不能为空")
    private Long articleId;

    /** 父评论 ID，0 或不传表示顶级 */
    private Long parentId;

    /** 评论内容，去空格后 1~1000 字 */
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 1000, message = "评论内容不能超过 1000 字")
    private String content;

    /**
     * 评论人 ID。
     * <p>认证模块（feat/auth-login）合并前由请求体显式传递；合并后改为从登录上下文取，
     * 本字段将移除 —— 否则任何人不登录即可冒充他人发表评论。</p>
     */
    @NotNull(message = "评论人 ID 不能为空")
    private Long userId;
}
