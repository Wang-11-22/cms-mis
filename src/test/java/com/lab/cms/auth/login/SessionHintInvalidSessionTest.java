package com.lab.cms.auth.login;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * 会话失效时写提示头不能影响主请求。
 * <p>这是 {@link SessionHint} 的回归测试，对应一个真实缺陷：</p>
 * <p>容器对已失效会话调 {@code getAttribute} 会抛 {@code IllegalStateException}。
 * 原实现在 {@code /me} 中先写响应头再返回数据，若该异常从写头的方法里抛出，
 * 会把本应是 401「请重新登录」的响应变成 500「系统错误」——
 * 而会话空闲超时后第一个请求必然走这条路径，属于必现缺陷。</p>
 */
public class SessionHintInvalidSessionTest {

    @Test
    public void invalidatedSessionShouldNotThrow() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setUsername("editor");
        session.setAttribute(LoginUser.SESSION_KEY, user);
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        // 模拟空闲超时：容器把会话标记为失效
        session.invalidate();

        // 不应抛 IllegalStateException
        SessionHint.writeRemainingIfLoggedIn(request, response);
    }

    @Test
    public void invalidatedSessionShouldNotWriteHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginUser.SESSION_KEY, new LoginUser());
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        session.invalidate();
        SessionHint.writeRemainingIfLoggedIn(request, response);

        // 会话已失效，不该再告诉前端「还剩多少秒」
        assertNull("失效会话不应写剩余时间头",
                response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING));
    }

    @Test
    public void loggedInSessionStillWritesHeaderAfterFix() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setMaxInactiveInterval(SessionPolicy.LOGIN_TIMEOUT_SECONDS);
        session.setAttribute(LoginUser.SESSION_KEY, new LoginUser());
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        SessionHint.writeRemainingIfLoggedIn(request, response);

        // 修复不能把正常路径也吞掉
        assertNotNull("正常登录会话必须写入剩余时间头，否则前端续期提示失效",
                response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING));
    }

    @Test
    public void anonymousSessionShouldNotWriteHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        SessionHint.writeRemainingIfLoggedIn(request, response);

        assertNull("匿名会话不应写剩余时间头",
                response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING));
    }

    @Test
    public void noSessionShouldNotThrowAndNotWrite() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        SessionHint.writeRemainingIfLoggedIn(request, response);

        assertNull(response.getHeader(SessionPolicy.HEADER_SESSION_REMAINING));
    }

    @Test
    public void nullArgumentsShouldBeSafe() {
        SessionHint.writeRemainingIfLoggedIn(null, new MockHttpServletResponse());
        SessionHint.writeRemainingIfLoggedIn(new MockHttpServletRequest(), null);
    }
}
