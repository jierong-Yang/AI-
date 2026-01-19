package com.sgms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sgms.common.Result;
import com.sgms.pojo.Student;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface StudentService extends IService<Student> {
    Result page(Integer page, Integer pageSize, String name, String studentNo, String className);
    Result add(Student student);
    Result updateStudent(Student student);
    Result deleteBatch(List<Long> ids);
    void importStudent(MultipartFile file) throws IOException;
    void exportStudent(HttpServletResponse response) throws IOException;
    List<String> getClasses();
}
