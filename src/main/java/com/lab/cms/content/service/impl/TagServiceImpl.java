package com.lab.cms.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.content.dto.TagSaveDTO;
import com.lab.cms.content.entity.CmsTag;
import com.lab.cms.content.mapper.CmsTagMapper;
import com.lab.cms.content.service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 标签服务实现。
 * <p>use_count 的维护策略：不做 +1/-1 增量，而是在绑定变更后按关联表
 * 真实行数重算。增量在并发绑定、事务回滚、批量操作下极易漂移，
 * 而重算的结果永远与实际一致，代价只是几条轻量 UPDATE。</p>
 */
@Service
public class TagServiceImpl implements TagService {

    private static final Logger log = LoggerFactory.getLogger(TagServiceImpl.class);

    private static final int STATUS_ENABLED = 1;

    private final CmsTagMapper tagMapper;

    public TagServiceImpl(CmsTagMapper tagMapper) {
        this.tagMapper = tagMapper;
    }

    @Override
    public List<CmsTag> list(boolean onlyEnabled) {
        LambdaQueryWrapper<CmsTag> wrapper = new LambdaQueryWrapper<CmsTag>()
                .orderByDesc(CmsTag::getUseCount)
                .orderByAsc(CmsTag::getName);
        if (onlyEnabled) {
            wrapper.eq(CmsTag::getStatus, STATUS_ENABLED);
        }
        return tagMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TagSaveDTO dto) {
        String name = dto.getName().trim();
        if (tagMapper.countByName(name, null) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "标签 " + name + " 已存在");
        }

        CmsTag tag = new CmsTag();
        tag.setName(name);
        tag.setColor(trimToNull(dto.getColor()));
        tag.setUseCount(0);
        tag.setStatus(dto.getStatus() == null ? STATUS_ENABLED : dto.getStatus());
        tagMapper.insert(tag);

        log.info("新增标签: id={}, name={}", tag.getId(), name);
        return tag.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(TagSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "标签 ID 不能为空");
        }
        CmsTag existing = tagMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "标签不存在");
        }

        String name = dto.getName().trim();
        if (tagMapper.countByName(name, dto.getId()) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "标签 " + name + " 已存在");
        }

        // 用 LambdaUpdateWrapper 显式列出要更新的列。
        // 若用 updateById(entity)，实体里 useCount 为 null 时会被跳过或覆盖，
        // 两种行为都容易把冗余计数弄坏，显式列字段最安全。
        tagMapper.update(null, new LambdaUpdateWrapper<CmsTag>()
                .eq(CmsTag::getId, dto.getId())
                .set(CmsTag::getName, name)
                .set(CmsTag::getColor, trimToNull(dto.getColor()))
                .set(CmsTag::getStatus,
                        dto.getStatus() == null ? existing.getStatus() : dto.getStatus()));

        log.info("更新标签: id={}, name={}", dto.getId(), name);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        CmsTag tag = tagMapper.selectById(id);
        if (tag == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "标签不存在");
        }
        long used = tagMapper.countArticlesByTag(id);
        if (used > 0) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "该标签仍被 " + used + " 篇文章引用，请先解除关联");
        }
        // cms_article_tag 有 ON DELETE CASCADE，删标签会连带清理空关联
        tagMapper.deleteById(id);
        log.info("删除标签: id={}, name={}", id, tag.getName());
    }

    @Override
    public List<CmsTag> tagsOfArticle(Long articleId) {
        return tagMapper.selectByArticleId(articleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceArticleTags(Long articleId, List<Long> tagIds) {
        Set<Long> distinct = tagIds == null ? new HashSet<>() : new HashSet<>(tagIds);
        distinct.remove(null);

        if (!distinct.isEmpty()) {
            List<CmsTag> found = tagMapper.selectBatchIds(distinct);
            if (found.size() != distinct.size()) {
                Set<Long> missing = new HashSet<>(distinct);
                found.forEach(t -> missing.remove(t.getId()));
                throw new BusinessException(ErrorCode.PARAM_ERROR, "标签不存在：" + missing);
            }
        }

        // 记录旧标签，便于重算时一并刷新（解绑后旧标签计数也要降下来）
        List<CmsTag> before = tagMapper.selectByArticleId(articleId);
        Set<Long> touched = new HashSet<>();
        before.forEach(t -> touched.add(t.getId()));
        touched.addAll(distinct);

        tagMapper.deleteByArticleId(articleId);
        for (Long tagId : distinct) {
            tagMapper.bindArticleTag(articleId, tagId);
        }
        for (Long tagId : touched) {
            tagMapper.recalcUseCount(tagId);
        }

        log.info("重设文章标签: articleId={}, 标签数={}", articleId, distinct.size());
    }

    @Override
    public Map<Long, List<CmsTag>> tagsOfArticles(List<Long> articleIds) {
        Map<Long, List<CmsTag>> result = new LinkedHashMap<>();
        if (articleIds == null || articleIds.isEmpty()) {
            return result;
        }
        for (Map<String, Object> row : tagMapper.selectTagRowsByArticleIds(articleIds)) {
            Long articleId = toLong(row.get("articleId"));
            CmsTag tag = new CmsTag();
            tag.setId(toLong(row.get("tagId")));
            tag.setName(castString(row.get("tagName")));
            tag.setColor(castString(row.get("tagColor")));
            result.computeIfAbsent(articleId, k -> new ArrayList<>()).add(tag);
        }
        return result;
    }

    // ---------- 内部方法 ----------

    private static Long toLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static String castString(Object value) {
        return value == null ? null : value.toString();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
