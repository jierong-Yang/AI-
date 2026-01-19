package com.sgms.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sgms.common.Result;
import com.sgms.utils.JwtUtils;
import com.sgms.utils.ThreadLocalUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
public class LoginCheckInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) throws Exception {
        String url = req.getRequestURL().toString();
        log.info("Request URL: {}", url);

        String jwt = req.getHeader("Authorization");
        if (!StringUtils.hasLength(jwt)) {
            log.info("Token is empty");
            errorResponse(resp);
            return false;
        }

        try {
            Claims claims = JwtUtils.parseJwt(jwt);
            ThreadLocalUtil.set(claims); // Store user info
            return true;
        } catch (Exception e) {
            log.info("Token parse failed");
            errorResponse(resp);
            return false;
        }
    }

    private void errorResponse(HttpServletResponse resp) throws Exception {
        resp.setContentType("application/json;charset=utf-8");
        Result error = Result.error(401, "未登录");
        String json = new ObjectMapper().writeValueAsString(error);
        resp.getWriter().write(json);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        ThreadLocalUtil.remove();
    }
}
