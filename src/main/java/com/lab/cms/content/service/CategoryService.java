package com.lab.cms.content.service;

import com.lab.cms.content.dto.CategorySaveDTO;
import com.lab.cms.content.dto.CategoryTreeVO;

import java.util.List;

/**
 * 分类服务：多级分类的增删改查与树形组装。
 */
public interface CategoryService {

    /**
     * 查询分类树。
     *
     * @param onlyEnabled true 时只返回启用的分类（前端选分类用）
     * @return 根节点列表，子节点挂在 children 上
     */
    List<CategoryTreeVO> tree(boolean onlyEnabled);

    /**
     * 按 ID 查分类详情（不含子节点）。
     *
     * @throws com.lab.cms.common.BusinessException 不存在时抛 404
     */
    CategoryTreeVO get(Long id);

    /**
     * 新增分类。
     *
     * @return 新分类 ID
     * @throws com.lab.cms.common.BusinessException 编码重复抛 409，父分类不存在抛 400
     */
    Long create(CategorySaveDTO dto);

    /**
     * 更新分类。
     *
     * @throws com.lab.cms.common.BusinessException 编码重复、父分类不存在、或把自己/后代设为父分类
     */
    void update(CategorySaveDTO dto);

    /**
     * 删除分类。
     * <p>存在子分类或分类下有文章时拒绝，避免出现孤立分类或文章指向已删分类。</p>
     *
     * @throws com.lab.cms.common.BusinessException 有子分类或有文章时抛 409
     */
    void delete(Long id);
}
