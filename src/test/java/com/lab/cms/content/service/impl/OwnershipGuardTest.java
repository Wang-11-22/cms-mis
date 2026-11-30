package com.lab.cms.content.service.impl;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 横向越权判定（归属校验）的单元测试。
 * <p>为什么这个测试重要：编辑角色都持有 {@code article:edit} 权限点，
 * 若只靠 AOP 权限切面而不校验归属，任何一个编辑都能改别人写的文章。
 * 本测试穷举「操作人 × 资源所有者 × 角色」的组合，确保边界不漏。</p>
 */
public class OwnershipGuardTest {

    private static final Long AUTHOR_ID = 2L;
    private static final Long OTHER_ID = 3L;
    private static final Long ADMIN_ID = 1L;

    // ---------- 本人操作 ----------

    @Test
    public void authorShouldModifyOwnResource() {
        // 作者改自己的文章，不论什么角色都应放行
        OwnershipGuard.ensureCanModify(AUTHOR_ID, AUTHOR_ID, Collections.singletonList("EDITOR"));
        OwnershipGuard.ensureCanModify(AUTHOR_ID, AUTHOR_ID, Collections.emptyList());
        OwnershipGuard.ensureCanModify(AUTHOR_ID, AUTHOR_ID, null);
    }

    // ---------- 管理员跨作者 ----------

    @Test
    public void adminShouldModifyOthersResource() {
        OwnershipGuard.ensureCanModify(AUTHOR_ID, ADMIN_ID, Collections.singletonList("ADMIN"));
    }

    @Test
    public void adminAmongMultipleRolesShouldPass() {
        // 一人多角色时只要含 ADMIN 即可
        List<String> roles = Arrays.asList("EDITOR", "ADMIN", "AUDITOR");
        OwnershipGuard.ensureCanModify(AUTHOR_ID, ADMIN_ID, roles);
    }

    @Test
    public void adminRoleMatchShouldBeExact() {
        // 角色编码区分大小写，admin / Administrator 都不应被当作管理员
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID, Collections.singletonList("admin"));
            fail("小写 admin 不应被识别为管理员");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }

        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID,
                    Collections.singletonList("ADMINISTRATOR"));
            fail("ADMINISTRATOR 不应被识别为 ADMIN");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    // ---------- 非本人的普通用户 ----------

    @Test
    public void editorShouldNotModifyOthersResource() {
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID, Collections.singletonList("EDITOR"));
            fail("编辑不应能改别人的文章");
        } catch (BusinessException ex) {
            assertEquals("应为 403 而非其他错误", ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    @Test
    public void auditorShouldNotModifyOthersResource() {
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID, Collections.singletonList("AUDITOR"));
            fail("审核员不应能改别人的文章");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    // ---------- 未登录 ----------

    @Test
    public void nullOperatorShouldThrow401() {
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, null, Collections.singletonList("ADMIN"));
            fail("未登录应抛 401");
        } catch (BusinessException ex) {
            assertEquals("未登录应为 401 而非 403", ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        }
    }

    @Test
    public void nullOperatorShouldThrow401EvenForAdminRoles() {
        // 防御性：即使角色集合里有 ADMIN，操作人为空也必须拒绝
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, null, Collections.singletonList("ADMIN"));
            fail("操作人为空时角色信息不可信");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        }
    }

    // ---------- 角色集合的边界 ----------

    @Test
    public void emptyRolesShouldNotBeTreatedAsAdmin() {
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID, Collections.emptyList());
            fail("无角色不应被当作管理员");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    @Test
    public void nullRolesShouldNotBeTreatedAsAdmin() {
        // 角色查询异常返回 null 时按非管理员处理：宁可多拦一次，不能放过
        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID, null);
            fail("null 角色集合不应被当作管理员");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    @Test
    public void rolesContainingNullShouldNotThrow() {
        // 角色集合里混入 null（数据异常）时不能抛空指针
        HashSet<String> roles = new HashSet<>();
        roles.add(null);
        roles.add("EDITOR");

        try {
            OwnershipGuard.ensureCanModify(AUTHOR_ID, OTHER_ID, roles);
            fail("编辑不应能改别人的文章");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    // ---------- 资源所有者为空 ----------

    @Test
    public void nullResourceOwnerShouldRejectNonAdmin() {
        // 历史数据里 author_id 为空时，普通人不能借机改
        try {
            OwnershipGuard.ensureCanModify(null, OTHER_ID, Collections.singletonList("EDITOR"));
            fail("资源无主时普通人不应能操作");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    @Test
    public void nullResourceOwnerShouldAllowAdmin() {
        // 无主文章由管理员接管处理
        OwnershipGuard.ensureCanModify(null, ADMIN_ID, Collections.singletonList("ADMIN"));
    }

    // ---------- isAdmin 单独验证 ----------

    @Test
    public void isAdminShouldDetectPresence() {
        assertTrue(OwnershipGuard.isAdmin(Collections.singletonList("ADMIN")));
        assertTrue(OwnershipGuard.isAdmin(Arrays.asList("EDITOR", "ADMIN")));
        assertFalse(OwnershipGuard.isAdmin(Collections.singletonList("EDITOR")));
        assertFalse(OwnershipGuard.isAdmin(Collections.emptyList()));
        assertFalse(OwnershipGuard.isAdmin(null));
    }
}
