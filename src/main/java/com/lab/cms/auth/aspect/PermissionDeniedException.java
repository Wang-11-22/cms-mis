package com.lab.cms.auth.aspect;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;

import java.util.Arrays;
import java.util.List;

/**
 * 权限不足异常：携带缺失的权限编码与接口信息。
 * <p>相比直接用 {@link BusinessException}(FORBIDDEN)，本异常让前端能回答
 * 「为什么点不动这个按钮」，便于联调和写测试用例；对用户仍展示通用提示，
 * 权限编码只用于日志与开发期排查。</p>
 * <p>继承 BusinessException，全局异常处理器无需改动即可统一转换成
 * code=403 的 {@link com.lab.cms.common.Result}。</p>
 */
public class PermissionDeniedException extends BusinessException {

    private static final long serialVersionUID = 1L;

    /** 用户缺少的权限编码 */
    private final transient List<String> missingPermissions;

    /** 目标接口，如 ArticleController.audit */
    private final String target;

    public PermissionDeniedException(String[] requiredCodes, String target) {
        super(ErrorCode.FORBIDDEN);
        this.missingPermissions = Arrays.asList(requiredCodes.clone());
        this.target = target;
    }

    public List<String> getMissingPermissions() {
        return missingPermissions;
    }

    public String getTarget() {
        return target;
    }
}
