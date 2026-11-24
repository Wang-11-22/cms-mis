package com.lab.cms.auth.login.security;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 登录失败锁定逻辑的单元测试。不依赖 Spring 容器与数据库。
 */
public class LoginAttemptGuardTest {

    @Test
    public void shouldLockAfterMaxFailures() {
        LoginAttemptGuard guard = new LoginAttemptGuard();

        // 前 4 次失败仍可继续尝试
        for (int i = 1; i <= 4; i++) {
            int remain = guard.recordFailure("editor", "127.0.0.1");
            assertEquals("第 " + i + " 次失败后剩余次数不符", 5 - i, remain);
            assertEquals(0L, guard.lockedRemainingMillis("editor", "127.0.0.1"));
        }

        // 第 5 次失败触发锁定
        assertEquals(0, guard.recordFailure("editor", "127.0.0.1"));
        assertTrue("应处于锁定期", guard.lockedRemainingMillis("editor", "127.0.0.1") > 0);
    }

    @Test
    public void successShouldResetCounter() {
        LoginAttemptGuard guard = new LoginAttemptGuard();
        guard.recordFailure("editor", "127.0.0.1");
        guard.recordFailure("editor", "127.0.0.1");
        guard.recordSuccess("editor", "127.0.0.1");

        // 重置后应重新拥有完整次数
        assertEquals(4, guard.recordFailure("editor", "127.0.0.1"));
    }

    @Test
    public void lockIsScopedToUsernameAndIp() {
        LoginAttemptGuard guard = new LoginAttemptGuard();
        for (int i = 0; i < 5; i++) {
            guard.recordFailure("editor", "10.0.0.1");
        }
        assertTrue(guard.lockedRemainingMillis("editor", "10.0.0.1") > 0);
        // 换 IP 不继承同一账号的锁定
        assertEquals(0L, guard.lockedRemainingMillis("editor", "10.0.0.2"));
        // 换账号不继承同一 IP 的锁定
        assertEquals(0L, guard.lockedRemainingMillis("auditor", "10.0.0.1"));
    }

    @Test
    public void usernameCaseShouldNotBypassLock() {
        LoginAttemptGuard guard = new LoginAttemptGuard();
        for (int i = 0; i < 5; i++) {
            guard.recordFailure("Editor", "10.0.0.1");
        }
        // 大小写不同的同一账号应共享锁定
        assertTrue(guard.lockedRemainingMillis("editor", "10.0.0.1") > 0);
    }
}
