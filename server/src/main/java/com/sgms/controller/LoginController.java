package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.dto.LoginDto;
import com.sgms.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginController {

    @Autowired
    private UserService userService;

    @com.sgms.annotation.RateLimiter(time = 60, count = 5) // 5 requests per minute
    @PostMapping("/login")
    public Result login(@Valid @RequestBody LoginDto loginDto) {
        String token = userService.login(loginDto);
        return Result.success(token);
    }
}
