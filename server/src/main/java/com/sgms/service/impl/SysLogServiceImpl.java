package com.sgms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.mapper.SysLogMapper;
import com.sgms.pojo.SysLog;
import com.sgms.service.SysLogService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysLogServiceImpl extends ServiceImpl<SysLogMapper, SysLog> implements SysLogService {

    @Override
    public Result page(Integer page, Integer pageSize, String username) {
        PageHelper.startPage(page, pageSize);
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();
        if (username != null && !username.isEmpty()) {
            wrapper.like(SysLog::getUsername, username);
        }
        wrapper.orderByDesc(SysLog::getCreateTime);
        List<SysLog> list = list(wrapper);
        PageInfo<SysLog> pageInfo = new PageInfo<>(list);
        return Result.success(pageInfo);
    }
}
