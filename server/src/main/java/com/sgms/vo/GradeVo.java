package com.sgms.vo;

import com.sgms.pojo.Grade;
import lombok.Data;

@Data
public class GradeVo extends Grade {
    private String studentName;
    private String studentNo;
    private String className;
    private String courseName;
}
