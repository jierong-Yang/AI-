package com.sgms.aop;

import com.sgms.annotation.Log;
import com.sgms.pojo.SysLog;
import com.sgms.service.SysLogService;
import com.sgms.utils.ThreadLocalUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;

@Slf4j
@Aspect
@Component
public class SysLogAspect {

    @Autowired
    private SysLogService sysLogService;

    @Around("@annotation(sysLog)")
    public Object recordLog(ProceedingJoinPoint joinPoint, Log sysLog) throws Throwable {
        long beginTime = System.currentTimeMillis();
        Object result = joinPoint.proceed();
        long endTime = System.currentTimeMillis();
        long executeTime = endTime - beginTime;

        // Get Request
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();

        SysLog logEntity = new SysLog();
        logEntity.setCreateTime(LocalDateTime.now());
        logEntity.setTime(executeTime);
        logEntity.setOperation(sysLog.operation());
        logEntity.setMethod(request.getMethod());
        
        // Args
        Object[] args = joinPoint.getArgs();
        String params = Arrays.toString(args);
        // Truncate if too long
        if (params.length() > 1000) {
            params = params.substring(0, 1000) + "...";
        }
        logEntity.setParams(params);

        // Username
        try {
            Claims claims = (Claims) ThreadLocalUtil.get();
            if (claims != null) {
                String username = (String) claims.get("username");
                logEntity.setUsername(username);
            }
        } catch (Exception e) {
            logEntity.setUsername("unknown");
        }

        // IP
        logEntity.setIp(request.getRemoteAddr());

        sysLogService.save(logEntity);

        return result;
    }
}
