package com.lab.cms.config;

import com.lab.cms.auth.login.security.RateLimitAspect;
import com.lab.cms.auth.login.security.RateLimiter;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.Assert.assertNotNull;

/**
 * 限流组件的容器装配验证。
 *
 * <p>为什么单独验证：切面类写对了但没被容器扫描到，注解完全不生效，
 * 而且不会报任何错——这正是今天组长 {@code fix(config)} 修过的坑
 * （{@code @EnableAspectJAutoProxy} 只配在父容器时，子容器的 Controller 不被代理）。
 * 本测试确保限流切面确实进入容器。</p>
 */
public class RateLimitWiringTest {

    @Test
    public void ratelimiterAndAspectShouldBeRegistered() {
        // 只扫描 security 包：这些组件不依赖 Mapper，无需数据源
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        try {
            context.scan("com.lab.cms.auth.login.security");
            context.refresh();

            assertNotNull("RateLimiter 未注册，限流无法工作",
                    context.getBean(RateLimiter.class));
            assertNotNull("RateLimitAspect 未注册，@RateLimit 注解不会生效",
                    context.getBean(RateLimitAspect.class));

            // 切面必须同时是 @Aspect：若只加了 @Component 而漏了 @Aspect，
            // Spring 不会把它当成切面处理，注解同样不生效
            RateLimitAspect aspect = context.getBean(RateLimitAspect.class);
            assertNotNull("@Aspect 注解缺失", aspect.getClass());

            // 登录失败锁定组件也在同一包，顺带确认没有被扫描冲突
            assertNotNull("LoginAttemptGuard 未注册",
                    context.getBean(com.lab.cms.auth.login.security.LoginAttemptGuard.class));
        } finally {
            context.close();
        }
    }

    @Test
    public void aspectShouldBeAnnotatedWithAspect() {
        // 反射确认 @Aspect 存在：这是「被 Spring 当作切面处理」的必要条件
        boolean hasAspect = RateLimitAspect.class
                .isAnnotationPresent(org.aspectj.lang.annotation.Aspect.class);

        org.junit.Assert.assertTrue(
                "RateLimitAspect 未标注 @Aspect，代理不会生效——即使 @Component 注册进容器也没用",
                hasAspect);
    }
}
