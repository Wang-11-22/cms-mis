package com.lab.cms.content.service.impl;

import com.lab.cms.content.entity.CmsArticleAudit;
import com.lab.cms.content.mapper.AuditRecordRow;

import java.util.List;

/**
 * 审核记录的中文描述补全。
 * <p>抽成独立类的原因与 {@code CategoryTreeAssembler} 相同：
 * 这段逻辑不依赖数据库，但原先埋在 Service 里，而 {@code CmsArticleAuditMapper}
 * 继承了 {@code BaseMapper} 的几十个抽象方法，在测试里伪造它噪音远大于断言本身。
 * 把它抽出来后可以直接测纯函数。</p>
 * <p>为什么在 Java 侧补而不是 SQL 里 CASE WHEN：
 * 状态码到中文的映射已在 {@code ArticleStatusMachine} 定义一份，
 * 若在 XML 再写一遍 CASE WHEN，两处会各自演进、迟早不一致。</p>
 */
final class AuditRecordPresenter {

    private AuditRecordPresenter() {
    }

    /**
     * 为一批记录补齐动作与状态的中文描述。
     * <p>就地修改入参列表的元素，不返回新列表：调用方通常已持有该列表，
     * 再复制一份纯属浪费。</p>
     *
     * @param rows 待补全的记录；可为 null 或空
     */
    static void fillTexts(List<AuditRecordRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (AuditRecordRow row : rows) {
            if (row == null) {
                continue;
            }
            row.setActionText(CmsArticleAudit.actionText(row.getAction()));
            row.setFromStatusText(ArticleStatusMachine.statusText(row.getFromStatus()));
            row.setToStatusText(ArticleStatusMachine.statusText(row.getToStatus()));
        }
    }
}
