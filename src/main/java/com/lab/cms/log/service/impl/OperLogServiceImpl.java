package com.lab.cms.log.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.common.PageResult;
import com.lab.cms.log.entity.SysOperLog;
import com.lab.cms.log.mapper.SysOperLogMapper;
import com.lab.cms.log.service.OperLogService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OperLogServiceImpl implements OperLogService {

    private final SysOperLogMapper operLogMapper;

    public OperLogServiceImpl(SysOperLogMapper operLogMapper) {
        this.operLogMapper = operLogMapper;
    }

    @Override
    public void record(SysOperLog operLog) {
        operLogMapper.insert(operLog);
    }

    @Override
    public PageResult<SysOperLog> page(int pageNo, int pageSize, String module,
                                       String username, LocalDateTime start, LocalDateTime end) {
        // 条件按“模块精确、操作人模糊、时间闭区间”拼接；全部可选
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(module)) {
            wrapper.eq(SysOperLog::getModule, module.trim());
        }
        if (StringUtils.hasText(username)) {
            wrapper.like(SysOperLog::getUsername, username.trim());
        }
        if (start != null) {
            wrapper.ge(SysOperLog::getCreateTime, start);
        }
        if (end != null) {
            wrapper.le(SysOperLog::getCreateTime, end);
        }
        // 按 id 倒序：时间可能重复，id 唯一才能保证分页稳定
        wrapper.orderByDesc(SysOperLog::getId);

        Page<SysOperLog> page = operLogMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageResult.of(page);
    }

    @Override
    public List<String> modules() {
        return operLogMapper.selectDistinctModules();
    }
}