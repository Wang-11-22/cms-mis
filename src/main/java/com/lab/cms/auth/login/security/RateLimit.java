package com.lab.cms.auth.login.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流标记。标注在 Controller 方法（或类）上，声明调用频率上限。
 *
 * <p>与 {@code @RequirePermission} 的分工：权限点管「你是谁、能不能做」，
 * 本注解管「做得有多快」。两者正交——有权限的人同样可能因脚本误触发而把接口打满。</p>
 *
 * <pre>{@code
 * @RateLimit(count = 5, seconds = 60, key = RateLimit.Key.USER)
 * @PostMapping("/submit")
 * public Result<Void> submit(...) { ... }
 * }</pre>
 *
 * <p>未标注注解的接口不限流：默认放行而不是默认拦截，
 * 避免因为漏标注解让正常功能不可用。</p>
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 时间窗口内允许的请求次数 */
    int count() default 10;

    /** 时间窗口长度（秒） */
    int seconds() default 60;

    /**
     * 计数维度。
     */
    Key key() default Key.USER;

    /**
     * 超限后的提示文案；为空时用通用文案。
     */
    String message() default "";

    /**
     * 计数维度的取值方式。
     * <p>选择维度直接决定限流的实际效果，各有权衡：</p>
     */
    enum Key {
        /** 按登录用户计数。未登录时退化为按 IP */
        USER,
        /** 按来源 IP 计数。同一 NAT 后的多个用户会共享配额 */
        IP,
        /** 按「用户 + 接口」计数，最精细，但同一用户多接口并发时可能超总数 */
        USER_AND_API,
        /** 全局计数，所有调用者共享配额，用于兜底保护 */
        GLOBAL
    }
}
