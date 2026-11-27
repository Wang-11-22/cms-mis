package com.lab.cms.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章审核历史，对应 cms_article_audit 表。
 * <p>每一次状态迁移都落一条记录，形成可追溯的审核轨迹。
 * 与 cms_article 上冗余的 audit_by / audit_time 的分工：</p>
 * <ul>
 *   <li>cms_article 上的字段只反映「最后一次审核」，供列表页直接展示；</li>
 *   <li>本表保留「全部历史」，供审核记录页展示完整轨迹。</li>
 * </ul>
 * <p>create_time 由数据库默认值填充，此处不加 FieldFill：
 * 历史记录一旦写入不应被修改，没有 update_time 的概念。</p>
 */
@Data
@TableName("cms_article_audit")
public class CmsArticleAudit implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 动作：提交审核 */
    public static final int ACTION_SUBMIT = 1;
    /** 动作：审核通过 */
    public static final int ACTION_APPROVE = 2;
    /** 动作：审核驳回 */
    public static final int ACTION_REJECT = 3;
    /** 动作：下架 */
    public static final int ACTION_OFFLINE = 4;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属文章 */
    private Long articleId;

    /** 1 提交审核 / 2 审核通过 / 3 审核驳回 / 4 下架 */
    private Integer action;

    /** 变更前状态 */
    private Integer fromStatus;

    /** 变更后状态 */
    private Integer toStatus;

    /** 操作人（sys_user.id）；系统触发时为空 */
    private Long auditorId;

    /** 审核意见，驳回时必填 */
    private String remark;

    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /**
     * 动作的中文描述，供接口直接返回，避免前端重复维护映射。
     */
    public static String actionText(Integer action) {
        if (action == null) {
            return "未知";
        }
        switch (action) {
            case ACTION_SUBMIT:
                return "提交审核";
            case ACTION_APPROVE:
                return "审核通过";
            case ACTION_REJECT:
                return "审核驳回";
            case ACTION_OFFLINE:
                return "下架";
            default:
                return "未知(" + action + ")";
        }
    }
}
