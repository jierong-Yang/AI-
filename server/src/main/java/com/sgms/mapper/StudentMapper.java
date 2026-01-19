package com.sgms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgms.pojo.Student;
import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {
    @Select("SELECT DISTINCT class_name FROM student WHERE class_name IS NOT NULL AND class_name != ''")
    List<String> selectDistinctClasses();
}
