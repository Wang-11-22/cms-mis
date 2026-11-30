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
     * <p>四种维度<b>都带接口名</b>：限流规则总是针对具体接口设定的，
     * 若不带接口名，一个接口用光配额会牵连其他接口——
     * 例如「发完 10 篇文章后发不了评论」，这显然不是限流想达到的效果。</p>
     */
    enum Key {
        /** 按登录用户 + 接口计数；未登录时退化为按 IP + 接口 */
        USER,
        /** 按来源 IP + 接口计数。同一 NAT 后的多个用户会共享配额 */
        IP,
        /** 与 USER 当前行为一致，保留用于表达「明确要求用户+接口粒度」的意图 */
        USER_AND_API,
        /** 按接口全局计数，所有调用者共享配额，用于兜底保护 */
        GLOBAL
    }
}
