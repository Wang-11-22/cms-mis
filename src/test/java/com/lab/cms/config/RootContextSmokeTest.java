package com.lab.cms.config;

import com.alibaba.druid.pool.DruidDataSource;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.sql.DataSource;

import static org.junit.Assert.assertNotNull;

/**
 * 根容器装配冒烟测试：验证父容器能完整装配（扫描、Mapper、Service、切面）。
 * <p>数据源使用 Druid 但配置为空 URL：Druid 不设 initMethod，也不校验连接，
 * 因此装配阶段不会真正连库；本测试只验证 Bean 图是否正确。</p>
 * <p>注意：不能直接 refresh {@link SpringConfig}——它的组件扫描会扫到
 * {@link SpringMvcConfig}（{@code @EnableWebMvc}），后者需要真实 ServletContext。
 * 所以这里只按包扫描认证模块本身，不注册任何 @Configuration。</p>
 */
public class RootContextSmokeTest {

    @Test
    public void rootContextShouldWire() throws Exception {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        try {
            DataSource dataSource = new DruidDataSource();
            context.registerBean(DataSource.class, () -> dataSource);
            // MyBatis 工厂与 Mapper 扫描：等价于 SpringConfig 中的配置。
            // feat/base 已合入：sqlSessionFactory 现在需要显式传入 MetaObjectHandler
            // （纯 SSM 整合下 MyBatis-Plus 不会自动装配它，公共字段填充依赖它）。
            org.apache.ibatis.session.SqlSessionFactory factory =
                    new SpringConfig().sqlSessionFactory(dataSource,
                            new com.lab.cms.common.MyMetaObjectHandler());
            context.registerBean("sqlSessionFactory", org.apache.ibatis.session.SqlSessionFactory.class,
                    () -> factory);
            org.mybatis.spring.mapper.MapperScannerConfigurer scanner =
                    new org.mybatis.spring.mapper.MapperScannerConfigurer();
            scanner.setBasePackage("com.lab.cms.auth.mapper");
            scanner.setSqlSessionFactoryBeanName("sqlSessionFactory");
            context.registerBean(org.mybatis.spring.mapper.MapperScannerConfigurer.class, () -> scanner);
            context.scan("com.lab.cms.auth", "com.lab.cms.common");
            context.refresh();

            assertNotNull("AuthService 未装配", context.getBean("authServiceImpl"));
            assertNotNull("权限切面未装配", context.getBean("permissionAspect"));
        } finally {
            context.close();
        }
    }
}
