package com.lab.cms.content.service.impl;

import com.lab.cms.content.entity.CmsArticleAudit;
import com.lab.cms.content.mapper.AuditRecordRow;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 审核记录中文描述补全的单元测试。
 * <p>直接测纯函数 {@link AuditRecordPresenter}，不启动容器、不伪造 Mapper。</p>
 */
public class AuditRecordPresenterTest {

    @Test
    public void shouldFillAllTextsOfACompleteTimeline() {
        // 一条完整轨迹：提交审核(0→1) → 驳回(1→0) → 提交(0→1) → 通过(1→2)
        List<AuditRecordRow> rows = new ArrayList<>(Arrays.asList(
                row(CmsArticleAudit.ACTION_SUBMIT, 0, 1, null),
                row(CmsArticleAudit.ACTION_REJECT, 1, 0, "标题不规范"),
                row(CmsArticleAudit.ACTION_SUBMIT, 0, 1, null),
                row(CmsArticleAudit.ACTION_APPROVE, 1, 2, "内容合规")));

        AuditRecordPresenter.fillTexts(rows);

        assertEquals("提交审核", rows.get(0).getActionText());
        assertEquals("草稿", rows.get(0).getFromStatusText());
        assertEquals("待审", rows.get(0).getToStatusText());

        assertEquals("审核驳回", rows.get(1).getActionText());
        assertEquals("待审", rows.get(1).getFromStatusText());
        assertEquals("草稿", rows.get(1).getToStatusText());

        assertEquals("审核通过", rows.get(3).getActionText());
        assertEquals("待审", rows.get(3).getFromStatusText());
        assertEquals("已发布", rows.get(3).getToStatusText());
    }

    @Test
    public void shouldNotTouchRemark() {
        List<AuditRecordRow> rows = new ArrayList<>(Arrays.asList(
                row(CmsArticleAudit.ACTION_REJECT, 1, 0, "标题不规范")));

        AuditRecordPresenter.fillTexts(rows);

        // 补全只加描述，不应改动原始数据
        assertEquals("标题不规范", rows.get(0).getRemark());
        assertEquals(Integer.valueOf(CmsArticleAudit.ACTION_REJECT), rows.get(0).getAction());
        assertEquals(Integer.valueOf(1), rows.get(0).getFromStatus());
        assertEquals(Integer.valueOf(0), rows.get(0).getToStatus());
    }

    @Test
    public void nullRowsShouldNotThrow() {
        AuditRecordPresenter.fillTexts(null);
    }

    @Test
    public void emptyRowsShouldNotThrow() {
        AuditRecordPresenter.fillTexts(new ArrayList<>());
    }

    @Test
    public void nullElementShouldBeSkipped() {
        List<AuditRecordRow> rows = new ArrayList<>();
        rows.add(null);
        rows.add(row(CmsArticleAudit.ACTION_OFFLINE, 2, 3, "内容过时"));

        // 列表里混入 null 时不能整体失败，其余记录仍应补全
        AuditRecordPresenter.fillTexts(rows);

        assertEquals("下架", rows.get(1).getActionText());
        assertEquals("已发布", rows.get(1).getFromStatusText());
        assertEquals("已下架", rows.get(1).getToStatusText());
    }

    @Test
    public void unknownActionShouldFallBackWithRawValue() {
        AuditRecordRow weird = row(99, 42, 43, null);

        AuditRecordPresenter.fillTexts(new ArrayList<>(Arrays.asList(weird)));

        // 数据被手工改坏时不能抛异常，描述应带原始值便于排查
        assertTrue("未知动作应带原始值", weird.getActionText().contains("99"));
        assertTrue("未知起始状态应带原始值", weird.getFromStatusText().contains("42"));
        assertTrue("未知目标状态应带原始值", weird.getToStatusText().contains("43"));
    }

    @Test
    public void nullFieldsShouldProduceUnknownText() {
        AuditRecordRow row = new AuditRecordRow();
        row.setAction(null);
        row.setFromStatus(null);
        row.setToStatus(null);

        AuditRecordPresenter.fillTexts(new ArrayList<>(Arrays.asList(row)));

        // 数据库字段为 NULL 时（理论上不该出现）应显示「未知」而不是 null 或抛异常
        assertEquals("未知", row.getActionText());
        assertEquals("未知", row.getFromStatusText());
        assertEquals("未知", row.getToStatusText());
    }

    @Test
    public void shouldHandleLargeBatch() {
        List<AuditRecordRow> rows = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            rows.add(row(CmsArticleAudit.ACTION_SUBMIT, 0, 1, null));
        }

        AuditRecordPresenter.fillTexts(rows);

        assertEquals(500, rows.size());
        for (AuditRecordRow r : rows) {
            assertEquals("提交审核", r.getActionText());
        }
    }

    @Test
    public void remarkShouldStayNullWhenAbsent() {
        List<AuditRecordRow> rows = new ArrayList<>(Arrays.asList(
                row(CmsArticleAudit.ACTION_SUBMIT, 0, 1, null)));

        AuditRecordPresenter.fillTexts(rows);

        assertNull("无意见时应保持 null，不要填成空串", rows.get(0).getRemark());
    }

    /* ---------- helper ---------- */

    private static AuditRecordRow row(int action, int from, int to, String remark) {
        AuditRecordRow r = new AuditRecordRow();
        r.setId(1L);
        r.setArticleId(10L);
        r.setArticleTitle("测试文章");
        r.setAction(action);
        r.setFromStatus(from);
        r.setToStatus(to);
        r.setAuditorName("tester");
        r.setRemark(remark);
        return r;
    }
}
