package com.lab.cms.auth.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户实体，对应 sys_user 表。
 * <p>password 与 salt 不参与 JSON 序列化，避免接口误返回。</p>
 */
@Data
@TableName("sys_user")
public class SysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 登录名，唯一 */
    private String username;

    /** SHA-256(salt + 明文) 的十六进制，禁止明文 */
    @JsonIgnore
    private String password;

    /** 密码盐 */
    @JsonIgnore
    private String salt;

    private String realName;

    private String email;

    private String phone;

    /** 1 启用 / 0 禁用 */
    private Integer status;

    /** 逻辑删除：0 正常 / 非 0 已删除（值为 id）；@TableLogic 让查询自动追加 deleted = 0 */
    @TableLogic
    private Integer deleted;

    private LocalDateTime lastLoginTime;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}