package com.lab.cms.auth.login.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.auth.entity.SysPermission;
import com.lab.cms.auth.login.dto.PermissionProfileVO;
import com.lab.cms.auth.login.service.PermissionProfileService;
import com.lab.cms.auth.mapper.SysPermissionMapper;
import com.lab.cms.auth.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 权限档案实现。
 * <p>一次查用户的权限编码，再一次查全部权限点元数据，在内存里完成过滤与分组，
 * 避免「先按角色查权限、再逐个查名称」造成 N+1。</p>
 */
@Service
public class PermissionProfileServiceImpl implements PermissionProfileService {

    private final SysUserMapper userMapper;
    private final SysPermissionMapper permissionMapper;

    public PermissionProfileServiceImpl(SysUserMapper userMapper, SysPermissionMapper permissionMapper) {
        this.userMapper = userMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public PermissionProfileVO loadProfile(Long userId) {
        List<String> codes = userMapper.selectPermCodesByUserId(userId);
        // LinkedHashSet 保持查询顺序，前端遍历权限时不因 HashSet 的散列顺序每次变化
        Set<String> codeSet = codes == null ? new LinkedHashSet<>() : new LinkedHashSet<>(codes);
        if (codeSet.isEmpty()) {
            return PermissionProfileAssembler.assemble(codeSet, java.util.Collections.emptyList());
        }

        // 只取用户实际拥有的权限点，保持 module、id 排序，便于前端稳定渲染
        List<SysPermission> owned = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .in(SysPermission::getPermCode, codeSet)
                        .orderByAsc(SysPermission::getModule)
                        .orderByAsc(SysPermission::getId));

        return PermissionProfileAssembler.assemble(codeSet, owned);
    }
}
