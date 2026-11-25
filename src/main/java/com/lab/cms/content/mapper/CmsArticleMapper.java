package com.lab.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.cms.content.entity.CmsArticle;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文章数据访问。通用 CRUD 由 BaseMapper 提供（逻辑删除与乐观锁自动生效），
 * 多条件分页检索与关联查询写在 CmsArticleMapper.xml。
 */
public interface CmsArticleMapper extends BaseMapper<CmsArticle> {

    /**
     * 多条件分页检索。
     * <p>条件全部可空，为空即不参与过滤。关联分类与作者一次 join 取回，
     * 避免列表页按行回查导致 N+1（任俊涛后续会基于此接口做优化对比）。</p>
     * <p>注意：SQL 中已显式过滤 deleted = 0——XML 里手写的 SQL
     * 不会自动套用 @TableLogic，必须自己加，否则会查出已删文章。</p>
     *
     * @param page        分页参数
     * @param status      文章状态，null 不限
     * @param categoryIds 分类 ID 列表，null 或空表示不限。
     *                    <p>用列表而非单个 ID：按父分类筛选时要把整棵子树展开，
     *                    只传父 ID 会漏掉子分类下的文章。Service 负责展开。</p>
     * @param authorId    作者 ID，null 不限
     * @param keyword     标题/摘要模糊词，null 不限
     * @param tagId       标签 ID，null 不限
     * @return 分页结果，每行附带分类名与作者名
     */
    IPage<ArticleListRow> selectPageWithRefs(IPage<ArticleListRow> page,
                                             @Param("status") Integer status,
                                             @Param("categoryIds") List<Long> categoryIds,
                                             @Param("authorId") Long authorId,
                                             @Param("keyword") String keyword,
                                             @Param("tagId") Long tagId);

    /**
     * 按作者统计文章数，用于用户管理页展示。
     */
    @Select("SELECT COUNT(*) FROM cms_article WHERE author_id = #{authorId} AND deleted = 0")
    long countByAuthor(@Param("authorId") Long authorId);

    /**
     * 统计某分类下的文章数，删除分类前用于拦截。
     * <p>只统计未删除的文章：逻辑删除的文章不应阻塞分类删除。</p>
     */
    @Select("SELECT COUNT(*) FROM cms_article WHERE category_id = #{categoryId} AND deleted = 0")
    long countByCategory(@Param("categoryId") Long categoryId);

    /**
     * 批量统计多个分类下的文章数，返回 category_id → count。
     * 分类删除前需检查整棵子树，逐条查询会退化成 N 次。
     */
    List<java.util.Map<String, Object>> countByCategoryIds(@Param("categoryIds") List<Long> categoryIds);
}
