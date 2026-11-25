package com.lab.cms.auth.login;

/**
 * 会话策略：登录态的有效期与续期规则。
 * <p>为什么在代码里设置而不写 web.xml：本项目用 {@link com.lab.cms.config.WebAppInitializer}
 * 替代 web.xml，且该类由组长维护。Servlet 3.0+ 允许在登录成功时对会话
 * 调用 {@link javax.servlet.http.HttpSession#setMaxInactiveInterval(int)}，
 * 效果与 web.xml 的 {@code <session-timeout>} 等价，且能按「登录用户」精细控制——
 * 未登录的会话可以更短，登录后的会话保持更久。</p>
 */
public final class SessionPolicy {

    /**
     * 登录后会话空闲超时（秒）：30 分钟。
     * <p>取值依据：管理后台的常见坐席使用节奏，超过半小时无任何请求
     * 基本可判定人已离开；太短会频繁掉线影响录入长文，太长则失去安全意义。</p>
     */
    public static final int LOGIN_TIMEOUT_SECONDS = 30 * 60;

    /**
     * 距到期不足该秒数时，在响应中带提示头，让前端提前感知即将超时。
     */
    public static final int WARN_BEFORE_EXPIRE_SECONDS = 5 * 60;

    /**
     * 响应头名：会话剩余有效秒数。
     * <p>前端据此在剩余不足 {@link #WARN_BEFORE_EXPIRE_SECONDS} 时弹出续期提示。</p>
     */
    public static final String HEADER_SESSION_REMAINING = "X-Session-Remaining";

    private SessionPolicy() {
    }
}
