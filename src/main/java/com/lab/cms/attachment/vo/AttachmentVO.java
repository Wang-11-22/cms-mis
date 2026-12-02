package com.lab.cms.attachment.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 附件返回结构：不暴露磁盘路径，只给访问 URL */
@Data
public class AttachmentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String originName;
    private String ext;
    private Long fileSize;
    private String contentType;
    private String bizType;
    private Long bizId;
    private LocalDateTime createTime;

    /** 前端可直接使用的访问地址 */
    private String url;
}