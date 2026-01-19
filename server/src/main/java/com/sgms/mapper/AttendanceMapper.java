package com.sgms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sgms.pojo.Attendance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AttendanceMapper extends BaseMapper<Attendance> {
    
    @Select("<script>" +
            "SELECT a.*, s.name as studentName, s.student_no as studentNo, s.class_name as className " +
            "FROM attendance a " +
            "LEFT JOIN student s ON a.student_id = s.id " +
            "WHERE 1=1 " +
            "<if test='name != null and name != \"\"'> AND s.name LIKE concat('%', #{name}, '%') </if>" +
            "<if test='className != null and className != \"\"'> AND s.class_name = #{className} </if>" +
            "ORDER BY a.attendance_date DESC, a.id DESC" +
            "</script>")
    List<Attendance> selectAttendanceList(String name, String className);
}
