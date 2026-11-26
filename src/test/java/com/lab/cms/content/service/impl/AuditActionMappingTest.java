package com.lab.cms.content.service.impl;

import com.lab.cms.content.entity.CmsArticleAudit;
import com.lab.cms.content.service.impl.ArticleStatusMachine.Action;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 状态机动作到审核历史动作的映射测试。
 * <p>这个映射容易出错的地方在于「多对一」：</p>
 * <ul>
 *   <li>PUBLISH 与 APPROVE 都记为审核通过；</li>
 *   <li>REPUBLISH 也记为审核通过。</li>
 * </ul>
 * <p>如果日后有人新增状态机动作却忘了补映射，本测试的穷举断言会失败，
 * 防止历史记录悄悄缺失。</p>
 */
public class AuditActionMappingTest {

    @Test
    public void submitShouldMapToSubmit() {
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_SUBMIT),
                AuditActionMapping.toAuditAction(Action.SUBMIT));
    }

    @Test
    public void approveShouldMapToApprove() {
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_APPROVE),
                AuditActionMapping.toAuditAction(Action.APPROVE));
    }

    @Test
    public void publishShouldAlsoMapToApprove() {
        // 草稿直接发布（有 publish 权限时跳过审核）在历史上等同一次审核通过，
        // 否则前端要同时处理「自助发布」与「审核通过」两种同义记录
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_APPROVE),
                AuditActionMapping.toAuditAction(Action.PUBLISH));
    }

    @Test
    public void republishShouldAlsoMapToApprove() {
        // 已下架后重新发布，历史语义上同样是一次审核通过
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_APPROVE),
                AuditActionMapping.toAuditAction(Action.REPUBLISH));
    }

    @Test
    public void rejectShouldMapToReject() {
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_REJECT),
                AuditActionMapping.toAuditAction(Action.REJECT));
    }

    @Test
    public void offlineShouldMapToOffline() {
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_OFFLINE),
                AuditActionMapping.toAuditAction(Action.OFFLINE));
    }

    @Test
    public void everyStatusMachineActionShouldHaveMapping() {
        // 穷举所有状态机动作：新增动作时必须同步补映射，否则历史会缺记录
        for (Action action : Action.values()) {
            Integer mapped = AuditActionMapping.toAuditAction(action);
            if (mapped == null) {
                throw new AssertionError(
                        "状态机动作 " + action + " 缺少审核历史映射，会导致该操作不留轨迹");
            }
            // 映射值必须是历史表定义的四个动作之一
            boolean valid = mapped == CmsArticleAudit.ACTION_SUBMIT
                    || mapped == CmsArticleAudit.ACTION_APPROVE
                    || mapped == CmsArticleAudit.ACTION_REJECT
                    || mapped == CmsArticleAudit.ACTION_OFFLINE;
            if (!valid) {
                throw new AssertionError(
                        "动作 " + action + " 映射到未定义的 action 值: " + mapped);
            }
        }
    }

    @Test
    public void nullActionShouldMapToNull() {
        assertNull("null 动作不应记录历史", AuditActionMapping.toAuditAction(null));
    }

    @Test
    public void actionTextShouldCoverAllAuditActions() {
        assertEquals("提交审核", CmsArticleAudit.actionText(CmsArticleAudit.ACTION_SUBMIT));
        assertEquals("审核通过", CmsArticleAudit.actionText(CmsArticleAudit.ACTION_APPROVE));
        assertEquals("审核驳回", CmsArticleAudit.actionText(CmsArticleAudit.ACTION_REJECT));
        assertEquals("下架", CmsArticleAudit.actionText(CmsArticleAudit.ACTION_OFFLINE));
        assertEquals("未知", CmsArticleAudit.actionText(null));
        // 未知值应带原始数字便于排查
        org.junit.Assert.assertTrue(
                CmsArticleAudit.actionText(99).contains("99"));
    }
}
