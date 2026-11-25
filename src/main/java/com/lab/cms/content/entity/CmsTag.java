package com.lab.cms.content.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 标签实体，对应 cms_tag 表。
 * <p>{@code useCount} 是冗余统计字段：每次绑定/解绑文章时同步维护。
 * 冗余的理由是标签列表页要按热度排序，实时 COUNT 关联表在标签增多后开销明显；
 * 代价是必须保证关联与计数在同一事务内更新，否则会出现漂移。</p>
 */
@Data
@TableName("cms_tag")
public class CmsTag implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 标签名，全局唯一 */
    private String name;

    /** 展示颜色，如 #409EFF */
    private String color;

    /** 被引用次数（冗余统计），由文章标签绑定逻辑维护 */
    private Integer useCount;

    /** 1 启用 / 0 停用 */
    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
