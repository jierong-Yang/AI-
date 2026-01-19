package com.sgms.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class GradeExportVo {
    @ExcelProperty("姓名")
    private String studentName;
    
    @ExcelProperty("学号")
    private String studentNo;
    
    @ExcelProperty("班级")
    private String className;
    
    @ExcelProperty("课程")
    private String courseName;
    
    @ExcelProperty("分数")
    private BigDecimal score;
    
    @ExcelProperty("考试时间")
    private LocalDate examDate;
}
