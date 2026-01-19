package com.sgms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.GradeMapper;
import com.sgms.mapper.StudentMapper;
import com.sgms.pojo.Grade;
import com.sgms.pojo.Student;
import com.sgms.service.GradeService;
import com.sgms.vo.GradeVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.sgms.mapper.CourseMapper;
import com.sgms.pojo.Course;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.TimeUnit;

import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.PdfGState;

import com.sgms.vo.GradeExportVo;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import com.alibaba.excel.EasyExcel;

@Service
public class GradeServiceImpl extends ServiceImpl<GradeMapper, Grade> implements GradeService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private GradeMapper gradeMapper;
    
    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Override
    public Result page(Integer page, Integer pageSize, String studentName, String className, Long courseId) {
        PageHelper.startPage(page, pageSize);
        
        List<Long> courseIds = null;
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null) {
            String role = (String) claims.get("role");
            if (RoleEnum.TEACHER.name().equals(role)) {
                String teacherName = (String) claims.get("name");
                LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(Course::getTeacherName, teacherName);
                List<Course> courses = courseMapper.selectList(wrapper);
                if (courses.isEmpty()) {
                    // No courses, return empty list
                    return Result.success(new PageInfo<>(List.of()));
                }
                courseIds = courses.stream().map(Course::getId).collect(Collectors.toList());
                
                // If specific courseId requested, verify it belongs to teacher
                if (courseId != null) {
                    if (!courseIds.contains(courseId)) {
                        throw new RuntimeException("无权查看非任教课程成绩");
                    }
                }
            } else if (RoleEnum.STUDENT.name().equals(role)) {
                 return Result.error("学生无权访问此接口");
            }
        }

        List<GradeVo> list = gradeMapper.selectGradeList(studentName, className, courseId, null, courseIds);
        PageInfo<GradeVo> pageInfo = new PageInfo<>(list);
        return Result.success(pageInfo);
    }

    @Override
    public void exportMyGradesPdf(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        // 1. Get current user's grades
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims == null || !RoleEnum.STUDENT.name().equals(claims.get("role"))) {
            response.sendError(403, "无权访问");
            return;
        }
        Long userId = Long.valueOf(claims.get("id").toString());
        Result result = getMyGrades(userId);
        List<GradeVo> list = (List<GradeVo>) result.getData();

        // 2. Prepare PDF
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=my_grades.pdf");

        try {
            Document document = new Document();
            PdfWriter writer = PdfWriter.getInstance(document, response.getOutputStream());
            document.open();

            // Fonts
            BaseFont bfChinese = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
            Font titleFont = new Font(bfChinese, 18, Font.BOLD);
            Font contentFont = new Font(bfChinese, 12, Font.NORMAL);

            // Title
            Paragraph title = new Paragraph("学生成绩单", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph("\n"));

            // Table
            PdfPTable table = new PdfPTable(3); // Course, Score, Exam Date
            table.setWidthPercentage(100);
            
            table.addCell(new Paragraph("课程名称", contentFont));
            table.addCell(new Paragraph("成绩", contentFont));
            table.addCell(new Paragraph("考试日期", contentFont));

            for (GradeVo vo : list) {
                table.addCell(new Paragraph(vo.getCourseName(), contentFont));
                table.addCell(new Paragraph(vo.getScore().toString(), contentFont));
                table.addCell(new Paragraph(vo.getExamDate() != null ? vo.getExamDate().toString() : "", contentFont));
            }
            document.add(table);

            // Watermark
            PdfContentByte under = writer.getDirectContentUnder();
            under.beginText();
            BaseFont bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.EMBEDDED);
            under.setFontAndSize(bfChinese, 40); // Use Chinese font for watermark too
            under.setTextMatrix(30, 30);
            
            PdfGState gs = new PdfGState();
            gs.setFillOpacity(0.2f);
            under.setGState(gs);
            
            // Fetch student name for watermark
            String watermarkText = "仅供个人使用";
            if (!list.isEmpty()) {
                watermarkText = list.get(0).getStudentName() + " - " + watermarkText;
            } else {
                 // Fallback if list is empty, try to fetch student name directly
                 LambdaQueryWrapper<Student> studentWrapper = new LambdaQueryWrapper<>();
                 studentWrapper.eq(Student::getUserId, userId);
                 Student student = studentMapper.selectOne(studentWrapper);
                 if (student != null) {
                     watermarkText = student.getName() + " - " + "仅供个人使用";
                 }
            }

            // Rotate and add watermark
            for (int i=0; i<3; i++) {
                for (int j=0; j<4; j++) {
                     under.showTextAligned(Element.ALIGN_CENTER, watermarkText, 
                         100 + i*300, 100 + j*300, 45);
                }
            }
            
            under.endText();

            document.close();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("导出PDF失败");
        }
    }

    @Override
    @Transactional
    public Result addBatch(List<Grade> grades) {
        // Verify permission
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
            String teacherName = (String) claims.get("name");
            List<Long> courseIds = grades.stream().map(Grade::getCourseId).distinct().collect(Collectors.toList());
            if (!courseIds.isEmpty()) {
                LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
                wrapper.in(Course::getId, courseIds);
                wrapper.eq(Course::getTeacherName, teacherName);
                Long count = courseMapper.selectCount(wrapper);
                if (count != courseIds.size()) {
                     throw new RuntimeException("包含非任教课程，无法录入");
                }
            }
        }

        List<Long> studentIds = grades.stream().map(Grade::getStudentId).distinct().collect(Collectors.toList());
        List<Long> batchCourseIds = grades.stream().map(Grade::getCourseId).distinct().collect(Collectors.toList());
        List<Grade> existingGrades = java.util.Collections.emptyList();
        if (!studentIds.isEmpty() && !batchCourseIds.isEmpty()) {
            LambdaQueryWrapper<Grade> existingWrapper = new LambdaQueryWrapper<>();
            existingWrapper.in(Grade::getStudentId, studentIds).in(Grade::getCourseId, batchCourseIds);
            existingGrades = list(existingWrapper);
        }

        java.util.Set<String> existingKeys = existingGrades.stream()
                .map(item -> item.getStudentId() + "-" + item.getCourseId())
                .collect(Collectors.toSet());

        List<Grade> toSave = grades.stream()
                .filter(item -> !existingKeys.contains(item.getStudentId() + "-" + item.getCourseId()))
                .collect(Collectors.toList());

        if (!toSave.isEmpty()) {
            saveBatch(toSave);
        }
        
        // Clear Stats Cache
        clearStatsCache();
        
        return Result.success();
    }

    @Override
    public Result updateGrade(Grade grade) {
        // Verify permission
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
             String teacherName = (String) claims.get("name");
             Course course = courseMapper.selectById(grade.getCourseId());
             if (course == null || !teacherName.equals(course.getTeacherName())) {
                 throw new RuntimeException("无权修改非任教课程成绩");
             }
        }
        
        updateById(grade);
        
        // Clear Stats Cache
        clearStatsCache();
        
        return Result.success();
    }
    
    private void clearStatsCache() {
        try {
            java.util.Set<String> keys = redisTemplate.keys("stats:*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            // Log error
        }
    }

    @Override
    public Result getMyGrades(Long userId) {
        // Find student by userId
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Student::getUserId, userId);
        Student student = studentMapper.selectOne(wrapper);
        if (student == null) {
            return Result.error("未找到学生信息");
        }
        // Strict check: Is current user this user?
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null) {
            Long currentId = Long.valueOf(claims.get("id").toString());
            String role = (String) claims.get("role");
            if (RoleEnum.STUDENT.name().equals(role) && !currentId.equals(userId)) {
                 return Result.error("只能查看自己的成绩");
            }
        }

        List<GradeVo> list = gradeMapper.selectGradeList(null, null, null, student.getId(), null);
        return Result.success(list);
    }

    @Override
    public Result getStats(String className, Long courseId) {
        // Cache Key
        String key = "stats:" + (className != null ? className : "all") + ":" + (courseId != null ? courseId : "all");
        
        // Try Get from Cache
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return Result.success(new ObjectMapper().readValue(cached, Map.class));
            }
        } catch (Exception e) {
            // Redis error, skip
        }

        List<Long> courseIds = null;
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
             String teacherName = (String) claims.get("name");
             LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
             wrapper.eq(Course::getTeacherName, teacherName);
             List<Course> courses = courseMapper.selectList(wrapper);
             if (courses.isEmpty()) return Result.success(new HashMap<>());
             courseIds = courses.stream().map(Course::getId).collect(Collectors.toList());
             
             if (courseId != null && !courseIds.contains(courseId)) {
                 throw new RuntimeException("无权查看非任教课程统计");
             }
        }

        List<GradeVo> list = gradeMapper.selectGradeList(null, className, courseId, null, courseIds);
        if (list.isEmpty()) {
            return Result.success(new HashMap<>());
        }
        
        double sum = list.stream().mapToDouble(g -> g.getScore().doubleValue()).sum();
        double avg = sum / list.size();
        double max = list.stream().mapToDouble(g -> g.getScore().doubleValue()).max().orElse(0);
        double min = list.stream().mapToDouble(g -> g.getScore().doubleValue()).min().orElse(0);
        long passCount = list.stream().filter(g -> g.getScore().doubleValue() >= 60).count();
        double passRate = (double) passCount / list.size();

        Map<String, Object> stats = new HashMap<>();
        stats.put("avg", String.format("%.2f", avg));
        stats.put("max", max);
        stats.put("min", min);
        stats.put("passRate", String.format("%.2f", passRate));
        stats.put("count", list.size());
        
        // Set Cache
        try {
            redisTemplate.opsForValue().set(key, new ObjectMapper().writeValueAsString(stats), 2, TimeUnit.HOURS);
        } catch (Exception e) {
            // Redis error, skip
        }
        
        return Result.success(stats);
    }

    @Override
    @Transactional(readOnly = true)
    public void exportGrades(jakarta.servlet.http.HttpServletResponse response, String studentName, String className, Long courseId) throws java.io.IOException {
        // 1. Permission Check
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        List<Long> courseIds = null;
        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
            String teacherName = (String) claims.get("name");
            LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Course::getTeacherName, teacherName);
            List<Course> courses = courseMapper.selectList(wrapper);
            if (courses.isEmpty()) {
                 // No courses, export empty
                 response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                 response.setCharacterEncoding("utf-8");
                 String fileName = URLEncoder.encode("学生成绩", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
                 response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
                 EasyExcel.write(response.getOutputStream(), GradeExportVo.class).sheet("成绩").doWrite(new java.util.ArrayList<>());
                 return;
            }
            courseIds = courses.stream().map(Course::getId).collect(Collectors.toList());
            if (courseId != null && !courseIds.contains(courseId)) {
                throw new RuntimeException("无权导出非任教课程成绩");
            }
        }
        
        // 2. Fetch Data
        List<GradeVo> list = gradeMapper.selectGradeList(studentName, className, courseId, null, courseIds);
        
        // 3. Transform to ExportVo
        List<GradeExportVo> exportList = list.stream().map(item -> {
            GradeExportVo vo = new GradeExportVo();
            vo.setStudentName(item.getStudentName());
            vo.setStudentNo(item.getStudentNo());
            vo.setClassName(item.getClassName());
            vo.setCourseName(item.getCourseName());
            vo.setScore(item.getScore());
            vo.setExamDate(item.getExamDate());
            return vo;
        }).collect(Collectors.toList());
        
        // 4. Write Excel
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("学生成绩", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
        
        EasyExcel.write(response.getOutputStream(), GradeExportVo.class).sheet("成绩").doWrite(exportList);
    }
}
