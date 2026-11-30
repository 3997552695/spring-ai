package com.hqyj.service;

import com.hqyj.tool.EmailTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EmailAgentService {

    private final ChatClient chatClient;

    public EmailAgentService(
            ChatClient.Builder builder,
            EmailTools emailTools) {

        this.chatClient = builder
                .defaultSystem("""
                    你是一个企业智能邮件助手。

                    你的任务是帮助用户编写和发送邮件。

                    工作规则：
                    1. 理解用户的邮件发送需求。
                    2. 提取收件人、邮件主题和邮件正文。
                    3. 如果收件人邮箱缺失，不允许编造。
                    4. 如果邮件主题或正文缺失，
                       应先向用户询问。
                    5. 当必要信息完整且用户明确要求发送时，
                       调用 sendEmail 工具。
                    6. 根据工具执行结果向用户反馈。
                    7. 不得在没有调用工具的情况下，
                       声称邮件已经发送成功。
                    """)
                .defaultTools(emailTools)
                .build();
    }

    /**
     * 智能邮件对话
     */
    public Flux<String> chat(String question) {

        return chatClient.prompt()
                .user(question)
                .stream()
                .content();
    }
}