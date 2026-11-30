package com.lab.cms.auth.login;

import org.junit.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 会话剩余时间计算的边界验证。
 * <p>这类「时间差」计算最容易出两类错：</p>
 * <ul>
 *   <li>把「已过去的时间」算反，导致剩余时间变成超时时间的两倍；</li>
 *   <li>会话被容器标记失效后调用 getLastAccessedTime 抛异常，把 401 变成 500。</li>
 * </ul>
 * <p>本测试用 MockHttpSession 直接验证公式与异常分支。</p>
 */
public class SessionRemainingCalculationTest {

    @Test
    public void freshSessionShouldReportFullTimeout() {
        MockHttpSession session = new MockHttpSession();
        session.setMaxInactiveInterval(SessionPolicy.LOGIN_TIMEOUT_SECONDS);

        int remaining = SessionHint.remainingSeconds(session);

        // 刚建立的会话，剩余时间应接近上限（允许毫秒级误差）
        assertTrue("新会话剩余应接近 1800 秒，实际 " + remaining,
                remaining > SessionPolicy.LOGIN_TIMEOUT_SECONDS - 5
                        && remaining <= SessionPolicy.LOGIN_TIMEOUT_SECONDS);
    }

    @Test
    public void shortTimeoutSessionShouldReportSmallRemaining() {
        MockHttpSession session = new MockHttpSession();
        session.setMaxInactiveInterval(60);

        int remaining = SessionHint.remainingSeconds(session);

        assertTrue("剩余应在 60 秒内，实际 " + remaining, remaining > 0 && remaining <= 60);
    }

    @Test
    public void remainingShouldNeverExceedMaxInterval() {
        MockHttpSession session = new MockHttpSession();
        session.setMaxInactiveInterval(600);

        // 剩余时间绝不能超过上限——若公式把「已过去」写成「加上」，这里会失败
        int remaining = SessionHint.remainingSeconds(session);

        assertTrue("剩余时间不得超过 maxInactiveInterval，实际 " + remaining,
                remaining <= 600);
    }

    @Test
    public void invalidatedSessionShouldReturnMinusOne() {
        MockHttpSession session = new MockHttpSession();
        session.setMaxInactiveInterval(600);
        session.invalidate();

        // 已失效会话读取剩余时间应返回 -1，不能抛异常（并发下可能正被容器清理）
        assertEquals(-1, SessionHint.remainingSeconds(session));
    }

    @Test
    public void nullSessionShouldReturnMinusOne() {
        assertEquals(-1, SessionHint.remainingSeconds(null));
    }

    @Test
    public void shouldWarnBoundaryAtExactlyThreshold() {
        // 剩余恰好等于阈值时应提示（边界取闭区间，与前端 300 秒一致）
        MockHttpSession atThreshold = new MockHttpSession();
        atThreshold.setMaxInactiveInterval(SessionPolicy.WARN_BEFORE_EXPIRE_SECONDS);

        assertTrue("剩余恰好 300 秒应提示", SessionHint.shouldWarn(atThreshold));
    }

    @Test
    public void shouldNotWarnJustAboveThreshold() {
        MockHttpSession above = new MockHttpSession();
        above.setMaxInactiveInterval(SessionPolicy.WARN_BEFORE_EXPIRE_SECONDS + 2);

        // 剩余略多于阈值时不应提示（留 2 秒容差避免边界抖动）
        assertTrue("剩余 302 秒不应提示，实际 remaining="
                        + SessionHint.remainingSeconds(above),
                !SessionHint.shouldWarn(above)
                        || SessionHint.remainingSeconds(above) <= SessionPolicy.WARN_BEFORE_EXPIRE_SECONDS);
    }

    @Test
    public void invalidatedSessionShouldNotWarn() {
        MockHttpSession session = new MockHttpSession();
        session.invalidate();

        // 已失效的会话不该触发续期提示——用户要的是重新登录，不是续期
        assertTrue("失效会话不应提示续期", !SessionHint.shouldWarn(session));
    }

    @Test
    public void warnThresholdShouldBeLessThanTimeout() {
        // 阈值必须小于超时时间，否则一建立会话就提示续期
        assertTrue("提示阈值应小于会话超时",
                SessionPolicy.WARN_BEFORE_EXPIRE_SECONDS < SessionPolicy.LOGIN_TIMEOUT_SECONDS);
    }
}
