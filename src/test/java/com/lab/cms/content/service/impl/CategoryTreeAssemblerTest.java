package com.lab.cms.content.service.impl;

import com.lab.cms.content.dto.CategoryTreeVO;
import com.lab.cms.content.entity.CmsCategory;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 分类树组装逻辑的单元测试。
 * <p>直接测纯函数 {@link CategoryTreeAssembler}，不启动容器、不连库、不依赖 Mock 框架。
 * 数据取自 sql/data.sql 的真实两级分类结构。</p>
 */
public class CategoryTreeAssemblerTest {

    @Test
    public void shouldBuildTwoLevelTree() {
        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(sampleRows(), sampleCounts());

        assertEquals("根节点应为 2 个", 2, roots.size());
        assertEquals("新闻中心", roots.get(0).getName());
        assertEquals("技术文档", roots.get(1).getName());

        assertEquals("新闻中心应有 2 个子分类", 2, roots.get(0).getChildren().size());
        assertEquals("公司新闻", roots.get(0).getChildren().get(0).getName());
        assertEquals("行业动态", roots.get(0).getChildren().get(1).getName());

        assertEquals("技术文档应有 2 个子分类", 2, roots.get(1).getChildren().size());
        assertEquals("后端开发", roots.get(1).getChildren().get(0).getName());
        assertEquals("前端开发", roots.get(1).getChildren().get(1).getName());
    }

    @Test
    public void leafNodesShouldHaveEmptyChildrenListNotNull() {
        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(sampleRows(), sampleCounts());
        CategoryTreeVO leaf = roots.get(0).getChildren().get(0);

        // 前端会直接 children.map(...)，null 会炸
        assertNotNull("叶子节点 children 不能为 null", leaf.getChildren());
        assertTrue("叶子节点 children 应为空列表", leaf.getChildren().isEmpty());
    }

    @Test
    public void shouldAttachArticleCounts() {
        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(sampleRows(), sampleCounts());

        assertEquals("公司新闻直属文章数", Long.valueOf(5L),
                roots.get(0).getChildren().get(0).getArticleCount());
        assertEquals("后端开发直属文章数", Long.valueOf(3L),
                roots.get(1).getChildren().get(0).getArticleCount());
        assertEquals("无文章的分类应为 0", Long.valueOf(0L),
                roots.get(0).getChildren().get(1).getArticleCount());
    }

    @Test
    public void orphanParentShouldBeTreatedAsRoot() {
        List<CmsCategory> rows = sampleRows();
        // 父分类不存在（模拟父分类被停用后只能查到子分类）
        rows.add(category(9L, 99L, "孤立分类", "orphan", 9));

        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(rows, sampleCounts());

        assertEquals("孤立节点应提升为根", 3, roots.size());
        assertEquals("孤立分类", roots.get(2).getName());
    }

    @Test
    public void emptyInputShouldReturnEmptyListNotNull() {
        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(new ArrayList<>(), new HashMap<>());

        assertNotNull(roots);
        assertTrue("空输入应返回空列表而非 null", roots.isEmpty());
    }

    @Test
    public void nullArticleCountsShouldNotThrow() {
        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(sampleRows(), null);

        assertEquals(2, roots.size());
        assertEquals("无计数时应为 0", Long.valueOf(0L), roots.get(0).getArticleCount());
    }

    @Test
    public void selfReferencingNodeShouldNotHang() {
        // 防御性：数据被手工改坏，parent_id 指向自己时不能无限递归
        CmsCategory selfLoop = category(7L, 7L, "自环分类", "self-loop", 1);
        List<CmsCategory> rows = new ArrayList<>();
        rows.add(selfLoop);

        List<CategoryTreeVO> roots = CategoryTreeAssembler.assemble(rows, new HashMap<>());

        assertEquals("自环节点应被当作根，而不是挂到自己身上", 1, roots.size());
        assertTrue("自环节点的 children 应为空", roots.get(0).getChildren().isEmpty());
    }

    /* ---------- helpers ---------- */

    private static List<CmsCategory> sampleRows() {
        List<CmsCategory> rows = new ArrayList<>();
        rows.add(category(1L, 0L, "新闻中心", "news", 1));
        rows.add(category(2L, 1L, "公司新闻", "news-company", 1));
        rows.add(category(3L, 1L, "行业动态", "news-industry", 2));
        rows.add(category(4L, 0L, "技术文档", "tech", 2));
        rows.add(category(5L, 4L, "后端开发", "tech-backend", 1));
        rows.add(category(6L, 4L, "前端开发", "tech-frontend", 2));
        return rows;
    }

    private static Map<Long, Long> sampleCounts() {
        Map<Long, Long> counts = new HashMap<>();
        counts.put(2L, 5L);
        counts.put(5L, 3L);
        return counts;
    }

    private static CmsCategory category(Long id, Long parentId, String name, String code, int sort) {
        CmsCategory c = new CmsCategory();
        c.setId(id);
        c.setParentId(parentId);
        c.setName(name);
        c.setCode(code);
        c.setSort(sort);
        c.setStatus(1);
        return c;
    }
}
