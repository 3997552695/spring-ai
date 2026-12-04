package com.hqyj.todo.auth;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 当前用户解析：请求头 token → Redis token:&lt;token&gt; → 邮箱 → app_user.id。
 * 只信任 Redis 中的登录态，不接受前端传入的 userId。
 */
@Service
public class CurrentUserService {

    private final StringRedisTemplate redis;
    private final JdbcTemplate jdbcTemplate;

    public CurrentUserService(StringRedisTemplate redis, JdbcTemplate jdbcTemplate) {
        this.redis = redis;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 解析登录用户；token 缺失、过期或用户不存在时返回 null。
     * 注意：token 仅用于 Redis 查询，不写日志、不回显。
     */
    public Long resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String email = redis.opsForValue().get("token:" + token.trim());
        if (email == null) {
            return null;
        }
        List<Long> ids = jdbcTemplate.queryForList(
                "SELECT id FROM app_user WHERE email = ?", Long.class, email);
        return ids.isEmpty() ? null : ids.get(0);
    }
}
