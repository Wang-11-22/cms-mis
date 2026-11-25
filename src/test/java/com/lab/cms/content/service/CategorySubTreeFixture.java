package com.lab.cms.content.service;

import com.lab.cms.content.entity.CmsCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类子树展开的测试替身：给定完整分类表，按 parent_id 逐层收集后代。
 * <p>放在测试包内供多个测试类复用，避免每处重复实现展开逻辑。</p>
 * <p>与生产实现 {@code selectSelfAndDescendantIds} 的差别：生产用固定三层 UNION
 * （受 MySQL 版本与递归 CTE 兼容性限制），这里用循环展开不设层数上限，
 * 便于构造深层测试数据验证 Service 的调用行为。</p>
 */
final class CategorySubTreeFixture {

    private CategorySubTreeFixture() {
    }

    /**
     * 自顶向下逐层收集自身与全部后代 ID。
     *
     * @param all     完整的分类列表
     * @param rootId  根分类 ID
     * @return 自身 + 全部后代，顺序为广度优先
     */
    static List<Long> collect(List<CmsCategory> all, Long rootId) {
        List<Long> result = new ArrayList<>();
        if (rootId == null) {
            return result;
        }
        result.add(rootId);

        List<Long> frontier = new ArrayList<>();
        frontier.add(rootId);
        while (!frontier.isEmpty()) {
            List<Long> next = new ArrayList<>();
            for (CmsCategory c : all) {
                if (frontier.contains(c.getParentId()) && !result.contains(c.getId())) {
                    result.add(c.getId());
                    next.add(c.getId());
                }
            }
            frontier = next;
        }
        return result;
    }

    /**
     * 构造一个分类，status 默认启用。
     */
    static CmsCategory category(Long id, Long parentId, String name, String code) {
        CmsCategory c = new CmsCategory();
        c.setId(id);
        c.setParentId(parentId);
        c.setName(name);
        c.setCode(code);
        c.setSort(0);
        c.setStatus(1);
        return c;
    }
}
