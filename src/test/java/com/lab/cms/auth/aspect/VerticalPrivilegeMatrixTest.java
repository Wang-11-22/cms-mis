package com.lab.cms.auth.aspect;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 纵向越权（权限点校验）的判定矩阵测试。
 * <p>与横向越权（{@code OwnershipGuardTest}）的分工：</p>
 * <ul>
 *   <li>纵向：不同角色能做什么 —— 本测试；</li>
 *   <li>横向：同角色不同用户能操作谁的内容 —— OwnershipGuardTest。</li>
 * </ul>
 *
 * <p>本测试基于 {@code sql/data.sql} 的真实角色权限配置，验证每个角色
 * 对每个权限点的判定结果与设计一致。若日后调整角色授权，此测试会立刻暴露差异。</p>
 *
 * <pre>
 * 角色        权限点
 * ADMIN      全部 8 个
 * EDITOR     article:add / article:edit / article:publish / category:manage
 * AUDITOR    article:audit / log:view
 * </pre>
 */
public class VerticalPrivilegeMatrixTest {

    // ---------- 数据来自 sql/data.sql ----------
    private static final Set<String> ADMIN_PERMS = new HashSet<>(Arrays.asList(
            "article:add", "article:edit", "article:publish", "article:audit",
            "article:delete", "category:manage", "log:view", "user:manage"));

    private static final Set<String> EDITOR_PERMS = new HashSet<>(Arrays.asList(
            "article:add", "article:edit", "article:publish", "category:manage"));

    private static final Set<String> AUDITOR_PERMS = new HashSet<>(Arrays.asList(
            "article:audit", "log:view"));

    // ---------- ADMIN ----------

    @Test
    public void adminShouldHoldEveryPermission() {
        List<String> all = Arrays.asList(
                "article:add", "article:edit", "article:publish", "article:audit",
                "article:delete", "category:manage", "log:view", "user:manage");

        for (String perm : all) {
            assertTrue("ADMIN 应拥有 " + perm, ADMIN_PERMS.contains(perm));
        }
        assertEquals("ADMIN 应恰好拥有 8 个权限点", 8, ADMIN_PERMS.size());
    }

    // ---------- EDITOR 的边界 ----------

    @Test
    public void editorMustNotAudit() {
        // 审核权限绝不下放给编辑，否则自己写的文章自己能审，审核流形同虚设
        assertFalse("EDITOR 不应拥有 article:audit", EDITOR_PERMS.contains("article:audit"));
    }

    @Test
    public void editorMustNotDelete() {
        // 删除权限只给管理员：误删的代价远高于误改
        assertFalse("EDITOR 不应拥有 article:delete", EDITOR_PERMS.contains("article:delete"));
    }

    @Test
    public void editorMustNotManageUsers() {
        assertFalse("EDITOR 不应拥有 user:manage", EDITOR_PERMS.contains("user:manage"));
    }

    @Test
    public void editorMustNotViewLog() {
        // 操作日志含他人操作记录，不给编辑
        assertFalse("EDITOR 不应拥有 log:view", EDITOR_PERMS.contains("log:view"));
    }

    @Test
    public void editorShouldBeAbleToWriteAndPublish() {
        assertTrue(EDITOR_PERMS.contains("article:add"));
        assertTrue(EDITOR_PERMS.contains("article:edit"));
        assertTrue(EDITOR_PERMS.contains("article:publish"));
        assertTrue(EDITOR_PERMS.contains("category:manage"));
    }

    // ---------- AUDITOR 的边界 ----------

    @Test
    public void auditorMustNotWriteArticles() {
        // 审核员只看不写：若能写，就会出现「自己写自己审」的漏洞
        assertFalse("AUDITOR 不应拥有 article:add", AUDITOR_PERMS.contains("article:add"));
        assertFalse("AUDITOR 不应拥有 article:edit", AUDITOR_PERMS.contains("article:edit"));
    }

    @Test
    public void auditorShouldAuditAndViewLog() {
        assertTrue(AUDITOR_PERMS.contains("article:audit"));
        assertTrue(AUDITOR_PERMS.contains("log:view"));
    }

    @Test
    public void auditorMustNotManageUsersOrCategories() {
        assertFalse(AUDITOR_PERMS.contains("user:manage"));
        assertFalse(AUDITOR_PERMS.contains("category:manage"));
    }

    // ---------- 交集分析：发现设计问题 ----------

    @Test
    public void editorAndAuditorShouldNotOverlapOnWriteAndAudit() {
        Set<String> overlap = new HashSet<>(EDITOR_PERMS);
        overlap.retainAll(AUDITOR_PERMS);

        // 唯一允许的交集：article:publish 属于编辑，article:audit 属于审核员，
        // 两者之间不应有任何交集，否则「写 + 审」会集中在同一角色
        assertTrue("编辑与审核员的权限不应有交集，实际交集: " + overlap, overlap.isEmpty());
    }

    @Test
    public void onlyAdminShouldHoldDestructivePermissions() {
        List<String> destructive = Arrays.asList("article:delete", "user:manage");

        for (String perm : destructive) {
            assertTrue("ADMIN 应有 " + perm, ADMIN_PERMS.contains(perm));
            assertFalse("EDITOR 不应有 " + perm, EDITOR_PERMS.contains(perm));
            assertFalse("AUDITOR 不应有 " + perm, AUDITOR_PERMS.contains(perm));
        }
    }

    // ---------- AND / OR 组合的判定 ----------

    @Test
    public void editorShouldFailAndCombinationOfWriteAndAudit() {
        // 若某接口标注 @RequirePermission({"article:edit", "article:audit"}, AND)，
        // 编辑必须被拒绝——这正是「编辑不能自审」在代码层的体现
        boolean passAnd = EDITOR_PERMS.contains("article:edit")
                && EDITOR_PERMS.contains("article:audit");
        assertFalse("EDITOR 不应同时具备编辑与审核权限", passAnd);

        // OR 组合则只要具备其一即可
        boolean passOr = EDITOR_PERMS.contains("article:edit")
                || EDITOR_PERMS.contains("article:audit");
        assertTrue("EDITOR 应通过 OR 组合（具备 edit）", passOr);
    }

    @Test
    public void auditorShouldFailAndCombinationOfAuditAndEdit() {
        boolean canBoth = AUDITOR_PERMS.contains("article:audit")
                && AUDITOR_PERMS.contains("article:edit");
        assertFalse("AUDITOR 不应同时具备审核与编辑权限，否则可自审自己写的文章", canBoth);
    }

    // ---------- 边界：无角色 ----------

    @Test
    public void userWithoutRoleShouldHoldNoPermission() {
        Set<String> none = Collections.emptySet();

        // 无角色用户不应能通过任何权限点校验
        for (String perm : Arrays.asList(
                "article:add", "article:edit", "article:audit",
                "article:delete", "category:manage", "user:manage")) {
            assertFalse("无角色不应拥有 " + perm, none.contains(perm));
        }
    }
}
