package com.sgms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sgms.common.Result;
import com.sgms.pojo.Grade;

import java.util.List;
import java.util.Map;

public interface GradeService extends IService<Grade> {
    Result page(Integer page, Integer pageSize, String studentName, String className, Long courseId);
    Result addBatch(List<Grade> grades);
    Result updateGrade(Grade grade);
    Result getMyGrades(Long userId);
    Result getStats(String className, Long courseId);
    void exportMyGradesPdf(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException;
    void exportGrades(jakarta.servlet.http.HttpServletResponse response, String studentName, String className, Long courseId) throws java.io.IOException;
}
