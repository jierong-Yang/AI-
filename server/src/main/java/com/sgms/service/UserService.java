package com.sgms.service;

import com.sgms.common.Result;
import com.sgms.dto.LoginDto;
import com.sgms.pojo.SysUser;

public interface UserService {
    String login(LoginDto loginDto);
    Result page(Integer page, Integer pageSize, String name);
    Result add(SysUser user);
    Result update(SysUser user);
    Result delete(Long id);
}
