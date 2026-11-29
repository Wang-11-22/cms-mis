package com.lab.cms.auth.login.security;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 限流覆盖率审计。
 *
 * <p>解决的问题与权限注解审计相同：新增高风险接口时忘记加 {@code @RateLimit}，
 * 不会有编译错误、功能测试也发现不了，直到被人刷了才发现没保护。</p>
 *
 * <p>审计规则：命中以下模式的写操作必须限流——</p>
 * <ul>
 *   <li>认证类：登录、注册（未登录即可调用，最易被爆破）；</li>
 *   <li>内容生产类：新增文章、发表评论、点赞（单用户可高频重复）。</li>
 * </ul>
 * <p>其余写操作（编辑、删除、状态流转）目标唯一且需要权限，
 * 天然难以批量利用，不作强制要求。</p>
 */
public class RateLimitCoverageAuditTest {

    /** 必须限流的接口：文件 → 方法名 → 理由 */
    private static final List<MandatoryEndpoint> REQUIRED = Arrays.asList(
            new MandatoryEndpoint("AuthController.java", "login", "未登录可调用，最易被密码爆破"),
            new MandatoryEndpoint("AuthController.java", "register", "未登录可调用，可被批量灌垃圾账号"),
            new MandatoryEndpoint("ArticleController.java", "create", "单用户可高频重复提交"),
            new MandatoryEndpoint("CommentController.java", "create", "评论是刷屏灌水重灾区"),
            new MandatoryEndpoint("CommentController.java", "like", "最易被脚本刷的接口")
    );

    @Test
    public void mandatoryEndpointsShouldBeRateLimited() throws IOException {
        List<String> missing = new ArrayList<>();

        for (MandatoryEndpoint endpoint : REQUIRED) {
            Path file = findController(endpoint.file);
            if (file == null) {
                missing.add("  " + endpoint.file + " 不存在（文件被改名或删除？）");
                continue;
            }
            String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (!isRateLimited(source, endpoint.method)) {
                missing.add("  " + endpoint.file + " " + endpoint.method + "() —— " + endpoint.reason);
            }
        }

        assertFalse("以下高风险接口未限流：\n" + String.join("\n", missing),
                !missing.isEmpty());
    }

    @Test
    public void rateLimitedEndpointsShouldHaveSensibleLimits() throws IOException {
        for (Path controller : controllerFiles()) {
            String source = new String(Files.readAllBytes(controller), StandardCharsets.UTF_8);
            for (String line : source.split("\\R")) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("@RateLimit(")) {
                    continue;
                }
                // 上限必须为正数：写成 0 等于把接口锁死
                int count = extractInt(trimmed, "count", 10);
                int seconds = extractInt(trimmed, "seconds", 60);
                assertTrue("限流上限必须 > 0：" + trimmed, count > 0);
                assertTrue("限流窗口必须 > 0：" + trimmed, seconds > 0);
                // 窗口过长会导致超限后长时间不可用
                assertTrue("限流窗口不应超过 1 小时：" + trimmed, seconds <= 3600);
            }
        }
    }

    @Test
    public void anonymousCallableEndpointsShouldUseIpKey() throws IOException {
        // 登录与注册在未登录时调用，若用 USER 维度会退化为 IP；
        // 这里要求显式声明 IP，避免日后误改维度导致"按空用户限流"而失效
        for (String method : Arrays.asList("login", "register")) {
            Path file = findController("AuthController.java");
            if (file == null) {
                continue;
            }
            String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            String annotation = findAnnotationNear(source, method);
            assertTrue(method + " 应显式声明 key = IP，实际：" + annotation,
                    annotation.contains("Key.IP"));
        }
    }

    @Test
    public void auditShouldFindControllers() throws IOException {
        List<Path> files = controllerFiles();

        assertFalse("未找到任何 Controller，审计规则失效", files.isEmpty());
        assertTrue("Controller 数量异常，可能路径变了", files.size() >= 4);
    }

    // ---------- 扫描实现 ----------

    private List<Path> controllerFiles() throws IOException {
        Path root = Paths.get("src/main/java/com/lab/cms");
        if (!Files.exists(root)) {
            throw new IOException("源码目录不存在: " + root.toAbsolutePath());
        }
        try (Stream<Path> stream = Files.walk(root)) {
            return stream.filter(p -> p.getFileName().toString().endsWith("Controller.java"))
                    .collect(Collectors.toList());
        }
    }

    private Path findController(String fileName) throws IOException {
        for (Path p : controllerFiles()) {
            if (p.getFileName().toString().equals(fileName)) {
                return p;
            }
        }
        return null;
    }

    /**
     * 判断某方法前是否标注了 {@code @RateLimit}。
     * <p>注解与映射注解、方法声明之间可能夹着其他注解（如 @RequirePermission），
     * 因此向前回溯到最近的上一个方法括号，只要区间内出现 @RateLimit 即视为已标注。</p>
     */
    private boolean isRateLimited(String source, String methodName) {
        return findAnnotationNear(source, methodName).contains("@RateLimit");
    }

    /**
     * 取某方法声明之前、上一个方法结束之后的那段注解文本。
     */
    private String findAnnotationNear(String source, String methodName) {
        String[] lines = source.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.contains(methodName + "(") && line.contains("public ")) {
                StringBuilder sb = new StringBuilder();
                for (int j = i - 1; j >= 0 && j > i - 12; j--) {
                    String prev = lines[j].trim();
                    // 碰到上一个方法的左花括号说明已经越过当前方法的注解区
                    if (prev.equals("}") || prev.endsWith("}") && prev.contains("{")) {
                        break;
                    }
                    sb.insert(0, prev + "\n");
                    if (prev.equals("{")) {
                        break;
                    }
                }
                return sb.toString();
            }
        }
        return "";
    }

    private int extractInt(String annotation, String field, int defaultValue) {
        int idx = annotation.indexOf(field + " = ");
        if (idx < 0) {
            return defaultValue;
        }
        int start = idx + field.length() + 3;
        int end = start;
        while (end < annotation.length() && Character.isDigit(annotation.charAt(end))) {
            end++;
        }
        return end > start ? Integer.parseInt(annotation.substring(start, end)) : defaultValue;
    }

    /**
     * 必须限流的接口条目。
     */
    private static final class MandatoryEndpoint {
        private final String file;
        private final String method;
        private final String reason;

        MandatoryEndpoint(String file, String method, String reason) {
            this.file = file;
            this.method = method;
            this.reason = reason;
        }
    }
}
