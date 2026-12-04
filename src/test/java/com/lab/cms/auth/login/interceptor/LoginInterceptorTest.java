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

    /**
     * 未登录应返回真实 HTTP 401。
     * <p>历史背景：项目最初约定「业务异常统一走 HTTP 200 + body.code」，
     * 后来组长统一改为返回真实状态码（400/401/403/404），理由是：
     * 真实状态码让浏览器、网关、监控、以及非本项目的前端客户端都能正确识别，
     * 不必逐个解析业务包体。</p>
     * <p>本断言随之调整，同时确认 body.code 仍是 401——两处都要对，
     * 前端既可按状态码拦截，也可按 body 处理。</p>
     */
    @Test
    public void shouldReturnHttp401WithBusinessCode() throws Exception {
        interceptor.preHandle(request, response, new Object());

        assertEquals("未登录应返回真实 HTTP 401",
                javax.servlet.http.HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        assertTrue("响应体仍应是统一结构并带 code=401",
                response.getContentAsString().contains("\"code\":401"));
        assertTrue(response.getContentType().contains("application/json"));
    }
}
