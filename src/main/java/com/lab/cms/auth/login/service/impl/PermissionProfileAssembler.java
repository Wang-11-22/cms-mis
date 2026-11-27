package com.lab.cms.auth.login.service.impl;

import com.lab.cms.auth.entity.SysPermission;
import com.lab.cms.auth.login.dto.PermissionProfileVO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 权限档案的组装逻辑：把权限点列表按模块分组。
 * <p>抽成独立类的原因：这段逻辑不依赖数据库，但原先埋在有 Mapper 依赖的 Service 里，
 * 而相关 Mapper 都继承 {@code BaseMapper} 的几十个抽象方法，
 * 在测试里伪造它们噪音远大于断言本身。</p>
 * <p>与前端联调的约定：</p>
 * <ul>
 *   <li>{@code codes} 是扁平集合，供前端 {@code hasPerm('article:audit')} 判断；</li>
 *   <li>{@code modules} 是按模块分组的树，供菜单渲染；</li>
 *   <li>两者为空时返回空集合/空列表而非 null，前端可直接遍历。</li>
 * </ul>
 */
final class PermissionProfileAssembler {

    private PermissionProfileAssembler() {
    }

    /**
     * 构建权限档案。
     *
     * @param codes            用户拥有的权限编码
     * @param permissionDetail 已按 module、id 排好序的权限点明细；只应含用户拥有的
     * @return 权限档案
     */
    static PermissionProfileVO assemble(Set<String> codes, List<SysPermission> permissionDetail) {
        PermissionProfileVO vo = new PermissionProfileVO();
        vo.setCodes(codes == null ? new java.util.LinkedHashSet<>() : codes);
        vo.setModules(new ArrayList<>());
        if (permissionDetail == null || permissionDetail.isEmpty()) {
            return vo;
        }

        // LinkedHashMap 保持传入顺序：Mapper 已按 module、id 排序，分组后模块顺序稳定，
        // 前端渲染菜单不会每次刷新都换位置
        Map<String, List<PermissionProfileVO.PermissionItem>> grouped = new LinkedHashMap<>();
        for (SysPermission perm : permissionDetail) {
            if (perm == null) {
                continue;
            }
            String module = perm.getModule() == null ? "其他" : perm.getModule();
            PermissionProfileVO.PermissionItem item = new PermissionProfileVO.PermissionItem();
            item.setPermCode(perm.getPermCode());
            item.setPermName(perm.getPermName());
            grouped.computeIfAbsent(module, k -> new ArrayList<>()).add(item);
        }

        List<PermissionProfileVO.ModuleGroup> modules = new ArrayList<>(grouped.size());
        for (Map.Entry<String, List<PermissionProfileVO.PermissionItem>> entry : grouped.entrySet()) {
            PermissionProfileVO.ModuleGroup group = new PermissionProfileVO.ModuleGroup();
            group.setModule(entry.getKey());
            group.setPermissions(entry.getValue());
            modules.add(group);
        }
        vo.setModules(modules);
        return vo;
    }
}
