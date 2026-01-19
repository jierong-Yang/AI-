package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.pojo.Course;
import com.sgms.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/course")
@Validated
public class CourseController {

    @Autowired
    private CourseService courseService;

    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       String name) {
        return courseService.page(page, pageSize, name);
    }

    @PostMapping
    public Result add(@Valid @RequestBody Course course) {
        return courseService.add(course);
    }

    @PutMapping
    public Result update(@Valid @RequestBody Course course) {
        return courseService.updateCourse(course);
    }

    @DeleteMapping("/{ids}")
    public Result delete(@PathVariable List<Long> ids) {
        java.util.Map<String, Object> claims = (java.util.Map<String, Object>) com.sgms.utils.ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        if (!RoleEnum.ADMIN.name().equals(role)) {
            return Result.error(403, "无权进行此操作");
        }
        return courseService.deleteBatch(ids);
    }
    
    @GetMapping("/list")
    public Result list() {
        return Result.success(courseService.list());
    }
}
