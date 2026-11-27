package com.lab.cms.log.service;

import com.lab.cms.common.PageResult;
import com.lab.cms.log.entity.SysOperLog;

import java.time.LocalDateTime;
import java.util.List;

public interface OperLogService {

    /** 写入一条日志 */
    void record(SysOperLog operLog);

    /** 分页查询 */
    PageResult<SysOperLog> page(int pageNo, int pageSize, String module,
                                String username, LocalDateTime start, LocalDateTime end);

    /** 模块列表（筛选下拉） */
    List<String> modules();
}