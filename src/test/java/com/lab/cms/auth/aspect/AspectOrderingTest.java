package com.lab.cms.auth.aspect;

import com.lab.cms.auth.login.security.RateLimitAspect;
import org.junit.Test;
import org.springframework.core.annotation.Order;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 切面执行顺序的显式声明验证。
 *
 * <p>多个切面作用于同一方法时，执行顺序由 {@code @Order} 或 {@code Ordered} 决定；
 * 若都不声明，顺序退化为「Bean 注册顺序」，在不同容器/版本下可能变化，
 * 表现为偶发的行为差异，极难排查。</p>
 *
 * <p>本项目的约定：</p>
 * <ol>
 *   <li><b>限流最先</b>：无论请求是否合法，频率保护都应生效。
 *       若权限切面先跑，攻击者可用无权限请求探接口而不触发限流。</li>
 *   <li><b>权限次之</b>：先确认身份与权限，再执行业务。</li>
 *   <li><b>业务最后</b>。</li>
 * </ol>
 *
 * <p>因此 {@code RateLimitAspect} 的 order 必须小于 {@code PermissionAspect}。</p>
 */
public class AspectOrderingTest {

    @Test
    public void rateLimitAspectShouldDeclareOrder() {
        Order order = RateLimitAspect.class.getAnnotation(Order.class);
        assertNotNull("RateLimitAspect 未声明 @Order，执行顺序不确定："
                + "可能被权限切面抢先，导致无权限请求绕过频率保护", order);
    }

    @Test
    public void permissionAspectShouldDeclareOrder() {
        Order order = PermissionAspect.class.getAnnotation(Order.class);
        assertNotNull("PermissionAspect 未声明 @Order，执行顺序不确定", order);
    }

    @Test
    public void rateLimitShouldRunBeforePermissionCheck() {
        Order rateOrder = RateLimitAspect.class.getAnnotation(Order.class);
        Order permOrder = PermissionAspect.class.getAnnotation(Order.class);

        assertNotNull(rateOrder);
        assertNotNull(permOrder);

        // Spring 中 order 值越小优先级越高
        assertTrue("限流应在权限校验之前执行（order 更小），"
                        + "否则无权限的请求不消耗限流配额，攻击者可用无权限请求探接口。"
                        + "当前 限流=" + rateOrder.value() + ", 权限=" + permOrder.value(),
                rateOrder.value() < permOrder.value());
    }

    @Test
    public void orderValuesShouldLeaveRoomForInsertion() {
        Order rateOrder = RateLimitAspect.class.getAnnotation(Order.class);
        Order permOrder = PermissionAspect.class.getAnnotation(Order.class);
        if (rateOrder == null || permOrder == null) {
            return;
        }
        // 两者至少相差 10，便于日后在中间插入新切面（如操作日志）
        assertTrue("两个切面的 order 差距过小，日后插入新切面容易冲突",
                Math.abs(permOrder.value() - rateOrder.value()) >= 10);
    }
}
