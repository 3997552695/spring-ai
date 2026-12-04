package com.hqyj.todo.controller;

import com.hqyj.todo.model.TodoItem;
import com.hqyj.todo.model.TodoRequest;
import com.hqyj.todo.service.TodoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 待办/日程接口，统一前缀 /todo。
 * 当前用户由 TodoAuthInterceptor 根据请求头 token 解析后放入 request attribute。
 */
@RestController
@RequestMapping("/todo")
public class TodoController {

    private static final String USER_ID = "todo.userId";

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    /**
     * GET /todo/list?status=all|active|completed
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> list(
            @RequestAttribute(USER_ID) Long userId,
            @RequestParam(defaultValue = "all") String status) {

        if (!"all".equals(status) && !"active".equals(status) && !"completed".equals(status)) {
            return error(HttpStatus.BAD_REQUEST, "status 只能是 all、active 或 completed");
        }
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", todoService.list(userId, status)
        ));
    }

    /**
     * POST /todo  body: {"title":"...","description":"...","dueDate":"2026-12-05T14:30"}
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @RequestAttribute(USER_ID) Long userId,
            @RequestBody(required = false) TodoRequest request) {

        if (request == null) {
            return error(HttpStatus.BAD_REQUEST, "请求体不能为空");
        }
        try {
            TodoItem item = todoService.create(userId, request);
            return ResponseEntity.ok(Map.of("success", true, "data", item));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /**
     * PUT /todo/{id}  body 中为 null 的字段保持原值，dueDate 传 "" 清空截止时间。
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @RequestAttribute(USER_ID) Long userId,
            @PathVariable Long id,
            @RequestBody(required = false) TodoRequest request) {

        if (request == null) {
            return error(HttpStatus.BAD_REQUEST, "请求体不能为空");
        }
        try {
            TodoItem item = todoService.update(userId, id, request);
            if (item == null) {
                return error(HttpStatus.NOT_FOUND, "待办不存在");
            }
            return ResponseEntity.ok(Map.of("success", true, "data", item));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /**
     * DELETE /todo/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(
            @RequestAttribute(USER_ID) Long userId,
            @PathVariable Long id) {

        if (!todoService.delete(userId, id)) {
            return error(HttpStatus.NOT_FOUND, "待办不存在");
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "已删除"));
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("success", false, "message", message));
    }
}
