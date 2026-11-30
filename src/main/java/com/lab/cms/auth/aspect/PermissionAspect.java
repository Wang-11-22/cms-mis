package com.lab.cms.auth.aspect;

import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Set;

/**
 * 权限校验切面。拦截标注了 {@link RequirePermission} 的 Controller 方法，在方法执行前完成鉴权。
 * <p>校验顺序：</p>
 * <ol>
 *   <li>未登录 → 401（{@link ErrorCode#UNAUTHORIZED}）</li>
 *   <li>已登录但权限不足 → 403（{@link ErrorCode#FORBIDDEN}）</li>
 * </ol>
 * <p>与拦截器的分工：拦截器负责“未登录不许访问 /api”，本切面负责“已登录但没有某个权限点”，
 * 两者互不替代。前端隐藏按钮只影响展示，真正的判定永远在这里。</p>
 */
@Aspect
@Component
@Order(PermissionAspect.ORDER)
public class PermissionAspect {

    /**
     * 切面优先级：数值越小越先执行。
     * <p>权限校验排在限流之后（{@code RateLimitAspect.ORDER = 50}）：
     * 频率保护应先于身份判定生效，否则无权限请求可绕过限流配额消耗。</p>
     */
    public static final int ORDER = 100;

    private static final Logger log = LoggerFactory.getLogger(PermissionAspect.class);

    @Around("@annotation(com.lab.cms.auth.aspect.RequirePermission) || @within(com.lab.cms.auth.aspect.RequirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint) throws Throwable {
        RequirePermission required = findAnnotation(joinPoint);
        if (required == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = currentRequest();
        LoginUser loginUser = LoginContext.get(request);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        String[] requiredCodes = required.value();
        if (requiredCodes.length > 0 && !hasPermission(loginUser, requiredCodes, required.logical())) {
            String target = describe(joinPoint);
            log.warn("权限拒绝: username={}, 需要={}, 实际={}, 接口={}",
                    loginUser.getUsername(),
                    Arrays.toString(requiredCodes),
                    loginUser.getPermissionCodes(),
                    target);
            // 带缺失权限编码抛出，便于前端与联调定位；对用户仍展示通用 403 提示
            throw new PermissionDeniedException(requiredCodes, target);
        }

        return joinPoint.proceed();
    }

    /**
     * 类上和方法上都标注时，方法上的优先。
     */
    private RequirePermission findAnnotation(ProceedingJoinPoint joinPoint) {
        RequirePermission onMethod = AnnotationUtils.findAnnotation(
                ((org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature()).getMethod(),
                RequirePermission.class);
        if (onMethod != null) {
            return onMethod;
        }
        return AnnotationUtils.findAnnotation(joinPoint.getTarget().getClass(), RequirePermission.class);
    }

    private boolean hasPermission(LoginUser loginUser, String[] requiredCodes, RequirePermission.Logical logical) {
        Set<String> owned = loginUser.getPermissionCodes();
        if (owned == null || owned.isEmpty()) {
            return false;
        }
        if (logical == RequirePermission.Logical.OR) {
            return Arrays.stream(requiredCodes).anyMatch(owned::contains);
        }
        return Arrays.stream(requiredCodes).allMatch(owned::contains);
    }

    /**
     * 从 Spring 请求上下文取当前请求。非 Web 线程（如异步任务）返回 null，按未登录处理。
     */
    private HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }

    private String describe(ProceedingJoinPoint joinPoint) {
        return joinPoint.getTarget().getClass().getSimpleName() + "." + joinPoint.getSignature().getName();
    }
}
