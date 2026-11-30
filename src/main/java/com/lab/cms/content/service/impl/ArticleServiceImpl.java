package com.lab.cms.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.auth.entity.SysRole;
import com.lab.cms.auth.mapper.SysRoleMapper;
import com.lab.cms.content.dto.ArticleDetailVO;
import com.lab.cms.content.dto.ArticleSaveDTO;
import com.lab.cms.content.entity.CmsArticle;
import com.lab.cms.content.entity.CmsArticleAudit;
import com.lab.cms.content.entity.CmsCategory;
import com.lab.cms.content.mapper.ArticleListRow;
import com.lab.cms.content.mapper.CmsArticleAuditMapper;
import com.lab.cms.content.mapper.CmsArticleMapper;
import com.lab.cms.content.mapper.CmsCategoryMapper;
import com.lab.cms.content.service.ArticleService;
import com.lab.cms.content.service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章服务实现。
 * <p>关键约束：</p>
 * <ul>
 *   <li>新增文章一律从草稿开始，发布必须走状态机；</li>
 *   <li>只有草稿与已下架可编辑，待审与已发布禁止改正文；</li>
 *   <li>编辑与删除需要作者本人或 ADMIN，防止横向越权；</li>
 *   <li>乐观锁冲突返回 409，提示用户重新加载而非静默覆盖。</li>
 * </ul>
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    private static final Logger log = LoggerFactory.getLogger(ArticleServiceImpl.class);

    private static final int MAX_PAGE_SIZE = 100;

    private final CmsArticleMapper articleMapper;
    private final CmsArticleAuditMapper articleAuditMapper;
    private final CmsCategoryMapper categoryMapper;
    private final TagService tagService;
    private final SysRoleMapper roleMapper;

    public ArticleServiceImpl(CmsArticleMapper articleMapper,
                              CmsArticleAuditMapper articleAuditMapper,
                              CmsCategoryMapper categoryMapper,
                              TagService tagService,
                              SysRoleMapper roleMapper) {
        this.articleMapper = articleMapper;
        this.articleAuditMapper = articleAuditMapper;
        this.categoryMapper = categoryMapper;
        this.tagService = tagService;
        this.roleMapper = roleMapper;
    }

    @Override
    public IPage<ArticleListRow> page(int pageNo, int pageSize, Integer status,
                                      Long categoryId, Long authorId, String keyword) {
        // 暂时不带标签筛选，保持与旧签名兼容；带标签的版本见 pageWithTag
        return page(pageNo, pageSize, status, categoryId, authorId, keyword, null);
    }

    @Override
    public IPage<ArticleListRow> page(int pageNo, int pageSize, Integer status,
                                      Long categoryId, Long authorId, String keyword, Long tagId) {
        int safePageNo = Math.max(pageNo, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);

        // 按父分类筛选时展开整棵子树：只传父 ID 会漏掉子分类下的文章。
        // 例如点「新闻中心」应同时看到「公司新闻」「行业动态」下的内容。
        List<Long> categoryIds = null;
        if (categoryId != null) {
            categoryIds = categoryMapper.selectSelfAndDescendantIds(categoryId);
        }

        Page<ArticleListRow> page = new Page<>(safePageNo, safeSize);
        return articleMapper.selectPageWithRefs(page, status, categoryIds, authorId,
                emptyToNull(keyword), tagId);
    }

    @Override
    public ArticleDetailVO detail(Long id) {
        CmsArticle article = requireArticle(id);
        CmsCategory category = article.getCategoryId() == null
                ? null : categoryMapper.selectById(article.getCategoryId());

        ArticleDetailVO vo = new ArticleDetailVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setSummary(article.getSummary());
        vo.setContent(article.getContent());
        vo.setCategoryId(article.getCategoryId());
        vo.setCategoryName(category == null ? null : category.getName());
        vo.setAuthorId(article.getAuthorId());
        // 作者名由列表接口的 join 提供；详情页单独查会多一次往返，
        // 这里返回 ID，由前端用已缓存的用户信息渲染，或后续用 UserMapper 补
        vo.setStatus(article.getStatus());
        vo.setStatusText(ArticleStatusMachine.statusText(article.getStatus()));
        vo.setViewCount(article.getViewCount());
        vo.setPublishTime(article.getPublishTime());
        vo.setAuditBy(article.getAuditBy());
        vo.setAuditTime(article.getAuditTime());
        vo.setAuditRemark(article.getAuditRemark());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());
        vo.setVersion(article.getVersion());
        vo.setTags(tagService.tagsOfArticle(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ArticleSaveDTO dto, Long authorId) {
        ensureCategoryExists(dto.getCategoryId());

        CmsArticle article = new CmsArticle();
        article.setTitle(dto.getTitle().trim());
        article.setSummary(trimToNull(dto.getSummary()));
        article.setContent(dto.getContent());
        article.setCategoryId(dto.getCategoryId());
        article.setAuthorId(authorId);
        // 新增一律草稿：即使有 publish 权限也不允许一步到已发布，
        // 否则审核统计与审核历史会缺失
        article.setStatus(CmsArticle.STATUS_DRAFT);
        article.setViewCount(0);
        article.setDeleted(0);
        article.setVersion(0);
        articleMapper.insert(article);

        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            tagService.replaceArticleTags(article.getId(), dto.getTagIds());
        }

        log.info("新增文章: id={}, title={}, authorId={}", article.getId(), article.getTitle(), authorId);
        return article.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(ArticleSaveDTO dto, Long operatorId) {
        if (dto.getId() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文章 ID 不能为空");
        }
        CmsArticle existing = requireArticle(dto.getId());
        ensureCanModify(existing, operatorId);
        ensureEditable(existing);
        ensureCategoryExists(dto.getCategoryId());

        CmsArticle article = new CmsArticle();
        article.setId(existing.getId());
        article.setTitle(dto.getTitle().trim());
        article.setSummary(trimToNull(dto.getSummary()));
        article.setContent(dto.getContent());
        article.setCategoryId(dto.getCategoryId());
        // 前端回传的版本用于乐观锁；不回传则用当前版本（等价于最后写入生效，
        // 由前端决定是否要强冲突检测）
        article.setVersion(dto.getVersion() == null ? existing.getVersion() : dto.getVersion());

        int affected = articleMapper.updateById(article);
        if (affected == 0) {
            // 乐观锁插件在版本不匹配时把 WHERE 加 version 条件，影响行数为 0
            log.warn("文章更新冲突: id={}, 期望版本={}", dto.getId(), article.getVersion());
            throw new BusinessException(ErrorCode.CONFLICT,
                    "文章已被他人修改，请刷新后重试");
        }

        if (dto.getTagIds() != null) {
            tagService.replaceArticleTags(existing.getId(), dto.getTagIds());
        }

        log.info("更新文章: id={}, operatorId={}", dto.getId(), operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long operatorId) {
        CmsArticle article = requireArticle(id);
        ensureCanModify(article, operatorId);

        // @TableLogic：deleteById 实际是 UPDATE SET deleted = 1，数据行保留
        articleMapper.deleteById(id);
        log.info("删除文章: id={}, operatorId={}", id, operatorId);
    }

    /**
     * 提交审核：草稿 → 待审。
     * <p>本动作由作者发起，必须校验归属——否则任意编辑都能把别人的草稿送进审核队列，
     * 审核员会看到不属于该作者提交的内容，还会污染审核统计。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitForAudit(Long id, Long operatorId) {
        CmsArticle article = requireArticle(id);
        ensureCanModify(article, operatorId);
        transit(id, operatorId, ArticleStatusMachine.Action.SUBMIT, null, null);
    }

    /**
     * 审核通过：待审 → 已发布。
     * <p>本动作由审核员发起，<b>不校验归属</b>——审核员的职责就是处理他人的稿件，
     * 若要求作者本人才能通过，审核流程根本无法进行。
     * 谁能调用由 {@code article:audit} 权限点控制（见 Controller）。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id, Long operatorId, String remark) {
        transit(id, operatorId, ArticleStatusMachine.Action.APPROVE, operatorId, remark);
    }

    /**
     * 下架：已发布 → 已下架。
     * <p>与 publish 同理，属于审核/管理动作，由 {@code article:publish} 权限点控制，不校验归属。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offline(Long id, Long operatorId, String remark) {
        transit(id, operatorId, ArticleStatusMachine.Action.OFFLINE, operatorId, remark);
    }

    /**
     * 审核驳回：待审 → 草稿。
     * <p>与 publish 同理属于审核动作，不校验归属（审核员要处理他人稿件），
     * 但必须防止「自己审自己的文章」——见 {@link #ensureNotSelfAudit}。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, Long operatorId, String remark) {
        // 驳回必须给理由，否则作者收到「已驳回」却不知道改什么
        if (remark == null || remark.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请填写驳回意见");
        }
        transit(id, operatorId, ArticleStatusMachine.Action.REJECT, operatorId, remark.trim());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceTags(Long id, List<Long> tagIds, Long operatorId) {
        CmsArticle article = requireArticle(id);
        ensureCanModify(article, operatorId);
        // 待审/已发布同样禁止改标签：标签影响检索与展示，属于线上内容的一部分
        ensureEditable(article);
        tagService.replaceArticleTags(id, tagIds);
    }

    // ---------- 内部方法 ----------

    /**
     * 统一的状态迁移入口：校验状态机、更新状态字段与时间戳。
     *
     * @param auditBy 审核人；为 null 表示非审核动作（如提交审核）
     */
    private void transit(Long id, Long operatorId, ArticleStatusMachine.Action action,
                         Long auditBy, String remark) {
        CmsArticle article = requireArticle(id);
        int current = article.getStatus() == null ? CmsArticle.STATUS_DRAFT : article.getStatus();

        if (!ArticleStatusMachine.canTransit(current, action)) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "当前状态为「" + ArticleStatusMachine.statusText(current)
                            + "」，不能执行该操作");
        }
        int next = ArticleStatusMachine.nextStatus(current, action);

        // 审核类动作不允许作者本人执行：自己写的稿子自己审，
        // 审核环节就失去意义，且审核历史里会出现「作者 = 审核人」的矛盾记录。
        if (auditBy != null) {
            ensureNotSelfAudit(article, operatorId, action);
        }

        CmsArticle update = new CmsArticle();
        update.setId(id);
        update.setStatus(next);
        update.setVersion(article.getVersion());
        if (next == CmsArticle.STATUS_PUBLISHED) {
            update.setPublishTime(LocalDateTime.now());
        }
        if (auditBy != null) {
            update.setAuditBy(auditBy);
            update.setAuditTime(LocalDateTime.now());
        }

        int affected = articleMapper.updateById(update);
        if (affected == 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "文章已被他人修改，请刷新后重试");
        }

        // 历史记录与状态更新在同一事务内：状态改了但历史没落，轨迹就断了
        recordAudit(id, current, next, action, operatorId, remark);
        log.info("文章状态迁移: id={}, {} -> {}, action={}",
                id, ArticleStatusMachine.statusText(current), ArticleStatusMachine.statusText(next), action);
    }

    /**
     * 禁止作者本人执行审核类动作。
     * <p>只约束「审核通过」与「驳回」：这两种动作会让文章状态在「作者提交」与
     * 「审核员判定」之间流转，作者自审等于既当运动员又当裁判。</p>
     * <p>「下架」不在此列：管理员下架自己写的（或他人写的）文章都是正常运维操作。
     * 管理员同样受此约束——审核制的意义在于双人复核，与账号特权无关。</p>
     *
     * @param article  目标文章
     * @param operator 操作人
     * @param action   状态机动作
     * @throws BusinessException 作者本人执行审核动作时抛 403
     */
    private void ensureNotSelfAudit(CmsArticle article, Long operator, ArticleStatusMachine.Action action) {
        if (action != ArticleStatusMachine.Action.APPROVE
                && action != ArticleStatusMachine.Action.REJECT) {
            return;
        }
        if (operator != null && operator.equals(article.getAuthorId())) {
            log.warn("拒绝自审: articleId={}, operatorId={}, action={}",
                    article.getId(), operator, action);
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "不能审核自己提交的文章，请由其他审核员处理");
        }
    }

    /**
     * 写入一条审核历史。
     * <p>写失败不应影响主流程：历史是辅助信息，丢一条比让状态迁移整体回滚更可接受。
     * 但记录是与状态更新同事务的，若 insert 抛异常仍会回滚——这里刻意不 try-catch，
     * 因为「状态变了、历史丢了」比「两者一起失败、用户重试」更难排查。</p>
     *
     * @param from   迁移前状态
     * @param to     迁移后状态
     * @param action 状态机动作
     * @param remark 审核意见，可为空
     */
    private void recordAudit(Long articleId, int from, int to,
                             ArticleStatusMachine.Action action, Long operatorId, String remark) {
        Integer auditAction = AuditActionMapping.toAuditAction(action);
        if (auditAction == null) {
            // 该动作无对应历史语义，不记录
            return;
        }
        CmsArticleAudit record = new CmsArticleAudit();
        record.setArticleId(articleId);
        record.setAction(auditAction);
        record.setFromStatus(from);
        record.setToStatus(to);
        record.setAuditorId(operatorId);
        record.setRemark(remark);
        articleAuditMapper.insert(record);
    }

    private CmsArticle requireArticle(Long id) {
        CmsArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    private void ensureCategoryExists(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请选择分类");
        }
        if (categoryMapper.selectById(categoryId) == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "所选分类不存在: " + categoryId);
        }
    }

    private void ensureEditable(CmsArticle article) {
        int status = article.getStatus() == null ? CmsArticle.STATUS_DRAFT : article.getStatus();
        if (!ArticleStatusMachine.isEditable(status)) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "「" + ArticleStatusMachine.statusText(status)
                            + "」状态的文章不可编辑，请先下架或等待审核完成");
        }
    }

    /**
     * 横向越权校验：只有作者本人或 ADMIN 可改删。
     * <p>判定逻辑在 {@link OwnershipGuard}，那里有穷举测试覆盖各种角色组合。
     * 本方法只负责取出操作人的角色编码——这一步需要查库，放在纯逻辑之外。</p>
     */
    private void ensureCanModify(CmsArticle article, Long operatorId) {
        if (operatorId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        // 作者本人无需查角色，省一次查询（编辑改自己文章是最常见的路径）
        if (operatorId.equals(article.getAuthorId())) {
            return;
        }
        OwnershipGuard.ensureCanModify(article.getAuthorId(), operatorId, roleCodesOf(operatorId));
    }

    /**
     * 查操作人的角色编码集合。
     * <p>原实现用 {@code roles.stream()} 直接遍历，若 Mapper 返回 null 会抛空指针。
     * 这里显式处理 null，返回空集合——{@link OwnershipGuard} 会把空集合按非管理员处理，
     * 即「查不到角色就拒绝跨作者操作」，宁可多拦一次。</p>
     */
    private List<String> roleCodesOf(Long userId) {
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        if (roles == null || roles.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        List<String> codes = new java.util.ArrayList<>(roles.size());
        for (SysRole role : roles) {
            if (role != null && role.getRoleCode() != null) {
                codes.add(role.getRoleCode());
            }
        }
        return codes;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String emptyToNull(String value) {
        return trimToNull(value);
    }
}
