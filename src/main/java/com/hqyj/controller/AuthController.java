package com.hqyj.controller;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(5);
    private static final Duration TOKEN_TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redis;

    public AuthController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * 生成验证码。演示环境直接返回验证码，生产环境应通过短信发送。
     */
    @GetMapping("/captcha")
    public String captcha(@RequestParam String phone) {
        if (phone == null || phone.isBlank()) {
            return "手机号不能为空";
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        redis.opsForValue().set("captcha:" + phone.trim(), code, CAPTCHA_TTL);
        return code;
    }

    /**
     * 校验验证码，成功后生成 token 并写入 Redis。
     */
    @PostMapping("/login")
    public String login(@RequestParam String phone, @RequestParam String code) {
        String key = "captcha:" + phone.trim();
        String saved = redis.opsForValue().get(key);
        if (saved == null) {
            return "验证码已过期，请重新获取";
        }
        if (!saved.equals(code)) {
            return "验证码错误";
        }

        redis.delete(key);

        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set("token:" + token, phone.trim(), TOKEN_TTL);
        return token;
    }

    /**
     * 根据请求头 token 返回当前用户。
     */
    @GetMapping("/me")
    public String me(@RequestHeader(value = "token", required = false) String token) {
        if (token == null || token.isBlank()) {
            return "未登录";
        }
        String phone = redis.opsForValue().get("token:" + token);
        return phone == null ? "未登录" : "当前用户：" + phone;
    }
}