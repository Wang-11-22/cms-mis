package com.lab.cms.auth.login.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.auth.entity.SysPermission;
import com.lab.cms.auth.login.dto.PermissionProfileVO;
import com.lab.cms.auth.login.service.PermissionProfileService;
import com.lab.cms.auth.mapper.SysPermissionMapper;
import com.lab.cms.auth.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
        Set<String> codeSet = codes == null ? new HashSet<>() : new HashSet<>(codes);

        PermissionProfileVO vo = new PermissionProfileVO();
        vo.setCodes(codeSet);
        vo.setModules(new ArrayList<>());
        if (codeSet.isEmpty()) {
            return vo;
        }

        // 只取用户实际拥有的权限点，保持 module、id 排序，便于前端稳定渲染
        List<SysPermission> owned = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .in(SysPermission::getPermCode, codeSet)
                        .orderByAsc(SysPermission::getModule)
                        .orderByAsc(SysPermission::getId));

        Map<String, List<PermissionProfileVO.PermissionItem>> grouped = new LinkedHashMap<>();
        for (SysPermission perm : owned) {
            String module = perm.getModule() == null ? "其他" : perm.getModule();
            PermissionProfileVO.PermissionItem item = new PermissionProfileVO.PermissionItem();
            item.setPermCode(perm.getPermCode());
            item.setPermName(perm.getPermName());
            grouped.computeIfAbsent(module, k -> new ArrayList<>()).add(item);
        }

        List<PermissionProfileVO.ModuleGroup> modules = grouped.entrySet().stream().map(entry -> {
            PermissionProfileVO.ModuleGroup group = new PermissionProfileVO.ModuleGroup();
            group.setModule(entry.getKey());
            group.setPermissions(entry.getValue());
            return group;
        }).collect(Collectors.toList());
        vo.setModules(modules);
        return vo;
    }
}
