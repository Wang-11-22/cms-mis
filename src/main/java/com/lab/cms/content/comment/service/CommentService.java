package com.lab.cms.content.comment.service;

import com.lab.cms.common.PageResult;
import com.lab.cms.content.comment.dto.CommentCreateDTO;
import com.lab.cms.content.comment.dto.CommentQuery;
import com.lab.cms.content.comment.entity.CommentNodeVO;
import com.lab.cms.content.comment.entity.CommentVO;

import java.util.List;

/**
 * 评论业务接口。
 * <p>状态机：新评论强制为待审（0），只能 0→1（通过）/ 0→2（拒绝），已审核不可再改；
 * 前台查询只返回已通过（1）的评论。</p>
 */
public interface CommentService {

    /**
     * 发表评论。
     *
     * @param dto 入参
     * @param ip  来源 IP
     * @return 新评论 ID
     */
    Long create(CommentCreateDTO dto, String ip);

    /**
     * 查询某篇文章的评论树，只含已通过审核的评论。
     *
     * @param articleId 文章 ID
     * @return 顶级评论倒序，子评论正序
     */
    List<CommentNodeVO> tree(Long articleId);

    /**
     * 后台分页查询。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    PageResult<CommentVO> page(CommentQuery query);

    /**
     * 查询评论详情。
     *
     * @param id 评论 ID
     * @return 视图对象
     */
    CommentVO detail(Long id);

    /**
     * 审核评论：只允许待审 → 通过 / 拒绝。
     *
     * @param id     评论 ID
     * @param status 1 通过 / 2 拒绝
     */
    void audit(Long id, Integer status);

    /**
     * 删除评论，其全部后代评论在同一事务内级联删除。
     *
     * @param id 评论 ID
     */
    void delete(Long id);

    /**
     * 点赞。
     *
     * @param id 评论 ID
     * @return 点赞后的最新点赞数
     */
    int like(Long id);

    /**
     * 统计某篇文章已通过的评论数。
     *
     * @param articleId 文章 ID
     * @return 评论数
     */
    long countByArticle(Long articleId);
}
