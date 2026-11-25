package com.lab.cms.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.content.dto.CategorySaveDTO;
import com.lab.cms.content.dto.CategoryTreeVO;
import com.lab.cms.content.entity.CmsCategory;
import com.lab.cms.content.mapper.CmsArticleMapper;
import com.lab.cms.content.mapper.CmsCategoryMapper;
import com.lab.cms.content.service.CategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 分类服务实现。
 * <p>树形组装策略：一次查出全部分类（分类量小，通常几十条），
 * 在内存按 parentId 建索引后单遍组装，避免逐层递归查询。</p>
 * <p>父子关系的三处校验：</p>
 * <ol>
 *   <li>父分类必须存在；</li>
 *   <li>不能把自己设为父分类（自环）；</li>
 *   <li>不能把自己挂到自己的后代下面（间接环）。</li>
 * </ol>
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryServiceImpl.class);

    private static final long ROOT_PARENT_ID = 0L;
    private static final int STATUS_ENABLED = 1;

    private final CmsCategoryMapper categoryMapper;
    private final CmsArticleMapper articleMapper;

    public CategoryServiceImpl(CmsCategoryMapper categoryMapper, CmsArticleMapper articleMapper) {
        this.categoryMapper = categoryMapper;
        this.articleMapper = articleMapper;
    }

    @Override
    public List<CategoryTreeVO> tree(boolean onlyEnabled) {
        List<CmsCategory> all = categoryMapper.selectAllOrdered(onlyEnabled);
        // 直属文章数一次批量取回，避免逐个分类 COUNT
        Map<Long, Long> articleCounts = countArticles(all);
        // 树组装抽在 CategoryTreeAssembler，便于脱离数据库单测
        return CategoryTreeAssembler.assemble(all, articleCounts);
    }

    @Override
    public CategoryTreeVO get(Long id) {
        CmsCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }
        CategoryTreeVO vo = toVO(category);
        vo.setArticleCount(articleMapper.countByCategory(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CategorySaveDTO dto) {
        String code = dto.getCode().trim();
        ensureCodeUnique(code, null);

        long parentId = dto.getParentId() == null ? ROOT_PARENT_ID : dto.getParentId();
        ensureParentExists(parentId);

        CmsCategory category = new CmsCategory();
        category.setParentId(parentId);
        category.setName(dto.getName().trim());
        category.setCode(code);
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        category.setStatus(dto.getStatus() == null ? STATUS_ENABLED : dto.getStatus());
        categoryMapper.insert(category);

        log.info("新增分类: id={}, code={}, parentId={}", category.getId(), code, parentId);
        return category.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CategorySaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "分类 ID 不能为空");
        }
        CmsCategory existing = categoryMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }

        String code = dto.getCode().trim();
        ensureCodeUnique(code, dto.getId());

        long parentId = dto.getParentId() == null ? ROOT_PARENT_ID : dto.getParentId();
        ensureParentExists(parentId);
        ensureNoCycle(dto.getId(), parentId);

        CmsCategory category = new CmsCategory();
        category.setId(dto.getId());
        category.setParentId(parentId);
        category.setName(dto.getName().trim());
        category.setCode(code);
        category.setSort(dto.getSort() == null ? existing.getSort() : dto.getSort());
        category.setStatus(dto.getStatus() == null ? existing.getStatus() : dto.getStatus());
        categoryMapper.updateById(category);

        log.info("更新分类: id={}, parentId={}", dto.getId(), parentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        CmsCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }

        long children = categoryMapper.countChildren(id);
        if (children > 0) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "该分类下还有 " + children + " 个子分类，请先删除或移动子分类");
        }

        // 整棵子树统计（当前无子分类，这里仍按子树算，防止并发下新增了子分类）
        List<Long> subTree = categoryMapper.selectSelfAndDescendantIds(id);
        Map<Long, Long> counts = articleMapper.countByCategoryIds(subTree)
                .stream()
                .collect(Collectors.toMap(
                        row -> toLong(row.get("categoryId")),
                        row -> toLong(row.get("articleCount"))));

        long totalArticles = counts.values().stream().mapToLong(Long::longValue).sum();
        if (totalArticles > 0) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "该分类及其子分类下还有 " + totalArticles + " 篇文章，请先转移文章");
        }

        categoryMapper.deleteById(id);
        log.info("删除分类: id={}, code={}", id, category.getCode());
    }

    // ---------- 内部方法 ----------

    private void ensureCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<CmsCategory> wrapper = new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getCode, code);
        if (excludeId != null) {
            wrapper.ne(CmsCategory::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "分类编码 " + code + " 已存在");
        }
    }

    private void ensureParentExists(long parentId) {
        if (parentId == ROOT_PARENT_ID) {
            return;
        }
        if (categoryMapper.selectById(parentId) == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "父分类不存在: " + parentId);
        }
    }

    /**
     * 防止形成环：不能把自己设为父，也不能挂到自己的后代下面。
     */
    private void ensureNoCycle(Long selfId, long parentId) {
        if (parentId == ROOT_PARENT_ID) {
            return;
        }
        if (parentId == selfId) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "不能把分类的父级设为它自己");
        }
        Set<Long> descendants = new HashSet<>(categoryMapper.selectSelfAndDescendantIds(selfId));
        if (descendants.contains(parentId)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR,
                    "不能把分类挂到它自己的子分类下，会形成循环");
        }
    }

    private Map<Long, Long> countArticles(List<CmsCategory> categories) {
        if (categories.isEmpty()) {
            return new HashMap<>();
        }
        List<Long> ids = categories.stream().map(CmsCategory::getId).collect(Collectors.toList());
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : articleMapper.countByCategoryIds(ids)) {
            result.put(toLong(row.get("categoryId")), toLong(row.get("articleCount")));
        }
        return result;
    }

    private static CategoryTreeVO toVO(CmsCategory category) {
        CategoryTreeVO vo = new CategoryTreeVO();
        vo.setId(category.getId());
        vo.setParentId(category.getParentId());
        vo.setName(category.getName());
        vo.setCode(category.getCode());
        vo.setSort(category.getSort());
        vo.setStatus(category.getStatus());
        vo.setCreateTime(category.getCreateTime());
        return vo;
    }

    private static long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}
