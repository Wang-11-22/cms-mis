package com.lab.cms.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.lab.cms.common.MyMetaObjectHandler;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.bind.annotation.ControllerAdvice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * 根容器：数据源、事务、MyBatis-Plus 工厂、Service 与切面。
 * <p>Web 层（Controller / ControllerAdvice）由 {@link SpringMvcConfig} 所在的子容器负责，
 * 避免父子容器重复创建 Bean。</p>
 */
@Configuration
@PropertySource(value = "classpath:jdbc.properties", ignoreResourceNotFound = true)
// 根容器只扫 Service/Mapper/切面；排除 Controller 与 ControllerAdvice，
// 否则同一个 Controller 会被父子容器各创建一次，事务与 AOP 都会出问题
@ComponentScan(
        basePackages = "com.lab.cms",
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = ControllerAdvice.class),
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Aspect.class)
        })
// Mapper 只注册在根容器：子容器不需要、也不应该再扫一遍
@MapperScan({
        "com.lab.cms.auth.mapper",
        "com.lab.cms.content.mapper",
        "com.lab.cms.log.mapper",
        "com.lab.cms.attachment.mapper"
})
@EnableTransactionManagement
// AOP 代理移到 SpringMvcConfig：切面需要代理 @Controller，而 BeanPostProcessor 只在定义它的容器内生效
public class SpringConfig {

    private static final Logger log = LoggerFactory.getLogger(SpringConfig.class);

    /** 保证 @Value("${jdbc.xxx}") 能与 jdbc.properties 一起工作 */
    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }

    /**
     * Druid 数据源。
     * <p>直接读取 classpath:jdbc.properties，不依赖 {@code @Value} 占位符解析：
     * 占位符一旦解析为空，连接池会以空密码反复建连失败且无法自愈，排查成本很高。</p>
     */
    @Bean(destroyMethod = "close")
    public DataSource dataSource() throws IOException {
        Properties props = loadJdbcProperties();
        String driver = props.getProperty("jdbc.driver", "com.mysql.cj.jdbc.Driver");
        String url = props.getProperty("jdbc.url", "");
        String username = props.getProperty("jdbc.username", "");
        String password = props.getProperty("jdbc.password", "");

        if (url.isEmpty()) {
            throw new IllegalStateException("jdbc.properties 中缺少 jdbc.url，请检查 src/main/resources/jdbc.properties");
        }
        log.info("数据源配置: url={}, username={}, passwordLength={}", url, username, password.length());

        DruidDataSource ds = new DruidDataSource();
        ds.setDriverClassName(driver);
        ds.setUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        // 启动阶段不强制建连：MySQL 尚未就绪时也能完成容器启动。
        // 否则 init 失败会让连接池进入 failContinuous 状态（creating=0），只能重启恢复。
        ds.setInitialSize(0);
        ds.setMinIdle(0);
        ds.setMaxActive(10);
        ds.setMaxWait(5000);
        // 借出前校验 + 失败重试：MySQL 重启后连接池可自动恢复
        ds.setValidationQuery("SELECT 1");
        ds.setTestWhileIdle(true);
        ds.setTestOnBorrow(true);
        ds.setKeepAlive(true);
        ds.setBreakAfterAcquireFailure(false);
        ds.setConnectionErrorRetryAttempts(3);
        ds.setTimeBetweenConnectErrorMillis(1000);
        return ds;
    }

    /** 读取 classpath 下的 jdbc.properties（UTF-8） */
    private Properties loadJdbcProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("jdbc.properties").getInputStream()) {
            props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return props;
    }

    /** MyBatis-Plus 会话工厂：XML 映射 + 分页插件 + 乐观锁插件 */
    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource,
                                          MyMetaObjectHandler metaObjectHandler) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setTypeAliasesPackage("com.lab.cms.**.entity");
        factory.setMapperLocations(
                new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/**/*.xml"));

        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 顺序遵循 MyBatis-Plus 建议：分页插件先于乐观锁，避免 SQL 改写互相干扰
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        factory.setPlugins(interceptor);

        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setBanner(false);
        // 纯 SSM 整合下 MP 不会自动装配 MetaObjectHandler，必须显式注册，否则 create_time/update_time 填充不生效
        globalConfig.setMetaObjectHandler(metaObjectHandler);
        factory.setGlobalConfig(globalConfig);

        return factory.getObject();
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}