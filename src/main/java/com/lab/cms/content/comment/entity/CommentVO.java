package com.lab.cms.content.comment.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评论视图对象，返回给前端。
 * <p>按项目约定不直接把 Entity 暴露出去；后台分页额外带 status / ip / articleTitle，
 * 前台树形查询不带这三个字段。</p>
 */
@Data
public class CommentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评论 ID */
    private Long id;

    /** 所属文章 ID */
    private Long articleId;

    /** 文章标题，仅后台分页返回 */
    private String articleTitle;

    /** 父评论 ID，0 为顶级 */
    private Long parentId;

    /** 评论人 ID */
    private Long userId;

    /** 评论人登录名，联表 sys_user 取得 */
    private String username;

    /** 评论人姓名 */
    private String realName;

    /** 评论内容 */
    private String content;

    /** 0 待审 / 1 通过 / 2 拒绝，仅后台返回 */
    private Integer status;

    /** 点赞数 */
    private Integer likeCount;

    /** 来源 IP，仅后台返回 */
    private String ip;

    /** 创建时间，由 Jackson 序列化为 yyyy-MM-dd HH:mm:ss */
    private LocalDateTime createTime;
}
