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
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 限流计数键的隔离性测试。
 * <p>背景：{@code USER} 维度按 key {@code "user:{id}"} 计数，<b>不带接口名</b>，
 * 这意味着同一用户调用不同限流接口会共享同一份配额。</p>
 * <p>本测试明确这一行为并评估其影响，避免日后误以为是 bug 而改错方向。</p>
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

    /** 两个独立接口，都用 USER 维度但上限不同 */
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

    @Test
    public void userDimensionShouldShareQuotaAcrossApis() throws Throwable {
        loginWith(2L, "10.0.0.1");

        // apiA 用掉 3 次额度
        run("apiA");
        run("apiA");
        run("apiA");

        // apiB 同样是 USER 维度、同一用户 —— 配额已被 apiA 用光
        try {
            run("apiB");
            fail("USER 维度下同一用户跨接口共享配额，apiB 应被拒绝");
        } catch (BusinessException expected) {
            // 这是当前设计的结果，不是缺陷
        }
    }

    @Test
    public void userAndApiDimensionShouldIsolateQuota() throws Throwable {
        loginWith(2L, "10.0.0.1");

        // apiC 用光额度
        run("apiC");
        run("apiC");
        try {
            run("apiC");
            fail("apiC 应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }

        // apiD 是另一个接口，USER_AND_API 维度下配额独立
        assertEquals("USER_AND_API 维度下不同接口配额应独立", "D", run("apiD"));
    }

    @Test
    public void anonymousUserDimensionShouldFallBackToIpWithoutApi() throws Throwable {
        loginAnonymous("10.0.0.5");

        // 未登录：key 退化为 "ip:{addr}"，同样不带接口名
        run("apiA");
        run("apiA");
        run("apiA");

        try {
            run("apiB");
            fail("匿名时 USER 维度退化为 IP，跨接口仍共享配额");
        } catch (BusinessException expected) {
            // 预期：匿名用户跨接口共享 IP 配额
        }

        // 验证 key 形态确实是 "ip:{addr}" 而非 "ip:{addr}:{api}"
        assertEquals("匿名 USER 维度的 key 不应带接口名",
                3, limiter.currentCount("ip:10.0.0.5", 60));
    }

    @Test
    public void differentUsersShouldIsolateEvenInUserDimension() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("apiA");
        run("apiA");
        run("apiA");

        // 换用户：配额独立
        loginWith(3L, "10.0.0.1");
        assertEquals("不同用户配额应独立", "A", run("apiA"));
    }

    @Test
    public void userAndApiShouldFallBackToIpWithApiWhenAnonymous() throws Throwable {
        loginAnonymous("10.0.0.7");

        run("apiC");
        run("apiC");
        try {
            run("apiC");
            fail("apiC 应被拒绝");
        } catch (BusinessException expected) {
            // 预期
        }

        // USER_AND_API 匿名时 key 为 "ip:{addr}:{api}"，不同接口独立
        assertEquals("匿名时 USER_AND_API 仍按接口隔离", "D", run("apiD"));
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
