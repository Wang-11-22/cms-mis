package com.lab.cms.auth.login.service;

import com.lab.cms.auth.login.dto.PermissionProfileVO;

/**
 * 权限档案服务：把用户拥有的权限编码组装成前端可用的菜单数据。
 */
public interface PermissionProfileService {

    /**
     * 构建指定用户的权限档案。
     *
     * @param userId 用户 ID
     * @return 权限编码集合 + 按模块分组的权限点；无权限时返回空集合而非 null
     */
    PermissionProfileVO loadProfile(Long userId);
}
