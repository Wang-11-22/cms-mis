package com.lab.cms.log.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.log.entity.SysOperLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {

    /** 筛选下拉用：已出现过的模块列表 */
    @Select("SELECT DISTINCT module FROM sys_oper_log WHERE module IS NOT NULL ORDER BY module")
    List<String> selectDistinctModules();
}