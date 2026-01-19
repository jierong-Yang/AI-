package com.sgms.pojo;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Student {
    @TableId(type = IdType.AUTO)
    @ExcelIgnore
    private Long id;
    
    @ExcelProperty("学号")
    @NotBlank(message = "学号不能为空")
    @Size(max = 20, message = "学号长度不能超过20")
    private String studentNo;
    
    @ExcelProperty("姓名")
    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过50")
    private String name;
    
    @ExcelProperty("性别(1男2女)")
    @NotNull(message = "性别不能为空")
    @Min(value = 1, message = "性别取值不正确")
    @Max(value = 2, message = "性别取值不正确")
    private Integer gender; // 1:Male, 2:Female
    
    @ExcelProperty("年龄")
    @Min(value = 10, message = "年龄不能小于10")
    @Max(value = 100, message = "年龄不能大于100")
    private Integer age;
    
    @ExcelProperty("联系电话")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
    
    @ExcelProperty("班级")
    @NotBlank(message = "班级不能为空")
    @Size(max = 50, message = "班级长度不能超过50")
    private String className;
    
    @ExcelIgnore
    private Long userId; // Linked sys_user id
    
    @ExcelIgnore
    private LocalDateTime createTime;
    
    @ExcelIgnore
    private LocalDateTime updateTime;
}
