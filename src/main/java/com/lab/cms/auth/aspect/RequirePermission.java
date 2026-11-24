package com.lab.cms.auth.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限标记。标注在 Controller 方法（或类）上，声明调用该接口所需的权限编码。
 * <p>权限编码取值见 {@link com.lab.cms.auth.login.PermConstants} 与 sql/data.sql。
 * 多个编码默认需满足全部（{@link #logical()} 设为 OR 时满足其一即可）。</p>
 *
 * <pre>{@code
 * @RequirePermission(PermConstants.ARTICLE_AUDIT)
 * @PostMapping("/audit")
 * public Result<Void> audit(...) { ... }
 * }</pre>
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 所需权限编码。为空表示只要求登录，不要求具体权限点。
     */
    String[] value() default {};

    /**
     * 多权限点的组合方式。
     */
    Logical logical() default Logical.AND;

    /**
     * 多权限点的匹配策略。
     */
    enum Logical {
        /** 必须全部具备 */
        AND,
        /** 具备其一即可 */
        OR
    }
}
