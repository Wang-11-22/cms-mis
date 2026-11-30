package com.lab.cms.auth.login;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 会话续期提示：每次请求把会话剩余有效秒数写入响应头，
 * 前端据此在临近超时时弹出「是否继续」提示。
 * <p>为什么用响应头而不是在响应体里加字段：响应体是 {@code Result<T>} 统一结构，
 * 往里塞会话信息会污染业务契约，也让前端每个接口都要处理。
 * 响应头对前端透明、不影响既有接口，axios 拦截器读一次即可。</p>
 */
public final class SessionHint {

    private SessionHint() {
    }

    /**
     * 若当前存在登录会话，写入剩余秒数响应头。
     * <p>未登录或会话已失效时不写：缺少该头本身即是「无会话」的信号，
     * 前端不必为它额外判断 401 之外的情况。</p>
     *
     * @param request  当前请求
     * @param response 当前响应
     */
    public static void writeRemainingIfLoggedIn(HttpServletRequest request, HttpServletResponse response) {
        if (request == null || response == null) {
            return;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        try {
            // 只有登录过的会话才提示；不含 LoginUser 的空会话不作处理
            if (session.getAttribute(LoginUser.SESSION_KEY) == null) {
                return;
            }
            int remaining = remainingSeconds(session);
            if (remaining < 0) {
                // 部分容器在会话刚失效时可能返回负数，此时不写头，交由 401 逻辑处理
                return;
            }
            response.setHeader(SessionPolicy.HEADER_SESSION_REMAINING, String.valueOf(remaining));
        } catch (IllegalStateException ex) {
            // 会话已被容器失效（空闲超时或并发 logout）时，getAttribute 会抛 IllegalStateException。
            // 本方法只是「顺带写个提示头」，绝不能因此让主请求失败——
            // 不捕获的话，一个超时后仍在处理中的请求会变成 500，
            // 而不是应有的 401「请重新登录」。
        }
    }

    /**
     * 会话剩余有效秒数。
     *
     * @return 剩余秒数；无会话或已失效返回 -1
     */
    public static int remainingSeconds(HttpSession session) {
        if (session == null) {
            return -1;
        }
        try {
            return session.getMaxInactiveInterval()
                    - (int) (System.currentTimeMillis() - session.getLastAccessedTime()) / 1000;
        } catch (IllegalStateException ex) {
            // 会话已被容器失效（超时或 logout 后仍在处理请求）
            return -1;
        }
    }

    /**
     * 是否临近超时，需提示用户续期。
     */
    public static boolean shouldWarn(HttpSession session) {
        int remaining = remainingSeconds(session);
        return remaining >= 0 && remaining <= SessionPolicy.WARN_BEFORE_EXPIRE_SECONDS;
    }
}
