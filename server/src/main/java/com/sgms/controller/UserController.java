package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.pojo.SysUser;
import com.sgms.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@Validated
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       String name) {
        return userService.page(page, pageSize, name);
    }

    @com.sgms.annotation.Log(operation = "新增用户")
    @PostMapping
    public Result add(@Valid @RequestBody SysUser user) {
        return userService.add(user);
    }

    @com.sgms.annotation.Log(operation = "修改用户")
    @PutMapping
    public Result update(@Valid @RequestBody SysUser user) {
        return userService.update(user);
    }

    @com.sgms.annotation.Log(operation = "删除用户")
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        return userService.delete(id);
    }
}
