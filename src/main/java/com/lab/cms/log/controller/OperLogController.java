package com.lab.cms.log.controller;

import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.common.PageResult;
import com.lab.cms.common.Result;
import com.lab.cms.log.entity.SysOperLog;
import com.lab.cms.log.service.OperLogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志查询。写日志由 OperLogAspect 完成，这里只读。
 */
@RestController
@RequestMapping("/api/logs")
public class OperLogController {

    private final OperLogService operLogService;

    public OperLogController(OperLogService operLogService) {
        this.operLogService = operLogService;
    }

    /** 分页查询：模块 / 操作人 / 时间区间 */
    @GetMapping
    @RequirePermission(PermConstants.LOG_VIEW)
    public Result<PageResult<SysOperLog>> page(
            @RequestParam(value = "pageNo", required = false, defaultValue = "1") int pageNo,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
            @RequestParam(value = "module", required = false) String module,
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "start", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime start,
            @RequestParam(value = "end", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime end) {
        return Result.ok(operLogService.page(pageNo, pageSize, module, username, start, end));
    }

    /** 模块列表，供筛选下拉使用 */
    @GetMapping("/modules")
    @RequirePermission(PermConstants.LOG_VIEW)
    public Result<List<String>> modules() {
        return Result.ok(operLogService.modules());
    }
}