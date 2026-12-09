package com.lab.cms.log.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.log.annotation.OperLog;
import com.lab.cms.log.entity.SysOperLog;
import com.lab.cms.log.service.OperLogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志切面：环绕标注了 {@link OperLog} 的方法。
 * <p>记录失败也写日志（success=0 + errorMsg），异常照常抛出，不影响业务。
 * 写日志本身出错只打 WARN，绝不干扰主流程。</p>
 */
@Aspect
@Component
public class OperLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperLogAspect.class);

    private static final int PARAMS_MAX = 2000;
    private static final int ERROR_MAX = 500;

    private final OperLogService operLogService;

    /** 独立实例：只用于序列化日志参数，不参与 MVC 的消息转换 */
    private final ObjectMapper objectMapper;

    public OperLogAspect(OperLogService operLogService) {
        this.operLogService = operLogService;
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.objectMapper = mapper;
    }

    /**
     * 切点：所有标注 @OperLog 的方法。
     * <p>@Around 既能拿到注解属性，也能在方法前后取时间、捕获异常。</p>
     */
    @Around("@annotation(operLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperLog operLog) throws Throwable {
        long start = System.currentTimeMillis();
        Object result;
        // 先执行业务；成功/失败都要落一条日志
        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            // 失败也记录：success=0，error_msg 存异常摘要；异常继续抛出，不影响原有报错
            save(joinPoint, operLog, start, false, ex.getMessage());
            throw ex;
        }
        // 成功：记录耗时与成功标记
        save(joinPoint, operLog, start, true, null);
        return result;
    }

    private void save(ProceedingJoinPoint joinPoint, OperLog operLog,
                      long start, boolean success, String errorMsg) {
        try {
            // 1) 注解上的模块/动作 + 耗时/结果
            SysOperLog entity = new SysOperLog();
            entity.setModule(operLog.module());
            entity.setOperation(operLog.operation());
            entity.setCostMs(System.currentTimeMillis() - start);
            entity.setSuccess(success ? 1 : 0);
            entity.setErrorMsg(truncate(errorMsg, ERROR_MAX));
            entity.setCreateTime(LocalDateTime.now());

            // 2) 方法签名（类名#方法名），出问题时能直接定位代码
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            entity.setMethod(signature.getDeclaringType().getSimpleName() + "#" + signature.getName());

            // 3) 请求上下文：URI、IP、会话里的操作人
            HttpServletRequest request = currentRequest();
            if (request != null) {
                entity.setRequestUri(request.getRequestURI());
                entity.setIp(clientIp(request));
                LoginUser loginUser = LoginContext.get(request);
                if (loginUser != null) {
                    entity.setUserId(loginUser.getUserId());
                    entity.setUsername(loginUser.getUsername());
                }
            }
            if (entity.getUsername() == null) {
                entity.setUsername("anonymous");
            }
            // 4) 参数按需序列化：过滤文件流/容器对象，超长截断
            if (operLog.recordParams()) {
                entity.setParams(truncate(toJson(joinPoint.getArgs()), PARAMS_MAX));
            }
            // 5) 落库；写日志失败只 warn，绝不影响业务
            operLogService.record(entity);
        } catch (Exception ex) {
            // 日志失败不影响业务
            log.warn("写入操作日志失败: {}", ex.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
        }
        return request.getRemoteAddr();
    }

    /** 过滤掉容器对象与大对象，避免序列化报错或日志爆长 */
    private String toJson(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        List<Object> safe = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            if (arg instanceof ServletRequest || arg instanceof ServletResponse
                    || arg instanceof MultipartFile) {
                continue;
            }
            safe.add(arg);
        }
        if (safe.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(safe.size() == 1 ? safe.get(0) : safe);
        } catch (Exception ex) {
            return String.valueOf(safe);
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}