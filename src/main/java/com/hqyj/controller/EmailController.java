package com.hqyj.controller;

import com.hqyj.service.EmailAgentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai/email")
public class EmailController {

    private final EmailAgentService emailAgentService;

    public EmailController(EmailAgentService emailAgentService) {
        this.emailAgentService = emailAgentService;
    }

    /**
     * 智能邮件助手
     */
    @GetMapping(value = "/chat", produces = "text/event-stream;charset=UTF-8")
    public Flux<String> chat(@RequestParam String msg) {
        return emailAgentService.chat(msg);
    }
}
