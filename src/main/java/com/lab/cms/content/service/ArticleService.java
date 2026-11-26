package com.lab.cms.content.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.cms.content.dto.ArticleDetailVO;
import com.lab.cms.content.dto.ArticleSaveDTO;
import com.lab.cms.content.mapper.ArticleListRow;

/**
 * 文章服务：文章增删改查、状态流转与标签绑定。
 */
public interface ArticleService {

    /**
     * 多条件分页检索（不带标签筛选）。
     *
     * @param pageNo     页码，从 1 开始
     * @param pageSize   每页条数
     * @param status     状态，null 不限
     * @param categoryId 分类 ID，null 不限；传入父分类时自动包含其子分类
     * @param authorId   作者 ID，null 不限
     * @param keyword    标题或摘要关键词，null 不限
     */
    IPage<ArticleListRow> page(int pageNo, int pageSize, Integer status,
                               Long categoryId, Long authorId, String keyword);

    /**
     * 多条件分页检索（含标签筛选）。
     *
     * @param tagId 标签 ID，null 不限
     */
    IPage<ArticleListRow> page(int pageNo, int pageSize, Integer status,
                               Long categoryId, Long authorId, String keyword, Long tagId);

    /**
     * 文章详情，含分类名、作者名与标签。
     *
     * @throws com.lab.cms.common.BusinessException 不存在时抛 404
     */
    ArticleDetailVO detail(Long id);

    /**
     * 新增文章，初始状态为草稿。
     *
     * @param authorId 作者 ID，取自当前登录用户
     * @return 新文章 ID
     * @throws com.lab.cms.common.BusinessException 分类不存在时抛 400
     */
    Long create(ArticleSaveDTO dto, Long authorId);

    /**
     * 更新文章。
     * <p>已发布的文章不允许通过此接口修改正文，须先下架；
     * 否则发布内容可被静默篡改，绕过审核。</p>
     *
     * @param operatorId 操作人 ID
     * @throws com.lab.cms.common.BusinessException 不存在 404、无权限 403、状态不允许修改、版本冲突 409
     */
    void update(ArticleSaveDTO dto, Long operatorId);

    /**
     * 逻辑删除文章。
     *
     * @throws com.lab.cms.common.BusinessException 不存在 404 或无权删除 403
     */
    void delete(Long id, Long operatorId);

    /**
     * 提交审核：草稿 → 待审。
     *
     * @throws com.lab.cms.common.BusinessException 当前状态不允许该迁移时抛 409
     */
    void submitForAudit(Long id, Long operatorId);

    /**
     * 把文章状态置为已发布（审核通过或编辑直接发布）。
     *
     * @param remark 审核意见，写入审核历史；可为空
     * @throws com.lab.cms.common.BusinessException 当前状态不允许该迁移时抛 409
     */
    void publish(Long id, Long operatorId, String remark);

    /**
     * 下架：已发布 → 已下架。
     *
     * @param remark 下架原因，写入审核历史；可为空
     */
    void offline(Long id, Long operatorId, String remark);

    /**
     * 审核驳回：待审 → 草稿。
     *
     * @param remark 驳回意见，必填——历史里只有「驳回了」而没说原因，作者无从修改
     * @throws com.lab.cms.common.BusinessException 当前状态不允许、或意见为空时抛业务异常
     */
    void reject(Long id, Long operatorId, String remark);

    /**
     * 整体重设某文章的标签集合。
     * <p>独立于 update：编辑正文与调整标签是两件事，
     * 分开可让前端在编辑页只改标签时不必提交整篇文章。</p>
     *
     * @param tagIds 新标签集合；空表示清空
     * @throws com.lab.cms.common.BusinessException 文章不存在 404、非作者且非管理员 403、标签不存在 400
     */
    void replaceTags(Long id, java.util.List<Long> tagIds, Long operatorId);
}
