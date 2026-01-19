package com.sgms.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Course {
    @TableId(type = IdType.AUTO)
    private Long id;
    @NotBlank(message = "课程编号不能为空")
    @Size(max = 20, message = "课程编号长度不能超过20")
    private String courseNo;
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 50, message = "课程名称长度不能超过50")
    private String name;
    @NotBlank(message = "任课教师不能为空")
    @Size(max = 50, message = "任课教师长度不能超过50")
    private String teacherName;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
