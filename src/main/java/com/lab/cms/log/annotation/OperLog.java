package com.lab.cms.log.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在 Controller 方法上，表示该操作需要写入操作日志。
 * <p>只记录“写操作”；查询接口一般不加，避免日志表被高频读请求淹没。</p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperLog {

    /** 模块名，如“用户管理” */
    String module();

    /** 操作名，如“新增用户” */
    String operation();

    /** 是否记录请求参数（默认记录，敏感接口可关掉） */
    boolean recordParams() default true;
}