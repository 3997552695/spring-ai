package com.hqyj.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DatabaseTools {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseTools(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Tool(
        name = "queryDatabase",
        description = "根据用户需求查询企业MySQL数据库中的数据，只能执行SELECT查询语句。"
    )
    public String queryDatabase(
        @ToolParam(description = "需要执行的SQL查询语句，只允许SELECT语句")
        String sql) {

        // 1. 非空校验
        if (sql == null || sql.isBlank()) {
            return "数据库查询失败：SQL语句不能为空";
        }

        // 2. 安全校验：只允许 SELECT
        String checkSql = sql.trim().toLowerCase();
        if (!checkSql.startsWith("select ")) {
            return "数据库查询失败：只允许执行SELECT查询";
        }

        // 禁止多条 SQL（防拼接注入）
        if (checkSql.contains(";")) {
            return "数据库查询失败：不允许执行多条SQL语句";
        }

        try {
            // 3. 执行查询：每行是一个 Map<列名, 值>
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql);
            if (result.isEmpty()) {
                return "查询成功，没有找到相关数据";
            }
            // 4. 结果转字符串返回给模型
            return "数据库查询成功，共查询到 " + result.size() + " 条数据：\n" + result.toString();
        } catch (Exception e) {
            return "数据库查询失败：" + e.getMessage();
        }
    }
}