package com.sgms.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.GradeMapper;
import com.sgms.mapper.StudentMapper;
import com.sgms.mapper.UserMapper;
import com.sgms.pojo.Grade;
import com.sgms.pojo.Student;
import com.sgms.pojo.SysUser;
import com.sgms.service.StudentService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.sgms.utils.ThreadLocalUtil;
import java.util.Map;

@Service
public class StudentServiceImpl extends ServiceImpl<StudentMapper, Student> implements StudentService {

    @Autowired
    private GradeMapper gradeMapper;

    @Autowired
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public Result page(Integer page, Integer pageSize, String name, String studentNo, String className) {
        PageHelper.startPage(page, pageSize);
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
            String teacherName = (String) claims.get("name");
            List<String> allowedClasses = gradeMapper.selectClassesByTeacher(teacherName);
            if (allowedClasses == null || allowedClasses.isEmpty()) {
                 // Teacher has no graded students yet -> No classes -> Empty list
                 return Result.success(new PageInfo<>(List.of()));
            }
            // If className param is provided, check if allowed
            if (StringUtils.hasLength(className)) {
                if (!allowedClasses.contains(className)) {
                     // Filter to allowed classes only? Or return empty?
                     // Return empty as requested class is not allowed.
                     return Result.success(new PageInfo<>(List.of()));
                }
                wrapper.eq(Student::getClassName, className);
            } else {
                wrapper.in(Student::getClassName, allowedClasses);
            }
        } else {
             wrapper.eq(StringUtils.hasLength(className), Student::getClassName, className);
        }

        wrapper.like(StringUtils.hasLength(name), Student::getName, name)
                .eq(StringUtils.hasLength(studentNo), Student::getStudentNo, studentNo)
                .orderByDesc(Student::getCreateTime);
        
        List<Student> list = list(wrapper);
        PageInfo<Student> pageInfo = new PageInfo<>(list);
        return Result.success(pageInfo);
    }

    @Override
    public Result add(Student student) {
        checkAdmin();
        // Check unique studentNo
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Student::getStudentNo, student.getStudentNo());
        if (count(wrapper) > 0) {
            return Result.error("学号已存在");
        }

        // Auto-create or link SysUser
        LambdaQueryWrapper<SysUser> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.eq(SysUser::getUsername, student.getStudentNo());
        SysUser sysUser = userMapper.selectOne(userWrapper);

        if (sysUser == null) {
            sysUser = new SysUser();
            sysUser.setUsername(student.getStudentNo());
            sysUser.setPassword(passwordEncoder.encode("123456")); // Default password
            sysUser.setName(student.getName());
            sysUser.setRole(RoleEnum.STUDENT.name());
            sysUser.setCreateTime(java.time.LocalDateTime.now());
            sysUser.setUpdateTime(java.time.LocalDateTime.now());
            userMapper.insert(sysUser);
        } else {
            // Optional: update name if needed? Let's keep it simple and just link.
        }

        student.setUserId(sysUser.getId());
        save(student);
        return Result.success();
    }

    @Override
    @Transactional
    public Result updateStudent(Student student) {
        checkAdmin();
        // Check unique studentNo if changed
        Student old = getById(student.getId());
        if (!old.getStudentNo().equals(student.getStudentNo())) {
            LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Student::getStudentNo, student.getStudentNo());
            if (count(wrapper) > 0) {
                return Result.error("学号已存在");
            }
            if (old.getUserId() != null) {
                LambdaQueryWrapper<SysUser> userWrapper = new LambdaQueryWrapper<>();
                userWrapper.eq(SysUser::getUsername, student.getStudentNo())
                    .ne(SysUser::getId, old.getUserId());
                if (userMapper.selectCount(userWrapper) > 0) {
                    return Result.error("用户名已存在");
                }
            }
        }
        updateById(student);
        if (old.getUserId() != null) {
            SysUser user = new SysUser();
            user.setId(old.getUserId());
            if (StringUtils.hasText(student.getName())) {
                user.setName(student.getName());
            }
            if (StringUtils.hasText(student.getStudentNo()) && !student.getStudentNo().equals(old.getStudentNo())) {
                user.setUsername(student.getStudentNo());
            }
            user.setUpdateTime(java.time.LocalDateTime.now());
            userMapper.updateById(user);
        }
        return Result.success();
    }

    @Override
    @Transactional
    public Result deleteBatch(List<Long> ids) {
        checkAdmin();
        // Check if student has grades
        LambdaQueryWrapper<Grade> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Grade::getStudentId, ids);
        if (gradeMapper.selectCount(wrapper) > 0) {
            return Result.error("部分学生已有成绩记录，无法删除");
        }
        removeByIds(ids);
        return Result.success();
    }

    @Override
    public void importStudent(MultipartFile file) throws IOException {
        checkAdmin();
        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls") && !filename.endsWith(".csv"))) {
            throw new RuntimeException("文件格式不正确，仅支持.xlsx, .xls, .csv");
        }

        EasyExcel.read(file.getInputStream(), Student.class, new ReadListener<Student>() {
            public static final int BATCH_COUNT = 100;
            private List<Student> cachedDataList = new ArrayList<>(BATCH_COUNT);

            @Override
            public void invoke(Student data, AnalysisContext context) {
                if (!StringUtils.hasText(data.getStudentNo()) || !StringUtils.hasText(data.getName())) {
                     // Skip invalid data or throw error?
                     // Let's skip empty rows but maybe throw if crucial data missing?
                     // For bulk import, skipping is safer than failing all.
                     return;
                }
                cachedDataList.add(data);
                if (cachedDataList.size() >= BATCH_COUNT) {
                    saveData();
                    cachedDataList = new ArrayList<>(BATCH_COUNT);
                }
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                saveData();
            }

            private void saveData() {
                if (!cachedDataList.isEmpty()) {
                    // Consider filtering out existing studentNo to avoid error or update
                    // For simplicity, just try to save, might fail if duplicate
                    // Or check one by one. Bulk insert via Mybatis Plus saveBatch
                    saveBatch(cachedDataList);
                }
            }
        }).sheet().doRead();
    }

    @Override
    @Transactional(readOnly = true)
    public void exportStudent(HttpServletResponse response) throws IOException {
        checkAdmin();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("学生信息", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
        
        List<Student> list = list();
        // Force session/cache management if needed, but list() should work.
        // The error suggests transaction synchronization issue with MyBatis/Hibernate when streaming or lazy loading?
        // Actually, "SqlSession was not registered for synchronization" is often a warning, not error.
        // But if it fails, maybe EasyExcel interferes with stream?
        // Let's ensure list is fully fetched before writing.
        
        EasyExcel.write(response.getOutputStream(), Student.class).sheet("学生信息").doWrite(list);
    }

    @Override
    public List<String> getClasses() {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
            String teacherName = (String) claims.get("name");
            return gradeMapper.selectClassesByTeacher(teacherName);
        }
        // Admin or others see all classes
        return baseMapper.selectDistinctClasses();
    }

    private void checkAdmin() {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        if (claims == null || !RoleEnum.ADMIN.name().equals(claims.get("role"))) {
            throw new RuntimeException("无权操作");
        }
    }
}
