package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.pojo.Grade;
import com.sgms.service.GradeService;
import com.sgms.utils.ThreadLocalUtil;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/grade")
@Validated
public class GradeController {

    @Autowired
    private GradeService gradeService;

    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       String studentName, String className, Long courseId) {
        return gradeService.page(page, pageSize, studentName, className, courseId);
    }

    @com.sgms.annotation.Log(operation = "批量录入成绩")
    @PostMapping("/batch")
    public Result addBatch(@Valid @RequestBody List<Grade> grades) {
        return gradeService.addBatch(grades);
    }

    @com.sgms.annotation.Log(operation = "修改成绩")
    @PutMapping
    public Result update(@Valid @RequestBody Grade grade) {
        return gradeService.updateGrade(grade);
    }

    @com.sgms.annotation.Log(operation = "删除成绩")
    @DeleteMapping("/{ids}")
    public Result delete(@PathVariable List<Long> ids) {
        gradeService.removeByIds(ids);
        return Result.success();
    }
    
    @GetMapping("/my")
    public Result myGrades() {
        Claims claims = (Claims) ThreadLocalUtil.get();
        Long userId = Long.valueOf(claims.get("id").toString());
        return gradeService.getMyGrades(userId);
    }
    
    @com.sgms.annotation.Log(operation = "导出个人成绩单")
    @GetMapping("/export/pdf")
    public void exportPdf(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        gradeService.exportMyGradesPdf(response);
    }
    
    @GetMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, String studentName, String className, Long courseId) throws java.io.IOException {
        gradeService.exportGrades(response, studentName, className, courseId);
    }
    
    @GetMapping("/stats")
    public Result stats(String className, Long courseId) {
        return gradeService.getStats(className, courseId);
    }
}
