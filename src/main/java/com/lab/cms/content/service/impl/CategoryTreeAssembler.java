package com.lab.cms.content.service.impl;

import com.lab.cms.content.dto.CategoryTreeVO;
import com.lab.cms.content.entity.CmsCategory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类树组装：把扁平分类列表拼成树。
 * <p>抽成独立类是为了可单测——树组装容易出环、丢节点、null children 等逻辑错误，
 * 而这些错误不依赖数据库就能验证，没必要为测它启动容器或引入 Mock 框架
 * （pom.xml 需由组长维护，不宜为测试新增依赖）。</p>
 */
final class CategoryTreeAssembler {

    private CategoryTreeAssembler() {
    }

    /**
     * 组装分类树。
     *
     * @param rows            扁平分类列表，须已按 parentId、sort 排序
     * @param articleCounts   categoryId → 直属文章数
     * @return 根节点列表；父节点不在列表中时该节点被提升为根
     */
    static List<CategoryTreeVO> assemble(List<CmsCategory> rows, Map<Long, Long> articleCounts) {
        List<CategoryTreeVO> roots = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return roots;
        }

        // 第一遍：转 VO 并建索引
        Map<Long, CategoryTreeVO> voById = new HashMap<>(rows.size());
        for (CmsCategory c : rows) {
            CategoryTreeVO vo = toVO(c);
            vo.setArticleCount(articleCounts == null ? 0L : articleCounts.getOrDefault(c.getId(), 0L));
            voById.put(c.getId(), vo);
        }

        // 第二遍：挂到父节点；父不在列表中则提升为根
        for (CmsCategory c : rows) {
            CategoryTreeVO vo = voById.get(c.getId());
            CategoryTreeVO parent = voById.get(c.getParentId());
            if (parent != null && parent != vo) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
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
}
