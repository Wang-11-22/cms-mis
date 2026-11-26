package com.lab.cms.content.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.content.entity.CmsArticleAudit;
import com.lab.cms.content.mapper.AuditRecordRow;
import com.lab.cms.content.mapper.CmsArticleAuditMapper;
import com.lab.cms.content.service.ArticleAuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 审核历史查询实现。
 * <p>SQL 只取原始状态码，中文描述在 Java 侧补全：
 * 状态与动作的映射集中在 {@link ArticleStatusMachine} 与
 * {@link CmsArticleAudit#actionText(Integer)}，
 * 若在 XML 里用 CASE WHEN 硬编码，规则一旦调整就要同时改两处。</p>
 */
@Service
public class ArticleAuditServiceImpl implements ArticleAuditService {

    private static final Logger log = LoggerFactory.getLogger(ArticleAuditServiceImpl.class);

    private static final int MAX_PAGE_SIZE = 100;

    private final CmsArticleAuditMapper auditMapper;

    public ArticleAuditServiceImpl(CmsArticleAuditMapper auditMapper) {
        this.auditMapper = auditMapper;
    }

    @Override
    public List<AuditRecordRow> timelineOfArticle(Long articleId) {
        if (articleId == null) {
            return java.util.Collections.emptyList();
        }
        List<AuditRecordRow> rows = auditMapper.selectByArticleId(articleId);
        fillTexts(rows);
        log.debug("查询审核轨迹: articleId={}, 记录数={}", articleId, rows.size());
        return rows;
    }

    @Override
    public IPage<AuditRecordRow> page(int pageNo, int pageSize,
                                      Long articleId, Long auditorId, Integer action) {
        int safePageNo = Math.max(pageNo, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);

        Page<AuditRecordRow> page = new Page<>(safePageNo, safeSize);
        IPage<AuditRecordRow> result =
                auditMapper.selectPageWithRefs(page, articleId, auditorId, action);
        fillTexts(result.getRecords());
        return result;
    }

    /**
     * 补齐动作与状态的中文描述。
     * <p>在 Java 侧补而不是 SQL 侧 CASE WHEN：状态映射只有一处定义，
     * 否则 XML 与 ArticleStatusMachine 会各维护一份、迟早不一致。</p>
     */
    private void fillTexts(List<AuditRecordRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (AuditRecordRow row : rows) {
            row.setActionText(CmsArticleAudit.actionText(row.getAction()));
            row.setFromStatusText(ArticleStatusMachine.statusText(row.getFromStatus()));
            row.setToStatusText(ArticleStatusMachine.statusText(row.getToStatus()));
        }
    }
}
