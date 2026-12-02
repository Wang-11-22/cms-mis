package com.lab.cms.stats.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 工作台概览统计。
 * <p>userCount 涉及账号规模，仅对拥有 user:manage 的角色返回；
 * 其他角色为 null，前端显示“无权限”占位。</p>
 */
@Data
public class StatsOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文章总数（未删除） */
    private Long articleTotal;

    /** 待审核文章数 */
    private Long pendingCount;

    /** 用户数；无 user:manage 权限时为 null */
    private Long userCount;

    /** 今日已发布文章数 */
    private Long todayPublished;

    /**
     * 文章状态分布：draft / pending / published / offline，用于工作台可视化。
     * 键固定为这四个，缺失状态补 0。
     */
    private Map<String, Long> statusDistribution;

    /** 调用方是否可见 userCount，供前端决定展示方式 */
    private Boolean userCountVisible;
}