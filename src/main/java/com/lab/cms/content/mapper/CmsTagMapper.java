package com.lab.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.content.entity.CmsTag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 标签数据访问。
 * <p>cms_article_tag 是无实体关联表，绑定操作在此直接用 SQL 维护，
 * 不为单表关联新增实体类。</p>
 */
public interface CmsTagMapper extends BaseMapper<CmsTag> {

    /**
     * 查询某文章已绑定的标签。
     *
     * @param articleId 文章 ID
     * @return 标签列表，按标签名排序
     */
    List<CmsTag> selectByArticleId(@Param("articleId") Long articleId);

    /**
     * 批量查询多篇文章的标签，返回扁平结果（含 articleId），供列表页一次性填充。
     * <p>为什么不按文章逐条查：列表页 10 篇就会变成 10 次查询，
     * 这正是任俊涛负责的 N+1 优化要解决的问题，此处先按正确姿势实现。</p>
     *
     * @param articleIds 文章 ID 列表
     * @return 行内含 articleId 与标签字段
     */
    List<java.util.Map<String, Object>> selectTagRowsByArticleIds(@Param("articleIds") List<Long> articleIds);

    /**
     * 绑定文章与标签。重复绑定由唯一键 uk_article_tag 拦截。
     *
     * @return 影响行数；0 表示已存在该绑定
     */
    @Insert("INSERT IGNORE INTO cms_article_tag (article_id, tag_id) VALUES (#{articleId}, #{tagId})")
    int bindArticleTag(@Param("articleId") Long articleId, @Param("tagId") Long tagId);

    /**
     * 解除文章与标签的绑定。
     *
     * @return 影响行数；0 表示原本未绑定
     */
    @Delete("DELETE FROM cms_article_tag WHERE article_id = #{articleId} AND tag_id = #{tagId}")
    int unbindArticleTag(@Param("articleId") Long articleId, @Param("tagId") Long tagId);

    /**
     * 清空某文章的全部标签绑定，编辑文章时用于整体重设。
     */
    @Delete("DELETE FROM cms_article_tag WHERE article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Long articleId);

    /**
     * 按关联表实际行数重算标签的 use_count。
     * <p>不用 +1/-1 增量更新：增量在并发与异常回滚下极易漂移，
     * 而按真实行数重算的结果永远正确，量级也完全够用。</p>
     */
    @Update("UPDATE cms_tag t SET t.use_count = ("
            + "  SELECT COUNT(*) FROM cms_article_tag at WHERE at.tag_id = t.id"
            + ") WHERE t.id = #{tagId}")
    int recalcUseCount(@Param("tagId") Long tagId);

    /**
     * 统计标签名是否已存在，excludeId 用于编辑时排除自身。
     */
    @Select("<script>SELECT COUNT(*) FROM cms_tag WHERE name = #{name}"
            + "<if test='excludeId != null'> AND id != #{excludeId}</if></script>")
    long countByName(@Param("name") String name, @Param("excludeId") Long excludeId);

    /**
     * 统计引用某标签的文章数（仅未删除的文章），删除标签前用于提示。
     */
    @Select("SELECT COUNT(*) FROM cms_article_tag at"
            + " INNER JOIN cms_article a ON a.id = at.article_id AND a.deleted = 0"
            + " WHERE at.tag_id = #{tagId}")
    long countArticlesByTag(@Param("tagId") Long tagId);
}
