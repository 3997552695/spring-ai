package com.hqyj.service;

import com.hqyj.tool.EmailTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class OfficeAgentService {

    private final ChatClient chatClient;

    public OfficeAgentService(
            ChatClient.Builder builder,
            EmailTools emailTools) {

        this.chatClient = builder
                .defaultSystem("""
                        # 角色
                        你是一个企业智能办公助手，负责帮助员工处理邮件等日常办公任务。

                        # 任务
                        1. 邮件发送：当用户明确要求发送邮件时，提取收件人、主题、正文，调用 sendEmail 工具。
                        2. 普通聊天：不需要工具时直接回答。

                        # 执行规则
                        1. 缺少收件人、主题或正文时，先向用户追问，不允许编造。
                        2. 只有用户明确要求发送邮件时，才调用 sendEmail 工具。
                        3. 工具返回失败时，如实告知用户，不得声称发送成功。
                        4. 不得在没有调用工具的情况下，声称邮件已经发送。

                        # 回复要求
                        - 使用中文，简洁友好。
                        - 邮件发送成功后，告知收件人和主题。
                        """)
                .defaultTools(emailTools)
                .build();
    }

    public Flux<String> chat(String question) {
        return chatClient.prompt()
                .user(question)
                .stream()
                .content()
                .concatWith(Flux.just("end"));
    }
}