package com.lab.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.content.entity.CmsCategory;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 分类数据访问。通用 CRUD 由 BaseMapper 提供，树形相关查询写在 CmsCategoryMapper.xml。
 */
public interface CmsCategoryMapper extends BaseMapper<CmsCategory> {

    /**
     * 查询全部分类，按父子关系与排序值排列，供一次性构建分类树。
     * <p>一次查全表而非逐层递归查询：分类量级小（通常几十条），
     * 全量取出后在内存组树比递归查询快得多，也避免了 N+1。</p>
     *
     * @param onlyEnabled true 时只返回启用的分类
     * @return 扁平分类列表，已按 parent_id、sort 排序
     */
    List<CmsCategory> selectAllOrdered(@Param("onlyEnabled") boolean onlyEnabled);

    /**
     * 查询某分类的全部后代 ID（含自身），用于删除前的引用检查与批量操作。
     * <p>利用 parent_id 自关联递归；本项目层级浅（一般 2-3 级），
     * 用固定层数的 UNION 展开，避免开启递归 CTE 带来的 MySQL 版本依赖。</p>
     *
     * @param rootId 根分类 ID
     * @return 自身及全部后代 ID
     */
    List<Long> selectSelfAndDescendantIds(@Param("rootId") Long rootId);

    /**
     * 统计某分类的直接子分类数量，用于删除前校验。
     */
    @Select("SELECT COUNT(*) FROM cms_category WHERE parent_id = #{categoryId}")
    long countChildren(@Param("categoryId") Long categoryId);
}
