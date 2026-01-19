package com.sgms.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("attendance")
public class Attendance {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    @NotNull(message = "学生ID不能为空")
    private Long studentId;
    
    @NotNull(message = "课程ID不能为空")
    private Long courseId;
    
    @NotNull(message = "考勤日期不能为空")
    private LocalDate attendanceDate;
    
    /**
     * 1-Present, 2-Late, 3-Early Leave, 4-Leave, 5-Absent
     */
    @NotNull(message = "考勤状态不能为空")
    @Min(value = 1, message = "考勤状态取值不正确")
    @Max(value = 5, message = "考勤状态取值不正确")
    private Integer status;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String studentName;
    
    @TableField(exist = false)
    private String studentNo;
    
    @TableField(exist = false)
    private String className;
}
