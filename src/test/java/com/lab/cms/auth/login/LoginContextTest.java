package com.lab.cms.auth.login;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

/**
 * 登录上下文单元测试：只验证 session 读写与异常分支，不启动 Spring 容器。
 * <p>覆盖点：</p>
 * <ol>
 *   <li>写入后能按同一 session 读出；</li>
 *   <li>没有 session 时返回 null（未登录）；</li>
 *   <li>clear 后读不到；</li>
 *   <li>require 在未登录时抛 401 业务异常。</li>
 * </ol>
 */
public class LoginContextTest {

    private LoginUser sampleUser() {
        LoginUser user = new LoginUser();
        user.setUserId(1L);
        user.setUsername("admin");
        user.setRealName("系统管理员");
        user.setRoleCode("ADMIN");
        user.setRoleName("管理员");
        Set<String> perms = new HashSet<>();
        perms.add("user:manage");
        perms.add("article:audit");
        user.setPermissionCodes(perms);
        return user;
    }

    @Test
    public void putThenGetReturnsSameUser() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        LoginUser user = sampleUser();
        LoginContext.put(session, user);

        LoginUser loaded = LoginContext.get(request);
        assertNotNull(loaded);
        assertSame(user, loaded);
        assertEquals("admin", loaded.getUsername());
        assertEquals(2, loaded.getPermissionCodes().size());
    }

    @Test
    public void getWithoutSessionReturnsNull() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertNull(LoginContext.get(request));
    }

    @Test
    public void clearRemovesLoginState() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        LoginContext.put(session, sampleUser());
        LoginContext.clear(session);

        assertNull(LoginContext.get(request));
    }

    @Test
    public void clearWithNullSessionIsNoop() {
        LoginContext.clear(null);
    }

    @Test
    public void requireThrowsUnauthorizedWhenNotLoggedIn() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        try {
            LoginContext.require(request);
            fail("未登录时应抛出 BusinessException");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        }
    }
}
