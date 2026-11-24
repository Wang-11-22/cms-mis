package com.lab.cms.content.dto;

import com.lab.cms.content.entity.CmsTag;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 文章详情视图对象：文章全部字段 + 分类名 + 作者名 + 标签。
 * <p>与列表投影的区别：详情带正文 content，且带标签集合，
 * 供编辑页一次性加载完毕，不必再发第二个请求取标签。</p>
 */
@Data
public class ArticleDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private String summary;

    /** 正文 */
    private String content;

    private Long categoryId;

    private String categoryName;

    private Long authorId;

    private String authorName;

    /** 0 草稿 / 1 待审 / 2 已发布 / 3 已下架 */
    private Integer status;

    /** 状态的中文描述，前端直接展示，避免在前端重复维护映射 */
    private String statusText;

    private Integer viewCount;

    private LocalDateTime publishTime;

    private Long auditBy;

    private LocalDateTime auditTime;

    private String auditRemark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 乐观锁版本，前端编辑提交时必须原样回传 */
    private Integer version;

    /** 已绑定标签；为空时是空列表而非 null */
    private List<CmsTag> tags = new ArrayList<>();
}
