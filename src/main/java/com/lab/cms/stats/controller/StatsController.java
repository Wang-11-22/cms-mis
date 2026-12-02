package com.lab.cms.stats.controller;

import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.common.Result;
import com.lab.cms.stats.service.StatsService;
import com.lab.cms.stats.vo.StatsOverviewVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Set;

/**
 * 工作台统计。
 * <p>工作台是所有角色登录后的首页，因此这里不加 @RequirePermission；
 * 仅对“用户数”按 user:manage 做字段级裁剪。</p>
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview(HttpServletRequest request) {
        LoginUser loginUser = LoginContext.get(request);
        Set<String> perms = loginUser == null ? null : loginUser.getPermissionCodes();
        boolean canViewUserCount = perms != null && perms.contains(PermConstants.USER_MANAGE);
        return Result.ok(statsService.overview(canViewUserCount));
    }
}