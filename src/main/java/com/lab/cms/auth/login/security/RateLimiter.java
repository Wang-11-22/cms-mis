package com.lab.cms.auth.login.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 限流器：基于滑动窗口的请求计数。
 *
 * <p><b>为什么用滑动窗口而不是固定窗口</b>：固定窗口（如「每分钟重置一次计数」）
 * 在窗口边界会放行近乎两倍的请求——第 59 秒用满 10 次，第 61 秒又用满 10 次，
 * 两秒内实际通过 20 次，远超预期。滑动窗口记录每次请求的时间戳，
 * 判定时只看「最近 N 秒内有多少次」，不存在这个漏洞。</p>
 *
 * <p><b>代价</b>：每个被限流的 key 需保存时间戳队列，内存占用与 QPS 成正比。
 * 本项目场景（单机、接口量小）完全够用；若 QPS 上万，应改用令牌桶配合
 * Redis 的实现，本类的对外接口（{@link #tryAcquire}）可以保持不变。</p>
 *
 * <p><b>单机限制</b>：计数存在本机内存，集群部署时每台实例独立计数，
 * 实际阈值会被放大为「实例数 × 配置值」。与 {@link LoginAttemptGuard} 是同样的约束。</p>
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    /** 清理空闲 key 的间隔：每 N 次调用触发一次，避免每次遍历全部 key */
    private static final int PURGE_EVERY = 500;

    /** 超过该时长没有任何请求的 key 视为空闲，可回收（10 分钟） */
    private static final long IDLE_EXPIRE_MILLIS = 10 * 60 * 1000L;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    private final java.util.concurrent.atomic.AtomicInteger callCounter =
            new java.util.concurrent.atomic.AtomicInteger();

    /**
     * 尝试获取一次通行许可。
     *
     * @param key    计数键（已由调用方拼好维度）
     * @param limit  窗口内允许次数
     * @param window 窗口长度（秒）
     * @return 剩余可用次数；返回 -1 表示已超限，本次应拒绝
     */
    public int tryAcquire(String key, int limit, int windowSeconds) {
        if (key == null || limit <= 0 || windowSeconds <= 0) {
            // 参数非法时放行：限流配置写错不应导致业务不可用
            return limit;
        }
        long now = System.currentTimeMillis();
        long windowMillis = windowSeconds * 1000L;

        Window w = windows.computeIfAbsent(key, k -> new Window());
        synchronized (w) {
            // 丢弃窗口外的旧记录
            while (!w.timestamps.isEmpty() && now - w.timestamps.peekFirst() >= windowMillis) {
                w.timestamps.pollFirst();
            }
            w.lastAccess = now;

            if (w.timestamps.size() >= limit) {
                // 已超限：不记录本次，避免攻击者的高频请求把队列撑大
                long oldest = w.timestamps.peekFirst();
                long retryAfterMillis = windowMillis - (now - oldest);
                log.warn("限流触发: key={}, 窗口内已达 {} 次, 建议 {} 毫秒后重试",
                        key, w.timestamps.size(), Math.max(retryAfterMillis, 0));
                return -1;
            }
            w.timestamps.addLast(now);
            return limit - w.timestamps.size();
        }
    }

    /**
     * 查询某 key 在窗口内的当前请求数，供监控与测试使用。
     */
    public int currentCount(String key, int windowSeconds) {
        Window w = windows.get(key);
        if (w == null) {
            return 0;
        }
        long now = System.currentTimeMillis();
        long windowMillis = windowSeconds * 1000L;
        synchronized (w) {
            while (!w.timestamps.isEmpty() && now - w.timestamps.peekFirst() >= windowMillis) {
                w.timestamps.pollFirst();
            }
            return w.timestamps.size();
        }
    }

    /**
     * 主动清理空闲 key。由 {@link #tryAcquire} 周期性调用，也可手动触发。
     */
    public void purgeIdle() {
        long deadline = System.currentTimeMillis() - IDLE_EXPIRE_MILLIS;
        windows.entrySet().removeIf(entry -> {
            Window w = entry.getValue();
            synchronized (w) {
                return w.lastAccess < deadline
                        && (w.timestamps.isEmpty()
                        || System.currentTimeMillis() - w.timestamps.peekLast() > IDLE_EXPIRE_MILLIS);
            }
        });
    }

    /** 当前跟踪的 key 数量，供监控观察内存规模 */
    public int trackedKeys() {
        return windows.size();
    }

    /**
     * 每个 key 的滑动窗口：保存窗口内每次请求的时间戳。
     */
    private static final class Window {
        /** 时间戳升序排列，队首是最旧的 */
        private final Deque<Long> timestamps = new ArrayDeque<>();

        private volatile long lastAccess = System.currentTimeMillis();
    }

    /**
     * 周期性清理的入口，供切面在每次判定后调用。
     */
    void tickAndMaybePurge() {
        if (callCounter.incrementAndGet() % PURGE_EVERY == 0) {
            purgeIdle();
        }
    }
}
