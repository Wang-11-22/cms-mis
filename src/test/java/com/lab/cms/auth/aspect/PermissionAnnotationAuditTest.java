package com.lab.cms.auth.aspect;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 权限注解覆盖率审计。
 * <p>解决的问题：新增接口时忘记加 {@code @RequirePermission}，接口就变成「登录即可调用」。
 * 这类遗漏不会有编译错误、也不会被功能测试发现，属于最容易长期潜伏的安全洞。</p>
 *
 * <p>审计规则：所有标注了写操作映射（POST / PUT / DELETE）的方法，
 * 必须同时标注 {@code @RequirePermission}。例外需在 {@link #WHITELIST} 中列明理由。</p>
 *
 * <p>为什么用源码文本扫描而不是反射：反射只能看到已加载的类，
 * 而且注解在方法上时反射读取需要知道方法参数类型，扫描源码更直接、失败信息也更清楚
 * （能指出具体文件和行号）。</p>
 */
public class PermissionAnnotationAuditTest {

    /**
     * 允许不加权限注解的写接口：接口名 → 理由。
     * <p>每一条都要有站得住脚的原因，否则就是漏加。</p>
     */
    private static final List<WriteEndpoint> WHITELIST = new ArrayList<>();

    static {
        // 登录 / 注册 / 退出本身必须先进入系统才能谈权限，加注解会导致死循环
        WHITELIST.add(new WriteEndpoint("AuthController.java", "/api/auth", "login"));
        WHITELIST.add(new WriteEndpoint("AuthController.java", "/api/auth", "register"));
        WHITELIST.add(new WriteEndpoint("AuthController.java", "/api/auth", "logout"));
        // 评论发布与点赞面向所有登录用户，前台功能
        WHITELIST.add(new WriteEndpoint("CommentController.java", "/api/comment", "create"));
        WHITELIST.add(new WriteEndpoint("CommentController.java", "/api/comment", "like"));
        // 附件上传与删除：任何登录用户都可能需要上传图片（写文章、评论），
        // 方法内已有 LoginContext.require 兜住未登录；删除只在「附件未被引用」时允许，
        // 由 Service 校验，因此不额外要求权限点
        WHITELIST.add(new WriteEndpoint("AttachmentController.java", "/api/attachments", "upload"));
        WHITELIST.add(new WriteEndpoint("AttachmentController.java", "/api/attachments", "delete"));
    }

    @Test
    public void everyWriteEndpointShouldDeclarePermission() throws IOException {
        List<String> violations = new ArrayList<>();

        for (Path controller : controllerFiles()) {
            String source = new String(Files.readAllBytes(controller), StandardCharsets.UTF_8);
            if (source.contains("class HelloController")) {
                // 联调自检接口，非业务接口
                continue;
            }
            violations.addAll(findUnannotatedWrites(controller.getFileName().toString(), source));
        }

        assertFalse(
                "以下写接口未声明权限注解，登录用户即可调用：\n" + String.join("\n", violations)
                        + "\n\n若确属合理，请加入 PermissionAnnotationAuditTest.WHITELIST 并写明理由",
                !violations.isEmpty());
    }

    @Test
    public void whitelistShouldNoLongerBeNecessary() {
        // 安全相关接口若日后补上了注解，白名单条目应删除，避免它掩盖新问题
        for (WriteEndpoint endpoint : WHITELIST) {
            try {
                Path file = findController(endpoint.file);
                if (file == null) {
                    continue;
                }
                String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                boolean annotated = isAnnotated(source, endpoint.method);
                assertFalse("白名单条目 " + endpoint.method + " 已补上注解，请从白名单移除",
                        annotated);
            } catch (IOException ex) {
                throw new AssertionError("读取 " + endpoint.file + " 失败", ex);
            }
        }
    }

    @Test
    public void auditItselfShouldFindControllers() throws IOException {
        List<Path> files = controllerFiles();

        assertFalse("未找到任何 Controller，审计规则失效", files.isEmpty());
        assertTrue("Controller 数量异常，可能路径变了", files.size() >= 5);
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
     * 找出源码中所有「写操作映射方法」且缺少权限注解的位置。
     * <p>需要同时处理方法级与类级注解：标注在类上时对全部方法生效
     * （如 {@code RoleManageController} 与 {@code UserController} 就是类级注解）。</p>
     */
    private List<String> findUnannotatedWrites(String fileName, String source) {
        List<String> violations = new ArrayList<>();

        // 先判断类级注解：出现在 class 声明之前的 @RequirePermission 对整个类生效
        boolean classLevelAnnotated = hasClassLevelAnnotation(source);
        if (classLevelAnnotated) {
            return violations;
        }

        String[] lines = source.split("\\R");

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            boolean isWriteMapping = line.startsWith("@PostMapping")
                    || line.startsWith("@PutMapping")
                    || line.startsWith("@DeleteMapping");
            if (!isWriteMapping) {
                continue;
            }

            // 注解可能跨多行，向后看 5 行内是否出现 @RequirePermission 或方法声明
            boolean annotated = false;
            String methodName = null;
            for (int j = i; j < Math.min(i + 6, lines.length); j++) {
                String scan = lines[j].trim();
                if (scan.startsWith("@RequirePermission")) {
                    annotated = true;
                }
                if (scan.contains("public ") && methodName == null) {
                    methodName = extractMethodName(scan);
                    break;
                }
            }

            if (!annotated && methodName != null && !isWhitelisted(fileName, methodName)) {
                violations.add("  " + fileName + ":" + (i + 1) + "  " + methodName + "()");
            }
        }
        return violations;
    }

    /**
     * 判断类声明前是否有 {@code @RequirePermission}。
     * <p>只看 class 关键字之前的部分，避免把方法上的注解误判为类级。</p>
     */
    private boolean hasClassLevelAnnotation(String source) {
        int classIndex = source.indexOf("public class ");
        if (classIndex < 0) {
            return false;
        }
        String beforeClass = source.substring(0, classIndex);
        return beforeClass.contains("@RequirePermission");
    }

    private boolean isWhitelisted(String fileName, String methodName) {
        for (WriteEndpoint e : WHITELIST) {
            if (e.file.equals(fileName) && e.method.equals(methodName)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAnnotated(String source, String methodName) {
        String[] lines = source.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains(methodName + "(") && lines[i].contains("public ")) {
                for (int j = Math.max(0, i - 5); j < i; j++) {
                    if (lines[j].trim().startsWith("@RequirePermission")) {
                        return true;
                    }
                }
                return false;
            }
        }
        return false;
    }

    private String extractMethodName(String declarationLine) {
        int paren = declarationLine.indexOf('(');
        if (paren < 0) {
            return null;
        }
        String before = declarationLine.substring(0, paren).trim();
        int space = before.lastIndexOf(' ');
        return space < 0 ? null : before.substring(space + 1);
    }

    /**
     * 白名单条目：某个 Controller 中允许不加权限注解的写方法。
     */
    private static final class WriteEndpoint {
        private final String file;
        private final String path;
        private final String method;

        WriteEndpoint(String file, String path, String method) {
            this.file = file;
            this.path = path;
            this.method = method;
        }
    }
}
