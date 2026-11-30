package com.lab.cms.web;

import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.log.annotation.OperLog;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.auth.login.security.RateLimit;
import com.lab.cms.common.PageResult;
import com.lab.cms.common.Result;
import com.lab.cms.content.comment.dto.CommentAuditDTO;
import com.lab.cms.content.comment.dto.CommentCreateDTO;
import com.lab.cms.content.comment.dto.CommentQuery;
import com.lab.cms.content.comment.entity.CommentNodeVO;
import com.lab.cms.content.comment.entity.CommentVO;
import com.lab.cms.content.comment.service.CommentService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * 评论接口。
 * <p>放在 {@code com.lab.cms.web} 包下：{@code SpringMvcConfig} 的子容器只扫描该包与
 * {@code common.exception}，放在 {@code content.comment.controller} 不会被注册（会 404）。
 * 待组长把子容器改为按注解扫描全部包后，可迁回 content 模块内。</p>
 */
@RestController
@RequestMapping("/api/comment")
public class CommentController {

    /** DB 中 ip 字段为 VARCHAR(64) */
    private static final int MAX_IP_LENGTH = 64;

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /**
     * 发表评论。
     * <p>限流按用户：评论是刷屏与灌水的重灾区，同一用户一分钟 5 条足够正常交流。</p>
     */
    @PostMapping
    @RateLimit(count = 5, seconds = 60, key = RateLimit.Key.USER, message = "评论过于频繁，请稍后再试")
    public Result<Long> create(@Valid @RequestBody CommentCreateDTO dto, HttpServletRequest request) {
        return Result.ok(commentService.create(dto, resolveClientIp(request)));
    }

    /**
     * 查询文章评论树（前台，只返回已通过审核的评论）。
     */
    @GetMapping("/tree")
    public Result<List<CommentNodeVO>> tree(@RequestParam("articleId") Long articleId) {
        return Result.ok(commentService.tree(articleId));
    }

    /**
     * 分页查询评论（后台）。
     * <p>与前台 {@code /tree} 的区别：本接口不过滤审核状态，会返回待审与已拒绝的评论，
     * 等于把未公开内容暴露给调用方，故要求 {@code article:audit} 权限。</p>
     */
    @GetMapping("/page")
    @RequirePermission(PermConstants.ARTICLE_AUDIT)
    public Result<PageResult<CommentVO>> page(CommentQuery query) {
        return Result.ok(commentService.page(query));
    }

    /**
     * 查询文章已通过的评论数。
     */
    @GetMapping("/count")
    public Result<Long> count(@RequestParam("articleId") Long articleId) {
        return Result.ok(commentService.countByArticle(articleId));
    }

    /**
     * 查询评论详情。
     */
    @GetMapping("/{id:\\d+}")
    public Result<CommentVO> detail(@PathVariable("id") Long id) {
        return Result.ok(commentService.detail(id));
    }

    /**
     * 审核评论，只允许待审 → 通过 / 拒绝。
     * <p>复用 {@code article:audit}：审核话术类内容与审核文章性质相同，
     * 由审核员角色统一负责，不为评论单开权限点。</p>
     */
    @PutMapping("/{id:\\d+}/audit")
    @RequirePermission(PermConstants.ARTICLE_AUDIT)
    @OperLog(module = "评论管理", operation = "审核评论")
    public Result<Void> audit(@PathVariable("id") Long id, @Valid @RequestBody CommentAuditDTO dto) {
        commentService.audit(id, dto.getStatus());
        return Result.ok();
    }

    /**
     * 删除评论，子评论级联删除。
     * <p>复用 {@code article:delete}：删除是破坏性操作，与删文章同属管理员权限；
     * 给审核员则审核员可清空一整个讨论串，代价过高。</p>
     */
    @DeleteMapping("/{id:\\d+}")
    @RequirePermission(PermConstants.ARTICLE_DELETE)
    @OperLog(module = "评论管理", operation = "删除评论")
    public Result<Void> delete(@PathVariable("id") Long id) {
        commentService.delete(id);
        return Result.ok();
    }

    /**
     * 点赞，返回最新点赞数。
     * <p>限流按「用户 + 接口」：点赞是最容易被脚本刷的接口，
     * 正常用户一分钟点赞十几条已属频繁，20 次足够；按接口计数避免与其他接口共用配额。</p>
     */
    @PostMapping("/{id:\\d+}/like")
    @RateLimit(count = 20, seconds = 60, key = RateLimit.Key.USER_AND_API, message = "操作过于频繁，请稍后再试")
    public Result<Integer> like(@PathVariable("id") Long id) {
        return Result.ok(commentService.like(id));
    }

    /**
     * 取客户端 IP：优先 X-Forwarded-For 首个地址，取不到再退回远端地址，并截断到 64 字符。
     */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = null;
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            ip = forwarded.split(",")[0].trim();
        }
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.length() > MAX_IP_LENGTH) {
            ip = ip.substring(0, MAX_IP_LENGTH);
        }
        return ip;
    }
}
