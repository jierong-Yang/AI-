package com.sgms.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Grade {
    @TableId(type = IdType.AUTO)
    private Long id;
    @NotNull(message = "学生ID不能为空")
    private Long studentId;
    @NotNull(message = "课程ID不能为空")
    private Long courseId;
    @NotNull(message = "成绩不能为空")
    @DecimalMin(value = "0", message = "成绩不能小于0")
    @DecimalMax(value = "100", message = "成绩不能大于100")
    private BigDecimal score;
    private LocalDate examDate;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
