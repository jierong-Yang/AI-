package com.sgms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sgms.common.Result;
import com.sgms.pojo.Attendance;

public interface AttendanceService extends IService<Attendance> {
    Result page(Integer page, Integer pageSize, String name);
    Result add(Attendance attendance);
}
