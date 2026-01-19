package com.sgms.aop;

import com.sgms.annotation.RateLimiter;
import com.sgms.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.concurrent.TimeUnit;

@Aspect
@Component
public class RateLimiterAspect {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Around("@annotation(rateLimiter)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, RateLimiter rateLimiter) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String ip = request.getRemoteAddr();
        String method = joinPoint.getSignature().toShortString();
        String key = "rate_limit:" + method + ":" + ip;

        try {
            long count = redisTemplate.opsForValue().increment(key, 1);
            if (count == 1) {
                redisTemplate.expire(key, rateLimiter.time(), TimeUnit.SECONDS);
            }

            if (count > rateLimiter.count()) {
                throw new RuntimeException("访问过于频繁，请稍后再试");
            }
        } catch (org.springframework.data.redis.RedisConnectionFailureException | io.lettuce.core.RedisConnectionException e) {
            // Redis unavailable, skip rate limiting or log warning
            System.err.println("Redis连接失败，限流功能暂时失效: " + e.getMessage());
        } catch (RuntimeException e) {
             if ("访问过于频繁，请稍后再试".equals(e.getMessage())) {
                 throw e;
             }
             // Other Redis errors
        }

        return joinPoint.proceed();
    }
}
