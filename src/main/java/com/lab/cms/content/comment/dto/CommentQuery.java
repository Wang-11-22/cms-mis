package com.lab.cms.content.comment.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 评论分页查询条件（来自 URL 查询参数，由 Spring 自动绑定）。
 */
@Data
public class CommentQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 按文章筛选 */
    private Long articleId;

    /** 按审核状态筛选：0 待审 / 1 通过 / 2 拒绝；不传则全部 */
    private Integer status;

    /** 按评论人筛选 */
    private Long userId;

    /** 评论内容模糊匹配 */
    private String keyword;

    /** 页码，从 1 开始 */
    private Long page;

    /** 每页条数，上限 100 */
    private Long size;
}
