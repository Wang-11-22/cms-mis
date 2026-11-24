package com.lab.cms.auth.aspect;

import com.lab.cms.auth.login.LoginUser;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 权限切面的权限判定逻辑单元测试。
 * <p>不启动容器：直接构造切面、伪造请求上下文与登录用户，
 * 通过调用受保护的目标方法验证放行与拒绝。</p>
 */
public class PermissionAspectTest {

    private PermissionAspect aspect;

    /** 切面操作的真实对象，用于验证方法是否被执行 */
    private Target target;

    @Before
    public void setUp() {
        aspect = new PermissionAspect();
        target = new Target();
    }

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    /** 模拟一个标注 @RequirePermission 的受保护方法 */
    private static class Target {
        private boolean invoked;

        @RequirePermission("article:audit")
        public String audit() {
            invoked = true;
            return "audited";
        }

        @RequirePermission(value = {"article:add", "article:edit"}, logical = RequirePermission.Logical.OR)
        public String editOrAdd() {
            invoked = true;
            return "ok";
        }

        @RequirePermission(value = {"article:add", "article:edit"}, logical = RequirePermission.Logical.AND)
        public String editAndAdd() {
            invoked = true;
            return "ok";
        }

        @RequirePermission
        public String loginOnly() {
            invoked = true;
            return "ok";
        }
    }

    // ---------- 工具方法 ----------

    private void loginWith(String... permissions) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setUsername("editor");
        Set<String> codes = permissions.length == 0 ? Collections.emptySet() : Set.of(permissions);
        user.setPermissionCodes(codes);
        session.setAttribute(LoginUser.SESSION_KEY, user);

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private static ProceedingJoinPointStub stub(String methodName) throws Exception {
        return new ProceedingJoinPointStub(
                Target.class.getMethod(methodName),
                new Target());
    }

    // ---------- 用例 ----------

    @Test
    public void shouldRejectWhenNotLoggedIn() throws Throwable {
        // 不放任何登录信息
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest()));

        ProceedingJoinPointStub pjp = stub("audit");
        try {
            aspect.checkPermission(pjp);
            fail("未登录必须拒绝");
        } catch (com.lab.cms.common.BusinessException ex) {
            assertEquals(401, ex.getCode());
            assertFalse("被拒绝时不应执行目标方法", pjp.proceeded);
        }
    }

    @Test
    public void shouldRejectWhenPermissionMissing() throws Throwable {
        loginWith("article:add");

        ProceedingJoinPointStub pjp = stub("audit");
        try {
            aspect.checkPermission(pjp);
            fail("缺少权限必须拒绝");
        } catch (PermissionDeniedException ex) {
            assertEquals(403, ex.getCode());
            assertEquals(Collections.singletonList("article:audit"), ex.getMissingPermissions());
            assertTrue("target 应含类名与方法名", ex.getTarget().contains("audit"));
            assertFalse(pjp.proceeded);
        }
    }

    @Test
    public void shouldAllowWhenPermissionPresent() throws Throwable {
        loginWith("article:audit");

        ProceedingJoinPointStub pjp = stub("audit");
        Object result = aspect.checkPermission(pjp);

        assertEquals("audited", result);
        assertTrue(pjp.proceeded);
    }

    @Test
    public void orLogicalShouldPassWithAnyOne() throws Throwable {
        loginWith("article:edit");

        ProceedingJoinPointStub pjp = stub("editOrAdd");
        aspect.checkPermission(pjp);

        assertTrue("OR 组合只要具备其一即可", pjp.proceeded);
    }

    @Test
    public void andLogicalShouldRejectWhenAnyMissing() throws Throwable {
        loginWith("article:edit");

        ProceedingJoinPointStub pjp = stub("editAndAdd");
        try {
            aspect.checkPermission(pjp);
            fail("AND 组合缺一项必须拒绝");
        } catch (PermissionDeniedException ex) {
            assertEquals(403, ex.getCode());
            assertFalse(pjp.proceeded);
        }
    }

    @Test
    public void emptyAnnotationMeansLoginOnly() throws Throwable {
        // 未登录已由 shouldRejectWhenNotLoggedIn 覆盖，这里验证有权限即可通过
        loginWith("nothing:relevant");

        ProceedingJoinPointStub pjp = stub("loginOnly");
        aspect.checkPermission(pjp);

        assertTrue("未声明权限点时只要求登录", pjp.proceeded);
    }

    @Test
    public void emptyPermissionSetShouldReject() throws Throwable {
        loginWith();  // 已登录但无任何权限

        ProceedingJoinPointStub pjp = stub("audit");
        try {
            aspect.checkPermission(pjp);
            fail("无任何权限时必须拒绝");
        } catch (PermissionDeniedException ex) {
            assertEquals(403, ex.getCode());
        }
    }
}
