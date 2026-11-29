package com.lab.cms.log.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志（对应 sys_oper_log）。
 * <p>由 {@code OperLogAspect} 在标注了 {@code @OperLog} 的方法执行后写入，
 * 记录“谁、在哪个模块、做了什么、耗时多少、成功与否”。</p>
 */
@Data
@TableName("sys_oper_log")
public class SysOperLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 操作人 ID，未登录时为空 */
    private Long userId;

    /** 操作人账号，未登录记为 anonymous */
    private String username;

    /** 模块：用户管理 / 内容管理 / 认证 … */
    private String module;

    /** 操作：新增用户 / 审核通过 … */
    private String operation;

    /** 方法签名：类名#方法名 */
    private String method;

    /** 请求地址 */
    private String requestUri;

    /** 请求参数（JSON，超长截断） */
    private String params;

    /** 客户端 IP */
    private String ip;

    /** 耗时（毫秒） */
    private Long costMs;

    /** 1 成功 / 0 失败 */
    private Integer success;

    /** 失败时的异常信息（截断） */
    private String errorMsg;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}