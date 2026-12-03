package com.hqyj.controller;

import com.hqyj.service.EmailAuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/auth/email")
public class EmailAuthController {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    private final EmailAuthService emailAuthService;

    public EmailAuthController(EmailAuthService emailAuthService) {
        this.emailAuthService = emailAuthService;
    }

    @PostMapping("/send-code")
    public Map<String, Object> sendCode(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String scene) {
        if (!validEmail(email)) {
            return fail("邮箱格式不正确");
        }
        if (!"register".equals(scene) && !"login".equals(scene)) {
            return fail("参数不正确");
        }
        return emailAuthService.sendCode(email, scene);
    }

    @PostMapping("/register")
    public Map<String, Object> register(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String code) {
        if (!validEmail(email)) {
            return fail("邮箱格式不正确");
        }
        return emailAuthService.register(email, code);
    }

    @PostMapping("/login")
    public Map<String, Object> login(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String code) {
        if (!validEmail(email)) {
            return fail("邮箱格式不正确");
        }
        return emailAuthService.login(email, code);
    }

    @GetMapping("/me")
    public Map<String, Object> me(
            @RequestHeader(value = "token", required = false) String token) {
        return emailAuthService.me(token);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(
            @RequestHeader(value = "token", required = false) String token) {
        return emailAuthService.logout(token);
    }

    private boolean validEmail(String email) {
        return email != null && !email.isBlank()
                && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    private Map<String, Object> fail(String message) {
        return Map.of("success", false, "message", message);
    }
}