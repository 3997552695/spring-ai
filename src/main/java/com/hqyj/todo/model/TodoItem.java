package com.hqyj.todo.model;

/**
 * 待办事项（对外返回结构，不暴露 user_id）。
 */
public record TodoItem(
        Long id,
        String title,
        String description,
        String dueDate,
        boolean completed,
        String createdAt,
        String updatedAt
) {
}
