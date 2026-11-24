package com.lab.cms.content.service;

import com.lab.cms.content.dto.TagSaveDTO;
import com.lab.cms.content.entity.CmsTag;

import java.util.List;
import java.util.Map;

/**
 * 标签服务：标签的增删改查与文章标签绑定。
 */
public interface TagService {

    /**
     * 全部标签，按引用次数降序（热门标签靠前）。
     *
     * @param onlyEnabled true 时只返回启用标签
     */
    List<CmsTag> list(boolean onlyEnabled);

    /**
     * 新增标签。
     *
     * @return 新标签 ID
     * @throws com.lab.cms.common.BusinessException 标签名重复时抛 409
     */
    Long create(TagSaveDTO dto);

    /**
     * 更新标签。
     *
     * @throws com.lab.cms.common.BusinessException 标签不存在或名称重复
     */
    void update(TagSaveDTO dto);

    /**
     * 删除标签。仍被文章引用时拒绝删除，避免文章标签凭空消失。
     *
     * @throws com.lab.cms.common.BusinessException 仍被引用时抛 409
     */
    void delete(Long id);

    /**
     * 查询某文章已绑定标签。
     */
    List<CmsTag> tagsOfArticle(Long articleId);

    /**
     * 整体重设某文章的标签集合。
     * <p>先解绑全部再按新集合绑定：语义清晰且不会漏删；
     * 受影响的标签会重算 use_count。</p>
     *
     * @param articleId 文章 ID
     * @param tagIds    新标签 ID 集合；为空表示清空标签
     * @throws com.lab.cms.common.BusinessException 标签不存在时抛 400
     */
    void replaceArticleTags(Long articleId, List<Long> tagIds);

    /**
     * 批量查询多篇文章的标签，返回 articleId → 标签列表。
     * <p>列表页用，一次查询取回全部标签，避免按文章逐条查的 N+1。</p>
     */
    Map<Long, List<CmsTag>> tagsOfArticles(List<Long> articleIds);
}
