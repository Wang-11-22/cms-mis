package com.lab.cms.auth.login.security;

import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.common.BusinessException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

/**
 * 限流计数键的隔离性测试。
 *
 * <p>覆盖一个已修复的缺陷：{@code USER} 维度原先按 {@code "user:{id}"} 计数而不带接口名，
 * 导致同一用户在不同接口间共享配额——发完 10 篇文章后连评论都发不出去，
 * 两个无关功能互相牵连。修正后所有维度都带接口名。</p>
 */
public class RateLimitKeyIsolationTest {

    private RateLimiter limiter;
    private RateLimitAspect aspect;
    private Target target;

    @Before
    public void setUp() {
        limiter = new RateLimiter();
        aspect = new RateLimitAspect(limiter);
        target = new Target();
    }

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    /** 多个独立接口，用于验证配额隔离 */
    private static class Target {
        @RateLimit(count = 3, seconds = 60, key = RateLimit.Key.USER)
        public String apiA() {
            return "A";
        }

        @RateLimit(count = 3, seconds = 60, key = RateLimit.Key.USER)
        public String apiB() {
            return "B";
        }

        @RateLimit(count = 2, seconds = 60, key = RateLimit.Key.USER_AND_API)
        public String apiC() {
            return "C";
        }

        @RateLimit(count = 2, seconds = 60, key = RateLimit.Key.USER_AND_API)
        public String apiD() {
            return "D";
        }
    }

    // ---------- 修复后的正确行为：USER 维度按接口隔离 ----------

    @Test
    public void userDimensionShouldIsolateQuotaAcrossApis() throws Throwable {
        loginWith(2L, "10.0.0.1");

        // apiA 用光额度
        run("apiA");
        run("apiA");
        run("apiA");
        try {
            run("apiA");
            fail("apiA 达到上限后应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }

        // 修复前这里会被拒绝；修复后 apiB 有独立配额
        assertEquals("USER 维度下不同接口配额应独立，否则发完文章就发不了评论",
                "B", run("apiB"));
    }

    @Test
    public void anonymousUserDimensionShouldIsolateAcrossApis() throws Throwable {
        loginAnonymous("10.0.0.5");

        run("apiA");
        run("apiA");
        run("apiA");
        try {
            run("apiA");
            fail("apiA 应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }

        // 匿名时退化为 IP + 接口，同样应隔离
        assertEquals("匿名时 USER 维度也要按接口隔离", "B", run("apiB"));
    }

    @Test
    public void userAndApiDimensionShouldIsolateQuota() throws Throwable {
        loginWith(2L, "10.0.0.1");

        run("apiC");
        run("apiC");
        try {
            run("apiC");
            fail("apiC 应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }

        assertEquals("USER_AND_API 维度下不同接口配额应独立", "D", run("apiD"));
    }

    @Test
    public void userAndApiShouldIsolateWhenAnonymous() throws Throwable {
        loginAnonymous("10.0.0.7");

        run("apiC");
        run("apiC");
        try {
            run("apiC");
            fail("apiC 应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }

        assertEquals("匿名时 USER_AND_API 仍按接口隔离", "D", run("apiD"));
    }

    // ---------- 用户隔离仍然有效 ----------

    @Test
    public void differentUsersShouldIsolateEvenInUserDimension() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("apiA");
        run("apiA");
        run("apiA");

        loginWith(3L, "10.0.0.1");
        assertEquals("不同用户配额应独立", "A", run("apiA"));
    }

    @Test
    public void sameUserSameApiShouldStillShareQuota() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("apiA");
        run("apiA");

        // 同一用户同一接口仍在同一配额内
        assertEquals("同一用户同一接口的后两次应放行", "A", run("apiA"));
        try {
            run("apiA");
            fail("第 4 次应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }
    }

    @Test
    public void keyShouldContainApiName() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("apiA");

        // 键应形如 user:2:<类名>.apiA
        assertEquals("USER 维度的键必须含接口名", 1,
                limiter.currentCount("user:2:" + Target.class.getSimpleName() + ".apiA", 60));
    }

    // ---------- 工具方法 ----------

    private Object run(String methodName) throws Throwable {
        Method method = Target.class.getMethod(methodName);
        return aspect.checkRateLimit(new ProceedingJoinPointStub(method, target));
    }

    private void loginWith(Long userId, String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(ip);
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        LoginUser user = new LoginUser();
        user.setUserId(userId);
        user.setUsername("u" + userId);
        user.setPermissionCodes(Set.of("article:add"));
        session.setAttribute(LoginUser.SESSION_KEY, user);

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private void loginAnonymous(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(ip);
        request.setSession(new MockHttpSession());
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
