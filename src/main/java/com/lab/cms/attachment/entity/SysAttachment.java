package com.lab.cms.attachment.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 附件（对应 sys_attachment）。
 * <p>磁盘只存 UUID 文件名，原名仅入库，避免中文/特殊字符与路径穿越问题。</p>
 */
@Data
@TableName("sys_attachment")
public class SysAttachment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 上传时的原始文件名 */
    private String originName;

    /** 磁盘上的文件名（UUID.ext） */
    private String storeName;

    /** 相对路径：2026/11/29/uuid.png */
    private String filePath;

    /** 小写扩展名，不含点 */
    private String ext;

    private Long fileSize;

    private String contentType;

    /** 业务类型：article / user / attachment-demo */
    private String bizType;

    private Long bizId;

    private Long uploaderId;

    /** 1 正常 / 0 已删除 */
    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}