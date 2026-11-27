package com.lab.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.cms.content.entity.CmsArticleAudit;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 审核历史数据访问。
 * <p>历史记录只增不改，因此不提供更新方法；删除由 cms_article 的外键级联处理。</p>
 */
public interface CmsArticleAuditMapper extends BaseMapper<CmsArticleAudit> {

    /**
     * 查询某文章的审核轨迹，按时间正序（最早的在最前）。
     * <p>审核记录页需要「从提交到发布」的时间线，故用正序；
     * 若前端要倒序展示最新在前，由前端翻转即可。</p>
     *
     * @param articleId 文章 ID
     * @return 审核记录列表
     */
    List<AuditRecordRow> selectByArticleId(@Param("articleId") Long articleId);

    /**
     * 分页查询审核历史，支持按文章、操作人、动作筛选，供日志/审核记录页使用。
     *
     * @param page      分页参数
     * @param articleId 文章 ID，null 不限
     * @param auditorId 操作人 ID，null 不限
     * @param action    动作，null 不限
     * @return 分页结果，含文章标题与操作人姓名
     */
    IPage<AuditRecordRow> selectPageWithRefs(IPage<AuditRecordRow> page,
                                             @Param("articleId") Long articleId,
                                             @Param("auditorId") Long auditorId,
                                             @Param("action") Integer action);

    /**
     * 统计某文章的审核次数，用于详情页展示「共 N 次审核」。
     */
    @Select("SELECT COUNT(*) FROM cms_article_audit WHERE article_id = #{articleId}")
    long countByArticleId(@Param("articleId") Long articleId);
}
