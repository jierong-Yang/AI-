package com.sgms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgms.pojo.Grade;
import com.sgms.vo.GradeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface GradeMapper extends BaseMapper<Grade> {
    
    @Select("<script>" +
            "SELECT g.*, s.name as studentName, s.student_no as studentNo, s.class_name as className, c.name as courseName " +
            "FROM grade g " +
            "LEFT JOIN student s ON g.student_id = s.id " +
            "LEFT JOIN course c ON g.course_id = c.id " +
            "WHERE 1=1 " +
            "<if test='studentName != null and studentName != \"\"'> AND s.name LIKE CONCAT('%', #{studentName}, '%') </if>" +
            "<if test='className != null and className != \"\"'> AND s.class_name = #{className} </if>" +
            "<if test='courseId != null'> AND g.course_id = #{courseId} </if>" +
            "<if test='studentId != null'> AND g.student_id = #{studentId} </if>" +
            "<if test='courseIds != null and courseIds.size() > 0'>" +
            " AND g.course_id IN " +
            "<foreach item='item' index='index' collection='courseIds' open='(' separator=',' close=')'>" +
            "#{item}" +
            "</foreach>" +
            "</if>" +
            "ORDER BY g.create_time DESC" +
            "</script>")
    List<GradeVo> selectGradeList(@Param("studentName") String studentName, 
                                 @Param("className") String className, 
                                 @Param("courseId") Long courseId,
                                 @Param("studentId") Long studentId,
                                 @Param("courseIds") List<Long> courseIds);

    @Select("SELECT DISTINCT s.class_name " +
            "FROM grade g " +
            "JOIN course c ON g.course_id = c.id " +
            "JOIN student s ON g.student_id = s.id " +
            "WHERE c.teacher_name = #{teacherName}")
    List<String> selectClassesByTeacher(@Param("teacherName") String teacherName);
}
