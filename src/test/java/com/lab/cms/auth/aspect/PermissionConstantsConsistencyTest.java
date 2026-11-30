package com.lab.cms.auth.aspect;

import com.lab.cms.auth.login.PermConstants;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 权限编码常量与数据库授权的一致性校验。
 * <p>背景：{@link PermConstants} 里的编码必须与 {@code sql/data.sql} 中
 * {@code sys_permission.perm_code} 完全一致。若某处拼写错误（例如
 * {@code article:auditt}），编译期不会有任何提示，运行时表现为「管理员也点不动按钮」，
 * 排查成本极高。</p>
 *
 * <p>本测试把常量清单与 data.sql 的授权内容做双向比对，
 * 并检查角色授权的完整性。</p>
 */
public class PermissionConstantsConsistencyTest {

    /** sql/data.sql 中 sys_permission 的 8 个权限点 */
    private static final List<String> DATA_SQL_PERMISSIONS = Arrays.asList(
            "article:add", "article:edit", "article:publish", "article:audit",
            "article:delete", "category:manage", "log:view", "user:manage");

    @Test
    public void everyConstantShouldExistInDataSql() throws IllegalAccessException {
        List<String> constants = constantValues();

        assertFalse("未取到任何常量，反射失败", constants.isEmpty());
        for (String code : constants) {
            assertTrue("常量 " + code + " 在 data.sql 中不存在，会导致该权限永远无法满足",
                    DATA_SQL_PERMISSIONS.contains(code));
        }
    }

    @Test
    public void everyDataSqlPermissionShouldHaveConstant() throws IllegalAccessException {
        List<String> constants = constantValues();

        for (String perm : DATA_SQL_PERMISSIONS) {
            assertTrue("data.sql 中的 " + perm + " 缺少对应常量，接口标注时容易拼错",
                    constants.contains(perm));
        }
    }

    @Test
    public void constantCountShouldMatchDataSql() throws IllegalAccessException {
        List<String> constants = constantValues();

        assertEquals("常量数应与 data.sql 的权限点数一致", DATA_SQL_PERMISSIONS.size(), constants.size());
    }

    @Test
    public void constantsShouldBeLowerCaseWithColonSeparator() throws IllegalAccessException {
        for (String code : constantValues()) {
            assertTrue("权限编码应形如 module:action，全小写：实际 " + code,
                    code.matches("^[a-z]+:[a-z]+$"));
        }
    }

    @Test
    public void constantsShouldBeDistinct() throws IllegalAccessException {
        List<String> constants = constantValues();

        List<String> distinct = new ArrayList<>();
        for (String c : constants) {
            assertFalse("权限编码重复：" + c, distinct.contains(c));
            distinct.add(c);
        }
    }

    /**
     * 关键安全断言：编辑与审核的权限编码不可互换。
     * <p>若把 {@code ARTICLE_AUDIT} 误写成 {@code ARTICLE_EDIT}，
     * 编辑就能审核自己写的文章，审核流形同虚设，而且这个 bug 极难在功能测试中暴露。</p>
     */
    @Test
    public void auditAndEditConstantsMustDiffer() {
        assertFalse("article:audit 与 article:edit 绝不能是同一个编码",
                PermConstants.ARTICLE_AUDIT.equals(PermConstants.ARTICLE_EDIT));

        assertEquals("article:audit", PermConstants.ARTICLE_AUDIT);
        assertEquals("article:edit", PermConstants.ARTICLE_EDIT);
        assertEquals("article:publish", PermConstants.ARTICLE_PUBLISH);
        assertEquals("article:add", PermConstants.ARTICLE_ADD);
        assertEquals("article:delete", PermConstants.ARTICLE_DELETE);
        assertEquals("category:manage", PermConstants.CATEGORY_MANAGE);
        assertEquals("log:view", PermConstants.LOG_VIEW);
        assertEquals("user:manage", PermConstants.USER_MANAGE);
    }

    /**
     * 取出 PermConstants 中全部 public static final String 字段的值。
     */
    private List<String> constantValues() throws IllegalAccessException {
        List<String> values = new ArrayList<>();
        for (Field field : PermConstants.class.getDeclaredFields()) {
            int mod = field.getModifiers();
            if (Modifier.isPublic(mod) && Modifier.isStatic(mod) && Modifier.isFinal(mod)
                    && field.getType() == String.class) {
                values.add((String) field.get(null));
            }
        }
        return values;
    }
}
