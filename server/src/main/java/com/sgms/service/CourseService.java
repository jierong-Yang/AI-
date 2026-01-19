package com.sgms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sgms.common.Result;
import com.sgms.pojo.Course;

import java.util.List;

public interface CourseService extends IService<Course> {
    Result page(Integer page, Integer pageSize, String name);
    Result add(Course course);
    Result updateCourse(Course course);
    Result deleteBatch(List<Long> ids);
}
