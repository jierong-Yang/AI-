package com.sgms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.CourseMapper;
import com.sgms.mapper.GradeMapper;
import com.sgms.pojo.Course;
import com.sgms.pojo.Grade;
import com.sgms.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

import com.sgms.utils.ThreadLocalUtil;
import java.util.Map;

@Service
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {

    @Autowired
    private GradeMapper gradeMapper;

    @Override
    public Result page(Integer page, Integer pageSize, String name) {
        PageHelper.startPage(page, pageSize);
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        if (RoleEnum.TEACHER.name().equals(role)) {
            String teacherName = (String) claims.get("name");
            wrapper.eq(Course::getTeacherName, teacherName);
        }
        
        wrapper.like(StringUtils.hasLength(name), Course::getName, name)
                .orderByDesc(Course::getCreateTime);
        List<Course> list = list(wrapper);
        PageInfo<Course> pageInfo = new PageInfo<>(list);
        return Result.success(pageInfo);
    }

    @Override
    public Result add(Course course) {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        if (RoleEnum.TEACHER.name().equals(role)) {
            String teacherName = (String) claims.get("name");
            course.setTeacherName(teacherName);
        }

        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Course::getCourseNo, course.getCourseNo());
        if (count(wrapper) > 0) {
            return Result.error("课程编号已存在");
        }
        save(course);
        return Result.success();
    }

    @Override
    public Result updateCourse(Course course) {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        
        Course old = getById(course.getId());
        if (old == null) return Result.error("课程不存在");

        if (RoleEnum.TEACHER.name().equals(role)) {
            String teacherName = (String) claims.get("name");
            if (!teacherName.equals(old.getTeacherName())) {
                throw new RuntimeException("无权修改他人课程");
            }
            // Ensure teacher name doesn't change or stays self
            course.setTeacherName(teacherName); 
        }

        if (!old.getCourseNo().equals(course.getCourseNo())) {
            LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Course::getCourseNo, course.getCourseNo());
            if (count(wrapper) > 0) {
                return Result.error("课程编号已存在");
            }
        }
        updateById(course);
        return Result.success();
    }

    @Override
    @Transactional
    public Result deleteBatch(List<Long> ids) {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        if (!RoleEnum.ADMIN.name().equals(role)) {
            throw new RuntimeException("无权删除课程");
        }

        LambdaQueryWrapper<Grade> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Grade::getCourseId, ids);
        if (gradeMapper.selectCount(wrapper) > 0) {
            return Result.error("部分课程已有成绩记录，无法删除");
        }
        removeByIds(ids);
        return Result.success();
    }

    @Override
    public List<Course> list() {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null) {
            String role = (String) claims.get("role");
            if (RoleEnum.TEACHER.name().equals(role)) {
                String teacherName = (String) claims.get("name");
                wrapper.eq(Course::getTeacherName, teacherName);
            }
        }
        return super.list(wrapper);
    }
}
