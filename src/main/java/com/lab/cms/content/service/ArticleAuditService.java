package com.lab.cms.content.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.cms.content.mapper.AuditRecordRow;

import java.util.List;

/**
 * 审核历史查询服务：只读，不负责写入。
 * <p>写入由 {@code ArticleServiceImpl.transit()} 在同一事务内完成，
 * 本服务只做查询与视图补全（状态码翻译、动作描述）。</p>
 */
public interface ArticleAuditService {

    /**
     * 某文章的完整审核轨迹，按时间正序（最早在前）。
     * <p>审核记录页展示「从提交到发布」的时间线，正序更符合阅读习惯。</p>
     *
     * @param articleId 文章 ID
     * @return 审核记录列表；无记录返回空列表而非 null
     */
    List<AuditRecordRow> timelineOfArticle(Long articleId);

    /**
     * 分页查询审核历史，供审核记录页跨文章查看。
     *
     * @param pageNo    页码，从 1 开始
     * @param pageSize  每页条数
     * @param articleId 文章 ID，null 不限
     * @param auditorId 操作人 ID，null 不限
     * @param action    动作，null 不限
     * @return 分页结果，按时间倒序（最新在前）
     */
    IPage<AuditRecordRow> page(int pageNo, int pageSize,
                               Long articleId, Long auditorId, Integer action);
}
