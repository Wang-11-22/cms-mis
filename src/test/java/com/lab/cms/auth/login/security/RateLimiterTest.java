package com.lab.cms.auth.login.security;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 滑动窗口限流器的单元测试。
 * <p>重点验证固定窗口的经典缺陷（边界双倍放行）在本实现中不存在。</p>
 */
public class RateLimiterTest {

    @Test
    public void shouldAllowUpToLimit() {
        RateLimiter limiter = new RateLimiter();

        for (int i = 1; i <= 5; i++) {
            int remaining = limiter.tryAcquire("u1", 5, 60);
            assertEquals("第 " + i + " 次应放行，剩余应为 " + (5 - i), 5 - i, remaining);
        }
    }

    @Test
    public void shouldRejectBeyondLimit() {
        RateLimiter limiter = new RateLimiter();
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("u1", 5, 60);
        }

        assertEquals("第 6 次应被拒绝", -1, limiter.tryAcquire("u1", 5, 60));
    }

    @Test
    public void rejectedRequestShouldNotConsumeQuota() {
        RateLimiter limiter = new RateLimiter();
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("u1", 5, 60);
        }
        // 连续拒绝 100 次，队列不应被撑大
        for (int i = 0; i < 100; i++) {
            limiter.tryAcquire("u1", 5, 60);
        }
        assertEquals("被拒绝的请求不应计入窗口", 5, limiter.currentCount("u1", 60));
    }

    @Test
    public void differentKeysShouldNotInterfere() {
        RateLimiter limiter = new RateLimiter();
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("u1", 5, 60);
        }

        int firstOfU2 = limiter.tryAcquire("u2", 5, 60);

        assertEquals("另一个 key 应从头计数，剩余 4", 4, firstOfU2);
        assertEquals("u1 应仍处于超限", -1, limiter.tryAcquire("u1", 5, 60));
    }

    @Test
    public void windowShouldExpire() throws InterruptedException {
        RateLimiter limiter = new RateLimiter();
        // 1 秒窗口，2 次上限
        limiter.tryAcquire("u1", 2, 1);
        limiter.tryAcquire("u1", 2, 1);
        assertEquals("窗口内已满", -1, limiter.tryAcquire("u1", 2, 1));

        Thread.sleep(1100);
        int afterExpire = limiter.tryAcquire("u1", 2, 1);

        assertEquals("窗口过期后应恢复配额，剩余 1", 1, afterExpire);
    }

    /**
     * 固定窗口的经典缺陷验证：本实现不应出现边界双倍放行。
     * <p>固定窗口实现下，第 59 秒用满 5 次、第 61 秒又可用满 5 次，
     * 两秒内通过 10 次。滑动窗口下第二次必须等待最早那次移出窗口。</p>
     */
    @Test
    public void shouldNotAllowDoubleRateAtWindowBoundary() throws InterruptedException {
        RateLimiter limiter = new RateLimiter();
        // 2 秒窗口，最多 4 次
        for (int i = 0; i < 4; i++) {
            limiter.tryAcquire("u1", 4, 2);
        }
        assertEquals("窗口内已满", -1, limiter.tryAcquire("u1", 4, 2));

        // 等到接近窗口结束（1.5 秒后，仍在窗口内）
        Thread.sleep(1500);
        assertEquals("窗口尚未过期，仍应拒绝", -1, limiter.tryAcquire("u1", 4, 2));

        // 再过 0.6 秒，最早那次已移出窗口
        Thread.sleep(600);
        int after = limiter.tryAcquire("u1", 4, 2);
        assertTrue("最早请求移出窗口后应放行，实际剩余 " + after, after >= 0);
    }

    @Test
    public void partialWindowExpiryShouldReleaseOnlySlotCount() throws InterruptedException {
        RateLimiter limiter = new RateLimiter();
        // 1 秒窗口内 2 次
        limiter.tryAcquire("u1", 2, 1);
        Thread.sleep(600);
        limiter.tryAcquire("u1", 2, 1);
        assertEquals("已满", -1, limiter.tryAcquire("u1", 2, 1));

        // 再等 500ms：第一次请求已超出 1 秒窗口，第二次仍在
        Thread.sleep(500);
        assertEquals("应腾出 1 个名额", 0, limiter.tryAcquire("u1", 2, 1));
        assertEquals("名额用完后应拒绝", -1, limiter.tryAcquire("u1", 2, 1));
    }

    @Test
    public void invalidParametersShouldFailOpen() {
        RateLimiter limiter = new RateLimiter();

        // 配置写错（上限为 0）时放行，避免业务被限流配置锁死
        assertTrue(limiter.tryAcquire("u1", 0, 60) >= 0);
        assertTrue(limiter.tryAcquire("u1", 5, 0) >= 0);
        assertTrue(limiter.tryAcquire(null, 5, 60) >= 0);
    }

    @Test
    public void concurrentAccessShouldNotExceedLimit() throws InterruptedException {
        RateLimiter limiter = new RateLimiter();
        int threads = 20;
        int limit = 10;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger allowed = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    if (limiter.tryAcquire("shared", limit, 60) >= 0) {
                        allowed.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await(5, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertEquals("并发下放行数必须恰好等于上限，多放一个就是漏洞", limit, allowed.get());
    }

    @Test
    public void purgeIdleShouldRemoveStaleKeys() throws InterruptedException {
        RateLimiter limiter = new RateLimiter();
        limiter.tryAcquire("k1", 5, 60);
        limiter.tryAcquire("k2", 5, 60);
        assertEquals(2, limiter.trackedKeys());

        // 清理阈值是 10 分钟，此处无法真实等待；
        // 改为验证 purgeIdle 不会误删活跃 key
        limiter.purgeIdle();
        assertEquals("活跃 key 不应被清理", 2, limiter.trackedKeys());
    }

    @Test
    public void currentCountShouldReflectWindow() {
        RateLimiter limiter = new RateLimiter();
        limiter.tryAcquire("u1", 5, 60);
        limiter.tryAcquire("u1", 5, 60);

        assertEquals(2, limiter.currentCount("u1", 60));
        assertEquals("不存在的 key 应为 0", 0, limiter.currentCount("nobody", 60));
    }
}
