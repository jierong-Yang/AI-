package com.sgms.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_memory")
public class AiMemory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String role;
    private String type;
    private String content;
    private LocalDateTime createTime;
}
