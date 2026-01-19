package com.sgms.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过50")
    private String username;
    @Size(max = 100, message = "密码长度不能超过100")
    private String password;
    @NotBlank(message = "角色不能为空")
    @Size(max = 20, message = "角色长度不能超过20")
    private String role; // ADMIN, TEACHER, STUDENT
    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过50")
    private String name;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
