package com.lab.cms.content.service.impl;

import com.lab.cms.content.entity.CmsArticle;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 文章状态机：集中定义合法迁移，拒绝一切未列出的跳转。
 * <p>抽成独立类的原因：状态迁移是本模块最容易出错的地方，
 * 分散在 Service 各方法里用 if 判断，很快就会漏掉某个组合。
 * 用一张表把所有合法迁移写死，非法迁移一律拒绝，
 * 既能单测穷举，也便于日后对着画状态图。</p>
 *
 * <pre>
 * 0 草稿 ──提交审核──→ 1 待审 ──审核通过──→ 2 已发布 ──下架──→ 3 已下架
 *   ↑                    │                                        │
 *   └──────驳回───────────┘                                        │
 *   └──────────────────────重新发布────────────────────────────────┘
 * </pre>
 */
public final class ArticleStatusMachine {

    /**
     * 触发迁移的动作。
     */
    public enum Action {
        /** 提交审核：草稿 → 待审 */
        SUBMIT,
        /** 审核通过：待审 → 已发布 */
        APPROVE,
        /** 审核驳回：待审 → 草稿 */
        REJECT,
        /** 直接发布：草稿 → 已发布（有 publish 权限时跳过审核） */
        PUBLISH,
        /** 下架：已发布 → 已下架 */
        OFFLINE,
        /** 重新发布：已下架 → 已发布 */
        REPUBLISH
    }

    /**
     * 动作 → (起始状态 → 目标状态)。用 EnumMap 语义等价的结构表达，
     * 每个动作只允许一个起始状态，避免一个动作被用于多种语义。
     */
    private static final Map<Action, Transition> TRANSITIONS = new HashMap<>();

    static {
        TRANSITIONS.put(Action.SUBMIT,    new Transition(CmsArticle.STATUS_DRAFT,     CmsArticle.STATUS_PENDING));
        TRANSITIONS.put(Action.APPROVE,   new Transition(CmsArticle.STATUS_PENDING,   CmsArticle.STATUS_PUBLISHED));
        TRANSITIONS.put(Action.REJECT,    new Transition(CmsArticle.STATUS_PENDING,   CmsArticle.STATUS_DRAFT));
        TRANSITIONS.put(Action.PUBLISH,   new Transition(CmsArticle.STATUS_DRAFT,     CmsArticle.STATUS_PUBLISHED));
        TRANSITIONS.put(Action.OFFLINE,   new Transition(CmsArticle.STATUS_PUBLISHED, CmsArticle.STATUS_OFFLINE));
        TRANSITIONS.put(Action.REPUBLISH, new Transition(CmsArticle.STATUS_OFFLINE,   CmsArticle.STATUS_PUBLISHED));
    }

    private ArticleStatusMachine() {
    }

    /**
     * 判断某动作在当前状态下是否合法。
     *
     * @param currentStatus 当前状态
     * @param action        动作
     */
    public static boolean canTransit(int currentStatus, Action action) {
        Transition t = TRANSITIONS.get(action);
        return t != null && t.from == currentStatus;
    }

    /**
     * 计算迁移后的目标状态。
     *
     * @param currentStatus 当前状态
     * @param action        动作
     * @return 目标状态
     * @throws IllegalStateException 迁移非法时抛出，由 Service 转成 BusinessException
     */
    public static int nextStatus(int currentStatus, Action action) {
        Transition t = TRANSITIONS.get(action);
        if (t == null || t.from != currentStatus) {
            throw new IllegalStateException(
                    "非法状态迁移：" + statusText(currentStatus) + " 不能执行 " + action);
        }
        return t.to;
    }

    /**
     * 该状态下是否允许修改正文。
     * <p>已发布与待审的文章不允许直接改正文：前者会绕过审核篡改线上内容，
     * 后者会让审核人看到的版本与实际不一致。</p>
     */
    public static boolean isEditable(int status) {
        return status == CmsArticle.STATUS_DRAFT || status == CmsArticle.STATUS_OFFLINE;
    }

    /**
     * 状态的中文描述，供接口直接返回。
     */
    public static String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case CmsArticle.STATUS_DRAFT:
                return "草稿";
            case CmsArticle.STATUS_PENDING:
                return "待审";
            case CmsArticle.STATUS_PUBLISHED:
                return "已发布";
            case CmsArticle.STATUS_OFFLINE:
                return "已下架";
            default:
                return "未知(" + status + ")";
        }
    }

    /**
     * 全部合法状态值，供参数校验与前端下拉使用。
     */
    public static Set<Integer> allStatuses() {
        // 状态用 int 常量表达（与数据库 TINYINT 对应），故不能用 EnumSet
        return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
                CmsArticle.STATUS_DRAFT, CmsArticle.STATUS_PENDING,
                CmsArticle.STATUS_PUBLISHED, CmsArticle.STATUS_OFFLINE)));
    }

    /**
     * 一条迁移规则。
     */
    private static final class Transition {
        private final int from;
        private final int to;

        private Transition(int from, int to) {
            this.from = from;
            this.to = to;
        }
    }
}
