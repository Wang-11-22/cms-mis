package com.lab.cms.auth.login.service;

import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.auth.login.dto.LoginDTO;
import com.lab.cms.auth.login.dto.RegisterDTO;

/**
 * 认证服务：注册、登录。
 * <p>本层只负责凭据校验与用户快照组装，不接触 HttpSession，
 * 会话的建立与销毁由 Controller 完成，便于单元测试。</p>
 */
public interface AuthService {

    /**
     * 注册新用户，默认赋予 EDITOR 角色。
     *
     * @param dto 注册参数
     * @return 新用户 ID
     * @throws com.lab.cms.common.BusinessException 用户名已存在时抛出 409
     */
    Long register(RegisterDTO dto);

    /**
     * 校验账号密码并组装会话用户。
     *
     * @param dto      登录参数
     * @param clientIp 来源 IP，用于失败锁定计数
     * @return 含权限集合的会话用户快照
     * @throws com.lab.cms.common.BusinessException 账号或密码错误、账号被禁用、失败次数过多时抛出
     */
    LoginUser authenticate(LoginDTO dto, String clientIp);

    /**
     * 为已登录用户加载完整权限集合（登录与后续刷新共用）。
     *
     * @param userId 用户 ID
     * @return 权限编码集合，无权限时为空集合而非 null
     */
    java.util.Set<String> loadPermissionCodes(Long userId);
}
