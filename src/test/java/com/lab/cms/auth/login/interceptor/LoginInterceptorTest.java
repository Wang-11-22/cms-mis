package com.lab.cms.auth.login.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 登录拦截器单元测试：不启动容器，用 Mock 请求直接驱动。
 */
public class LoginInterceptorTest {

    private LoginInterceptor interceptor;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @Before
    public void setUp() {
        interceptor = new LoginInterceptor(new ObjectMapper());
        request = new MockHttpServletRequest("GET", "/api/articles");
        response = new MockHttpServletResponse();
    }

    @After
    public void tearDown() {
        request = null;
        response = null;
    }

    @Test
    public void shouldRejectWhenNoSession() throws Exception {
        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertFalse("未登录必须拦截", allowed);
        String body = response.getContentAsString();
        assertTrue("返回体应携带 401 错误码，实际: " + body, body.contains("\"code\":401"));
        assertTrue("应使用统一返回体的 message", body.contains("未登录"));
    }

    @Test
    public void shouldRejectWhenSessionHasNoLoginUser() throws Exception {
        request.setSession(new MockHttpSession());

        assertFalse("空会话也必须拦截", interceptor.preHandle(request, response, new Object()));
    }

    @Test
    public void shouldAllowWhenLoggedIn() throws Exception {
        MockHttpSession session = new MockHttpSession();
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(2L);
        loginUser.setUsername("editor");
        loginUser.setPermissionCodes(Set.of("article:add"));
        session.setAttribute(LoginUser.SESSION_KEY, loginUser);
        request.setSession(session);

        assertTrue("已登录应放行", interceptor.preHandle(request, response, new Object()));
    }

    @Test
    public void shouldTreatInvalidSessionAttributeAsAnonymous() throws Exception {
        MockHttpSession session = new MockHttpSession();
        // 防御性：会话里放的不是 LoginUser 时不能抛 ClassCastException 变成 500
        session.setAttribute(LoginUser.SESSION_KEY, "forged-value");
        request.setSession(session);

        assertFalse("非 LoginUser 属性应按未登录处理", interceptor.preHandle(request, response, new Object()));
    }

    @Test
    public void shouldReturnHttp200WithBusiness401() throws Exception {
        interceptor.preHandle(request, response, new Object());

        // 前端 axios 依赖 HTTP 200 + body.code 统一处理，不用 401 状态码触发浏览器行为
        assertEquals(200, response.getStatus());
        assertTrue(response.getContentType().contains("application/json"));
    }
}
