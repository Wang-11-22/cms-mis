package com.lab.cms.content.dto;

import lombok.Data;

import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 审核动作入参：携带审核意见。
 * <p>驳回时意见必填（在 Service 校验），通过或下架时可选。
 * 单独建类而非直接用 String 参数：后续若加「审核人备注字段」或
 * 「是否通知作者」等选项，不必再改接口签名。</p>
 */
@Data
public class AuditRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审核意见，驳回时必填 */
    @Size(max = 300, message = "审核意见不能超过 300 个字符")
    private String remark;
}
