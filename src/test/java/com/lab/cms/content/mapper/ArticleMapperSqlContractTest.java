package com.lab.cms.content.mapper;

import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 分页检索 SQL 的静态校验测试。
 * <p>不连数据库，直接读取 Mapper XML 原文做校验。原因是 XML 写错
 * 编译期发现不了，只有运行到才报错，而本项目的集成测试需要真实数据库
 * （口令在本地 jdbc.properties，不入库），因此用静态断言先兜住最容易出错的几处。</p>
 *
 * <p>校验重点：</p>
 * <ul>
 *   <li>逻辑删除必须显式过滤——{@code @TableLogic} 不作用于手写 SQL；</li>
 *   <li>标签过滤用 EXISTS 而非 JOIN——否则多标签文章出现多行，分页 total 被放大；</li>
 *   <li>分类过滤用 IN——支撑父分类展开成多个 ID；</li>
 *   <li>排序必须稳定——同 create_time 时用 id 兜底。</li>
 * </ul>
 */
public class ArticleMapperSqlContractTest {

    private String xml;

    @Before
    public void setUp() throws IOException {
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("mapper/CmsArticleMapper.xml")) {
            assertNotNull("CmsArticleMapper.xml 未在 classpath 中", in);
            xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void pageStatementShouldBeDeclared() {
        assertTrue("XML 中未声明 selectPageWithRefs",
                xml.contains("<select id=\"selectPageWithRefs\""));
    }

    @Test
    public void mapperSignatureShouldAcceptCategoryIdsAndTagId() throws Exception {
        Method page = CmsArticleMapper.class.getMethod("selectPageWithRefs",
                com.baomidou.mybatisplus.core.metadata.IPage.class,
                Integer.class, List.class, Long.class, String.class, Long.class);

        Class<?>[] types = page.getParameterTypes();
        assertEquals("参数个数应与 XML 中的引用一致", 6, types.length);
        assertEquals(Integer.class, types[1]);
        assertEquals("categoryIds 必须为 List：父分类要展开成多个 ID", List.class, types[2]);
        assertEquals(Long.class, types[3]);
        assertEquals(String.class, types[4]);
        assertEquals("tagId 用于按标签筛选", Long.class, types[5]);
    }

    @Test
    public void pageSqlShouldFilterLogicalDeleteExplicitly() {
        assertTrue("手写 SQL 必须显式过滤 deleted = 0，@TableLogic 不会自动套用",
                xml.contains("a.deleted = 0"));
    }

    @Test
    public void tagFilterShouldUseExistsSubquery() {
        String upper = xml.toUpperCase();
        assertTrue("标签过滤应使用 EXISTS 子查询", upper.contains("EXISTS ("));
        assertTrue("EXISTS 中应引用 cms_article_tag", xml.contains("cms_article_tag"));

        // 关键：cms_article_tag 只能出现在子查询里，不能出现在主查询的 FROM/JOIN 中
        int fromIdx = xml.indexOf("FROM cms_article a");
        int tagIdx = xml.indexOf("cms_article_tag");
        assertTrue("cms_article_tag 应位于主查询 FROM 之后（即在内层子查询中）", tagIdx > fromIdx);
        assertTrue("主查询不应 join cms_article_tag（会导致多行、放大 total）",
                !xml.contains("JOIN cms_article_tag"));
    }

    @Test
    public void categoryFilterShouldUseInClause() {
        String upper = xml.toUpperCase();
        assertTrue("分类筛选应为 IN 子句，以支持父分类展开后的多个 ID",
                upper.contains("CATEGORY_ID IN"));
        assertTrue("IN 应配合 foreach 生成占位符", xml.contains("<foreach collection=\"categoryIds\""));
    }

    @Test
    public void pageSqlShouldHaveStableOrdering() {
        assertTrue("分页必须带排序，否则翻页会出现重复或遗漏",
                xml.contains("ORDER BY a.create_time DESC"));
        assertTrue("同秒数据需用 id 兜底排序保证稳定", xml.contains("a.id DESC"));
    }

    @Test
    public void existsClauseShouldBindArticleId() {
        // 子查询必须与主表的文章行关联，否则退化成「存在任意该标签的绑定」而不是「这篇文章有这个标签」
        assertTrue("EXISTS 子查询应关联 at.article_id = a.id",
                xml.contains("at.article_id = a.id"));
    }
}
