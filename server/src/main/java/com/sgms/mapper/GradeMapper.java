package com.sgms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgms.pojo.Grade;
import com.sgms.vo.GradeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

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

    @Select("<script>" +
            "SELECT g.*, s.name as studentName, s.student_no as studentNo, s.class_name as className, c.name as courseName " +
            "FROM grade g " +
            "LEFT JOIN student s ON g.student_id = s.id " +
            "LEFT JOIN course c ON g.course_id = c.id " +
            "WHERE s.class_name = #{className} " +
            "AND g.exam_date IS NOT NULL " +
            "ORDER BY g.exam_date DESC, g.id DESC " +
            "LIMIT #{limit}" +
            "</script>")
    List<GradeVo> selectRecentGradesByClass(@Param("className") String className, @Param("limit") Integer limit);

    @Select("<script>" +
            "SELECT " +
            "  SUM(CASE WHEN g.score &lt; 60 THEN 1 ELSE 0 END) as below60, " +
            "  SUM(CASE WHEN g.score &gt;= 60 AND g.score &lt; 70 THEN 1 ELSE 0 END) as s60to69, " +
            "  SUM(CASE WHEN g.score &gt;= 70 AND g.score &lt; 80 THEN 1 ELSE 0 END) as s70to79, " +
            "  SUM(CASE WHEN g.score &gt;= 80 AND g.score &lt; 90 THEN 1 ELSE 0 END) as s80to89, " +
            "  SUM(CASE WHEN g.score &gt;= 90 THEN 1 ELSE 0 END) as above90 " +
            "FROM grade g " +
            "JOIN student s ON g.student_id = s.id " +
            "WHERE 1=1 " +
            "<if test='className != null and className != \"\"'> AND s.class_name = #{className} </if>" +
            "<if test='courseId != null'> AND g.course_id = #{courseId} </if>" +
            "</script>")
    Map<String, Object> selectGradeDistribution(@Param("className") String className,
                                                 @Param("courseId") Long courseId);

    @Select("<script>" +
            "SELECT " +
            "  COUNT(DISTINCT s.id) as totalStudents, " +
            "  COUNT(DISTINCT c.id) as totalCourses, " +
            "  ROUND(AVG(g.score), 2) as avgScore, " +
            "  ROUND(SUM(CASE WHEN g.score >= 60 THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2) as passRate " +
            "FROM grade g " +
            "JOIN student s ON g.student_id = s.id " +
            "JOIN course c ON g.course_id = c.id " +
            "WHERE 1=1 " +
            "<if test='teacherName != null and teacherName != \"\"'> AND c.teacher_name = #{teacherName} </if>" +
            "<if test='courseIds != null and courseIds.size() > 0'>" +
            " AND g.course_id IN <foreach item='id' collection='courseIds' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</if>" +
            "</script>")
    Map<String, Object> selectKpiOverview(@Param("teacherName") String teacherName,
                                           @Param("courseIds") List<Long> courseIds);

    @Select("<script>" +
            "SELECT g.*, s.name as studentName, s.student_no as studentNo, s.class_name as className, c.name as courseName " +
            "FROM grade g " +
            "LEFT JOIN student s ON g.student_id = s.id " +
            "LEFT JOIN course c ON g.course_id = c.id " +
            "WHERE g.course_id = #{courseId} " +
            "<if test='className != null and className != \"\"'> AND s.class_name = #{className} </if>" +
            "ORDER BY g.score DESC " +
            "LIMIT #{topN}" +
            "</script>")
    List<GradeVo> selectRankingByCourse(@Param("courseId") Long courseId,
                                         @Param("className") String className,
                                         @Param("topN") Integer topN);
}
