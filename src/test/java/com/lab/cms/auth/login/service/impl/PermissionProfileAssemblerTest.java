package com.lab.cms.auth.login.service.impl;

import com.lab.cms.auth.entity.SysPermission;
import com.lab.cms.auth.login.dto.PermissionProfileVO;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 权限档案组装逻辑的单元测试。
 * <p>这是与前端联调前唯一的验证手段：前端菜单渲染依赖返回结构，
 * 而项目无 Mockito 依赖，故把组装逻辑抽成纯函数 {@link PermissionProfileAssembler} 直接测。</p>
 *
 * <p>联调契约（前端依赖以下保证）：</p>
 * <ul>
 *   <li>{@code codes} 与 {@code modules} 永不为 null；</li>
 *   <li>模块顺序稳定（同一数据多次组装结果一致），菜单不会每次刷新换位置；</li>
 *   <li>只返回用户实际拥有的权限点。</li>
 * </ul>
 */
public class PermissionProfileAssemblerTest {

    @Test
    public void shouldGroupPermissionsByModule() {
        Set<String> codes = new LinkedHashSet<>(Arrays.asList(
                "article:audit", "category:manage", "log:view"));
        List<SysPermission> perms = Arrays.asList(
                perm("article:audit", "审核文章", "内容管理"),
                perm("category:manage", "分类管理", "内容管理"),
                perm("log:view", "日志查看", "系统管理"));

        PermissionProfileVO vo = PermissionProfileAssembler.assemble(codes, perms);

        assertEquals("codes 应为 3 个", 3, vo.getCodes().size());
        assertTrue(vo.getCodes().contains("article:audit"));

        assertEquals("应分为 2 个模块", 2, vo.getModules().size());
        assertEquals("内容管理", vo.getModules().get(0).getModule());
        assertEquals("内容管理应有 2 个权限点", 2, vo.getModules().get(0).getPermissions().size());
        assertEquals("系统管理", vo.getModules().get(1).getModule());
        assertEquals("系统管理应有 1 个权限点", 1, vo.getModules().get(1).getPermissions().size());
    }

    @Test
    public void permissionItemShouldCarryCodeAndName() {
        Set<String> codes = new LinkedHashSet<>(Collections.singletonList("article:audit"));
        List<SysPermission> perms = Collections.singletonList(
                perm("article:audit", "审核文章", "内容管理"));

        PermissionProfileVO vo = PermissionProfileAssembler.assemble(codes, perms);
        PermissionProfileVO.PermissionItem item = vo.getModules().get(0).getPermissions().get(0);

        assertEquals("article:audit", item.getPermCode());
        assertEquals("审核文章", item.getPermName());
    }

    @Test
    public void emptyCodesShouldYieldEmptyProfileNotNull() {
        PermissionProfileVO vo = PermissionProfileAssembler.assemble(
                new LinkedHashSet<>(), Collections.emptyList());

        assertNotNull("codes 不能为 null", vo.getCodes());
        assertTrue("无权限时 codes 应为空集合", vo.getCodes().isEmpty());
        assertNotNull("modules 不能为 null", vo.getModules());
        assertTrue("无权限时 modules 应为空列表", vo.getModules().isEmpty());
    }

    @Test
    public void nullInputsShouldNotThrow() {
        PermissionProfileVO vo = PermissionProfileAssembler.assemble(null, null);

        assertNotNull("null 入参时 codes 仍需返回空集合", vo.getCodes());
        assertNotNull("null 入参时 modules 仍需返回空列表", vo.getModules());
        assertTrue(vo.getModules().isEmpty());
    }

    @Test
    public void moduleOrderShouldBeStable() {
        Set<String> codes = new LinkedHashSet<>(Arrays.asList("log:view", "article:audit"));
        List<SysPermission> perms = Arrays.asList(
                perm("article:audit", "审核文章", "内容管理"),
                perm("log:view", "日志查看", "系统管理"));

        PermissionProfileVO first = PermissionProfileAssembler.assemble(codes, perms);
        PermissionProfileVO second = PermissionProfileAssembler.assemble(codes, perms);

        assertEquals("两次组装模块数应一致", first.getModules().size(), second.getModules().size());
        for (int i = 0; i < first.getModules().size(); i++) {
            assertEquals("第 " + i + " 个模块名应稳定",
                    first.getModules().get(i).getModule(),
                    second.getModules().get(i).getModule());
        }
        // 顺序应与传入的权限点顺序一致（Mapper 已按 module 排序）
        assertEquals("内容管理", first.getModules().get(0).getModule());
        assertEquals("系统管理", first.getModules().get(1).getModule());
    }

    @Test
    public void nullModuleShouldFallBackToOther() {
        Set<String> codes = new LinkedHashSet<>(Collections.singletonList("x:y"));
        List<SysPermission> perms = Collections.singletonList(perm("x:y", "某权限", null));

        PermissionProfileVO vo = PermissionProfileAssembler.assemble(codes, perms);

        // 模块名为空时归入「其他」，避免前端渲染出空白分组标题
        assertEquals("其他", vo.getModules().get(0).getModule());
    }

    @Test
    public void nullElementInListShouldBeSkipped() {
        Set<String> codes = new LinkedHashSet<>(Collections.singletonList("article:audit"));
        List<SysPermission> perms = new ArrayList<>();
        perms.add(null);
        perms.add(perm("article:audit", "审核文章", "内容管理"));

        PermissionProfileVO vo = PermissionProfileAssembler.assemble(codes, perms);

        assertEquals("应只有 1 个模块", 1, vo.getModules().size());
        assertEquals("权限点应只保留有效的那条", 1,
                vo.getModules().get(0).getPermissions().size());
    }

    @Test
    public void codesShouldBeReturnedAsIs() {
        Set<String> codes = new LinkedHashSet<>(Arrays.asList("a", "b", "c"));

        PermissionProfileVO vo = PermissionProfileAssembler.assemble(
                codes, Collections.emptyList());

        // codes 与 modules 相互独立：即使查不到权限点明细，codes 也要原样返回，
        // 否则前端 hasPerm 判断会全部失效
        assertEquals(3, vo.getCodes().size());
        assertTrue(vo.getModules().isEmpty());
    }

    @Test
    public void hugePermissionSetShouldGroupCorrectly() {
        Set<String> codes = new LinkedHashSet<>();
        List<SysPermission> perms = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            String code = "p:" + i;
            codes.add(code);
            perms.add(perm(code, "权限" + i, i % 2 == 0 ? "模块A" : "模块B"));
        }

        PermissionProfileVO vo = PermissionProfileAssembler.assemble(codes, perms);

        assertEquals(2, vo.getModules().size());
        int total = vo.getModules().stream().mapToInt(g -> g.getPermissions().size()).sum();
        assertEquals("分组后总数应等于输入条数", 200, total);
    }

    /* ---------- helper ---------- */

    private static SysPermission perm(String code, String name, String module) {
        SysPermission p = new SysPermission();
        p.setPermCode(code);
        p.setPermName(name);
        p.setModule(module);
        return p;
    }
}
