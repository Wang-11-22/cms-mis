package com.lab.cms.content.comment.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.PageResult;
import com.lab.cms.content.comment.dto.CommentCreateDTO;
import com.lab.cms.content.comment.dto.CommentQuery;
import com.lab.cms.content.comment.entity.Comment;
import com.lab.cms.content.comment.entity.CommentNodeVO;
import com.lab.cms.content.comment.entity.CommentVO;
import com.lab.cms.content.comment.service.CommentService;
import com.lab.cms.content.mapper.CommentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论业务实现。
 */
@Service
public class CommentServiceImpl implements CommentService {

    private static final Logger log = LoggerFactory.getLogger(CommentServiceImpl.class);

    /** 每页条数上限，与前端分页组件保持一致 */
    private static final long MAX_PAGE_SIZE = 100L;

    /** 默认每页条数 */
    private static final long DEFAULT_PAGE_SIZE = 10L;

    /** 评论内容长度上限，与 DB 的 VARCHAR(1000) 对齐 */
    private static final int MAX_CONTENT_LENGTH = 1000;

    private final CommentMapper commentMapper;

    public CommentServiceImpl(CommentMapper commentMapper) {
        this.commentMapper = commentMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CommentCreateDTO dto, String ip) {
        String content = dto.getContent() == null ? "" : dto.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "评论内容不能为空");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "评论内容不能超过 " + MAX_CONTENT_LENGTH + " 字");
        }

        // 先判文章存在，避免外键异常被全局处理器兜成 500
        if (commentMapper.countArticleById(dto.getArticleId()) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文章不存在");
        }

        long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (parentId != 0L) {
            Comment parent = commentMapper.selectById(parentId);
            if (parent == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "父评论不存在");
            }
            if (!dto.getArticleId().equals(parent.getArticleId())) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "父评论不属于该文章");
            }
            if (parent.getStatus() == null || parent.getStatus() != Comment.STATUS_APPROVED) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "父评论未通过审核，不能回复");
            }
        }

        Comment comment = new Comment();
        comment.setArticleId(dto.getArticleId());
        comment.setParentId(parentId);
        comment.setUserId(dto.getUserId());
        comment.setContent(content);
        // 审核状态不接受客户端指定，一律进入待审
        comment.setStatus(Comment.STATUS_PENDING);
        comment.setLikeCount(0);
        comment.setIp(ip);
        // cms_comment.create_time 为 NOT NULL，这里显式赋值做兜底：
        // 本分支的 SpringConfig 未向 GlobalConfig 注册 MetaObjectHandler（王傲天已在 feat/base 的
        // 2cac299 修复），合并后自动填充可用，此处赋值也不会冲突（填充只在字段为 null 时生效）。
        comment.setCreateTime(LocalDateTime.now());
        commentMapper.insert(comment);

        log.info("发表评论 id={}, articleId={}, userId={}, parentId={}",
                comment.getId(), comment.getArticleId(), comment.getUserId(), parentId);
        return comment.getId();
    }

    @Override
    public List<CommentNodeVO> tree(Long articleId) {
        List<CommentNodeVO> rows = commentMapper.selectApprovedByArticle(articleId);
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }

        // 一次查全量后内存组树：避免按父节点递归查库造成的 N+1
        Map<Long, CommentNodeVO> index = new LinkedHashMap<>();
        for (CommentNodeVO row : rows) {
            index.put(row.getId(), row);
        }

        List<CommentNodeVO> roots = new ArrayList<>();
        for (CommentNodeVO row : rows) {
            CommentNodeVO node = index.get(row.getId());
            Long parentId = node.getParentId();
            CommentNodeVO parent = (parentId == null || parentId == 0L) ? null : index.get(parentId);
            if (parent == null) {
                // 顶级评论，或父评论未通过审核被过滤掉，此时把当前节点提升为根，避免评论丢失
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }

        // 查询已按 create_time 正序，子评论天然正序；顶级按需求倒序
        Collections.reverse(roots);
        return roots;
    }

    @Override
    public PageResult<CommentVO> page(CommentQuery query) {
        CommentQuery q = query == null ? new CommentQuery() : query;
        long current = (q.getPage() == null || q.getPage() < 1L) ? 1L : q.getPage();
        long size = (q.getSize() == null || q.getSize() < 1L) ? DEFAULT_PAGE_SIZE : Math.min(q.getSize(), MAX_PAGE_SIZE);

        Page<CommentVO> page = new Page<>(current, size);
        IPage<CommentVO> result = commentMapper.selectCommentPage(page, q);
        return PageResult.of(result);
    }

    @Override
    public CommentVO detail(Long id) {
        CommentVO vo = commentMapper.selectCommentDetail(id);
        if (vo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, Integer status) {
        if (status == null
                || (status != Comment.STATUS_APPROVED && status != Comment.STATUS_REJECTED)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "审核结果只能是 1（通过）或 2（拒绝）");
        }

        Comment existing = commentMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        if (existing.getStatus() == null || existing.getStatus() != Comment.STATUS_PENDING) {
            // 审核不可逆，避免反复横跳
            throw new BusinessException(ErrorCode.CONFLICT, "该评论已审核，不可重复审核");
        }

        commentMapper.update(null, Wrappers.<Comment>lambdaUpdate()
                .eq(Comment::getId, id)
                .set(Comment::getStatus, status));

        log.info("审核评论 id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        List<Long> ids = commentMapper.selectSelfAndDescendantIds(id);
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        commentMapper.deleteByIds(ids);
        log.info("删除评论 id={}, 连带子评论共 {} 条", id, ids.size());
    }

    @Override
    public int like(Long id) {
        int affected = commentMapper.increaseLikeCount(id);
        if (affected == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        Comment latest = commentMapper.selectById(id);
        return latest == null || latest.getLikeCount() == null ? 0 : latest.getLikeCount();
    }

    @Override
    public long countByArticle(Long articleId) {
        return commentMapper.countApprovedByArticle(articleId);
    }
}
