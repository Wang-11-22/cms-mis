package com.lab.cms.content;

import com.alibaba.druid.pool.DruidDataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.sql.DataSource;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 内容域 Mapper 装配冒烟测试。
 * <p>验证 CmsCategoryMapper / CmsArticleMapper 被 @MapperScan 正确注册，
 * 且两个 XML 映射文件能被解析（SQL 写错、resultMap 引用错误会在此暴露）。</p>
 * <p>不连库：用空 URL 的 Druid 数据源，只构建 SqlSessionFactory。</p>
 */
public class ContentMapperWiringTest {

    @Test
    public void contentMappersShouldBeRegistered() throws Exception {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        try {
            DataSource dataSource = new DruidDataSource();
            context.registerBean(DataSource.class, () -> dataSource);

            // feat/base 已合入：sqlSessionFactory 需要显式传入 MetaObjectHandler，
            // 与主配置签名保持一致
            SqlSessionFactory factory = new com.lab.cms.config.SpringConfig()
                    .sqlSessionFactory(dataSource, new com.lab.cms.common.MyMetaObjectHandler());
            assertNotNull("SqlSessionFactory 构建失败", factory);

            org.mybatis.spring.mapper.MapperScannerConfigurer scanner =
                    new org.mybatis.spring.mapper.MapperScannerConfigurer();
            scanner.setBasePackage("com.lab.cms.content.mapper");
            scanner.setSqlSessionFactoryBeanName("sqlSessionFactory");
            context.registerBean(org.mybatis.spring.mapper.MapperScannerConfigurer.class, () -> scanner);
            context.registerBean("sqlSessionFactory", SqlSessionFactory.class, () -> factory);
            context.refresh();

            assertNotNull("CmsCategoryMapper 未注册",
                    context.getBean("cmsCategoryMapper"));
            assertNotNull("CmsArticleMapper 未注册",
                    context.getBean("cmsArticleMapper"));

            // 两个 XML 都被解析才算通过：检查 MappedStatement 存在
            assertTrue("CmsCategoryMapper.xml 未解析到 selectAllOrdered",
                    factory.getConfiguration().hasStatement(
                            "com.lab.cms.content.mapper.CmsCategoryMapper.selectAllOrdered"));
            assertTrue("CmsCategoryMapper.xml 未解析到 selectSelfAndDescendantIds",
                    factory.getConfiguration().hasStatement(
                            "com.lab.cms.content.mapper.CmsCategoryMapper.selectSelfAndDescendantIds"));
            assertTrue("CmsArticleMapper.xml 未解析到 selectPageWithRefs",
                    factory.getConfiguration().hasStatement(
                            "com.lab.cms.content.mapper.CmsArticleMapper.selectPageWithRefs"));
            assertTrue("CmsArticleMapper.xml 未解析到 countByCategoryIds",
                    factory.getConfiguration().hasStatement(
                            "com.lab.cms.content.mapper.CmsArticleMapper.countByCategoryIds"));
        } finally {
            context.close();
        }
    }
}
