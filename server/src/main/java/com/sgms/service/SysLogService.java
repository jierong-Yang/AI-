package com.sgms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sgms.common.Result;
import com.sgms.pojo.SysLog;

public interface SysLogService extends IService<SysLog> {
    Result page(Integer page, Integer pageSize, String username);
}
