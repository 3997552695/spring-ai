package com.hqyj.todo.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * /todo/** 的登录校验，解析结果放入 request attribute 供 Controller 使用。
 */
@Component
public class TodoAuthInterceptor implements HandlerInterceptor {

    public static final String USER_ID_ATTRIBUTE = "todo.userId";

    private final CurrentUserService currentUserService;

    public TodoAuthInterceptor(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws IOException {
        // CORS 预检请求不带业务头，直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        try {
            Long userId = currentUserService.resolve(request.getHeader("token"));
            if (userId == null) {
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "未登录或登录已过期");
                return false;
            }
            request.setAttribute(USER_ID_ATTRIBUTE, userId);
            return true;
        } catch (RedisConnectionFailureException e) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "认证服务暂不可用，请稍后重试");
            return false;
        }
    }

    private void writeError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        PrintWriter writer = response.getWriter();
        writer.write("{\"success\":false,\"message\":\"" + message + "\"}");
        writer.flush();
    }
}
