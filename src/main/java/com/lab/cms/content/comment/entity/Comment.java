package com.lab.cms.content.comment.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评论实体，对应 cms_comment 表。
 * <p>parentId 为 0 表示顶级评论；status 三态见本类常量，新评论一律为待审。</p>
 */
@Data
@TableName("cms_comment")
public class Comment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 待审核 */
    public static final int STATUS_PENDING = 0;

    /** 审核通过，前台可见 */
    public static final int STATUS_APPROVED = 1;

    /** 审核拒绝，前台不可见 */
    public static final int STATUS_REJECTED = 2;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属文章 */
    private Long articleId;

    /** 父评论 ID，0 表示顶级 */
    private Long parentId;

    /** 评论人 */
    private Long userId;

    /** 评论内容，最长 1000 字（与 DB 的 VARCHAR(1000) 对齐） */
    private String content;

    /** 0 待审 / 1 通过 / 2 拒绝 */
    private Integer status;

    /** 点赞数 */
    private Integer likeCount;

    /** 来源 IP */
    private String ip;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
