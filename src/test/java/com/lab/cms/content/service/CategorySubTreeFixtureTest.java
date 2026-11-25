package com.lab.cms.content.service;

import com.lab.cms.content.entity.CmsCategory;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 分类子树展开的单元测试。
 * <p>验证按父分类筛选时能收集到全部后代，这是「点新闻中心也要看到
 * 公司新闻、行业动态下的文章」这一需求的底层保障。</p>
 */
public class CategorySubTreeFixtureTest {

    /** 真实的两级分类：新闻中心(1) → 公司新闻(2)、行业动态(3)；技术文档(4) → 后端(5)、前端(6) */
    private List<CmsCategory> categories;

    @Before
    public void setUp() {
        categories = new ArrayList<>();
        categories.add(CategorySubTreeFixture.category(1L, 0L, "新闻中心", "news"));
        categories.add(CategorySubTreeFixture.category(2L, 1L, "公司新闻", "news-company"));
        categories.add(CategorySubTreeFixture.category(3L, 1L, "行业动态", "news-industry"));
        categories.add(CategorySubTreeFixture.category(4L, 0L, "技术文档", "tech"));
        categories.add(CategorySubTreeFixture.category(5L, 4L, "后端开发", "tech-backend"));
        categories.add(CategorySubTreeFixture.category(6L, 4L, "前端开发", "tech-frontend"));
    }

    @Test
    public void parentShouldIncludeItsChildren() {
        List<Long> ids = CategorySubTreeFixture.collect(categories, 1L);

        assertEquals("新闻中心应展开为 3 个 ID", 3, ids.size());
        assertTrue(ids.contains(1L));
        assertTrue("应包含子分类 公司新闻", ids.contains(2L));
        assertTrue("应包含子分类 行业动态", ids.contains(3L));
    }

    @Test
    public void leafShouldReturnOnlyItself() {
        List<Long> ids = CategorySubTreeFixture.collect(categories, 2L);

        assertEquals("叶子分类只应返回自身", Collections.singletonList(2L), ids);
    }

    @Test
    public void parentShouldNotIncludeSiblingSubTree() {
        List<Long> ids = CategorySubTreeFixture.collect(categories, 1L);

        assertFalse("新闻中心不应包含技术文档的子树", ids.contains(4L));
        assertFalse(ids.contains(5L));
        assertFalse(ids.contains(6L));
    }

    @Test
    public void deepHierarchyShouldExpandAllLevels() {
        // 追加第四层：后端开发(5) → 数据库(7)
        categories.add(CategorySubTreeFixture.category(7L, 5L, "数据库", "tech-db"));

        List<Long> ids = CategorySubTreeFixture.collect(categories, 4L);

        assertEquals("技术文档应展开为 4 个 ID（含第四层）", 4, ids.size());
        assertTrue("应包含第四层 数据库", ids.contains(7L));
    }

    @Test
    public void unknownRootShouldReturnOnlyItself() {
        // 根分类不在表中：仍返回自身，交给后续 SQL 的 IN 条件自然过滤为空
        List<Long> ids = CategorySubTreeFixture.collect(categories, 999L);

        assertEquals(Collections.singletonList(999L), ids);
    }

    @Test
    public void nullRootShouldReturnEmpty() {
        assertTrue(CategorySubTreeFixture.collect(categories, null).isEmpty());
    }

    @Test
    public void emptyTableShouldReturnOnlyRoot() {
        List<Long> ids = CategorySubTreeFixture.collect(new ArrayList<>(), 1L);

        assertEquals(Collections.singletonList(1L), ids);
    }

    @Test
    public void selfLoopShouldNotHang() {
        // 防御性：数据被改坏，parent_id 指向自己
        CmsCategory selfLoop = CategorySubTreeFixture.category(8L, 8L, "自环", "self");
        categories.add(selfLoop);

        List<Long> ids = CategorySubTreeFixture.collect(categories, 8L);

        // 不应无限循环；自身只出现一次
        assertEquals(Collections.singletonList(8L), ids);
    }

    @Test
    public void resultShouldNotContainDuplicates() {
        List<Long> ids = CategorySubTreeFixture.collect(categories, 1L);

        assertEquals("结果不应有重复 ID", ids.size(), ids.stream().distinct().count());
    }

    @Test
    public void allIdsAreFromTable() {
        List<Long> ids = CategorySubTreeFixture.collect(categories, 4L);

        List<Long> known = Arrays.asList(1L, 2L, 3L, 4L, 5L, 6L);
        for (Long id : ids) {
            assertTrue("展开结果不应包含表中不存在的 ID: " + id, known.contains(id));
        }
    }
}
