package com.lab.cms.auth.login.security;

import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 限流切面的判定与计数键构造测试。
 * <p>不启动容器：用反射取注解、伪造请求上下文，直接驱动切面。</p>
 */
public class RateLimitAspectTest {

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

    /** 被测目标：方法上标注不同维度与上限 */
    private static class Target {
        boolean invoked;

        @RateLimit(count = 2, seconds = 60, key = RateLimit.Key.USER)
        public String userLimited() {
            invoked = true;
            return "ok";
        }

        @RateLimit(count = 3, seconds = 60, key = RateLimit.Key.GLOBAL)
        public String globalLimited() {
            invoked = true;
            return "ok";
        }

        @RateLimit(count = 1, seconds = 60, key = RateLimit.Key.IP)
        public String ipLimited() {
            invoked = true;
            return "ok";
        }

        @RateLimit(count = 2, seconds = 60, key = RateLimit.Key.USER_AND_API, message = "提交太频繁")
        public String customMessage() {
            invoked = true;
            return "ok";
        }
    }

    // ---------- 基本行为 ----------

    @Test
    public void shouldPassWithinLimit() throws Throwable {
        loginWith(2L, "10.0.0.1");

        assertTrue(run("userLimited").equals("ok"));
        assertTrue(run("userLimited").equals("ok"));
    }

    @Test
    public void shouldRejectBeyondLimit() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("userLimited");
        run("userLimited");
        target.invoked = false;

        try {
            run("userLimited");
            fail("超过上限应拒绝");
        } catch (BusinessException ex) {
            assertEquals("限流拒绝应使用统一错误码", ErrorCode.CONFLICT.getCode(), ex.getCode());
            assertFalse("被限流的请求不应执行业务方法", target.invoked);
        }
    }

    @Test
    public void differentUsersShouldHaveSeparateQuota() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("userLimited");
        run("userLimited");

        // 换一个用户，配额应独立
        loginWith(3L, "10.0.0.1");
        assertEquals("ok", run("userLimited"));
    }

    @Test
    public void anonymousShouldFallBackToIp() throws Throwable {
        // 未登录：按 IP 计数
        loginAnonymous("10.0.0.9");

        assertTrue(run("userLimited").equals("ok"));
        assertTrue(run("userLimited").equals("ok"));

        try {
            run("userLimited");
            fail("同一 IP 的匿名请求超过上限应拒绝");
        } catch (BusinessException expected) {
            // 预期
        }
    }

    @Test
    public void differentIpsShouldHaveSeparateQuotaWhenAnonymous() throws Throwable {
        loginAnonymous("10.0.0.1");
        run("userLimited");
        run("userLimited");

        loginAnonymous("10.0.0.2");
        assertEquals("ok", run("userLimited"));
    }

    @Test
    public void globalKeyShouldShareQuotaAcrossUsers() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("globalLimited");
        run("globalLimited");
        run("globalLimited");

        // 换用户也一样，因为 GLOBAL 维度不带身份
        loginWith(3L, "10.0.0.2");
        try {
            run("globalLimited");
            fail("GLOBAL 维度下应共享配额");
        } catch (BusinessException expected) {
            // 预期
        }
    }

    @Test
    public void customMessageShouldBeUsed() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("customMessage");
        run("customMessage");

        try {
            run("customMessage");
            fail("应拒绝");
        } catch (BusinessException ex) {
            assertEquals("提交太频繁", ex.getMessage());
        }
    }

    @Test
    public void defaultMessageShouldBeUsedWhenNotSpecified() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("userLimited");
        run("userLimited");

        try {
            run("userLimited");
            fail("应拒绝");
        } catch (BusinessException ex) {
            assertTrue("未指定文案时应使用默认提示，实际: " + ex.getMessage(),
                    ex.getMessage().contains("过于频繁"));
        }
    }

    @Test
    public void ipKeyShouldIsolateByIpNotUser() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("ipLimited");

        // 同一 IP 换用户仍受限——IP 维度不看身份
        loginWith(3L, "10.0.0.1");
        try {
            run("ipLimited");
            fail("IP 维度下同一 IP 换用户仍应受限");
        } catch (BusinessException expected) {
            // 预期
        }

        // 换 IP 则放行
        loginWith(3L, "10.0.0.2");
        assertEquals("ok", run("ipLimited"));
    }

    @Test
    public void userAndApiKeyShouldIsolatePerApi() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("customMessage");
        run("customMessage");

        // 同一用户的另一个限流接口配额独立
        assertEquals("ok", run("ipLimited"));
    }

    @Test
    public void rejectedRequestsShouldNotConsumeQuota() throws Throwable {
        loginWith(2L, "10.0.0.1");
        run("userLimited");
        run("userLimited");

        for (int i = 0; i < 10; i++) {
            try {
                run("userLimited");
            } catch (BusinessException ignored) {
                // 预期拒绝
            }
        }
        // 被拒 10 次后，窗口内计数仍应只是 2（key 形如 user:2）
        // 键格式为 user:{id}:{类名}.{方法名}（修正后已带接口名）
        String key = "user:2:" + Target.class.getSimpleName() + ".userLimited";
        assertEquals(2, limiter.currentCount(key, 60));
    }

    // ---------- 工具方法 ----------

    private Object run(String methodName) throws Throwable {
        Method method = Target.class.getMethod(methodName);
        ProceedingJoinPointStub pjp = new ProceedingJoinPointStub(method, target);
        return aspect.checkRateLimit(pjp);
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
