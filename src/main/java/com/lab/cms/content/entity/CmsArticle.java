package com.lab.cms.content.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章实体，对应 cms_article 表。
 * <p>三个关键机制：</p>
 * <ul>
 *   <li>{@link TableLogic} 逻辑删除：deleted=1 表示已删，查询自动过滤，数据行保留；</li>
 *   <li>{@link Version} 乐观锁：并发编辑时后提交者更新失败，需重新读取后再改；</li>
 *   <li>status 状态机：0 草稿 / 1 待审 / 2 已发布 / 3 已下架，迁移合法性由 Service 校验。</li>
 * </ul>
 */
@Data
@TableName("cms_article")
public class CmsArticle implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态：草稿 */
    public static final int STATUS_DRAFT = 0;
    /** 状态：待审 */
    public static final int STATUS_PENDING = 1;
    /** 状态：已发布 */
    public static final int STATUS_PUBLISHED = 2;
    /** 状态：已下架 */
    public static final int STATUS_OFFLINE = 3;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 标题 */
    private String title;

    /** 摘要，列表页展示用 */
    private String summary;

    /** 正文 */
    private String content;

    /** 所属分类 */
    private Long categoryId;

    /** 作者（sys_user.id） */
    private Long authorId;

    /** 0 草稿 / 1 待审 / 2 已发布 / 3 已下架 */
    private Integer status;

    /** 浏览量 */
    private Integer viewCount;

    /** 发布时间，进入已发布状态时写入 */
    private LocalDateTime publishTime;

    /** 审核人（sys_user.id） */
    private Long auditBy;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 审核意见，驳回时必填 */
    private String auditRemark;

    /** 逻辑删除标记：1 已删除；查询自动过滤，勿在业务代码里手动赋值 */
    @TableLogic
    private Integer deleted;

    /** 乐观锁版本号，勿手动修改 */
    @Version
    private Integer version;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
