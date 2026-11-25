package com.lab.cms.auth.login;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 会话续期提示的单元测试。
 * <p>用 Spring Test 的 MockHttpSession 驱动，不启动容器。</p>
 */
public class SessionHintTest {

    @Test
    public void noSessionShouldWriteNoHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // 不调用 getSession()，请求上没有会话
        SessionHint.writeRemainingIfLoggedIn(request, response);

        assertNull("无会话时不应写提示头",
                response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING));
    }

    @Test
    public void emptySessionShouldWriteNoHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        // 有会话但没有 LoginUser：属于未登录的匿名会话
        SessionHint.writeRemainingIfLoggedIn(request, response);

        assertNull("匿名会话不应写提示头",
                response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING));
    }

    @Test
    public void loggedInSessionShouldWriteRemainingSeconds() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setMaxInactiveInterval(SessionPolicy.LOGIN_TIMEOUT_SECONDS);
        session.setAttribute(LoginUser.SESSION_KEY, loginUser());
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        SessionHint.writeRemainingIfLoggedIn(request, response);

        String header = response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING);
        assertTrue("应写入剩余秒数", header != null);
        int remaining = Integer.parseInt(header);
        // 刚建立会话，剩余时间应接近超时上限
        assertTrue("剩余应接近 1800 秒，实际 " + remaining,
                remaining > SessionPolicy.LOGIN_TIMEOUT_SECONDS - 10
                        && remaining <= SessionPolicy.LOGIN_TIMEOUT_SECONDS);
    }

    @Test
    public void remainingOfNullSessionShouldBeMinusOne() {
        assertEquals(-1, SessionHint.remainingSeconds(null));
    }

    @Test
    public void invalidatedSessionShouldNotThrow() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginUser.SESSION_KEY, loginUser());
        session.invalidate();

        // 已失效的会话读取剩余时间不应抛异常（并发下可能正被容器清理）
        assertEquals(-1, SessionHint.remainingSeconds(session));
    }

    @Test
    public void shouldWarnOnlyWhenNearingExpiry() {
        MockHttpSession fresh = new MockHttpSession();
        fresh.setMaxInactiveInterval(SessionPolicy.LOGIN_TIMEOUT_SECONDS);
        assertFalse("刚登录不应提示续期", SessionHint.shouldWarn(fresh));

        MockHttpSession almostExpired = new MockHttpSession();
        // 剩余 10 秒，小于 WARN_BEFORE_EXPIRE_SECONDS
        almostExpired.setMaxInactiveInterval(10);
        assertTrue("剩余不足 5 分钟应提示续期", SessionHint.shouldWarn(almostExpired));
    }

    @Test
    public void nullRequestOrResponseShouldBeSafe() {
        // 防御性：调用方漏传参数时不应抛空指针
        SessionHint.writeRemainingIfLoggedIn(null, new MockHttpServletResponse());
        SessionHint.writeRemainingIfLoggedIn(new MockHttpServletRequest(), null);
    }

    private static LoginUser loginUser() {
        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setUsername("editor");
        user.setRealName("内容编辑");
        return user;
    }
}
