package com.hqyj.todo.tool;

import com.hqyj.todo.model.TodoItem;
import com.hqyj.todo.model.TodoRequest;
import com.hqyj.todo.service.TodoService;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 供 Agent 调用的待办工具。
 * 当前用户 ID 由调用方通过 ChatClient.toolContext(Map.of("userId", ...)) 传入，
 * 不接受模型自行编造 userId。
 */
@Component
public class TodoTools {

    private static final String USER_ID_KEY = "userId";

    private final TodoService todoService;

    public TodoTools(TodoService todoService) {
        this.todoService = todoService;
    }

    @Tool(
            name = "createTodo",
            description = "创建一条待办/日程。需要用户明确要求新增待办时调用。"
    )
    public String createTodo(
            @ToolParam(description = "待办标题，不能为空")
            String title,

            @ToolParam(description = "待办详细描述，可为空", required = false)
            String description,

            @ToolParam(description = "截止时间，格式 yyyy-MM-dd HH:mm，可为空", required = false)
            String dueDate,

            ToolContext toolContext) {

        Long userId = currentUserId(toolContext);
        if (userId == null) {
            return "创建失败：未获取到当前登录用户";
        }
        try {
            TodoItem item = todoService.create(
                    userId, new TodoRequest(title, description, dueDate, false));
            return "创建成功：ID=" + item.id()
                    + "，标题=" + item.title()
                    + (item.dueDate() == null ? "" : "，截止=" + item.dueDate().replace('T', ' '));
        } catch (IllegalArgumentException e) {
            return "创建失败：" + e.getMessage();
        }
    }

    @Tool(
            name = "listTodos",
            description = "查询当前用户的待办列表，可按状态筛选。"
    )
    public String listTodos(
            @ToolParam(description = "筛选状态：all（全部）、active（未完成）、completed（已完成）", required = false)
            String status,

            ToolContext toolContext) {

        Long userId = currentUserId(toolContext);
        if (userId == null) {
            return "查询失败：未获取到当前登录用户";
        }
        String filter = (status == null || status.isBlank()) ? "all" : status.trim();
        if (!"all".equals(filter) && !"active".equals(filter) && !"completed".equals(filter)) {
            return "查询失败：status 只能是 all、active 或 completed";
        }

        List<TodoItem> items = todoService.list(userId, filter);
        if (items.isEmpty()) {
            return "当前没有符合条件的待办";
        }

        StringBuilder sb = new StringBuilder("共 " + items.size() + " 条待办：\n");
        for (TodoItem item : items) {
            sb.append("- ID=").append(item.id())
                    .append("，").append(item.title())
                    .append("，").append(item.completed() ? "已完成" : "未完成");
            if (item.dueDate() != null) {
                sb.append("，截止 ").append(item.dueDate().replace('T', ' '));
            }
            if (item.description() != null) {
                sb.append("，描述：").append(item.description());
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    @Tool(
            name = "updateTodoStatus",
            description = "把某条待办标记为已完成或恢复为未完成。"
    )
    public String updateTodoStatus(
            @ToolParam(description = "待办 ID")
            Long id,

            @ToolParam(description = "true 表示标记完成，false 表示恢复未完成")
            Boolean completed,

            ToolContext toolContext) {

        Long userId = currentUserId(toolContext);
        if (userId == null) {
            return "更新失败：未获取到当前登录用户";
        }
        if (id == null || completed == null) {
            return "更新失败：待办 ID 和完成状态不能为空";
        }
        TodoItem item = todoService.update(
                userId, id, new TodoRequest(null, null, null, completed));
        if (item == null) {
            return "更新失败：待办不存在";
        }
        return "更新成功：ID=" + item.id() + "，标题=" + item.title()
                + "，状态=" + (item.completed() ? "已完成" : "未完成");
    }

    @Tool(
            name = "deleteTodo",
            description = "删除某条待办。需要用户明确要求删除时调用。"
    )
    public String deleteTodo(
            @ToolParam(description = "待办 ID")
            Long id,

            ToolContext toolContext) {

        Long userId = currentUserId(toolContext);
        if (userId == null) {
            return "删除失败：未获取到当前登录用户";
        }
        if (id == null) {
            return "删除失败：待办 ID 不能为空";
        }
        return todoService.delete(userId, id)
                ? "删除成功：ID=" + id
                : "删除失败：待办不存在";
    }

    /**
     * 从 ToolContext 取调用方注入的 userId，兼容 Number 和 String 两种类型。
     */
    private Long currentUserId(ToolContext toolContext) {
        if (toolContext == null) {
            return null;
        }
        Object raw = toolContext.getContext().get(USER_ID_KEY);
        if (raw instanceof Number number) {
            return number.longValue();
        }
        if (raw instanceof String text && !text.isBlank()) {
            try {
                return Long.valueOf(text.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
