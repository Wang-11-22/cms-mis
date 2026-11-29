package com.lab.cms.stats.service;

import com.lab.cms.stats.vo.StatsOverviewVO;

public interface StatsService {

    /**
     * 工作台概览。
     *
     * @param canViewUserCount 是否可见用户数（由 Controller 依据权限判断）
     */
    StatsOverviewVO overview(boolean canViewUserCount);
}