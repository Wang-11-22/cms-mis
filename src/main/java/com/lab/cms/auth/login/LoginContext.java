package com.lab.cms.auth.login;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 当前登录用户的读取入口。
 * <p>请求上下文统一从 HttpSession 取；异步或非请求线程（如定时任务）可显式传入。
 * 切面、拦截器、Service 都通过本类获取当前用户，避免各处散落 SESSION_KEY 常量。</p>
 */
public final class LoginContext {

    private LoginContext() {
    }

    /**
     * 从请求中读取当前登录用户。
     *
     * @param request 当前请求
     * @return 登录用户；未登录返回 null
     */
    public static LoginUser get(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(LoginUser.SESSION_KEY);
        return value instanceof LoginUser ? (LoginUser) value : null;
    }

    /**
     * 读取当前登录用户，未登录时抛出 401 业务异常。
     *
     * @param request 当前请求
     * @return 登录用户，绝不为 null
     */
    public static LoginUser require(HttpServletRequest request) {
        LoginUser loginUser = get(request);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    /**
     * 写入登录状态。调用方负责先让旧会话失效，防止会话固定攻击。
     */
    public static void put(HttpSession session, LoginUser loginUser) {
        session.setAttribute(LoginUser.SESSION_KEY, loginUser);
    }

    /**
     * 清除登录状态。
     */
    public static void clear(HttpSession session) {
        if (session != null) {
            session.removeAttribute(LoginUser.SESSION_KEY);
        }
    }
}
