package com.lab.cms.auth.login.security;

import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 限流切面：拦截标注了 {@link RateLimit} 的方法，在进入业务前判定频率。
 *
 * <p><b>摆放位置很重要</b>：本类必须被 MVC 子容器扫描到（子容器已改为按注解扫描
 * {@code @Aspect}）。若只放在父容器，代理不会作用于子容器的 Controller，
 * 切面看上去配置正确却完全不生效——组长的 {@code fix(config)} 修的就是这个坑，
 * 当时受影响的是权限切面。</p>
 *
 * <p>校验顺序：先生成计数 key，再判定；被拒绝时抛 429 语义的业务异常，
 * 由全局异常处理器统一包装成 {@code Result}。</p>
 */
@Aspect
@Component
@Order(RateLimitAspect.ORDER)
public class RateLimitAspect {

    /**
     * 切面优先级：数值越小越先执行。
     * <p>限流必须排在最前，理由：无论请求是否合法，频率保护都应先生效。
     * 若权限切面先跑，攻击者可用大量「无权限」请求探测接口存在性，
     * 这些请求不消耗限流配额，频率保护形同虚设。</p>
     * <p>与 {@code PermissionAspect.ORDER}（100）留出 50 的间距，
     * 便于日后在两者之间插入新切面（如操作日志、审计）。</p>
     */
    public static final int ORDER = 50;

    private static final Logger log = LoggerFactory.getLogger(RateLimitAspect.class);

    /**
     * 限流拒绝使用的错误码。
     * <p>HTTP 语义上应返回 429，但 {@code ErrorCode} 与 {@code BusinessException}
     * 都位于 {@code common/}（仅组长可改），本项目未定义 429 枚举值，
     * 而 {@code BusinessException} 也没有 {@code (int, String)} 构造器。
     * 因此复用 409（冲突：请求与当前状态冲突）并在消息中说明原因，
     * 不改动公共类。若日后组长在 ErrorCode 中补充 TOO_MANY_REQUESTS，改这一处即可。</p>
     */
    private static final ErrorCode RATE_LIMITED_CODE = ErrorCode.CONFLICT;

    private static final String DEFAULT_MESSAGE = "操作过于频繁，请稍后再试";

    private final RateLimiter rateLimiter;

    public RateLimitAspect(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Around("@annotation(com.lab.cms.auth.login.security.RateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint) throws Throwable {
        RateLimit config = findAnnotation(joinPoint);
        if (config == null) {
            return joinPoint.proceed();
        }

        String key = buildKey(joinPoint, config);
        int remaining = rateLimiter.tryAcquire(key, config.count(), config.seconds());
        if (remaining < 0) {
            String message = config.message().isEmpty() ? DEFAULT_MESSAGE : config.message();
            log.warn("限流拒绝: key={}, 上限={}/{}秒, 接口={}",
                    key, config.count(), config.seconds(), describe(joinPoint));
            throw new BusinessException(RATE_LIMITED_CODE, message);
        }
        rateLimiter.tickAndMaybePurge();
        return joinPoint.proceed();
    }

    /**
     * 构造限流计数键。
     * <p>键的设计直接决定限流效果：</p>
     * <ul>
     *   <li>{@code USER} 未登录时退化为 IP——登录接口本身就需要限流，此时必然未登录；</li>
     *   <li>{@code USER_AND_API} 带接口签名，避免同一用户调用多个接口时共用配额；</li>
     *   <li>{@code GLOBAL} 不带任何身份信息，用于兜住整体流量。</li>
     * </ul>
     */
    private String buildKey(ProceedingJoinPoint joinPoint, RateLimit config) {
        String api = describe(joinPoint);
        HttpServletRequest request = currentRequest();
        switch (config.key()) {
            case IP:
                return "ip:" + clientIp(request) + ":" + api;
            case USER_AND_API: {
                Long userId = currentUserId(request);
                return userId != null
                        ? "user:" + userId + ":" + api
                        : "ip:" + clientIp(request) + ":" + api;
            }
            case GLOBAL:
                return "global:" + api;
            case USER:
            default: {
                Long userId = currentUserId(request);
                // 修正：键必须带接口名。
                // 原实现只有 "user:{id}"，导致同一用户在不同接口间共享配额——
                // 发完 10 篇文章后连评论都发不出去，两个无关功能互相牵连。
                // 现在与 USER_AND_API 实质等价，保留该枚举值是为了语义清晰
                // （「按用户限」比「按用户加接口限」更贴近调用方的表达意图）。
                return userId != null
                        ? "user:" + userId + ":" + api
                        : "ip:" + clientIp(request) + ":" + api;
            }
        }
    }

    private RateLimit findAnnotation(ProceedingJoinPoint joinPoint) {
        RateLimit onMethod = AnnotationUtils.findAnnotation(
                ((MethodSignature) joinPoint.getSignature()).getMethod(), RateLimit.class);
        if (onMethod != null) {
            return onMethod;
        }
        return AnnotationUtils.findAnnotation(joinPoint.getTarget().getClass(), RateLimit.class);
    }

    private Long currentUserId(HttpServletRequest request) {
        LoginUser user = LoginContext.get(request);
        return user == null ? null : user.getUserId();
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes
                ? ((ServletRequestAttributes) attrs).getRequest()
                : null;
    }

    /**
     * 取客户端 IP。与登录失败锁定保持同一口径：直连场景取 remoteAddr，
     * 不信任 X-Forwarded-For（无反向代理时该头可被伪造，会让限流形同虚设）。
     */
    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String ip = request.getRemoteAddr();
        return ip == null ? "unknown" : ip;
    }

    private String describe(ProceedingJoinPoint joinPoint) {
        return joinPoint.getTarget().getClass().getSimpleName() + "." + joinPoint.getSignature().getName();
    }
}
