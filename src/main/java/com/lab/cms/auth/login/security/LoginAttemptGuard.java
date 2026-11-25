package com.lab.cms.auth.login.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败计数器：同一账号连续失败达到阈值后锁定一段时间。
 * <p>为什么锁定「账号 + 来源 IP」而不是只锁账号：只锁账号会让攻击者用
 * 少量错误密码就把正常用户锁死（拒绝服务）；只按 IP 锁又容易被换 IP 绕过。
 * 二者组合兼顾两者。</p>
 * <p>当前实现为单机内存计数。集群部署需换成 Redis 等共享存储，
 * 否则每台实例各自计数，实际阈值会被放大。</p>
 */
@Component
public class LoginAttemptGuard {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptGuard.class);

    /** 连续失败多少次后锁定 */
    private static final int MAX_FAILURES = 5;

    /** 锁定时长（毫秒）：5 分钟 */
    private static final long LOCK_MILLIS = 5 * 60 * 1000L;

    /** 超过该时长未再失败的记录清理掉，防止内存无限增长（30 分钟） */
    private static final long IDLE_EXPIRE_MILLIS = 30 * 60 * 1000L;

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    /**
     * 登录前检查是否处于锁定期。
     *
     * @param username 账号
     * @param ip       来源 IP
     * @return 剩余锁定毫秒数；未锁定返回 0
     */
    public long lockedRemainingMillis(String username, String ip) {
        Counter counter = counters.get(key(username, ip));
        if (counter == null) {
            return 0;
        }
        long remaining = counter.lockedUntil - System.currentTimeMillis();
        return Math.max(remaining, 0);
    }

    /**
     * 记录一次失败。达到阈值时进入锁定期并写 warn 日志。
     *
     * @return 记录后剩余的尝试次数，0 表示已锁定
     */
    public int recordFailure(String username, String ip) {
        long now = System.currentTimeMillis();
        Counter counter = counters.computeIfAbsent(key(username, ip), k -> new Counter());

        synchronized (counter) {
            // 锁定已过期则重新计数
            if (counter.lockedUntil > 0 && counter.lockedUntil <= now) {
                counter.failures = 0;
                counter.lockedUntil = 0;
            }
            counter.failures++;
            counter.lastFailure = now;

            if (counter.failures >= MAX_FAILURES) {
                counter.lockedUntil = now + LOCK_MILLIS;
                log.warn("账号锁定: username={}, ip={}, 连续失败={}次, 锁定{}分钟",
                        username, ip, counter.failures, LOCK_MILLIS / 60000);
                return 0;
            }
            return MAX_FAILURES - counter.failures;
        }
    }

    /**
     * 登录成功后清除该账号的失败记录。
     */
    public void recordSuccess(String username, String ip) {
        counters.remove(key(username, ip));
    }

    /**
     * 清理长期未活动的记录。由定时任务或每次调用时顺带触发。
     */
    public void purgeIdle() {
        long deadline = System.currentTimeMillis() - IDLE_EXPIRE_MILLIS;
        counters.entrySet().removeIf(entry -> {
            Counter counter = entry.getValue();
            synchronized (counter) {
                return counter.lockedUntil <= System.currentTimeMillis() && counter.lastFailure < deadline;
            }
        });
    }

    /** 仅供测试与监控观察当前计数规模 */
    public int trackedKeys() {
        return counters.size();
    }

    private static String key(String username, String ip) {
        return (username == null ? "" : username.trim().toLowerCase()) + "|" + (ip == null ? "" : ip);
    }

    /**
     * 单个账号+IP 的失败状态。
     */
    private static final class Counter {
        private int failures;
        private long lockedUntil;
        private long lastFailure;
    }
}
