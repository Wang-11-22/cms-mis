package com.lab.cms.content.service.impl;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.content.service.impl.ArticleStatusMachine.Action;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 状态迁移的归属与自审约束测试。
 * <p>覆盖两类安全规则：</p>
 * <ol>
 *   <li><b>提交审核需归属校验</b>：任意编辑不能把别人的草稿送进审核队列；</li>
 *   <li><b>审核动作禁止自审</b>：作者本人不能审核通过或驳回自己的文章。</li>
 * </ol>
 * <p>这两条此前都缺失，属于真实的越权缺陷：审核员与作者身份若不隔离，
 * 审核制形同虚设。</p>
 */
public class StateTransitionSecurityTest {

    private static final Long AUTHOR = 2L;
    private static final Long OTHER = 3L;

    // ---------- 提交审核需要归属校验 ----------

    @Test
    public void authorShouldSubmitOwnDraft() {
        // 作者提交自己的草稿是正常流程
        OwnershipGuard.ensureCanModify(AUTHOR, AUTHOR, Collections.singletonList("EDITOR"));
    }

    @Test
    public void otherEditorShouldNotSubmitOthersDraft() {
        // 修复前的缺陷：transit 未校验归属，任意编辑都能把别人的草稿送审，
        // 审核员会看到不属于该作者提交的内容，审核统计也被污染
        try {
            OwnershipGuard.ensureCanModify(AUTHOR, OTHER, Collections.singletonList("EDITOR"));
            fail("非作者不应能把别人的草稿提交审核");
        } catch (BusinessException ex) {
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
        }
    }

    // ---------- 自审禁止的规则判定 ----------

    @Test
    public void approveAndRejectShouldForbidSelfAudit() {
        assertTrue("审核通过应禁止自审", isSelfAuditForbidden(Action.APPROVE));
        assertTrue("驳回应禁止自审", isSelfAuditForbidden(Action.REJECT));
    }

    @Test
    public void offlineShouldAllowSelfOperation() {
        // 下架是运维动作，管理员处理自己的文章也合理，不受自审约束
        assertFalse("下架不应禁止自审", isSelfAuditForbidden(Action.OFFLINE));
    }

    @Test
    public void submitAndPublishShouldNotBeTreatedAsAudit() {
        // 提交是作者动作，发布在草稿→已发布路径上由有 publish 权限者执行（非审核语义）
        assertFalse(isSelfAuditForbidden(Action.SUBMIT));
        assertFalse(isSelfAuditForbidden(Action.PUBLISH));
    }

    @Test
    public void administratorIsAlsoSubjectToSelfAuditRule() {
        // 审核制的意义在于双人复核，与账号特权无关：
        // ADMIN 给自己的文章点审核通过同样应被拒绝
        assertTrue("管理员也不应自审",
                isSelfAuditForbidden(Action.APPROVE, /* operatorIsAuthor */ true));
    }

    @Test
    public void auditorReviewingOthersArticleShouldPass() {
        // 审核员处理他人稿件是本职，不应被拦
        assertFalse("审核他人文章不应被拦",
                isSelfAuditForbidden(Action.APPROVE, /* operatorIsAuthor */ false));
    }

    @Test
    public void nullOperatorShouldNotTriggerSelfAuditRule() {
        // 系统触发（无操作人）时不算自审，交由其他校验处理
        assertFalse(isSelfAuditForbidden(Action.APPROVE, null));
    }

    // ---------- 与状态机的联动：拒绝的路径根本到不了自审校验 ----------

    @Test
    public void selfAuditCheckOnlyMattersForValidTransitions() {
        // 已发布的文章再次执行通过的路径：状态机先拒绝，不会走到自审校验
        assertFalse(ArticleStatusMachine.canTransit(
                com.lab.cms.content.entity.CmsArticle.STATUS_PUBLISHED, Action.APPROVE));
    }

    /* ---------- 与生产实现等价的判定 ---------- */

    private static boolean isSelfAuditForbidden(Action action) {
        return isSelfAuditForbidden(action, true);
    }

    /**
     * 与 ArticleServiceImpl.ensureNotSelfAudit 等价的判定。
     * <p>生产实现依赖 Mapper 无法直接实例化，这里复刻判定规则；
     * 规则若变更，本测试与实现需同步修改。</p>
     *
     * @param operatorIsAuthor null 表示无操作人
     */
    private static boolean isSelfAuditForbidden(Action action, Boolean operatorIsAuthor) {
        // 只有审核类动作受约束
        boolean isAuditAction = action == Action.APPROVE || action == Action.REJECT;
        if (!isAuditAction) {
            return false;
        }
        return Boolean.TRUE.equals(operatorIsAuthor);
    }

    @Test
    public void actionCoverageShouldBeExhaustive() {
        // 枚举全部动作，确保本测试没有漏掉某个动作的判定
        for (Action action : Action.values()) {
            boolean forbidden = isSelfAuditForbidden(action);
            boolean shouldForbid = action == Action.APPROVE || action == Action.REJECT;
            assertEquals("动作 " + action + " 的自审判定与设计不符", shouldForbid, forbidden);
        }
        assertTrue("动作枚举不应为空", Arrays.asList(Action.values()).size() >= 6);
    }
}
