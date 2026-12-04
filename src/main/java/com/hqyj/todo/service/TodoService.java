package com.hqyj.todo.service;

import com.hqyj.todo.model.TodoItem;
import com.hqyj.todo.model.TodoRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 待办/日程的数据访问与业务校验。所有操作都按 user_id 隔离。
 */
@Service
public class TodoService {

    private static final int TITLE_MAX = 200;
    private static final int DESCRIPTION_MAX = 2000;

    private static final DateTimeFormatter API_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter TEXT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter MINUTE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter SECOND_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final String SELECT_COLUMNS =
            "SELECT id, title, description, due_date, completed, created_at, updated_at "
                    + "FROM todo_item WHERE user_id = ?";

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<TodoItem> rowMapper = (rs, rowNum) -> {
        Timestamp due = rs.getTimestamp("due_date");
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new TodoItem(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("description"),
                due == null ? null : due.toLocalDateTime().format(API_FORMAT),
                rs.getBoolean("completed"),
                created == null ? null : created.toLocalDateTime().format(TEXT_FORMAT),
                updated == null ? null : updated.toLocalDateTime().format(TEXT_FORMAT)
        );
    };

    public TodoService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 查询当前用户的待办。status 取值 all / active / completed。
     */
    public List<TodoItem> list(Long userId, String status) {
        String sql = SELECT_COLUMNS;
        if ("active".equals(status)) {
            sql += " AND completed = 0";
        } else if ("completed".equals(status)) {
            sql += " AND completed = 1";
        }
        sql += " ORDER BY completed ASC, due_date IS NULL ASC, due_date ASC, id DESC";
        return jdbcTemplate.query(sql, rowMapper, userId);
    }

    /**
     * 按用户和 ID 查询，查不到返回 null。
     */
    public TodoItem get(Long userId, Long id) {
        List<TodoItem> rows = jdbcTemplate.query(
                SELECT_COLUMNS + " AND id = ?", rowMapper, userId, id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public TodoItem create(Long userId, TodoRequest request) {
        String title = requireTitle(request.title());
        String description = normalizeDescription(request.description());
        LocalDateTime due = parseDueDate(request.dueDate());

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO todo_item (user_id, title, description, due_date, completed) "
                            + "VALUES (?, ?, ?, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setString(2, title);
            ps.setString(3, description);
            if (due == null) {
                ps.setNull(4, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(4, Timestamp.valueOf(due));
            }
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("创建待办失败：未获得主键");
        }
        return get(userId, key.longValue());
    }

    /**
     * 部分更新：请求中为 null 的字段保持原值；dueDate 为空字符串表示清空。
     * 待办不存在或不属于当前用户时返回 null。
     */
    public TodoItem update(Long userId, Long id, TodoRequest request) {
        TodoItem existing = get(userId, id);
        if (existing == null) {
            return null;
        }

        String title = request.title() == null
                ? existing.title()
                : requireTitle(request.title());
        String description = request.description() == null
                ? existing.description()
                : normalizeDescription(request.description());
        LocalDateTime due = request.dueDate() == null
                ? parseApiDate(existing.dueDate())
                : parseDueDate(request.dueDate());
        boolean completed = request.completed() == null
                ? existing.completed()
                : request.completed();

        jdbcTemplate.update(
                "UPDATE todo_item SET title = ?, description = ?, due_date = ?, completed = ? "
                        + "WHERE id = ? AND user_id = ?",
                title,
                description,
                due == null ? null : Timestamp.valueOf(due),
                completed,
                id,
                userId);

        return get(userId, id);
    }

    /**
     * 删除当前用户的一条待办，返回是否删除成功。
     */
    public boolean delete(Long userId, Long id) {
        return jdbcTemplate.update(
                "DELETE FROM todo_item WHERE id = ? AND user_id = ?", id, userId) > 0;
    }

    private String requireTitle(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("待办标题不能为空");
        }
        String title = value.trim();
        if (title.length() > TITLE_MAX) {
            throw new IllegalArgumentException("待办标题不能超过 " + TITLE_MAX + " 个字符");
        }
        return title;
    }

    private String normalizeDescription(String value) {
        if (value == null) {
            return null;
        }
        String description = value.trim();
        if (description.isEmpty()) {
            return null;
        }
        if (description.length() > DESCRIPTION_MAX) {
            throw new IllegalArgumentException("待办描述不能超过 " + DESCRIPTION_MAX + " 个字符");
        }
        return description;
    }

    /**
     * 接受 yyyy-MM-dd、yyyy-MM-dd HH:mm(:ss) 或 yyyy-MM-ddTHH:mm(:ss)。
     */
    private LocalDateTime parseDueDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim().replace('T', ' ');
        try {
            if (text.length() == DATE_FORMAT.format(LocalDate.now()).length()) {
                return LocalDate.parse(text, DATE_FORMAT).atStartOfDay();
            }
            if (text.length() == SECOND_FORMAT.format(LocalDateTime.now()).length()) {
                return LocalDateTime.parse(text, SECOND_FORMAT);
            }
            return LocalDateTime.parse(text, MINUTE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("截止时间格式不正确，应为 yyyy-MM-dd HH:mm");
        }
    }

    private LocalDateTime parseApiDate(String value) {
        return value == null ? null : LocalDateTime.parse(value, API_FORMAT);
    }
}
