package com.sgms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sgms.common.Result;
import com.sgms.dto.LoginDto;
import com.sgms.mapper.UserMapper;
import com.sgms.pojo.SysUser;
import com.sgms.service.UserService;
import com.sgms.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public String login(LoginDto loginDto) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, loginDto.getUsername());
        SysUser user = userMapper.selectOne(wrapper);

        if (user == null) {
            throw new RuntimeException("账号不存在");
        }

        if (!passwordEncoder.matches(loginDto.getPassword(), user.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("username", user.getUsername());
        claims.put("role", user.getRole());
        claims.put("name", user.getName());

        return JwtUtils.generateJwt(claims);
    }

    @Override
    public Result page(Integer page, Integer pageSize, String name) {
        Page<SysUser> pageInfo = new Page<>(page, pageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), SysUser::getName, name);
        wrapper.orderByDesc(SysUser::getCreateTime);
        userMapper.selectPage(pageInfo, wrapper);
        
        // Hide password
        pageInfo.getRecords().forEach(u -> u.setPassword(null));
        
        return Result.success(Map.of("total", pageInfo.getTotal(), "list", pageInfo.getRecords()));
    }

    @Override
    public Result add(SysUser user) {
        if (!StringUtils.hasText(user.getPassword())) {
            return Result.error("密码不能为空");
        }
        // Check if username exists
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, user.getUsername());
        if (userMapper.selectCount(wrapper) > 0) {
            return Result.error("用户名已存在");
        }
        
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return Result.success();
    }

    @Override
    public Result update(SysUser user) {
        user.setUpdateTime(LocalDateTime.now());
        if (StringUtils.hasText(user.getPassword())) {
             user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
             user.setPassword(null); // Don't update password if empty
        }
        userMapper.updateById(user);
        return Result.success();
    }

    @Override
    public Result delete(Long id) {
        userMapper.deleteById(id);
        return Result.success();
    }
}
