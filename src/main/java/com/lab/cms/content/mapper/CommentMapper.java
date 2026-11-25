package com.lab.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.cms.content.comment.dto.CommentQuery;
import com.lab.cms.content.comment.entity.Comment;
import com.lab.cms.content.comment.entity.CommentNodeVO;
import com.lab.cms.content.comment.entity.CommentVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评论数据访问。通用 CRUD 由 BaseMapper 提供，联表与树形查询写在 CommentMapper.xml。
 * <p>本接口必须位于 {@code com.lab.cms.content.mapper} 包下：{@code SpringConfig} 的
 * {@code @MapperScan} 只注册 auth.mapper / content.mapper / log.mapper 三个包。</p>
 */
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 后台分页查询，联表取文章标题与评论人信息。
     *
     * @param page  分页参数
     * @param query 查询条件，可为空字段
     * @return 分页结果
     */
    IPage<CommentVO> selectCommentPage(IPage<CommentVO> page, @Param("q") CommentQuery query);

    /**
     * 查询单条评论详情。
     *
     * @param id 评论 ID
     * @return 视图对象，不存在返回 null
     */
    CommentVO selectCommentDetail(@Param("id") Long id);

    /**
     * 查询某篇文章下全部已通过审核的评论（平铺，按创建时间正序），供 Service 内存组树。
     *
     * @param articleId 文章 ID
     * @return 平铺的评论节点
     */
    List<CommentNodeVO> selectApprovedByArticle(@Param("articleId") Long articleId);

    /**
     * 点赞数原子自增，避免“先查后写”在并发下丢失更新。
     *
     * @param id 评论 ID
     * @return 受影响行数，0 表示评论不存在
     */
    int increaseLikeCount(@Param("id") Long id);

    /**
     * 统计某篇文章已通过的评论数。
     *
     * @param articleId 文章 ID
     * @return 评论数
     */
    long countApprovedByArticle(@Param("articleId") Long articleId);

    /**
     * 统计文章是否存在。
     * <p>评论表有指向 cms_article 的外键，插入前先判存在，避免把外键异常暴露成 500。
     * 待 content 模块提供 ArticleMapper 后可改为调用其接口。</p>
     *
     * @param articleId 文章 ID
     * @return 1 存在 / 0 不存在
     */
    int countArticleById(@Param("articleId") Long articleId);

    /**
     * 查询某条评论及其全部后代评论的 ID（含自身），用于级联删除。
     *
     * @param id 评论 ID
     * @return ID 列表，不存在时为空列表
     */
    List<Long> selectSelfAndDescendantIds(@Param("id") Long id);

    /**
     * 按 ID 批量删除评论。
     *
     * @param ids ID 列表，调用方保证非空
     * @return 删除行数
     */
    int deleteByIds(@Param("ids") List<Long> ids);
}
