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
 * 内容分类实体，对应 cms_category 表。
 * <p>多级分类用自关联表达：{@code parentId = 0} 表示根节点。
 * 之所以不建自引用外键，是为了避免删除父分类时级联误删整个子树，
 * 父子关系的完整性由 Service 层校验。</p>
 */
@Data
@TableName("cms_category")
public class CmsCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 父分类 ID，0 表示根节点 */
    private Long parentId;

    /** 分类名称 */
    private String name;

    /** 分类编码，全局唯一 */
    private String code;

    /** 排序值，越小越靠前 */
    private Integer sort;

    /** 1 启用 / 0 停用 */
    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
