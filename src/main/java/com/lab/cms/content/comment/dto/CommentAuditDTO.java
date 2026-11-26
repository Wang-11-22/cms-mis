package com.lab.cms.content.comment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 审核评论入参。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CommentAuditDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 1 通过 / 2 拒绝 */
    @NotNull(message = "审核结果不能为空")
    private Integer status;
}
