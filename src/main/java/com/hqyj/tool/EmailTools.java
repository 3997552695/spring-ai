package com.hqyj.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailTools {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailTools(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * 邮件发送工具
     */
    @Tool(
        name = "sendEmail",
        description = "发送电子邮件。当用户明确要求发送邮件时调用此工具。"
    )
    public String sendEmail(

        @ToolParam(description = "收件人的邮箱地址")
        String to,

        @ToolParam(description = "邮件主题")
        String subject,

        @ToolParam(description = "邮件正文内容")
        String content

    ) {

        // 1. 参数校验
        if (to == null || !to.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return "发送失败：收件人邮箱格式不正确";
        }

        if (subject == null || subject.isBlank()
                || content == null || content.isBlank()) {
            return "发送失败：邮件主题或正文不能为空";
        }

        try {

            // 2. 创建邮件对象
            SimpleMailMessage message =
                    new SimpleMailMessage();

            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(content);

            // 3. 发送邮件
            mailSender.send(message);

            return "邮件发送成功，收件人：" + to;

        } catch (MailException e) {

            return "邮件发送失败：" + e.getMessage();
        }
    }
}