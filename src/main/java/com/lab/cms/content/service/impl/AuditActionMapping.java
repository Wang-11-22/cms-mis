package com.lab.cms.content.service.impl;

import com.lab.cms.content.entity.CmsArticleAudit;
import com.lab.cms.content.service.impl.ArticleStatusMachine.Action;

/**
 * 状态机动作 → 审核历史动作的映射。
 * <p>为什么需要这层映射，而不是让状态机直接用历史表的 action 编码：</p>
 * <ul>
 *   <li>状态机关心「怎么变」，历史表关心「以什么名义记录」；</li>
 *   <li>同一个状态机动作在不同入口可能记成不同名义。例如 PUBLISH（草稿直接发布）
 *       在编辑自助发布时记作「审核通过」不合理，但当前业务上 ADMIN 走的就是这条路，
 *       仍然记作 APPROVE 才能让轨迹可读；若日后拆出「自助发布」权限点，只需改本映射。</li>
 * </ul>
 * <p>返回 null 表示该动作不记历史（目前没有这种情况，保留返回 null 的语义以防日后扩展）。</p>
 */
final class AuditActionMapping {

    private AuditActionMapping() {
    }

    /**
     * 把状态机动作翻译成历史记录的 action 编码。
     *
     * @param action 状态机动作
     * @return cms_article_audit.action 的值；null 表示不记录
     */
    static Integer toAuditAction(Action action) {
        if (action == null) {
            return null;
        }
        switch (action) {
            case SUBMIT:
                return CmsArticleAudit.ACTION_SUBMIT;
            case APPROVE:
            case PUBLISH:
                // 两者最终状态都是「已发布」，历史里统一记为审核通过，
                // 避免前端还要区分「自助发布」与「审核通过」两种同义记录
                return CmsArticleAudit.ACTION_APPROVE;
            case REJECT:
                return CmsArticleAudit.ACTION_REJECT;
            case OFFLINE:
                return CmsArticleAudit.ACTION_OFFLINE;
            case REPUBLISH:
                // 重新发布在历史语义上等同一次审核通过
                return CmsArticleAudit.ACTION_APPROVE;
            default:
                return null;
        }
    }
}
