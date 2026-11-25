package com.lab.cms.auth.login;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

/**
 * 会话失效边界测试。
 * <p>重点验证：容器对已失效会话调 getAttribute 会抛 IllegalStateException，
 * 若不捕获会变成 500，让用户看到「系统错误」而非「请重新登录」。
 * 这是会话超时功能上线后必然遇到的路径，必须覆盖。</p>
 */
public class LoginContextSessionInvalidTest {

    @Test
    public void invalidatedSessionShouldReturnNullNotThrow() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setUsername("editor");
        session.setAttribute(LoginUser.SESSION_KEY, user);
        request.setSession(session);

        // 模拟空闲超时：容器把会话标记为失效
        session.invalidate();

        // 不应抛 IllegalStateException
        LoginUser result = LoginContext.get(request);
        assertNull("已失效会话应按未登录处理", result);
    }

    @Test
    public void requireOnInvalidatedSessionShouldThrow401() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginUser.SESSION_KEY, new LoginUser());
        request.setSession(session);
        session.invalidate();

        try {
            LoginContext.require(request);
            fail("已失效会话调用 require 应抛 401");
        } catch (BusinessException ex) {
            assertEquals("应为 401 而非 500", ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        }
    }

    @Test
    public void clearOnInvalidatedSessionShouldNotThrow() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginUser.SESSION_KEY, new LoginUser());
        session.invalidate();

        // 清除不存在的登录态是幂等操作，不应抛异常
        LoginContext.clear(session);
    }

    @Test
    public void clearOnNullSessionShouldNotThrow() {
        LoginContext.clear(null);
    }

    @Test
    public void noSessionShouldReturnNull() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        // 请求上没有会话，getSession(false) 返回 null
        assertNull(LoginContext.get(request));
    }

    @Test
    public void nullRequestShouldReturnNull() {
        assertNull(LoginContext.get(null));
    }

    @Test
    public void sessionWithoutLoginUserShouldReturnNull() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(new MockHttpSession());
        assertNull("空会话应返回 null", LoginContext.get(request));
    }

    @Test
    public void sessionWithWrongAttributeTypeShouldReturnNull() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        // 防御性：属性被换成别的类型时不能抛 ClassCastException
        session.setAttribute(LoginUser.SESSION_KEY, "forged");
        request.setSession(session);
        assertNull(LoginContext.get(request));
    }

    @Test
    public void normalLoggedInSessionShouldReturnUser() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        LoginUser user = new LoginUser();
        user.setUserId(5L);
        user.setUsername("auditor");
        session.setAttribute(LoginUser.SESSION_KEY, user);
        request.setSession(session);

        LoginUser result = LoginContext.get(request);
        assertEquals(Long.valueOf(5L), result.getUserId());
        assertEquals("auditor", result.getUsername());
    }
}
