package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.pojo.Student;
import com.sgms.service.StudentService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/student")
@Validated
public class StudentController {

    @Autowired
    private StudentService studentService;

    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       String name, String studentNo, String className) {
        return studentService.page(page, pageSize, name, studentNo, className);
    }

    @com.sgms.annotation.Log(operation = "新增学生")
    @PostMapping
    public Result add(@Valid @RequestBody Student student) {
        return studentService.add(student);
    }

    @com.sgms.annotation.Log(operation = "修改学生")
    @PutMapping
    public Result update(@Valid @RequestBody Student student) {
        return studentService.updateStudent(student);
    }

    @com.sgms.annotation.Log(operation = "删除学生")
    @DeleteMapping("/{ids}")
    public Result delete(@PathVariable List<Long> ids) {
        java.util.Map<String, Object> claims = (java.util.Map<String, Object>) com.sgms.utils.ThreadLocalUtil.get();
        String role = (String) claims.get("role");
        if (!RoleEnum.ADMIN.name().equals(role)) {
            return Result.error(403, "无权进行此操作");
        }
        return studentService.deleteBatch(ids);
    }

    @com.sgms.annotation.Log(operation = "导入学生")
    @PostMapping("/import")
    public Result importStudent(MultipartFile file) throws IOException {
        studentService.importStudent(file);
        return Result.success();
    }

    @GetMapping("/export")
    public void exportStudent(HttpServletResponse response) throws IOException {
        studentService.exportStudent(response);
    }

    @GetMapping("/classes")
    public Result getClasses() {
        return Result.success(studentService.getClasses());
    }
}
