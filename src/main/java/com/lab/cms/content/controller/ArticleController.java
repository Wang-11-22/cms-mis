package com.lab.cms.content.controller;

import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.auth.login.security.RateLimit;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.PageResult;
import com.lab.cms.common.Result;
import com.lab.cms.log.annotation.OperLog;
import com.lab.cms.content.dto.ArticleDetailVO;
import com.lab.cms.content.dto.ArticleSaveDTO;
import com.lab.cms.content.dto.AuditRequest;
import com.lab.cms.content.entity.CmsTag;
import com.lab.cms.content.mapper.ArticleListRow;
import com.lab.cms.content.mapper.AuditRecordRow;
import com.lab.cms.content.service.ArticleAuditService;
import com.lab.cms.content.service.ArticleService;
import com.lab.cms.content.service.TagService;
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
 * 文章接口。
 * <p>权限划分：</p>
 * <ul>
 *   <li>列表与详情：只要求登录（前台浏览、编辑选文章都要用）；</li>
 *   <li>新增/编辑/删除：分别要求 article:add / article:edit / article:delete；</li>
 *   <li>提交审核：article:publish（把自己的草稿送审）；</li>
 *   <li>发布与下架：article:publish / article:publish，审核通过另用 article:audit。</li>
 * </ul>
 * <p>作者归属校验（只能改自己的文章）在 Service 层，权限点在校验「有没有这个动作的权限」，
 * 两者不重叠。</p>
 */
@RestController
@RequestMapping("/api/content/articles")
public class ArticleController {

    private final ArticleService articleService;
    private final TagService tagService;
    private final ArticleAuditService articleAuditService;

    public ArticleController(ArticleService articleService,
                             TagService tagService,
                             ArticleAuditService articleAuditService) {
        this.articleService = articleService;
        this.tagService = tagService;
        this.articleAuditService = articleAuditService;
    }

    /**
     * 分页多条件检索。
     * <p>所有条件可组合、可省略。示例：
     * {@code /api/content/articles?status=2&categoryId=1&tagId=3&keyword=审核}</p>
     *
     * @param categoryId 分类 ID；传父分类时会自动包含其全部子分类下的文章
     * @param tagId      标签 ID，用于「按标签筛选」
     */
    @GetMapping
    public Result<PageResult<ArticleListRow>> page(
            @RequestParam(value = "pageNo", required = false, defaultValue = "1") int pageNo,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "authorId", required = false) Long authorId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "tagId", required = false) Long tagId) {

        return Result.ok(PageResult.of(
                articleService.page(pageNo, pageSize, status, categoryId, authorId, keyword, tagId)));
    }

    /** 文章详情 */
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.detail(id));
    }

    /**
     * 新增文章，作者取自当前登录用户，不接受前端传入。
     * <p>限流按用户：正常写稿不会一分钟发 10 篇，超限多半是脚本。</p>
     */
    @PostMapping
    @RequirePermission(PermConstants.ARTICLE_ADD)
    @RateLimit(count = 10, seconds = 60, key = RateLimit.Key.USER, message = "发布过于频繁，请稍后再试")
    public Result<Long> create(@Valid @RequestBody ArticleSaveDTO dto, HttpServletRequest request) {
        dto.setId(null);
        return Result.ok(articleService.create(dto, currentUserId(request)));
    }

    /** 编辑文章 */
    @PutMapping("/{id}")
    @RequirePermission(PermConstants.ARTICLE_EDIT)
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody ArticleSaveDTO dto,
                               HttpServletRequest request) {
        dto.setId(id);
        articleService.update(dto, currentUserId(request));
        return Result.ok();
    }

    /** 逻辑删除文章 */
    @DeleteMapping("/{id}")
    @OperLog(module = "内容管理", operation = "删除文章")
    @RequirePermission(PermConstants.ARTICLE_DELETE)
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        articleService.delete(id, currentUserId(request));
        return Result.ok();
    }

    /** 提交审核：草稿 → 待审 */
    @PostMapping("/{id}/submit")
    @OperLog(module = "内容管理", operation = "提交审核")
    @RequirePermission(PermConstants.ARTICLE_PUBLISH)
    public Result<Void> submit(@PathVariable Long id, HttpServletRequest request) {
        articleService.submitForAudit(id, currentUserId(request));
        return Result.ok();
    }

    /**
     * 审核通过：待审 → 已发布。
     * <p>审核意见可选，会写入审核历史。</p>
     */
    @PostMapping("/{id}/approve")
    @OperLog(module = "内容管理", operation = "审核通过")
    @RequirePermission(PermConstants.ARTICLE_AUDIT)
    public Result<Void> approve(@PathVariable Long id,
                                @RequestBody(required = false) AuditRequest body,
                                HttpServletRequest request) {
        articleService.publish(id, currentUserId(request),
                body == null ? null : body.getRemark());
        return Result.ok();
    }

    /**
     * 审核驳回：待审 → 草稿。
     * <p>必须填写驳回意见——历史里只有「驳回了」而没说原因，作者无从修改。</p>
     */
    @PostMapping("/{id}/reject")
    @OperLog(module = "内容管理", operation = "审核驳回")
    @RequirePermission(PermConstants.ARTICLE_AUDIT)
    public Result<Void> reject(@PathVariable Long id,
                               @RequestBody(required = false) AuditRequest body,
                               HttpServletRequest request) {
        String remark = body == null ? null : body.getRemark();
        articleService.reject(id, currentUserId(request), remark);
        return Result.ok();
    }

    /** 下架：已发布 → 已下架 */
    @PostMapping("/{id}/offline")
    @OperLog(module = "内容管理", operation = "文章下架")
    @RequirePermission(PermConstants.ARTICLE_PUBLISH)
    public Result<Void> offline(@PathVariable Long id,
                                @RequestBody(required = false) AuditRequest body,
                                HttpServletRequest request) {
        articleService.offline(id, currentUserId(request),
                body == null ? null : body.getRemark());
        return Result.ok();
    }

    /**
     * 查询某文章的审核轨迹，按时间正序。
     * <p>用于文章详情页的「审核记录」标签页，展示从提交到发布的完整时间线。</p>
     */
    @GetMapping("/{id}/audits")
    public Result<List<AuditRecordRow>> auditTimeline(@PathVariable Long id) {
        return Result.ok(articleAuditService.timelineOfArticle(id));
    }

    /**
     * 查询某文章已绑定的标签。
     * <p>详情接口已返回标签，本接口用于「只更新标签区域」的独立刷新。</p>
     */
    @GetMapping("/{id}/tags")
    public Result<List<CmsTag>> tagsOfArticle(@PathVariable Long id) {
        return Result.ok(tagService.tagsOfArticle(id));
    }

    /**
     * 整体重设某文章的标签集合。
     * <p>用 PUT 表达幂等语义：同样的标签集合重复提交结果一致；
     * 传空数组表示清空全部标签。</p>
     */
    @PutMapping("/{id}/tags")
    @RequirePermission(PermConstants.ARTICLE_EDIT)
    public Result<Void> replaceTags(@PathVariable Long id,
                                    @RequestBody(required = false) List<Long> tagIds,
                                    HttpServletRequest request) {
        // 走 Service 的同一套作者归属校验，避免给别人的文章改标签
        articleService.replaceTags(id, tagIds, currentUserId(request));
        return Result.ok();
    }

    /**
     * 取当前登录用户 ID。
     * <p>拦截器未注册时也可能走到这里，故仍做非空兜底，
     * 避免把 null 传给 Service 后变成难查的空指针。</p>
     */
    private Long currentUserId(HttpServletRequest request) {
        LoginUser loginUser = LoginContext.get(request);
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getUserId();
    }
}
