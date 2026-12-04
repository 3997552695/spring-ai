package com.hqyj.todo.config;

import com.hqyj.todo.auth.TodoAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 仅注册待办模块自己的拦截器，不修改共享的 WebMvcConfig。
 */
@Configuration
public class TodoWebConfig implements WebMvcConfigurer {

    private final TodoAuthInterceptor todoAuthInterceptor;

    public TodoWebConfig(TodoAuthInterceptor todoAuthInterceptor) {
        this.todoAuthInterceptor = todoAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(todoAuthInterceptor)
                .addPathPatterns("/todo/**");
    }
}
