package com.lab.cms.content.mapper;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章列表行投影：文章字段 + join 出来的分类名与作者名。
 * <p>为什么不直接返回 {@link com.lab.cms.content.entity.CmsArticle}：
 * 列表页需要分类名和作者名，若返回裸实体，前端要么再查两次要么显示 ID；
 * 用投影对象一次 join 取全，正好是 N+1 优化的落地形态。</p>
 * <p>正文 content 不在此列——列表展示摘要即可，带大字段会显著拖慢分页查询。</p>
 */
@Data
public class ArticleListRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private String summary;

    private Long categoryId;

    /** join cms_category.name */
    private String categoryName;

    private Long authorId;

    /** join sys_user.real_name */
    private String authorName;

    /** 0 草稿 / 1 待审 / 2 已发布 / 3 已下架 */
    private Integer status;

    private Integer viewCount;

    private LocalDateTime publishTime;

    private String auditRemark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 乐观锁版本号，前端编辑时回传，用于冲突提示 */
    private Integer version;
}
