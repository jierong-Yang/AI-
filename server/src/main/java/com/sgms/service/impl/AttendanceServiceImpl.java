package com.sgms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.AttendanceMapper;
import com.sgms.pojo.Attendance;
import com.sgms.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

import com.sgms.utils.ThreadLocalUtil;
import java.util.Map;

@Service
public class AttendanceServiceImpl extends ServiceImpl<AttendanceMapper, Attendance> implements AttendanceService {

    @Autowired
    private AttendanceMapper attendanceMapper;

    @Override
    public Result page(Integer page, Integer pageSize, String name) {
        PageHelper.startPage(page, pageSize);
        
        String className = null;
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        // If teacher, ideally we only show their students or classes?
        // But attendance might be general. Let's leave it open but allow filtering by className if passed in future.
        // Current requirement: "Student attendance reports".
        
        List<Attendance> list = attendanceMapper.selectAttendanceList(name, className);
        PageInfo<Attendance> pageInfo = new PageInfo<>(list);
        return Result.success(pageInfo);
    }

    @Override
    public Result add(Attendance attendance) {
        // Only teacher/admin
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null && RoleEnum.STUDENT.name().equals(claims.get("role"))) {
            throw new RuntimeException("学生无权操作");
        }
        save(attendance);
        return Result.success();
    }
}
