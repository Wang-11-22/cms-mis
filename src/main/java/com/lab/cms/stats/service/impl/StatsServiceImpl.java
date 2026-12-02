package com.lab.cms.stats.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.auth.entity.SysUser;
import com.lab.cms.auth.mapper.SysUserMapper;
import com.lab.cms.content.entity.CmsArticle;
import com.lab.cms.content.mapper.CmsArticleMapper;
import com.lab.cms.stats.service.StatsService;
import com.lab.cms.stats.vo.StatsOverviewVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class StatsServiceImpl implements StatsService {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_OFFLINE = 3;
    private static final int STATUS_PUBLISHED = 2;
    private static final int USER_ENABLED = 1;

    private final CmsArticleMapper articleMapper;
    private final SysUserMapper userMapper;

    public StatsServiceImpl(CmsArticleMapper articleMapper, SysUserMapper userMapper) {
        this.articleMapper = articleMapper;
        this.userMapper = userMapper;
    }

    @Override
    public StatsOverviewVO overview(boolean canViewUserCount) {
        StatsOverviewVO vo = new StatsOverviewVO();

        // 总数：@TableLogic 会自动追加 deleted = 0
        vo.setArticleTotal(articleMapper.selectCount(new LambdaQueryWrapper<>()));

        vo.setPendingCount(articleMapper.selectCount(
                new LambdaQueryWrapper<CmsArticle>().eq(CmsArticle::getStatus, STATUS_PENDING)));

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        vo.setTodayPublished(articleMapper.selectCount(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getStatus, STATUS_PUBLISHED)
                .ge(CmsArticle::getPublishTime, todayStart)
                .lt(CmsArticle::getPublishTime, todayStart.plusDays(1))));

        Map<String, Long> distribution = new LinkedHashMap<>();
        distribution.put("draft", countByStatus(STATUS_DRAFT));
        distribution.put("pending", countByStatus(STATUS_PENDING));
        distribution.put("published", countByStatus(STATUS_PUBLISHED));
        distribution.put("offline", countByStatus(STATUS_OFFLINE));
        vo.setStatusDistribution(distribution);

        vo.setUserCountVisible(canViewUserCount);
        if (canViewUserCount) {
            // 口径：全部账号数（含已禁用），与用户管理列表的 total 保持一致
            vo.setUserCount(userMapper.selectCount(new LambdaQueryWrapper<>()));
        }
        return vo;
    }

    /** 按文章状态统计数量，供工作台状态分布使用 */
    private long countByStatus(int status) {
        Long count = articleMapper.selectCount(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getStatus, status));
        return count == null ? 0L : count;
    }
}