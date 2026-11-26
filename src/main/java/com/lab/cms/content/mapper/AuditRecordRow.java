package com.lab.cms.content.mapper;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审核记录行投影：历史表字段 + 文章标题 + 操作人姓名 + 状态描述。
 * <p>为什么不直接返回 {@link com.lab.cms.content.entity.CmsArticleAudit}：
 * 前端展示轨迹时需要文章标题与操作人姓名，返回裸实体的话前端得为每条记录
 * 再查两次，典型的 N+1。用投影对象一次 join 取全。</p>
 * <p>fromStatusText / toStatusText 也在这里填好：状态码到中文的映射
 * 集中在后端（与 ArticleStatusMachine 一致），前端不重复维护。</p>
 */
@Data
public class AuditRecordRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long articleId;

    /** join cms_article.title */
    private String articleTitle;

    /** 1 提交审核 / 2 审核通过 / 3 审核驳回 / 4 下架 */
    private Integer action;

    /** 动作中文描述 */
    private String actionText;

    private Integer fromStatus;

    private String fromStatusText;

    private Integer toStatus;

    private String toStatusText;

    private Long auditorId;

    /** join sys_user.real_name */
    private String auditorName;

    /** 审核意见 */
    private String remark;

    private LocalDateTime createTime;
}
