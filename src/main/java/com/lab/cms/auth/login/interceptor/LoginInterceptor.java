package com.lab.cms.auth.login.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;

/**
 * 登录拦截器：所有 /api/** 默认需要登录，白名单除外。
 * <p>与 {@link com.lab.cms.auth.aspect.PermissionAspect} 的分工：</p>
 * <ul>
 *   <li>本拦截器管「有没有登录」，覆盖全部接口，不依赖注解；</li>
 *   <li>切面管「登录后有没有这个权限点」，只作用于标了注解的方法。</li>
 * </ul>
 * <p>没有注解的接口也可能需要登录，所以两者不能互相替代。</p>
 *
 * <h3>注册方式（需组长在 SpringMvcConfig 中加）</h3>
 * <pre>{@code
 * @Override
 * public void addInterceptors(InterceptorRegistry registry) {
 *     registry.addInterceptor(new LoginInterceptor(new ObjectMapper()))
 *             .addPathPatterns("/api/**")
 *             .excludePathPatterns(
 *                 "/api/auth/login",
 *                 "/api/auth/register",
 *                 "/api/hello",
 *                 "/api/ping/db");
 * }
 * }</pre>
 */
public class LoginInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LoginInterceptor.class);

    private final ObjectMapper objectMapper;

    public LoginInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        LoginUser loginUser = LoginContext.get(request);
        if (loginUser != null) {
            return true;
        }

        log.debug("未登录访问被拦截: {} {}", request.getMethod(), request.getRequestURI());
        writeUnauthorized(response);
        return false;
    }

    /**
     * 直接写 JSON，不走异常：拦截器阶段抛出的异常不会被
     * {@code @RestControllerAdvice} 捕获，那样会得到 Tomcat 默认错误页而非统一返回体。
     */
    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        // 未登录：HTTP 401，body 仍带业务码，前端两种形态都能识别
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        String body = objectMapper.writeValueAsString(Result.fail(ErrorCode.UNAUTHORIZED));
        try (PrintWriter writer = response.getWriter()) {
            writer.write(body);
            writer.flush();
        }
    }
}
