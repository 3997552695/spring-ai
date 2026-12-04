package com.hqyj.todo.model;

/**
 * 新增/修改待办的请求体。
 * 修改时字段为 null 表示保持原值；dueDate 传空字符串表示清空截止时间。
 */
public record TodoRequest(
        String title,
        String description,
        String dueDate,
        Boolean completed
) {
}
