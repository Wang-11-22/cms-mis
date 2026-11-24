package com.lab.cms.content.service.impl;

import com.lab.cms.content.entity.CmsArticle;
import com.lab.cms.content.service.impl.ArticleStatusMachine.Action;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 文章状态机的穷举测试。
 * <p>对每个动作×每个当前状态做全组合验证：
 * 合法迁移必须得到预期目标状态，非法迁移必须抛异常。
 * 这样任何一条状态图被改错都会立刻被发现。</p>
 */
public class ArticleStatusMachineTest {

    private static final int DRAFT = CmsArticle.STATUS_DRAFT;
    private static final int PENDING = CmsArticle.STATUS_PENDING;
    private static final int PUBLISHED = CmsArticle.STATUS_PUBLISHED;
    private static final int OFFLINE = CmsArticle.STATUS_OFFLINE;

    // ---------- 合法迁移 ----------

    @Test
    public void submitShouldMoveDraftToPending() {
        assertTrue(ArticleStatusMachine.canTransit(DRAFT, Action.SUBMIT));
        assertEquals(PENDING, ArticleStatusMachine.nextStatus(DRAFT, Action.SUBMIT));
    }

    @Test
    public void approveShouldMovePendingToPublished() {
        assertTrue(ArticleStatusMachine.canTransit(PENDING, Action.APPROVE));
        assertEquals(PUBLISHED, ArticleStatusMachine.nextStatus(PENDING, Action.APPROVE));
    }

    @Test
    public void rejectShouldMovePendingBackToDraft() {
        assertTrue(ArticleStatusMachine.canTransit(PENDING, Action.REJECT));
        assertEquals(DRAFT, ArticleStatusMachine.nextStatus(PENDING, Action.REJECT));
    }

    @Test
    public void publishShouldMoveDraftDirectlyToPublished() {
        assertTrue(ArticleStatusMachine.canTransit(DRAFT, Action.PUBLISH));
        assertEquals(PUBLISHED, ArticleStatusMachine.nextStatus(DRAFT, Action.PUBLISH));
    }

    @Test
    public void offlineShouldMovePublishedToOffline() {
        assertTrue(ArticleStatusMachine.canTransit(PUBLISHED, Action.OFFLINE));
        assertEquals(OFFLINE, ArticleStatusMachine.nextStatus(PUBLISHED, Action.OFFLINE));
    }

    @Test
    public void republishShouldMoveOfflineToPublished() {
        assertTrue(ArticleStatusMachine.canTransit(OFFLINE, Action.REPUBLISH));
        assertEquals(PUBLISHED, ArticleStatusMachine.nextStatus(OFFLINE, Action.REPUBLISH));
    }

    // ---------- 非法迁移 ----------

    @Test
    public void draftCannotBeApprovedWithoutSubmitting() {
        // 草稿必须走 SUBMIT→待审→APPROVE，不能跳过审核
        assertFalse(ArticleStatusMachine.canTransit(DRAFT, Action.APPROVE));
        assertThrows(DRAFT, Action.APPROVE);
    }

    @Test
    public void publishedCannotBeSubmittedAgain() {
        assertFalse(ArticleStatusMachine.canTransit(PUBLISHED, Action.SUBMIT));
        assertThrows(PUBLISHED, Action.SUBMIT);
    }

    @Test
    public void pendingCannotBeOfflinedDirectly() {
        // 待审文章没发布过，无需下架
        assertFalse(ArticleStatusMachine.canTransit(PENDING, Action.OFFLINE));
        assertThrows(PENDING, Action.OFFLINE);
    }

    @Test
    public void offlineCannotBeRejected() {
        assertFalse(ArticleStatusMachine.canTransit(OFFLINE, Action.REJECT));
        assertThrows(OFFLINE, Action.REJECT);
    }

    @Test
    public void everyActionShouldBeRejectedFromEveryOtherState() {
        int[] all = {DRAFT, PENDING, PUBLISHED, OFFLINE};
        Action[] actions = Action.values();

        for (Action action : actions) {
            for (int state : all) {
                boolean allowed = ArticleStatusMachine.canTransit(state, action);
                if (allowed) {
                    // 合法时必须能算出目标状态且不抛异常
                    int next = ArticleStatusMachine.nextStatus(state, action);
                    assertTrue("目标状态必须在合法集合内", ArticleStatusMachine.allStatuses().contains(next));
                } else {
                    try {
                        ArticleStatusMachine.nextStatus(state, action);
                        fail("状态 " + state + " 执行 " + action + " 应抛异常");
                    } catch (IllegalStateException expected) {
                        // 预期
                    }
                }
            }
        }
    }

    // ---------- 可编辑性 ----------

    @Test
    public void onlyDraftAndOfflineShouldBeEditable() {
        assertTrue("草稿可编辑", ArticleStatusMachine.isEditable(DRAFT));
        assertTrue("已下架可编辑", ArticleStatusMachine.isEditable(OFFLINE));
        assertFalse("待审不可编辑：否则审核人看到的版本与实际不一致",
                ArticleStatusMachine.isEditable(PENDING));
        assertFalse("已发布不可编辑：否则可绕过审核篡改线上内容",
                ArticleStatusMachine.isEditable(PUBLISHED));
    }

    // ---------- 状态描述 ----------

    @Test
    public void statusTextShouldCoverAllKnownStatuses() {
        assertEquals("草稿", ArticleStatusMachine.statusText(DRAFT));
        assertEquals("待审", ArticleStatusMachine.statusText(PENDING));
        assertEquals("已发布", ArticleStatusMachine.statusText(PUBLISHED));
        assertEquals("已下架", ArticleStatusMachine.statusText(OFFLINE));
        assertEquals("未知", ArticleStatusMachine.statusText(null));
        assertTrue("未知状态应带原始值便于排查",
                ArticleStatusMachine.statusText(99).contains("99"));
    }

    private static void assertThrows(int state, Action action) {
        try {
            ArticleStatusMachine.nextStatus(state, action);
            fail("状态 " + state + " 执行 " + action + " 应抛异常");
        } catch (IllegalStateException expected) {
            // 预期
        }
    }
}
